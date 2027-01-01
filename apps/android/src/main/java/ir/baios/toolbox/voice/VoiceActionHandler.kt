package ir.baios.toolbox.voice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.modules.ModuleSelection
import ir.baios.toolbox.modules.ModuleStore
import ir.baios.toolbox.modules.ModulesActivity
import ir.baios.toolbox.reminders.PersianReminderParser
import ir.baios.toolbox.reminders.ReminderAlarmScheduler
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Green-action executor for [VoiceActivity], kept in its own file. */
internal fun VoiceActivity.executeGreen(cmd: VoiceCommand) {
        when (cmd.action) {
            "flashlight_on" ->
                say(if (tools.setFlashlight(true)) "چراغ‌قوه روشن شد؛ دکمه خاموش در همین صفحه است."
                    else "چراغ دوربین این گوشی در دسترس نشد.")
            "flashlight_off" -> { tools.setFlashlight(false); say("چراغ‌قوه خاموش شد.") }
            "vibrate" -> {
                val (diag, sent) = tools.vibrateDiagnostic()
                // Extra path that ignores the global touch-vibration
                // setting, in case that setting muted the other paths.
                window.decorView.isHapticFeedbackEnabled = true
                window.decorView.performHapticFeedback(
                    HapticFeedbackConstants.LONG_PRESS,
                    HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
                )
                say(
                    if (sent) "ویبره انجام شد. $diag"
                    else "$diag اگر باز هم حس نشد، در تنظیمات گوشی بخش صدا و ویبره، شدت ویبره را بیشتر کن و حالت بی‌صدا و مزاحم نشو را بررسی کن."
                )
            }
            "volume_up" -> { tools.adjustVolume(true); say("صدای رسانه بیشتر شد.") }
            "volume_down" -> { tools.adjustVolume(false); say("صدای رسانه کمتر شد.") }
            "battery" -> {
                val b = tools.batteryPercent()
                // Percent spelled in Persian words: digits were read in
                // another language or skipped by the phone voice.
                say(if (b == null) "وضعیت باتری خوانده نشد."
                    else PersianSpeech.battery(b.first, b.second))
            }
            "time_now" -> {
                val now = Calendar.getInstance()
                say(PersianSpeech.time(
                    now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE)
                ))
            }
            "date_now" -> say(
                "امروز " + SimpleDateFormat("EEEE d MMMM yyyy", Locale("fa", "IR"))
                    .format(Date()) + " است."
            )
            "note_add" -> {
                if (cmd.body.isBlank()) say("متن یادداشت را هم بگو؛ مثلاً: یادت باشه نان بخرم.")
                else {
                    val prefs = getSharedPreferences("baios-voice", android.content.Context.MODE_PRIVATE)
                    val old = prefs.getString("notes", "").orEmpty()
                    prefs.edit().putString(
                        "notes", if (old.isEmpty()) cmd.body else "$old\n${cmd.body}"
                    ).apply()
                    say("یادداشت ذخیره شد: ${cmd.body}")
                }
            }
            "notes_show" -> {
                val notes = getSharedPreferences("baios-voice", android.content.Context.MODE_PRIVATE)
                    .getString("notes", "").orEmpty()
                say(if (notes.isEmpty()) "یادداشتی ذخیره نشده است." else "یادداشت‌ها:\n$notes")
            }
            "smart_reminder_create" -> {
                val parsed = PersianReminderParser.parse(cmd.body, JalaliCalendar.today())
                if (parsed == null) {
                    say("یادآور را کامل نفهمیدم؛ مثلاً بگو: یک روز در میان ساعت ۸ صبح ورزش کنم.")
                } else {
                    if (android.os.Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            this, Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        ActivityCompat.requestPermissions(
                            this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41
                        )
                    }
                    val roomState = LocalRoomStateStore.load(this)
                    val room = if (roomState.activeRoom == AppRoom.BUSINESS &&
                        roomState.businessActivated
                    ) AppRoom.BUSINESS else AppRoom.LIFE
                    val created = RoomReminderStore.fromContext(this).addReminder(
                        room = room,
                        title = parsed.title,
                        rawJalaliDate = "${parsed.startDate.year}/${parsed.startDate.month}/${parsed.startDate.day}",
                        rawTime = parsed.timeLabel,
                        intervalDays = parsed.intervalDays,
                        endJalaliDate = parsed.endDate
                    )
                    if (created == null) {
                        say("یادآور ذخیره نشد؛ یک بار دیگر بگو.")
                    } else {
                        ReminderAlarmScheduler.schedule(this, created)
                        say(
                            "یادآور تنظیم شد: ${parsed.summaryFa()}؛ " +
                                "در تقویم شمسی «${room.titleFa}» هم دیده می‌شود."
                        )
                    }
                }
            }
            "reminder_minutes", "timer_minutes" -> {
                val minutes = cmd.minutes ?: 0
                if (minutes <= 0) say("زمان را هم بگو؛ مثلاً: ده دقیقه بعد خبرم کن.")
                else {
                    Handler(Looper.getMainLooper()).postDelayed({
                        tools.vibrate(longArrayOf(0, 500, 200, 500, 200, 800))
                        status = "⏰ وقتش شد" + if (cmd.body.isBlank()) "" else ": ${cmd.body}"
                    }, minutes * 60_000L)
                    say("یادآوری ${PersianSpeech.number(minutes)} دقیقه‌ای تنظیم شد" +
                        if (cmd.body.isBlank()) "؛ تا وقتی اپ باز است روی صفحه خبرت می‌کنم."
                        else " برای «${cmd.body}»؛ تا وقتی اپ باز است روی صفحه خبرت می‌کنم.")
                }
            }
            "camera_open" -> { endSession(speak = false); tools.openCamera(false); status = "دوربین باز شد؛ جلسه گفت‌وگو بسته شد." }
            "camera_selfie" -> { endSession(speak = false); tools.openCamera(true); status = "دوربین سلفی باز شد؛ جلسه گفت‌وگو بسته شد." }
            "music_play" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY); say("فرمان پخش موسیقی فرستاده شد.") }
            "music_pause" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE); say("فرمان توقف موسیقی فرستاده شد.") }
            "music_next" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT); say("فرمان آهنگ بعدی فرستاده شد.") }
            "music_prev" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS); say("فرمان آهنگ قبلی فرستاده شد.") }
            "goal_add" -> {
                if (cmd.body.isBlank()) say("هدف را هم بگو؛ مثلاً: هدفم ورزش روزانه است.")
                else say(if (addToList("goals", cmd.body)) "هدف ذخیره شد: ${cmd.body}" else "این هدف قبلاً ذخیره شده است.")
            }
            "goals_show" -> {
                val g = storedList("goals")
                say(if (g.isEmpty()) "هدفی ذخیره نشده است؛ بگو: هدفم …" else "هدف‌ها:\n" + g.joinToString("\n") { "• $it" })
            }
            "task_add" -> {
                if (cmd.body.isBlank()) say("کار را هم بگو؛ مثلاً: کار اضافه کن خرید نان.")
                else say(if (addToList("tasks", cmd.body)) "کار ذخیره شد: ${cmd.body}" else "این کار قبلاً در فهرست است.")
            }
            "tasks_show" -> {
                val t = storedList("tasks")
                say(if (t.isEmpty()) "کاری در فهرست نیست؛ بگو: کار اضافه کن …" else "کارها:\n" + t.joinToString("\n") { "• $it" })
            }
            "address_show" -> {
                val a = prefs().getString("address-" + cmd.target, "").orEmpty()
                say(if (a.isBlank()) "نشانی ${cmd.target} ذخیره نشده است." else "نشانی ${cmd.target}: $a")
            }
            "addresses_show" -> {
                val saved = listOf("خانه", "محل کار", "نشانی").mapNotNull { kind ->
                    prefs().getString("address-$kind", "").orEmpty()
                        .takeIf { it.isNotBlank() }?.let { "$kind: $it" }
                }
                say(if (saved.isEmpty())
                    "نشانی ذخیره‌شده‌ای روی گوشی نیست؛ بگو: آدرس خانه را ذخیره کن … و با لمس تأیید کن."
                else "نشانی‌های ذخیره‌شده روی گوشی:\n" + saved.joinToString("\n") { "• $it" })
            }
            "saved_numbers_show" -> {
                val cards = storedList("cards")
                say(if (cards.isEmpty())
                    "شماره ذخیره‌شده‌ای در برنامه نیست و مخاطبین گوشی خوانده نمی‌شود؛ بگو: کارت ویزیت … شماره … و با لمس تأیید کن."
                else "شماره‌های ذخیره‌شده در برنامه:\n" + cards.joinToString("\n") { "• $it" })
            }
            "order_drafts_show" -> {
                val drafts = storedList("order-drafts")
                say(if (drafts.isEmpty())
                    "پیش‌نویس سفارشی روی گوشی نیست؛ بگو: سفارش صوتی … و با لمس تأیید کن. هیچ سفارشی ارسال نمی‌شود."
                else "پیش‌نویس‌های سفارش روی گوشی (ارسال نشده‌اند):\n" + drafts.joinToString("\n") { "• $it" })
            }
            "shortcuts_show" -> say(
                "میانبرهای انتخابی تو: " + selectedShortcuts().joinToString("، ") +
                    ". هر شش میانبر با صدا باز می‌شود؛ بگو: گالری، تنظیمات، مخاطبین، ماشین حساب، ساعت را باز کن، یا برنامه تقویم گوشی را باز کن."
            )
            "shortcut_open" -> {
                val name = cmd.target.trim()
                when {
                    name.isBlank() -> say("نام برنامه را هم بگو؛ مثلاً: گالری را باز کن.")
                    // All six shortcuts open by voice, selected or
                    // not: selection only controls the chips. Rosa's
                    // phone test had «مخاطبین» unselected, so voice
                    // refused it while the other names worked.
                    name !in ShortcutRow.names ->
                        say("«$name» از میانبرهای گوشی نیست؛ بگو: ساعت، ماشین حساب، گالری، تنظیمات، تقویم گوشی یا مخاطبین.")
                    else -> {
                        endSession(speak = false)
                        status = if (tools.openShortcut(name)) "برنامه $name باز شد؛ جلسه گفت‌وگو بسته شد."
                            else "برنامه $name روی این گوشی باز نشد."
                    }
                }
            }
            "app_open" -> {
                endSession(speak = false)
                status = if (tools.openNamedApp(cmd.target)) "برنامه ${cmd.target} باز شد؛ جلسه گفت‌وگو بسته شد."
                    else "برنامه ${cmd.target} روی این گوشی پیدا نشد؛ نصبش کن یا با لمس بازش کن."
            }
            "vpn_open" -> {
                endSession(speak = false)
                status = if (tools.openVpnSettings()) "تنظیمات فیلترشکن باز شد؛ جلسه گفت‌وگو بسته شد."
                    else "تنظیمات فیلترشکن روی این گوشی باز نشد."
            }
            "music_random" -> {
                tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
                tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY)
                say("آهنگ دیگری پخش شد.")
            }
            "music_search" -> {
                endSession(speak = false)
                status = if (tools.playMusicSearch(cmd.body)) "پخش «${cmd.body}» به برنامه موسیقی سپرده شد؛ جلسه گفت‌وگو بسته شد."
                    else "برنامه موسیقی روی این گوشی پیدا نشد."
            }
            "music_open" -> {
                endSession(speak = false)
                status = if (tools.openMusicApp()) "برنامه موسیقی باز شد؛ جلسه گفت‌وگو بسته شد."
                    else "برنامه موسیقی روی این گوشی پیدا نشد."
            }
            "screen_light" -> {
                val lp = window.attributes
                lp.screenBrightness = 1f
                window.attributes = lp
                say("نور صفحه بیشینه شد؛ چراغ صفحه روشن است.")
            }
            "volume_mute" -> { tools.adjustVolume(false); say("صدای رسانه کمتر شد؛ برای بی‌صدای کامل دکمه صدای گوشی را نگه دار.") }
            "compass", "lux", "level", "magnifier", "sound_level" ->
                say("این ابزار در بخش ابزارهای گوشی جعبه‌ابزار است؛ آنجا با لمس بازش کن تا عدد حسگر روی صفحه دیده شود.")
            "dues_show" -> say("سررسیدها در بخش ابزار سریع جعبه‌ابزار دیده می‌شوند؛ قسط و چک را آنجا ثبت کن.")
            "saved_offers_show" -> {
                val o = storedList("saved-offers")
                // A demo sample appears only when its section is on.
                val demo = ModuleSelection.demoOffers(ModuleStore.enabled(this))
                say(when {
                    o.isNotEmpty() ->
                        "پیشنهادهای ذخیره‌شده:\n" + o.joinToString("\n") { "• $it" }
                    demo.isNotEmpty() ->
                        "پیشنهاد ذخیره‌شده‌ای نیست. نمونه‌های بخش‌های فعال:\n" +
                            demo.joinToString("\n") { "• $it" }
                    else ->
                        "پیشنهاد ذخیره‌شده‌ای نیست و هیچ بخشی هم روشن نیست؛ " +
                            "از «انتخاب بخش‌ها» هر بخشی را خواستی روشن کن."
                })
            }
            "offer_save" -> {
                val offer = cmd.body.ifBlank { "پیشنهاد نمایشی مغازه محله" }
                say(if (addToList("saved-offers", offer)) "پیشنهاد در کیف من ذخیره شد: $offer"
                    else "این پیشنهاد قبلاً ذخیره شده است.")
            }
            "followed_shops_show" ->
                say(if ("shop_discounts" in ModuleStore.enabled(this))
                    "مغازه‌های دنبال‌شده (نمایشی): مغازه آزمایشی محله. در نسخه واقعی فقط مغازه‌هایی که خودت انتخاب کنی این‌جا می‌آیند."
                else
                    "بخش «تخفیف کسب‌وکار انتخابی» خاموش است، پس مغازه‌ای دنبال نمی‌شود. از «انتخاب بخش‌ها» می‌توانی روشنش کنی.")
            "modules_show" -> {
                // Like the camera commands: the session closes before
                // another screen opens, so the mic never listens behind it.
                endSession(speak = false)
                startActivity(Intent(this, ModulesActivity::class.java))
                status = "صفحه انتخاب بخش‌ها باز شد؛ هر بخش را خودت روشن و خاموش می‌کنی و دفتر اعتماد همان‌جاست. جلسه گفت‌وگو بسته شد."
            }
            "wallet_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.local.WalletActivity::class.java))
                status = "صفحه کیف پول و عضویت (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_show" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.local.NeighborhoodActivity::class.java))
                status = "صفحه محله من (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "needs_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.deals.NeedsActivity::class.java))
                status = "صفحه اعلام نیاز (نمایشی و محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "group_buy_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.deals.GroupBuyActivity::class.java))
                status = "صفحه خرید گروهی (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "plan_day_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.today.PlanMyDayActivity::class.java))
                status = "صفحه امروزم را بچین باز شد. جلسه گفت‌وگو بسته شد."
            }
            "shop_reviews_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.reviews.ShopReviewsActivity::class.java))
                status = "صفحه امتیاز و نظر مشتری (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "trust_receipts_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.trust.TrustReceiptsActivity::class.java))
                status = "صفحه رسید اعتماد (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_map_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.trust.NeighborhoodMapActivity::class.java))
                status = "صفحه نقشه زنده محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "capacity_ticket_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.tickets.CapacityTicketActivity::class.java))
                status = "صفحه بلیت ظرفیت زنده (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "why_message_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.privacy.WhyThisMessageActivity::class.java))
                status = "صفحه «این پیام چرا رسید؟» و کنترل سکوت (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "my_week_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.week.MyWeekActivity::class.java))
                status = "صفحه هفته من (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "shop_visibility_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.visibility.ShopVisibilityActivity::class.java))
                status = "صفحه «مغازه چه می‌بیند و چه نمی‌بیند؟» (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "open_slots_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.slots.OpenSlotsTodayActivity::class.java))
                status = "صفحه ظرفیت خالی امروز (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighbor_baskets_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.baskets.NeighborBasketsActivity::class.java))
                status = "صفحه سبد همسایه‌ها (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "cafe_menu_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.cafe.CafeMenuActivity::class.java))
                status = "صفحه منوی سه‌بعدی کافه (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "partner_shops_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.partners.PartnerShopsActivity::class.java))
                status = "صفحه مغازه‌های مکمل (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "shopping_goal_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.goals.ShoppingGoalActivity::class.java))
                status = "صفحه هدف خرید (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "discover_new_shop_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.discover.DiscoverNewShopActivity::class.java))
                status = "صفحه کشف مغازه تازه (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_calendar_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.calendar.NeighborhoodCalendarActivity::class.java))
                status = "صفحه تقویم زنده محله (شمسی، نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "order_queue_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.orders.OrderQueueActivity::class.java))
                status = "صفحه صف سفارش محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighbor_market_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.market.NeighborMarketActivity::class.java))
                status = "صفحه بازارچه همسایه‌ها (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighbor_service_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.services.NeighborServiceActivity::class.java))
                status = "صفحه خدمت همسایه (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "lost_found_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.lostfound.LostFoundActivity::class.java))
                status = "صفحه گمشده و پیداشده محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "carpool_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.carpool.NeighborhoodCarpoolActivity::class.java))
                status = "صفحه همسفری محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_classes_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.classes.NeighborhoodClassesActivity::class.java))
                status = "صفحه کلاس و آموزش محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_kitchen_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.kitchen.NeighborhoodKitchenActivity::class.java))
                status = "صفحه آشپزخانه همسایه (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_repair_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.repair.NeighborhoodRepairActivity::class.java))
                status = "صفحه تعمیرکار محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_flowers_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.flowers.NeighborhoodFlowersActivity::class.java))
                status = "صفحه باغ و گل محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_care_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.care.NeighborhoodCareActivity::class.java))
                status = "صفحه نگهداری کودک و سالمند محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_pets_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.pets.NeighborhoodPetsActivity::class.java))
                status = "صفحه حیوان خانگی محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_gatherings_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.gatherings.NeighborhoodGatheringsActivity::class.java))
                status = "صفحه جلسه و دورهمی محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_alerts_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.alerts.NeighborhoodAlertsActivity::class.java))
                status = "صفحه امنیت و هشدار محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_daily_shopping_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.dailyshopping.NeighborhoodDailyShoppingActivity::class.java))
                status = "صفحه خرید روزانه محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_sports_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.sports.NeighborhoodSportsActivity::class.java))
                status = "صفحه ورزش و بازی محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "room_reminders_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.reminders.RoomRemindersActivity::class.java))
                status = "صفحه یادآورهای شمسی باز شد. جلسه گفت‌وگو بسته شد."
            }
            "room_calendar_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.roomcalendar.RoomCalendarActivity::class.java))
                status = "صفحه تقویم شمسی باز شد. جلسه گفت‌وگو بسته شد."
            }
            "life_orbit_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.lifeorbit.LifeOrbitActivity::class.java))
                status = "صفحه «دنیای زندگی من» و منظومه باز شد. جلسه گفت‌وگو بسته شد."
            }
            "prayer_times_open" -> {
                endSession(speak = false)
                startActivity(
                    Intent(this, ir.baios.toolbox.lifeorbit.LifeOrbitActivity::class.java)
                        .putExtra(
                            ir.baios.toolbox.lifeorbit.LifeOrbitActivity.EXTRA_PAGE,
                            ir.baios.toolbox.lifeorbit.LifeOrbitActivity.PAGE_CALENDAR
                        )
                )
                status = "صفحه تقویم و اوقات شرعی همدان باز شد. جلسه گفت‌وگو بسته شد."
            }
            "life_modules_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ModulesActivity::class.java))
                status = "صفحه ماژول‌ها و انتخاب بخش‌ها باز شد؛ هیچ بخشی از پیش روشن نیست و دفتر اعتماد زمان هر تغییر را ثبت می‌کند. جلسه گفت‌وگو بسته شد."
            }
            "module_depth_open" -> {
                val entry = ir.baios.toolbox.modules.ModuleDepthCatalog.byId(cmd.target)
                when (entry?.route) {
                    ir.baios.toolbox.modules.ModuleDepthRoute.PLAN_DAY -> {
                        endSession(speak = false)
                        startActivity(Intent(this, ir.baios.toolbox.today.PlanMyDayActivity::class.java))
                        status = "ماژول «${entry.titleFa}» (${entry.status.labelFa}) باز شد."
                    }
                    ir.baios.toolbox.modules.ModuleDepthRoute.MY_WEEK -> {
                        endSession(speak = false)
                        startActivity(Intent(this, ir.baios.toolbox.week.MyWeekActivity::class.java))
                        status = "ماژول «${entry.titleFa}» (${entry.status.labelFa}) باز شد."
                    }
                    ir.baios.toolbox.modules.ModuleDepthRoute.NEEDS -> {
                        endSession(speak = false)
                        startActivity(Intent(this, ir.baios.toolbox.deals.NeedsActivity::class.java))
                        status = "ماژول «${entry.titleFa}» (${entry.status.labelFa}) باز شد."
                    }
                    ir.baios.toolbox.modules.ModuleDepthRoute.OPEN_SLOTS -> {
                        endSession(speak = false)
                        startActivity(Intent(this, ir.baios.toolbox.slots.OpenSlotsTodayActivity::class.java))
                        status = "ماژول «${entry.titleFa}» (${entry.status.labelFa}) باز شد."
                    }
                    ir.baios.toolbox.modules.ModuleDepthRoute.VOICE -> {
                        say("در حال حاضر در دستیار صوتی («مکالمه فارسی» — بخشی موجود) هستی؛ فرمان‌های پایه روی گوشی اجرا می‌شوند.")
                    }
                    ir.baios.toolbox.modules.ModuleDepthRoute.MODULES -> {
                        endSession(speak = false)
                        startActivity(Intent(this, ir.baios.toolbox.modules.ModulesActivity::class.java))
                        status = "ماژول «${entry.titleFa}» (${entry.status.labelFa}) باز شد."
                    }
                    ir.baios.toolbox.modules.ModuleDepthRoute.REMINDERS -> {
                        endSession(speak = false)
                        startActivity(
                            Intent(this, ir.baios.toolbox.reminders.RoomRemindersActivity::class.java)
                                .putExtra(
                                    ir.baios.toolbox.reminders.RoomRemindersActivity.EXTRA_ROOM_ID,
                                    ir.baios.toolbox.rooms.AppRoom.LIFE.id
                                )
                        )
                        status = "ماژول «${entry.titleFa}» (${entry.status.labelFa}) باز شد."
                    }
                    null -> {
                        endSession(speak = false)
                        val intent = Intent(this, ir.baios.toolbox.modules.ModulesActivity::class.java)
                        if (entry != null) {
                            intent.putExtra(
                                ir.baios.toolbox.modules.ModulesActivity.EXTRA_FOCUS_MODULE_ID,
                                entry.id
                            )
                        }
                        startActivity(intent)
                        status = if (entry != null) {
                            "وضعیت صادقانه ماژول «${entry.titleFa}» (${entry.status.labelFa}) در صفحه ماژول‌ها باز شد."
                        } else {
                            "صفحه ماژول‌ها باز شد."
                        }
                    }
                }
            }
            "app_settings_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.settings.AppSettingsActivity::class.java))
                status = "صفحه تنظیمات و حالت شب (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "profile_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.profile.LocalProfileActivity::class.java))
                status = "صفحه پروفایل (محلی و نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "notifications_center_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.notifications.NotificationCenterActivity::class.java))
                status = "صفحه اعلان‌ها (فقط یادآوری‌های واقعی روی گوشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "favorites_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.favorites.FavoritesActivity::class.java))
                status = "صفحه علاقه‌مندی‌ها و دسترسی سریع (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "sales_lab_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.saleslab.SalesLabActivity::class.java))
                status = "صفحه آزمایشگاه فروش هفت‌روزه (محلی، بدون کمپین واقعی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "campaign_network_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.campaignnetwork.CampaignNetworkActivity::class.java))
                status = "صفحه همکاری تبلیغاتی فروشگاه‌های محلی (نمایشی، بدون پیام یا پرداخت واقعی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "digital_employees_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.dwp.DigitalEmployeesActivity::class.java))
                status = "صفحه کارمندان دیجیتال من (آزمایشگاهی، داده ساختگی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "repeat_radar_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.repeatradar.RepeatRadarActivity::class.java))
                status = "صفحه رادار خرید تکراری (شخصی و محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "phone_test_checklist_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.phonetest.PhoneTestChecklistActivity::class.java))
                status = "صفحه چک‌لیست تست گوشی (محلی، بدون ارسال خودکار) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "smart_qr_loyalty_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.club.SmartQrLoyaltyActivity::class.java))
                status = "صفحه باشگاه مشتریان QR بایوس (پایلوت محلی و نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "backup_audit_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.backup.BackupAuditActivity::class.java))
                status = "صفحه ممیزی پشتیبان‌گیری محلی (فقط نمایش پوشش، بدون ارسال خودکار) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "subscriptions_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.subscriptions.SubscriptionManagerActivity::class.java))
                status = "صفحه مدیر اشتراک‌ها (شخصی و محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "tinyasr_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.tinyasr.TinyAsrActivity::class.java))
                status = "صفحه تشخیص صدای فارسی TinyASR باز شد. جلسه گفت‌وگو بسته شد."
            }
            "smart_storefront_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.storefront.SmartStorefrontActivity::class.java))
                status = "صفحه ویترین‌ساز هوشمند (نمایشی و محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "accessibility_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.accessibility.AccessibilityActivity::class.java))
                status = "صفحه دسترسی‌پذیری (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "simple_mode_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.simplemode.SimpleModeActivity::class.java))
                status = "صفحه حالت ساده و کم‌حواس‌پرتی (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "onboarding_tour_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.onboarding.OnboardingTourActivity::class.java))
                status = "صفحه آموزش شروع کار (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "feedback_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.feedback.FeedbackActivity::class.java))
                status = "صفحه بازخورد و گزارش اشکال (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "about_app_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.about.AboutAppActivity::class.java))
                status = "صفحه درباره برنامه و نسخه (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "backup_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.backup.LocalBackupActivity::class.java))
                status = "صفحه پشتیبان‌گیری و بازیابی (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "business_search_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.businesssearch.LocalBusinessSearchActivity::class.java))
                status = "صفحه جست‌وجوی کسب‌وکار محلی همدان باز شد؛ داده‌های بوعلی و مهدیه از OpenStreetMap و تأییدنشده‌اند. جلسه گفت‌وگو بسته شد."
            }
            "global_search_open" -> {
                endSession(speak = false)
                val roomState = LocalRoomStateStore.load(this)
                val activeRoom = if (roomState.activeRoom == AppRoom.BUSINESS && roomState.businessActivated) {
                    AppRoom.BUSINESS
                } else {
                    AppRoom.LIFE
                }
                startActivity(
                    Intent(this, ir.baios.toolbox.search.GlobalSearchActivity::class.java)
                        .putExtra(ir.baios.toolbox.search.GlobalSearchActivity.EXTRA_ROOM_ID, activeRoom.id)
                )
                status = "صفحه جستجوی سراسری برنامه (محلی، اتاق «${activeRoom.titleFa}») باز شد. جلسه گفت‌وگو بسته شد."
            }
            "second_memory_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.secondmemory.SecondMemoryActivity::class.java))
                status = "صفحه حافظه دوم باز شد. جلسه گفت‌وگو بسته شد."
            }
            "tree_of_life_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.tree.TreeOfLifeActivity::class.java))
                status = "صفحه درخت زندگی (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "relationship_garden_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.garden.RelationshipGardenActivity::class.java))
                status = "صفحه باغ روابط انسانی (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "shop_mode_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.shopmode.ShopModeActivity::class.java))
                status = "صفحه حالت مغازه (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "morning_report_open" -> {
                startActivity(Intent(this, ir.baios.toolbox.morning.MorningReportActivity::class.java))
                status = "صفحه گزارش صبحگاهی و مدیر روز (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "nightly_report_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.nightly.NightlyReportActivity::class.java))
                status = "صفحه گزارش شبانه (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "life_inbox_open" -> {
                startActivity(Intent(this, ir.baios.toolbox.inbox.LifeInboxActivity::class.java))
                status = "صفحه صندوق ورودی زندگی (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "topics_messages_open" -> {
                startActivity(Intent(this, ir.baios.toolbox.topics.TopicsMessagesActivity::class.java))
                status = "صفحه موضوع‌ها و پیام‌های مدیر (محلی و نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "finance_box_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.finance.FinanceBoxActivity::class.java))
                status = "صفحه صندوق مالی (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "deposit_receipt_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.deposit.DepositReceiptActivity::class.java))
                status = "صفحه رسید واریز با تأیید مالک (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "deadline_guardian_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.deadline.DeadlineGuardianActivity::class.java))
                status = "صفحه نگهبان مهلت (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "club_checklist_open" -> {
                startActivity(Intent(this, ir.baios.toolbox.clubbridge.ClubChecklistActivity::class.java))
                status = "صفحه چک‌لیست نمونه و پل باشگاه (نمایشی و محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "returning_customers_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.returning.ReturningCustomersActivity::class.java))
                status = "صفحه پیگیری مشتری برگشتی (نمایشی و محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "life_domain_open" -> {
                startActivity(
                    Intent(this, ir.baios.toolbox.lifeorbit.LifeOrbitActivity::class.java)
                        .putExtra(ir.baios.toolbox.lifeorbit.LifeOrbitActivity.EXTRA_DOMAIN_ID, cmd.target)
                )
                status = "حوزه «${cmd.body}» در دنیای زندگی من باز شد. جلسه گفت‌وگو بسته شد."
            }
            "life_subcategory_open" -> {
                val sub = ir.baios.toolbox.lifeorbit.LifeOrbitCatalog.subcategoryById(cmd.target.toIntOrNull())
                val intent = Intent(this, ir.baios.toolbox.lifeorbit.LifeOrbitActivity::class.java)
                if (sub != null) {
                    intent.putExtra(ir.baios.toolbox.lifeorbit.LifeOrbitActivity.EXTRA_DOMAIN_ID, sub.domainId)
                    intent.putExtra(ir.baios.toolbox.lifeorbit.LifeOrbitActivity.EXTRA_SUBCATEGORY_ID, sub.id)
                }
                startActivity(intent)
                status = if (sub != null) {
                    "زیرگروه «${sub.titleFa}» (${sub.status.labelFa}) باز شد. جلسه گفت‌وگو بسته شد."
                } else {
                    "صفحه دنیای زندگی من باز شد. جلسه گفت‌وگو بسته شد."
                }
            }
            "smart_home_demo" -> {
                startActivity(Intent(this, SmartHomeDemoActivity::class.java))
                status = "صفحه نمایشی و محلی «خانه هوشمند» باز شد؛ هیچ وسیله واقعی کنترل نمی‌شود."
            }
            "voice_guide_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, VoiceCommandsGuideActivity::class.java))
                status = "صفحه راهنما و فهرست فرمان‌های صوتی (محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "voice_soon_feature" -> {
                say("«${cmd.body}» به‌زودی: چون دسترسی امن و تأییدشده برای این بخش فعال نیست، هیچ داده یا نتیجه ساختگی نمایش داده نمی‌شود.")
            }
            "customer_club_open" -> {
                startActivity(Intent(this, ir.baios.toolbox.club.CustomerClubActivity::class.java))
                status = "صفحه باشگاه مشتریان (محلی و نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "offers_show" -> {
                // Demo offers only from sections the user switched on.
                val offers = ModuleSelection.demoOffers(ModuleStore.enabled(this))
                say(if (offers.isEmpty())
                    "هیچ بخشی روشن نیست، پس هیچ پیشنهادی هم نمی‌آید. از «انتخاب بخش‌ها» هر بخشی را خواستی روشن کن؛ پیام فقط از همان بخش می‌آید."
                else
                    "پیشنهادهای بخش‌های فعال (همه نمایشی‌اند):\n" +
                        offers.joinToString("\n") { "• $it" })
            }
            "wallet_show" -> {
                val o = storedList("saved-offers")
                say("کیف من: کارت عضویت نمایشی مغازه محله" +
                    if (o.isEmpty()) " و پیشنهاد ذخیره‌شده‌ای نیست." else " و ${o.size} پیشنهاد ذخیره‌شده.")
            }
            "help" -> say("می‌توانی بگویی: بایوس چراغ‌قوه را روشن کن، ساعت چنده، باتری چقدر مانده، یادت باشه نان بخرم، هدفم ورزش است، کار اضافه کن خرید نان، ده دقیقه بعد یادم بنداز آب بخورم، گالری، تنظیمات، مخاطبین، ماشین حساب، ساعت را باز کن، موسیقی را باز کن، تخفیف‌های محله را نشان بده، انتخاب بخش‌ها؛ برای بستن جلسه بگو تمام. پاسخ‌ها روی صفحه نوشته می‌شوند و خوانده نمی‌شوند.")
            else -> say("«${cmd.text}» را نفهمیدم و حدس نمی‌زنم؛ برای میانبرها بگو: گالری، تنظیمات، مخاطبین یا ماشین حساب؛ یا بگو راهنما.")
        }
    }
