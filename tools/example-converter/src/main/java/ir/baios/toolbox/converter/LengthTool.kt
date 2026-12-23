package ir.baios.toolbox.converter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
        val normalized = value.map { ch ->
            when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch - '۰')).toChar()
                in '٠'..'٩' -> ('0'.code + (ch - '٠')).toChar()
                '٫' -> '.'
                else -> ch
            }
        }.joinToString("")
        val result = normalized.trim().toDoubleOrNull()?.let { LengthConverter.metersToCentimeters(it) }
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(description, style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("متر") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = value.isNotBlank() && result == null
            )
            Text(
                when {
                    value.isBlank() -> "مقدار را وارد کنید"
                    result == null -> "عدد معتبر وارد کنید"
                    else -> "${result} سانتی‌متر"
                },
                style = MaterialTheme.typography.headlineSmall
            )
        }
    }
}
