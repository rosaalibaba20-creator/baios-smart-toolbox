package ir.baios.toolbox.suite

import java.io.StringReader
import java.io.StringWriter
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.xml.sax.InputSource
import org.xml.sax.SAXException

internal fun rectCsv(input:String):List<List<String>> = parseCsv(input).also { rows ->
    require(rows.first().isNotEmpty() && rows.all { it.size==rows.first().size })
}
private fun markdownTable(rows:List<List<String>>):String {
    fun cells(row:List<String>):String = row.joinToString(" | ","| "," |"){it.replace("|","\\|").replace("\r"," ").replace("\n"," ")}
    return (listOf(cells(rows.first()),cells(List(rows.first().size){"---"}))+rows.drop(1).map{cells(it)}).joinToString("\n")
}
private fun separator(value:String)=when(value){"کاما"->',';"تب"->'\t';"سمی‌کالن"->';';else->error("delimiter")}

// Full-line glob, O(pattern * input) time, O(input) storage. No backtracking regex.
internal fun globMatches(pattern:String,text:String):Boolean {
    require(pattern.length<=128 && text.length<=20000)
    var row=BooleanArray(text.length+1);row[0]=true
    for(c in pattern){
        val next=BooleanArray(text.length+1)
        if(c=='*'){next[0]=row[0];for(i in 1..text.length)next[i]=row[i]||next[i-1]}
        else for(i in 1..text.length)next[i]=row[i-1]&&(c=='?'||c==text[i-1])
        row=next
    }
    return row[text.length]
}
// No DTD is permitted; no external entities or XInclude. Input is already bounded by the form.
internal fun readSafeXml(xml:String):org.w3c.dom.Document {
    require(xml.length<=20000 && !xml.contains("<!DOCTYPE",ignoreCase=true) && !xml.contains("<!ENTITY",ignoreCase=true))
    val factory=DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware=true
        isExpandEntityReferences=false
        // Some Android parser implementations do not support the optional features.
        runCatching{setFeature("http://xml.org/sax/features/external-general-entities",false)}
        runCatching{setFeature("http://xml.org/sax/features/external-parameter-entities",false)}
        runCatching{setXIncludeAware(false)}
    }
    val builder=factory.newDocumentBuilder()
    builder.setEntityResolver { _, _ -> throw SAXException("External entity disabled") }
    val doc=builder.parse(InputSource(StringReader(xml)))
    require(doc.doctype==null)
    return doc
}
internal fun formatSafeXml(xml:String):String{
    val doc=readSafeXml(xml)
    val transformer=TransformerFactory.newInstance().newTransformer().apply{setOutputProperty(OutputKeys.INDENT,"yes");setOutputProperty(OutputKeys.OMIT_XML_DECLARATION,"yes")}
    val writer=StringWriter();transformer.transform(DOMSource(doc),StreamResult(writer));return writer.toString()
}

internal val extraFormTools:List<SuiteTool> = listOf(
    SuiteTool("baios.data-csv-merge", "ادغام جدول‌های CSV", "اتصال دو جدول دارای سرستون یکسان بدون تکرار سرستون", SuiteCategory.DATA, "baios:original; roadmap", listOf(ToolField("جدول اول", "نام,مقدار\nسیب,۲", FieldKind.MULTILINE), ToolField("جدول دوم", "نام,مقدار\nموز,۳", FieldKind.MULTILINE)), null) { a -> val a1=rectCsv(a[0]);val a2=rectCsv(a[1]);require(a1.first()==a2.first()); encodeCsv(a1+a2.drop(1)) },
    SuiteTool("baios.data-csv-chunks", "بخش‌بندی جدول CSV", "تقسیم سطرهای یک جدول به بخش‌های قابل کپی همراه سرستون", SuiteCategory.DATA, "baios:original; roadmap", listOf(ToolField("جدول", "نام,مقدار\nسیب,۲\nموز,۳", FieldKind.MULTILINE), ToolField("سطر داده در هر بخش", "1", FieldKind.NUMBER)), null) { a -> val rows=rectCsv(a[0]);require(rows.size>1);rows.drop(1).chunked(a.int(1,1,1000)).mapIndexed{i,chunk->"بخش "+(i+1)+":\n"+encodeCsv(listOf(rows.first())+chunk)}.joinToString("\n\n") },
    SuiteTool("baios.data-csv-move-column", "جابه‌جایی ستون جدول", "انتقال یک ستون به جایگاه دلخواه در همه سطرها", SuiteCategory.DATA, "baios:original; roadmap", listOf(ToolField("جدول CSV", "الف,ب,ج\n1,2,3", FieldKind.MULTILINE), ToolField("شماره ستون مبدأ", "1", FieldKind.NUMBER), ToolField("شماره ستون مقصد", "3", FieldKind.NUMBER)), null) { a -> val rows=rectCsv(a[0]);val from=a.int(1,1,rows.first().size)-1;val to=a.int(2,1,rows.first().size)-1;encodeCsv(rows.map{row->row.toMutableList().apply{val item=removeAt(from);add(to,item)}}) },
    SuiteTool("baios.data-csv-add-column", "افزودن ستون CSV", "افزودن یک ستون با عنوان و مقدار ثابت به جدول", SuiteCategory.DATA, "baios:original; roadmap", listOf(ToolField("جدول CSV", "نام,مقدار\nسیب,۲", FieldKind.MULTILINE), ToolField("عنوان ستون جدید", "واحد", FieldKind.TEXT), ToolField("مقدار ثابت", "کیلوگرم", FieldKind.TEXT)), null) { a -> val rows=rectCsv(a[0]);require(a[1].isNotBlank()&&a[1] !in rows.first());encodeCsv(rows.mapIndexed{i,row->row+(if(i==0)a[1] else a[2])}) },
    SuiteTool("baios.data-csv-delimiter", "تغییر جداکننده جدول", "تبدیل جداکننده CSV میان کاما، سمی‌کالن و تب با حفظ نقل‌قول‌ها", SuiteCategory.DATA, "baios:original; roadmap", listOf(ToolField("متن جدول", "نام,مقدار\nسیب,۲", FieldKind.MULTILINE), ToolField("جداکننده ورودی", "کاما", FieldKind.CHOICE, listOf("کاما", "سمی‌کالن", "تب")), ToolField("جداکننده خروجی", "سمی‌کالن", FieldKind.CHOICE, listOf("سمی‌کالن", "کاما", "تب"))), null) { a -> encodeCsv(parseCsv(a[0],separator(a[1])),separator(a[2])) },
    SuiteTool("baios.data-csv-filter", "فیلتر سطرهای جدول", "نگه‌داشتن سطرهای حاوی عبارت در ستون انتخابی", SuiteCategory.DATA, "baios:original; roadmap", listOf(ToolField("جدول CSV", "نام,شهر\nعلی,تهران\nمینا,شیراز", FieldKind.MULTILINE), ToolField("شماره ستون", "2", FieldKind.NUMBER), ToolField("عبارت", "تهران", FieldKind.TEXT)), null) { a -> val rows=rectCsv(a[0]);val col=a.int(1,1,rows.first().size)-1;require(a[2].isNotEmpty());encodeCsv(listOf(rows.first())+rows.drop(1).filter{it[col].contains(a[2],ignoreCase=true)}) },
    SuiteTool("baios.data-markdown-table", "ساخت جدول متنی Markdown", "تبدیل جدول CSV دارای سرستون به جدول خوانا برای یادداشت و سند", SuiteCategory.DATA, "baios:original; roadmap", listOf(ToolField("جدول CSV", "نام,مقدار\nسیب,۲", FieldKind.MULTILINE)), null) { a -> markdownTable(rectCsv(a[0])) },
    SuiteTool("baios.data-json-compare", "مقایسه ساختار JSON", "مقایسه مقدارهای دو JSON بدون وابستگی به ترتیب کلیدهای شیء؛ ترتیب آرایه مهم است", SuiteCategory.DATA, "baios:original; roadmap", listOf(ToolField("JSON اول", "{\"a\":1,\"b\":2}", FieldKind.MULTILINE), ToolField("JSON دوم", "{\"b\":2,\"a\":1}", FieldKind.MULTILINE)), null) { a -> val x=renderJson(sortJson(parseJson(a[0])),false);val y=renderJson(sortJson(parseJson(a[1])),false);if(x==y)"ساختار و مقادیر یکسان‌اند." else "ساختار یا مقدار متفاوت است.\nاول: "+x+"\nدوم: "+y },
    SuiteTool("baios.data-xml-format", "خواناسازی XML", "قالب‌بندی XML کوچک با جلوگیری از تعریف موجودیت بیرونی و DTD", SuiteCategory.DATA, "baios:original; roadmap", listOf(ToolField("متن XML", "<root><name>بایوس</name></root>", FieldKind.MULTILINE)), null) { a -> formatSafeXml(a[0]) },
    SuiteTool("baios.data-xml-check", "بررسی ساختار XML", "بررسی خوش‌ساخت بودن XML و گزارش نام ریشه و تعداد عناصر؛ نه اعتبارسنجی XSD", SuiteCategory.DATA, "baios:original; roadmap", listOf(ToolField("متن XML", "<root><item/></root>", FieldKind.MULTILINE)), null) { a -> val doc=readSafeXml(a[0]);"XML خوش‌ساخت است.\nعنصر ریشه: "+doc.documentElement.tagName+"\nتعداد عناصر: "+doc.getElementsByTagName("*").length },
    SuiteTool("baios.text-glob-search", "جست‌وجوی الگوی ساده", "پیدا کردن سطرهای منطبق با ستاره و علامت سؤال، بدون اجرای عبارت منظم سنگین", SuiteCategory.TEXT, "baios:original; roadmap", listOf(ToolField("متن سطر به سطر", "بایوس اصلی\nبایوس ابزار\nدیگر", FieldKind.MULTILINE), ToolField("الگو؛ * چند نویسه، ? یک نویسه", "بایوس*", FieldKind.TEXT)), null) { a -> require(a[1].length in 1..128);val lines=a[0].lines().filter{globMatches(a[1],it)};lines.joinToString("\n").ifEmpty{"سطری منطبق نیست."} },
    SuiteTool("baios.life-map-scale", "مقیاس نقشه", "تبدیل فاصله سانتی‌متری روی نقشه به فاصله واقعی بر حسب متر و کیلومتر", SuiteCategory.LIFE, "baios:original; roadmap", listOf(ToolField("فاصله روی نقشه (سانتی‌متر)", "5", FieldKind.NUMBER), ToolField("مخرج مقیاس ۱ به N", "10000", FieldKind.NUMBER)), null) { a -> val meters=a.nonnegative(0)*a.positive(1)/100;"متر: "+fmt(meters)+"\nکیلومتر: "+fmt(meters/1000) },
    SuiteTool("baios.math-power-energy", "توان و انرژی الکتریکی", "محاسبه توان جریان مستقیم از ولتاژ و جریان، و انرژی مصرفی در مدت مشخص", SuiteCategory.MATH, "baios:original; roadmap", listOf(ToolField("ولتاژ (ولت)", "12", FieldKind.NUMBER), ToolField("جریان (آمپر)", "2", FieldKind.NUMBER), ToolField("مدت (ساعت)", "3", FieldKind.NUMBER)), null) { a -> val w=a.nonnegative(0)*a.nonnegative(1);val wh=w*a.nonnegative(2);"توان: "+fmt(w)+" وات\nانرژی: "+fmt(wh)+" وات‌ساعت\nکیلووات‌ساعت: "+fmt(wh/1000) },
    SuiteTool("baios.life-tile-estimate", "برآورد کاشی", "محاسبه تعداد کاشی، تعداد بسته و هزینه با درصد پرت", SuiteCategory.LIFE, "baios:original; roadmap", listOf(ToolField("مساحت محل (متر مربع)", "20", FieldKind.NUMBER), ToolField("طول کاشی (سانتی‌متر)", "60", FieldKind.NUMBER), ToolField("عرض کاشی (سانتی‌متر)", "60", FieldKind.NUMBER), ToolField("پرت (درصد)", "10", FieldKind.NUMBER), ToolField("تعداد در هر بسته", "4", FieldKind.NUMBER), ToolField("قیمت بسته (واحد پول دلخواه)", "100000", FieldKind.NUMBER)), null) { a -> val area=a.positive(0);val w=a.positive(1)/100;val h=a.positive(2)/100;val extra=a.nonnegative(3).also{require(it<=100)};val tiles=kotlin.math.ceil(area*(1+extra/100)/(w*h));val boxes=kotlin.math.ceil(tiles/a.int(4,1,10000));"تعداد کاشی: "+fmt(tiles)+"\nتعداد بسته: "+fmt(boxes)+"\nهزینه تقریبی: "+money(boxes*a.nonnegative(5)) },
    SuiteTool("baios.convert-angle", "مبدل زاویه", "تبدیل میان درجه، رادیان و گراد", SuiteCategory.CONVERT, "baios:original; roadmap", listOf(ToolField("مقدار", "180", FieldKind.NUMBER), ToolField("واحد مبدأ", "درجه", FieldKind.CHOICE, listOf("درجه", "رادیان", "گراد"))), null) { a -> val deg=when(a[1]){"درجه"->a.n(0);"رادیان"->a.n(0)*180/Math.PI;else->a.n(0)*0.9};"درجه: "+fmt(deg)+"\nرادیان: "+fmt(deg*Math.PI/180)+"\nگراد: "+fmt(deg/0.9) },
    SuiteTool("baios.math-torque", "محاسبه گشتاور", "محاسبه گشتاور از نیروی نیوتنی، بازوی متر و زاویه؛ مقدار نیرو به پوند-نیرو نیز نمایش داده می‌شود", SuiteCategory.MATH, "baios:original; roadmap", listOf(ToolField("نیرو (نیوتن)", "20", FieldKind.NUMBER), ToolField("طول بازو (متر)", "0.5", FieldKind.NUMBER), ToolField("زاویه نیرو با بازو (درجه)", "90", FieldKind.NUMBER)), null) { a -> val force=a.nonnegative(0);val angle=a.n(2).also{require(it in 0.0..180.0)};val torque=force*a.nonnegative(1)*kotlin.math.sin(Math.toRadians(angle));"گشتاور: "+fmt(torque)+" نیوتن‌متر\nنیرو: "+fmt(force/4.4482216152605)+" پوند-نیرو" },
    SuiteTool("baios.life-wallpaper", "برآورد کاغذدیواری", "تعداد رول با توجه به طول مجموع دیوارها، ارتفاع و ابعاد رول و پرت", SuiteCategory.LIFE, "baios:original; roadmap", listOf(ToolField("طول مجموع دیوارها (متر)", "12", FieldKind.NUMBER), ToolField("ارتفاع دیوار (متر)", "2.6", FieldKind.NUMBER), ToolField("عرض رول (متر)", "0.53", FieldKind.NUMBER), ToolField("طول رول (متر)", "10", FieldKind.NUMBER), ToolField("طول اضافی هر نوار (متر)", "0.2", FieldKind.NUMBER)), null) { a -> val strips=kotlin.math.ceil(a.positive(0)/a.positive(2));val per=kotlin.math.floor(a.positive(3)/(a.positive(1)+a.nonnegative(4)));require(per>=1);"تعداد نوار: "+fmt(strips)+"\nتعداد نوار در رول: "+fmt(per)+"\nتعداد رول تقریبی: "+fmt(kotlin.math.ceil(strips/per))+"\nالگوی تکرارشونده و بازشوها در محاسبه لحاظ نشده‌اند." },
    SuiteTool("baios.life-box-packing", "ظرفیت جعبه", "برآورد تعداد بسته‌های مستطیلی یکسان در جعبه با بهترین جهت یکنواخت", SuiteCategory.LIFE, "baios:original; roadmap", listOf(ToolField("طول داخلی جعبه", "60", FieldKind.NUMBER), ToolField("عرض داخلی جعبه", "40", FieldKind.NUMBER), ToolField("ارتفاع داخلی جعبه", "30", FieldKind.NUMBER), ToolField("طول بسته", "20", FieldKind.NUMBER), ToolField("عرض بسته", "10", FieldKind.NUMBER), ToolField("ارتفاع بسته", "5", FieldKind.NUMBER)), null) { a -> val box=(0..2).map{a.positive(it)};val item=(3..5).map{a.positive(it)};val order=listOf(listOf(0,1,2),listOf(0,2,1),listOf(1,0,2),listOf(1,2,0),listOf(2,0,1),listOf(2,1,0));val count=order.maxOf{p->(0..2).fold(1.0){acc,i->acc*kotlin.math.floor(box[i]/item[p[i]])}};"ظرفیت تقریبی: "+fmt(count)+" بسته\nهمه ابعاد باید یک واحد داشته باشند؛ چیدمان مختلط بررسی نمی‌شود." },
    SuiteTool("baios.digital-download-time", "برآورد زمان دانلود", "زمان نظری دانلود با حجم مگابایت و سرعت مگابیت بر ثانیه", SuiteCategory.DIGITAL, "baios:original; roadmap", listOf(ToolField("حجم (مگابایت ده‌دهی)", "1000", FieldKind.NUMBER), ToolField("سرعت (مگابیت بر ثانیه)", "20", FieldKind.NUMBER)), null) { a -> val seconds=a.nonnegative(0)*8/a.positive(1);"ثانیه: "+fmt(seconds)+"\nدقیقه: "+fmt(seconds/60)+"\nساعت: "+fmt(seconds/3600)+"\nسرعت واقعی ممکن است کمتر باشد." },
    SuiteTool("baios.list-random-teams", "تقسیم تصادفی به تیم‌ها", "گروه‌بندی افراد با اندازه تقریباً یکسان و ترتیب تصادفی", SuiteCategory.LIST, "baios:original; roadmap", listOf(ToolField("نام هر نفر در یک سطر", "علی\nمینا\nرضا\nسارا", FieldKind.MULTILINE), ToolField("تعداد تیم‌ها", "2", FieldKind.NUMBER)), null) { a -> val people=a.lines(0).toMutableList();require(people.isNotEmpty());val teams=a.int(1,1,minOf(people.size,100));java.util.Collections.shuffle(people,random);val groups=List(teams){mutableListOf<String>()};people.forEachIndexed{i,v->groups[i%teams].add(v)};groups.mapIndexed{i,g->"تیم "+(i+1)+": "+g.joinToString("، ")}.joinToString("\n") },
    SuiteTool("baios.date-expiry-status", "محاسبه پایان اعتبار", "تعیین تاریخ پایان از روز آغاز و مدت روزشمار، همراه وضعیت نسبت به امروز", SuiteCategory.TIME, "baios:original; roadmap", listOf(ToolField("تاریخ شروع میلادی (سال-ماه-روز)", "2025-01-01", FieldKind.TEXT), ToolField("مدت اعتبار (روز)", "365", FieldKind.NUMBER)), null) { a -> val expiry=a.date(0).plusDays(a.int(1,0,36500).toLong());val remaining=java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(),expiry);"تاریخ پایان: "+expiry.toString()+"\n"+when{remaining>0->remaining.toString()+" روز باقی است.";remaining==0L->"امروز پایان اعتبار است.";else->(-remaining).toString()+" روز از پایان گذشته است."} }
)
