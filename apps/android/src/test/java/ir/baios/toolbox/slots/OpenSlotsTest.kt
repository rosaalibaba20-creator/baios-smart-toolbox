package ir.baios.toolbox.slots

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenSlotsTest {
    @Test
    fun allDemoSlotsHaveTimeWindowTermsSeatsAndDemoLabel() {
        assertTrue(OpenSlotsDemoCatalog.slots.isNotEmpty())
        OpenSlotsDemoCatalog.slots.forEach { slot ->
            assertTrue("Slot ${slot.id} must be demo", slot.isDemo)
            assertTrue("Slot ${slot.id} must have open seats", slot.openSeats > 0)
            assertTrue("Slot ${slot.id} must have timeWindow", slot.timeWindow.isNotBlank())
            assertTrue("Slot ${slot.id} timeWindow must mention نمایشی", slot.timeWindow.contains(SLOTS_DEMO_LABEL))
            assertTrue("Slot ${slot.id} must have clear terms", slot.terms.isNotBlank())
            assertTrue("Slot ${slot.id} distanceLabel must mention نمایشی", slot.distanceLabel.contains(SLOTS_DEMO_LABEL))
        }
    }

    @Test
    fun filterReturnsSlotsOnlyForEnabledModulesAndSelectedInterests() {
        val all = OpenSlotsDemoCatalog.slots

        assertTrue(OpenSlotsOps.filterSlots(all, emptySet(), OpenSlotsDemoCatalog.defaultInterests).isEmpty())
        assertTrue(OpenSlotsOps.filterSlots(all, setOf("shop_discounts"), emptySet()).isEmpty())

        val onlyBakery = OpenSlotsOps.filterSlots(
            allSlots = all,
            enabledModuleIds = setOf("shop_discounts"),
            selectedInterests = setOf("نان و خواربار")
        )
        assertEquals(1, onlyBakery.size)
        assertEquals("slot-bakery-1", onlyBakery.first().id)

        val groupBuyingDisabled = OpenSlotsOps.filterSlots(
            allSlots = all,
            enabledModuleIds = setOf("shop_discounts"),
            selectedInterests = setOf("کتاب و نوشت‌افزار")
        )
        assertTrue(groupBuyingDisabled.isEmpty())

        val groupBuyingEnabled = OpenSlotsOps.filterSlots(
            allSlots = all,
            enabledModuleIds = setOf("group_buying"),
            selectedInterests = setOf("کتاب و نوشت‌افزار")
        )
        assertEquals(1, groupBuyingEnabled.size)
        assertEquals("slot-books-1", groupBuyingEnabled.first().id)
    }

    @Test
    fun interestToggleAndWeekPrefsParserWorkCleanly() {
        val toggled = OpenSlotsOps.toggleInterest(setOf("نان و خواربار"), "کافه و نوشیدنی")
        assertEquals(setOf("نان و خواربار", "کافه و نوشیدنی"), toggled)
        val removed = OpenSlotsOps.toggleInterest(toggled, "نان و خواربار")
        assertEquals(setOf("کافه و نوشیدنی"), removed)

        val parsed = OpenSlotsOps.parseInterestLabelsFromWeekPrefs("i1\u001Fنان و خواربار\u001Ei2\u001Fکافه و نوشیدنی")
        assertEquals(setOf("نان و خواربار", "کافه و نوشیدنی"), parsed)
    }
}
