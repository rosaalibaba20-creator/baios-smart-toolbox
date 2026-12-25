package ir.baios.toolbox.suite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter

object QrTool : CategorizedTool {
    override val id = "baios.qr-generator"
    override val title = "ساخت کد QR"
    override val description = "تولید تصویر QR از متن یا آدرس، کاملاً محلی"
    override val category = SuiteCategory.DIGITAL
    override val source = "zxing:core-3.5.3"
    override val instructionsFa = "متن یا پیوند را وارد کنید و «ساخت QR» را بزنید. کد حاصل روی صفحه نمایش داده می‌شود."
    override val keywords = listOf("QR", "بارکد", "کد", "پیوند")

    internal fun encode(text: String): BitMatrix {
        require(text.isNotBlank() && text.toByteArray(Charsets.UTF_8).size <= 1000)
        return QRCodeWriter().encode(text, BarcodeFormat.QR_CODE,1,1,
            mapOf(EncodeHintType.CHARACTER_SET to "UTF-8", EncodeHintType.MARGIN to 4))
    }

    @Composable override fun Content() {
        var text by remember { mutableStateOf("") }
        var matrix by remember { mutableStateOf<BitMatrix?>(null) }
        var error by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedTextField(text, { text=it.take(1000);matrix=null;error=false }, Modifier.fillMaxWidth(),
                label={Text("متن یا پیوند")}, minLines=2,maxLines=5)
            Button(onClick={runCatching{encode(text)}.onSuccess{matrix=it;error=false}.onFailure{matrix=null;error=true}},
                enabled=text.isNotBlank()) { Text("ساخت QR") }
            if(error) Text("متن خالی یا بیش از حد مجاز است.", color=MaterialTheme.colorScheme.error)
            matrix?.let { qr ->
                Canvas(Modifier.fillMaxWidth().aspectRatio(1f).background(Color.White).semantics { contentDescription="کد QR تولید شده" }) {
                    val cell=size.width/qr.width
                    for(y in 0 until qr.height) for(x in 0 until qr.width) if(qr[x,y]) {
                        val left=kotlin.math.floor(x*cell); val top=kotlin.math.floor(y*cell)
                        val right=kotlin.math.floor((x+1)*cell); val bottom=kotlin.math.floor((y+1)*cell)
                        drawRect(Color.Black,Offset(left,top),Size(right-left,bottom-top))
                    }
                }
            }
        }
    }
}
