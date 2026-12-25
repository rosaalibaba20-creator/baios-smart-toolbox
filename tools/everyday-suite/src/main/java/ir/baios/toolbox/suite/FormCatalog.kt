/*
 * Selected algorithms ported to Kotlin from iib0011/omni-tools (18e02bac593b7b3d91a8932b5b23d9a409033529), MIT.
 * Source-specific attribution is retained per entry and in the import register.
 * Original Android host UI and BAIOS additions remain separate from upstream apps.
 */
package ir.baios.toolbox.suite

import java.math.BigInteger
import java.net.URLEncoder
import java.net.URLDecoder
import java.security.MessageDigest
import java.time.Duration
import java.time.LocalDateTime
import java.time.Period
import java.time.Year
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Base64
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

internal val formTools: List<SuiteTool> = listOf(
    SuiteTool(
        "baios.text-stats", "آمار متن", "شمارش واژه، نویسه، سطر و جمله", SuiteCategory.TEXT,
        "devtoys:TextStatsTool.kt", listOf(ToolField("متن", "سلام دنیا\nسلام بایوس", FieldKind.MULTILINE)), null
    ) { a -> val s = computeTextStats(a[0]); "واژه: ${s.words}\nنویسه: ${s.codePoints}\nسطر: ${s.lines}\nجمله: ${s.sentences}\nبایت UTF-8: ${s.utf8Bytes}" },
    SuiteTool(
        "baios.text-dedupe", "حذف خطوط تکراری", "نگه‌داشتن اولین نمونه هر خط", SuiteCategory.TEXT,
        "omni:string/remove-duplicate-lines", listOf(ToolField("متن", "الف\nب\nالف", FieldKind.MULTILINE)), "الف\nب"
    ) { a -> a[0].lines().distinct().joinToString("\n") },
    SuiteTool(
        "baios.text-case", "تغییر حروف لاتین", "بزرگ، کوچک و عنوان", SuiteCategory.TEXT,
        "omni:string/uppercase", listOf(ToolField("متن", "Hello world", FieldKind.MULTILINE), ToolField("حالت", "حروف بزرگ", FieldKind.CHOICE, listOf("حروف بزرگ", "حروف کوچک", "عنوان"))), "HELLO WORLD"
    ) { a -> when (a[1]) { "حروف بزرگ" -> a[0].uppercase(Locale.ROOT); "حروف کوچک" -> a[0].lowercase(Locale.ROOT); else -> a[0].lowercase(Locale.ROOT).split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.titlecase(Locale.ROOT) } } } },
    SuiteTool(
        "baios.text-normalize-fa", "پاک‌سازی متن فارسی", "یکسان‌سازی ی و ک و ارقام", SuiteCategory.TEXT,
        "baios:original", listOf(ToolField("متن", "كتاب ١٢", FieldKind.MULTILINE)), "کتاب 12"
    ) { a -> normalizeDigits(a[0].replace('ي','ی').replace('ك','ک')) },
    SuiteTool(
        "baios.text-whitespace", "حذف فاصله اضافی", "تبدیل فاصله‌های پی‌درپی به یک فاصله", SuiteCategory.TEXT,
        "baios:original", listOf(ToolField("متن", "سلام   دنیا", FieldKind.MULTILINE)), "سلام دنیا"
    ) { a -> a[0].lines().joinToString("\n") { it.trim().replace(Regex("[\\t ]+"), " ") } },
    SuiteTool(
        "baios.text-remove-empty", "حذف خطوط خالی", "مرتب‌سازی متن و یادداشت‌ها", SuiteCategory.TEXT,
        "omni:list/find-unique", listOf(ToolField("متن", "الف\n\nب", FieldKind.MULTILINE)), "الف\nب"
    ) { a -> a[0].lines().filter { it.isNotBlank() }.joinToString("\n") },
    SuiteTool(
        "baios.text-find-replace", "جست‌وجو و جایگزینی", "جایگزینی عبارت در متن به‌صورت محلی", SuiteCategory.TEXT,
        "omni:string/text-replacer", listOf(ToolField("متن", "سلام دنیا", FieldKind.MULTILINE), ToolField("عبارت قبلی", "دنیا", FieldKind.TEXT), ToolField("عبارت جدید", "بایوس", FieldKind.TEXT)), "سلام بایوس"
    ) { a -> require(a[1].isNotEmpty()); a[0].replace(a[1],a[2]) },
    SuiteTool(
        "baios.text-emails", "استخراج ایمیل از متن", "فهرست نشانی‌های یکتا در متن واردشده", SuiteCategory.TEXT,
        "omni:string/email-extractor", listOf(ToolField("متن", "a@example.com b@example.com a@example.com", FieldKind.MULTILINE)), "a@example.com\nb@example.com"
    ) { a -> Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""").findAll(a[0]).map { it.value }.distinct().toList().ifEmpty { listOf("ایمیلی پیدا نشد.") }.joinToString("\n") },
    SuiteTool(
        "baios.text-urls", "استخراج پیوندها", "جداکردن آدرس‌های وب از متن", SuiteCategory.TEXT,
        "baios:original", listOf(ToolField("متن", "https://example.com و https://example.org", FieldKind.MULTILINE)), "https://example.com\nhttps://example.org"
    ) { a -> Regex("""https?://[^\s<>"']+""").findAll(a[0]).map { it.value.trimEnd('.',',','،',')',']') }.distinct().toList().ifEmpty { listOf("پیوندی پیدا نشد.") }.joinToString("\n") },
    SuiteTool(
        "baios.text-numbers", "استخراج عددها", "جداکردن اعداد صحیح و اعشاری از متن", SuiteCategory.TEXT,
        "omni:number/sum", listOf(ToolField("متن", "۱۲ و 3.5", FieldKind.MULTILINE)), "12\n3.5"
    ) { a -> Regex("""-?\d+(?:\.\d+)?""").findAll(normalizeDigits(a[0])).map { it.value }.toList().ifEmpty { listOf("عددی پیدا نشد.") }.joinToString("\n") },
    SuiteTool(
        "baios.text-reverse", "معکوس متن", "معکوس کردن نقاط کد یونیکد", SuiteCategory.TEXT,
        "omni:string/reverse", listOf(ToolField("متن", "abc", FieldKind.MULTILINE)), "cba"
    ) { a -> a[0].codePoints().toArray().reversedArray().let { buildString { it.forEach { cp -> appendCodePoint(cp) } } } },
    SuiteTool(
        "baios.text-palindrome", "آزمون وارون‌خوانی", "بررسی یکسان بودن متن از دو جهت", SuiteCategory.TEXT,
        "omni:string/palindrome", listOf(ToolField("متن", "level", FieldKind.MULTILINE)), "وارون‌خوان است"
    ) { a -> val clean = a[0].lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }; require(clean.isNotEmpty()); if (clean == clean.reversed()) "وارون‌خوان است" else "وارون‌خوان نیست" },
    SuiteTool(
        "baios.text-repeat", "تکرار متن", "تکرار محدود یک عبارت", SuiteCategory.TEXT,
        "omni:string/repeat", listOf(ToolField("متن", "سلام", FieldKind.TEXT), ToolField("تعداد", "3", FieldKind.NUMBER)), "سلام\nسلام\nسلام"
    ) { a -> val count = a.int(1,1,100); require(a[0].length * count <= 50000); List(count){a[0]}.joinToString("\n") },
    SuiteTool(
        "baios.text-truncate", "کوتاه کردن متن", "برش بر اساس تعداد نویسه یونیکد", SuiteCategory.TEXT,
        "omni:string/truncate", listOf(ToolField("متن", "abcdef", FieldKind.MULTILINE), ToolField("حداکثر نویسه", "3", FieldKind.NUMBER)), "abc"
    ) { a -> val cps = a[0].codePoints().toArray(); val len = a.int(1,0,20000).coerceAtMost(cps.size); buildString { cps.take(len).forEach { cp -> appendCodePoint(cp) } } },
    SuiteTool(
        "baios.text-join", "اتصال خطوط", "تبدیل سطرها به متن با جداکننده", SuiteCategory.TEXT,
        "omni:string/join", listOf(ToolField("متن", "الف\nب", FieldKind.MULTILINE), ToolField("جداکننده", "، ", FieldKind.TEXT)), "الف، ب"
    ) { a -> a[0].lines().joinToString(a[1]) },
    SuiteTool(
        "baios.text-split", "تفکیک متن", "جدا کردن عبارت‌ها در خط‌های جداگانه", SuiteCategory.TEXT,
        "omni:string/split", listOf(ToolField("متن", "سیب،موز", FieldKind.MULTILINE), ToolField("جداکننده", "،", FieldKind.TEXT)), "سیب\nموز"
    ) { a -> require(a[1].isNotEmpty()); a[0].split(a[1]).joinToString("\n") },
    SuiteTool(
        "baios.text-hidden", "شناسایی نویسه نامرئی", "نمایش کنترل‌های یونیکد و جهت‌دهی", SuiteCategory.TEXT,
        "omni:string/hidden-character-detector", listOf(ToolField("متن", "A‌B", FieldKind.MULTILINE)), null
    ) { a -> val found = a[0].mapIndexedNotNull { i,c -> if (Character.getType(c) == Character.FORMAT.toInt()) "موقعیت ${i+1}: U+${c.code.toString(16).uppercase()}" else null }; found.ifEmpty { listOf("نویسه کنترلی نامرئی پیدا نشد.") }.joinToString("\n") },
    SuiteTool(
        "baios.text-slug", "ساخت نامک", "ساخت نام پیوند با خط تیره", SuiteCategory.TEXT,
        "omni:string/slug-generator", listOf(ToolField("عنوان", "Hello World", FieldKind.TEXT)), "hello-world"
    ) { a -> a[0].lowercase(Locale.ROOT).trim().replace(Regex("""[^\p{L}\p{N}]+"""),"-").trim('-') },
    SuiteTool(
        "baios.list-sort", "مرتب‌کردن فهرست", "مرتب‌سازی صعودی یا نزولی، فارسی و لاتین", SuiteCategory.LIST,
        "omni:list/sort", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE), ToolField("ترتیب", "صعودی", FieldKind.CHOICE, listOf("صعودی", "نزولی"))), null
    ) { a -> val collator = java.text.Collator.getInstance(Locale.forLanguageTag("fa")); val sorted = a.lines(0).sortedWith(collator); (if(a[1]=="نزولی") sorted.reversed() else sorted).joinToString("\n") },
    SuiteTool(
        "baios.list-reverse", "معکوس فهرست", "تغییر ترتیب سطرهای فهرست", SuiteCategory.LIST,
        "omni:list/reverse", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE)), "پرتقال\nسیب\nموز\nسیب"
    ) { a -> a.lines(0).reversed().joinToString("\n") },
    SuiteTool(
        "baios.list-shuffle", "قرعه و ترتیب تصادفی", "به‌هم‌زدن ترتیب موارد برای انتخاب منصفانه", SuiteCategory.LIST,
        "omni:list/shuffle", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE)), null
    ) { a -> a.lines(0).toMutableList().also{java.util.Collections.shuffle(it,random)}.joinToString("\n") },
    SuiteTool(
        "baios.list-single", "موارد تک‌بار", "فقط مواردی که تکرار نشده‌اند", SuiteCategory.LIST,
        "omni:list/find-unique", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE)), "موز\nپرتقال"
    ) { a -> val items = a.lines(0); val counts = items.groupingBy{it}.eachCount(); items.filter{counts[it]==1}.joinToString("\n").ifEmpty{"مورد تک‌بار وجود ندارد."} },
    SuiteTool(
        "baios.list-frequency", "فراوانی فهرست", "شمارش و رتبه‌بندی موارد", SuiteCategory.LIST,
        "omni:list/find-most-popular", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE)), "سیب: 2\nموز: 1\nپرتقال: 1"
    ) { a -> a.lines(0).groupingBy{it}.eachCount().entries.sortedByDescending{it.value}.joinToString("\n"){"${it.key}: ${it.value}"} },
    SuiteTool(
        "baios.list-group", "گروه‌بندی فهرست", "تقسیم موارد به گروه‌های هم‌اندازه", SuiteCategory.LIST,
        "omni:list/group", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE), ToolField("اندازه گروه", "2", FieldKind.NUMBER)), null
    ) { a -> a.lines(0).chunked(a.int(1,1,100)).mapIndexed{i,g -> "گروه ${i+1}: ${g.joinToString("، ")}"}.joinToString("\n") },
    SuiteTool(
        "baios.list-rotate", "چرخش فهرست", "انتقال چند مورد اول به انتهای فهرست", SuiteCategory.LIST,
        "omni:list/rotate", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE), ToolField("تعداد جابه‌جایی", "1", FieldKind.NUMBER)), null
    ) { a -> val l = a.lines(0); require(l.isNotEmpty()); val step = a.int(1,0,100000)%l.size; (l.drop(step)+l.take(step)).joinToString("\n") },
    SuiteTool(
        "baios.list-limit", "انتخاب ابتدا یا انتهای فهرست", "نگه‌داشتن تعداد مشخصی از موارد", SuiteCategory.LIST,
        "omni:list/truncate", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE), ToolField("تعداد", "2", FieldKind.NUMBER), ToolField("بخش", "ابتدا", FieldKind.CHOICE, listOf("ابتدا", "انتها"))), null
    ) { a -> val n=a.int(1,1,10000); (if(a[2]=="انتها") a.lines(0).takeLast(n) else a.lines(0).take(n)).joinToString("\n") },
    SuiteTool(
        "baios.list-wrap", "پیشوند و پسوند موارد", "افزودن عبارت پیرامون هر مورد", SuiteCategory.LIST,
        "omni:list/wrap", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE), ToolField("پیشوند", "[", FieldKind.TEXT), ToolField("پسوند", "]", FieldKind.TEXT)), null
    ) { a -> a.lines(0).joinToString("\n"){a[1]+it+a[2]} },
    SuiteTool(
        "baios.list-unwrap", "حذف پیشوند و پسوند", "حذف عبارت مشخص از ابتدا و انتهای هر خط", SuiteCategory.LIST,
        "omni:list/unwrap", listOf(ToolField("فهرست", "[سیب]\n[موز]", FieldKind.MULTILINE), ToolField("پیشوند", "[", FieldKind.TEXT), ToolField("پسوند", "]", FieldKind.TEXT)), "سیب\nموز"
    ) { a -> a.lines(0).joinToString("\n"){it.removePrefix(a[1]).removeSuffix(a[2])} },
    SuiteTool(
        "baios.list-compare", "مقایسه دو فهرست", "نمایش موارد مشترک و منحصر به هر فهرست", SuiteCategory.LIST,
        "baios:original", listOf(ToolField("فهرست اول", "سیب\nموز", FieldKind.MULTILINE), ToolField("فهرست دوم", "موز\nانار", FieldKind.MULTILINE)), null
    ) { a -> val x=a.lines(0).toSet();val y=a.lines(1).toSet(); "مشترک: "+x.intersect(y).joinToString("، ")+"\nفقط اول: "+(x-y).joinToString("، ")+"\nفقط دوم: "+(y-x).joinToString("، ") },
    SuiteTool(
        "baios.list-number", "شماره‌گذاری فهرست", "تولید لیست شماره‌دار", SuiteCategory.LIST,
        "baios:original", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE)), null
    ) { a -> a.lines(0).mapIndexed{i,item->"${i+1}. $item"}.joinToString("\n") },
    SuiteTool(
        "baios.math-summary", "آمار اعداد", "جمع، میانگین، کمترین، بیشترین و میانه", SuiteCategory.MATH,
        "omni:number/sum", listOf(ToolField("اعداد؛ جدا با فاصله یا سطر", "1 2 3 4", FieldKind.MULTILINE)), null
    ) { a -> val xs=a.numbers(0).sorted();val m=xs.size/2;val median=if(xs.size%2==0) (xs[m-1]+xs[m])/2 else xs[m]; "تعداد: ${xs.size}\nجمع: ${fmt(xs.sum())}\nمیانگین: ${fmt(xs.average())}\nمیانه: ${fmt(median)}\nکمینه: ${fmt(xs.first())}\nبیشینه: ${fmt(xs.last())}" },
    SuiteTool(
        "baios.math-percent", "محاسبه درصد", "درصدی از یک مقدار", SuiteCategory.MATH,
        "baios:original", listOf(ToolField("مقدار", "250", FieldKind.NUMBER), ToolField("درصد", "20", FieldKind.NUMBER)), "50"
    ) { a -> fmt(a.n(0)*a.n(1)/100) },
    SuiteTool(
        "baios.math-change", "درصد تغییر", "محاسبه افزایش یا کاهش نسبت به مقدار اولیه", SuiteCategory.MATH,
        "baios:original", listOf(ToolField("مقدار اولیه", "100", FieldKind.NUMBER), ToolField("مقدار نهایی", "125", FieldKind.NUMBER)), "25%"
    ) { a -> require(a.n(0)!=0.0); fmt((a.n(1)-a.n(0))/abs(a.n(0))*100)+"%" },
    SuiteTool(
        "baios.math-sequence", "دنباله حسابی", "ساخت دنباله با اختلاف ثابت", SuiteCategory.MATH,
        "omni:number/arithmetic-sequence", listOf(ToolField("عدد آغازین", "2", FieldKind.NUMBER), ToolField("اختلاف", "3", FieldKind.NUMBER), ToolField("تعداد", "4", FieldKind.NUMBER)), "2\n5\n8\n11"
    ) { a -> List(a.int(2,1,1000)){i->fmt(a.n(0)+i*a.n(1))}.joinToString("\n") },
    SuiteTool(
        "baios.math-ratio", "تناسب مستقیم", "یافتن مقدار متناسب با نسبت معلوم", SuiteCategory.MATH,
        "baios:original", listOf(ToolField("مقدار A", "2", FieldKind.NUMBER), ToolField("مقدار B", "10", FieldKind.NUMBER), ToolField("مقدار C", "6", FieldKind.NUMBER)), "30"
    ) { a -> require(a.n(0)!=0.0);fmt(a.n(1)*a.n(2)/a.n(0)) },
    SuiteTool(
        "baios.math-circle", "محاسبه دایره", "مساحت و محیط بر اساس شعاع", SuiteCategory.MATH,
        "baios:original", listOf(ToolField("شعاع", "2", FieldKind.NUMBER)), null
    ) { a -> val r=a.nonnegative(0); "مساحت: "+fmt(PI*r*r)+"\nمحیط: "+fmt(2*PI*r) },
    SuiteTool(
        "baios.math-rectangle", "محاسبه مستطیل", "مساحت، محیط و قطر", SuiteCategory.MATH,
        "baios:original", listOf(ToolField("طول", "3", FieldKind.NUMBER), ToolField("عرض", "4", FieldKind.NUMBER)), "مساحت: 12\nمحیط: 14\nقطر: 5"
    ) { a -> val x=a.nonnegative(0);val y=a.nonnegative(1); "مساحت: "+fmt(x*y)+"\nمحیط: "+fmt(2*(x+y))+"\nقطر: "+fmt(hypot(x,y)) },
    SuiteTool(
        "baios.math-triangle", "مساحت مثلث", "محاسبه مساحت با قاعده و ارتفاع", SuiteCategory.MATH,
        "baios:original", listOf(ToolField("قاعده", "10", FieldKind.NUMBER), ToolField("ارتفاع", "4", FieldKind.NUMBER)), "20"
    ) { a -> fmt(a.nonnegative(0)*a.nonnegative(1)/2) },
    SuiteTool(
        "baios.math-volume", "حجم مکعب مستطیل", "حجم و مساحت سطح", SuiteCategory.MATH,
        "baios:original", listOf(ToolField("طول", "2", FieldKind.NUMBER), ToolField("عرض", "3", FieldKind.NUMBER), ToolField("ارتفاع", "4", FieldKind.NUMBER)), "حجم: 24\nمساحت سطح: 52"
    ) { a -> val x=a.nonnegative(0);val y=a.nonnegative(1);val z=a.nonnegative(2); "حجم: "+fmt(x*y*z)+"\nمساحت سطح: "+fmt(2*(x*y+x*z+y*z)) },
    SuiteTool(
        "baios.math-prime", "آزمون عدد اول", "بررسی اول بودن عدد صحیح", SuiteCategory.MATH,
        "baios:original", listOf(ToolField("عدد صحیح", "97", FieldKind.NUMBER)), "عدد اول است"
    ) { a -> val n=a.int(0,2,1000000000); if((2..sqrt(n.toDouble()).toInt()).none{n%it==0}) "عدد اول است" else "عدد اول نیست" },
    SuiteTool(
        "baios.life-discount", "قیمت پس از تخفیف", "محاسبه مبلغ نهایی و مقدار صرفه‌جویی", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("قیمت اولیه", "200", FieldKind.NUMBER), ToolField("درصد تخفیف", "25", FieldKind.NUMBER)), "قیمت نهایی: 150\nتخفیف: 50"
    ) { a -> val p=a.nonnegative(0);val d=a.n(1);require(d in 0.0..100.0); "قیمت نهایی: "+money(p*(1-d/100))+"\nتخفیف: "+money(p*d/100) },
    SuiteTool(
        "baios.life-bill-split", "دُنگی", "تقسیم صورتحساب بین افراد", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("کل مبلغ", "1200", FieldKind.NUMBER), ToolField("تعداد افراد", "4", FieldKind.NUMBER)), "300"
    ) { a -> money(a.nonnegative(0)/a.int(1,1,10000)) },
    SuiteTool(
        "baios.life-tip", "محاسبه انعام", "انعام و مجموع پرداختی", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("صورتحساب", "100", FieldKind.NUMBER), ToolField("درصد انعام", "10", FieldKind.NUMBER)), "انعام: 10\nمجموع: 110"
    ) { a -> val cost=a.nonnegative(0);val tip=cost*a.nonnegative(1)/100; "انعام: "+money(tip)+"\nمجموع: "+money(cost+tip) },
    SuiteTool(
        "baios.life-unit-price", "مقایسه قیمت واحد", "مقایسه دو بسته بر اساس وزن یا تعداد هم‌واحد", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("قیمت بسته اول", "120", FieldKind.NUMBER), ToolField("مقدار بسته اول", "3", FieldKind.NUMBER), ToolField("قیمت بسته دوم", "150", FieldKind.NUMBER), ToolField("مقدار بسته دوم", "5", FieldKind.NUMBER)), "واحد اول: 40\nواحد دوم: 30\nبسته دوم ارزان‌تر است"
    ) { a -> val x=a.nonnegative(0)/a.positive(1);val y=a.nonnegative(2)/a.positive(3); "واحد اول: "+money(x)+"\nواحد دوم: "+money(y)+"\n"+when{abs(x-y)<1e-9->"قیمت واحد برابر";x<y->"بسته اول ارزان‌تر است";else->"بسته دوم ارزان‌تر است"} },
    SuiteTool(
        "baios.life-tax", "افزودن مالیات فرضی", "برآورد عددی از مبلغ و درصد واردشده", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("مبلغ قبل از مالیات", "100", FieldKind.NUMBER), ToolField("درصد", "9", FieldKind.NUMBER)), null
    ) { a -> val x=a.nonnegative(0);val tax=x*a.nonnegative(1)/100; "مالیات محاسباتی: "+money(tax)+"\nمجموع: "+money(x+tax) },
    SuiteTool(
        "baios.life-budget", "مانده بودجه", "تفاضل درآمد و هزینه‌های واردشده", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("درآمد", "1000", FieldKind.NUMBER), ToolField("هزینه‌ها؛ جدا با سطر", "200\n150\n100", FieldKind.MULTILINE)), "کل هزینه: 450\nمانده: 550"
    ) { a -> val cost=a.numbers(1).also{require(it.all{v->v>=0})}.sum(); "کل هزینه: "+money(cost)+"\nمانده: "+money(a.nonnegative(0)-cost) },
    SuiteTool(
        "baios.life-savings", "هدف پس‌انداز", "محاسبه مبلغ ماهانه برای هدف عددی", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("هدف", "1000", FieldKind.NUMBER), ToolField("موجودی فعلی", "200", FieldKind.NUMBER), ToolField("تعداد ماه", "4", FieldKind.NUMBER)), "مانده هدف: 800\nماهانه: 200"
    ) { a -> val remaining=(a.nonnegative(0)-a.nonnegative(1)).coerceAtLeast(0.0); "مانده هدف: "+money(remaining)+"\nماهانه: "+money(remaining/a.int(2,1,1200)) },
    SuiteTool(
        "baios.life-fuel", "هزینه سوخت سفر", "برآورد مصرف و هزینه با مسافت واردشده", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("مسافت (کیلومتر)", "300", FieldKind.NUMBER), ToolField("لیتر در ۱۰۰ کیلومتر", "7", FieldKind.NUMBER), ToolField("قیمت هر لیتر", "2", FieldKind.NUMBER)), "مصرف (لیتر): 21\nهزینه: 42"
    ) { a -> val liters=a.nonnegative(0)*a.nonnegative(1)/100; "مصرف (لیتر): "+fmt(liters)+"\nهزینه: "+money(liters*a.nonnegative(2)) },
    SuiteTool(
        "baios.life-electricity", "هزینه مصرف برق", "انرژی و هزینه تخمینی وسیله برقی", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("توان (وات)", "1000", FieldKind.NUMBER), ToolField("ساعت مصرف", "2", FieldKind.NUMBER), ToolField("هزینه هر کیلووات‌ساعت", "3", FieldKind.NUMBER)), "انرژی (kWh): 2\nهزینه: 6"
    ) { a -> val kwh=a.nonnegative(0)*a.nonnegative(1)/1000; "انرژی (kWh): "+fmt(kwh)+"\nهزینه: "+money(kwh*a.nonnegative(2)) },
    SuiteTool(
        "baios.life-travel-time", "مدت سفر", "برآورد زمان با مسافت و سرعت متوسط", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("مسافت کیلومتر", "150", FieldKind.NUMBER), ToolField("سرعت متوسط km/h", "60", FieldKind.NUMBER)), "ساعت: 2.5\nدقیقه: 150"
    ) { a -> val h=a.nonnegative(0)/a.positive(1); "ساعت: "+fmt(h)+"\nدقیقه: "+fmt(h*60) },
    SuiteTool(
        "baios.life-recipe", "تنظیم مقدار دستور غذا", "تغییر مقدار مواد بر اساس تعداد نفرات", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("مقدار ماده اولیه", "250", FieldKind.NUMBER), ToolField("نفرات قبلی", "4", FieldKind.NUMBER), ToolField("نفرات جدید", "6", FieldKind.NUMBER)), "375"
    ) { a -> fmt(a.nonnegative(0)*a.positive(2)/a.positive(1)) },
    SuiteTool(
        "baios.life-paint", "برآورد رنگ دیوار", "تخمین لیتر رنگ بر اساس مساحت و پوشش درج‌شده روی محصول", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("مساحت (متر مربع)", "30", FieldKind.NUMBER), ToolField("پوشش هر لیتر (متر مربع)", "10", FieldKind.NUMBER), ToolField("تعداد دست رنگ", "2", FieldKind.NUMBER)), "6 لیتر (برآورد)"
    ) { a -> fmt(a.nonnegative(0)/a.positive(1)*a.int(2,1,20))+" لیتر (برآورد)" },
    SuiteTool(
        "baios.life-profit", "سود و درصد حاشیه", "تفاضل قیمت فروش و هزینه خرید", SuiteCategory.LIFE,
        "baios:original", listOf(ToolField("هزینه", "80", FieldKind.NUMBER), ToolField("قیمت فروش", "100", FieldKind.NUMBER)), "سود: 20\nحاشیه نسبت به فروش: 20%"
    ) { a -> val c=a.nonnegative(0);val p=a.positive(1); "سود: "+money(p-c)+"\nحاشیه نسبت به فروش: "+fmt((p-c)/p*100)+"%" },
    SuiteTool(
        "baios.date-difference", "فاصله دو تاریخ", "تعداد روز و هفته بین دو تاریخ میلادی", SuiteCategory.TIME,
        "omni:time/time-between-dates", listOf(ToolField("تاریخ آغاز YYYY-MM-DD", "2026-01-01", FieldKind.TEXT), ToolField("تاریخ پایان YYYY-MM-DD", "2026-01-08", FieldKind.TEXT)), "روز: 7\nهفته: 1"
    ) { a -> val days=ChronoUnit.DAYS.between(a.date(0),a.date(1)); "روز: $days\nهفته: "+fmt(days/7.0) },
    SuiteTool(
        "baios.date-add", "محاسبه تاریخ آینده", "افزودن یا کم کردن روز از تاریخ میلادی", SuiteCategory.TIME,
        "baios:original", listOf(ToolField("تاریخ YYYY-MM-DD", "2026-01-01", FieldKind.TEXT), ToolField("تعداد روز (منفی مجاز)", "10", FieldKind.NUMBER)), "2026-01-11"
    ) { a -> a.date(0).plusDays(a.int(1,-1000000,1000000).toLong()).toString() },
    SuiteTool(
        "baios.date-weekday", "روز هفته", "تعیین روز هفته یک تاریخ میلادی", SuiteCategory.TIME,
        "omni:time/date-weekday-calculator", listOf(ToolField("تاریخ YYYY-MM-DD", "2026-01-01", FieldKind.TEXT)), "پنجشنبه"
    ) { a -> listOf("دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه","شنبه","یکشنبه")[a.date(0).dayOfWeek.value-1] },
    SuiteTool(
        "baios.date-age", "سن تقویمی", "اختلاف سال، ماه و روز بین دو تاریخ", SuiteCategory.TIME,
        "baios:original", listOf(ToolField("تاریخ تولد میلادی", "2000-01-01", FieldKind.TEXT), ToolField("تاریخ مبنا", "2026-01-02", FieldKind.TEXT)), "26 سال، 0 ماه، 1 روز"
    ) { a -> val from=a.date(0);val to=a.date(1);require(!to.isBefore(from));val p=Period.between(from,to);"${p.years} سال، ${p.months} ماه، ${p.days} روز" },
    SuiteTool(
        "baios.date-leap", "سال کبیسه میلادی", "بررسی کبیسه بودن سال", SuiteCategory.TIME,
        "omni:time/check-leap-years", listOf(ToolField("سال میلادی", "2024", FieldKind.NUMBER)), "کبیسه است"
    ) { a -> if(Year.isLeap(a.int(0,1,9999).toLong())) "کبیسه است" else "کبیسه نیست" },
    SuiteTool(
        "baios.date-business-days", "روزهای کاری", "شمارش دوشنبه تا جمعه، بدون تعطیلات رسمی", SuiteCategory.TIME,
        "devtoys:DateMath.kt", listOf(ToolField("آغاز میلادی (شامل)", "2026-01-05", FieldKind.TEXT), ToolField("پایان میلادی (غیرشامل)", "2026-01-12", FieldKind.TEXT)), "5"
    ) { a -> require(!a.date(1).isBefore(a.date(0)));businessDays(a.date(0),a.date(1)).toString() },
    SuiteTool(
        "baios.date-epoch", "تبدیل زمان یونیکس", "تبدیل عدد ثانیه یونیکس به تاریخ UTC", SuiteCategory.TIME,
        "devtoys:DateMath.kt", listOf(ToolField("ثانیه از 1970", "0", FieldKind.NUMBER)), "1970-01-01T00:00:00Z"
    ) { a -> val v=fromEpoch(Epoch.UNIX_S,normalizeDigits(a[0]),ZoneId.of("UTC")) ?: error("invalid");v.toString() },
    SuiteTool(
        "baios.date-zone", "تبدیل ساعت جهانی", "تبدیل زمان محلی بین مناطق زمانی", SuiteCategory.TIME,
        "baios:original", listOf(ToolField("تاریخ و ساعت YYYY-MM-DDTHH:mm", "2026-01-01T12:00", FieldKind.TEXT), ToolField("مبدأ", "UTC", FieldKind.CHOICE, listOf("UTC", "Asia/Tehran", "Europe/Berlin", "Asia/Seoul", "America/New_York", "Europe/London", "Asia/Dubai")), ToolField("مقصد", "Asia/Tehran", FieldKind.CHOICE, listOf("Asia/Tehran", "UTC", "Europe/Berlin", "Asia/Seoul", "America/New_York", "Europe/London", "Asia/Dubai"))), null
    ) { a -> val local=LocalDateTime.parse(normalizeDigits(a[0]));val zone=ZoneId.of(a[1]);val offsets=zone.rules.getValidOffsets(local);require(offsets.size==1);local.atOffset(offsets[0]).atZoneSameInstant(ZoneId.of(a[2])).toString() },
    SuiteTool(
        "baios.date-duration", "تبدیل مدت زمان", "تبدیل ساعت، دقیقه و ثانیه به کل ثانیه و قالب ساعت", SuiteCategory.TIME,
        "omni:time/convert-time-to-seconds", listOf(ToolField("ساعت", "1", FieldKind.NUMBER), ToolField("دقیقه", "30", FieldKind.NUMBER), ToolField("ثانیه", "10", FieldKind.NUMBER)), "کل ثانیه: 5410\nمدت ISO: PT1H30M10S"
    ) { a -> val s=a.int(0,0,100000).toLong()*3600+a.int(1,0,59)*60+a.int(2,0,59); "کل ثانیه: $s\nمدت ISO: "+Duration.ofSeconds(s) },
    SuiteTool(
        "baios.date-seconds", "ثانیه به مدت زمان", "نمایش روز، ساعت، دقیقه و ثانیه", SuiteCategory.TIME,
        "omni:time/convert-seconds-to-time", listOf(ToolField("کل ثانیه", "3661", FieldKind.NUMBER)), "0 روز، 1 ساعت، 1 دقیقه، 1 ثانیه"
    ) { a -> val n=a.int(0,0,Int.MAX_VALUE);"${n/86400} روز، ${n%86400/3600} ساعت، ${n%3600/60} دقیقه، ${n%60} ثانیه" },
    SuiteTool(
        "baios.digital-base64", "کدگذاری Base64", "کدگذاری و بازگشایی متن UTF-8", SuiteCategory.DIGITAL,
        "omni:string/base64", listOf(ToolField("متن", "سلام", FieldKind.MULTILINE), ToolField("حالت", "کدگذاری", FieldKind.CHOICE, listOf("کدگذاری", "بازگشایی"))), null
    ) { a -> if(a[1]=="کدگذاری") Base64.getEncoder().encodeToString(a[0].toByteArray(Charsets.UTF_8)) else String(Base64.getDecoder().decode(a[0].trim()),Charsets.UTF_8) },
    SuiteTool(
        "baios.digital-url", "کدگذاری URL", "کدگذاری و بازگشایی پارامترهای وب", SuiteCategory.DIGITAL,
        "omni:string/url-encode", listOf(ToolField("متن", "hello world", FieldKind.TEXT), ToolField("حالت", "کدگذاری", FieldKind.CHOICE, listOf("کدگذاری", "بازگشایی"))), "hello+world"
    ) { a -> if(a[1]=="کدگذاری") URLEncoder.encode(a[0],"UTF-8") else URLDecoder.decode(a[0],"UTF-8") },
    SuiteTool(
        "baios.digital-json", "قالب‌بندی JSON", "اعتبارسنجی، مرتب‌کردن نمایش یا فشرده‌سازی JSON", SuiteCategory.DIGITAL,
        "omni:json/prettify", listOf(ToolField("JSON", "{\"a\":1,\"b\":2}", FieldKind.MULTILINE), ToolField("حالت", "خوانا", FieldKind.CHOICE, listOf("خوانا", "فشرده", "اعتبارسنجی"))), null
    ) { a -> formatJson(a[0],a[1]) },
    SuiteTool(
        "baios.digital-uuid", "شناسه UUID", "ساخت شناسه تصادفی یکتا به‌صورت محلی", SuiteCategory.DIGITAL,
        "devtoys:UUIDTool.kt", listOf(ToolField("تعداد شناسه", "1", FieldKind.NUMBER)), null
    ) { a -> List(a.int(0,1,50)){UUID.randomUUID().toString()}.joinToString("\n") },
    SuiteTool(
        "baios.digital-password", "تولید رمز تصادفی", "ساخت رمز با مولد امن دستگاه؛ بدون ذخیره‌سازی", SuiteCategory.DIGITAL,
        "omni:string/password-generator", listOf(ToolField("طول رمز", "20", FieldKind.NUMBER)), null
    ) { a -> generatePassword(a.int(0,12,128)) },
    SuiteTool(
        "baios.digital-hash", "اثر انگشت متن", "محاسبه SHA-256 برای مقایسه صحت متن", SuiteCategory.DIGITAL,
        "devtoys:HashCalculatorTool.kt", listOf(ToolField("متن", "abc", FieldKind.MULTILINE)), "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    ) { a -> MessageDigest.getInstance("SHA-256").digest(a[0].toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it.toInt() and 255)} },
    SuiteTool(
        "baios.digital-random", "عدد تصادفی", "انتخاب عدد صحیح از دامنه مشخص", SuiteCategory.DIGITAL,
        "omni:number/random-number-generator", listOf(ToolField("کمینه", "1", FieldKind.NUMBER), ToolField("بیشینه", "10", FieldKind.NUMBER)), null
    ) { a -> val min=a.int(0,-1000000000,1000000000);val max=a.int(1,-1000000000,1000000000);require(max>=min);(min+random.nextInt(max-min+1)).toString() },
    SuiteTool(
        "baios.digital-choice", "انتخاب تصادفی از فهرست", "قرعه‌کشی محلی برای انتخاب یک گزینه", SuiteCategory.DIGITAL,
        "omni:list/shuffle", listOf(ToolField("فهرست؛ هر مورد در یک خط", "سیب\nموز\nسیب\nپرتقال", FieldKind.MULTILINE)), null
    ) { a -> val xs=a.lines(0);require(xs.isNotEmpty());xs[random.nextInt(xs.size)] },
    SuiteTool(
        "baios.digital-base", "مبدل مبنای عددی", "تبدیل ده‌دهی، دودویی، هشت‌هشتی و شانزده‌شانزدهی", SuiteCategory.DIGITAL,
        "devtoys:NumberBaseConverterTool.kt", listOf(ToolField("عدد", "255", FieldKind.TEXT), ToolField("مبدأ", "10", FieldKind.CHOICE, listOf("10", "2", "8", "16")), ToolField("مقصد", "16", FieldKind.CHOICE, listOf("16", "2", "8", "10"))), "FF"
    ) { a -> BigInteger(normalizeDigits(a[0].trim()),a[1].toInt()).toString(a[2].toInt()).uppercase(Locale.ROOT) },
    SuiteTool(
        "baios.digital-unicode", "شناساگر یونیکد", "نمایش نقاط کد هر نویسه", SuiteCategory.DIGITAL,
        "omni:string/unicode", listOf(ToolField("متن", "A😀", FieldKind.TEXT)), "A — U+0041\n😀 — U+1F600"
    ) { a -> a[0].codePoints().toArray().joinToString("\n"){ cp->String(Character.toChars(cp))+" — U+"+cp.toString(16).uppercase(Locale.ROOT).padStart(4,'0')} },
    SuiteTool(
        "baios.digital-rot13", "تبدیل ROT13", "چرخش حروف لاتین؛ رمزنگاری امن نیست", SuiteCategory.DIGITAL,
        "omni:string/rot13", listOf(ToolField("متن", "hello", FieldKind.TEXT)), "uryyb"
    ) { a -> a[0].map{ c->when(c){in 'a'..'z'->('a'.code+(c-'a'+13)%26).toChar();in 'A'..'Z'->('A'.code+(c-'A'+13)%26).toChar();else->c}}.joinToString("") },
    SuiteTool(
        "baios.color-format", "مبدل فرمت رنگ", "تبدیل HEX یا نام رنگ به فرمت‌های رنگی", SuiteCategory.DESIGN,
        "devtoys:ColorMath.kt", listOf(ToolField("رنگ HEX یا CSS", "#8966CC", FieldKind.TEXT)), null
    ) { a -> val c=parseColor(a[0])?:error("invalid");colorFormats(c).joinToString("\n"){(k,v)->"$k: $v"} },
    SuiteTool(
        "baios.color-contrast", "کنتراست رنگ", "محاسبه نسبت خوانایی رنگ متن و زمینه", SuiteCategory.DESIGN,
        "devtoys:ColorMath.kt", listOf(ToolField("رنگ متن", "#FFFFFF", FieldKind.TEXT), ToolField("رنگ زمینه", "#000000", FieldKind.TEXT)), "نسبت: 21:1\nحداقل 4.5:1 برای متن معمولی"
    ) { a -> val fg=parseColor(a[0])?:error("invalid");val bg=parseColor(a[1])?:error("invalid");val ratio=contrastRatio(fg,bg);"نسبت: "+fmt(ratio)+":1\n"+if(ratio>=4.5)"حداقل 4.5:1 برای متن معمولی" else "کمتر از 4.5:1 برای متن معمولی" },
    SuiteTool(
        "baios.color-palette", "طیف رنگ", "تولید درجه‌های روشن و تیره از یک رنگ", SuiteCategory.DESIGN,
        "devtoys:ColorMath.kt", listOf(ToolField("رنگ پایه", "#8966CC", FieldKind.TEXT)), null
    ) { a -> val c=parseColor(a[0])?:error("invalid");tintScale(c).joinToString("\n"){(step,color)->"$step: "+formatHex(color)} },
    SuiteTool(
        "baios.color-nearest", "نام نزدیک‌ترین رنگ", "یافتن رنگ CSS نزدیک به مقدار ورودی", SuiteCategory.DESIGN,
        "devtoys:ColorMath.kt", listOf(ToolField("رنگ", "#FF0000", FieldKind.TEXT)), null
    ) { a -> "نام استاندارد رنگ: " + nearestNamedColor(parseColor(a[0])?:error("invalid")) },
    SuiteTool(
        "baios.math-calculator", "ماشین حساب ساده", "چهار عمل اصلی روی دو مقدار", SuiteCategory.MATH,
        "baios:original", listOf(ToolField("عدد اول", "10", FieldKind.NUMBER), ToolField("عمل", "+", FieldKind.CHOICE, listOf("+", "−", "×", "÷")), ToolField("عدد دوم", "5", FieldKind.NUMBER)), "15"
    ) { a -> val x=a.n(0);val y=a.n(2);fmt(when(a[1]){"+"->x+y;"−"->x-y;"×"->x*y;else->{require(y!=0.0);x/y}}) },
    SuiteTool(
        "baios.math-gcd", "ب.م.م و ک.م.م", "بزرگ‌ترین مقسوم‌علیه و کوچک‌ترین مضرب مشترک", SuiteCategory.MATH,
        "baios:original", listOf(ToolField("عدد اول", "12", FieldKind.NUMBER), ToolField("عدد دوم", "18", FieldKind.NUMBER)), "ب.م.م: 6\nک.م.م: 36"
    ) { a -> val x=BigInteger.valueOf(a.int(0,1,Int.MAX_VALUE).toLong());val y=BigInteger.valueOf(a.int(1,1,Int.MAX_VALUE).toLong());val gcd=x.gcd(y); "ب.م.م: $gcd\nک.م.م: "+x.divide(gcd).multiply(y) },
    SuiteTool(
        "baios.data-transpose", "جابجایی سطر و ستون CSV", "ترانهاده جدول با رعایت نقل‌قول", SuiteCategory.DATA,
        "omni:csv/transpose-csv", listOf(ToolField("CSV", "a,b\n1,2\n3,4", FieldKind.MULTILINE)), "a,1,3\nb,2,4"
    ) { a -> val rows=parseCsv(a[0]);val count=rows.maxOf{it.size};require(count*rows.size<=100000);encodeCsv(List(count){c->rows.map{it.getOrElse(c){""}}}) },
    SuiteTool(
        "baios.data-csv-tsv", "CSV به TSV", "تبدیل جداکننده و حفظ سلول‌ها", SuiteCategory.DATA,
        "omni:csv/csv-to-tsv", listOf(ToolField("CSV", "a,b\n1,2", FieldKind.MULTILINE)), "a\tb\n1\t2"
    ) { a -> encodeCsv(parseCsv(a[0]),'\t') },
    SuiteTool(
        "baios.data-tsv-csv", "TSV به CSV", "تبدیل جدول تب‌دار به CSV استاندارد", SuiteCategory.DATA,
        "omni:csv/tsv-to-json", listOf(ToolField("TSV", "a\tb\n1\t2", FieldKind.MULTILINE)), "a,b\n1,2"
    ) { a -> encodeCsv(parseCsv(a[0],'\t')) },
    SuiteTool(
        "baios.data-csv-json", "CSV به JSON", "تبدیل ردیف‌ها با عنوان ستون به اشیای JSON", SuiteCategory.DATA,
        "omni:csv/csv-to-json", listOf(ToolField("CSV", "name,age\nAli,25", FieldKind.MULTILINE)), null
    ) { a -> csvToJson(a[0]) },
    SuiteTool(
        "baios.data-json-csv", "JSON به CSV", "تبدیل آرایه اشیای ساده به جدول CSV", SuiteCategory.DATA,
        "omni:json/json-to-csv", listOf(ToolField("JSON", "[{\"name\":\"Ali\",\"age\":25}]", FieldKind.MULTILINE)), null
    ) { a -> jsonToCsv(a[0]) },
    SuiteTool(
        "baios.data-json-sort", "مرتب‌سازی کلیدهای JSON", "مرتب‌سازی بازگشتی کلیدهای شیء", SuiteCategory.DATA,
        "omni:json/sort", listOf(ToolField("JSON", "{\"z\":2,\"a\":1}", FieldKind.MULTILINE)), null
    ) { a -> renderJson(sortJson(parseJson(a[0])),true) },
    SuiteTool(
        "baios.data-csv-check", "بررسی کامل بودن CSV", "شناسایی سطرهای ناقص یا سلول خالی", SuiteCategory.DATA,
        "omni:csv/find-incomplete-csv-records", listOf(ToolField("CSV", "name,age\nAli,\nSara", FieldKind.MULTILINE)), "سطر 2: ستون 2\nسطر 3: ستون 2"
    ) { a -> val rows=parseCsv(a[0]);val width=rows.maxOf{it.size};val issues=rows.mapIndexedNotNull{i,row->val missing=(0 until width).filter{c->row.getOrNull(c).isNullOrBlank()};if(missing.isEmpty())null else "سطر "+(i+1)+": ستون "+missing.joinToString("، "){(it+1).toString()}};issues.ifEmpty{listOf("سطر ناقص یا سلول خالی پیدا نشد.")}.joinToString("\n") }
)
