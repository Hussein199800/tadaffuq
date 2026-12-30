package com.tadaffuq.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** التقاط ملفات الصفحة (يحتاج org.json الحقيقي من Robolectric). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class BrowserFilesTest {
    @Test fun browserPageFilesKeepsDirectFilesOnly() {
        val raw = """[["https://a.org/x.zip?t=1","X"],["https://a.org/v.MP4#p",""],["https://a.org/page.html","p"],["blob:https://a.org/v.mp4","b"],["javascript:a.zip","j"]]"""
        // evaluateJavascript يعيد النص سلسلة JSON مغلّفة
        val quoted = org.json.JSONObject.quote(raw)
        assertEquals(listOf("https://a.org/x.zip?t=1", "https://a.org/v.MP4#p"), com.tadaffuq.app.ui.browser.BrowserTabs.parseFiles(quoted).map { it.first })
        assertTrue(com.tadaffuq.app.ui.browser.BrowserTabs.parseFiles("null").isEmpty())
        assertTrue(com.tadaffuq.app.ui.browser.BrowserTabs.parseFiles(null).isEmpty())
    }
}
