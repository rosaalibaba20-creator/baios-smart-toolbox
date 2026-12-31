package ir.baios.toolbox.repeatradar

import ir.baios.toolbox.calendar.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeatRadarModelTest {
    private val today = JalaliDate(1405, 1, 20)

    private fun item(
        id: Long,
        name: String = "کالا $id",
        category: RepeatCategory = RepeatCategory.FOOD,
        lastOffsetDays: Int = 0,
        historyOffsets: List<Int> = emptyList(),
        suggested: Int = category.defaultCycleDays
    ): RepeatItem {
        val last = today.plusDays(-lastOffsetDays)
        return RepeatItem(
            id = id, name = name, category = category, lastPurchase = last,
            purchaseHistoryEpochDays = historyOffsets.map { last.plusDays(-it).epochDay() },
            suggestedCycleDays = suggested
        )
    }

    @Test
    fun thirtySyntheticItemsAcrossPatterns() {
        val items = buildList {
            // مصرف ثابت: ده کالا با فاصله‌های برابر
            repeat(10) { i ->
                val cycle = 5 + i
                add(item(100L + i, lastOffsetDays = cycle / 2,
                    historyOffsets = listOf(cycle, cycle * 2, cycle * 3, cycle * 4)))
            }
            // مصرف نامنظم: ده کالا با فاصله‌های متفاوت
            repeat(10) { i ->
                add(item(200L + i, category = RepeatCategory.DETERGENT,
                    lastOffsetDays = 10,
                    historyOffsets = listOf(20 + i, 55 + i, 80 + i, 130 + i)))
            }
            // خرید زودتر از موعد: پنج کالا
            repeat(5) { i ->
                add(item(300L + i, category = RepeatCategory.HYGIENE,
                    lastOffsetDays = 2, historyOffsets = listOf(9, 30, 60)))
            }
            // سابقه ناکافی: پنج کالا بدون سابقه
            repeat(5) { i ->
                add(item(400L + i, category = RepeatCategory.CAR,
                    lastOffsetDays = 10, suggested = 90))
            }
        }
        assertEquals(30, items.size)
        val predictions = items.map { RepeatRadarModel.predict(it, today) }
        // ثابت‌ها اطمینان زیاد و دوره درست دارند
        predictions.take(10).forEachIndexed { i, p ->
            assertEquals(5 + i, p.cycleDays)
            assertEquals(RepeatConfidence.HIGH, p.confidence)
        }
        // نامنظم‌ها با میانه کار می‌کنند و اطمینانشان زیاد نیست
        predictions.subList(10, 20).forEach { p ->
            assertTrue(p.cycleDays > 0)
            assertTrue(p.confidence != RepeatConfidence.HIGH)
        }
        // خرید زودهنگام هنوز موجود است، نه موعد خرید
        predictions.subList(20, 25).forEach { p ->
            assertEquals(RepeatStatus.STILL_AVAILABLE, p.status)
        }
        // سابقه ناکافی از دوره پیشنهادی کاربر با اطمینان کم استفاده می‌کند
        predictions.takeLast(5).forEach { p ->
            assertEquals(90, p.cycleDays)
            assertEquals(RepeatConfidence.LOW, p.confidence)
            assertTrue(p.sourceFa.contains("سابقه کافی نیست"))
        }
    }

    @Test
    fun medianAndStatuses() {
        assertEquals(10, RepeatRadarModel.median(listOf(8, 10, 12)))
        assertEquals(11, RepeatRadarModel.median(listOf(10, 12)))
        assertNull(RepeatRadarModel.median(emptyList()))

        val due = item(1, lastOffsetDays = 8, historyOffsets = listOf(7, 14, 21))
        assertEquals(RepeatStatus.DUE, RepeatRadarModel.predict(due, today).status)

        val low = item(2, lastOffsetDays = 6, historyOffsets = listOf(7, 14, 21))
        val lowPrediction = RepeatRadarModel.predict(low, today)
        assertEquals(RepeatStatus.RUNNING_LOW, lowPrediction.status)
        assertEquals(1L, lowPrediction.daysLeft)
        assertTrue(lowPrediction.remainingPercentEstimate in 0..20)
    }

    @Test
    fun cardActionsAndLearningControls() {
        var state = RepeatState(items = listOf(
            item(1, lastOffsetDays = 7, historyOffsets = listOf(7, 14))
        ))
        state = RepeatRadarModel.markBought(state, 1, today)
        assertEquals(today, state.items[0].lastPurchase)
        assertEquals(3, state.items[0].purchaseHistoryEpochDays.size)
        assertEquals(RepeatStatus.STILL_AVAILABLE,
            RepeatRadarModel.predict(state.items[0], today).status)

        state = RepeatRadarModel.stillAvailable(state, 1, today)
        assertEquals(RepeatStatus.STILL_AVAILABLE,
            RepeatRadarModel.predict(state.items[0], today).status)

        state = RepeatRadarModel.setMuted(state, 1, true)
        assertEquals(RepeatStatus.MUTED,
            RepeatRadarModel.predict(state.items[0], today).status)
        state = RepeatRadarModel.setMuted(state, 1, false)

        // اصلاح دستی پیش‌بینی و برگشت به یادگیری
        state = RepeatRadarModel.correctCycle(state, 1, 14)
        assertEquals(14, RepeatRadarModel.predict(state.items[0], today).cycleDays)
        state = RepeatRadarModel.correctCycle(state, 1, null)
        assertEquals(7, RepeatRadarModel.predict(state.items[0], today).cycleDays)

        // توقف یادگیری: خرید تازه سابقه را بزرگ نمی‌کند
        state = RepeatRadarModel.setLearning(state, 1, false)
        val historySize = state.items[0].purchaseHistoryEpochDays.size
        state = RepeatRadarModel.markBought(state, 1, today.plusDays(5))
        assertEquals(historySize, state.items[0].purchaseHistoryEpochDays.size)

        // حذف سابقه و حذف کامل
        state = RepeatRadarModel.clearHistory(state, 1)
        assertTrue(state.items[0].purchaseHistoryEpochDays.isEmpty())
        assertEquals(RepeatConfidence.LOW,
            RepeatRadarModel.predict(state.items[0], today).confidence)
        state = RepeatRadarModel.clearAll(state)
        assertTrue(state.items.isEmpty())
    }

    @Test
    fun shoppingListAndNotificationDefaults() {
        val dueItems = (1L..6L).map {
            item(it, lastOffsetDays = 9, historyOffsets = listOf(7, 14, 21))
        }
        var state = RepeatState(items = dueItems)
        // اعلان پیش‌فرض خاموش است و نامزدی ندارد
        assertFalse(state.settings.notificationsEnabled)
        assertTrue(RepeatRadarModel.notificationCandidates(state, today).isEmpty())

        state = state.copy(settings = RepeatSettings(
            notificationsEnabled = true, notificationHour = 9, maxNotificationsPerWeek = 3))
        assertEquals(3, RepeatRadarModel.notificationCandidates(state, today).size)

        // کالای خاموش و عقب‌افتاده نامزد اعلان نیست
        state = RepeatRadarModel.setMuted(state, 1, true)
        state = RepeatRadarModel.remindLater(state, 2, today, days = 2)
        val candidates = RepeatRadarModel.notificationCandidates(state, today)
        assertTrue(candidates.none { it.id == 1L || it.id == 2L })

        state = RepeatRadarModel.addToShoppingList(state, setOf(3L, 4L))
        assertEquals(2, RepeatRadarModel.shoppingList(state).size)
        state = RepeatRadarModel.markBought(state, 3, today)
        assertEquals(1, RepeatRadarModel.shoppingList(state).size)
        state = RepeatRadarModel.removeFromShoppingList(state, 4)
        assertTrue(RepeatRadarModel.shoppingList(state).isEmpty())
    }

    @Test
    fun spokenParsingAndDemoShops() {
        val (name, category, cycle) = RepeatRadarModel.parseSpoken("شیر هر هفت روز")
        assertEquals("شیر", name)
        assertEquals(RepeatCategory.FOOD, category)
        assertEquals(7, cycle)

        val (name2, category2, cycle2) =
            RepeatRadarModel.parseSpoken("پودر لباسشویی هر ۳۰ روز")
        assertEquals("پودر لباسشویی", name2)
        assertEquals(RepeatCategory.DETERGENT, category2)
        assertEquals(30, cycle2)

        val shops = RepeatRadarModel.demoShopSuggestions(RepeatCategory.FOOD)
        assertTrue(shops.isNotEmpty())
        assertTrue(shops.all { it.contains("نمایشی") })
    }

    @Test
    fun encodeDecodeRoundTripAndCorruptData() {
        val state = RepeatState(
            items = listOf(
                item(7, name = "شیر", lastOffsetDays = 3,
                    historyOffsets = listOf(7, 14)).copy(
                    quantityLabel = "۲ لیتر", priceToman = 85_000,
                    manualCycleDays = 8, inShoppingList = true
                )
            ),
            settings = RepeatSettings(true, 10, 2)
        )
        val decoded = RepeatRadarModel.decode(RepeatRadarModel.encode(state))
        assertEquals(state.items, decoded.items)
        assertEquals(state.settings, decoded.settings)
        assertTrue(RepeatRadarModel.decode("خراب").items.isEmpty())
        assertFalse(RepeatRadarModel.decode(null).settings.notificationsEnabled)
    }
}
