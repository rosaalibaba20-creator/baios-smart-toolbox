package ir.baios.toolbox.nava

import ir.baios.toolbox.ui.AuroraPalette
import ir.baios.toolbox.ui.AuroraAtmosphere

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val AuroraGold = AuroraPalette.Gold
private val AuroraLime = AuroraPalette.Lime
private val AuroraInk = AuroraPalette.Ink
private val AuroraText = AuroraPalette.Text
private val AuroraMuted = AuroraPalette.Muted

@Composable
internal fun AuroraBackdrop(night: Boolean, modifier: Modifier = Modifier) =
    AuroraAtmosphere(modifier, night)

@Composable
internal fun AuroraMenuTrigger(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(48.dp).clip(RoundedCornerShape(17.dp))
        .background(Color.White.copy(alpha=.09f))
        .border(1.dp,Color.White.copy(alpha=.23f),RoundedCornerShape(17.dp))
        .clickable(role = Role.Button,onClick=onClick)
        .semantics { contentDescription="باز کردن منوی شیشه‌ای" }
        .testTag("aurora-menu-open"), contentAlignment=Alignment.Center) {
        AuroraLineIcon("menu", AuroraText)
    }
}

@Composable
internal fun AuroraGlassMenu(
    items: List<AuroraMenuItem>,
    selectedId: String,
    roomTitle: String,
    night: Boolean,
    onNightChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = auroraFilter(items, query)
    Dialog(onDismissRequest=onDismiss, properties=DialogProperties(usePlatformDefaultWidth=false)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal=20.dp, vertical=20.dp),
                contentAlignment=Alignment.Center) {
                val panelShape=RoundedCornerShape(34.dp)
                Column(Modifier.widthIn(max=420.dp).fillMaxWidth().heightIn(max=maxHeight)
                    .shadow(26.dp,panelShape,clip=false).clip(panelShape)
                    .background(Brush.verticalGradient(if(night)
                        listOf(Color(0xEB332C49),Color(0xED171522))
                        else listOf(Color(0xD05D414D),Color(0xDD422C36),Color(0xEB291C25))))
                    .border(1.dp,Brush.linearGradient(listOf(Color.White.copy(alpha=.56f),Color.White.copy(alpha=.15f),AuroraGold.copy(alpha=.35f))),panelShape)
                    .verticalScroll(rememberScrollState()).padding(18.dp)
                    .testTag("aurora-menu-panel"),
                    verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(11.dp)) {
                        Box(Modifier.size(50.dp).clip(RoundedCornerShape(17.dp))
                            .background(Brush.linearGradient(listOf(AuroraGold,AuroraLime))),
                            contentAlignment=Alignment.Center) { AuroraLineIcon("orbit",AuroraInk) }
                        Column(Modifier.weight(1f)) {
                            Text("بایوس",color=AuroraText,fontSize=24.sp,fontWeight=FontWeight.Bold)
                            Text("AURORA  •  دستیار زندگی",color=AuroraMuted,fontSize=11.sp)
                        }
                        Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha=.13f))
                            .clickable(role=Role.Button,onClick=onDismiss)
                            .semantics { contentDescription="بستن منو" }.testTag("aurora-menu-close"),
                            contentAlignment=Alignment.Center) { AuroraLineIcon("close",AuroraText) }
                    }
                    OutlinedTextField(value=query,onValueChange={query=it},singleLine=true,
                        leadingIcon={AuroraLineIcon("search",AuroraMuted)},
                        placeholder={Text("جست‌وجو در مقصدها",color=AuroraMuted,fontSize=13.sp)},
                        colors=OutlinedTextFieldDefaults.colors(
                            focusedTextColor=AuroraText,unfocusedTextColor=AuroraText,
                            cursorColor=AuroraLime,focusedBorderColor=AuroraLime,
                            unfocusedBorderColor=Color.White.copy(alpha=.24f),
                            focusedContainerColor=Color.Black.copy(alpha=.13f),
                            unfocusedContainerColor=Color.Black.copy(alpha=.13f)),
                        shape=RoundedCornerShape(21.dp), modifier=Modifier.fillMaxWidth().testTag("aurora-search"))
                    // Night control stays above the destinations: below the full
                    // list it fell off screen and taps never reached the switch.
                    Row(Modifier.fillMaxWidth().heightIn(min=52.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .clickable(role=Role.Switch) { onNightChange(!night) }
                        .padding(horizontal=8.dp),
                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp)) {
                        AuroraLineIcon("moon",AuroraGold)
                        Text("نمای شب همه صفحه‌ها",color=AuroraText,fontSize=14.sp,modifier=Modifier.weight(1f))
                        Switch(checked=night,onCheckedChange=onNightChange,
                            modifier=Modifier.testTag("aurora-night"),
                            colors=SwitchDefaults.colors(checkedThumbColor=AuroraInk,checkedTrackColor=AuroraLime))
                    }
                    if (shown.isEmpty()) Text("مقصدی پیدا نشد",color=AuroraMuted,modifier=Modifier.padding(12.dp))
                    shown.groupBy { it.section }.forEach { (section, group) ->
                        Text(section,color=AuroraMuted,fontSize=12.sp,
                            fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=6.dp,start=8.dp))
                        group.forEach { item ->
                            val active=item.id==selectedId
                            val shape=RoundedCornerShape(19.dp)
                            Row(Modifier.fillMaxWidth().heightIn(min=50.dp).clip(shape)
                                .background(if(active) Color.White.copy(alpha=.16f) else Color.Transparent)
                                .then(if(active) Modifier.border(1.dp,Color.White.copy(alpha=.56f),shape) else Modifier)
                                .clickable(role=Role.Button) { onSelect(item.id) }
                                .semantics { selected = active }
                                .testTag("aurora-route-"+item.id).padding(horizontal=12.dp,vertical=7.dp),
                                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp)) {
                                AuroraLineIcon(item.icon,if(active) AuroraLime else AuroraText)
                                Text(item.title,color=AuroraText,fontSize=15.sp,
                                    fontWeight=if(active) FontWeight.Bold else FontWeight.Medium,
                                    modifier=Modifier.weight(1f))
                                if(active) Box(Modifier.size(8.dp).clip(CircleShape).background(AuroraLime))
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().size(1.dp).background(Color.White.copy(alpha=.18f)))
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(AuroraGold.copy(alpha=.17f)),
                            contentAlignment=Alignment.Center) { AuroraLineIcon("home",AuroraGold) }
                        Column(Modifier.weight(1f)) {
                            Text(roomTitle,color=AuroraText,fontSize=14.sp,fontWeight=FontWeight.Bold)
                            Text("فضای فعال  •  بدون تغییر اطلاعات",color=AuroraMuted,fontSize=11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AuroraLineIcon(id:String,color:Color) {
    Canvas(Modifier.size(25.dp)) {
        val z=size.width; val k=2.dp.toPx()
        fun l(x:Float,y:Float,a:Float,b:Float)=drawLine(color,Offset(z*x,z*y),Offset(z*a,z*b),k,StrokeCap.Round)
        fun c(x:Float,y:Float,r:Float)=drawCircle(color,z*r,Offset(z*x,z*y),style=Stroke(k))
        fun r(x:Float,y:Float,w:Float,h:Float)=drawRoundRect(color,Offset(z*x,z*y),Size(z*w,z*h),androidx.compose.ui.geometry.CornerRadius(z*.09f),style=Stroke(k))
        when(id){
            "menu"->{l(.2f,.28f,.8f,.28f);l(.2f,.5f,.68f,.5f);l(.2f,.72f,.8f,.72f)}
            "close"->{l(.27f,.27f,.73f,.73f);l(.73f,.27f,.27f,.73f)}
            "search"->{c(.43f,.43f,.26f);l(.63f,.63f,.83f,.83f)}
            "home"->{l(.12f,.45f,.5f,.13f);l(.5f,.13f,.88f,.45f);l(.22f,.39f,.22f,.85f);l(.78f,.39f,.78f,.85f);l(.22f,.85f,.78f,.85f);l(.43f,.85f,.43f,.62f);l(.57f,.85f,.57f,.62f)}
            "voice"->{r(.36f,.09f,.28f,.56f);l(.23f,.45f,.23f,.55f);l(.77f,.45f,.77f,.55f);l(.23f,.55f,.5f,.78f);l(.77f,.55f,.5f,.78f);l(.5f,.78f,.5f,.91f);l(.34f,.91f,.66f,.91f)}
            "pin"->{c(.5f,.43f,.31f);c(.5f,.43f,.10f);l(.29f,.66f,.5f,.89f);l(.71f,.66f,.5f,.89f)}
            "wallet"->{r(.15f,.25f,.7f,.55f);r(.61f,.42f,.24f,.20f)}
            "grid"->{for(x in listOf(.15f,.55f))for(y in listOf(.15f,.55f))r(x,y,.29f,.29f)}
            "orbit"->{c(.5f,.5f,.33f);c(.5f,.5f,.11f);c(.84f,.5f,.065f)}
            "clock"->{c(.5f,.5f,.36f);l(.5f,.25f,.5f,.53f);l(.5f,.53f,.67f,.63f)}
            "calendar"->{r(.15f,.23f,.70f,.63f);l(.15f,.42f,.85f,.42f);l(.31f,.14f,.31f,.31f);l(.69f,.14f,.69f,.31f);l(.32f,.60f,.66f,.60f)}
            "memory"->{r(.23f,.13f,.54f,.74f);l(.36f,.36f,.67f,.36f);l(.36f,.49f,.67f,.49f);l(.36f,.62f,.56f,.62f)}
            "brief"->{r(.12f,.33f,.76f,.53f);r(.36f,.17f,.28f,.16f);l(.12f,.53f,.88f,.53f)}
            "moon"->{drawArc(color,42f,276f,false,Offset(z*.18f,z*.18f),Size(z*.65f,z*.65f),style=Stroke(k,cap=StrokeCap.Round));c(.66f,.33f,.055f)}
            else->c(.5f,.5f,.28f)
        }
    }
}
