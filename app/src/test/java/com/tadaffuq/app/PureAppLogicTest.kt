package com.tadaffuq.app

import com.tadaffuq.app.core.Fmt
import com.tadaffuq.app.core.Search
import com.tadaffuq.app.core.formatLatin
import com.tadaffuq.app.download.DeviceState
import com.tadaffuq.app.download.ErrorCodes
import com.tadaffuq.app.download.Hold
import com.tadaffuq.app.download.Policy
import com.tadaffuq.data.NetKind
import com.tadaffuq.data.Settings
import com.tadaffuq.engine.DownloadError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class PureAppLogicTest {
    private val wifi = DeviceState(connected = true, net = NetKind.WIFI, batteryPercent = 80)
    private val cell = DeviceState(connected = true, net = NetKind.CELLULAR, metered = true, batteryPercent = 80)

    @Test fun holds() {
        assertNull(Policy.hold(Settings(), wifi, 0, 0))
        assertEquals(Hold.NO_NETWORK, Policy.hold(Settings(), DeviceState(connected = false), 0, 0))
        assertEquals(Hold.WIFI_ONLY, Policy.hold(Settings(wifiOnly = true), cell, 0, 0))
        assertNull(Policy.hold(Settings(wifiOnly = true), wifi, 0, 0))
        assertEquals(Hold.LOW_BATTERY, Policy.hold(Settings(), wifi.copy(batteryPercent = 10), 0, 0))
        assertNull(Policy.hold(Settings(), wifi.copy(batteryPercent = 10, charging = true), 0, 0))
        assertEquals(Hold.NOT_CHARGING, Policy.hold(Settings(onlyWhileCharging = true), wifi, 0, 0))
        assertEquals(Hold.TOO_HOT, Policy.hold(Settings(), wifi.copy(thermal = 4), 0, 0))
        assertEquals(Hold.DAILY_LIMIT, Policy.hold(Settings(dailyLimitBytes = 100), cell, 100, 100))
        assertNull("limits are for mobile data only", Policy.hold(Settings(dailyLimitBytes = 100), wifi, 100, 100))
        assertEquals(Hold.WIFI_ONLY, Policy.hold(Settings(), cell, 0, 0, taskWifiOnly = true))
    }

    @Test fun timeWindowAndStorageFloor() {
        val night = Settings(windowEnabled = true, windowStart = 23, windowEnd = 7)
        assertNull(Policy.hold(night, wifi, 0, 0, hourNow = 2))
        assertNull(Policy.hold(night, wifi, 0, 0, hourNow = 23))
        assertEquals(Hold.OUTSIDE_WINDOW, Policy.hold(night, wifi, 0, 0, hourNow = 12))
        assertEquals(Hold.OUTSIDE_WINDOW, Policy.hold(night, wifi, 0, 0, hourNow = 7))
        assertEquals(Hold.LOW_STORAGE, Policy.hold(Settings(minFreeMb = 500), wifi.copy(freeBytes = 100L * 1024 * 1024), 0, 0, hourNow = 12))
        assertNull(Policy.hold(Settings(minFreeMb = 500), wifi.copy(freeBytes = -1), 0, 0, hourNow = 12))
    }

    @Test fun mobileProfileAppliesOnlyOnCellular() {
        val s = Settings(maxConnections = 16, maxParallel = 4, globalLimitBps = 0, separateMobile = true, mobileMaxConnections = 2, mobileParallel = 1, mobileLimitBps = 100_000)
        assertEquals(16, s.forNetwork(false).maxConnections)
        val m = s.forNetwork(true)
        assertEquals(2, m.maxConnections); assertEquals(1, m.maxParallel); assertEquals(100_000L, m.globalLimitBps)
        assertEquals(16, s.copy(separateMobile = false).forNetwork(true).maxConnections)
    }

    @Test fun thermalCapsConnections() {
        assertEquals(8, Policy.connectionCap(wifi, 8))
        assertEquals(2, Policy.connectionCap(wifi.copy(thermal = 2), 8))
    }

    @Test fun arabicNumbersAreLatinAndIsolated() {
        Locale.setDefault(Locale.forLanguageTag("ar"))
        val s = formatLatin("محدد: %1\$d من %2\$s", arrayOf(12, "x"))
        assertTrue(s.contains("⁦12⁩"))
        assertFalse(s.any { it in '٠'..'٩' })
        assertTrue(Fmt.bytes(1536, true).contains("1.5"))
        assertEquals(12.5, Fmt.parseNumber("١٢٫٥")!!, 0.0)
        Locale.setDefault(Locale.US)
    }

    @Test fun arabicSearchNormalization() {
        assertTrue(Search.matches("أداة إدارة الملفات.zip", "اداه"))
        assertTrue(Search.matches("مستشفى", "مستشفي"))
        assertTrue(Search.matches("Report.PDF", "report"))
    }

    @Test fun techLogRedactsSecrets() {
        val s = com.tadaffuq.app.core.TechLog.sanitize("GET https://user:pw@cdn.x/f.bin?X-Amz-Signature=abc&token=1 Authorization: Bearer eyJabc.def cookie=sess hf_abcdefghijk1234")
        assertFalse(s.contains("pw@")); assertFalse(s.contains("Signature")); assertFalse(s.contains("eyJabc")); assertFalse(s.contains("sess")); assertFalse(s.contains("hf_abcdefghijk"))
        assertTrue(s.contains("https://***@cdn.x/f.bin?…"))
    }

    @Test fun errorCodesRoundTrip() {
        listOf(DownloadError.NotFound, DownloadError.ChangedOnServer, DownloadError.LinkExpired(403), DownloadError.Http(503)).forEach {
            assertEquals(it, ErrorCodes.toError(ErrorCodes.of(it)))
        }
    }

    /** P0-10: في الروابط المتعددة تُطبَّق الكوكيز وReferer على مضيفها فقط. */
    @Test fun sessionSecretsScopedToHost() {
        val o = "https://site.example/a.zip"
        assertTrue(com.tadaffuq.app.ui.add.SessionScope.applies(o, "https://cdn.other/b.zip", 1))
        assertTrue(com.tadaffuq.app.ui.add.SessionScope.applies(o, "https://SITE.example:443/c.zip", 3))
        assertFalse(com.tadaffuq.app.ui.add.SessionScope.applies(o, "https://cdn.other/b.zip", 3))
        assertFalse(com.tadaffuq.app.ui.add.SessionScope.applies(o, "http://site.example/b.zip", 3)) // منفذ/بروتوكول آخر
    }

    /** P1: خلايا CSV لا تُنفَّذ صيغاً في برامج الجداول. */
    @Test fun csvCellsAreSafe() {
        assertEquals("\"'=HYPERLINK(1)\"", com.tadaffuq.app.core.Csv.cell("=HYPERLINK(1)"))
        assertEquals("\"'+1\"", com.tadaffuq.app.core.Csv.cell("+1"))
        assertEquals("\"'@x\"", com.tadaffuq.app.core.Csv.cell("@x"))
        assertEquals("\"a \"\"b\"\".zip\"", com.tadaffuq.app.core.Csv.cell("a \"b\".zip"))
        assertEquals("\"ملف.zip\"", com.tadaffuq.app.core.Csv.cell("ملف.zip"))
    }

    @Test fun browserPageFilesKeepsDirectFilesOnly() {
        val raw = """[["https://a.org/x.zip?t=1","X"],["https://a.org/v.MP4#p",""],["https://a.org/page.html","p"],["blob:https://a.org/v.mp4","b"],["javascript:a.zip","j"]]"""
        // evaluateJavascript يعيد النص سلسلة JSON مغلّفة
        val quoted = org.json.JSONObject.quote(raw)
        assertEquals(listOf("https://a.org/x.zip?t=1", "https://a.org/v.MP4#p"), com.tadaffuq.app.ui.browser.BrowserTabs.parseFiles(quoted).map { it.first })
        assertTrue(com.tadaffuq.app.ui.browser.BrowserTabs.parseFiles("null").isEmpty())
        assertTrue(com.tadaffuq.app.ui.browser.BrowserTabs.parseFiles(null).isEmpty())
    }
}
