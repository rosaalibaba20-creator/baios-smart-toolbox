package ir.baios.toolbox.media

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.baios.toolbox.api.RichToolEntry
import ir.baios.toolbox.api.ToolGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class ImageMode(val slug:String,val fa:String,val desc:String,val hint:String,val fields:List<Pair<String,String>> = emptyList()){
    RESIZE("resize","تغییر اندازه تصویر","تنظیم عرض و ارتفاع تصویر","ابعاد جدید را به پیکسل وارد کنید. اگر نسبت عرض به ارتفاع متفاوت باشد، تصویر کشیده می‌شود.",listOf("عرض" to "800","ارتفاع" to "600")),
    CROP("crop","برش تصویر","حذف حاشیه‌ها از چهار طرف","تعداد پیکسل‌های حذف‌شدنی را بر اساس ابعاد پیش‌نمایش وارد کنید.",listOf("از چپ" to "0","از بالا" to "0","از راست" to "0","از پایین" to "0")),
    ROTATE("rotate","چرخش تصویر","چرخش ۹۰، ۱۸۰ یا ۲۷۰ درجه","یکی از زاویه‌های ۹۰، ۱۸۰ و ۲۷۰ را وارد کنید.",listOf("درجه" to "90")),
    COMPRESS("compress","فشرده‌سازی عکس","تنظیم کیفیت ذخیره JPEG و مشاهده حجم نتیجه","کیفیت بین ۱ تا ۱۰۰؛ کیفیت کمتر ممکن است جزئیات عکس را کاهش دهد.",listOf("کیفیت" to "70")),
    FORMAT("format","تبدیل فرمت عکس","خروجی PNG، JPEG یا WebP","فرمت خروجی را انتخاب کنید؛ JPEG شفافیت را روی زمینه سفید قرار می‌دهد."),
    WATERMARK("watermark","واترمارک تصویر","افزودن متن به پایین تصویر","متن فارسی یا لاتین کوتاه را وارد کنید؛ واترمارک در خروجی جدید نوشته می‌شود.",listOf("متن واترمارک" to "")),
    ALPHA("opacity","تغییر شفافیت عکس","تنظیم شفافیت و ذخیره PNG","درصد ۰ تا ۱۰۰ را وارد کنید؛ صفر شفاف و صد کاملاً نمایان است.",listOf("درصد شفافیت" to "70")),
    GRAY("gray","سیاه‌وسفید کردن عکس","تبدیل رنگ‌ها به خاکستری","تصویر را انتخاب کنید و تبدیل را اجرا کنید."),
    BORDER("border","قاب تصویر","افزودن حاشیه طلایی داخل تصویر","ضخامت قاب را به پیکسل وارد کنید.",listOf("ضخامت قاب" to "12")),
    COVER("cover","پوشاندن ناحیه تصویر","پوشاندن یک مستطیل از عکس با رنگ ثابت","مختصات پیکسلِ تصویر پیش‌نمایش را وارد کنید. قبل از اشتراک، خروجی را بررسی کنید؛ اصل فایل دست‌نخورده است.",listOf("مختصات افقی" to "0","مختصات عمودی" to "0","عرض ناحیه" to "100","ارتفاع ناحیه" to "100")),
    INFO("info","مشخصات عکس","ابعاد، حجم و نوع فایلِ انتخاب‌شده","تصویر را انتخاب کنید تا مشخصات خوانده شود. شناسه یا موقعیت مکانی استخراج نمی‌شود."),
    STRIP("strip-meta","بازذخیره بدون EXIF","ساخت تصویر پیکسلی تازه بدون انتقال EXIF فایل منبع","عکس را به PNG تازه تبدیل کنید. فایل منبع حذف یا ویرایش نمی‌شود."),
    COLOR("color-pick","برداشت رنگ از عکس","خواندن HEX و RGB در یک نقطه از عکس","مختصات افقی و عمودی را در محدوده ابعاد پیش‌نمایش وارد کنید.",listOf("مختصات افقی" to "0","مختصات عمودی" to "0")),
    QR("scan-qr","خواندن بارکد از عکس","خواندن محتوای QR یا بارکد بدون دوربین","عکس واضح انتخاب کنید؛ نتیجه فقط نمایش داده می‌شود و هیچ پیوندی خودکار باز نمی‌شود."),
    COLOR_KEY("color-key","حذف زمینه تک‌رنگ","شفاف‌کردن پیکسل‌های نزدیک به رنگ انتخابی","مختصات نقطه‌ای از زمینه را وارد کنید؛ تلورانس رنگ ۰ تا ۱۸۰. این روش هوش مصنوعی یا تشخیص سوژه نیست و ممکن است رنگ مشابه سوژه را نیز حذف کند.",listOf("مختصات افقی" to "0","مختصات عمودی" to "0","تلورانس رنگ" to "30")),
    LIGHT("brightness","روشنایی و کنتراست عکس","تنظیم روشنایی و کنتراست تصویر با پیش‌نمایش","هر مقدار را ۰ تا ۲۰۰ وارد کنید؛ ۱۰۰ بدون تغییر است.",listOf("روشنایی" to "110","کنتراست" to "100")),
    PERSPECTIVE("perspective","اصلاح پرسپکتیو سند","صاف‌کردن چهار گوشه انتخابی تصویر سند","چهار گوشه را از بالا-چپ، بالا-راست، پایین-راست و پایین-چپ وارد کنید؛ مختصات بر حسب پیکسل پیش‌نمایش.",listOf("بالا چپ؛ افقی" to "0","بالا چپ؛ عمودی" to "0","بالا راست؛ افقی" to "100","بالا راست؛ عمودی" to "0","پایین راست؛ افقی" to "100","پایین راست؛ عمودی" to "100","پایین چپ؛ افقی" to "0","پایین چپ؛ عمودی" to "100")),
    SPLIT("split","تقسیم تصویر","استخراج یکی از خانه‌های یک شبکه تصویری","تعداد ستون و ردیف، و شماره قطعه از چپ به راست و بالا به پایین را وارد کنید.",listOf("ستون" to "2","ردیف" to "2","شماره قطعه" to "1"))
}
internal class ImageTool(private val mode:ImageMode):RichToolEntry {
    override val id="baios.image-"+mode.slug
    override val title=mode.fa
    override val description=mode.desc
    override val category=ToolGroup.IMAGE
    override val source="omni:feature-reference; android-native"
    override val instructionsFa="عکس را از انتخاب‌گر گوشی وارد کنید. "+mode.hint+" پردازش در اندازه حداکثر ۲۰۴۸ پیکسل انجام می‌شود؛ خروجی مستقل از فایل اصلی است."
    @Composable override fun Content(){
        val resolver=LocalContext.current.contentResolver;val scope=rememberCoroutineScope()
        var input by remember{mutableStateOf<ImageInput?>(null)}
        var values by remember{mutableStateOf(mode.fields.map{it.second})}
        var format by remember{mutableStateOf("PNG")}
        var output by remember{mutableStateOf<ExportData?>(null)}
        var text by remember{mutableStateOf<String?>(null)}
        var busy by remember{mutableStateOf(false)}
        var error by remember{mutableStateOf(false)}
        val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri:Uri?->
            if(uri!=null)scope.launch {
                busy=true;error=false;output=null;text=null
                runCatching{withContext(Dispatchers.IO){readImage(resolver,uri)}}
                    .onSuccess{input=it}.onFailure{input=null;error=true};busy=false
            }
        }
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Button(enabled=!busy,onClick={pick.launch(arrayOf("image/*"))}) {Text("انتخاب تصویر")}
            input?.let{image->
                Preview(image.bitmap)
                Text("ابعاد پردازش: "+image.bitmap.width+" × "+image.bitmap.height+" پیکسل")
                mode.fields.forEachIndexed{i,pair->
                    if(mode==ImageMode.WATERMARK)OutlinedTextField(values[i],{values=values.toMutableList().also{v->v[i]=it.take(120)};output=null},Modifier.fillMaxWidth(),label={Text(pair.first)},enabled=!busy)
                    else NumericField(pair.first,values[i],enabled=!busy){values=values.toMutableList().also{v->v[i]=it};output=null;text=null}
                }
                if(mode==ImageMode.FORMAT)listOf("PNG","JPEG","WebP").forEach{candidate->
                    OutlinedButton(onClick={format=candidate;output=null},enabled=!busy){Text(if(format==candidate)"● "+candidate else candidate)}
                }
                Button(enabled=!busy,onClick={scope.launch {
                    busy=true;error=false;output=null;text=null;val v=values;val selected=format;val b=image.bitmap
                    runCatching { withContext(Dispatchers.Default) {
                        if(mode==ImageMode.INFO){
                            null to ("اندازه فایل اصلی: "+image.originalWidth+" × "+image.originalHeight+" پیکسل\nحجم: "+(image.bytes?.let{it.toString()+" بایت"}?:"نامشخص")+"\nنوع: "+(image.mime?:"نامشخص"))
                        }else if(mode==ImageMode.COLOR){
                            null to colorAt(b,whole(v[0],0,b.width-1),whole(v[1],0,b.height-1))
                        }else if(mode==ImageMode.QR){ null to decodeBarcode(b) }
                        else {
                            val out=when(mode){
                                ImageMode.RESIZE->Bitmap.createScaledBitmap(b,whole(v[0],1,MAX_SIDE),whole(v[1],1,MAX_SIDE),true)
                                ImageMode.CROP->crop(b,whole(v[0],0,b.width-1),whole(v[1],0,b.height-1),whole(v[2],0,b.width-1),whole(v[3],0,b.height-1))
                                ImageMode.ROTATE->rotate(b,whole(v[0],90,270))
                                ImageMode.WATERMARK->watermark(b,v[0])
                                ImageMode.ALPHA->opacity(b,whole(v[0],0,100))
                                ImageMode.GRAY->grayscale(b)
                                ImageMode.BORDER->border(b,whole(v[0],1,100),Color.rgb(241,206,116))
                                ImageMode.COVER->cover(b,whole(v[0],0,b.width-1),whole(v[1],0,b.height-1),whole(v[2],1,b.width),whole(v[3],1,b.height))
                                ImageMode.COLOR_KEY->colorKey(b,whole(v[0],0,b.width-1),whole(v[1],0,b.height-1),whole(v[2],0,180))
                                ImageMode.LIGHT->brightnessContrast(b,whole(v[0],0,200),whole(v[1],0,200))
                                ImageMode.PERSPECTIVE->perspective(b,FloatArray(8){i->whole(v[i],0,if(i%2==0)b.width-1 else b.height-1).toFloat()})
                                ImageMode.SPLIT->{
                                    val cols=whole(v[0],1,10);val rows=whole(v[1],1,10);val index=whole(v[2],1,cols*rows)-1
                                    require(cols<=b.width&&rows<=b.height)
                                    val col=index%cols;val row=index/cols;val l=b.width*col/cols;val r=b.width*(col+1)/cols
                                    val t=b.height*row/rows;val bottom=b.height*(row+1)/rows
                                    Bitmap.createBitmap(b,l,t,r-l,bottom-t)
                                }
                                else->b
                            }
                            val target=when(mode){ImageMode.COMPRESS->"JPEG";ImageMode.FORMAT->selected;else->"PNG"}
                            encode(out,target,if(mode==ImageMode.COMPRESS)whole(v[0],1,100) else 92) to null
                        }
                    }}.onSuccess{(result,message)->output=result;text=message}.onFailure{error=true};busy=false
                }}){Text("اجرا")}
            }
            if(busy)Working()
            if(error)ErrorText()
            text?.let{CopyResult(it)}
            output?.let{result->result.preview?.let{Preview(it,"نتیجه پردازش")};Text("حجم خروجی: "+result.bytes.size+" بایت");ExportButton(result,!busy)}
        }
    }
}
internal class MultiImageTool(private val isCollage:Boolean):RichToolEntry{
    override val id=if(isCollage)"baios.image-collage" else "baios.image-compare"
    override val title=if(isCollage)"چیدمان چند عکس" else "مقایسه دو عکس"
    override val description=if(isCollage)"ساخت کلاژ از ۲ تا ۶ تصویر" else "مقایسه ابعاد و تفاوت رنگی تقریبی"
    override val category=ToolGroup.IMAGE
    override val source="baios:android-native"
    override val instructionsFa=if(isCollage)"۲ تا ۶ عکس را انتخاب کنید. کلاژ در شبکه دو ستونه تولید و به PNG ذخیره می‌شود." else "دقیقاً دو عکس انتخاب کنید. اختلاف رنگی روی نمونه کوچک محاسبه می‌شود و معادل اثبات یکسان بودن فایل نیست."
    @Composable override fun Content(){
        val resolver=LocalContext.current.contentResolver;val scope=rememberCoroutineScope()
        var result by remember{mutableStateOf<ExportData?>(null)};var text by remember{mutableStateOf<String?>(null)}
        var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf(false)}
        val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
            if(uris.isNotEmpty())scope.launch {
                busy=true;error=false;result=null;text=null
                runCatching{withContext(Dispatchers.IO){
                    require(if(isCollage)uris.size in 2..6 else uris.size==2)
                    val images=uris.map{readImage(resolver,it,1024).bitmap}
                    if(isCollage)encode(collage(images),"PNG") to null else null to compareImages(images[0],images[1])
                }}.onSuccess{(out,msg)->result=out;text=msg}.onFailure{error=true};busy=false
            }
        }
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Button(enabled=!busy,onClick={pick.launch(arrayOf("image/*"))}){Text("انتخاب چند عکس")}
            if(busy)Working();if(error)ErrorText()
            text?.let{CopyResult(it)};result?.let{it.preview?.let{bitmap->Preview(bitmap)};ExportButton(it,!busy)}
        }
    }
}
