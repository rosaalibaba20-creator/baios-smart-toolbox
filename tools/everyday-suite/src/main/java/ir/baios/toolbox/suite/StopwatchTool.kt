package ir.baios.toolbox.suite

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Locale

object StopwatchTool : CategorizedTool {
    override val id = "baios.stopwatch"
    override val title = "کرنومتر"
    override val description = "اندازه‌گیری مدت زمان با شروع، توقف و بازنشانی"
    override val category = SuiteCategory.TIME
    override val source = "baios:original"
    override val instructionsFa = "برای اندازه‌گیری زمان، شروع را بزنید؛ مکث و بازنشانی در اختیار شماست. کرنومتر فقط در این صفحه فعال است."
    override val keywords = listOf("زمان", "کرنومتر", "توقف", "تایمر")
    internal fun display(millis: Long): String = String.format(Locale.ROOT,"%02d:%02d:%02d.%01d",
        millis/3600000,(millis/60000)%60,(millis/1000)%60,(millis/100)%10)

    @Composable override fun Content() {
        var running by remember { mutableStateOf(false) }
        var started by remember { mutableStateOf(0L) }
        var accumulated by remember { mutableStateOf(0L) }
        var shown by remember { mutableStateOf(0L) }
        LaunchedEffect(running) {
            while(running) {
                shown=accumulated+SystemClock.elapsedRealtime()-started
                delay(100)
            }
        }
        Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.fillMaxWidth().padding(30.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(display(shown),style=MaterialTheme.typography.headlineLarge,color=MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Button(onClick={
                    if(running){accumulated+=SystemClock.elapsedRealtime()-started;shown=accumulated;running=false}
                    else{started=SystemClock.elapsedRealtime();running=true}
                },modifier=Modifier.weight(1f)){Text(if(running)"توقف" else "شروع")}
                OutlinedButton(onClick={running=false;accumulated=0;shown=0},modifier=Modifier.weight(1f)){Text("بازنشانی")}
            }
            Text("کرنومتر فقط در این صفحه فعال است.",style=MaterialTheme.typography.bodyMedium)
        }
    }
}
