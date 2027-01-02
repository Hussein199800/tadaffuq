package com.tadaffuq.app

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.room.Room
import androidx.work.testing.WorkManagerTestInitHelper
import com.tadaffuq.app.download.Conditions
import com.tadaffuq.app.download.DownloadManager
import com.tadaffuq.app.download.Notifier
import com.tadaffuq.app.ui.MainViewModel
import com.tadaffuq.app.ui.downloads.DownloadsScreen
import com.tadaffuq.app.ui.downloads.TaskDetailSheet
import com.tadaffuq.app.ui.files.FilesScreen
import com.tadaffuq.app.ui.home.HomeScreen
import com.tadaffuq.app.ui.more.MoreScreen
import com.tadaffuq.app.ui.more.ReportsScreen
import com.tadaffuq.app.ui.components.ground
import com.tadaffuq.app.ui.theme.TadaffuqTheme
import com.tadaffuq.app.ui.video.VideoActivity
import com.tadaffuq.data.AppDatabase
import com.tadaffuq.data.NetKind
import com.tadaffuq.data.SettingsRepository
import com.tadaffuq.data.TaskEntity
import com.tadaffuq.data.TaskStatus
import com.tadaffuq.data.ThemeMode
import com.tadaffuq.engine.HttpClients
import com.tadaffuq.engine.SegmentState
import com.tadaffuq.engine.Snapshot
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * يرسم الشاشات الحقيقية ببيانات اختبار (في الاختبارات فقط) إلى PNG عند ضبط TADAFFUQ_SHOTS،
 * بالعربية والإنجليزية والفاتح والداكن. وبدونه يبقى اختبار دخان يتأكد أن كل شاشة تُرسم.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var vm: MainViewModel
    private lateinit var db: AppDatabase
    private lateinit var tvm: com.tadaffuq.app.ui.torrent.TorrentViewModel

    @Before fun setUp() {
        val ctx = RuntimeEnvironment.getApplication()
        WorkManagerTestInitHelper.initializeTestWorkManager(ctx)
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        val now = System.currentTimeMillis()
        runBlocking {
            db.tasks().insertAll(
                listOf(
                    TaskEntity(url = "https://releases.example.org/ubuntu-24.04-desktop-amd64.iso", fileName = "ubuntu-24.04-desktop-amd64.iso", dirPath = "/x", status = TaskStatus.RUNNING, totalBytes = 5_900_000_000, downloadedBytes = 2_300_000_000, acceptRanges = true, finalUrl = "https://mirror.example.org/ubuntu.iso", createdAt = now - 1000),
                    TaskEntity(url = "https://huggingface.co/x/model-Q4_K_M.gguf", fileName = "model-Q4_K_M.gguf", dirPath = "/x", status = TaskStatus.QUEUED, totalBytes = 4_100_000_000, createdAt = now - 2000),
                    TaskEntity(url = "https://example.org/تقرير-المشروع-السنوي.pdf", fileName = "تقرير المشروع السنوي ٢٠٢٥.pdf", dirPath = "/x", status = TaskStatus.PAUSED, totalBytes = 48_000_000, downloadedBytes = 12_500_000, createdAt = now - 3000),
                    TaskEntity(url = "https://files.example.net/backup.zip", fileName = "backup.zip", dirPath = "/x", status = TaskStatus.FAILED, errorCode = "EXPIRED_403", totalBytes = 900_000_000, downloadedBytes = 300_000_000, createdAt = now - 4000),
                    TaskEntity(url = "https://github.com/x/releases/app-arm64-v8a.apk", fileName = "app-arm64-v8a.apk", dirPath = "/x", filePath = "/x/app-arm64-v8a.apk", status = TaskStatus.COMPLETED, totalBytes = 31_400_000, downloadedBytes = 31_400_000, completedAt = now - 60_000, hashOk = true, createdAt = now - 5000),
                    TaskEntity(url = "https://example.org/data.7z", fileName = "بيانات الأرشيف.7z", dirPath = "/x", filePath = "/x/a.7z", status = TaskStatus.COMPLETED, totalBytes = 734_000_000, downloadedBytes = 734_000_000, completedAt = now - 3_600_000, createdAt = now - 6000),
                ),
            )
            val today = com.tadaffuq.app.core.Fmt.day(now)
            for (d in 0..6) {
                val day = com.tadaffuq.app.core.Fmt.day(now - d * 86_400_000L)
                db.usage().add(day, NetKind.WIFI, (1_000_000_000L * (7 - d)) / 3)
                db.usage().add(day, NetKind.CELLULAR, 120_000_000L * (d % 3))
            }
            db.usage().add(today, NetKind.CELLULAR, 80_000_000)
        }
        val settings = SettingsRepository(ctx)
        val manager = DownloadManager(ctx, db, settings, com.tadaffuq.app.download.ClientProvider(com.tadaffuq.app.core.SecretStore(ctx)), com.tadaffuq.app.download.AppCredentials(ctx, com.tadaffuq.app.core.SecretStore(ctx)), Conditions(ctx), Notifier(ctx))
        tvm = com.tadaffuq.app.ui.torrent.TorrentViewModel(com.tadaffuq.app.download.TorrentManager(ctx, db, settings, manager, Notifier(ctx)), settings)
        vm = MainViewModel(ctx, db, settings, manager, com.tadaffuq.app.core.SecretStore(ctx), com.tadaffuq.app.vault.Vault(ctx))
    }

    private fun shoot(name: String, ar: Boolean, dark: Boolean, popup: Boolean = false, palette: com.tadaffuq.data.Palette = com.tadaffuq.data.Palette.NAVY_MINT,
                      textSize: com.tadaffuq.data.TextSize = com.tadaffuq.data.TextSize.DEFAULT, content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers(if (ar) "+ar" else "+en")
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag(if (ar) "ar" else "en"))
        rule.setContent {
            TadaffuqTheme(if (dark) ThemeMode.DARK else ThemeMode.LIGHT, fontScale = textSize.scale, accent = com.tadaffuq.app.ui.theme.pairedAccent(palette), palette = palette) {
                Surface(Modifier.fillMaxSize().ground(), color = androidx.compose.ui.graphics.Color.Transparent) { content() }
            }
        }
        rule.waitForIdle()
        Thread.sleep(300)
        rule.waitForIdle()
        val dir = System.getenv("TADAFFUQ_SHOTS") ?: return
        if (popup) {
            // النوافذ السفلية في نافذة مستقلة: نلتقط آخر جذر
            val img = rule.onAllNodes(androidx.compose.ui.test.isRoot()).onLast().captureToImage()
            File(dir).mkdirs()
            File(dir, "$name.png").outputStream().use { img.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
            return
        }
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(android.graphics.Canvas(bmp)) }
        File(dir).mkdirs()
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val pad = PaddingValues()
    private val busy = VideoActivity(running = 1, waiting = 2, speed = 2_600_000, done = 38_000_000, total = 92_000_000)

    /** الرئيسية بشريطها العائم كما يراها المستخدم. */
    @Composable private fun Home(link: String?, video: VideoActivity?) = androidx.compose.material3.Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent, bottomBar = { com.tadaffuq.app.ui.components.FloatingBar(com.tadaffuq.app.ui.appTabs(), "home") {} },
    ) { HomeScreen(vm, link, {}, {}, {}, it, video) }

    @Test fun home_ar_light() = shoot("home_ar_light", true, false) { Home("https://example.org/files/archive-2025.zip", busy) }
    @Test fun home_ar_dark() = shoot("home_ar_dark", true, true) { Home(null, busy) }
    @Test fun home_en_light() = shoot("home_en_light", false, false) { HomeScreen(vm, null, {}, {}, {}, pad) }
    @Test fun downloads_ar_light() = shoot("downloads_ar_light", true, false) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun downloads_en_dark() = shoot("downloads_en_dark", false, true) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun files_ar_light() = shoot("files_ar_light", true, false) { FilesScreen(vm, pad) }
    @Test fun set_download_ar_light() = shoot("set_download_ar_light", true, false) { MoreScreen(vm, pad, "DOWNLOAD") {} }
    @Test fun set_network_ar_dark() = shoot("set_network_ar_dark", true, true) { MoreScreen(vm, pad, "NETWORK") {} }
    @Test fun set_storage_ar_light() = shoot("set_storage_ar_light", true, false) { MoreScreen(vm, pad, "STORAGE") {} }
    @Test fun set_notify_ar_light() = shoot("set_notify_ar_light", true, false) { MoreScreen(vm, pad, "NOTIFY") {} }
    @Test fun set_look_ar_light() = shoot("set_look_ar_light", true, false) { MoreScreen(vm, pad, "LOOK") {} }
    @Test fun set_look_ar_dark_green() = shoot("set_look_ar_dark_green", true, true, palette = com.tadaffuq.data.Palette.GREEN_GOLD) { MoreScreen(vm, pad, "LOOK") {} }
    @Test fun downloads_ar_light_orange() = shoot("downloads_ar_light_orange", true, false, palette = com.tadaffuq.data.Palette.ORANGE_VIOLET) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun downloads_ar_dark_ivory() = shoot("downloads_ar_dark_ivory", true, true, palette = com.tadaffuq.data.Palette.IVORY_BLACK) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun home_ar_light_large() = shoot("home_ar_light_large", true, false, textSize = com.tadaffuq.data.TextSize.LARGE) { HomeScreen(vm, null, {}, {}, {}, pad) }
    @Test fun advanced_ar_light() = shoot("advanced_ar_light", true, false) { com.tadaffuq.app.ui.more.AdvancedSettingsScreen(vm, pad) {} }
    @Test fun about_ar_light() = shoot("about_ar_light", true, false) { com.tadaffuq.app.ui.more.AboutScreen(pad) {} }
    @Test fun about_ar_dark() = shoot("about_ar_dark", true, true) { com.tadaffuq.app.ui.more.AboutScreen(pad) {} }
    @Test fun quickpanel_ar_light() = shoot("quickpanel_ar_light", true, false) {
        androidx.compose.foundation.layout.Column { com.tadaffuq.app.ui.downloads.QuickPanel(com.tadaffuq.data.Settings(globalLimitBps = 1024L * 1024, maxConnections = 12, wifiOnly = true), 3_400_000, initiallyOpen = true) {} }
    }
    @Test fun reports_ar_dark() = shoot("reports_ar_dark", true, true) { ReportsScreen(vm, pad) {} }

    @Test fun detail_ar_light() = shoot("detail_ar_light", true, false) {
        val t = TaskEntity(id = 99, url = "https://releases.example.org/ubuntu-24.04-desktop-amd64.iso", fileName = "ubuntu-24.04-desktop-amd64.iso", dirPath = "/x", status = TaskStatus.RUNNING, totalBytes = 5_900_000_000, acceptRanges = true, finalUrl = "https://mirror.example.org/ubuntu.iso", retries = 2)
        val total = 5_900_000_000L
        val segs = (0 until 8).map { i -> SegmentState(i, i * total / 8, (i + 1) * total / 8 - 1, (total / 8) * (8 - i) / 9) }
        com.tadaffuq.app.ui.downloads.TaskDetailContent(t, Snapshot(segs.sumOf { it.downloaded }, total, 7_400_000, 6_100_000, 9_800_000, 412, 8, segs), vm) {}
    }

    // مصفوفة الصقل النهائي: الثيمات الأربعة × فاتح/داكن، وأفقي وخط كبير وإنجليزي
    @Test fun m_home_navy_mint_light() = shoot("m_home_navy_mint_light", true, false, palette = com.tadaffuq.data.Palette.NAVY_MINT) { HomeScreen(vm, null, {}, {}, {}, pad) }
    @Test fun m_downloads_navy_mint_light() = shoot("m_downloads_navy_mint_light", true, false, palette = com.tadaffuq.data.Palette.NAVY_MINT) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun m_home_navy_mint_dark() = shoot("m_home_navy_mint_dark", true, true, palette = com.tadaffuq.data.Palette.NAVY_MINT) { HomeScreen(vm, null, {}, {}, {}, pad) }
    @Test fun m_downloads_navy_mint_dark() = shoot("m_downloads_navy_mint_dark", true, true, palette = com.tadaffuq.data.Palette.NAVY_MINT) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun m_home_green_gold_light() = shoot("m_home_green_gold_light", true, false, palette = com.tadaffuq.data.Palette.GREEN_GOLD) { HomeScreen(vm, null, {}, {}, {}, pad) }
    @Test fun m_downloads_green_gold_light() = shoot("m_downloads_green_gold_light", true, false, palette = com.tadaffuq.data.Palette.GREEN_GOLD) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun m_home_green_gold_dark() = shoot("m_home_green_gold_dark", true, true, palette = com.tadaffuq.data.Palette.GREEN_GOLD) { HomeScreen(vm, null, {}, {}, {}, pad) }
    @Test fun m_downloads_green_gold_dark() = shoot("m_downloads_green_gold_dark", true, true, palette = com.tadaffuq.data.Palette.GREEN_GOLD) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun m_home_orange_violet_light() = shoot("m_home_orange_violet_light", true, false, palette = com.tadaffuq.data.Palette.ORANGE_VIOLET) { HomeScreen(vm, null, {}, {}, {}, pad) }
    @Test fun m_downloads_orange_violet_light() = shoot("m_downloads_orange_violet_light", true, false, palette = com.tadaffuq.data.Palette.ORANGE_VIOLET) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun m_home_orange_violet_dark() = shoot("m_home_orange_violet_dark", true, true, palette = com.tadaffuq.data.Palette.ORANGE_VIOLET) { HomeScreen(vm, null, {}, {}, {}, pad) }
    @Test fun m_downloads_orange_violet_dark() = shoot("m_downloads_orange_violet_dark", true, true, palette = com.tadaffuq.data.Palette.ORANGE_VIOLET) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun m_home_ivory_black_light() = shoot("m_home_ivory_black_light", true, false, palette = com.tadaffuq.data.Palette.IVORY_BLACK) { HomeScreen(vm, null, {}, {}, {}, pad) }
    @Test fun m_downloads_ivory_black_light() = shoot("m_downloads_ivory_black_light", true, false, palette = com.tadaffuq.data.Palette.IVORY_BLACK) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun m_home_ivory_black_dark() = shoot("m_home_ivory_black_dark", true, true, palette = com.tadaffuq.data.Palette.IVORY_BLACK) { HomeScreen(vm, null, {}, {}, {}, pad) }
    @Test fun m_downloads_ivory_black_dark() = shoot("m_downloads_ivory_black_dark", true, true, palette = com.tadaffuq.data.Palette.IVORY_BLACK) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun m_files_light() = shoot("m_files_light", true, false) { FilesScreen(vm, pad) }
    @Test fun m_more_light() = shoot("m_more_light", true, false) { MoreScreen(vm, pad) {} }
    @Test fun more_en_dark() = shoot("more_en_dark", false, true) { MoreScreen(vm, pad) {} }
    // الرئيسية بلا أي تنزيل، وأثناء تنزيل، وعلى شاشة أفقية
    @Test fun home_empty() { runBlocking { db.tasks().all().forEach { db.tasks().delete(listOf(it.id)) } }; shoot("home_empty", true, false) { Home(null, VideoActivity()) } }
    @Test @org.robolectric.annotation.Config(qualifiers = "w891dp-h411dp-xxhdpi") fun home_land() = shoot("home_land", true, false) { HomeScreen(vm, null, {}, {}, {}, pad) }
    private val bvm by lazy { com.tadaffuq.app.ui.browser.BrowserViewModel(db) }
    @Composable private fun Browser() = com.tadaffuq.app.ui.browser.BrowserScreen(pad, {}, blockPopups = true, blockTrackers = false, desktop = false, vm = bvm)
    private fun freshTab() { com.tadaffuq.app.ui.browser.BrowserTabs.tabs.clear(); com.tadaffuq.app.ui.browser.BrowserTabs.open(RuntimeEnvironment.getApplication()) }
    @Test fun browser_start_light() { freshTab(); shoot("browser_start_light", true, false) { Browser() } }
    @Test fun browser_start_dark() {
        freshTab()
        runBlocking { db.browser().visit(com.tadaffuq.data.HistoryEntity(url = "https://f-droid.org/packages", title = "F-Droid")); db.browser().upsertBookmark(com.tadaffuq.data.BookmarkEntity(url = "https://archive.org/", title = "أرشيف الإنترنت")) }
        shoot("browser_start_dark", true, true) { Browser() }
    }
    @Test fun browser_page_light() {
        freshTab()
        com.tadaffuq.app.ui.browser.BrowserTabs.tabs.first().apply { home.value = false; url.value = "https://www.example.org/files/index.html"; title.value = "ملفات"; files.value = List(12) { "https://www.example.org/files/$it.zip" to "$it.zip" } }
        shoot("browser_page_light", true, false) { Browser() }
    }
    @Test fun m_files_dark() = shoot("m_files_dark", true, true) { FilesScreen(vm, pad) }
    @Test fun m_more_dark() = shoot("m_more_dark", true, true) { MoreScreen(vm, pad) {} }
    @Test @org.robolectric.annotation.Config(qualifiers = "w891dp-h411dp-xxhdpi") fun m_downloads_land() = shoot("m_downloads_land", true, false) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun m_downloads_large() = shoot("m_downloads_large", true, false, textSize = com.tadaffuq.data.TextSize.LARGE) { DownloadsScreen(vm, {}, pad, tvm) }
    @Test fun m_downloads_en_light() = shoot("m_downloads_en_light", false, false) { DownloadsScreen(vm, {}, pad, tvm) }
}
