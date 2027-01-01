package ir.baios.toolbox.media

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

private enum class AvScreen(val slug:String,val fa:String,val desc:String,val guide:String,val fields:List<Pair<String,String>> = emptyList()){
    EXTRACT("audio-extract","استخراج صدای AAC از ویدیو","جداسازی جریان صوتی AAC و ذخیره M4A","فقط صدای AAC پشتیبانی می‌شود؛ تبدیل فرمت یا کیفیت انجام نمی‌شود."),
    AUDIO_INFO("audio-info","مشخصات فایل صوتی","خواندن اطلاعات جریان صوتی بدون ارسال فایل","فایل صوتی را انتخاب کنید. نرخ نمونه‌برداری و نرخ بیت در صورت وجود گزارش می‌شوند."),
    TRIM("video-trim","برش تقریبی ویدیو","برش MP4 بدون کدگذاری مجدد از نزدیک‌ترین فریم کلیدی بعد از آغاز","زمان آغاز و پایان را به ثانیه وارد کنید. ویدیو H.264 و صدای اختیاری AAC لازم است؛ برش فریم‌به‌فریم دقیق نیست.",listOf("ثانیه آغاز" to "0","ثانیه پایان" to "5")),
    STORY("video-storyboard","نوار تصاویر ویدیو","چینش چند فریم نمونه از طول ویدیو در یک عکس","تعداد ۲ تا ۶ فریم؛ فریم‌های نزدیک نقاط نمونه‌برداری در یک تصویر ذخیره می‌شوند.",listOf("تعداد فریم" to "4")),
    FRAME("video-frame","استخراج فریم ویدیو","ذخیره تصویر فریم کلیدی نزدیک زمان دلخواه","ثانیه موردنظر را وارد کنید؛ ممکن است فریم نزدیک به آن لحظه باشد.",listOf("ثانیه" to "1")),
    ROTATE("video-rotate","چرخش نمایشی ویدیو","تغییر زاویه نمایش MP4 بدون چرخاندن واقعی پیکسل‌ها","زاویه ۹۰، ۱۸۰ یا ۲۷۰ درجه؛ پخش‌کننده باید متادیتای چرخش را پشتیبانی کند.",listOf("درجه چرخش" to "90")),
    VIDEO_INFO("video-info","مشخصات فایل ویدیو","خواندن ابعاد، مدت و نوع جریان ویدیویی","اطلاعات جریان ویدیو خوانده می‌شود؛ هیچ موقعیت جغرافیایی یا شناسه خصوصی نمایش داده نمی‌شود."),
    SPEED("video-speed","تغییر سرعت ویدیو بدون صدا","تغییر زمان‌بندی فریم‌های H.264 در MP4","ضریب ۰٫۵ تا ۲؛ خروجی بدون صداست و کدگذاری مجدد نشده است.",listOf("ضریب سرعت" to "1.5")),
    REPLACE("video-replace-audio","جایگزینی صدای ویدیو","افزودن جریان AAC انتخابی به ویدیوی H.264 به جای صدای قبلی","ابتدا ویدیو و سپس فایل صوتی AAC/M4A را انتخاب کنید؛ اگر صدا کوتاه‌تر باشد تکرار نمی‌شود و اگر بلندتر باشد تا مدت ویدیو محدود می‌شود."),
    MUTE("video-mute","بی‌صدا کردن ویدیو","حذف جریان صوتی و ذخیره MP4 جدید بدون کدگذاری مجدد","ویدیوی H.264 انتخاب کنید؛ فقط جریان ویدیویی حفظ می‌شود.")
}
private fun numeric(raw:String,min:Double,max:Double):Double{
    val v=normalizeNumber(raw.trim()).replace('٫','.').toDoubleOrNull()?:error("number");require(v.isFinite()&&v in min..max);return v
}
private class AvTool(private val mode:AvScreen):RichToolEntry{
    override val id="baios."+mode.slug;override val title=mode.fa;override val description=mode.desc
    override val category=ToolGroup.AUDIO;override val source="baios:android-native; Android MediaExtractor/MediaMuxer"
    override val instructionsFa=mode.guide+" پردازش محلی است. حداکثر اندازه ورودی ۸۰ مگابایت؛ بعضی کدک‌ها، زمان‌بندی فریم‌ها و گوشی‌ها پشتیبانی نمی‌شوند. فایل اصلی تغییر نمی‌کند."
    @Composable override fun Content(){
        val context=LocalContext.current;val scope=rememberCoroutineScope()
        var input by remember{mutableStateOf<Uri?>(null)};var other by remember{mutableStateOf<Uri?>(null)}
        var fields by remember{mutableStateOf(mode.fields.map{it.second})}
        var output by remember{mutableStateOf<ExportData?>(null)};var text by remember{mutableStateOf("")}
        var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf(false)}
        val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){if(it!=null){input=it;output=null;text="";error=false}}
        val pickAudio=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){if(it!=null){other=it;output=null;text="";error=false}}
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
            Button(enabled=!busy,onClick={pick.launch(if(mode==AvScreen.AUDIO_INFO)arrayOf("audio/*") else arrayOf("video/*"))}){Text(if(input==null)if(mode==AvScreen.AUDIO_INFO)"انتخاب فایل صوتی" else "انتخاب ویدیو" else "تغییر فایل انتخابی")}
            if(input!=null)Text("فایل انتخاب شد.")
            if(mode==AvScreen.REPLACE)OutlinedButton(enabled=!busy,onClick={pickAudio.launch(arrayOf("audio/*"))}){Text(if(other==null)"انتخاب صدای AAC یا M4A" else "تغییر صدای انتخابی")}
            if(input!=null){
                mode.fields.forEachIndexed{i,field->
                    OutlinedTextField(fields[i],{fields=fields.toMutableList().also{v->v[i]=it.take(14)};output=null;text=""},label={Text(field.first)},enabled=!busy,singleLine=true,modifier=Modifier.fillMaxWidth())
                }
                Button(enabled=!busy&&(mode!=AvScreen.REPLACE||other!=null),onClick={scope.launch{
                    busy=true;error=false;output=null;text="";val uri=input!!;val second=other;val v=fields.toList()
                    runCatching{withContext(Dispatchers.IO){
                        when(mode){
                            AvScreen.AUDIO_INFO->null to mediaDetails(context,uri,true)
                            AvScreen.VIDEO_INFO->null to mediaDetails(context,uri,false)
                            AvScreen.FRAME->extractFrame(context,uri,numeric(v[0],0.0,1800.0)) to "فریم نزدیک به زمان انتخابی آماده ذخیره است."
                            AvScreen.STORY->storyboard(context,uri,whole(v[0],2,6)) to "برگه تصاویر آماده ذخیره است."
                            else->{
                                val action=when(mode){
                                    AvScreen.EXTRACT->AvMode.EXTRACT;AvScreen.TRIM->AvMode.TRIM;AvScreen.ROTATE->AvMode.ROTATE;AvScreen.SPEED->AvMode.SPEED;AvScreen.REPLACE->AvMode.REPLACE_AUDIO;AvScreen.MUTE->AvMode.MUTE;else->error("mode")
                                }
                                val result=muxAv(context,action,uri,second,
                                    if(mode==AvScreen.TRIM)numeric(v[0],0.0,1800.0)else 0.0,
                                    if(mode==AvScreen.TRIM)numeric(v[1],0.0,1800.0)else 0.0,
                                    if(mode==AvScreen.ROTATE)whole(v[0],90,270)else 0,
                                    if(mode==AvScreen.SPEED)numeric(v[0],0.5,2.0)else 1.0)
                                result.output to result.note
                            }
                        }
                    }}.onSuccess{(data,note)->output=data;text=note}.onFailure{error=true};busy=false
                }}){Text("اجرا")}
            }
            if(busy)Working();if(error)Text("پردازش انجام نشد؛ کدک، زمان‌بندی فریم‌ها، فرمت، حجم و پارامتر ورودی را بررسی کنید.",color=MaterialTheme.colorScheme.error)
            if(text.isNotBlank())CopyResult(text)
            output?.let{data->data.preview?.let{Preview(it)};Text("حجم خروجی: "+data.bytes.size+" بایت");ExportButton(data,!busy)}
        }
    }
}
object AvSuite{
    val entries:List<RichToolEntry> = AvScreen.entries.map{AvTool(it)}
}
