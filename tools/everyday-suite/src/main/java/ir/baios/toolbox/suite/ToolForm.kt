package ir.baios.toolbox.suite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ir.baios.toolbox.api.ToolEntry

enum class SuiteCategory(val label: String) {
    TEXT("متن"), LIST("فهرست"), MATH("محاسبات"), LIFE("روزمره و مالی"),
    TIME("زمان و تاریخ"), DIGITAL("دیجیتال"), DESIGN("رنگ و طراحی"), DATA("جدول و داده"),
    CONVERT("تبدیل واحد")
}

enum class FieldKind { TEXT, MULTILINE, NUMBER, CHOICE }
data class ToolField(val label: String, val example: String, val kind: FieldKind, val options: List<String> = emptyList()) {
    val initial: String get() = if (kind == FieldKind.CHOICE) options.first() else ""
}

interface CategorizedTool : ToolEntry {
    val category: SuiteCategory
    val source: String
    val keywords: List<String> get() = listOf(category.label)
}

class SuiteTool internal constructor(
    override val id: String,
    override val title: String,
    override val description: String,
    override val category: SuiteCategory,
    override val source: String,
    internal val fields: List<ToolField>,
    internal val sampleExpected: String?,
    private val compute: (Inputs) -> String
) : CategorizedTool {
    internal fun calculate(values: List<String>): String {
        require(values.size == fields.size)
        values.forEachIndexed { index, value ->
            require(value.length <= if (fields[index].kind == FieldKind.MULTILINE) 20000 else 512)
            if (fields[index].kind == FieldKind.CHOICE) require(value in fields[index].options)
        }
        val result = compute(Inputs(values))
        require(result.length <= 100000)
        return result
    }

    @Composable
    override fun Content() {
        // Inputs and outputs are not saved to the application database or preferences.
        var values by remember(id) { mutableStateOf(fields.map { it.initial }) }
        var result by remember(id) { mutableStateOf<String?>(null) }
        var error by remember(id) { mutableStateOf(false) }
        var copied by remember(id) { mutableStateOf(false) }
        val clipboard = LocalClipboardManager.current
        fun set(index: Int, value: String) {
            val limit = if (fields[index].kind == FieldKind.MULTILINE) 20000 else 512
            values = values.toMutableList().also { it[index] = value.take(limit) }
            result = null
            error = false
            copied = false
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    fields.forEachIndexed { index, field ->
                        if (field.kind == FieldKind.CHOICE) {
                            ChoiceInput(field.label, values[index], field.options) { set(index, it) }
                        } else {
                            OutlinedTextField(
                                value = values[index],
                                onValueChange = { set(index, it) },
                                label = { Text(field.label) },
                                placeholder = { Text(field.example.lines().first().take(45)) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = field.kind != FieldKind.MULTILINE,
                                minLines = if (field.kind == FieldKind.MULTILINE) 3 else 1,
                                maxLines = if (field.kind == FieldKind.MULTILINE) 8 else 1,
                                keyboardOptions = KeyboardOptions(keyboardType = if (field.kind == FieldKind.NUMBER) KeyboardType.Decimal else KeyboardType.Text),
                                shape = RoundedCornerShape(15.dp)
                            )
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    copied = false
                    runCatching { calculate(values) }.onSuccess { result = it; error = false }
                        .onFailure { result = null; error = true }
                }, modifier = Modifier.weight(1f)) { Text("اجرا") }
                OutlinedButton(onClick = { values = fields.map { it.initial }; result = null; error = false; copied = false },
                    modifier = Modifier.weight(1f)) { Text("پاک کردن") }
            }
            if (error) Text("ورودی نامعتبر، ناقص یا بیش از حد مجاز است.", color = MaterialTheme.colorScheme.error)
            result?.let { output ->
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("نتیجه", style = MaterialTheme.typography.labelLarge)
                        SelectionContainer { Text(output.ifEmpty { "نتیجه خالی است" }, style = MaterialTheme.typography.bodyLarge) }
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(output)); copied = true },
                            enabled = output.isNotEmpty()) { Text(if (copied) "کپی شد" else "کپی نتیجه") }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChoiceInput(label: String, value: String, options: List<String>, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(value + "  ▾") }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(option) }, onClick = { expanded = false; onSelected(option) })
                }
            }
        }
    }
}
