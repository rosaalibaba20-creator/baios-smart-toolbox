package ir.baios.toolbox.profile

import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryProfileStore : RoomKeyValueStore {
    private val map = mutableMapOf<String, String>()
    private val ints = mutableMapOf<String, Int>()
    override fun getString(key: String): String? = map[key]
    override fun putString(key: String, value: String) { map[key] = value }
    override fun getInt(key: String, default: Int): Int = ints[key] ?: default
    override fun putInt(key: String, value: Int) { ints[key] = value }
    override fun remove(key: String) { map.remove(key); ints.remove(key) }
}

class LocalProfileModelTest {
    @Test fun savesAndIsolatesPersonalAndBusinessProfiles() {
        val stores = mapOf(AppRoom.LIFE to InMemoryProfileStore(), AppRoom.BUSINESS to InMemoryProfileStore())
        val store = LocalProfileStore { stores.getValue(it) }

        store.save(LocalProfileOps.build(AppRoom.LIFE, "علی", "تهران", "یادداشت شخصی"))
        store.save(LocalProfileOps.build(AppRoom.BUSINESS, "فروشگاه نمونه", "اصفهان", "یادداشت کاری"))

        val life = store.load(AppRoom.LIFE)
        val business = store.load(AppRoom.BUSINESS)

        assertEquals("علی", life.displayName)
        assertEquals("تهران", life.cityOrArea)
        assertTrue(life.isDemo)
        assertEquals("فروشگاه نمونه", business.displayName)
        assertEquals("اصفهان", business.cityOrArea)
        assertTrue(business.isDemo)
    }

    @Test fun sanitizesLengthAndDelimitersAndDiscardsCrossRoomOrCorrupt() {
        val longName = "ا".repeat(120)
        val built = LocalProfileOps.build(AppRoom.LIFE, "  $longName  ", "تهران|شمال\nغربی", "توضیح")
        assertEquals(LocalProfileOps.MAX_NAME_LENGTH, built.displayName.length)
        assertFalse(built.cityOrArea.contains('\n'))

        val encoded = LocalProfileOps.encode(built)
        assertEquals(built, LocalProfileOps.decode(encoded, AppRoom.LIFE))
        assertEquals(LocalProfile(AppRoom.BUSINESS), LocalProfileOps.decode(encoded, AppRoom.BUSINESS))
        assertEquals(LocalProfile(AppRoom.LIFE), LocalProfileOps.decode("bad|payload", AppRoom.LIFE))
    }

    @Test fun clearAffectsOnlySelectedRoom() {
        val stores = mapOf(AppRoom.LIFE to InMemoryProfileStore(), AppRoom.BUSINESS to InMemoryProfileStore())
        val store = LocalProfileStore { stores.getValue(it) }

        store.save(LocalProfileOps.build(AppRoom.LIFE, "سارا", "شیراز", ""))
        store.save(LocalProfileOps.build(AppRoom.BUSINESS, "کارگاه", "تبریز", ""))
        store.clear(AppRoom.LIFE)

        assertFalse(store.load(AppRoom.LIFE).hasContent)
        assertTrue(store.load(AppRoom.BUSINESS).hasContent)
    }

    @Test fun honestStatusLabelsArePreserved() {
        assertEquals("نمایشی و محلی", LocalProfileOps.HONEST_STATUS_FA)
        assertEquals("به‌زودی", LocalProfileOps.AUTH_STATUS_FA)
    }
}
