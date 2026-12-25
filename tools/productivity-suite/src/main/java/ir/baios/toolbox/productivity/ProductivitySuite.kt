package ir.baios.toolbox.productivity

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.baios.toolbox.api.RichToolEntry
import ir.baios.toolbox.api.ToolGroup
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

private fun fa(s:String)=s.map{if(it in '0'..'9')('۰'.code+(it-'0')).toChar() else it}.joinToString("")
private fun latin(s:String)=s.map{when(it){in '۰'..'۹'->('0'.code+(it-'۰')).toChar();in '٠'..'٩'->('0'.code+(it-'٠')).toChar();else->it}}.joinToString("")
private fun prefs(context:Context)=context.getSharedPreferences("toolbox_productivity_v1",Context.MODE_PRIVATE)
private class LocalTool(
    override val id:String, override val title:String, override val description:String,
    override val instructionsFa:String, override val category:ToolGroup=ToolGroup.PRODUCTIVITY,
    val screen:@Composable ()->Unit
):RichToolEntry {
    override val source="baios:original; android-native"
    @Composable override fun Content(){screen()}
}

object ProductivitySuite {
    val entries:List<RichToolEntry> = listOf(
        LocalTool("baios.focus-timer","شمارش معکوس","زمان‌سنج تا پایان مدت دلخواه","دقیقه را وارد کنید و شروع را بزنید. زمان‌سنج فقط در همین صفحه فعال است و هشدار پس‌زمینه ندارد."){TimerScreen(false)},
        LocalTool("baios.focus-pomodoro","تمرکز پومودورو","چرخه تمرکز و استراحت","مدت تمرکز و استراحت را مشخص کنید. در پایان تمرکز می‌توانید استراحت را آغاز کنید؛ هشدار پس‌زمینه ندارد."){TimerScreen(true)},
        LocalTool("baios.clock-world","ساعت شهرهای جهان","ساعت زنده چند منطقه زمانی","ساعت تهران، سئول، برلین و دیگر شهرها بر اساس ساعت گوشی نمایش داده می‌شود.",ToolGroup.TIME){WorldClock()},
        LocalTool("baios.event-countdown","روز‌شمار رویداد","روزهای باقی‌مانده تا یک تاریخ","تاریخ میلادی را به ترتیب سال، ماه، روز بنویسید؛ تاریخ گذشته نیز مشخص می‌شود.",ToolGroup.TIME){EventCountdown()},
        LocalTool("baios.note-quick","یادداشت سریع","ثبت و بازیابی یک یادداشت محلی","متن را بنویسید و ذخیره را بزنید. داده در فضای خصوصی برنامه و بدون همگام‌سازی نگهداری می‌شود؛ برای اطلاعات محرمانه مناسب نیست."){QuickNote()},
        LocalTool("baios.todo-checklist","فهرست کارها","افزودن و علامت‌زدن کارهای روزمره","هر کار را اضافه کنید و هنگام انجام علامت بزنید. داده محلی است."){TaskList("todo","کار","یادداشت اختیاری")},
        LocalTool("baios.todo-shopping","فهرست خرید","ثبت خریدها و تعداد موردنیاز","نام کالا و مقدار را بنویسید؛ با علامت‌زدن، خرید انجام‌شده مشخص می‌شود."){TaskList("shopping","نام کالا","مقدار یا تعداد")},
        LocalTool("baios.todo-packing","فهرست وسایل سفر","جمع‌آوری وسایل با دسته‌بندی آزاد","نام وسیله و دسته‌اش را اضافه کنید؛ وسایل آماده را علامت بزنید."){TaskList("packing","نام وسیله","دسته یا محل بسته‌بندی")},
        LocalTool("baios.todo-dayplan","برنامه روزانه","ثبت فعالیت همراه با زمان دلخواه","فعالیت و ساعت پیشنهادی را وارد کنید؛ فهرست به ترتیب ورود ذخیره می‌شود و زنگ هشدار ندارد."){TaskList("dayplan","فعالیت","زمان پیشنهادی")},
        LocalTool("baios.device-battery","وضعیت باتری","درصد شارژ، دما و وضعیت اتصال","اطلاعات عمومی باتری گوشی را مشاهده و با دکمه تازه‌سازی دریافت کنید؛ هیچ شناسه خصوصی خوانده نمی‌شود.",ToolGroup.DEVICE){BatteryScreen()}
    ) + TimeExtras.entries + DeviceSuite.entries
}

@Composable private fun TimerScreen(pomodoro:Boolean){
    var focus by remember { mutableStateOf(if(pomodoro)"25" else "5") }
    var rest by remember { mutableStateOf("5") }
    var breakMode by remember { mutableStateOf(false) }
    var remaining by remember { mutableLongStateOf(0L) }
    var deadline by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(running,deadline){
        while(running){
            remaining=(deadline-SystemClock.elapsedRealtime()).coerceAtLeast(0)
            if(remaining==0L){running=false;completed=true;break}
            delay(200)
        }
    }
    fun start(){
        val raw=if(pomodoro&&breakMode)rest else focus
        val minutes=latin(raw).toIntOrNull()
        if(minutes==null||minutes !in 1..240){error=true;return}
        error=false;completed=false
        if(remaining==0L)remaining=minutes*60_000L
        deadline=SystemClock.elapsedRealtime()+remaining;running=true
    }
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        OutlinedTextField(focus,{focus=it.take(4);remaining=0},label={Text(if(pomodoro)"دقیقه تمرکز" else "مدت (دقیقه)")},enabled=!running,singleLine=true)
        if(pomodoro)OutlinedTextField(rest,{rest=it.take(4);remaining=0},label={Text("دقیقه استراحت")},enabled=!running,singleLine=true)
        if(pomodoro)Text(if(breakMode)"مرحله استراحت" else "مرحله تمرکز",style=MaterialTheme.typography.titleMedium)
        val seconds=(remaining+999)/1000
        Text(fa((seconds/60).toString().padStart(2,'0')+":"+(seconds%60).toString().padStart(2,'0')),style=MaterialTheme.typography.displayMedium)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Button(onClick={if(running){remaining=(deadline-SystemClock.elapsedRealtime()).coerceAtLeast(0);running=false}else start()}){Text(if(running)"مکث" else if(remaining>0)"ادامه" else "شروع")}
            OutlinedButton(onClick={running=false;remaining=0;completed=false;error=false}){Text("بازنشانی")}
        }
        if(pomodoro)OutlinedButton(enabled=!running,onClick={breakMode=!breakMode;remaining=0;completed=false}){Text(if(breakMode)"رفتن به تمرکز" else "رفتن به استراحت")}
        if(completed)Text("زمان به پایان رسید.")
        if(error)Text("عدد معتبر بین ۱ تا ۲۴۰ دقیقه وارد کنید.",color=MaterialTheme.colorScheme.error)
    }
}
@Composable private fun WorldClock(){
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit){while(true){tick=System.currentTimeMillis();delay(1000)}}
    val cities=listOf("تهران" to "Asia/Tehran","سئول" to "Asia/Seoul","برلین" to "Europe/Berlin","لندن" to "Europe/London","نیویورک" to "America/New_York","توکیو" to "Asia/Tokyo","دبی" to "Asia/Dubai")
    val formatter=DateTimeFormatter.ofPattern("HH:mm:ss")
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        cities.forEach{(name,zone)->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            Text(name);Text(fa(java.time.Instant.ofEpochMilli(tick).atZone(ZoneId.of(zone)).format(formatter)),style=MaterialTheme.typography.titleMedium)
        }}
    }
}
@Composable private fun EventCountdown(){
    var input by remember { mutableStateOf("") };var output by remember { mutableStateOf("") }
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        OutlinedTextField(input,{input=it.take(10);output=""},label={Text("تاریخ میلادی؛ سال-ماه-روز")},placeholder={Text("۲۰۲۷-۰۱-۰۱")},singleLine=true)
        Button(onClick={output=runCatching{
            val n=ChronoUnit.DAYS.between(LocalDate.now(),LocalDate.parse(latin(input.trim())))
            when{n>0->fa(n.toString())+" روز باقی مانده است.";n<0->fa((-n).toString())+" روز گذشته است.";else->"امروز روز رویداد است."}
        }.getOrElse{"تاریخ معتبر به صورت سال-ماه-روز وارد کنید."}}){Text("محاسبه")}
        if(output.isNotBlank())Text(output,style=MaterialTheme.typography.titleLarge)
    }
}
@Composable private fun QuickNote(){
    val storage=prefs(LocalContext.current);var value by remember{mutableStateOf(storage.getString("quick_note","").orEmpty())}
    var status by remember{mutableStateOf("")}
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        OutlinedTextField(value,{value=it.take(12000);status=""},modifier=Modifier.fillMaxWidth(),label={Text("متن یادداشت")},minLines=5,maxLines=12)
        Button(onClick={storage.edit().putString("quick_note",value).apply();status="یادداشت در گوشی ذخیره شد."}){Text("ذخیره یادداشت")}
        if(status.isNotBlank())Text(status)
    }
}
private data class Task(val id:String,val label:String,val detail:String,val done:Boolean=false)
private fun readTasks(raw:String):List<Task> = runCatching{
    val array=JSONArray(raw);List(array.length().coerceAtMost(200)){i->val obj=array.getJSONObject(i);Task(obj.getString("id"),obj.getString("label"),obj.optString("detail"),obj.optBoolean("done"))}
}.getOrDefault(emptyList())
private fun writeTasks(tasks:List<Task>):String=JSONArray().apply{tasks.forEach{t->put(JSONObject().put("id",t.id).put("label",t.label).put("detail",t.detail).put("done",t.done))}}.toString()
@Composable private fun TaskList(storageKey:String,label:String,detailLabel:String){
    val storage=prefs(LocalContext.current);var tasks by remember{mutableStateOf(readTasks(storage.getString(storageKey,"[]").orEmpty()))}
    var input by remember{mutableStateOf("")};var detail by remember{mutableStateOf("")};var removed by remember{mutableStateOf<Task?>(null)}
    fun save(value:List<Task>){tasks=value;storage.edit().putString(storageKey,writeTasks(value)).apply()}
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        OutlinedTextField(input,{input=it.take(160)},modifier=Modifier.fillMaxWidth(),label={Text(label)},singleLine=true)
        OutlinedTextField(detail,{detail=it.take(160)},modifier=Modifier.fillMaxWidth(),label={Text(detailLabel)},singleLine=true)
        Button(enabled=input.isNotBlank()&&tasks.size<200,onClick={save(tasks+Task(UUID.randomUUID().toString(),input.trim(),detail.trim()));input="";detail=""}){Text("افزودن")}
        Text("انجام‌شده: "+fa(tasks.count{it.done}.toString())+" از "+fa(tasks.size.toString()))
        if(tasks.size>=200)Text("ظرفیت فهرست ۲۰۰ مورد است.")
        tasks.forEach{task->key(task.id){
            Card{Row(Modifier.fillMaxWidth().padding(8.dp)){
                Checkbox(task.done,{done->save(tasks.map{if(it.id==task.id)it.copy(done=done)else it})})
                Column(Modifier.weight(1f)){Text(task.label);if(task.detail.isNotBlank())Text(task.detail,style=MaterialTheme.typography.bodySmall)}
                TextButton(onClick={removed=task;save(tasks.filterNot{it.id==task.id})}){Text("حذف")}
            }}
        }}
        removed?.let{t->OutlinedButton(enabled=tasks.size<200,onClick={save(tasks+t);removed=null}){Text("بازگرداندن آخرین حذف")}}
    }
}
@Composable private fun BatteryScreen(){
    val context=LocalContext.current;var revision by remember{mutableIntStateOf(0)}
    val info=remember(revision){context.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))}
    val level=info?.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)?:-1
    val scale=info?.getIntExtra(BatteryManager.EXTRA_SCALE,-1)?:-1
    val temp=info?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Int.MIN_VALUE)?:Int.MIN_VALUE
    val plug=info?.getIntExtra(BatteryManager.EXTRA_PLUGGED,-1)?:-1
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        Text("شارژ: "+if(level>=0&&scale>0)fa((level*100/scale).toString())+"٪" else "نامشخص",style=MaterialTheme.typography.titleLarge)
        Text("دما: "+if(temp!=Int.MIN_VALUE)fa((temp/10.0).toString())+" درجه سانتی‌گراد" else "نامشخص")
        Text("اتصال: "+when{plug>0->"متصل به منبع برق";plug==0->"بدون اتصال";else->"نامشخص"})
        Button(onClick={revision++}){Text("تازه‌سازی")}
    }
}
