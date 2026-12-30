package ir.baios.toolbox.shortcuts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeShortcutsModelTest {

    @Test
    fun default_shortcuts_are_valid() {
        val defaults = HomeShortcutsModel.DEFAULT_SHORTCUT_IDS
        assertTrue("Default shortcuts should not be empty", defaults.isNotEmpty())
        assertTrue("Default shortcuts should not exceed max", defaults.size <= HomeShortcutsModel.MAX_SHORTCUTS)
        defaults.forEach { id ->
            assertTrue("Default id '$id' must be in VALID_IDS", id in HomeShortcutsModel.VALID_IDS)
            assertNotNull("Default id '$id' must have shortcut metadata", HomeShortcutsModel.getShortcutById(id))
        }
    }

    @Test
    fun all_capabilities_have_valid_fields() {
        val all = HomeShortcutsModel.ALL_CAPABILITIES
        assertTrue("Capabilities list must not be empty", all.isNotEmpty())
        all.forEach { item ->
            assertTrue("Item id '${item.id}' cannot be blank", item.id.isNotBlank())
            assertTrue("Item title '${item.title}' cannot be blank", item.title.isNotBlank())
            assertTrue("Item emoji '${item.emoji}' cannot be blank", item.emoji.isNotBlank())
            assertTrue("Item action '${item.action}' cannot be blank", item.action.isNotBlank())
        }
        val uniqueIds = all.map { it.id }.toSet()
        assertEquals("All capability IDs must be unique", all.size, uniqueIds.size)
    }

    @Test
    fun sanitize_filters_unknown_and_deduplicates() {
        val raw = listOf("plan_day", "unknown_123", "plan_day", "smart_reminder", "  finance  ", "")
        val clean = HomeShortcutsModel.sanitize(raw)
        assertEquals(listOf("plan_day", "smart_reminder", "finance"), clean)
    }

    @Test
    fun sanitize_caps_at_max_limit() {
        val longList = HomeShortcutsModel.ALL_CAPABILITIES.map { it.id }
        val clean = HomeShortcutsModel.sanitize(longList)
        assertEquals(HomeShortcutsModel.MAX_SHORTCUTS, clean.size)
    }

    @Test
    fun add_shortcut_adds_when_valid_and_not_full() {
        val initial = listOf("plan_day")
        val next = HomeShortcutsModel.add(initial, "finance")
        assertEquals(listOf("plan_day", "finance"), next)
    }

    @Test
    fun add_shortcut_ignores_duplicates_and_invalid() {
        val initial = listOf("plan_day", "finance")
        val duplicate = HomeShortcutsModel.add(initial, "plan_day")
        assertEquals(initial, duplicate)

        val invalid = HomeShortcutsModel.add(initial, "non_existent_capability")
        assertEquals(initial, invalid)
    }

    @Test
    fun add_shortcut_respects_max_capacity() {
        val fullList = HomeShortcutsModel.ALL_CAPABILITIES.take(HomeShortcutsModel.MAX_SHORTCUTS).map { it.id }
        val remaining = HomeShortcutsModel.ALL_CAPABILITIES.drop(HomeShortcutsModel.MAX_SHORTCUTS).first()
        val attempted = HomeShortcutsModel.add(fullList, remaining.id)
        assertEquals(fullList, attempted)
    }

    @Test
    fun remove_shortcut_removes_existing_and_ignores_missing() {
        val initial = listOf("plan_day", "finance", "smart_reminder")
        val afterRemove = HomeShortcutsModel.remove(initial, "finance")
        assertEquals(listOf("plan_day", "smart_reminder"), afterRemove)

        val afterMissing = HomeShortcutsModel.remove(afterRemove, "not_present")
        assertEquals(afterRemove, afterMissing)
    }

    @Test
    fun toggle_shortcut_adds_and_removes() {
        val initial = listOf("plan_day")
        val afterAdd = HomeShortcutsModel.toggle(initial, "finance")
        assertEquals(listOf("plan_day", "finance"), afterAdd)

        val afterRemove = HomeShortcutsModel.toggle(afterAdd, "plan_day")
        assertEquals(listOf("finance"), afterRemove)
    }

    @Test
    fun get_shortcut_by_id_returns_correct_instance() {
        val item = HomeShortcutsModel.getShortcutById("plan_day")
        assertNotNull(item)
        assertEquals("امروزم را بچین", item?.title)
        assertEquals("🌅", item?.emoji)

        val missing = HomeShortcutsModel.getShortcutById("non_existent")
        assertNull(missing)
    }
}
