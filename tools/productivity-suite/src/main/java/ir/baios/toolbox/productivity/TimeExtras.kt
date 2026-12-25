package ir.baios.toolbox.productivity

import android.icu.util.Calendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.baios.toolbox.api.RichToolEntry
import ir.baios.toolbox.api.ToolGroup
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private fun digits(s:String)=s.map{when(it){in '۰'..'۹'->('0'.code+(it-'۰')).toChar();in '٠'..'٩'->('0'.code+(it-'٠')).toChar();else->it}}.joinToString("")
private fun faNum(s:String)=s.map{if(it in '0'..'9')('۰'.code+(it-'0')).toChar() else it}.joinToString("")
private class ExtraTimeTool(
    override val id:String,override val title:String,override val description:String,
    override val instructionsFa:String,override val category:ToolGroup,
    val ui:@Composable ()->Unit
):RichToolEntry{
    override val source="baios:original; android-native"
    @Composable override fun Content(){ui()}
}
object TimeExtras {
    val entries:List<RichToolEntry> = listOf(
        ExtraTimeTool("baios.date-persian","مبدل تاریخ شمسی و میلادی","تبدیل دوطرفه تاریخ هجری شمسی و میلادی","جهت تبدیل را انتخاب و تاریخ را به صورت سال-ماه-روز وارد کنید. محدوده شمسی ۱۲۰۰ تا ۱۶۰۰ است.",ToolGroup.TIME){CalendarScreen()},
        ExtraTimeTool("baios.timer-stages","زمان‌سنج چندمرحله‌ای","اجرای پی‌درپی چند مرحله زمان‌دار برای آشپزی و کار","نام مرحله‌ها و مدت هر یک را تنظیم کنید. فقط در همین صفحه کار می‌کند و اعلان پس‌زمینه ندارد.",ToolGroup.PRODUCTIVITY){StagesScreen()},
        ExtraTimeTool("baios.counter-multi","شمارنده چندگانه","شمارش دستی سه مورد با نام دلخواه، افزایش و کاهش مستقل","نام هر شمارنده را وارد کنید و با دکمه‌های مثبت و منفی مقدار را عوض کنید. شمارش فقط در همین صفحه نگه داشته می‌شود.",ToolGroup.PRODUCTIVITY){CountersScreen()}
    )
}
private fun persianCal():Calendar=Calendar.getInstance(TimeZone.getTimeZone("UTC"),ULocale("fa_IR@calendar=persian")).apply{isLenient=false;require(type=="persian")}
internal fun convertCalendar(raw:String,fromSolar:Boolean):String{
    val parts=digits(raw.trim()).split("-").map{it.toInt()};require(parts.size==3)
    val y=parts[0];val m=parts[1];val d=parts[2]
    val cal=persianCal()
    if(fromSolar){
        require(y in 1200..1600&&m in 1..12&&d in 1..31)
        cal.clear();cal.set(y,m-1,d,0,0,0)
        val millis=cal.timeInMillis
        require(cal.get(Calendar.YEAR)==y&&cal.get(Calendar.MONTH)==m-1&&cal.get(Calendar.DAY_OF_MONTH)==d)
        return Instant.ofEpochMilli(millis).atOffset(ZoneOffset.UTC).toLocalDate().toString()
    }
    require(y in 1800..2300)
    val date=LocalDate.of(y,m,d);cal.timeInMillis=date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    val sy=cal.get(Calendar.YEAR);require(sy in 1200..1600)
    return sy.toString()+"-"+(cal.get(Calendar.MONTH)+1).toString().padStart(2,'0')+"-"+cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2,'0')
}
@Composable private fun CalendarScreen(){
    var solar by remember{mutableStateOf(true)}
    var raw by remember{mutableStateOf("")};var output by remember{mutableStateOf("")}
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
            FilterChip(solar,onClick={solar=true;raw="";output=""},label={Text("شمسی به میلادی")})
            FilterChip(!solar,onClick={solar=false;raw="";output=""},label={Text("میلادی به شمسی")})
        }
        OutlinedTextField(raw,{raw=it.take(10);output=""},label={Text("سال-ماه-روز")},placeholder={Text(if(solar)"۱۴۰۳-۰۱-۰۱" else "۲۰۲۴-۰۳-۲۰")},singleLine=true)
        Button(onClick={output=runCatching{faNum(convertCalendar(raw,solar))}.getOrElse{"تاریخ یا محدوده معتبر نیست."}}){Text("تبدیل")}
        if(output.isNotBlank())Text(output,style=MaterialTheme.typography.headlineMedium)
    }
}
@Composable private fun StagesScreen(){
    var labels by remember{mutableStateOf(listOf("آماده‌سازی","پخت","استراحت"))}
    var durations by remember{mutableStateOf(listOf("5","10","3"))}
    var active by remember{mutableIntStateOf(0)}
    var deadline by remember{mutableLongStateOf(0)}
    var left by remember{mutableLongStateOf(0)}
    var running by remember{mutableStateOf(false)};var complete by remember{mutableStateOf(false)}
    var message by remember{mutableStateOf("")}
    val minutes=durations.map{digits(it).toIntOrNull()?.takeIf{value->value in 1..180}}
    fun start(){
        if(minutes.any{it==null}||labels.any{it.isBlank()}){message="نام و مدت معتبر برای هر مرحله وارد کنید.";return}
        if(complete){active=0;left=0;complete=false}
        if(left<=0)left=minutes[active]!!*60_000L
        deadline=SystemClock.elapsedRealtime()+left;running=true;message=""
    }
    LaunchedEffect(running,deadline){
        while(running){
            left=(deadline-SystemClock.elapsedRealtime()).coerceAtLeast(0)
            if(left==0L){
                if(active==durations.lastIndex){running=false;complete=true;message="همه مراحل پایان یافت.";break}
                active++;deadline+=minutes[active]!!*60_000L
            }
            delay(100)
        }
    }
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        labels.forEachIndexed{i,label->
            OutlinedTextField(label,{labels=labels.toMutableList().also{v->v[i]=it.take(40)}},label={Text("نام مرحله "+faNum((i+1).toString()))},enabled=!running&&left==0L,singleLine=true)
            OutlinedTextField(durations[i],{durations=durations.toMutableList().also{v->v[i]=it.take(3)}},label={Text("مدت به دقیقه")},enabled=!running&&left==0L,singleLine=true)
        }
        Text(if(complete)"پایان" else labels[active],style=MaterialTheme.typography.titleLarge)
        val sec=(left+999)/1000
        Text(faNum((sec/60).toString().padStart(2,'0')+":"+(sec%60).toString().padStart(2,'0')),style=MaterialTheme.typography.displayMedium)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Button(onClick={if(running){left=(deadline-SystemClock.elapsedRealtime()).coerceAtLeast(0);running=false}else start()}){Text(if(running)"مکث" else "شروع یا ادامه")}
            OutlinedButton(onClick={running=false;active=0;left=0;complete=false;message=""}){Text("بازنشانی")}
        }
        if(message.isNotEmpty())Text(message)
    }
}
@Composable private fun CountersScreen(){
    var names by remember{mutableStateOf(listOf("مورد اول","مورد دوم","مورد سوم"))}
    var counts by remember{mutableStateOf(listOf(0,0,0))}
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        names.forEachIndexed{i,label->
            OutlinedTextField(label,{names=names.toMutableList().also{v->v[i]=it.take(64)}},label={Text("نام شمارنده")},singleLine=true)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){
                OutlinedButton(enabled=counts[i]>0,onClick={counts=counts.toMutableList().also{v->v[i]--}}){Text("−")}
                Text(faNum(counts[i].toString()),style=MaterialTheme.typography.headlineMedium)
                Button(enabled=counts[i]<999999,onClick={counts=counts.toMutableList().also{v->v[i]++}}){Text("+")}
                TextButton(onClick={counts=counts.toMutableList().also{v->v[i]=0}}){Text("صفر")}
            }
        }
        Text("جمع: "+faNum(counts.sum().toString()))
    }
}
