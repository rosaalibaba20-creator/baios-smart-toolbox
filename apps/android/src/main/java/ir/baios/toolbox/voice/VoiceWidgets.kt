package ir.baios.toolbox.voice

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.nava.navaRaised

/** Small Nava widgets used by the voice screen. */
@Composable
internal fun NavaIconButton(emoji: String, label: String, onClick: () -> Unit) {
        Box(
            Modifier
                .size(42.dp)
                .navaRaised(99)
                .semantics { contentDescription = label; role = Role.Button }
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) { Text(emoji, fontSize = 18.sp) }
    }

    @Composable
internal fun NavaChip(
        emoji: String,
        label: String,
        modifier: Modifier = Modifier,
        onClick: () -> Unit
    ) {
        Row(
            modifier
                .navaGlass(99)
                .semantics { contentDescription = label; role = Role.Button }
                .clickable { onClick() }
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(emoji, fontSize = 15.sp)
            Spacer(Modifier.width(7.dp))
            Text(label, fontSize = 13.sp, color = Nava.OnSurface, maxLines = 1)
        }
    }

    @Composable
internal fun NavaTile(
        emoji: String,
        title: String,
        subtitle: String,
        active: Boolean,
        accent: Color,
        modifier: Modifier,
        onClick: () -> Unit
    ) {
        Column(
            modifier
                .navaRaised(24)
                .semantics {
                    contentDescription = title
                    role = Role.Button
                    selected = active
                }
                .clickable { onClick() }
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(emoji, fontSize = 22.sp)
                Box(
                    Modifier
                        .size(11.dp)
                        .background(
                            if (active) Nava.PrimaryContainer else Color(0xFF6B6655),
                            CircleShape
                        )
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                title, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = Nava.OnSurface
            )
            Text(subtitle, fontSize = 12.sp, color = accent)
        }
    }

    /** Equaliser bars inside the lime orb, pulsing while listening. */
    @Composable
internal fun EqBars(active: Boolean) {
        val transition = rememberInfiniteTransition(label = "eq")
        val pulse by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eq-pulse"
        )
        val heights = listOf(20, 32, 24, 32, 16)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            heights.forEachIndexed { index, base ->
                val scale = if (active) {
                    val phase = ((pulse + index * 0.13f) % 1f)
                    0.45f + 0.55f * phase
                } else 0.35f
                Box(
                    Modifier
                        .width(6.dp)
                        .height((base * scale).dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Nava.OnPrimaryContainer)
                )
            }
        }
    }

/** Approved assistant microphone states: green waves when ready to
 *  record, red slash when off. Size/layout stay with the caller. */
internal object MicState {
    fun ready(listening: Boolean, sessionActive: Boolean): Boolean =
        listening || sessionActive
}
