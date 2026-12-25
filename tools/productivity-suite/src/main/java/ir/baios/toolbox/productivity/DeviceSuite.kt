package ir.baios.toolbox.productivity

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.StatFs
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.baios.toolbox.api.RichToolEntry
import ir.baios.toolbox.api.ToolGroup
import kotlin.math.*
import java.util.Locale

private fun decimal(x:Float)=String.format(Locale.ROOT,"%.1f",x)
private fun decimal(x:Double)=String.format(Locale.ROOT,"%.2f",x)
private class DeviceTool(override val id:String,override val title:String,override val description:String,override val instructionsFa:String,val ui:@Composable ()->Unit):RichToolEntry{
    override val category=ToolGroup.DEVICE;override val source="baios:original; android-native"
    @Composable override fun Content(){ui()}
}
object DeviceSuite{
    val entries:List<RichToolEntry> = listOf(
        DeviceTool("baios.device-screen-light","چراغ صفحه نمایش","نور سفید یا گرم داخل صفحه بدون دستکاری روشنایی سیستم","رنگ و شدت نسبی صفحه را تنظیم کنید. این ابزار چراغ قوه دوربین را روشن نمی‌کند."){ScreenLight()},
        DeviceTool("baios.device-display-test","آزمون رنگ نمایشگر","نمایش رنگ یکدست برای مشاهده پیکسل‌های معیوب","رنگ را انتخاب و سطح رنگی را بررسی کنید. نتیجه باید با مشاهده خودتان تأیید شود."){DisplayTest()},
        DeviceTool("baios.device-lux","نور محیط","نمایش تقریبی شدت نور با حسگر گوشی","گوشی را بدون پوشاندن حسگر نگه دارید. برخی گوشی‌ها این حسگر را ندارند؛ برای اندازه‌گیری تخصصی مناسب نیست."){SensorScreen(Sensor.TYPE_LIGHT)},
        DeviceTool("baios.device-compass","قطب‌نمای مغناطیسی","نمایش جهت و زاویه تقریبی با حسگر چرخش","گوشی را تخت و در حالت عمودی نگه دارید؛ فلز و میدان مغناطیسی بر خوانش اثر دارند. برای ناوبری ایمنی‌حساس استفاده نکنید."){SensorScreen(Sensor.TYPE_ROTATION_VECTOR)},
        DeviceTool("baios.device-level","تراز حبابی تقریبی","نمایش شیب دو محور با شتاب‌سنج","گوشی را ثابت روی سطح بگذارید. میزان کجی تقریبی است و نیازمند کالیبراسیون برای کار تخصصی است."){SensorScreen(Sensor.TYPE_ACCELEROMETER)},
        DeviceTool("baios.device-ruler","خط‌کش قابل کالیبراسیون","اندازه‌گیری تقریبی روی نمایشگر با مرجع فیزیکی","ابتدا طول واقعی خط را با خط‌کش اندازه بگیرید و مقدار میلی‌متر را وارد کنید؛ سپس تقسیم‌بندی نمایشگر محاسبه می‌شود."){Ruler()},
        DeviceTool("baios.device-altitude","ارتفاع‌سنج فشارسنج","ارتفاع تقریبی نسبت به فشار استاندارد سطح دریا","حسگر فشار لازم است. تغییر هوا خوانش را تغییر می‌دهد؛ برای کاربرد ایمنی‌حساس یا نقشه‌برداری دقیق مناسب نیست."){SensorScreen(Sensor.TYPE_PRESSURE)},
        DeviceTool("baios.device-info","اطلاعات عمومی گوشی","نمایش مدل، نسخه اندروید و معماری پردازنده بدون شناسه خصوصی","مشخصات عمومی دستگاه محلی نمایش داده می‌شود. سریال، شناسه تبلیغاتی و شناسه سیم‌کارت خوانده نمی‌شوند."){DeviceInfo()},
        DeviceTool("baios.device-storage","فضای ذخیره‌سازی","نمایش اندازه و فضای آزاد پارتیشن داخلی برنامه","فضای گزارش‌شده مربوط به حافظه داخلی قابل استفاده برنامه است."){StorageInfo()},
        DeviceTool("baios.device-display-info","اطلاعات نمایشگر","وضوح منطقی، تراکم و نرخ نوسازی فعلی","مشخصات نمایشگر بر اساس گزارش سیستم است؛ ابعاد فیزیکی دقیق را تضمین نمی‌کند."){DisplayInfo()},
        DeviceTool("baios.device-touch-test","آزمون لمس صفحه","نمایش نقطه و شمارش لمس‌های ثبت‌شده در کادر","در کادر تیره نقاط مختلف را لمس کنید تا محل لمس و شمارش نمایش داده شود؛ تست خودکار سلامت سخت‌افزار نیست."){TouchTest()}
    )
}
@Composable private fun ScreenLight(){
    var warm by remember{mutableStateOf(false)};var intensity by remember{mutableFloatStateOf(1f)}
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
            FilterChip(!warm,{warm=false},label={Text("نور سفید")});FilterChip(warm,{warm=true},label={Text("نور گرم")})
        }
        Text("شدت نسبی: "+(intensity*100).roundToInt()+"٪")
        Slider(intensity,{intensity=it},valueRange=0.1f..1f)
        Box(Modifier.fillMaxWidth().height(310.dp).background(Color.Black)){
            Box(Modifier.fillMaxSize().background((if(warm)Color(0xFFFFCA86) else Color.White).copy(alpha=intensity)))
        }
    }
}
@Composable private fun DisplayTest(){
    val colors=listOf("قرمز" to Color.Red,"سبز" to Color.Green,"آبی" to Color.Blue,"سفید" to Color.White,"سیاه" to Color.Black,"خاکستری" to Color.Gray)
    var selection by remember{mutableIntStateOf(0)}
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
        colors.chunked(3).forEach{group->Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){group.forEach{(label,color)->FilterChip(colors[selection].first==label,{selection=colors.indexOfFirst{it.first==label}},label={Text(label)})}}}
        Box(Modifier.fillMaxWidth().height(310.dp).background(colors[selection].second))
    }
}
@Composable private fun SensorScreen(type:Int){
    val context=LocalContext.current
    val manager=remember(context){context.getSystemService(Context.SENSOR_SERVICE) as SensorManager}
    val sensor=remember(manager,type){manager.getDefaultSensor(type)}
    var values by remember(type){mutableStateOf<FloatArray?>(null)}
    var accuracy by remember(type){mutableIntStateOf(SensorManager.SENSOR_STATUS_UNRELIABLE)}
    var available by remember(type){mutableStateOf(sensor!=null)}
    DisposableEffect(sensor){
        val listener=object:SensorEventListener{
            override fun onSensorChanged(event:SensorEvent){values=event.values.copyOf();accuracy=event.accuracy}
            override fun onAccuracyChanged(sensor:Sensor,status:Int){accuracy=status}
        }
        if(sensor!=null)available=manager.registerListener(listener,sensor,SensorManager.SENSOR_DELAY_UI)
        onDispose{manager.unregisterListener(listener)}
    }
    if(!available){Text("این حسگر در گوشی موجود یا قابل دسترس نیست.");return}
    val v=values
    if(v==null){Text("در انتظار داده حسگر…");return}
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        when(type){
            Sensor.TYPE_LIGHT -> Text(decimal(v[0])+" لوکس",style=MaterialTheme.typography.displayMedium)
            Sensor.TYPE_PRESSURE ->{val p=v[0];Text("فشار: "+decimal(p)+" هکتوپاسکال");Text(if(p>0&&p.isFinite())"ارتفاع تقریبی: "+decimal(SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE,p))+" متر" else "فشار معتبر نیست.",style=MaterialTheme.typography.headlineMedium)}
            Sensor.TYPE_ROTATION_VECTOR ->{
                val rotation=FloatArray(9);val orientation=FloatArray(3)
                SensorManager.getRotationMatrixFromVector(rotation,v);SensorManager.getOrientation(rotation,orientation)
                val angle=((Math.toDegrees(orientation[0].toDouble())+360)%360).toFloat()
                val names=listOf("شمال","شمال‌شرقی","شرق","جنوب‌شرقی","جنوب","جنوب‌غربی","غرب","شمال‌غربی")
                Text(decimal(angle)+" درجه — "+names[((angle+22.5)/45).toInt()%8],style=MaterialTheme.typography.headlineMedium)
                Canvas(Modifier.fillMaxWidth().height(180.dp)){val r=size.minDimension*.39f;val center=Offset(size.width/2,size.height/2);drawCircle(Color(0xFF674A85),r,center);drawCircle(Color(0xFFF1CE74),r,center,style=androidx.compose.ui.graphics.drawscope.Stroke(3f));val rad=Math.toRadians(angle.toDouble()-90);drawLine(Color(0xFFF1CE74),center,Offset(center.x+r*cos(rad).toFloat(),center.y+r*sin(rad).toFloat()),7f)}
                if(accuracy<=SensorManager.SENSOR_STATUS_ACCURACY_LOW)Text("دقت حسگر پایین یا نامشخص است.")
            }
            Sensor.TYPE_ACCELEROMETER ->{
                val x=v[0];val y=v[1];val z=v[2];val g=sqrt(x*x+y*y+z*z).coerceAtLeast(.001f)
                val ax=Math.toDegrees(asin((x/g).coerceIn(-1f,1f)).toDouble());val ay=Math.toDegrees(asin((y/g).coerceIn(-1f,1f)).toDouble())
                Text("شیب محور افقی: "+decimal(ax)+" درجه");Text("شیب محور عمودی: "+decimal(ay)+" درجه")
                Canvas(Modifier.fillMaxWidth().height(170.dp)){
                    val r=size.minDimension*.43f;val c=Offset(size.width/2,size.height/2)
                    drawCircle(Color(0xFF48375C),r,c);drawCircle(Color(0xFFF1CE74),r,c,style=androidx.compose.ui.graphics.drawscope.Stroke(2f))
                    drawLine(Color.Gray,Offset(c.x-r,c.y),Offset(c.x+r,c.y));drawLine(Color.Gray,Offset(c.x,c.y-r),Offset(c.x,c.y+r))
                    drawCircle(Color(0xFF9CE3CA),r*.12f,Offset(c.x+(x/g)*r*.75f,c.y-(y/g)*r*.75f))
                }
            }
        }
    }
}
@Composable private fun Ruler(){
    var raw by remember{mutableStateOf("")}
    val mm=raw.map{when(it){in '۰'..'۹'->('0'.code+(it-'۰')).toChar();in '٠'..'٩'->('0'.code+(it-'٠')).toChar();'٫'->'.';else->it}}.joinToString("").toFloatOrNull()?.takeIf{it.isFinite()&&it in 10f..400f}
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        Canvas(Modifier.fillMaxWidth().height(100.dp)){
            val y=size.height*.3f;drawLine(Color(0xFF9CE3CA),Offset(0f,y),Offset(size.width,y),4f)
            if(mm!=null){for(i in 0..mm.toInt()){val x=size.width*i/mm;val h=if(i%10==0)45f else if(i%5==0)28f else 14f;drawLine(Color(0xFFF1CE74),Offset(x,y),Offset(x,y+h),2f)}}
        }
        OutlinedTextField(raw,{raw=it.take(8)},label={Text("طول واقعی کل خط (میلی‌متر)")},singleLine=true)
        Text(if(mm!=null)"هر فاصله کوچک یک میلی‌متر و علامت بلند هر ۱۰ میلی‌متر است." else "طول واقعی را با خط‌کش فیزیکی وارد کنید.")
    }
}
@Composable private fun DeviceInfo(){
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text("سازنده: "+Build.MANUFACTURER);Text("مدل: "+Build.MODEL);Text("اندروید: "+Build.VERSION.RELEASE);Text("سطح رابط برنامه‌نویسی: "+Build.VERSION.SDK_INT)
        Text("معماری پردازنده: "+Build.SUPPORTED_ABIS.joinToString("، "));Text("هسته‌های پردازشی قابل استفاده: "+Runtime.getRuntime().availableProcessors())
    }
}
@Composable private fun StorageInfo(){
    val context=LocalContext.current;var refresh by remember{mutableIntStateOf(0)}
    val capacity=remember(refresh){runCatching{val s=StatFs(context.filesDir.absolutePath);s.totalBytes to s.availableBytes}.getOrNull()}
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        if(capacity==null)Text("اطلاعات حافظه قابل خواندن نیست.")else{
            Text("کل: "+decimal(capacity.first/1_000_000_000.0)+" گیگابایت")
            Text("آزاد: "+decimal(capacity.second/1_000_000_000.0)+" گیگابایت")
            if(capacity.first>0)LinearProgressIndicator(progress={(1f-capacity.second.toFloat()/capacity.first).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
        }
        Button(onClick={refresh++}){Text("تازه‌سازی")}
    }
}
@Composable private fun DisplayInfo(){
    val context=LocalContext.current;val metrics=context.resources.displayMetrics
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text("عرض: "+metrics.widthPixels+" پیکسل");Text("ارتفاع: "+metrics.heightPixels+" پیکسل");Text("تراکم منطقی: "+metrics.densityDpi+" نقطه بر اینچ")
        val manager=context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager
        @Suppress("DEPRECATION") val rate=manager.defaultDisplay.refreshRate
        Text("نرخ نوسازی فعلی: "+decimal(rate)+" هرتز")
    }
}
@Composable private fun TouchTest(){
    var point by remember{mutableStateOf<Offset?>(null)};var count by remember{mutableIntStateOf(0)}
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text("تعداد لمس: "+count)
        point?.let{Text("مختصات در کادر: "+it.x.roundToInt()+"، "+it.y.roundToInt()+" پیکسل")}
        Canvas(Modifier.fillMaxWidth().height(300.dp).background(Color(0xFF241B36)).pointerInput(Unit){detectTapGestures{point=it;count++}}){
            point?.let{drawCircle(Color(0xFFF1CE74),18f,it);drawLine(Color(0xFF9CE3CA),Offset(it.x,0f),Offset(it.x,size.height));drawLine(Color(0xFF9CE3CA),Offset(0f,it.y),Offset(size.width,it.y))}
        }
        TextButton(onClick={count=0;point=null}){Text("بازنشانی")}
    }
}
