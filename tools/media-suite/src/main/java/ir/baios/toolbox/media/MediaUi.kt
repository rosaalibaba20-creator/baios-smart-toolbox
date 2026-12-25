package ir.baios.toolbox.media

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun normalizeNumber(s:String):String=s.map{c->when(c){in '۰'..'۹'->('0'.code+(c-'۰')).toChar();in '٠'..'٩'->('0'.code+(c-'٠')).toChar();else->c}}.joinToString("")
internal fun whole(s:String,min:Int,max:Int):Int=(normalizeNumber(s.trim()).toIntOrNull()?:error("number")).also{require(it in min..max)}

@Composable
internal fun NumericField(label:String,value:String,enabled:Boolean=true,onChange:(String)->Unit) {
    OutlinedTextField(value,{onChange(it.take(12))},Modifier.fillMaxWidth(),label={Text(label)},singleLine=true,enabled=enabled,
        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
}
@Composable
internal fun Preview(bitmap:android.graphics.Bitmap,description:String="پیش‌نمایش تصویر") {
    Image(bitmap.asImageBitmap(),contentDescription=description,modifier=Modifier.fillMaxWidth().heightIn(max=330.dp),contentScale=ContentScale.Fit)
}
@Composable
internal fun ExportButton(data:ExportData, enabled:Boolean=true) {
    val resolver=LocalContext.current.contentResolver;val scope=rememberCoroutineScope()
    var status by remember(data){mutableStateOf("")};var busy by remember(data){mutableStateOf(false)}
    fun write(uri:Uri?) { if(uri!=null)scope.launch {
        busy=true;status=""
        status=runCatching { withContext(Dispatchers.IO) { resolver.openOutputStream(uri)?.use{it.write(data.bytes)}?:error("file") } }
            .fold({"نسخه جدید ذخیره شد."},{"ذخیره‌سازی کامل نشد."})
        busy=false
    } }
    val png=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png"),::write)
    val jpeg=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg"),::write)
    val webp=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/webp"),::write)
    val pdf=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf"),::write)
    val zip=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip"),::write)
    val wav=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav"),::write)
    val m4a=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/mp4"),::write)
    val mp4=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4"),::write)
    Button(enabled=enabled&&!busy,onClick={
        when(data.mime){"image/jpeg"->jpeg.launch(data.filename);"image/webp"->webp.launch(data.filename);"application/pdf"->pdf.launch(data.filename);"application/zip"->zip.launch(data.filename);"audio/wav"->wav.launch(data.filename);"audio/mp4"->m4a.launch(data.filename);"video/mp4"->mp4.launch(data.filename);else->png.launch(data.filename)}
    }){Text("ذخیره نسخه جدید")}
    if(status.isNotEmpty())Text(status,style=MaterialTheme.typography.bodyMedium)
}
@Composable
internal fun CopyResult(text:String){
    val clipboard=LocalClipboardManager.current;var copied by remember(text){mutableStateOf(false)}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)){
        SelectionContainer{Text(text,style=MaterialTheme.typography.bodyLarge)}
        OutlinedButton(onClick={clipboard.setText(AnnotatedString(text));copied=true},enabled=text.isNotBlank()){Text(if(copied)"کپی شد" else "کپی نتیجه")}
    }
}
@Composable internal fun Working(){CircularProgressIndicator();Text("در حال پردازش محلی…")}
@Composable internal fun ErrorText(){Text("پردازش انجام نشد؛ فرمت، اندازه فایل و ورودی‌ها را بررسی کنید.",color=MaterialTheme.colorScheme.error)}
