package com.tadaffuq.app

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.tadaffuq.app.ui.appTabs
import com.tadaffuq.app.ui.components.FloatingBar
import com.tadaffuq.app.ui.components.ground
import com.tadaffuq.app.ui.theme.TadaffuqTheme
import com.tadaffuq.app.ui.video.Look
import com.tadaffuq.app.ui.video.LookContent
import com.tadaffuq.app.ui.video.Update
import com.tadaffuq.app.ui.video.VideoActions
import com.tadaffuq.app.ui.video.VideoContent
import com.tadaffuq.app.ui.video.VideoList
import com.tadaffuq.app.ui.video.VideoSection
import com.tadaffuq.app.ui.video.VideoSettingsContent
import com.tadaffuq.app.ui.video.parseTime
import com.tadaffuq.data.ThemeMode
import com.tadaffuq.video.Choice
import com.tadaffuq.video.EngineState
import com.tadaffuq.video.Info
import com.tadaffuq.video.Job
import com.tadaffuq.video.Problem
import com.tadaffuq.video.SubTrack
import com.tadaffuq.video.VideoSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** شاشات قسم الفيديو ببيانات اختبار (نسخة GitHub وحدها)، وتوجيه الروابط إليه. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class VideoScreensTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shoot(name: String, ar: Boolean, dark: Boolean, content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers(if (ar) "+ar" else "+en")
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag(if (ar) "ar" else "en"))
        rule.setContent { TadaffuqTheme(if (dark) ThemeMode.DARK else ThemeMode.LIGHT) { Box(Modifier.fillMaxSize().ground()) { content() } } }
        rule.waitForIdle()
        val dir = System.getenv("TADAFFUQ_SHOTS") ?: return
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(android.graphics.Canvas(bmp)) }
        File(dir).mkdirs()
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun job(id: String, title: String, kind: String, state: String, c: Choice = Choice(audio = kind == "audio")) =
        Job(id = id, url = "https://www.youtube.com/watch?v=$id", title = title, kind = kind, args = emptyList(), site = if (kind == "image") "tiktok" else "youtube", choice = c.toJson().toString(), state = state)

    private val list = VideoList(listOf(
        job("a", "جولة في دمشق القديمة صباحاً: الأسواق والحارات", "video", "running", Choice(height = 1080)).copy(pct = 41f, speed = 2_600_000, downloaded = 38_000_000, total = 92_000_000, eta = 21),
        job("b", "درس الكوتلن الأول", "audio", "queued"),
        job("c", "وصفة الكبة", "video", "paused", Choice(height = 720)).copy(pct = 63f),
        job("d", "مقطع خاص", "video", "failed").copy(error = "ERROR: Sign in to confirm your age"),
        job("e", "نشيد الصباح", "audio", "done").copy(path = "Download/تدفق/يوتيوب/نشيد الصباح.mp3", finishedAt = 2),
        job("f", "غروب على البحر", "video", "done").copy(path = "Download/تدفق/يوتيوب/غروب.mp4", finishedAt = 1),
    ))

    @Composable private fun Screen(tab: Int) = Scaffold(containerColor = Color.Transparent, bottomBar = { FloatingBar(appTabs(), "video") {} }) { VideoContent(list, VideoActions(), it, tab) }

    @Test fun queue_light() = shoot("video_queue_light", true, false) { Screen(0) }
    @Test fun queue_dark() = shoot("video_queue_dark", true, true) { Screen(0) }
    @Test fun done_light() = shoot("video_done_light", true, false) { Screen(1) }
    @Test fun queue_en() = shoot("video_queue_en", false, false) { Screen(0) }

    private val url = "https://www.youtube.com/watch?v=a"
    @Composable private fun Sheet(l: Look) = Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) { LookContent(l, VideoSettings(height = 1080), {}, {}, { _, _, _ -> }, { _, _, _ -> }, { _, _, _ -> }) }

    @Test fun sheet_single() = shoot("video_sheet", true, false) {
        Sheet(Look.Ready(url, Info.Single("جولة في دمشق القديمة صباحاً", "قناة الشام", 754, null, url, listOf(1080, 720, 480, 360, 240, 144), listOf(SubTrack("ar", false), SubTrack("en", true)))))
    }
    @Test fun sheet_playlist() = shoot("video_playlist", true, true) {
        Sheet(Look.Ready(url, Info.Playlist("دورة كوتلن", List(6) { Info.Entry("الدرس ${it + 1}", "$url$it", 600L + it * 61, it != 3) })))
    }
    @Test fun sheet_failed() = shoot("video_failed", true, false) { Sheet(Look.Failed(url, Problem.LOGIN, "Sign in")) }

    @Test fun settings_light() = shoot("video_settings_light", true, false) { Settings() }
    @Composable private fun Settings() = VideoSettingsContent(VideoSettings(), EngineState("2026.12.20", 1_798_000_000_000, true), Update.LATEST, false, {}, {}, {}, {}, PaddingValues()) {}

    @Test fun trimTimes() {
        assertEquals(90.0, parseTime("1:30")!!, 0.0)
        assertEquals(3661.0, parseTime("١:٠١:٠١")!!, 0.0)
        assertNull(parseTime("abc"))
        assertNull(parseTime("1:2:3:4"))
    }

    /** المقاطع إلى قسم الفيديو، والملفات المباشرة والصفحات الرئيسية لا. */
    @Test fun linksGoToTheirSection() {
        assertTrue(VideoSection.handles("https://youtu.be/abc"))
        assertTrue(VideoSection.handles("https://www.tiktok.com/@a/video/123"))
        assertFalse(VideoSection.handles("https://m.youtube.com/"))
        assertFalse(VideoSection.handles("https://example.org/files/movie.mp4"))
    }
}
