package ir.baios.toolbox.media

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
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
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

internal fun <T> withPdf(resolver:ContentResolver,uri:Uri,operation:(PdfRenderer)->T):T{
    val size=resolver.sizeOf(uri);require(size==null||size<=80L*1024L*1024L)
    val fd=resolver.openFileDescriptor(uri,"r")?:error("file")
    val renderer=try { require(fd.statSize<0 || fd.statSize<=80L*1024L*1024L); PdfRenderer(fd) } catch(e:Throwable){runCatching{fd.close()};throw e}
    return renderer.use{operation(it)}
}
internal fun renderPage(renderer:PdfRenderer,index:Int,maxSide:Int=1600):Bitmap{
    require(index in 0 until renderer.pageCount)
    return renderer.openPage(index).use{page->
        val s=minOf(maxSide.toFloat()/page.width,maxSide.toFloat()/page.height)
        val b=newBitmap((page.width*s).roundToInt().coerceAtLeast(1),(page.height*s).roundToInt().coerceAtLeast(1))
        b.eraseColor(Color.WHITE);page.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);b
    }
}
internal fun createPdf(images:List<Bitmap>,filename:String):ExportData{
    require(images.size in 1..8);val bytes=ByteArrayOutputStream().use { stream->
        val doc=PdfDocument();try{images.forEachIndexed{i,b->
            val info=PdfDocument.PageInfo.Builder(595,842,i+1).create();val page=doc.startPage(info);page.canvas.drawColor(Color.WHITE)
            val scale=minOf(555f/b.width,802f/b.height);val w=b.width*scale;val h=b.height*scale
            val l=(595-w)/2;val t=(842-h)/2
            page.canvas.drawBitmap(b,null,RectF(l,t,l+w,t+h),Paint(Paint.FILTER_BITMAP_FLAG));doc.finishPage(page)
        };doc.writeTo(stream)}finally{doc.close()};stream.toByteArray()
    };require(bytes.size<=40*1024*1024);return ExportData(bytes,"application/pdf",filename)
}
internal enum class PdfMode(val slug:String,val fa:String,val desc:String,val hint:String){
    READ("reader","نمایش PDF","نمایش صفحه‌های سند به صورت محلی","فایل PDF را انتخاب کنید؛ شماره صفحه را وارد و نمایش را بزنید."),
    IMAGE("page-image","PDF به تصویر","تبدیل یک صفحه سند به PNG","شماره یک صفحه را مشخص و تصویر خروجی را ذخیره کنید."),
    RASTER("raster-range","استخراج تصویری صفحات PDF","ساخت PDF تازه از حداکثر ۸ صفحه انتخابی","صفحه آغاز و پایان را مشخص کنید. نسخه خروجی فقط تصویر صفحات است و متن قابل جست‌وجو، فرم و پیوندها حفظ نمی‌شوند.")
}
internal class PdfTool(private val mode:PdfMode):RichToolEntry{
    override val id="baios.pdf-"+mode.slug;override val title=mode.fa;override val description=mode.desc;override val instructionsFa=mode.hint+" فایل اولیه تغییر نمی‌کند."
    override val category=ToolGroup.PDF;override val source="omni:feature-reference; android-native PdfRenderer"
    @Composable override fun Content(){
        val resolver=LocalContext.current.contentResolver;val scope=rememberCoroutineScope()
        var file by remember{mutableStateOf<Uri?>(null)};var count by remember{mutableStateOf(0)};var start by remember{mutableStateOf("1")};var end by remember{mutableStateOf("1")}
        var preview by remember{mutableStateOf<Bitmap?>(null)};var result by remember{mutableStateOf<ExportData?>(null)}
        var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf(false)}
        val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
            if(uri!=null)scope.launch{busy=true;error=false;count=0;preview=null;result=null
                runCatching{withContext(Dispatchers.IO){withPdf(resolver,uri){it.pageCount}}}.onSuccess{count=it;file=uri;start="1";end="1"}.onFailure{file=null;error=true};busy=false}
        }
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Button(enabled=!busy,onClick={pick.launch(arrayOf("application/pdf"))}){Text("انتخاب سند PDF")}
            if(file!=null&&count>0){
                Text("تعداد صفحات: $count")
                NumericField("شماره صفحه آغاز",start,enabled=!busy){start=it;preview=null;result=null}
                if(mode==PdfMode.RASTER)NumericField("صفحه پایان",end,enabled=!busy){end=it;result=null}
                Button(enabled=!busy,onClick={scope.launch{
                    busy=true;error=false;preview=null;result=null;val uri=file!!;val from=start;val to=end
                    runCatching{withContext(Dispatchers.IO){
                        withPdf(resolver,uri){renderer->
                            val a=whole(from,1,renderer.pageCount)-1
                            if(mode==PdfMode.RASTER){val b=whole(to,1,renderer.pageCount)-1;require(b>=a&&b-a<8);null to createPdf((a..b).map{renderPage(renderer,it)},"baios-selected-pages.pdf")}
                            else{val bitmap=renderPage(renderer,a);bitmap to if(mode==PdfMode.IMAGE)encode(bitmap,"PNG") else null}
                        }
                    }}.onSuccess{(img,out)->preview=img;result=out}.onFailure{error=true};busy=false
                }}){Text(if(mode==PdfMode.READ)"نمایش صفحه" else "ایجاد خروجی")}
            }
            if(busy)Working();if(error)ErrorText()
            preview?.let{Preview(it,"پیش‌نمایش صفحه سند")};result?.let{Text("حجم خروجی: "+it.bytes.size+" بایت");ExportButton(it,!busy)}
        }
    }
}
internal object ImagesPdfTool:RichToolEntry{
    override val id="baios.pdf-images";override val title="چند عکس به PDF";override val description="ساخت یک سند PDF از ۱ تا ۸ عکس";override val category=ToolGroup.PDF
    override val source="omni:feature-reference; Android PdfDocument";override val instructionsFa="تصاویر را به ترتیب دلخواه انتخاب و PDF تازه را ذخیره کنید. هر تصویر روی یک صفحه A4، با حفظ نسبت ابعاد قرار می‌گیرد."
    @Composable override fun Content(){
        val resolver=LocalContext.current.contentResolver;val scope=rememberCoroutineScope();var result by remember{mutableStateOf<ExportData?>(null)};var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf(false)}
        val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()){uris->
            if(uris.isNotEmpty())scope.launch{busy=true;error=false;result=null
                runCatching{withContext(Dispatchers.IO){require(uris.size in 1..8);createPdf(uris.map{readImage(resolver,it,1200).bitmap},"baios-photos.pdf")}}.onSuccess{result=it}.onFailure{error=true};busy=false}
        }
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Button(enabled=!busy,onClick={pick.launch(arrayOf("image/*"))}){Text("انتخاب عکس‌ها")}
            if(busy)Working();if(error)ErrorText();result?.let{Text("PDF آماده ذخیره است.");ExportButton(it,!busy)}
        }
    }
}
