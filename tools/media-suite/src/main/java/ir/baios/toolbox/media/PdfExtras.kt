package ir.baios.toolbox.media

import android.content.ContentResolver
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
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
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private enum class PdfExtraMode(val slug:String,val fa:String,val desc:String,val guide:String,val fields:List<Pair<String,String>> = emptyList()){
    MERGE("merge-raster","ترکیب تصویری PDFها","ادغام صفحه‌های چند PDF در یک سند تصویری جدید","۲ تا ۴ سند و مجموعاً حداکثر ۸ صفحه انتخاب کنید. ترتیب سندها همان ترتیب برگشتی انتخاب‌گر است."),
    SPLIT("split-zip","تفکیک PDF به فایل‌های مستقل","ساخت PDF تک‌صفحه‌ای برای هر صفحه در یک فایل ZIP","یک سند حداکثر ۸ صفحه انتخاب کنید؛ ZIP شامل فایل‌های PDF مجزا خواهد بود."),
    REORDER("reorder-raster","تغییر ترتیب صفحات PDF","بازچینی همه صفحات در سند تصویری تازه","شماره همه صفحات را به ترتیب جدید، با کاما جدا کنید. هر شماره دقیقاً یک‌بار باشد.",listOf("ترتیب شماره صفحات" to "2,1")),
    ROTATE("rotate-raster","چرخش صفحات PDF","چرخش محتوای تصویری همه صفحات","زاویه ۹۰، ۱۸۰ یا ۲۷۰ درجه را وارد کنید.",listOf("درجه چرخش" to "90")),
    LOW_RES("lower-resolution","کاهش وضوح PDF","بازسازی سند با عمق وضوح کمتر و گزارش حجم نتیجه","اندازه ضلع بلند ۴۰۰ تا ۱۲۰۰ پیکسل؛ کاهش حجم تضمین نمی‌شود.",listOf("حداکثر پیکسل ضلع بلند" to "700")),
    CONTACT("contact-sheet","برگه پیش‌نمایش PDF","ساخت تصویر شبکه‌ای از حداکثر ۶ صفحه پیاپی","شماره صفحه آغاز و تعداد صفحه ۲ تا ۶ را وارد کنید.",listOf("صفحه آغاز" to "1","تعداد صفحات" to "4")),
    INFO("info","مشخصات سند PDF","تعداد صفحات، حجم و ابعاد تا ۱۰۰ صفحه نخست","PDF را انتخاب کنید؛ تعداد و اندازه‌ها بر حسب واحد نقطه گزارش می‌شود."),
    NUMBERS("number-pages","شماره‌گذاری PDF","نوشتن شماره روی نوار پایین هر صفحه سند تصویری","شماره شروع را وارد کنید؛ نوار شماره ممکن است بخشی از حاشیه پایین را بپوشاند.",listOf("شماره شروع" to "1")),
    WATERMARK("watermark-raster","واترمارک PDF","نوشتن متن روی پایین همه صفحات سند تصویری","متن کوتاه واترمارک را وارد کنید.",listOf("متن واترمارک" to "بایوس")),
    MARGIN("white-margin","حاشیه سفید PDF","افزودن حاشیه سفید پیرامون صفحه‌های سند تصویری","حاشیه نسبی ۵ تا ۲۰ درصد هر ضلع را وارد کنید.",listOf("درصد حاشیه هر ضلع" to "8"))
}
private fun readAllPages(renderer:PdfRenderer,maxSide:Int=1200):List<Bitmap>{
    require(renderer.pageCount in 1..8)
    return List(renderer.pageCount){renderPage(renderer,it,maxSide)}
}
private fun numberPage(b:Bitmap,num:Int):Bitmap{
    val out=copyImage(b);val c=Canvas(out);val h=(out.height*.065f).coerceAtLeast(24f)
    c.drawRect(0f,out.height-h,out.width.toFloat(),out.height.toFloat(),Paint().apply{color=Color.WHITE})
    val text=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK;textSize=h*.65f;textAlign=Paint.Align.CENTER}
    c.drawText(num.toString(),out.width/2f,out.height-h*.24f,text);return out
}
private fun marginPage(b:Bitmap,percent:Int):Bitmap{
    require(percent in 5..20)
    val out=newBitmap(b.width,b.height);val c=Canvas(out);c.drawColor(Color.WHITE)
    val x=b.width*percent/100f;val y=b.height*percent/100f
    c.drawBitmap(b,null,RectF(x,y,b.width-x,b.height-y),Paint(Paint.FILTER_BITMAP_FLAG));return out
}
private fun splitZip(renderer:PdfRenderer):ExportData{
    require(renderer.pageCount in 1..8)
    val buffer=ByteArrayOutputStream()
    ZipOutputStream(buffer).use{zip->
        repeat(renderer.pageCount){index->
            val bitmap=renderPage(renderer,index,1200)
            val pdf=createPdf(listOf(bitmap),"page.pdf");bitmap.recycle()
            zip.putNextEntry(ZipEntry("page-"+(index+1)+".pdf"));zip.write(pdf.bytes);zip.closeEntry()
            require(buffer.size()<=40*1024*1024)
        }
    }
    require(buffer.size()<=40*1024*1024)
    return ExportData(buffer.toByteArray(),"application/zip","baios-pages.zip")
}
private fun pdfDetails(resolver:ContentResolver,uri:Uri,renderer:PdfRenderer):String{
    require(renderer.pageCount>=1)
    val list=StringBuilder("تعداد صفحات: "+renderer.pageCount+"\nحجم فایل: "+(resolver.sizeOf(uri)?.toString()?:"نامشخص")+" بایت\n")
    for(i in 0 until minOf(renderer.pageCount,100))renderer.openPage(i).use{page->list.append("صفحه ").append(i+1).append(": ").append(page.width).append(" × ").append(page.height).append(" نقطه\n")}
    if(renderer.pageCount>100)list.append("ابعاد فقط ۱۰۰ صفحه اول گزارش شد.")
    return list.toString()
}
private fun parseOrder(raw:String,count:Int):List<Int>{
    val order=normalizeNumber(raw).split(',','،',';','؛',' ').filter{it.isNotBlank()}.map{it.trim().toInt()-1}
    require(count in 1..8 && order.size==count && order.toSet()==(0 until count).toSet())
    return order
}
private class ExtraPdfTool(private val mode:PdfExtraMode):RichToolEntry{
    override val id="baios.pdf-"+mode.slug;override val title=mode.fa;override val description=mode.desc
    override val category=ToolGroup.PDF;override val source="baios:android-native"
    override val instructionsFa=mode.guide+(if(mode==PdfExtraMode.INFO)" فقط خواندن مشخصات." else " نسخه PDF تولیدشده از تصویر صفحه‌ها تشکیل می‌شود؛ متن قابل جست‌وجو، فرم، پیوند و ساختار سند حفظ نمی‌شود. فایل اصلی تغییر نمی‌کند.")
    @Composable override fun Content(){
        val resolver=LocalContext.current.contentResolver;val scope=rememberCoroutineScope()
        var uris by remember{mutableStateOf<List<Uri>>(emptyList())}
        var fields by remember{mutableStateOf(mode.fields.map{it.second})}
        var output by remember{mutableStateOf<ExportData?>(null)}
        var text by remember{mutableStateOf<String?>(null)}
        var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf(false)}
        val one=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null){uris=listOf(uri);output=null;text=null;error=false}}
        val multi=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){selected->if(selected.isNotEmpty()){uris=selected;output=null;text=null;error=false}}
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
            Button(enabled=!busy,onClick={if(mode==PdfExtraMode.MERGE)multi.launch(arrayOf("application/pdf")) else one.launch(arrayOf("application/pdf"))}){Text(if(mode==PdfExtraMode.MERGE)"انتخاب چند PDF" else "انتخاب PDF")}
            if(uris.isNotEmpty()){
                Text("تعداد فایل انتخابی: "+uris.size)
                mode.fields.forEachIndexed{i,field->
                    OutlinedTextField(fields[i],{fields=fields.toMutableList().also{v->v[i]=it.take(120)};output=null;text=null},label={Text(field.first)},enabled=!busy,singleLine=true,modifier=Modifier.fillMaxWidth())
                }
                Button(enabled=!busy,onClick={scope.launch{
                    busy=true;error=false;output=null;text=null
                    val selected=uris.toList();val v=fields.toList()
                    runCatching{withContext(Dispatchers.IO){
                        if(mode==PdfExtraMode.MERGE){
                            require(selected.size in 2..4)
                            val images=mutableListOf<Bitmap>()
                            for(uri in selected)withPdf(resolver,uri){r->require(r.pageCount>=1&&images.size+r.pageCount<=8);images.addAll(readAllPages(r))}
                            createPdf(images,"baios-merged.pdf") to null
                        }else withPdf(resolver,selected.single()){r->
                            when(mode){
                                PdfExtraMode.INFO->null to pdfDetails(resolver,selected.single(),r)
                                PdfExtraMode.SPLIT->splitZip(r) to null
                                PdfExtraMode.CONTACT->{
                                    val start=whole(v[0],1,r.pageCount)-1;val count=whole(v[1],2,6);require(start+count<=r.pageCount)
                                    encode(collage(List(count){renderPage(r,start+it,512)}),"PNG") to null
                                }
                                PdfExtraMode.REORDER->createPdf(parseOrder(v[0],r.pageCount).map{renderPage(r,it,1200)},"baios-reordered.pdf") to null
                                PdfExtraMode.LOW_RES->createPdf(readAllPages(r,whole(v[0],400,1200)),"baios-lower-resolution.pdf") to ("حجم فایل ورودی: "+(resolver.sizeOf(selected.single())?.toString()?:"نامشخص")+" بایت؛ کاهش حجم تضمین نمی‌شود.")
                                PdfExtraMode.ROTATE->createPdf(readAllPages(r).map{rotate(it,whole(v[0],90,270))},"baios-rotated.pdf") to null
                                PdfExtraMode.NUMBERS->createPdf(readAllPages(r).mapIndexed{i,b->numberPage(b,whole(v[0],1,9999)+i)},"baios-numbered.pdf") to null
                                PdfExtraMode.WATERMARK->createPdf(readAllPages(r).map{watermark(it,v[0])},"baios-watermarked.pdf") to null
                                PdfExtraMode.MARGIN->createPdf(readAllPages(r).map{marginPage(it,whole(v[0],5,20))},"baios-margin.pdf") to null
                                PdfExtraMode.MERGE->error("mode")
                            }
                        }
                    }}.onSuccess{(data,msg)->output=data;text=msg}.onFailure{error=true}
                    busy=false
                }}){Text("اجرا")}
            }
            if(busy)Working();if(error)ErrorText()
            text?.let{CopyResult(it)}
            output?.let{data->data.preview?.let{Preview(it)};Text("حجم خروجی: "+data.bytes.size+" بایت");ExportButton(data,!busy)}
        }
    }
}
private object TextPdfTool:RichToolEntry{
    override val id="baios.pdf-text-document";override val title="ساخت PDF از متن"
    override val description="تولید یک برگه PDF از متن فارسی یا لاتین"
    override val category=ToolGroup.PDF;override val source="baios:android-native"
    override val instructionsFa="متن را وارد کنید؛ یک صفحه A4 ساخته می‌شود. اگر متن در صفحه جا نشود، اندازه متن را کمتر کنید؛ خروجی را پیش از استفاده بررسی کنید."
    @Composable override fun Content(){
        val scope=rememberCoroutineScope();var value by remember{mutableStateOf("")};var output by remember{mutableStateOf<ExportData?>(null)}
        var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf(false)}
        Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
            OutlinedTextField(value,{value=it.take(1800);output=null},label={Text("متن سند")},minLines=5,maxLines=12,enabled=!busy,modifier=Modifier.fillMaxWidth())
            Button(enabled=!busy&&value.isNotBlank(),onClick={scope.launch{
                busy=true;error=false;output=null;val captured=value
                runCatching{withContext(Dispatchers.Default){
                    val paint=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK;textSize=16f}
                    val layout=StaticLayout.Builder.obtain(captured,0,captured.length,paint,523).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
                    require(layout.height<=770)
                    val doc=PdfDocument()
                    val bytes=try{val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,1).create());page.canvas.drawColor(Color.WHITE);page.canvas.save();page.canvas.translate(36f,36f);layout.draw(page.canvas);page.canvas.restore();doc.finishPage(page);ByteArrayOutputStream().use{doc.writeTo(it);it.toByteArray()}}finally{doc.close()}
                    ExportData(bytes,"application/pdf","baios-text.pdf")
                }}.onSuccess{output=it}.onFailure{error=true};busy=false
            }}){Text("ساخت سند")}
            if(busy)Working();if(error)Text("متن در یک صفحه جا نمی‌شود یا ساخت سند کامل نشد.",color=MaterialTheme.colorScheme.error)
            output?.let{Text("سند آماده ذخیره است.");ExportButton(it,!busy)}
        }
    }
}
object PdfExtras{
    val entries:List<RichToolEntry> = PdfExtraMode.entries.map{ExtraPdfTool(it)}+TextPdfTool
}
