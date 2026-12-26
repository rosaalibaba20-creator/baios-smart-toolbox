package ir.baios.toolbox.converter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.baios.toolbox.api.ToolEntry

object LengthTool : ToolEntry {
    override val id = "baios.length-converter"
    override val title = "مبدل طول"
    override val description = "تبدیل متر به سانتی‌متر"

    @Composable
    override fun Content() {
        var value by rememberSaveable { mutableStateOf("") }
        var copied by rememberSaveable { mutableStateOf(false) }
        val clipboard = LocalClipboardManager.current
        val normalized = value.map { ch ->
            when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch - '۰')).toChar()
                in '٠'..'٩' -> ('0'.code + (ch - '٠')).toChar()
                '٫' -> '.'
                else -> ch
            }
        }.joinToString("")
        val result = normalized.trim().toDoubleOrNull()?.let { LengthConverter.metersToCentimeters(it) }
        val hasError = value.isNotBlank() && result == null
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("مقدار ورودی", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it; copied = false },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("متر") },
                        placeholder = { Text("مثلاً ۲٫۵") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = hasError,
                        shape = RoundedCornerShape(16.dp),
                        supportingText = { if (hasError) Text("عدد معتبر وارد کنید.") }
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF55385F), Color(0xFF21204B), Color(0xFF173B52))))
                    .border(1.5.dp, Brush.linearGradient(listOf(Color(0xFFFFC58C), Color(0xFFB88CFF), Color(0xFF56DDEA))), RoundedCornerShape(24.dp))
            ) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("نتیجه", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFD580))
                    Text(result?.toString()?.removeSuffix(".0") ?: "—", style = MaterialTheme.typography.headlineLarge)
                    Text("سانتی‌متر", style = MaterialTheme.typography.bodyLarge)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (result != null) {
                            clipboard.setText(AnnotatedString(result.toString().removeSuffix(".0")))
                            copied = true
                        }
                    },
                    enabled = result != null,
                    modifier = Modifier.weight(1f)
                ) { Text(if (copied) "کپی شد" else "کپی نتیجه") }
                OutlinedButton(
                    onClick = { value = ""; copied = false },
                    enabled = value.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) { Text("پاک کردن") }
            }
        }
    }
}
