package ir.baios.toolbox.settings

import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryStore : RoomKeyValueStore {
    private val map = mutableMapOf<String, String>()
    private val ints = mutableMapOf<String, Int>()
    override fun getString(key: String): String? = map[key]
    override fun putString(key: String, value: String) { map[key] = value }
    override fun getInt(key: String, default: Int): Int = ints[key] ?: default
    override fun putInt(key: String, value: Int) { ints[key] = value }
    override fun remove(key: String) { map.remove(key); ints.remove(key) }
}

class AppSettingsModelTest {
    @Test fun roundTripAndRoomIsolation() {
        val stores = mapOf(AppRoom.LIFE to InMemoryStore(), AppRoom.BUSINESS to InMemoryStore())
        val store = RoomSettingsStore { stores.getValue(it) }

        store.save(RoomSettings(AppRoom.LIFE, compactCards = true, showHonestHints = false, hideCompletedInLists = true))
        val life = store.load(AppRoom.LIFE)
        val business = store.load(AppRoom.BUSINESS)

        assertTrue(life.compactCards)
        assertFalse(life.showHonestHints)
        assertTrue(life.hideCompletedInLists)
        assertFalse(business.compactCards)
        assertTrue(business.showHonestHints)
        assertFalse(business.hideCompletedInLists)
    }

    @Test fun rejectsMalformedOrCrossRoomPayload() {
        val lifeEncoded = RoomSettingsOps.encode(
            RoomSettings(AppRoom.LIFE, compactCards = true, showHonestHints = false, hideCompletedInLists = true)
        )
        assertEquals(RoomSettings(AppRoom.BUSINESS), RoomSettingsOps.decode(lifeEncoded, AppRoom.BUSINESS))
        assertEquals(RoomSettings(AppRoom.LIFE), RoomSettingsOps.decode("corrupted|data", AppRoom.LIFE))
        assertEquals(RoomSettings(AppRoom.LIFE), RoomSettingsOps.decode(null, AppRoom.LIFE))
    }

    @Test fun resetAffectsOnlyTargetRoom() {
        val stores = mapOf(AppRoom.LIFE to InMemoryStore(), AppRoom.BUSINESS to InMemoryStore())
        val store = RoomSettingsStore { stores.getValue(it) }
        store.save(RoomSettings(AppRoom.LIFE, compactCards = true))
        store.save(RoomSettings(AppRoom.BUSINESS, compactCards = true))

        store.reset(AppRoom.LIFE)
        assertFalse(store.load(AppRoom.LIFE).compactCards)
        assertTrue(store.load(AppRoom.BUSINESS).compactCards)
    }
}
