package ir.baios.toolbox.topics

import android.content.Context
import ir.baios.toolbox.rooms.AppRoom

const val TOPICS_FILTER_ALL = "all"

data class TopicItem(
    val id: String,
    val titleFa: String,
    val summaryFa: String,
    val room: AppRoom
)

data class ManagerDemoMessage(
    val id: String,
    val topicId: String,
    val titleFa: String,
    val bodyFa: String,
    val jalaliDateFa: String,
    val room: AppRoom,
    val isDemo: Boolean = true
)

/**
 * Pure Kotlin model & persistence codec for «موضوع‌ها و پیام‌های مدیر».
 * - Zero real messages, zero automatic notifications, zero calls, zero payments,
 *   zero shop connections, zero server uploads.
 * - Selections stay strictly on-device, separated per room (LIFE vs BUSINESS).
 * - Every manager message is clearly tagged as demo (isDemo = true).
 */
object TopicsMessagesOps {
    private val lifeTopics: List<TopicItem> = listOf(
        TopicItem("daily-plan", "برنامه روزانه", "نکته‌های کوتاه و نمایشی برای نظم دادن به امروز", AppRoom.LIFE),
        TopicItem("health-calm", "سلامت و آرامش", "پیام‌های نمایشی درباره خواب، آب و حرکت روزانه", AppRoom.LIFE),
        TopicItem("family-ties", "خانواده و روابط", "یادآوری‌های نمایشی برای مناسبت‌ها و ارتباط‌های نزدیک", AppRoom.LIFE),
        TopicItem("personal-money", "مالی شخصی", "نکته‌های نمایشی درباره ثبت هزینه و مرور ماهانه", AppRoom.LIFE),
        TopicItem("learning-growth", "آموزش و مهارت", "پیشنهادهای نمایشی برای مطالعه کوتاه روزانه", AppRoom.LIFE),
        TopicItem("local-life", "محله و همسایگی", "خبرهای نمایشی درباره فعالیت‌های آرام محله", AppRoom.LIFE)
    )

    private val businessTopics: List<TopicItem> = listOf(
        TopicItem("shop-day", "وضعیت روز کاری", "پیام‌های نمایشی برای مرور آغاز و پایان روز مغازه", AppRoom.BUSINESS),
        TopicItem("orders-followup", "سفارش و پیگیری", "نکته‌های نمایشی درباره ثبت و بررسی سفارش‌های داخلی", AppRoom.BUSINESS),
        TopicItem("stock-items", "کالا و موجودی", "یادآوری‌های نمایشی برای بررسی کالاهای پرفروش", AppRoom.BUSINESS),
        TopicItem("club-demo", "باشگاه مشتریان نمایشی", "پیام‌های نمایشی برای آماده‌سازی چک‌لیست باشگاه", AppRoom.BUSINESS),
        TopicItem("shop-finance", "حساب و نقدینگی", "نکته‌های نمایشی درباره ثبت فروش، هزینه و رسیدها", AppRoom.BUSINESS),
        TopicItem("shop-growth", "راهنمای رشد مغازه", "ایده‌های نمایشی و ساده برای نظم بهتر کار", AppRoom.BUSINESS)
    )

    private val lifeMessages: List<ManagerDemoMessage> = listOf(
        ManagerDemoMessage(
            id = "lm-1",
            topicId = "daily-plan",
            titleFa = "پیشنهاد شروع آرام روز",
            bodyFa = "فقط سه کار اصلی امروز را انتخاب کن تا ذهن خلوت‌تر بماند. این پیام نمایشی است.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۷",
            room = AppRoom.LIFE
        ),
        ManagerDemoMessage(
            id = "lm-2",
            topicId = "daily-plan",
            titleFa = "مرور شبانه کوتاه",
            bodyFa = "در پایان روز یک دقیقه به کارهای انجام‌شده نگاه کن و موارد باز را به فردا منتقل کن.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۶",
            room = AppRoom.LIFE
        ),
        ManagerDemoMessage(
            id = "lm-3",
            topicId = "health-calm",
            titleFa = "مکث کوتاه برای استراحت",
            bodyFa = "یک لیوان آب و چند دقیقه قدم زدن کوتاه انرژی بعدازظهر را بهتر می‌کند.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۷",
            room = AppRoom.LIFE
        ),
        ManagerDemoMessage(
            id = "lm-4",
            topicId = "health-calm",
            titleFa = "زمان خواب منظم",
            bodyFa = "خاموش کردن صفحه‌نمایش نیم ساعت پیش از خواب به آرامش کمک می‌کند.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۵",
            room = AppRoom.LIFE
        ),
        ManagerDemoMessage(
            id = "lm-5",
            topicId = "family-ties",
            titleFa = "مرور تاریخ‌های مهم",
            bodyFa = "می‌توانی مناسبت‌های نزدیک را در تقویم شمسی فقط روی گوشی ثبت کنی.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۷",
            room = AppRoom.LIFE
        ),
        ManagerDemoMessage(
            id = "lm-6",
            topicId = "personal-money",
            titleFa = "ثبت هزینه‌های کوچک",
            bodyFa = "نوشتن هزینه‌های روزانه در صندوق مالی باعث می‌شود تصویر ماهانه شفاف‌تر شود.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۷",
            room = AppRoom.LIFE
        ),
        ManagerDemoMessage(
            id = "lm-7",
            topicId = "personal-money",
            titleFa = "مرور طلب و بدهی",
            bodyFa = "هفته‌ای یک‌بار جدول طلب و بدهی شخصی را روی گوشی مرور کن.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۴",
            room = AppRoom.LIFE
        ),
        ManagerDemoMessage(
            id = "lm-8",
            topicId = "learning-growth",
            titleFa = "یادگیری پنج‌دقیقه‌ای",
            bodyFa = "مرور کوتاه و پیوسته هر روز از مطالعه‌های طولانی و نامنظم مؤثرتر است.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۶",
            room = AppRoom.LIFE
        ),
        ManagerDemoMessage(
            id = "lm-9",
            topicId = "local-life",
            titleFa = "معرفی بخش‌های محله من",
            bodyFa = "همه بخش‌های محله در این نسخه فقط نمایشی و محلی هستند و هیچ پیامی بیرون فرستاده نمی‌شود.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۵",
            room = AppRoom.LIFE
        )
    )

    private val businessMessages: List<ManagerDemoMessage> = listOf(
        ManagerDemoMessage(
            id = "bm-1",
            topicId = "shop-day",
            titleFa = "جمع‌بندی پایان روز",
            bodyFa = "پیش از بستن مغازه یادداشت کوتاه روز را ثبت کن تا فردا سریع‌تر شروع شود.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۷",
            room = AppRoom.BUSINESS
        ),
        ManagerDemoMessage(
            id = "bm-2",
            topicId = "shop-day",
            titleFa = "شروع منظم صبح",
            bodyFa = "مرور سه اولویت کاری روز کمک می‌کند کارهای اصلی عقب نیفتند.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۶",
            room = AppRoom.BUSINESS
        ),
        ManagerDemoMessage(
            id = "bm-3",
            topicId = "orders-followup",
            titleFa = "یادداشت سفارش‌های داخلی",
            bodyFa = "ثبت دستی سفارش‌های نمایشی فقط روی همین گوشی ذخیره می‌شود و پیامی ارسال نمی‌شود.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۷",
            room = AppRoom.BUSINESS
        ),
        ManagerDemoMessage(
            id = "bm-4",
            topicId = "stock-items",
            titleFa = "بررسی قفسه کالاها",
            bodyFa = "هفته‌ای یک‌بار فهرست کالاهای کم‌موجود را به صورت یادداشت محلی بررسی کن.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۵",
            room = AppRoom.BUSINESS
        ),
        ManagerDemoMessage(
            id = "bm-5",
            topicId = "club-demo",
            titleFa = "گام بعدی باشگاه نمایشی",
            bodyFa = "قوانین ساده و شفاف برای باشگاه پیش از هر اتصال واقعی آماده شود. این پیام نمایشی است.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۷",
            room = AppRoom.BUSINESS
        ),
        ManagerDemoMessage(
            id = "bm-6",
            topicId = "shop-finance",
            titleFa = "تفکیک مالی مغازه و شخصی",
            bodyFa = "ثبت فروش و هزینه‌های کسب‌وکار در فضای جداگانه از خطای محاسبه جلوگیری می‌کند.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۶",
            room = AppRoom.BUSINESS
        ),
        ManagerDemoMessage(
            id = "bm-7",
            topicId = "shop-growth",
            titleFa = "نظم پیش از سرعت",
            bodyFa = "با روشن کردن فقط موضوع‌های مهم، صفحه‌ات خلوت‌تر و تصمیم‌گیری ساده‌تر می‌شود.",
            jalaliDateFa = "۱۴۰۵/۱۰/۰۴",
            room = AppRoom.BUSINESS
        )
    )

    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countFa(n: Int): String = toPersianDigits(n.toString())

    fun topicsFor(room: AppRoom): List<TopicItem> =
        if (room == AppRoom.BUSINESS) businessTopics else lifeTopics

    fun topicTitle(room: AppRoom, topicId: String): String =
        topicsFor(room).firstOrNull { it.id == topicId }?.titleFa ?: "موضوع"

    fun allMessagesFor(room: AppRoom): List<ManagerDemoMessage> =
        if (room == AppRoom.BUSINESS) businessMessages else lifeMessages

    fun messagesFor(
        room: AppRoom,
        selectedTopicIds: Set<String>,
        filterTopicId: String = TOPICS_FILTER_ALL
    ): List<ManagerDemoMessage> {
        val validIds = topicsFor(room).map { it.id }.toSet()
        val activeSelected = selectedTopicIds.intersect(validIds)
        if (activeSelected.isEmpty()) return emptyList()
        return allMessagesFor(room).filter { msg ->
            msg.room == room &&
                msg.topicId in activeSelected &&
                (filterTopicId == TOPICS_FILTER_ALL || msg.topicId == filterTopicId)
        }
    }

    fun toggleTopic(selected: Set<String>, topicId: String, room: AppRoom): Set<String> {
        val validIds = topicsFor(room).map { it.id }.toSet()
        if (topicId !in validIds) return selected.intersect(validIds)
        val clean = selected.intersect(validIds)
        return if (topicId in clean) clean - topicId else clean + topicId
    }

    fun selectAll(room: AppRoom): Set<String> = topicsFor(room).map { it.id }.toSet()

    fun clearAll(): Set<String> = emptySet()

    fun encodeSelected(room: AppRoom, selectedIds: Set<String>): String {
        val validIds = topicsFor(room).map { it.id }.toSet()
        val clean = selectedIds.intersect(validIds).sorted()
        return (listOf(room.id) + clean).joinToString("|")
    }

    fun decodeSelected(raw: String?, expectedRoom: AppRoom): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        val parts = raw.split('|')
        if (parts.isEmpty()) return emptySet()
        val storedRoom = AppRoom.fromId(parts.first())
        if (storedRoom != expectedRoom) return emptySet()
        val validIds = topicsFor(expectedRoom).map { it.id }.toSet()
        return parts.drop(1).filter { it in validIds }.toSet()
    }
}

/**
 * Isolated local-only SharedPreferences storage per room.
 * Personal (LIFE) and business (BUSINESS) topic choices stay completely separate.
 * Default is empty so zero unsolicited messages appear before user opt-in.
 */
object LocalTopicsStore {
    private const val KEY_SELECTED = "selected-topics-v1"

    private fun prefsNameFor(room: AppRoom): String =
        if (room == AppRoom.BUSINESS) "baios-topics-messages-business"
        else "baios-topics-messages-life"

    private fun prefs(context: Context, room: AppRoom) =
        context.getSharedPreferences(prefsNameFor(room), Context.MODE_PRIVATE)

    fun loadSelected(context: Context, room: AppRoom): Set<String> =
        TopicsMessagesOps.decodeSelected(prefs(context, room).getString(KEY_SELECTED, null), room)

    fun saveSelected(context: Context, room: AppRoom, selectedIds: Set<String>) {
        prefs(context, room).edit()
            .putString(KEY_SELECTED, TopicsMessagesOps.encodeSelected(room, selectedIds))
            .apply()
    }

    fun toggleTopic(context: Context, room: AppRoom, topicId: String): Set<String> {
        val next = TopicsMessagesOps.toggleTopic(loadSelected(context, room), topicId, room)
        saveSelected(context, room, next)
        return next
    }

    fun selectAll(context: Context, room: AppRoom): Set<String> {
        val next = TopicsMessagesOps.selectAll(room)
        saveSelected(context, room, next)
        return next
    }

    fun clearAll(context: Context, room: AppRoom): Set<String> {
        val next = TopicsMessagesOps.clearAll()
        saveSelected(context, room, next)
        return next
    }
}
