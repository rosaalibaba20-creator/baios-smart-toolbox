package ir.baios.toolbox.media

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

internal const val MAX_AUDIO_BYTES=16*1024*1024
internal const val MAX_AUDIO_SAMPLES=6_000_000
internal data class PcmWave(val rate:Int,val channels:Int,val samples:ShortArray){
    init{require(rate in 8000..48000 && channels in 1..2 && samples.isNotEmpty() && samples.size<=MAX_AUDIO_SAMPLES && samples.size%channels==0)}
    val frames:Int get()=samples.size/channels
}
internal fun readBounded(input:InputStream,limit:Int):ByteArray{
    val out=ByteArrayOutputStream();val buf=ByteArray(32768)
    while(true){val size=input.read(buf);if(size<0)break;if(size==0)continue;require(out.size()+size<=limit);out.write(buf,0,size)}
    return out.toByteArray()
}
internal fun decodeWave(bytes:ByteArray):PcmWave{
    require(bytes.size in 44..MAX_AUDIO_BYTES)
    fun tag(i:Int)=String(bytes,i,4,Charsets.US_ASCII)
    val b=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    require(tag(0)=="RIFF" && tag(8)=="WAVE")
    val riffLength=b.getInt(4).toLong() and 0xffffffffL
    require(riffLength>=36 && riffLength+8<=bytes.size)
    val end=(riffLength+8).toInt()
    var pos=12;var rate=0;var channels=0;var align=0;var dataOffset=-1;var dataLength=0
    var fmtFound=false
    while(pos+8<=end){
        val name=tag(pos);val length=b.getInt(pos+4).toLong() and 0xffffffffL
        val start=pos+8;require(length<=end-start)
        if(name=="fmt "){
            require(!fmtFound&&length>=16)
            val format=b.getShort(start).toInt() and 0xffff
            channels=b.getShort(start+2).toInt() and 0xffff;rate=b.getInt(start+4)
            val byteRate=b.getInt(start+8);align=b.getShort(start+12).toInt() and 0xffff
            val bits=b.getShort(start+14).toInt() and 0xffff
            require(format==1&&bits==16&&channels in 1..2&&rate in 8000..48000&&align==channels*2&&byteRate==rate*align);fmtFound=true
        }else if(name=="data"){require(dataOffset<0);dataOffset=start;dataLength=length.toInt()}
        val next=start.toLong()+length+(length%2);require(next<=end);pos=next.toInt()
    }
    require(fmtFound&&dataOffset>=0&&dataLength>0&&dataLength%align==0&&dataLength/2<=MAX_AUDIO_SAMPLES)
    val samples=ShortArray(dataLength/2){i->b.getShort(dataOffset+i*2)}
    return PcmWave(rate,channels,samples)
}
internal fun encodeWave(w:PcmWave,bits:Int=16):ByteArray{
    require(bits==8||bits==16)
    val per=bits/8;val len=w.samples.size*per;val pad=len%2
    val b=ByteBuffer.allocate(44+len+pad).order(ByteOrder.LITTLE_ENDIAN)
    fun tag(s:String){b.put(s.toByteArray(Charsets.US_ASCII))}
    tag("RIFF");b.putInt(36+len+pad);tag("WAVE");tag("fmt ");b.putInt(16);b.putShort(1.toShort());b.putShort(w.channels.toShort())
    b.putInt(w.rate);b.putInt(w.rate*w.channels*per);b.putShort((w.channels*per).toShort());b.putShort(bits.toShort());tag("data");b.putInt(len)
    for(s in w.samples)if(bits==16)b.putShort(s)else b.put(((s.toInt()+32768)/256).toByte())
    if(pad==1)b.put(0.toByte())
    return b.array()
}
private fun sample(n:Double)=n.roundToInt().coerceIn(-32768,32767).toShort()
internal fun trimWave(w:PcmWave,start:Double,end:Double):PcmWave{
    require(start.isFinite()&&end.isFinite()&&start>=0&&end>start&&end<=w.frames.toDouble()/w.rate+0.000001)
    val a=(start*w.rate).roundToInt().coerceIn(0,w.frames);val z=(end*w.rate).roundToInt().coerceIn(0,w.frames);require(z>a)
    return PcmWave(w.rate,w.channels,w.samples.copyOfRange(a*w.channels,z*w.channels))
}
internal fun joinWave(a:PcmWave,b:PcmWave):PcmWave{
    require(a.rate==b.rate&&a.channels==b.channels&&a.samples.size+b.samples.size<=MAX_AUDIO_SAMPLES)
    return PcmWave(a.rate,a.channels,a.samples+b.samples)
}
internal fun gainWave(w:PcmWave,gain:Double):PcmWave{
    require(gain.isFinite()&&gain in 0.0..2.0)
    return PcmWave(w.rate,w.channels,ShortArray(w.samples.size){i->sample(w.samples[i].toDouble()*gain)})
}
internal fun repeatWave(w:PcmWave,repeat:Int):PcmWave{
    require(repeat in 2..8&&w.samples.size.toLong()*repeat<=MAX_AUDIO_SAMPLES)
    return PcmWave(w.rate,w.channels,ShortArray(w.samples.size*repeat){i->w.samples[i%w.samples.size]})
}
private fun interpolate(w:PcmWave,frames:Int,rate:Int):PcmWave{
    require(frames in 1..MAX_AUDIO_SAMPLES/w.channels && rate in 8000..48000)
    val ratio=w.frames.toDouble()/frames
    val out=ShortArray(frames*w.channels)
    for(f in 0 until frames){
        val pos=f*ratio;val x=floor(pos).toInt().coerceIn(0,w.frames-1);val y=(x+1).coerceAtMost(w.frames-1);val mix=pos-x
        for(ch in 0 until w.channels)out[f*w.channels+ch]=sample(w.samples[x*w.channels+ch]*(1-mix)+w.samples[y*w.channels+ch]*mix)
    }
    return PcmWave(rate,w.channels,out)
}
internal fun speedWave(w:PcmWave,factor:Double):PcmWave{
    require(factor.isFinite()&&factor in 0.5..2.0)
    val frames=ceil(w.frames/factor).toLong();require(frames<=MAX_AUDIO_SAMPLES/w.channels)
    return interpolate(w,frames.toInt(),w.rate)
}
internal fun resampleWave(w:PcmWave,rate:Int):PcmWave{
    require(rate in 8000..48000)
    val frames=ceil(w.frames.toDouble()*rate/w.rate).toLong();require(frames<=MAX_AUDIO_SAMPLES/w.channels)
    return interpolate(w,frames.toInt(),rate)
}
internal fun monoWave(w:PcmWave):PcmWave{
    require(w.channels==2)
    return PcmWave(w.rate,1,ShortArray(w.frames){f->((w.samples[2*f].toInt()+w.samples[2*f+1].toInt())/2).toShort()})
}
internal fun fadeWave(w:PcmWave,inSeconds:Double,outSeconds:Double):PcmWave{
    require(inSeconds.isFinite()&&outSeconds.isFinite()&&inSeconds>=0&&outSeconds>=0&&(inSeconds+outSeconds)*w.rate<=w.frames)
    val up=(inSeconds*w.rate).roundToInt();val down=(outSeconds*w.rate).roundToInt()
    val samples=ShortArray(w.samples.size){i->
        val frame=i/w.channels
        val a=if(up>0)(frame.toDouble()/up).coerceIn(0.0,1.0)else 1.0
        val b=if(down>0)((w.frames-1-frame).toDouble()/down).coerceIn(0.0,1.0)else 1.0
        sample(w.samples[i]*minOf(a,b))
    }
    return PcmWave(w.rate,w.channels,samples)
}
