package ir.baios.toolbox.topics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.ui.AuroraPalette

private val TopicsCard = AuroraPalette.ReadingPanel
private val TopicsInset = AuroraPalette.Inset
private val TopicsAccent = AuroraPalette.Lime
private val TopicsText = AuroraPalette.Text
private val TopicsMuted = AuroraPalette.Muted
private val TopicsSoft = AuroraPalette.PaleLime
private val TopicsWarn = Color(0xFFFFD180)

/**
 * Local-only screen for «موضوع‌ها و پیام‌های مدیر».
 * - Zero real messages, zero automatic notifications, zero calls, zero payments,
 *   zero shop connections, zero server uploads.
 * - Personal (LIFE) and business (BUSINESS) selections are kept completely separate.
 * - Every manager message carries a clear «نمایشی» badge.
 */
class TopicsMessagesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                TopicsMessagesScreen(onBack = { finish() })
            }
        }
    }
}

@Composable
private fun TopicsMessagesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var room by remember { mutableStateOf(AppRoom.LIFE) }
    var selectedIds by remember(room) { mutableStateOf(LocalTopicsStore.loadSelected(context, room)) }
    var filterTopicId by remember(room) { mutableStateOf(TOPICS_FILTER_ALL) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val topics = remember(room) { TopicsMessagesOps.topicsFor(room) }
    val activeSelected = remember(room, selectedIds) {
        selectedIds.intersect(topics.map { it.id }.toSet())
    }
    val visibleMessages = remember(room, activeSelected, filterTopicId) {
        TopicsMessagesOps.messagesFor(room, activeSelected, filterTopicId)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "موضوع‌ها و پیام‌های مدیر",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TopicsText
                    )
                    Text(
                        "انتخاب موضوع‌ها روی گوشی · همه پیام‌ها نمایشی هستند",
                        fontSize = 12.sp,
                        color = TopicsMuted
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = TopicsSoft)
                }
            }

            // Room switcher: personal and business stay completely separate.
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppRoom.entries.forEach { target ->
                    val active = room == target
                    FilterChip(
                        selected = active,
                        onClick = {
                            room = target
                            feedback = null
                        },
                        label = {
                            Text(
                                if (target == AppRoom.LIFE) "شخصی" else "کسب‌وکار",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TopicsAccent,
                            selectedLabelColor = AuroraPalette.OnLime,
                            containerColor = TopicsCard,
                            labelColor = TopicsText
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Clear local-only / demo banner.
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = TopicsCard),
                border = BorderStroke(1.dp, TopicsWarn.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "فقط محلی و نمایشی",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TopicsWarn
                    )
                    Text(
                        "هیچ پیام واقعی، اعلان خودکار، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور وجود ندارد. انتخاب‌های فضای شخصی و کسب‌وکار کاملاً جدا ذخیره می‌شوند.",
                        fontSize = 12.sp,
                        color = TopicsText,
                        lineHeight = 20.sp
                    )
                }
            }

            // Summary counts + select all / clear all buttons.
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = TopicsCard),
                border = BorderStroke(1.dp, AuroraPalette.Rim),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryBox(
                            title = "موضوع‌های انتخاب‌شده",
                            value = "${TopicsMessagesOps.countFa(activeSelected.size)} از ${TopicsMessagesOps.countFa(topics.size)}",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryBox(
                            title = "پیام‌های نمایشی",
                            value = TopicsMessagesOps.countFa(visibleMessages.size),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                selectedIds = LocalTopicsStore.selectAll(context, room)
                                filterTopicId = TOPICS_FILTER_ALL
                                feedback = "همه موضوع‌های ${room.titleFa} روی گوشی انتخاب شدند."
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TopicsAccent,
                                contentColor = AuroraPalette.OnLime
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("انتخاب همه", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                selectedIds = LocalTopicsStore.clearAll(context, room)
                                filterTopicId = TOPICS_FILTER_ALL
                                feedback = "همه انتخاب‌های ${room.titleFa} لغو شدند."
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("لغو همه", color = TopicsText)
                        }
                    }
                    feedback?.let { msg ->
                        Text(msg, fontSize = 12.sp, color = TopicsSoft)
                    }
                }
            }

            // Topic toggles list.
            Text(
                "موضوع‌های ${room.titleFa}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TopicsSoft
            )
            topics.forEach { topic ->
                val isSelected = topic.id in activeSelected
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = TopicsCard),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) TopicsAccent.copy(alpha = 0.65f) else AuroraPalette.Rim
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                topic.titleFa,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TopicsText
                            )
                            Text(
                                topic.summaryFa,
                                fontSize = 12.sp,
                                color = TopicsMuted,
                                lineHeight = 18.sp
                            )
                        }
                        Switch(
                            checked = isSelected,
                            onCheckedChange = {
                                val next = LocalTopicsStore.toggleTopic(context, room, topic.id)
                                selectedIds = next
                                if (filterTopicId == topic.id && topic.id !in next) {
                                    filterTopicId = TOPICS_FILTER_ALL
                                }
                                feedback = if (topic.id in next) {
                                    "موضوع «${topic.titleFa}» روشن شد."
                                } else {
                                    "موضوع «${topic.titleFa}» لغو شد."
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AuroraPalette.OnLime,
                                checkedTrackColor = TopicsAccent,
                                uncheckedThumbColor = TopicsText,
                                uncheckedTrackColor = TopicsInset
                            )
                        )
                    }
                }
            }

            // Manager demo messages section.
            Text(
                "پیام‌های نمایشی مدیر",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TopicsSoft
            )

            if (activeSelected.isNotEmpty()) {
                val activeTopics = topics.filter { it.id in activeSelected }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filterTopicId == TOPICS_FILTER_ALL,
                            onClick = { filterTopicId = TOPICS_FILTER_ALL },
                            label = { Text("همه انتخاب‌شده‌ها") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TopicsAccent,
                                selectedLabelColor = AuroraPalette.OnLime,
                                containerColor = TopicsCard,
                                labelColor = TopicsText
                            )
                        )
                    }
                    items(activeTopics, key = { it.id }) { topic ->
                        FilterChip(
                            selected = filterTopicId == topic.id,
                            onClick = { filterTopicId = topic.id },
                            label = { Text(topic.titleFa) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TopicsAccent,
                                selectedLabelColor = AuroraPalette.OnLime,
                                containerColor = TopicsCard,
                                labelColor = TopicsText
                            )
                        )
                    }
                }
            }

            if (activeSelected.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TopicsCard),
                    border = BorderStroke(1.dp, AuroraPalette.Rim),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "هنوز موضوعی انتخاب نشده است",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TopicsText
                        )
                        Text(
                            "تا وقتی خودت موضوعی را روشن نکنی، هیچ پیامی نمایش داده نمی‌شود. یکی از موضوع‌های بالا را انتخاب کن تا پیام‌های «نمایشی» همان موضوع را ببینی.",
                            fontSize = 13.sp,
                            color = TopicsMuted,
                            lineHeight = 20.sp
                        )
                    }
                }
            } else if (visibleMessages.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = TopicsCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "برای فیلتر انتخاب‌شده پیام نمایشی وجود ندارد.",
                        fontSize = 13.sp,
                        color = TopicsMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleMessages.forEach { msg ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = TopicsCard),
                        border = BorderStroke(1.dp, AuroraPalette.Rim),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = TopicsWarn.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        "نمایشی",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TopicsWarn,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    "${TopicsMessagesOps.topicTitle(room, msg.topicId)} · ${msg.jalaliDateFa}",
                                    fontSize = 11.sp,
                                    color = TopicsMuted
                                )
                            }
                            Text(
                                msg.titleFa,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TopicsText
                            )
                            Text(
                                msg.bodyFa,
                                fontSize = 13.sp,
                                color = TopicsText.copy(alpha = 0.90f),
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBox(title: String, value: String, modifier: Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TopicsInset,
        modifier = modifier
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, fontSize = 11.sp, color = TopicsMuted)
            Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TopicsSoft)
        }
    }
}
