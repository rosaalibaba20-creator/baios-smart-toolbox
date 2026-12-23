package ir.baios.toolbox.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.roundToInt

private const val MAX_AV_BYTES=80L*1024L*1024L
private const val MAX_AV_DURATION=30L*60*1_000_000L
private fun checkSource(context:Context,uri:Uri){
    val size=context.contentResolver.sizeOf(uri)
    require(size==null||size in 1..MAX_AV_BYTES)
    context.contentResolver.openFileDescriptor(uri,"r")?.use{fd->require(fd.statSize<0||fd.statSize in 1..MAX_AV_BYTES)}
}
private inline fun <T> extractor(context:Context,uri:Uri,block:(MediaExtractor)->T):T{
    checkSource(context,uri);val ex=MediaExtractor()
    return try{ex.setDataSource(context,uri,null);block(ex)}finally{ex.release()}
}
private fun trackIndex(ex:MediaExtractor,prefix:String):Int? =
    (0 until ex.trackCount).firstOrNull{ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith(prefix)==true}
private fun MediaFormat.intOrNull(key:String):Int?=if(containsKey(key))runCatching{getInteger(key)}.getOrNull()else null
private fun MediaFormat.longOrNull(key:String):Long?=if(containsKey(key))runCatching{getLong(key)}.getOrNull()else null
private fun avFormat(context:Context,uri:Uri,prefix:String,required:Boolean=true):MediaFormat?=extractor(context,uri){ex->
    val index=trackIndex(ex,prefix)
    if(index==null){require(!required);null}else ex.getTrackFormat(index)
}
private fun duration(format:MediaFormat):Long{
    val d=format.longOrNull(MediaFormat.KEY_DURATION)?:error("duration")
    require(d in 1..MAX_AV_DURATION);return d
}
private fun requireAvc(f:MediaFormat){require(f.getString(MediaFormat.KEY_MIME)=="video/avc");duration(f)}
private fun requireAac(f:MediaFormat){require(f.getString(MediaFormat.KEY_MIME)=="audio/mp4a-latm");duration(f)}
private fun orientation(f:MediaFormat):Int=(f.intOrNull(MediaFormat.KEY_ROTATION)?:0).let{if(it in listOf(0,90,180,270))it else 0}
internal enum class AvMode { EXTRACT,TRIM,ROTATE,SPEED,REPLACE_AUDIO,MUTE }
internal data class AvResult(val output:ExportData,val note:String)
private data class Track(val uri:Uri,val prefix:String,val format:MediaFormat)
private fun keyStart(context:Context,uri:Uri,requested:Long):Long=extractor(context,uri){ex->
    val index=trackIndex(ex,"video/")?:error("video");ex.selectTrack(index)
    ex.seekTo(requested,MediaExtractor.SEEK_TO_NEXT_SYNC)
    val t=ex.sampleTime;require(t>=requested && (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC)!=0);t
}
private fun writeTrack(
    context:Context,track:Track,mux:MediaMuxer,muxIndex:Int,start:Long,end:Long,speed:Double,buffer:ByteBuffer,byteBudget:Long
):Long=extractor(context,track.uri){ex->
    val index=trackIndex(ex,track.prefix)?:error("track");ex.selectTrack(index)
    if(start>0)ex.seekTo(start,MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
    val info=MediaCodec.BufferInfo();var prev=-1L;var count=0;var copied=0L
    while(true){
        val time=ex.sampleTime
        // -1 is not a reliable end marker here: AAC priming samples can carry a
        // negative presentation time (edit-list offset) before the first audible
        // sample. End of stream is reported by sampleTrackIndex; samples before
        // the requested start are skipped by the next check, preserving A/V sync.
        if(ex.sampleTrackIndex<0||time>=end)break
        if(time<start){if(!ex.advance())break;continue}
        val flags=ex.sampleFlags
        require((flags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED)==0 && (flags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME)==0)
        if(Build.VERSION.SDK_INT>=28)require(ex.sampleSize in 1..buffer.capacity().toLong())
        buffer.clear()
        val length=ex.readSampleData(buffer,0);if(length<0)break
        require(length in 1..buffer.capacity());copied+=length;require(copied<=byteBudget)
        if(count==0&&track.prefix=="video/")require((flags and MediaExtractor.SAMPLE_FLAG_SYNC)!=0)
        val pts=((time-start)/speed).toLong();require(pts>=0&&pts>=prev)
        info.set(0,length,pts,if((flags and MediaExtractor.SAMPLE_FLAG_SYNC)!=0)MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
        buffer.position(0);buffer.limit(length);mux.writeSampleData(muxIndex,buffer,info);prev=pts;count++
        require(count<=300000)
        if(!ex.advance())break
    }
    require(count>0);copied
}
internal fun muxAv(context:Context,mode:AvMode,input:Uri,extra:Uri?,fromSec:Double,toSec:Double,rotation:Int,speed:Double):AvResult{
    require(fromSec.isFinite()&&toSec.isFinite()&&speed.isFinite()&&speed in 0.5..2.0)
    var start=0L;var end=Long.MAX_VALUE;var hint=0;var factor=1.0
    val tracks=mutableListOf<Track>()
    if(mode==AvMode.EXTRACT){
        val fmt=avFormat(context,input,"audio/")!!;requireAac(fmt)
        end=duration(fmt);tracks+=Track(input,"audio/",fmt)
    }else{
        val video=avFormat(context,input,"video/")!!;requireAvc(video);end=duration(video);hint=orientation(video)
        if(mode==AvMode.TRIM){
            require(fromSec>=0&&toSec>fromSec&&toSec*1_000_000<=end+1)
            start=keyStart(context,input,(fromSec*1_000_000).toLong());end=(toSec*1_000_000).toLong();require(end>start)
        }
        if(mode==AvMode.ROTATE){require(rotation in listOf(90,180,270));hint=(hint+rotation)%360}
        if(mode==AvMode.SPEED)factor=speed
        tracks+=Track(input,"video/",video)
        when(mode){
            AvMode.MUTE,AvMode.SPEED->Unit
            AvMode.REPLACE_AUDIO->{val uri=extra?:error("audio");val audio=avFormat(context,uri,"audio/")!!;requireAac(audio);tracks+=Track(uri,"audio/",audio)}
            else->{val audio=avFormat(context,input,"audio/",false);if(audio!=null){requireAac(audio);tracks+=Track(input,"audio/",audio)}}
        }
    }
    val file=File.createTempFile("tb-av-",".mp4",context.cacheDir)
    try{
        val mux=MediaMuxer(file.absolutePath,MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var started=false
        try{
            if(mode!=AvMode.EXTRACT)mux.setOrientationHint(hint)
            val ids=tracks.map{mux.addTrack(it.format)}
            mux.start();started=true
            val buffer=ByteBuffer.allocateDirect(8*1024*1024)
            var used=0L
            tracks.forEachIndexed{i,track->
                val trackStart=if(mode==AvMode.REPLACE_AUDIO&&track.prefix=="audio/")0L else start
                // Do not silently copy old geodata; only elementary tracks are remuxed.
                used+=writeTrack(context,track,mux,ids[i],trackStart,end,factor,buffer,MAX_AV_BYTES-used)
            }
            mux.stop();started=false
        }finally{
            if(started)runCatching{mux.stop()}
            mux.release()
        }
        require(file.length() in 1..MAX_AV_BYTES)
        val bytes=file.readBytes();require(bytes.size<=MAX_AV_BYTES)
        val mime=if(mode==AvMode.EXTRACT)"audio/mp4" else "video/mp4"
        val note=when(mode){
            AvMode.TRIM->"آغاز واقعی برش از فریم کلیدی: "+(start/1_000_000.0)+" ثانیه؛ پایان تقریبی: "+(end/1_000_000.0)+" ثانیه."
            AvMode.ROTATE->"زاویه نمایش جدید: "+hint+" درجه؛ پیکسل‌ها دوباره کدگذاری نشده‌اند."
            AvMode.SPEED->"ضریب زمان‌بندی: "+speed+"؛ خروجی بدون صدا است."
            else->"فایل خروجی جدید آماده است."
        }
        return AvResult(ExportData(bytes,mime,if(mode==AvMode.EXTRACT)"baios-audio.m4a" else "baios-video.mp4"),note)
    }finally{file.delete()}
}
private inline fun <T> retriever(context:Context,uri:Uri,block:(MediaMetadataRetriever)->T):T{
    checkSource(context,uri);val r=MediaMetadataRetriever()
    return try{r.setDataSource(context,uri);block(r)}finally{r.release()}
}
internal fun mediaDetails(context:Context,uri:Uri,audio:Boolean):String{
    val type=if(audio)"audio/" else "video/"
    val format=avFormat(context,uri,type)?:error("track")
    val info=StringBuilder()
    info.append("نوع جریان: ").append(format.getString(MediaFormat.KEY_MIME)?:"نامشخص").append('\n')
    info.append("حجم فایل: ").append(context.contentResolver.sizeOf(uri)?.toString()?:"نامشخص").append(" بایت\n")
    format.longOrNull(MediaFormat.KEY_DURATION)?.let{info.append("مدت: ").append(it/1_000_000.0).append(" ثانیه\n")}
    if(audio){
        format.intOrNull(MediaFormat.KEY_SAMPLE_RATE)?.let{info.append("نرخ نمونه‌برداری: ").append(it).append(" هرتز\n")}
        format.intOrNull(MediaFormat.KEY_CHANNEL_COUNT)?.let{info.append("تعداد کانال: ").append(it).append('\n')}
    }else{
        val w=format.intOrNull(MediaFormat.KEY_WIDTH);val h=format.intOrNull(MediaFormat.KEY_HEIGHT)
        info.append("ابعاد: ").append(w?:"نامشخص").append(" × ").append(h?:"نامشخص").append(" پیکسل\n")
        format.intOrNull(MediaFormat.KEY_FRAME_RATE)?.let{info.append("فریم بر ثانیه: ").append(it).append('\n')}
        info.append("زاویه نمایش: ").append(orientation(format)).append(" درجه\n")
    }
    format.intOrNull(MediaFormat.KEY_BIT_RATE)?.let{info.append("نرخ بیت: ").append(it).append(" بیت بر ثانیه\n")}
    return info.toString()
}
private fun videoFrame(r:MediaMetadataRetriever,atUs:Long,maxSide:Int):Bitmap{
    val w=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()?:error("width")
    val h=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()?:error("height")
    require(w in 1..4096 && h in 1..4096 && w.toLong()*h<=12_000_000)
    val scale=minOf(1.0,maxSide.toDouble()/maxOf(w,h))
    val frame=if(Build.VERSION.SDK_INT>=27)r.getScaledFrameAtTime(atUs,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,(w*scale).roundToInt().coerceAtLeast(1),(h*scale).roundToInt().coerceAtLeast(1))
        else{require(w.toLong()*h<=3_000_000);r.getFrameAtTime(atUs,MediaMetadataRetriever.OPTION_CLOSEST_SYNC)}
    return fitBitmap(frame?:error("frame"),maxSide)
}
internal fun extractFrame(context:Context,uri:Uri,seconds:Double):ExportData=retriever(context,uri){r->
    val durationMs=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:error("duration")
    require(seconds.isFinite()&&seconds>=0&&seconds*1000<durationMs&&durationMs<=MAX_AV_DURATION/1000)
    encode(videoFrame(r,(seconds*1_000_000).toLong(),1200),"PNG")
}
internal fun storyboard(context:Context,uri:Uri,count:Int):ExportData=retriever(context,uri){r->
    val durationMs=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:error("duration")
    require(durationMs in 1..MAX_AV_DURATION/1000 && count in 2..6)
    val frames=List(count){i->videoFrame(r,((i+0.5)*durationMs/count*1000).toLong(),512)}
    encode(collage(frames),"PNG")
}
