package ir.baios.toolbox.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutAppModelTest {
    @Test fun buildsAppNameVersionAndSummaryCleanly() {
        val info = AboutAppCatalog.build(appName = "جعبه‌ابزار بایوس", versionName = "0.10.42")
        assertEquals("جعبه‌ابزار بایوس", info.appNameFa)
        assertEquals("نسخه 0.10.42", info.versionLabelFa)
        assertTrue(info.summaryFa.isNotBlank())
        assertTrue(info.footerFa.isNotBlank())
    }

    @Test fun fallsBackSafelyWhenNameOrVersionMissing() {
        val info = AboutAppCatalog.build(appName = "   ", versionName = null)
        assertEquals(AboutAppCatalog.DEFAULT_APP_NAME_FA, info.appNameFa)
        assertEquals("نسخه نامشخص", info.versionLabelFa)
    }

    @Test fun exposesClearLocalDemoNoSendAndSoonBoundaries() {
        val info = AboutAppCatalog.build(versionName = "0.10.1")
        val badges = info.boundaries.map { it.badgeFa }.toSet()
        assertEquals(setOf("محلی", "نمایشی", "بدون ارسال", "به‌زودی"), badges)
        assertTrue(info.boundaries.all { it.titleFa.isNotBlank() && it.detailFa.isNotBlank() })
    }
}
