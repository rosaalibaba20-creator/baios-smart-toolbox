package ir.baios.toolbox.lifeorbit

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import ir.baios.toolbox.rooms.SharedPrefsRoomStore
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * «دنیای زندگی من» — the life orbit restored into the unified app.
 * Ten life domains around the golden voice assistant, exactly as rosa
 * had them in the Smart Life Assistant: منظومه + کاشی‌ها, ماژول‌ها,
 * گزارش شبانه, اوقات شرعی و یادآورهای سالانه. Nothing here replaces an
 * existing section; every domain/module opens a section that already
 * exists in this app.
 */
enum class LifeRoute {
    VOICE, REMINDERS, CALENDAR, SECOND_MEMORY, PLAN_DAY, MY_WEEK,
    WALLET, NEIGHBORHOOD, MODULES, NEEDS, GROUP_BUY, SLOTS, REVIEWS
}

data class LifeDomain(
    val id: String,
    val titleFa: String,
    val emoji: String,
    val descriptionFa: String,
    val colorHex: Long,
    val route: LifeRoute
)

object LifeOrbitCatalog {
    /** The ten domains of «دنیای زندگی من» (۱۰ حوزه، یک خانه). */
    val domains: List<LifeDomain> = listOf(
        LifeDomain("home", "خانه", "🏠", "کارهای خانه و محله، نزدیک و ساده", 0xFFF59E0B, LifeRoute.NEIGHBORHOOD),
        LifeDomain("work", "شغل", "💼", "کار و کسب‌وکار، با برنامه روشن", 0xFFF97316, LifeRoute.PLAN_DAY),
        LifeDomain("learning", "آموزش", "📚", "یادگیری روزانه و مهارت تازه", 0xFF38BDF8, LifeRoute.MODULES),
        LifeDomain("family", "خانواده", "👨‍👩‍👧", "عزیزان، مناسبت‌ها و خاطره‌ها", 0xFFA78BFA, LifeRoute.CALENDAR),
        LifeDomain("health", "سلامت", "❤️", "خواب، تحرک و سبک زندگی سالم", 0xFFF43F5E, LifeRoute.MY_WEEK),
        LifeDomain("money", "مالی", "💰", "طلب، بدهی، درآمد و هزینه", 0xFF22C55E, LifeRoute.WALLET),
        LifeDomain("innovation", "نوآوری", "💡", "ایده‌ها و دفتر ایده‌های تازه", 0xFFFACC15, LifeRoute.SECOND_MEMORY),
        LifeDomain("daily", "روزمره", "📅", "برنامه روز، یادآورها و کارها", 0xFF2DD4BF, LifeRoute.REMINDERS),
        LifeDomain("community", "جامعه", "🌍", "محله، همسایه‌ها و فرصت‌های نزدیک", 0xFF34D399, LifeRoute.SLOTS),
        LifeDomain("ai", "هوش مصنوعی", "🤖", "دستیار هوشمند، قلب برنامه", 0xFF818CF8, LifeRoute.VOICE)
    )

    data class LifeModule(
        val id: String,
        val titleFa: String,
        val emoji: String,
        val descriptionFa: String,
        val colorHex: Long,
        val route: LifeRoute?,
        val active: Boolean = true
    )

    /** ماژول‌های زندگی: ۱۳ فعال و ۱ به‌زودی، همان فهرست روی گوشی رزا. */
    val modules: List<LifeModule> = listOf(
        LifeModule("smart-reminder", "یادآوری هوشمند", "📅", "یادآوری کارها و نوبت‌ها در زمان درست، با تکرار و ویرایش", 0xFF38BDF8, LifeRoute.REMINDERS),
        LifeModule("personal-memory", "حافظه شخصی", "💡", "نگهداری یادداشت‌ها و اطلاعات شخصی روی همین گوشی", 0xFFF59E0B, LifeRoute.SECOND_MEMORY),
        LifeModule("habits", "عادت‌سازی", "❤️", "ساختن و پیگیری عادت‌های روزانه با یادآوری و گزارش", 0xFFF43F5E, LifeRoute.PLAN_DAY),
        LifeModule("life-builder", "سازنده زندگی", "💼", "تبدیل هدف‌های بزرگ به مراحل کوچک و کارهای روزانه", 0xFFFB923C, LifeRoute.PLAN_DAY),
        LifeModule("finance", "دستیار مالی", "💰", "ثبت طلب، بدهی، درآمد و هزینه و دیدن گزارش ساده", 0xFF2DD4BF, LifeRoute.WALLET),
        LifeModule("smart-shopping", "خرید هوشمند", "🏠", "فهرست خرید صوتی با دسته‌بندی، قیمت و بودجه", 0xFFF59E0B, LifeRoute.NEEDS),
        LifeModule("opportunity-radar", "رادار فرصت‌ها", "🌍", "تعریف شرط هشدار قیمت و فرصت؛ بررسی خودکار بدون مزاحمت", 0xFF38BDF8, LifeRoute.SLOTS),
        LifeModule("health-lifestyle", "سلامت و سبک زندگی", "❤️", "پیگیری عادت‌های سبک زندگی مثل خواب و تحرک", 0xFFF43F5E, LifeRoute.MY_WEEK),
        LifeModule("personal-learning", "آموزش شخصی", "📚", "آموزش زبان با واژگان روزانه، مرور فاصله‌دار و آزمون کوتاه", 0xFF38BDF8, LifeRoute.MODULES),
        LifeModule("persian-talk", "مکالمه فارسی", "🤖", "گفت‌وگوی چندمرحله‌ای به فارسی برای ثبت و پیگیری کارها", 0xFF818CF8, LifeRoute.VOICE),
        LifeModule("personalize", "شخصی‌سازی", "👨‍👩‍👧", "تنظیم بسته‌ها و رفتار دستیار بر اساس سلیقه و نیاز شما", 0xFFA78BFA, LifeRoute.MODULES),
        LifeModule("notifications", "اعلان‌ها", "🔔", "نمایش اعلان یادآوری‌ها با عنوان واقعی و تنظیم‌های دلخواه", 0xFF818CF8, LifeRoute.REMINDERS),
        LifeModule("topics-messages", "موضوع‌ها و پیام‌ها", "✉️", "انتخاب موضوع‌های دلخواه و دریافت پیام مدیر فقط برای همان‌ها", 0xFF2DD4BF, LifeRoute.MODULES),
        LifeModule("ecosystem", "اتصال به اکوسیستم بایوس", "🤖", "اتصال آینده به اکوسیستم بایوس", 0xFF94A3B8, null, active = false)
    )


    data class DomainChild(val titleFa: String, val descriptionFa: String, val emoji: String, val route: LifeRoute)

    /** لایه دوم: آیکون‌های هر حوزه، همان فهرست طرح رزا. */
    val children: Map<String, List<DomainChild>> = mapOf(
        "daily" to listOf(
            DomainChild("برنامهٔ روز", "زمان‌بندی امروز", "📅", LifeRoute.PLAN_DAY),
            DomainChild("یادآورها", "کارهای زمان‌دار", "⏰", LifeRoute.REMINDERS),
            DomainChild("کارهای من", "کارهای در دست انجام", "✅", LifeRoute.PLAN_DAY)
        ),
        "innovation" to listOf(
            DomainChild("دفتر ایده‌ها", "یادداشت ایده‌های تازه", "💡", LifeRoute.SECOND_MEMORY),
            DomainChild("مرور ایده‌ها", "برگشت به ایده‌های قبلی", "🧩", LifeRoute.SECOND_MEMORY)
        ),
        "money" to listOf(
            DomainChild("دخل‌وخرج", "مرور درآمد، هزینه و مانده", "👛", LifeRoute.WALLET),
            DomainChild("بودجه", "سقف هزینه و ماندهٔ بودجه", "📊", LifeRoute.WALLET),
            DomainChild("هدف پس‌انداز", "گام‌های رسیدن به هدف", "🪙", LifeRoute.WALLET)
        ),
        "health" to listOf(
            DomainChild("عادت‌های تندرستی", "عادت‌های روزانه", "🌱", LifeRoute.MY_WEEK),
            DomainChild("فعالیت", "مرور حرکت و تحرک", "👟", LifeRoute.MY_WEEK)
        ),
        "family" to listOf(
            DomainChild("قرارهای خانوادگی", "زمان با هم بودن", "📅", LifeRoute.CALENDAR),
            DomainChild("یادآوری‌ها", "تاریخ‌ها و مناسبت‌ها", "🎁", LifeRoute.CALENDAR)
        ),
        "learning" to listOf(
            DomainChild("مسیر یادگیری", "قدم بعدی برای یادگیری", "📚", LifeRoute.MODULES),
            DomainChild("درخت مهارت", "مهارت‌ها و مسیر رشد", "🌳", LifeRoute.MODULES)
        ),
        "work" to listOf(
            DomainChild("پروژه‌ها", "پروژه‌های در دست انجام", "💼", LifeRoute.PLAN_DAY),
            DomainChild("هدف‌های کاری", "هدف‌ها و قدم بعدی", "🎯", LifeRoute.PLAN_DAY)
        ),
        "home" to listOf(
            DomainChild("فهرست خرید", "خریدهای خانه", "🛒", LifeRoute.NEEDS),
            DomainChild("کارهای خانه", "رسیدگی و نگهداری", "🛠️", LifeRoute.NEIGHBORHOOD)
        ),
        "ai" to listOf(
            DomainChild("گفت‌وگو با دستیار", "ورود به گفت‌وگو", "💬", LifeRoute.VOICE),
            DomainChild("راهنمای فرمان‌ها", "نمونهٔ فرمان‌های فارسی", "🎙️", LifeRoute.VOICE)
        ),
        "community" to listOf(
            DomainChild("مشارکت اجتماعی", "ایده‌های اثرگذاری", "🤝", LifeRoute.NEIGHBORHOOD),
            DomainChild("هدف‌ها", "هدف‌های کیفیت زندگی", "🌍", LifeRoute.SLOTS)
        )
    )

    val activeModuleCount: Int get() = modules.count { it.active }
    val soonModuleCount: Int get() = modules.count { !it.active }
}

/** Greeting exactly as on rosa's phone: «بایوس · شب بخیر». */
fun lifeGreetingFa(hour: Int): String = when (hour) {
    in 5..11 -> "صبح بخیر"
    in 12..16 -> "روز بخیر"
    in 17..19 -> "عصر بخیر"
    else -> "شب بخیر"
}

/**
 * گزارش شبانه built only from real on-phone counts.
 * No invented numbers: every line comes from the caller's stores.
 */
object NightlyReport {
    fun build(
        doneToday: Int,
        openToday: Int,
        overdue: Int,
        tomorrowCount: Int,
        annualSoon: List<String>
    ): List<String> {
        val lines = mutableListOf<String>()
        lines += if (doneToday > 0) {
            "امروز ${fa(doneToday)} مورد انجام‌شده ثبت شده است."
        } else {
            "امروز مورد انجام‌شده‌ای ثبت نشده است."
        }
        lines += if (openToday == 0 && overdue == 0) {
            "چیزی از برنامه امروز باز نمانده است؛ آفرین."
        } else {
            "از برنامه امروز ${fa(openToday)} مورد باز و ${fa(overdue)} مورد عقب‌افتاده مانده است."
        }
        lines += if (tomorrowCount > 0) {
            "برای فردا ${fa(tomorrowCount)} مورد ثبت شده است."
        } else {
            "برای فردا موردی ثبت نشده است."
        }
        annualSoon.take(3).forEach { lines += "مناسبت نزدیک: $it" }
        lines += "با صدا هم بپرسید: «گزارش صبحگاهی»، «مدیر روز»، «کارهای فراموش‌شده» یا «صندوق ورودی رو نشون بده»."
        return lines
    }

    fun fa(n: Int): String = n.toString().map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")
}

/** Prayer times (اوقات شرعی), Tehran/Iran method, computed offline on the phone. */
data class PrayerCity(val nameFa: String, val latitude: Double, val longitude: Double)

data class PrayerDay(
    val fajr: Int, val sunrise: Int, val dhuhr: Int,
    val asr: Int, val maghrib: Int, val isha: Int
) {
    fun rowsFa(): List<Pair<String, String>> = listOf(
        "اذان صبح" to formatFa(fajr),
        "طلوع آفتاب" to formatFa(sunrise),
        "اذان ظهر" to formatFa(dhuhr),
        "عصر" to formatFa(asr),
        "اذان مغرب" to formatFa(maghrib),
        "عشا" to formatFa(isha)
    )

    companion object {
        fun formatFa(minutes: Int): String {
            val m = ((minutes % 1440) + 1440) % 1440
            val raw = "%d:%02d".format(m / 60, m % 60)
            return raw.map { ch -> if (ch in '0'..'9') '۰' + (ch - '0') else ch }.joinToString("")
        }
    }
}

object PrayerTimes {
    /** Hamedan first — rosa's city — then other cities for «انتخاب شهر». */
    val cities: List<PrayerCity> = listOf(
        PrayerCity("همدان", 34.80, 48.51),
        PrayerCity("تهران", 35.69, 51.39),
        PrayerCity("مشهد", 36.30, 59.61),
        PrayerCity("اصفهان", 32.65, 51.67),
        PrayerCity("شیراز", 29.59, 52.58),
        PrayerCity("تبریز", 38.08, 46.29),
        PrayerCity("قم", 34.64, 50.88),
        PrayerCity("کرمانشاه", 34.31, 47.07)
    )

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return (day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045).toDouble()
    }

    /**
     * Iran method angles: fajr 17.7°, maghrib 4.5°, isha 14°.
     * Verified against rosa's phone for Hamedan, ۴ دی ۱۴۰۵:
     * ۵:۵۲، ۷:۲۱، ۱۲:۱۶، ۱۴:۵۳، ۱۷:۳۱، ۱۸:۲۱.
     */
    fun compute(year: Int, month: Int, day: Int, city: PrayerCity, timeZoneHours: Double = 3.5): PrayerDay {
        val d = julianDay(year, month, day) - 2451545.0
        val g = Math.toRadians(((357.529 + 0.98560028 * d) % 360 + 360) % 360)
        val q = ((280.459 + 0.98564736 * d) % 360 + 360) % 360
        val l = Math.toRadians(((q + 1.915 * sin(g) + 0.020 * sin(2 * g)) % 360 + 360) % 360)
        val e = Math.toRadians(23.439 - 0.00000036 * d)
        val ra = ((Math.toDegrees(atan2(cos(e) * sin(l), cos(l))) / 15) % 24 + 24) % 24
        val decl = asin(sin(e) * sin(l))
        var eqT = q / 15 - ra
        if (eqT > 12) eqT -= 24
        if (eqT < -12) eqT += 24
        val dhuhr = 12 + timeZoneHours - city.longitude / 15 - eqT
        val phi = Math.toRadians(city.latitude)

        fun hourAngle(angleDeg: Double): Double {
            val cosH = (-sin(Math.toRadians(angleDeg)) - sin(phi) * sin(decl)) /
                (cos(phi) * cos(decl))
            return Math.toDegrees(acos(cosH.coerceIn(-1.0, 1.0))) / 15
        }

        val asrAltitude = Math.toDegrees(atan(1.0 / (1.0 + tan(abs(phi - decl)))))
        val asrCosH = (sin(Math.toRadians(asrAltitude)) - sin(phi) * sin(decl)) /
            (cos(phi) * cos(decl))
        val asr = dhuhr + Math.toDegrees(acos(asrCosH.coerceIn(-1.0, 1.0))) / 15

        fun minutes(hours: Double): Int = (hours * 60).roundToInt()
        return PrayerDay(
            fajr = minutes(dhuhr - hourAngle(17.7)),
            sunrise = minutes(dhuhr - hourAngle(0.833)),
            dhuhr = minutes(dhuhr),
            asr = minutes(asr),
            maghrib = minutes(dhuhr + hourAngle(4.5)),
            isha = minutes(dhuhr + hourAngle(14.0))
        )
    }

    fun today(city: PrayerCity): PrayerDay {
        val cal = Calendar.getInstance()
        return compute(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            city
        )
    }
}

/** یادآورهای تقویمی سالانه: روز تولد، سالگرد ازدواج یا مناسبت دلخواه. */
enum class AnnualKind(val id: String, val titleFa: String) {
    BIRTHDAY("birthday", "روز تولد"),
    ANNIVERSARY("anniversary", "سالگرد ازدواج"),
    CUSTOM("custom", "دلخواه");

    companion object {
        fun fromId(id: String): AnnualKind = entries.firstOrNull { it.id == id } ?: CUSTOM
    }
}

data class AnnualReminder(
    val id: String,
    val room: AppRoom,
    val kind: AnnualKind,
    val name: String,
    val month: Int,
    val day: Int,
    val year: Int?,
    val remindDaysBefore: Int
) {
    val roomLabel: String get() = room.titleFa
    val dateLabelFa: String
        get() {
            val monthName = JalaliCalendar.monthNamesFa.getOrElse(month - 1) { "" }
            val base = "${NightlyReport.fa(day)} $monthName"
            return if (year != null) "$base ${NightlyReport.fa(year)}" else base
        }
    val remindLabelFa: String
        get() = when (remindDaysBefore) {
            0 -> "همان روز"
            1 -> "۱ روز قبل"
            else -> "${NightlyReport.fa(remindDaysBefore)} روز قبل"
        }
}

fun AppRoom.annualStorageName(): String = "baios-annual-reminders-${this.id}"

object AnnualReminderOps {
    /** Next occurrence on/after [today]; اسفند ۳۰ in a non-leap year falls back to ۲۹. */
    fun nextOccurrence(item: AnnualReminder, today: JalaliDate): JalaliDate {
        fun candidate(year: Int): JalaliDate {
            val maxDay = JalaliCalendar.daysInMonth(year, item.month)
            return JalaliDate(year, item.month, minOf(item.day, maxDay))
        }
        val thisYear = candidate(today.year)
        return if (thisYear >= today) thisYear else candidate(today.year + 1)
    }

    fun daysUntil(item: AnnualReminder, today: JalaliDate): Int {
        fun ordinal(date: JalaliDate): Int {
            var sum = 0
            for (y in 1300 until date.year) sum += if (JalaliCalendar.isLeapYear(y)) 366 else 365
            for (m in 1 until date.month) sum += JalaliCalendar.daysInMonth(date.year, m)
            return sum + date.day
        }
        return ordinal(nextOccurrence(item, today)) - ordinal(today)
    }

    fun upcoming(
        items: List<AnnualReminder>,
        today: JalaliDate,
        withinDays: Int = 30
    ): List<Pair<AnnualReminder, Int>> =
        items.map { it to daysUntil(it, today) }
            .filter { it.second <= withinDays }
            .sortedBy { it.second }

    fun add(
        existing: List<AnnualReminder>,
        room: AppRoom,
        kind: AnnualKind,
        rawName: String,
        month: Int,
        day: Int,
        year: Int?,
        remindDaysBefore: Int,
        nextId: Int
    ): Pair<List<AnnualReminder>, AnnualReminder?> {
        val name = rawName.trim()
        if (name.isEmpty() || month !in 1..12) return existing to null
        val probeYear = year ?: 1404
        if (day !in 1..JalaliCalendar.daysInMonth(probeYear, month)) return existing to null
        if (remindDaysBefore !in listOf(0, 1, 3, 7)) return existing to null
        val safeId = if (nextId < 1) 1 else nextId
        val item = AnnualReminder(
            id = "annual-${room.id}-$safeId",
            room = room, kind = kind, name = name,
            month = month, day = day, year = year,
            remindDaysBefore = remindDaysBefore
        )
        return (existing.filter { it.room == room } + item) to item
    }

    fun delete(
        existing: List<AnnualReminder>,
        room: AppRoom,
        itemId: String
    ): Pair<List<AnnualReminder>, Boolean> {
        val sameRoom = existing.filter { it.room == room }
        val updated = sameRoom.filterNot { it.id == itemId }
        return updated to (updated.size != sameRoom.size)
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n")

    private fun unescape(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> append('\\')
                    'p' -> append('|')
                    'n' -> append('\n')
                    else -> append(s[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i += 1
            }
        }
    }

    fun encode(items: List<AnnualReminder>, ownerRoom: AppRoom): String =
        items.filter { it.room == ownerRoom }.joinToString("\n") { item ->
            listOf(
                item.id, item.room.id, item.kind.id, item.name,
                item.month.toString(), item.day.toString(),
                item.year?.toString() ?: "", item.remindDaysBefore.toString()
            ).joinToString("|") { escape(it) }
        }

    fun decode(raw: String?, expectedRoom: AppRoom): List<AnnualReminder> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 8) return@mapNotNull null
            if (unescape(parts[1]) != expectedRoom.id) return@mapNotNull null
            val month = unescape(parts[4]).toIntOrNull() ?: return@mapNotNull null
            val day = unescape(parts[5]).toIntOrNull() ?: return@mapNotNull null
            if (month !in 1..12 || day !in 1..31) return@mapNotNull null
            AnnualReminder(
                id = unescape(parts[0]),
                room = expectedRoom,
                kind = AnnualKind.fromId(unescape(parts[2])),
                name = unescape(parts[3]),
                month = month,
                day = day,
                year = unescape(parts[6]).toIntOrNull(),
                remindDaysBefore = unescape(parts[7]).toIntOrNull() ?: 0
            )
        }
}

/** Isolated per-room annual-reminder store; life and business never share a file. */
class AnnualReminderStore(private val storeFor: (AppRoom) -> RoomKeyValueStore) {
    private val keyItems = "items"
    private val keyNextId = "next-id"

    fun items(room: AppRoom): List<AnnualReminder> =
        AnnualReminderOps.decode(storeFor(room).getString(keyItems), room)

    fun add(
        room: AppRoom, kind: AnnualKind, name: String,
        month: Int, day: Int, year: Int?, remindDaysBefore: Int
    ): AnnualReminder? {
        val kv = storeFor(room)
        val nextId = kv.getInt(keyNextId, 1)
        val (updated, created) = AnnualReminderOps.add(
            items(room), room, kind, name, month, day, year, remindDaysBefore, nextId
        )
        if (created != null) {
            kv.putString(keyItems, AnnualReminderOps.encode(updated, room))
            kv.putInt(keyNextId, nextId + 1)
        }
        return created
    }

    fun delete(room: AppRoom, itemId: String): Boolean {
        val (updated, changed) = AnnualReminderOps.delete(items(room), room, itemId)
        if (changed) storeFor(room).putString(keyItems, AnnualReminderOps.encode(updated, room))
        return changed
    }

    companion object {
        fun fromContext(context: Context): AnnualReminderStore {
            val stores = AppRoom.entries.associateWith { room ->
                SharedPrefsRoomStore(context, room.annualStorageName())
            }
            return AnnualReminderStore { room -> stores.getValue(room) }
        }
    }
}
