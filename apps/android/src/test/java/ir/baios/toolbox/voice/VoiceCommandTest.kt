package ir.baios.toolbox.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandTest {
    @Test fun flashlightOnIsGreen() {
        val cmd = VoiceCommandParser.parse("چراغ‌قوه‌ام را روشن کن")
        assertEquals("flashlight_on", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
    }

    @Test fun flashlightOffWithWakeWord() {
        assertEquals("flashlight_off", VoiceCommandParser.parse("امید چراغ قوه خاموش").action)
    }

    @Test fun reminderParsesPersianNumberWord() {
        val cmd = VoiceCommandParser.parse("ده دقیقه بعد خبرم کن")
        assertEquals("reminder_minutes", cmd.action)
        assertEquals(10, cmd.minutes)
    }

    @Test fun noteBodyIsExtracted() {
        val cmd = VoiceCommandParser.parse("یادت باشه نان بخرم")
        assertEquals("note_add", cmd.action)
        assertTrue(cmd.body.contains("نان"))
    }

    @Test fun messageAndCallAreYellowNeverAutomatic() {
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("به فلانی پیام بفرست").risk)
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("با مریم تماس بگیر").risk)
    }

    @Test fun paymentAndDeleteAreRefused() {
        assertEquals(VoiceRisk.RED, VoiceCommandParser.parse("پرداخت کن").risk)
        assertEquals(VoiceRisk.RED, VoiceCommandParser.parse("حذف کن").risk)
    }

    @Test fun bayosPrefixCommandIsAccepted() {
        val cmd = VoiceCommandParser.parse("بایوس چراغ‌قوه را روشن کن")
        assertEquals("flashlight_on", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("time_now", VoiceCommandParser.parse("بایوس ساعت چنده").action)
    }

    @Test fun sessionEndWordsCloseContinuousConversation() {
        assertEquals("session_end", VoiceCommandParser.parse("تمام").action)
        assertEquals("session_end", VoiceCommandParser.parse("بایوس تمام").action)
        assertEquals("session_prompt", VoiceCommandParser.parse("بایوس").action)
    }

    @Test fun noteContainingTamamDoesNotEndSession() {
        val cmd = VoiceCommandParser.parse("یادت باشه کار تمام شد")
        assertEquals("note_add", cmd.action)
    }

    @Test fun sensitiveCommandWithBayosPrefixStaysYellow() {
        assertEquals(
            VoiceRisk.YELLOW,
            VoiceCommandParser.parse("بایوس به مریم پیام بفرست").risk,
        )
    }

    @Test fun goalsTasksAndReminderTextAreGreen() {
        assertEquals("goal_add", VoiceCommandParser.parse("هدفم ورزش روزانه است").action)
        assertEquals("goals_show", VoiceCommandParser.parse("هدف‌هایم را نشان بده").action)
        assertEquals("task_add", VoiceCommandParser.parse("کار اضافه کن خرید نان").action)
        assertEquals("tasks_show", VoiceCommandParser.parse("کارهای امروز را نشان بده").action)
        val r = VoiceCommandParser.parse("ده دقیقه بعد یادم بنداز آب بخورم")
        assertEquals("reminder_minutes", r.action)
        assertTrue(r.body.contains("آب"))
    }

    @Test fun everyShortcutNameOpensByVoice() {
        // Rosa's phone test (2026-12-25): bare «گالری», «تنظیمات»
        // and «مخاطبین» were not understood; the chips worked by tap.
        val cases = mapOf(
            "گالری" to "گالری",
            "بایوس گالری را باز کن" to "گالری",
            "عکس‌ها را باز کن" to "گالری",
            "تنظیمات" to "تنظیمات",
            "تنظیمات گوشی را باز کن" to "تنظیمات",
            "مخاطبین" to "مخاطبین",
            "دفترچه تلفن را باز کن" to "مخاطبین",
            "ماشین حساب" to "ماشین حساب",
            "ماشین‌حساب را باز کن" to "ماشین حساب",
            "ساعت را باز کن" to "ساعت",
            "برنامه ساعت را باز کن" to "ساعت",
            "برنامه تقویم گوشی را باز کن" to "تقویم",
            "تقویم گوشی" to "تقویم",
        )
        for ((phrase, target) in cases) {
            val cmd = VoiceCommandParser.parse(phrase)
            assertEquals(phrase, "shortcut_open", cmd.action)
            assertEquals(phrase, target, cmd.target)
            assertEquals(phrase, VoiceRisk.GREEN, cmd.risk)
        }
        // Arabic ي/ك from speech recognition normalize to Persian.
        assertEquals("گالری", VoiceCommandParser.parse("گالري").target)
        assertEquals("مخاطبین", VoiceCommandParser.parse("مخاطبين").target)
    }

    @Test fun bareClockAndCalendarKeepTheirMeanings() {
        assertEquals("time_now", VoiceCommandParser.parse("ساعت").action)
        assertEquals("time_now", VoiceCommandParser.parse("بایوس ساعت چنده").action)
        assertEquals("room_calendar_open", VoiceCommandParser.parse("بایوس تقویم").action)
        assertEquals("neighborhood_calendar_open",
            VoiceCommandParser.parse("بایوس تقویم محله").action)
        // A note mentioning a shortcut never opens it.
        assertEquals("note_add",
            VoiceCommandParser.parse("یادت باشه گالری را ببینم").action)
        assertEquals(VoiceRisk.YELLOW,
            VoiceCommandParser.parse("با مریم تماس بگیر").risk)
    }

    @Test fun shortcutsMusicAndClubAreGreen() {
        assertEquals("shortcut_open", VoiceCommandParser.parse("برنامه ساعت را باز کن").action)
        assertEquals("music_open", VoiceCommandParser.parse("موسیقی را باز کن").action)
        assertEquals("offers_show", VoiceCommandParser.parse("تخفیف‌های محله را نشان بده").action)
        assertEquals("wallet_show", VoiceCommandParser.parse("کیف من را نشان بده").action)
        assertEquals("followed_shops_show",
            VoiceCommandParser.parse("مغازه‌های دنبال‌شده را نشان بده").action)
    }

    @Test fun yellowPreviewsCarryDetails() {
        val search = VoiceCommandParser.parse("جستجو کن قیمت برنج")
        assertEquals(VoiceRisk.YELLOW, search.risk)
        assertTrue(search.body.contains("برنج"))
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("نقشه بازار اکباتان را نشان بده").risk)
        assertEquals("event_prepare", VoiceCommandParser.parse("رویداد جلسه فردا").action)
        assertEquals("address_save",
            VoiceCommandParser.parse("آدرس خانه را ذخیره کن میدان مرکزی").action)
        assertEquals("business_card",
            VoiceCommandParser.parse("کارت ویزیت علی شماره 09120000000").action)
    }

    @Test fun moduleChoicePageOpensByVoice() {
        assertEquals("modules_show",
            VoiceCommandParser.parse("بایوس انتخاب بخش‌ها را باز کن").action)
        assertEquals("modules_show",
            VoiceCommandParser.parse("دفتر اعتماد را نشان بده").action)
        assertEquals(VoiceRisk.GREEN,
            VoiceCommandParser.parse("انتخاب بخش‌ها").risk)
    }

    @Test fun walletAndNeighborhoodPagesOpenByVoice() {
        assertEquals("wallet_open", VoiceCommandParser.parse("بایوس کیف عضویت").action)
        assertEquals(VoiceRisk.GREEN, VoiceCommandParser.parse("بایوس کیف عضویت").risk)
        assertEquals("neighborhood_show", VoiceCommandParser.parse("بایوس محله من").action)
        assertEquals(VoiceRisk.GREEN, VoiceCommandParser.parse("بایوس محله من").risk)
        assertEquals("wallet_show", VoiceCommandParser.parse("کیف من را نشان بده").action)
    }

    @Test fun needsAndGroupBuyPagesOpenByVoice() {
        assertEquals("needs_open", VoiceCommandParser.parse("بایوس اعلام نیاز").action)
        assertEquals(VoiceRisk.GREEN, VoiceCommandParser.parse("بایوس اعلام نیاز").risk)
        assertEquals("group_buy_open", VoiceCommandParser.parse("بایوس خرید گروهی").action)
        assertEquals(VoiceRisk.GREEN, VoiceCommandParser.parse("بایوس خرید گروهی").risk)
    }

    @Test fun planMyDayOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس امروزم را بچین")
        assertEquals("plan_day_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("plan_day_open", VoiceCommandParser.parse("برنامه امروز").action)
    }

    @Test fun shopReviewsOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس نظرهای مغازه")
        assertEquals("shop_reviews_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("shop_reviews_open", VoiceCommandParser.parse("نظرات مغازه").action)
    }

    @Test fun trustReceiptsAndNeighborhoodMapOpenByVoice() {
        val rcpt = VoiceCommandParser.parse("بایوس رسید اعتماد")
        assertEquals("trust_receipts_open", rcpt.action)
        assertEquals(VoiceRisk.GREEN, rcpt.risk)

        val map = VoiceCommandParser.parse("بایوس نقشه محله")
        assertEquals("neighborhood_map_open", map.action)
        assertEquals(VoiceRisk.GREEN, map.risk)

        // Generic map search must stay YELLOW maps_search.
        val genericMap = VoiceCommandParser.parse("نقشه بازار اکباتان را نشان بده")
        assertEquals("maps_search", genericMap.action)
        assertEquals(VoiceRisk.YELLOW, genericMap.risk)
    }

    @Test fun capacityTicketOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس بلیت ظرفیت")
        assertEquals("capacity_ticket_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("capacity_ticket_open", VoiceCommandParser.parse("بایوس بلیط ظرفیت").action)
    }
    @Test fun whyThisMessageOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس چرا این پیام")
        assertEquals("why_message_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("why_message_open", VoiceCommandParser.parse("کنترل سکوت").action)
    }
    @Test fun myWeekOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس هفته من")
        assertEquals("my_week_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("my_week_open", VoiceCommandParser.parse("خلاصه هفته").action)
    }
    @Test fun shopVisibilityOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس مغازه چه می‌بیند")
        assertEquals("shop_visibility_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("shop_visibility_open", VoiceCommandParser.parse("بایوس مغازه چه میبیند").action)
    }
    @Test fun openSlotsOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس ظرفیت خالی")
        assertEquals("open_slots_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("open_slots_open", VoiceCommandParser.parse("ظرفیت خالی امروز").action)
    }
    @Test fun neighborBasketsOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس سبد همسایه‌ها")
        assertEquals("neighbor_baskets_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighbor_baskets_open", VoiceCommandParser.parse("بایوس سبد همسایه").action)
    }
    @Test fun partnerShopsOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس مغازه‌های مکمل")
        assertEquals("partner_shops_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("partner_shops_open", VoiceCommandParser.parse("مغازه مکمل").action)
    }
    @Test fun shoppingGoalOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس هدف خرید")
        assertEquals("shopping_goal_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        // Existing goal commands remain unchanged.
        assertEquals("goals_show", VoiceCommandParser.parse("هدف‌هایم را نشان بده").action)
        assertEquals("goal_add", VoiceCommandParser.parse("هدفم ورزش روزانه است").action)
    }
    @Test fun discoverNewShopOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس مغازه تازه")
        assertEquals("discover_new_shop_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("discover_new_shop_open", VoiceCommandParser.parse("کشف مغازه تازه").action)
    }
    @Test fun neighborhoodCalendarOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس تقویم محله")
        assertEquals("neighborhood_calendar_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighborhood_calendar_open", VoiceCommandParser.parse("تقویم زنده محله").action)
        assertEquals("neighborhood_calendar_open", VoiceCommandParser.parse("تقویم شمسی محله").action)
        // Existing commands remain unchanged.
        assertEquals("neighborhood_map_open", VoiceCommandParser.parse("بایوس نقشه محله").action)
        assertEquals("event_prepare", VoiceCommandParser.parse("رویداد جلسه فردا").action)
    }
    @Test fun orderQueueOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس صف سفارش")
        assertEquals("order_queue_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("order_queue_open", VoiceCommandParser.parse("صف سفارش محله").action)
        // Generic order preparation must remain YELLOW order_prepare.
        val genericOrder = VoiceCommandParser.parse("سفارش نان")
        assertEquals("order_prepare", genericOrder.action)
        assertEquals(VoiceRisk.YELLOW, genericOrder.risk)
    }
    @Test fun neighborMarketOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس بازارچه همسایه")
        assertEquals("neighbor_market_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighbor_market_open", VoiceCommandParser.parse("بازارچه همسایه‌ها").action)
        assertEquals("neighbor_market_open", VoiceCommandParser.parse("بازارچه محله").action)
        // Existing neighborhood commands remain unchanged.
        assertEquals("neighbor_baskets_open", VoiceCommandParser.parse("بایوس سبد همسایه‌ها").action)
        assertEquals("neighborhood_calendar_open", VoiceCommandParser.parse("بایوس تقویم محله").action)
    }
    @Test fun neighborServiceOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس خدمت همسایه")
        assertEquals("neighbor_service_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighbor_service_open", VoiceCommandParser.parse("خدمات همسایه").action)
        assertEquals("neighbor_service_open", VoiceCommandParser.parse("خدمت محله").action)
        // Existing commands remain unchanged.
        assertEquals("order_queue_open", VoiceCommandParser.parse("بایوس صف سفارش").action)
        assertEquals("neighborhood_calendar_open", VoiceCommandParser.parse("بایوس تقویم محله").action)
    }
    @Test fun lostFoundOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس گمشده محله")
        assertEquals("lost_found_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("lost_found_open", VoiceCommandParser.parse("گمشده و پیداشده محله").action)
        assertEquals("lost_found_open", VoiceCommandParser.parse("پیداشده محله").action)
        // Existing commands remain unchanged.
        assertEquals("neighbor_service_open", VoiceCommandParser.parse("بایوس خدمت همسایه").action)
        assertEquals("order_queue_open", VoiceCommandParser.parse("بایوس صف سفارش").action)
    }
    @Test fun carpoolOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس همسفری محله")
        assertEquals("carpool_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("carpool_open", VoiceCommandParser.parse("همسفری").action)
        // Existing commands remain unchanged.
        assertEquals("lost_found_open", VoiceCommandParser.parse("بایوس گمشده محله").action)
        assertEquals("neighbor_market_open", VoiceCommandParser.parse("بایوس بازارچه همسایه").action)
    }
    @Test fun neighborhoodClassesOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس کلاس محله")
        assertEquals("neighborhood_classes_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighborhood_classes_open", VoiceCommandParser.parse("کلاس و آموزش محله").action)
        assertEquals("neighborhood_classes_open", VoiceCommandParser.parse("آموزش محله").action)
        // Existing commands remain unchanged.
        assertEquals("carpool_open", VoiceCommandParser.parse("بایوس همسفری محله").action)
        assertEquals("lost_found_open", VoiceCommandParser.parse("بایوس گمشده محله").action)
    }
    @Test fun neighborhoodSportsOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس ورزش محله")
        assertEquals("neighborhood_sports_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighborhood_sports_open", VoiceCommandParser.parse("ورزش و بازی محله").action)
        assertEquals("neighborhood_sports_open", VoiceCommandParser.parse("بازی محله").action)
        // Existing commands remain unchanged.
        assertEquals("neighborhood_classes_open", VoiceCommandParser.parse("بایوس کلاس محله").action)
        assertEquals("carpool_open", VoiceCommandParser.parse("بایوس همسفری محله").action)
    }
    @Test fun neighborhoodKitchenOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس آشپزخانه همسایه")
        assertEquals("neighborhood_kitchen_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighborhood_kitchen_open", VoiceCommandParser.parse("آشپزخانه محله").action)
        // Existing commands remain unchanged.
        assertEquals("neighborhood_classes_open", VoiceCommandParser.parse("بایوس کلاس محله").action)
        assertEquals("neighborhood_sports_open", VoiceCommandParser.parse("بایوس ورزش محله").action)
    }
    @Test fun neighborhoodRepairOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس تعمیرکار محله")
        assertEquals("neighborhood_repair_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
    }
    @Test fun neighborhoodFlowersOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس باغ و گل محله")
        assertEquals("neighborhood_flowers_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighborhood_flowers_open", VoiceCommandParser.parse("باغ و گل").action)
    }
    @Test fun neighborhoodCareOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس نگهداری کودک و سالمند")
        assertEquals("neighborhood_care_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighborhood_care_open", VoiceCommandParser.parse("همراهی سالمند").action)
        // Existing commands remain unchanged.
        assertEquals("neighborhood_kitchen_open", VoiceCommandParser.parse("بایوس آشپزخانه همسایه").action)
        assertEquals("neighborhood_classes_open", VoiceCommandParser.parse("بایوس کلاس محله").action)
        assertEquals("neighborhood_sports_open", VoiceCommandParser.parse("بایوس ورزش محله").action)
    }
    @Test fun neighborhoodGatheringsOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس جلسه و دورهمی محله")
        assertEquals("neighborhood_gatherings_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighborhood_gatherings_open", VoiceCommandParser.parse("دورهمی محله").action)
        assertEquals("neighborhood_gatherings_open", VoiceCommandParser.parse("جلسه همسایه‌ها").action)
        // Existing commands remain unchanged.
        assertEquals("event_prepare", VoiceCommandParser.parse("جلسه بگذار با تیم").action)
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("جلسه بگذار با تیم").risk)
        assertEquals("neighborhood_care_open", VoiceCommandParser.parse("بایوس نگهداری کودک و سالمند").action)
        assertEquals("neighborhood_kitchen_open", VoiceCommandParser.parse("بایوس آشپزخانه همسایه").action)
    }
    @Test fun neighborhoodDailyShoppingOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس خرید روزانه محله")
        assertEquals("neighborhood_daily_shopping_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighborhood_daily_shopping_open", VoiceCommandParser.parse("خرید روزانه").action)
        assertEquals("neighborhood_daily_shopping_open", VoiceCommandParser.parse("نیازهای روزانه محله").action)
        assertEquals("shopping_goal_open", VoiceCommandParser.parse("بایوس هدف خرید").action)
        assertEquals("group_buy_open", VoiceCommandParser.parse("بایوس خرید گروهی").action)
        assertEquals("neighborhood_care_open", VoiceCommandParser.parse("بایوس نگهداری کودک و سالمند").action)
        assertEquals("neighborhood_gatherings_open", VoiceCommandParser.parse("بایوس جلسه و دورهمی محله").action)
    }
    @Test fun neighborhoodAlertsOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس امنیت و هشدار محله")
        assertEquals("neighborhood_alerts_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighborhood_alerts_open", VoiceCommandParser.parse("هشدار محله").action)
        assertEquals("neighborhood_alerts_open", VoiceCommandParser.parse("اطلاعیه محله").action)
        assertEquals("neighborhood_gatherings_open", VoiceCommandParser.parse("بایوس جلسه و دورهمی محله").action)
        assertEquals("lost_found_open", VoiceCommandParser.parse("بایوس گمشده محله").action)
        assertEquals("neighborhood_care_open", VoiceCommandParser.parse("بایوس نگهداری کودک و سالمند").action)
    }
    @Test fun neighborhoodPetsOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس حیوان خانگی محله")
        assertEquals("neighborhood_pets_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("neighborhood_pets_open", VoiceCommandParser.parse("حیوان خانگی محله").action)
        assertEquals("neighborhood_pets_open", VoiceCommandParser.parse("نگهداری حیوان خانگی").action)
        // Existing commands remain unchanged.
        assertEquals("neighborhood_care_open", VoiceCommandParser.parse("بایوس نگهداری کودک و سالمند").action)
        assertEquals("neighborhood_kitchen_open", VoiceCommandParser.parse("بایوس آشپزخانه همسایه").action)
        assertEquals("lost_found_open", VoiceCommandParser.parse("بایوس گمشده محله").action)
    }
    @Test fun roomRemindersOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس یادآور")
        assertEquals("room_reminders_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("room_reminders_open", VoiceCommandParser.parse("یادآورهای زندگی هوشمند").action)
        // Existing timed reminder stays reminder_minutes.
        val timed = VoiceCommandParser.parse("ده دقیقه بعد یادم بنداز آب بخورم")
        assertEquals("reminder_minutes", timed.action)
        assertEquals(10, timed.minutes)
    }
    @Test fun roomCalendarOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس تقویم")
        assertEquals("room_calendar_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("room_calendar_open", VoiceCommandParser.parse("تقویم شمسی").action)
        // Existing neighborhood calendar command remains unchanged.
        assertEquals("neighborhood_calendar_open", VoiceCommandParser.parse("بایوس تقویم محله").action)
    }

    @Test fun secondMemoryOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس حافظه دوم")
        assertEquals("second_memory_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("second_memory_open", VoiceCommandParser.parse("حافظه دوم").action)
    }

    @Test fun shopModeOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس حالت مغازه")
        assertEquals("shop_mode_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("shop_mode_open", VoiceCommandParser.parse("گزارش پایان روز").action)
        assertEquals("shop_mode_open", VoiceCommandParser.parse("تور نمونه مغازه").action)
        // Generic order remains YELLOW order_prepare; finance stays unchanged.
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("سفارش نان").risk)
        assertEquals("finance_box_open", VoiceCommandParser.parse("بایوس صندوق مالی").action)
    }

    @Test fun treeOfLifeOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس درخت زندگی")
        assertEquals("tree_of_life_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("tree_of_life_open", VoiceCommandParser.parse("درخت زندگی").action)
        // Existing goal and memory commands remain unchanged.
        assertEquals("second_memory_open", VoiceCommandParser.parse("بایوس حافظه دوم").action)
        assertEquals("goals_show", VoiceCommandParser.parse("هدف‌هایم را نشان بده").action)
        assertEquals("goal_add", VoiceCommandParser.parse("هدفم ورزش روزانه است").action)
    }

    @Test fun relationshipGardenOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس باغ روابط انسانی")
        assertEquals("relationship_garden_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("relationship_garden_open", VoiceCommandParser.parse("باغ روابط").action)
        // Existing commands remain unchanged.
        assertEquals("second_memory_open", VoiceCommandParser.parse("بایوس حافظه دوم").action)
        assertEquals("tree_of_life_open", VoiceCommandParser.parse("بایوس درخت زندگی").action)
        assertEquals("life_orbit_open", VoiceCommandParser.parse("بایوس منظومه").action)
    }

    @Test fun financeBoxOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس صندوق مالی")
        assertEquals("finance_box_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("finance_box_open", VoiceCommandParser.parse("پولم کجا رفت").action)
        assertEquals("finance_box_open", VoiceCommandParser.parse("جدول طلب و بدهی").action)
        // Red payment commands MUST stay refused.
        assertEquals(VoiceRisk.RED, VoiceCommandParser.parse("پرداخت کن").risk)
        assertEquals(VoiceRisk.RED, VoiceCommandParser.parse("انتقال پول").risk)
        assertEquals("second_memory_open", VoiceCommandParser.parse("بایوس حافظه دوم").action)
    }

    @Test fun depositReceiptOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس رسید واریز")
        assertEquals("deposit_receipt_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("deposit_receipt_open", VoiceCommandParser.parse("رسید واریز با تأیید مالک").action)
        // Red payment commands MUST stay refused.
        assertEquals(VoiceRisk.RED, VoiceCommandParser.parse("پرداخت کن").risk)
        assertEquals("finance_box_open", VoiceCommandParser.parse("بایوس صندوق مالی").action)
    }

    @Test fun deadlineGuardianOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس نگهبان مهلت")
        assertEquals("deadline_guardian_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("deadline_guardian_open", VoiceCommandParser.parse("مهلت و سررسیدها").action)
        // Generic dues query stays dues_show.
        assertEquals("dues_show", VoiceCommandParser.parse("سررسید چک").action)
    }
    @Test fun clubChecklistOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس چک‌لیست باشگاه")
        assertEquals("club_checklist_open", cmd.action)
        assertEquals("club_checklist_open", VoiceCommandParser.parse("پل باشگاه").action)
        assertEquals("club_checklist_open", VoiceCommandParser.parse("چک‌لیست نمونه").action)
        // Existing commands remain unchanged.
        assertEquals("deposit_receipt_open", VoiceCommandParser.parse("بایوس رسید واریز").action)
    }
    @Test fun morningReportOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس گزارش صبحگاهی")
        assertEquals("morning_report_open", cmd.action)
        assertEquals("morning_report_open", VoiceCommandParser.parse("مدیر روز").action)
        assertEquals("second_memory_open", VoiceCommandParser.parse("بایوس حافظه دوم").action)
        assertEquals("life_orbit_open", VoiceCommandParser.parse("بایوس منظومه").action)
    }
    @Test fun lifeInboxOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس صندوق ورودی زندگی")
        assertEquals("life_inbox_open", cmd.action)
        assertEquals("life_inbox_open", VoiceCommandParser.parse("صندوق ورودی").action)
        assertEquals("life_inbox_open", VoiceCommandParser.parse("کارهای فراموش‌شده").action)
        assertEquals("life_inbox_open", VoiceCommandParser.parse("کارهای فراموش شده").action)
    }

    @Test fun omidBatchOneAppsVolumeCameraMusic() {
        // Open named apps, bare or with «را باز کن».
        assertEquals("تلگرام", VoiceCommandParser.parse("تلگرام را باز کن").target)
        assertEquals("app_open", VoiceCommandParser.parse("بایوس اینستاگرام").action)
        assertEquals("ایتا", VoiceCommandParser.parse("پیام رسان ایتا را باز کن").target)
        assertEquals("ایمیل", VoiceCommandParser.parse("ایمیل").target)
        assertEquals("مرورگر", VoiceCommandParser.parse("مرورگر اینترنت را باز کن").target)
        // A note mentioning an app must not open it.
        assertEquals("note_add", VoiceCommandParser.parse("یادت باشه تلگرام را ببینم").action)
        assertEquals("vpn_open", VoiceCommandParser.parse("فیلترشکن ها را نشان بده").action)
        // Volume synonyms.
        assertEquals("volume_up", VoiceCommandParser.parse("صدا را بلندتر کن").action)
        assertEquals("volume_down", VoiceCommandParser.parse("صدا را آهسته تر کن").action)
        // Camera synonyms.
        assertEquals("camera_open", VoiceCommandParser.parse("عکس بنداز").action)
        assertEquals("camera_selfie", VoiceCommandParser.parse("سلفی بگیر").action)
        // Music: resume, random, named song/artist, next/prev kept.
        assertEquals("music_play", VoiceCommandParser.parse("ادامه پخش").action)
        assertEquals("music_random", VoiceCommandParser.parse("آهنگ تصادفی بزن").action)
        val named = VoiceCommandParser.parse("آهنگ گل پامچال را پخش کن")
        assertEquals("music_search", named.action)
        assertEquals("گل پامچال", named.body)
        assertEquals("music_next", VoiceCommandParser.parse("آهنگ بعدی را پخش کن").action)
        assertEquals("music_prev", VoiceCommandParser.parse("آهنگ قبلی").action)
        assertEquals("music_pause", VoiceCommandParser.parse("موسیقی را قطع کن").action)
    }

    @Test fun unknownIsNotGuessed() {
        assertEquals("unknown", VoiceCommandParser.parse("یک چیز نامربوط").action)
    }

    @Test fun lifeOrbitOpensByVoice() {
        assertEquals("life_orbit_open", VoiceCommandParser.parse("بایوس منظومه").action)
        assertEquals("life_orbit_open", VoiceCommandParser.parse("دنیای زندگی من").action)
        val myLifeCmd = VoiceCommandParser.parse("بایوس دنیای زندگی من")
        assertEquals("life_orbit_open", myLifeCmd.action)
        assertEquals(VoiceRisk.GREEN, myLifeCmd.risk)
        assertEquals("nightly_report_open", VoiceCommandParser.parse("گزارش شبانه").action)
        assertEquals("nightly_report_open", VoiceCommandParser.parse("بایوس گزارش شبانه").action)
        assertEquals("prayer_times_open", VoiceCommandParser.parse("اوقات شرعی همدان").action)
        assertEquals("life_modules_open", VoiceCommandParser.parse("ماژول‌ها").action)
        val modulesCmd = VoiceCommandParser.parse("بایوس ماژول‌ها")
        assertEquals("life_modules_open", modulesCmd.action)
        assertEquals(VoiceRisk.GREEN, modulesCmd.risk)
    }

    @Test fun lifeDomainsAndSubcategoriesOpenByVoice() {
        val domainCmd = VoiceCommandParser.parse("بایوس سلامت")
        assertEquals("life_domain_open", domainCmd.action)
        assertEquals(VoiceRisk.GREEN, domainCmd.risk)
        assertEquals("health", domainCmd.target)

        val subCmd = VoiceCommandParser.parse("مدیر مالی شخصی")
        assertEquals("life_subcategory_open", subCmd.action)
        assertEquals(VoiceRisk.GREEN, subCmd.risk)
        assertEquals("21", subCmd.target)

        val soonCmd = VoiceCommandParser.parse("دوقلوی دیجیتال انسان")
        assertEquals("life_subcategory_open", soonCmd.action)
        assertEquals("11", soonCmd.target)

        // Existing specific commands stay intact.
        assertEquals("finance_box_open", VoiceCommandParser.parse("بایوس صندوق مالی").action)
        assertEquals(VoiceRisk.RED, VoiceCommandParser.parse("پرداخت کن").risk)
    }
    @Test fun topicsMessagesOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس موضوع‌ها و پیام‌های مدیر")
        assertEquals("topics_messages_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("topics_messages_open", VoiceCommandParser.parse("پیام‌های مدیر").action)
        assertEquals("topics_messages_open", VoiceCommandParser.parse("اشتراک موضوعی").action)
        // Yellow send-message commands MUST stay yellow.
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("به فلانی پیام بفرست").risk)
    }
    @Test fun moduleDepthOpensByVoice() {
        val cases = mapOf(
            "بایوس عادت‌سازی" to "habits",
            "سلامت و سبک زندگی" to "health-lifestyle",
            "خرید هوشمند" to "smart-shopping",
            "رادار فرصت‌ها" to "opportunity-radar",
            "آموزش شخصی" to "personal-learning",
            "مکالمه فارسی" to "persian-talk",
            "شخصی‌سازی" to "personalize",
            "اعلان‌ها" to "notifications"
        )
        for ((phrase, id) in cases) {
            val cmd = VoiceCommandParser.parse(phrase)
            assertEquals(phrase, "module_depth_open", cmd.action)
            assertEquals(phrase, VoiceRisk.GREEN, cmd.risk)
            assertEquals(phrase, id, cmd.target)
        }
        // Existing commands remain intact.
        assertEquals("life_modules_open", VoiceCommandParser.parse("ماژول‌ها").action)
        assertEquals("modules_show", VoiceCommandParser.parse("انتخاب بخش‌ها").action)
    }
    @Test fun omidNextBatchSafetyAndHonesty() {
        // Smart home opens local demo panel only.
        val smartHome = VoiceCommandParser.parse("بایوس خانه هوشمند")
        assertEquals("smart_home_demo", smartHome.action)
        assertEquals(VoiceRisk.GREEN, smartHome.risk)
        // Sensitive actions MUST ALWAYS stay RED.
        listOf(
            "قفل در را باز کن",
            "بخاری را روشن کن",
            "دزدگیر را خاموش کن",
            "کد پیامکی را بخوان",
            "کد تأیید را بفرست",
            "رمز دوم را بزن",
            "ورود دولتی",
            "کارت به کارت کن",
            "پرداخت قبض",
            "پرداخت کن",
            "حذف کن",
            "حذف همه"
        ).forEach { phrase ->
            assertEquals(phrase, VoiceRisk.RED, VoiceCommandParser.parse(phrase).risk)
        }
        // Only last caller stays honest "coming soon" (no call-log access).
        assertEquals("voice_soon_feature", VoiceCommandParser.parse("بایوس آخرین تماس‌گیرنده").action)
        // Local saved data is shown; contacts/call log are never read.
        assertEquals("saved_numbers_show", VoiceCommandParser.parse("شماره‌ها").action)
        assertEquals("saved_numbers_show", VoiceCommandParser.parse("بایوس دفتر شماره").action)
        assertEquals("addresses_show", VoiceCommandParser.parse("نشانی‌ها").action)
        assertEquals("addresses_show", VoiceCommandParser.parse("آدرس‌های ذخیره‌شده").action)
        assertEquals("order_drafts_show", VoiceCommandParser.parse("پیش‌نویس سفارش").action)
        // Voice order is yellow: preview + touch, local draft only.
        val voiceOrder = VoiceCommandParser.parse("بایوس سفارش صوتی دو نان")
        assertEquals("order_prepare", voiceOrder.action)
        assertEquals(VoiceRisk.YELLOW, voiceOrder.risk)
        assertEquals("دو نان", voiceOrder.body)
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("لامپ پذیرایی را روشن کن").risk)
        // Notes mentioning these words are never hijacked.
        assertEquals("note_add", VoiceCommandParser.parse("یادت باشه شماره‌ها را مرتب کنم").action)
        // Existing rules remain strictly preserved.
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("به علی پیام بفرست").risk)
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("با علی تماس بگیر").risk)
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("سفارش غذا").risk)
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("جستجو کن قیمت نان").risk)
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("نقشه بازار").risk)
        assertEquals("note_add", VoiceCommandParser.parse("یادت باشه خرید شیر").action)
        assertEquals("goal_add", VoiceCommandParser.parse("هدفم مطالعه روزانه").action)
        assertEquals("address_show", VoiceCommandParser.parse("آدرس خانه").action)
    }
    @Test fun customerClubOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس باشگاه مشتریان")
        assertEquals("customer_club_open", cmd.action)
        assertEquals("customer_club_open", VoiceCommandParser.parse("باشگاه مشتریان").action)
        assertEquals("wallet_show", VoiceCommandParser.parse("کیف من را نشان بده").action)
        assertEquals("wallet_open", VoiceCommandParser.parse("بایوس کیف پول و عضویت").action)
        assertEquals("wallet_open", VoiceCommandParser.parse("کیف پول").action)
    }
    @Test fun neighborhoodDealsAndReviewsOpenByVoice() {
        assertEquals("neighborhood_show", VoiceCommandParser.parse("بایوس محله من").action)
        assertEquals("group_buy_open", VoiceCommandParser.parse("بایوس خرید گروهی و اعلام نیاز").action)
        assertEquals("group_buy_open", VoiceCommandParser.parse("بایوس خرید گروهی").action)
        assertEquals("needs_open", VoiceCommandParser.parse("بایوس اعلام نیاز").action)
        assertEquals("shop_reviews_open", VoiceCommandParser.parse("بایوس امتیاز و نظر مغازه").action)
    }
    @Test fun voiceCommandsGuideOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس راهنمای فرمان‌ها")
        assertEquals("voice_guide_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("voice_guide_open", VoiceCommandParser.parse("فهرست فرمان‌ها").action)
        assertEquals("help", VoiceCommandParser.parse("راهنما").action)
    }
    @Test fun localSettingsProfileAndNotificationsOpenByVoice() {
        assertEquals("app_settings_open", VoiceCommandParser.parse("بایوس تنظیمات و حالت شب").action)
        assertEquals("app_settings_open", VoiceCommandParser.parse("تنظیمات بایوس").action)
        assertEquals("app_settings_open", VoiceCommandParser.parse("حالت شب").action)
        assertEquals("profile_open", VoiceCommandParser.parse("پروفایل").action)
        assertEquals("profile_open", VoiceCommandParser.parse("بایوس پروفایل من").action)
        assertEquals("profile_open", VoiceCommandParser.parse("ورود و ثبت‌نام").action)
        assertEquals("backup_open", VoiceCommandParser.parse("بایوس پشتیبان‌گیری").action)
        assertEquals("accessibility_open", VoiceCommandParser.parse("بایوس دسترسی‌پذیری").action)
        assertEquals("favorites_open", VoiceCommandParser.parse("بایوس علاقه‌مندی‌ها").action)
        assertEquals("backup_open", VoiceCommandParser.parse("پشتیبان‌گیری").action)
        assertEquals("notifications_center_open", VoiceCommandParser.parse("مرکز اعلان‌ها").action)
        assertEquals("notifications_center_open", VoiceCommandParser.parse("اعلان‌های بایوس").action)
        assertEquals("notifications_center_open", VoiceCommandParser.parse("تنظیمات اعلان‌ها").action)
        // Existing Android settings shortcut and module-depth routes remain intact.
        val phoneSettings = VoiceCommandParser.parse("تنظیمات")
        assertEquals("shortcut_open", phoneSettings.action)
        assertEquals("تنظیمات", phoneSettings.target)
        val moduleNotif = VoiceCommandParser.parse("اعلان‌ها")
        assertEquals("module_depth_open", moduleNotif.action)
        assertEquals("notifications", moduleNotif.target)
    }
    @Test fun returningCustomersOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس پیگیری مشتری برگشتی")
        assertEquals("returning_customers_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("returning_customers_open", VoiceCommandParser.parse("مشتری برگشتی").action)
    }
    @Test fun globalSearchOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس جستجو")
        assertEquals("global_search_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("global_search_open", VoiceCommandParser.parse("جستجوی سراسری").action)
        assertEquals("global_search_open", VoiceCommandParser.parse("جستجوی برنامه").action)
        // Existing web search phrasing remains unchanged.
        val web = VoiceCommandParser.parse("جستجو کن آب و هوای همدان")
        assertEquals("web_search", web.action)
        assertEquals(VoiceRisk.YELLOW, web.risk)
    }

    @Test fun simpleModeOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس حالت ساده")
        assertEquals("simple_mode_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("simple_mode_open", VoiceCommandParser.parse("حالت ساده").action)
        assertEquals("simple_mode_open", VoiceCommandParser.parse("کم‌حواس‌پرتی").action)
    }

    @Test fun onboardingTourOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس آموزش شروع کار")
        assertEquals("onboarding_tour_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("onboarding_tour_open", VoiceCommandParser.parse("آموزش شروع کار").action)
        assertEquals("onboarding_tour_open", VoiceCommandParser.parse("تور برنامه").action)
    }

    @Test fun feedbackOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس بازخورد")
        assertEquals("feedback_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("feedback_open", VoiceCommandParser.parse("گزارش اشکال").action)
    }

    @Test fun aboutAppOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس درباره برنامه")
        assertEquals("about_app_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("about_app_open", VoiceCommandParser.parse("درباره برنامه").action)
        assertEquals("about_app_open", VoiceCommandParser.parse("نسخه برنامه").action)
    }

    @Test fun businessSearchOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس جست‌وجوی کسب‌وکار")
        assertEquals("business_search_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("business_search_open", VoiceCommandParser.parse("جستجوی کسب و کار محلی").action)
        assertEquals("global_search_open", VoiceCommandParser.parse("بایوس جستجو").action)
    }

    @Test fun smartStorefrontOpensByVoice() {
        val cmd = VoiceCommandParser.parse("بایوس ویترین‌ساز")
        assertEquals("smart_storefront_open", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
        assertEquals("smart_storefront_open", VoiceCommandParser.parse("ویترین ساز").action)
    }
}
