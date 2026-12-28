package ir.baios.toolbox.modules

import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleDepthTest {
    @Test fun coversAllEightRequestedModulesHonestly() {
        val ids = ModuleDepthCatalog.entries.map { it.id }
        assertEquals(8, ids.size)
        assertEquals(8, ids.toSet().size)
        assertEquals(
            listOf(
                "habits",
                "health-lifestyle",
                "smart-shopping",
                "opportunity-radar",
                "personal-learning",
                "persian-talk",
                "personalize",
                "notifications"
            ),
            ids
        )
        assertTrue(ModuleDepthCatalog.entries.all { it.routeLabelFa.isNotBlank() && it.honestNoteFa.isNotBlank() })
        assertTrue(
            ModuleDepthCatalog.entries
                .filter { it.status == ModuleDepthStatus.BUILT || it.status == ModuleDepthStatus.PARTIAL }
                .all { it.route != null }
        )
        assertTrue(
            ModuleDepthCatalog.entries
                .filter { it.status == ModuleDepthStatus.SOON }
                .all { it.route == null && it.routeLabelFa.contains("به‌زودی") }
        )
        val (built, partial, soon) = ModuleDepthCatalog.counts()
        assertEquals(8, built + partial + soon)
        assertEquals(1, built)
        assertEquals(6, partial)
        assertEquals(1, soon)
    }

    @Test fun doesNotBreakConsentDefaultsOrSixBoardSections() {
        assertEquals(6, ModuleCatalog.modules.size)
        assertTrue(ModuleSelection.decode(null).isEmpty())
    }

    @Test fun roomScopeAppliesOnlyToRoomSeparatedRoutes() {
        val notif = ModuleDepthCatalog.byId("notifications")!!
        assertTrue(notif.supportsRoomScope)
        assertTrue(ModuleDepthCatalog.roomScopeLabelFa(notif, AppRoom.LIFE).contains(AppRoom.LIFE.titleFa))
        assertTrue(ModuleDepthCatalog.roomScopeLabelFa(notif, AppRoom.BUSINESS).contains(AppRoom.BUSINESS.titleFa))
    }

    @Test fun voiceMatcherResolvesEveryModuleAlias() {
        assertEquals("habits", ModuleDepthCatalog.matchVoice("عادت‌سازی")?.id)
        assertEquals("health-lifestyle", ModuleDepthCatalog.matchVoice("سلامت و سبک زندگی")?.id)
        assertEquals("smart-shopping", ModuleDepthCatalog.matchVoice("خرید هوشمند")?.id)
        assertEquals("opportunity-radar", ModuleDepthCatalog.matchVoice("رادار فرصت‌ها")?.id)
        assertEquals("personal-learning", ModuleDepthCatalog.matchVoice("آموزش شخصی")?.id)
        assertEquals("persian-talk", ModuleDepthCatalog.matchVoice("مکالمه فارسی")?.id)
        assertEquals("personalize", ModuleDepthCatalog.matchVoice("شخصی‌سازی")?.id)
        assertEquals("notifications", ModuleDepthCatalog.matchVoice("اعلان‌ها")?.id)
        assertNotNull(ModuleDepthCatalog.matchVoice("رادار فرصت"))
        assertNull(ModuleDepthCatalog.matchVoice("عبارت نامرتبط"))
    }
}
