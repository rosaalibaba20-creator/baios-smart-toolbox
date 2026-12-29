package ir.baios.toolbox.baiospage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FutureCapabilitiesTest {
    @Test fun everyCapabilityHasPassportGroupAndLayer() {
        val passports = capabilityPassports()
        val catalogIds = baiosCatalog().flatMap { it.items }.map { it.id }
        assertEquals(catalogIds.sorted(), passports.map { it.item.id }.sorted())
        assertEquals(catalogIds.size, passports.map { it.item.id }.distinct().size)
        assertTrue(passports.all { it.groupFa in capabilityGroupsFa })
        assertTrue(passports.all { it.nextStepFa.isNotBlank() })
        assertTrue(passports.all { it.promotionCriterionFa.contains("تصویب رزا") })
    }

    @Test fun eightGroupsAndFourLayersCoverAll() {
        val passports = capabilityPassports()
        assertEquals(8, capabilityGroupsFa.size)
        assertEquals(4, CapabilityLayer.entries.size)
        assertEquals(passports.size, capabilityGroupsFa.sumOf { g -> passports.count { it.groupFa == g } })
        assertEquals(passports.size, CapabilityLayer.entries.sumOf { l -> passports.count { it.layer == l } })
    }

    @Test fun futureAndFinalizedNeverOverlap() {
        val future = futureCapabilityPassports().map { it.item.id }.toSet()
        val finalized = finalizedCapabilityPassports().map { it.item.id }.toSet()
        assertTrue(future.intersect(finalized).isEmpty())
        assertEquals(capabilityPassports().size, future.size + finalized.size)
    }

    @Test fun fiveConnectionChainsExist() {
        assertEquals(5, capabilityChainsFa.size)
        assertTrue(capabilityChainsFa.all { it.contains("←") })
    }
}
