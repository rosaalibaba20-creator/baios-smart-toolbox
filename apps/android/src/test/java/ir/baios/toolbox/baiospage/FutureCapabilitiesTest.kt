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
        assertEquals(setOf("smart-qr-loyalty", "business-search"), finalized)
        assertEquals(capabilityPassports().size, future.size + finalized.size)
    }

    @Test fun personalAndBusinessSeparationCoversEveryCapabilityOnce() {
        val passports = capabilityPassports()
        val personal = passports.filter { it.audience == CapabilityAudience.PERSONAL }
        val business = passports.filter { it.audience == CapabilityAudience.BUSINESS }
        assertEquals(passports.size, personal.size + business.size)
        assertTrue(personal.map { it.item.id }.intersect(business.map { it.item.id }.toSet()).isEmpty())
        assertEquals(17, business.size)
        assertTrue(business.all { it.audienceFa == "کسب‌وکار" })
        assertTrue(personal.all { it.audienceFa == "شخصی" })
        assertTrue(business.any { it.item.id == "smart-storefront" })
        assertTrue(personal.any { it.item.id == "business-search" })
    }

    @Test fun fiveConnectionChainsExist() {
        assertEquals(5, capabilityChainsFa.size)
        assertTrue(capabilityChainsFa.all { it.contains("←") })
    }

    @Test fun updatedPassportsDoNotRepeatStaleClaims() {
        val items = baiosCatalog().flatMap { it.items }.associateBy { it.id }
        val calendar = items.getValue("jalali-calendar")
        assertEquals(BaiosStatus.PARTIAL, calendar.status)
        assertTrue(calendar.routeFa.contains("قرمز و پررنگ"))
        assertTrue(!calendar.routeFa.contains("در اصلاح جداگانه برمی‌گردد"))
        val employees = items.getValue("digital-employees")
        assertEquals(BaiosStatus.PARTIAL, employees.status)
        assertTrue(employees.routeFa.contains("Backend B2"))
        assertTrue(employees.routeFa.contains("تطبیق رسید"))
        assertTrue(!employees.routeFa.contains("استخدام و اجرای واقعی فعال نیست"))
    }
}
