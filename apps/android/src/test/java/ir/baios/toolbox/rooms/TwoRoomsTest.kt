package ir.baios.toolbox.rooms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TwoRoomsTest {
    private class FakeKeyValueStore : RoomKeyValueStore {
        private val strings = mutableMapOf<String, String>()
        private val ints = mutableMapOf<String, Int>()
        override fun getString(key: String): String? = strings[key]
        override fun putString(key: String, value: String) { strings[key] = value }
        override fun getInt(key: String, default: Int): Int = ints[key] ?: default
        override fun putInt(key: String, value: Int) { ints[key] = value }
        override fun remove(key: String) { strings.remove(key) }
    }

    @Test
    fun exactPersianLabelsAndSeparateStorageNamesAreDefined() {
        assertEquals("دستیار زندگی هوشمند", ROOM_LIFE_HEADER_TITLE)
        assertEquals("زندگی هوشمند", AppRoom.LIFE.titleFa)
        assertEquals("کسب‌وکار هوشمند", AppRoom.BUSINESS.titleFa)
        assertEquals("شما به بخش کسب‌وکار هوشمند وارد شدید", ROOM_BUSINESS_ENTRY_MESSAGE)
        assertEquals("دیگر نمایش نده", ROOM_DONT_SHOW_AGAIN_LABEL)
        assertNotEquals(AppRoom.LIFE.storageName, AppRoom.BUSINESS.storageName)
    }

    @Test
    fun businessRoomStartsHiddenAndCannotBeEnteredBeforeActivation() {
        val initial = RoomState()
        assertEquals(AppRoom.LIFE, initial.activeRoom)
        assertFalse(initial.businessActivated)
        assertFalse(initial.hideBusinessEntryNotice)

        val (refusedState, showNotice) = AppRoomOps.switchTo(initial, AppRoom.BUSINESS)
        assertEquals(AppRoom.LIFE, refusedState.activeRoom)
        assertFalse(showNotice)
    }

    @Test
    fun activationEnablesSwitchingAndEntryNoticeRespectsDontShowAgain() {
        val activated = AppRoomOps.activateBusiness(RoomState())
        assertTrue(activated.businessActivated)

        // First entry shows notice
        val (inBusiness1, showNotice1) = AppRoomOps.switchTo(activated, AppRoom.BUSINESS)
        assertEquals(AppRoom.BUSINESS, inBusiness1.activeRoom)
        assertTrue(showNotice1)

        // Dismissing without checking "دیگر نمایش نده" keeps showing it next time
        val ackOnce = AppRoomOps.acknowledgeBusinessNotice(inBusiness1, dontShowAgain = false)
        assertFalse(ackOnce.hideBusinessEntryNotice)
        val (backToLife, showNoticeLife) = AppRoomOps.switchTo(ackOnce, AppRoom.LIFE)
        assertEquals(AppRoom.LIFE, backToLife.activeRoom)
        assertFalse(showNoticeLife)
        val (inBusiness2, showNotice2) = AppRoomOps.switchTo(backToLife, AppRoom.BUSINESS)
        assertTrue(showNotice2)

        // Dismissing WITH "دیگر نمایش نده" suppresses notice on future entries
        val ackForever = AppRoomOps.acknowledgeBusinessNotice(inBusiness2, dontShowAgain = true)
        assertTrue(ackForever.hideBusinessEntryNotice)
        val (backToLife2, _) = AppRoomOps.switchTo(ackForever, AppRoom.LIFE)
        val (inBusiness3, showNotice3) = AppRoomOps.switchTo(backToLife2, AppRoom.BUSINESS)
        assertEquals(AppRoom.BUSINESS, inBusiness3.activeRoom)
        assertFalse(showNotice3)
    }

    @Test
    fun activationAndDontShowAgainKeepBusinessActive() {
        // Regression (rosa, 2026-12-30): after «فعال‌سازی و ورود» and ticking
        // «دیگر نمایش نده», business must stay the active room and the entry
        // notice must not be offered again on the next switch.
        val activated = AppRoomOps.activateBusiness(RoomState())
        val (entered, showNotice) = AppRoomOps.switchTo(activated, AppRoom.BUSINESS)
        assertTrue(showNotice)
        val acknowledged = AppRoomOps.acknowledgeBusinessNotice(entered, dontShowAgain = true)
        assertTrue(acknowledged.businessActivated)
        assertEquals(AppRoom.BUSINESS, acknowledged.activeRoom)
        assertTrue(acknowledged.hideBusinessEntryNotice)

        val (backToLife, _) = AppRoomOps.switchTo(acknowledged, AppRoom.LIFE)
        val (reentered, showAgain) = AppRoomOps.switchTo(backToLife, AppRoom.BUSINESS)
        assertEquals(AppRoom.BUSINESS, reentered.activeRoom)
        assertFalse(showAgain)
    }

    @Test
    fun roomDataStoreStrictlySeparatesLifeAndBusinessData() {
        val stores = AppRoom.entries.associateWith { FakeKeyValueStore() }
        val dataStore = RoomDataStore { room -> stores.getValue(room) }

        assertNull(dataStore.addEntry(AppRoom.LIFE, "   "))

        val lifeItem = dataStore.addEntry(AppRoom.LIFE, "خرید میوه")
        val bizItem = dataStore.addEntry(AppRoom.BUSINESS, "سفارش عمده")
        assertNotNull(lifeItem)
        assertNotNull(bizItem)
        assertEquals("زندگی هوشمند", lifeItem!!.roomLabel)
        assertEquals("کسب‌وکار هوشمند", bizItem!!.roomLabel)

        val lifeList = dataStore.entries(AppRoom.LIFE)
        val bizList = dataStore.entries(AppRoom.BUSINESS)
        assertEquals(listOf("خرید میوه"), lifeList.map { it.text })
        assertEquals(listOf("سفارش عمده"), bizList.map { it.text })
        assertTrue(lifeList.all { it.room == AppRoom.LIFE })
        assertTrue(bizList.all { it.room == AppRoom.BUSINESS })

        // Clearing one room must never affect the other room
        dataStore.clear(AppRoom.LIFE)
        assertTrue(dataStore.entries(AppRoom.LIFE).isEmpty())
        assertEquals(listOf("سفارش عمده"), dataStore.entries(AppRoom.BUSINESS).map { it.text })
    }

    @Test
    fun decodeEntriesRejectsRecordsTaggedForDifferentRoom() {
        val mixedRaw = buildString {
            appendLine("life-1|life|یادداشت شخصی")
            appendLine("business-1|business|یادداشت کاری")
        }
        val onlyLife = AppRoomOps.decodeEntries(mixedRaw, AppRoom.LIFE)
        val onlyBiz = AppRoomOps.decodeEntries(mixedRaw, AppRoom.BUSINESS)

        assertEquals(listOf("یادداشت شخصی"), onlyLife.map { it.text })
        assertEquals(listOf("یادداشت کاری"), onlyBiz.map { it.text })
    }

    @Test
    fun encodeDecodePreservesSpecialCharacters() {
        val (_, created) = AppRoomOps.addEntry(emptyList(), AppRoom.BUSINESS, "قرار | ساعت ۱۰ \\ صبح", 1)
        assertNotNull(created)
        val encoded = AppRoomOps.encodeEntries(listOf(created!!), AppRoom.BUSINESS)
        val decoded = AppRoomOps.decodeEntries(encoded, AppRoom.BUSINESS)
        assertEquals(1, decoded.size)
        assertEquals(created.text, decoded[0].text)
        assertEquals(AppRoom.BUSINESS, decoded[0].room)
    }
}
