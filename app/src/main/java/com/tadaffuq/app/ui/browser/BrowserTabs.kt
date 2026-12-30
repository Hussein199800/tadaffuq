package com.tadaffuq.app.ui.browser

import android.annotation.SuppressLint
import android.content.Context
import android.content.MutableContextWrapper
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.tadaffuq.app.ui.add.AddRequest
import java.io.ByteArrayInputStream

/** تبويب متصفح بحالة قابلة للمراقبة من Compose. */
class BrowserTab(val id: Long, val private: Boolean, val webView: WebView, val isolated: Boolean = false) {
    val url = mutableStateOf("")
    val title = mutableStateOf("")
    val progress = mutableStateOf(0)
    val canBack = mutableStateOf(false)
    val canForward = mutableStateOf(false)
    val blocked = mutableStateOf(0)
    /** صفحة البداية ظاهرة بدل الموقع (تبويب جديد، أو زر «البداية»). */
    val home = mutableStateOf(true)
    /** ملفات الصفحة الحالية: (الرابط، النص). */
    val files = mutableStateOf<List<Pair<String, String>>>(emptyList())

    fun load(url: String) { home.value = false; webView.loadUrl(url) }

    /** يعيد فحص الصفحة (بعضها يضيف روابطه بعد التحميل). */
    fun scan(done: () -> Unit = {}) = webView.evaluateJavascript(BrowserTabs.COLLECT_JS) { json -> files.value = BrowserTabs.parseFiles(json); done() }
}

/**
 * التبويبات تعيش خارج الشاشة (بسياق قابل للتبديل) حتى لا تضيع عند التنقل بين تبويبات التطبيق.
 * الحجب اختياري: النوافذ المنبثقة، وقائمة صغيرة معروفة من نطاقات التتبع.
 */
object BrowserTabs {
    val tabs = mutableStateListOf<BrowserTab>()
    val current = mutableStateOf(0)
    private var nextId = 1L

    @Volatile var blockPopups = true
    @Volatile var blockTrackers = false
    @Volatile var desktopMode = false
    var onDownload: ((AddRequest) -> Unit)? = null
    var onVisit: ((String, String) -> Unit)? = null

    private val trackerHosts = setOf(
        "google-analytics.com", "googletagmanager.com", "doubleclick.net", "googlesyndication.com", "adservice.google.com",
        "facebook.net", "connect.facebook.net", "scorecardresearch.com", "hotjar.com", "mixpanel.com", "segment.io",
        "amplitude.com", "criteo.com", "taboola.com", "outbrain.com", "adnxs.com", "quantserve.com", "moatads.com",
    )

    fun isTracker(host: String?): Boolean {
        val h = host?.lowercase() ?: return false
        return trackerHosts.any { h == it || h.endsWith(".$it") }
    }

    fun toUrl(input: String): String {
        val t = input.trim()
        if (t.startsWith("http://") || t.startsWith("https://")) return t
        if (!t.contains(' ') && t.contains('.') && !t.endsWith('.')) return "https://$t"
        return "https://duckduckgo.com/?q=" + Uri.encode(t)
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun open(context: Context, url: String? = null, private: Boolean = false): BrowserTab {
        val wv = WebView(MutableContextWrapper(context.applicationContext))
        // عزل حقيقي للتبويب الخاص (كوكيز وتخزين منفصلان) حيث يدعم WebView الملفات الشخصية (Profiles)
        var isolated = false
        if (private && androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.MULTI_PROFILE)) {
            isolated = runCatching {
                androidx.webkit.ProfileStore.getInstance().getOrCreateProfile(PRIVATE_PROFILE)
                androidx.webkit.WebViewCompat.setProfile(wv, PRIVATE_PROFILE)
            }.isSuccess
        }
        val tab = BrowserTab(nextId++, private, wv, isolated)
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = !private
            setSupportMultipleWindows(false)
            javaScriptCanOpenWindowsAutomatically = !blockPopups
            builtInZoomControls = true
            displayZoomControls = false
            loadWithOverviewMode = true
            useWideViewPort = true
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = if (private) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            setGeolocationEnabled(false)
            saveFormData = false
        }
        applyDesktop(wv)
        cookiesFor(tab).setAcceptThirdPartyCookies(wv, false)
        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val scheme = request.url.scheme?.lowercase()
                // رابط مغناطيس ضغطه المستخدم: نافذة التورنت (بموافقته هناك)
                if (scheme == "magnet" && request.hasGesture()) onDownload?.invoke(AddRequest(text = request.url.toString()))
                return scheme != "http" && scheme != "https" // لا مخططات أخرى (intent:, file:, javascript:) من الصفحات
            }

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                if (blockTrackers && !request.isForMainFrame && isTracker(request.url.host)) {
                    tab.blocked.value++
                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }
                return null
            }

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) { tab.files.value = emptyList(); tab.blocked.value = 0; sync(tab) }
            override fun onPageFinished(view: WebView, url: String) {
                sync(tab)
                tab.scan()
                if (!private) onVisit?.invoke(url, view.title.orEmpty())
            }
            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) = sync(tab)
        }
        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) { tab.progress.value = newProgress }
            override fun onReceivedTitle(view: WebView, title: String?) { tab.title.value = title.orEmpty() }
        }
        wv.setDownloadListener { dlUrl, userAgent, contentDisposition, mimeType, _ ->
            onDownload?.invoke(
                AddRequest(
                    text = dlUrl,
                    referer = tab.url.value.ifBlank { null },
                    userAgent = userAgent,
                    cookies = cookiesFor(tab).getCookie(dlUrl),
                    suggestedName = URLUtil.guessFileName(dlUrl, contentDisposition, mimeType),
                ),
            )
        }
        if (url != null) tab.load(url)
        tabs.add(tab)
        current.value = tabs.lastIndex
        return tab
    }

    /** كوكيز رابط من ملف التصفح الخاص بالتبويب (العادي أو الخاص المعزول). */
    fun cookieFor(tab: BrowserTab, url: String): String? = runCatching { cookiesFor(tab).getCookie(url) }.getOrNull()?.ifBlank { null }

    private fun cookiesFor(tab: BrowserTab): CookieManager {
        if (tab.isolated && androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.MULTI_PROFILE)) {
            runCatching { androidx.webkit.ProfileStore.getInstance().getProfile(PRIVATE_PROFILE)?.cookieManager }.getOrNull()?.let { return it }
        }
        return CookieManager.getInstance()
    }

    private const val PRIVATE_PROFILE = "tadaffuq-private"

    /** هل يعزل هذا الجهاز التبويب الخاص فعلاً (للوصف الصادق في الواجهة). */
    val privateIsolated: Boolean get() = runCatching { androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.MULTI_PROFILE) }.getOrDefault(false)

    private fun sync(tab: BrowserTab) {
        tab.url.value = tab.webView.url.orEmpty()
        tab.title.value = tab.webView.title.orEmpty()
        tab.canBack.value = tab.webView.canGoBack()
        tab.canForward.value = tab.webView.canGoForward()
    }

    fun applyDesktop(wv: WebView) {
        val base = WebSettings.getDefaultUserAgent(wv.context)
        wv.settings.userAgentString = if (desktopMode)
            base.replace(Regex("\\(Linux; Android[^)]*\\)"), "(X11; Linux x86_64)").replace(" Mobile", "")
        else base
    }

    fun close(tab: BrowserTab) {
        val i = tabs.indexOf(tab)
        tabs.remove(tab)
        // لا clearCache(true): يمسح ذاكرة WebView المشتركة لكل التبويبات. التبويب الخاص لا يكتب ذاكرة أصلاً (LOAD_NO_CACHE)،
        // والمعزول يُحذف ملفه الشخصي كاملاً بعد إغلاق آخر تبويب خاص
        tab.webView.destroy()
        if (tab.isolated && tabs.none { it.isolated } && androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.MULTI_PROFILE)) {
            runCatching { androidx.webkit.ProfileStore.getInstance().deleteProfile(PRIVATE_PROFILE) }
        }
        current.value = (if (i <= current.value) current.value - 1 else current.value).coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
    }

    fun applySettings() {
        tabs.forEach {
            it.webView.settings.javaScriptCanOpenWindowsAutomatically = !blockPopups
            applyDesktop(it.webView)
        }
    }

    /** امتدادات الملفات المباشرة التي تُلتقط من الصفحة. */
    val imageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif")
    val fileExtensions = setOf(
        "zip", "rar", "7z", "tar", "gz", "tgz", "xz", "bz2", "zst", "iso", "img", "bin", "apk", "apks", "xapk", "exe", "msi", "dmg", "deb", "rpm",
        "appimage", "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "epub", "txt", "csv", "json", "gguf", "safetensors", "onnx", "jar",
        "mp4", "m4v", "mkv", "webm", "mov", "avi", "mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "torrent", "srt",
    ) + imageExtensions

    fun ext(url: String) = url.substringBefore('?').substringBefore('#').substringAfterLast('/').substringAfterLast('.', "").lowercase()

    /** نتيجة [COLLECT_JS] (سلسلة JSON مغلّفة بعلامات اقتباس) بعد إبقاء الملفات المباشرة فقط. */
    fun parseFiles(json: String?): List<Pair<String, String>> = runCatching {
        val arr = org.json.JSONArray(org.json.JSONTokener(json).nextValue() as String)
        (0 until arr.length()).map { arr.getJSONArray(it).let { a -> a.getString(0) to a.getString(1) } }
            .filter { (u, _) -> (u.startsWith("http://") || u.startsWith("https://")) && ext(u) in fileExtensions }
    }.getOrDefault(emptyList())

    const val COLLECT_JS = "(function(){var o=[],s={};function add(h,t){if(h&&!s[h]){s[h]=1;o.push([h,(t||'').trim().slice(0,120)]);}}" +
        "document.querySelectorAll('a[href]').forEach(function(a){add(a.href,a.textContent);});" +
        "document.querySelectorAll('video,audio,source').forEach(function(m){add(m.src,document.title);});" +
        "return JSON.stringify(o.slice(0,2000));})()"
}
