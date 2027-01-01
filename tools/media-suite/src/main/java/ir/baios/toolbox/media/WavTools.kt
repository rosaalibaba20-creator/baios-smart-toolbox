package ir.baios.toolbox.media

import android.content.ContentResolver
import android.graphics.*
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.baios.toolbox.api.RichToolEntry
import ir.baios.toolbox.api.ToolGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private enum class WaveMode(val slug:String,val fa:String,val desc:String,val guide:String,val fields:List<Pair<String,String>> = emptyList()){
    TRIM("trim","برش صدای WAV","استخراج محدوده زمانی از فایل WAV","زمان آغاز و پایان را بر حسب ثانیه وارد کنید.",listOf("ثانیه آغاز" to "0","ثانیه پایان" to "1")),
    JOIN("join","اتصال دو فایل WAV","چسباندن دو صدای PCM هم‌مشخصات","دو WAV با تعداد کانال و نرخ نمونه‌برداری یکسان انتخاب کنید؛ ترتیب انتخاب‌گر رعایت می‌شود."),
    SPEED("speed","تغییر سرعت WAV","تند یا کند کردن تقریبی صدای WAV همراه تغییر زیر و بمی","ضریب ۰٫۵ تا ۲ وارد کنید؛ زیر و بمی هم تغییر می‌کند.",listOf("ضریب سرعت" to "1.25")),
    EIGHT("pcm8","تبدیل WAV به PCM هشت‌بیتی","کاهش عمق بیت فایل WAV از ۱۶ به ۸","خروجی WAV هشت‌بیتی با کیفیت پایین‌تر است."),
    GAIN("gain","تنظیم بلندی WAV","تغییر دامنه نمونه‌های صوتی از صفر تا دو برابر","درصد ۰ تا ۲۰۰؛ بیشتر از ۱۰۰ ممکن است باعث بریده‌شدن قله‌ها و اعوجاج شود.",listOf("درصد بلندی" to "80")),
    LOOP("loop","تکرار فایل WAV","ساخت یک فایل صوتی با چند تکرار پشت سر هم","تعداد تکرار ۲ تا ۸؛ خروجی باید در محدودیت حجم برنامه باشد.",listOf("تعداد تکرار" to "2")),
    WAVEFORM("waveform","نمودار موج صدای WAV","ساخت تصویر دامنه سیگنال صوتی در طول زمان","فایل را انتخاب کنید؛ شکل موج نمایانگر دامنه تقریبی نمونه‌ها است، نه شدت صدای محیط."),
    RESAMPLE("resample","تغییر نرخ نمونه‌برداری WAV","بازنمونه‌گیری خطی WAV با مدت تقریباً ثابت","نرخ جدید ۸۰۰۰ تا ۴۸۰۰۰ هرتز؛ کیفیت تبدیل تقریبی است و برای کار حرفه‌ای صوتی مناسب نیست.",listOf("نرخ جدید (هرتز)" to "16000")),
    MONO("mono","تبدیل صدای استریو به مونو","ترکیب دو کانال WAV استریو در یک کانال","فقط WAV استریو قابل تبدیل است؛ امکان خنثی‌شدن بخش‌هایی از سیگنال وجود دارد."),
    FADE("fade","شروع و پایان تدریجی صدا","کاهش نرم دامنه در ابتدا و انتهای WAV","مدت افزایش و کاهش تدریجی به ثانیه؛ مجموع مدت‌ها از طول فایل بیشتر نباشد.",listOf("ابتدا (ثانیه)" to "0.5","انتها (ثانیه)" to "0.5"))
}
private fun readWave(resolver:ContentResolver,uri:Uri):PcmWave{
    val length=resolver.sizeOf(uri);require(length==null||length<=MAX_AUDIO_BYTES)
    val data=resolver.openInputStream(uri)?.use{readBounded(it,MAX_AUDIO_BYTES)}?:error("file")
    return decodeWave(data)
}
private fun real(raw:String,min:Double,max:Double):Double{
    val x=normalizeNumber(raw.trim()).replace('٫','.').toDoubleOrNull()?:error("number")
    require(x.isFinite()&&x in min..max);return x
}
private fun wavePicture(w:PcmWave):Bitmap{
    val b=newBitmap(1200,420);val c=Canvas(b);c.drawColor(Color.rgb(36,27,54))
    val gold=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.rgb(241,206,116);strokeWidth=1.5f}
    val center=210f;val scale=190f/32768f
    c.drawLine(0f,center,1200f,center,Paint().apply{color=Color.GRAY})
    for(x in 0 until b.width){
        val first=(x.toLong()*w.frames/b.width).toInt()
        val last=((x+1L)*w.frames/b.width).toInt().coerceAtLeast(first+1).coerceAtMost(w.frames)
        var lo=0;var hi=0
        for(i in first until last)for(ch in 0 until w.channels){val s=w.samples[i*w.channels+ch].toInt();lo=minOf(lo,s);hi=maxOf(hi,s)}
        c.drawLine(x.toFloat(),center-hi*scale,x.toFloat(),center-lo*scale,gold)
    }
    return b
}
private class WaveTool(private val mode:WaveMode):RichToolEntry{
    override val id="baios.audio-wav-"+mode.slug
    override val title=mode.fa;override val description=mode.desc
    override val category=ToolGroup.AUDIO;override val source="baios:original; WAV PCM"
    override val instructionsFa=mode.guide+" ورودی WAV استاندارد PCM شانزده‌بیتی، یک یا دو کانال، نرخ ۸ تا ۴۸ کیلوهرتز و حداکثر ۱۶ مگابایت است. فایل اصلی تغییر نمی‌کند."
    @Composable override fun Content(){
        val resolver=LocalContext.current.contentResolver;val scope=rememberCoroutineScope()
        var uris by remember{mutableStateOf<List<Uri>>(emptyList())}
        var fields by remember{mutableStateOf(mode.fields.map{it.second})}
        var output by remember{mutableStateOf<ExportData?>(null)}
        var message by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf(false)}
        val single=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){if(it!=null){uris=listOf(it);output=null;message="";error=false}}
        val multi=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){if(it.isNotEmpty()){uris=it;output=null;message="";error=false}}
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
            Button(enabled=!busy,onClick={if(mode==WaveMode.JOIN)multi.launch(arrayOf("audio/*","application/octet-stream"))else single.launch(arrayOf("audio/*","application/octet-stream"))}){Text(if(mode==WaveMode.JOIN)"انتخاب دو فایل WAV" else "انتخاب فایل WAV")}
            if(uris.isNotEmpty()){
                Text("تعداد فایل انتخابی: "+uris.size)
                mode.fields.forEachIndexed{i,field->OutlinedTextField(fields[i],{fields=fields.toMutableList().also{v->v[i]=it.take(12)};output=null;message=""},label={Text(field.first)},singleLine=true,enabled=!busy)}
                Button(enabled=!busy,onClick={scope.launch{
                    busy=true;error=false;output=null;message="";val files=uris.toList();val v=fields.toList()
                    runCatching{withContext(Dispatchers.IO){
                        require(files.size==(if(mode==WaveMode.JOIN)2 else 1))
                        val w=readWave(resolver,files[0])
                        if(mode==WaveMode.WAVEFORM)encode(wavePicture(w),"PNG") to ("مدت صدا: "+(w.frames.toDouble()/w.rate)+" ثانیه")
                        else{
                            val transformed=when(mode){
                                WaveMode.TRIM->trimWave(w,real(v[0],0.0,3600.0),real(v[1],0.0,3600.0))
                                WaveMode.JOIN->joinWave(w,readWave(resolver,files[1]))
                                WaveMode.SPEED->speedWave(w,real(v[0],0.5,2.0))
                                WaveMode.EIGHT->w
                                WaveMode.GAIN->gainWave(w,whole(v[0],0,200)/100.0)
                                WaveMode.LOOP->repeatWave(w,whole(v[0],2,8))
                                WaveMode.RESAMPLE->resampleWave(w,whole(v[0],8000,48000))
                                WaveMode.MONO->monoWave(w)
                                WaveMode.FADE->fadeWave(w,real(v[0],0.0,3600.0),real(v[1],0.0,3600.0))
                                else->error("mode")
                            }
                            val bytes=encodeWave(transformed,if(mode==WaveMode.EIGHT)8 else 16)
                            ExportData(bytes,"audio/wav","baios-audio.wav") to ("مدت خروجی: "+(transformed.frames.toDouble()/transformed.rate)+" ثانیه\nنرخ نمونه‌برداری: "+transformed.rate+" هرتز\nکانال: "+transformed.channels)
                        }
                    }}.onSuccess{(data,text)->output=data;message=text}.onFailure{error=true};busy=false
                }}){Text("پردازش صدا")}
            }
            if(busy)Working();if(error)Text("ورودی WAV پشتیبانی نمی‌شود یا اندازه و پارامترها معتبر نیستند.",color=MaterialTheme.colorScheme.error)
            if(message.isNotBlank())Text(message)
            output?.let{data->data.preview?.let{Preview(it,"شکل موج صدا")};Text("حجم خروجی: "+data.bytes.size+" بایت");ExportButton(data,!busy)}
        }
    }
}
object WaveSuite{
    val entries:List<RichToolEntry> = WaveMode.entries.map{WaveTool(it)}
}
