package com.tadaffuq.app.ui.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.tadaffuq.app.ui.components.glass
import com.tadaffuq.app.ui.components.Hairline
import com.tadaffuq.app.ui.components.SectionHeader
import com.tadaffuq.app.ui.components.Tint
import com.tadaffuq.app.ui.components.isDark
import com.tadaffuq.app.core.sr
import android.content.MutableContextWrapper
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tadaffuq.app.R
import com.tadaffuq.app.core.Fmt
import com.tadaffuq.app.ui.add.AddRequest
import com.tadaffuq.app.ui.theme.T
import com.tadaffuq.data.AppDatabase
import com.tadaffuq.data.BookmarkEntity
import com.tadaffuq.data.HistoryEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BrowserViewModel @Inject constructor(private val db: AppDatabase) : ViewModel() {
    val bookmarks = db.browser().bookmarks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val history = db.browser().history().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun visit(url: String, title: String) = viewModelScope.launch { db.browser().visit(HistoryEntity(url = url, title = title)) }
    fun toggleBookmark(url: String, title: String, exists: Boolean) = viewModelScope.launch {
        if (exists) db.browser().deleteBookmark(url) else db.browser().upsertBookmark(BookmarkEntity(url = url, title = title.ifBlank { url }))
    }
    fun clearHistory() = viewModelScope.launch { db.browser().clearHistory() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(padding: PaddingValues, onDownload: (AddRequest) -> Unit, blockPopups: Boolean, blockTrackers: Boolean, desktop: Boolean, vm: BrowserViewModel = hiltViewModel()) {
    val ctx = LocalContext.current
    LaunchedEffect(blockPopups, blockTrackers, desktop) {
        BrowserTabs.blockPopups = blockPopups; BrowserTabs.blockTrackers = blockTrackers; BrowserTabs.desktopMode = desktop
        BrowserTabs.applySettings()
    }
    DisposableEffect(Unit) {
        BrowserTabs.onDownload = onDownload
        BrowserTabs.onVisit = { u, t -> vm.visit(u, t) }
        if (BrowserTabs.tabs.isEmpty()) BrowserTabs.open(ctx)
        onDispose { BrowserTabs.onDownload = null; BrowserTabs.onVisit = null }
    }
    val tab = BrowserTabs.tabs.getOrNull(BrowserTabs.current.value) ?: return
    val bookmarks by vm.bookmarks.collectAsState()
    val history by vm.history.collectAsState()
    var menu by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<String?>(null) }
    var findText by remember(tab.id) { mutableStateOf<String?>(null) }
    var picking by remember { mutableStateOf(false) }
    val home = tab.home.value
    val url = if (home) "" else tab.url.value
    fun go(text: String) {
        if (text.isBlank()) return
        // مغناطيس في خانة العنوان: إلى نافذة التورنت لا إلى محرك البحث
        if (text.trim().startsWith("magnet:")) onDownload(AddRequest(text.trim())) else tab.load(BrowserTabs.toUrl(text))
    }
    // الرجوع: الصفحة السابقة، ثم صفحة البداية، ثم يخرج من المتصفح
    BackHandler(enabled = !home) { if (tab.canBack.value) tab.webView.goBack() else tab.home.value = true }

    Column(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())) {
        Surface(color = androidx.compose.ui.graphics.Color.Transparent) {
            Column {
                Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    AddressBar(tab.id, url, tab.private, loading = !home && tab.progress.value in 1..99, modifier = Modifier.weight(1f), onGo = ::go,
                        onReload = { tab.webView.reload() }, onStop = { tab.webView.stopLoading() })
                    IconButton(onClick = { sheet = "tabs" }) {
                        val label = stringResource(R.string.tabs)
                        Box(
                            Modifier.size(24.dp).border(1.8.dp, MaterialTheme.colorScheme.onSurfaceVariant, RoundedCornerShape(7.dp)).semantics { contentDescription = label },
                            contentAlignment = Alignment.Center,
                        ) { Text(Fmt.iso(BrowserTabs.tabs.size.toString()), style = MaterialTheme.typography.labelSmall) }
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more)) }
                        DropdownMenu(menu, { menu = false }) {
                            val marked = bookmarks.any { it.url == url }
                            Row(Modifier.padding(horizontal = 4.dp)) {
                                IconButton(onClick = { tab.webView.goBack(); menu = false }, enabled = !home && tab.canBack.value) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
                                IconButton(onClick = { tab.webView.goForward(); menu = false }, enabled = !home && tab.canForward.value) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, stringResource(R.string.forward)) }
                                IconButton(onClick = { vm.toggleBookmark(url, tab.title.value, marked); menu = false }, enabled = !home) {
                                    Icon(if (marked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, stringResource(if (marked) R.string.bookmark_remove else R.string.bookmark_add))
                                }
                                IconButton(onClick = { tab.home.value = true; menu = false }, enabled = !home) { Icon(Icons.Rounded.Home, stringResource(R.string.start_page)) }
                            }
                            if (!home && tab.blocked.value > 0) Text(com.tadaffuq.app.core.pr(R.plurals.trackers_blocked, tab.blocked.value, tab.blocked.value),
                                style = MaterialTheme.typography.labelSmall, color = T.extra.secondaryText, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
                            DropdownMenuItem(text = { Text(stringResource(R.string.new_tab)) }, leadingIcon = { Icon(Icons.Rounded.Add, null) }, onClick = { BrowserTabs.open(ctx); menu = false })
                            DropdownMenuItem(text = { Text(stringResource(R.string.new_private_tab)) }, leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) }, onClick = { BrowserTabs.open(ctx, private = true); menu = false })
                            DropdownMenuItem(text = { Text(stringResource(R.string.bookmarks)) }, leadingIcon = { Icon(Icons.Rounded.Star, null) }, onClick = { sheet = "bookmarks"; menu = false })
                            DropdownMenuItem(text = { Text(stringResource(R.string.history)) }, leadingIcon = { Icon(Icons.Rounded.History, null) }, onClick = { sheet = "history"; menu = false })
                            if (!home) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.capture_links)) }, leadingIcon = { Icon(Icons.Rounded.Download, null) }, onClick = { menu = false; tab.scan { picking = true } })
                                DropdownMenuItem(text = { Text(stringResource(R.string.find_in_page)) }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, onClick = { findText = ""; menu = false })
                                DropdownMenuItem(text = { Text(stringResource(R.string.open_in_other_browser)) }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null) },
                                    onClick = { com.tadaffuq.app.core.OtherBrowser.open(ctx, url); menu = false })
                            }
                        }
                    }
                }
                if (!home && tab.progress.value in 1..99) LinearProgressIndicator(progress = { tab.progress.value / 100f }, modifier = Modifier.fillMaxWidth().height(2.dp))
                if (!home) findText?.let { q ->
                    Row(Modifier.fillMaxWidth().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(q, { findText = it; tab.webView.findAllAsync(it) }, singleLine = true, modifier = Modifier.weight(1f), placeholder = { Text(stringResource(R.string.find_in_page)) })
                        IconButton(onClick = { tab.webView.findNext(false) }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.previous)) }
                        IconButton(onClick = { tab.webView.findNext(true) }) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, stringResource(R.string.next)) }
                        IconButton(onClick = { tab.webView.clearMatches(); findText = null }) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
                    }
                }
            }
        }
        if (home) StartPage(tab.private, bookmarks, if (tab.private) emptyList() else history) { tab.load(it) }
        else Box(Modifier.fillMaxSize()) {
            key(tab.id) {
                AndroidView(
                    factory = { c ->
                        (tab.webView.context as MutableContextWrapper).baseContext = c
                        (tab.webView.parent as? ViewGroup)?.removeView(tab.webView)
                        tab.webView
                    },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = { (it.parent as? ViewGroup)?.removeView(it) },
                )
            }
            // يظهر فقط حين توجد ملفات فعلاً في الصفحة، بعددها
            val n = tab.files.value.size
            // صفحة مقطع في موقع فيديو: تُنزَّل بمحرك قسم الفيديو
            if (!home && com.tadaffuq.app.ui.video.VideoSection.handles(tab.url.value)) Row(
                Modifier.align(Alignment.BottomCenter).padding(14.dp).heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).background(com.tadaffuq.app.ui.components.Flow.VIDEO.brush)
                    .clickable(role = androidx.compose.ui.semantics.Role.Button) { onDownload(AddRequest(tab.url.value)) }.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SmartDisplay, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(22.dp))
                Text(stringResource(R.string.v_grab_page), color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
            } else if (n > 0) Row(
                Modifier.align(Alignment.BottomEnd).padding(14.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(T.extra.info)
                    .clickable(role = androidx.compose.ui.semantics.Role.Button) { tab.scan { picking = true } }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Download, null, tint = T.extra.onRole, modifier = Modifier.size(20.dp))
                Text(sr(R.string.page_files_n, n), color = T.extra.onRole, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }

    when (sheet) {
        "tabs" -> ModalBottomSheet(onDismissRequest = { sheet = null }) {
            LazyColumn(Modifier.navigationBarsPadding()) {
                items(BrowserTabs.tabs.toList(), key = { it.id }) { t ->
                    Row(Modifier.fillMaxWidth().clickable { BrowserTabs.current.value = BrowserTabs.tabs.indexOf(t); sheet = null }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (t.private) Icon(Icons.Rounded.VisibilityOff, null, tint = MaterialTheme.colorScheme.secondary)
                        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(if (t.home.value) stringResource(R.string.start_page) else t.title.value.ifBlank { t.url.value }, style = MaterialTheme.typography.bodyLarge)
                            if (!t.home.value) Text(Fmt.iso(t.url.value), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText)
                        }
                        IconButton(onClick = { BrowserTabs.close(t); if (BrowserTabs.tabs.isEmpty()) BrowserTabs.open(ctx) }) { Icon(Icons.Rounded.Close, stringResource(R.string.close_tab)) }
                    }
                }
                item {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { BrowserTabs.open(ctx); sheet = null }) { Text(stringResource(R.string.new_tab)) }
                        TextButton(onClick = { BrowserTabs.open(ctx, private = true); sheet = null }) { Text(stringResource(R.string.new_private_tab)) }
                    }
                    Text(stringResource(if (BrowserTabs.privateIsolated) R.string.private_note_isolated else R.string.private_note), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
        }
        "bookmarks" -> ModalBottomSheet(onDismissRequest = { sheet = null }) {
            LinkList(bookmarks.map { it.title to it.url }, stringResource(R.string.no_bookmarks)) { tab.load(it); sheet = null }
        }
        "history" -> ModalBottomSheet(onDismissRequest = { sheet = null }) {
            // مسح السجل كله بتأكيد يوضح النطاق
            var askClear by remember { mutableStateOf(false) }
            com.tadaffuq.app.ui.components.RoleButton(com.tadaffuq.app.ui.components.Role.CLEAR, stringResource(R.string.clear_history), { askClear = true }, Modifier.padding(horizontal = 8.dp))
            if (askClear) androidx.compose.material3.AlertDialog(
                onDismissRequest = { askClear = false },
                title = { Text(stringResource(R.string.clear_history)) },
                text = { Text(stringResource(R.string.clear_history_confirm)) },
                confirmButton = { TextButton(onClick = { vm.clearHistory(); askClear = false }) { Text(stringResource(R.string.clear_history), color = T.extra.danger) } },
                dismissButton = { TextButton(onClick = { askClear = false }) { Text(stringResource(R.string.cancel)) } },
            )
            LinkList(history.map { it.title to it.url }, stringResource(R.string.no_history)) { tab.load(it); sheet = null }
        }
    }

    if (picking) CapturedLinksDialog(tab.files.value, onDismiss = { picking = false }) { urls ->
        picking = false
        // كوكيز أول رابط كما في الضغط المباشر؛ نافذة الإضافة تطبّقها على روابط المضيف نفسه فقط (SessionScope)
        onDownload(AddRequest(urls.joinToString("\n"), referer = tab.url.value, userAgent = tab.webView.settings.userAgentString,
            cookies = urls.firstOrNull()?.let { BrowserTabs.cookieFor(tab, it) }))
    }
}

/** اسم الموقع بلا بروتوكول ولا www. */
private fun host(url: String): String = runCatching { java.net.URI(url).host }.getOrNull()?.removePrefix("www.") ?: url

/**
 * خانة عنوان بسطر واحد: اسم الموقع فقط أثناء التصفح، والرابط كاملاً ومحدداً عند الضغط.
 * الرابط من اليسار إلى اليمين دائماً (كانت الشرطة تقفز إلى أوله في الواجهة العربية).
 */
@Composable
private fun AddressBar(tabId: Long, url: String, private: Boolean, loading: Boolean, modifier: Modifier, onGo: (String) -> Unit, onReload: () -> Unit, onStop: () -> Unit) {
    var editing by remember(tabId) { mutableStateOf(false) }
    var text by remember(tabId) { mutableStateOf(TextFieldValue("")) }
    val focus = remember(tabId) { FocusRequester() }
    val manager = LocalFocusManager.current
    Row(
        modifier.heightIn(min = 48.dp).glass(24)
            .then(if (editing) Modifier else Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button) { text = TextFieldValue(url, TextRange(0, url.length)); editing = true })
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            when { private -> Icons.Rounded.VisibilityOff; url.startsWith("https://") -> Icons.Rounded.Lock; url.isNotEmpty() -> Icons.Rounded.LockOpen; else -> Icons.Rounded.Search },
            when { private -> stringResource(R.string.private_tab); url.startsWith("http://") -> stringResource(R.string.insecure_site); else -> null },
            tint = if (url.startsWith("http://")) T.extra.warning else T.extra.secondaryText, modifier = Modifier.size(17.dp),
        )
        if (editing) {
            var focused by remember { mutableStateOf(false) }
            BasicTextField(
                text, { text = it }, singleLine = true,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).focusRequester(focus).onFocusChanged {
                    if (it.isFocused) focused = true else if (focused) editing = false
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface, textDirection = TextDirection.Content),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { val t = text.text; manager.clearFocus(); editing = false; onGo(t) }),
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
            IconButton(onClick = { text = TextFieldValue("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear_text), modifier = Modifier.size(18.dp)) }
        } else {
            Text(if (url.isEmpty()) stringResource(R.string.address_hint) else Fmt.iso(host(url)), style = MaterialTheme.typography.bodyMedium,
                color = if (url.isEmpty()) T.extra.secondaryText else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 8.dp))
            if (url.isNotEmpty()) IconButton(onClick = if (loading) onStop else onReload) {
                Icon(if (loading) Icons.Rounded.Close else Icons.Rounded.Refresh, stringResource(if (loading) R.string.stop_loading else R.string.reload), modifier = Modifier.size(19.dp))
            }
        }
    }
}

private val shortcuts = listOf(
    "Google" to "https://www.google.com/", "DuckDuckGo" to "https://duckduckgo.com/", "Wikipedia" to "https://ar.wikipedia.org/", "GitHub" to "https://github.com/",
    "Archive" to "https://archive.org/", "F-Droid" to "https://f-droid.org/",
)

/** صفحة بداية من التطبيق نفسه: لا يُحمَّل موقع قبل أن يطلبه المستخدم. المفضلة، وإلا اختصارات عامة، ثم آخر المواقع. */
@Composable
private fun StartPage(private: Boolean, bookmarks: List<BookmarkEntity>, history: List<HistoryEntity>, onOpen: (String) -> Unit) {
    val tints = listOf(Tint.VIOLET, Tint.MINT, Tint.CORAL, Tint.BLUE, Tint.AMBER, Tint.ROSE)
    val sites = if (bookmarks.isEmpty()) shortcuts else bookmarks.map { it.title.ifBlank { host(it.url) } to it.url }
    val recent = history.distinctBy { host(it.url) }.take(6)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                com.tadaffuq.app.ui.components.TintIcon(Icons.Rounded.Language, com.tadaffuq.app.ui.components.Tint.VIOLET)
                Text(stringResource(if (!private) R.string.start_tip else if (BrowserTabs.privateIsolated) R.string.private_note_isolated else R.string.private_note),
                    style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText, modifier = Modifier.weight(1f).padding(start = 12.dp))
            }
        }
        item { SectionHeader(stringResource(if (bookmarks.isEmpty()) R.string.start_sites else R.string.bookmarks)) }
        items(sites.withIndex().chunked(3)) { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (i, site) ->
                    val c = tints[i % tints.size].let { if (isDark()) it.dark else it.light }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(c.copy(alpha = if (isDark()) 0.14f else 0.09f))
                            .clickable(role = androidx.compose.ui.semantics.Role.Button) { onOpen(site.second) }.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) {
                            Text(site.first.trim().take(1).uppercase(), style = MaterialTheme.typography.titleSmall, color = T.extra.onRole)
                        }
                        Text(site.first, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 5.dp))
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (recent.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.start_recent)) }
            item {
                com.tadaffuq.app.ui.components.Card(padding = PaddingValues(vertical = 4.dp)) {
                    recent.forEachIndexed { i, h ->
                        if (i > 0) Hairline()
                        Column(Modifier.fillMaxWidth().clickable { onOpen(h.url) }.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 7.dp), verticalArrangement = Arrangement.Center) {
                            Text(h.title.ifBlank { host(h.url) }, style = MaterialTheme.typography.bodyMedium)
                            Text(Fmt.iso(host(h.url)), style = MaterialTheme.typography.labelSmall, color = T.extra.secondaryText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkList(items: List<Pair<String, String>>, empty: String, onOpen: (String) -> Unit) {
    if (items.isEmpty()) Text(empty, color = T.extra.secondaryText, modifier = Modifier.padding(24.dp))
    LazyColumn(Modifier.navigationBarsPadding()) {
        items(items) { (title, url) ->
            Column(Modifier.fillMaxWidth().clickable { onOpen(url) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(title.ifBlank { url }, style = MaterialTheme.typography.bodyLarge)
                Text(Fmt.iso(url), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText)
            }
        }
    }
}

@Composable
private fun CapturedLinksDialog(files: List<Pair<String, String>>, onDismiss: () -> Unit, onAdd: (List<String>) -> Unit) {
    val exts = files.map { ext(it.first) }.distinct().sorted()
    var filter by remember { mutableStateOf<String?>(null) }
    var chosen by remember { mutableStateOf(files.map { it.first }.let { all ->
        // الصور المصغّرة كثيرة في الصفحات: تُعرض ولا تُحدَّد تلقائياً إن وُجد غيرها
        all.filter { ext(it) !in BrowserTabs.imageExtensions }.ifEmpty { all }.toSet()
    }) }
    val shown = files.filter { filter == null || ext(it.first) == filter }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(sr(R.string.captured_title, files.size)) },
        text = {
            Column {
                if (files.isEmpty()) Text(stringResource(R.string.captured_none))
                else {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(filter == null, { filter = null }, label = { Text(stringResource(R.string.f_all)) })
                        exts.forEach { e -> FilterChip(filter == e, { filter = e }, label = { Text(e) }) }
                    }
                    LazyColumn(Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(max = 360.dp)) {
                        items(shown, key = { it.first }) { (u, text) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(u in chosen, { chosen = if (it) chosen + u else chosen - u })
                                Column {
                                    Text(text.ifBlank { u.substringAfterLast('/') }, style = MaterialTheme.typography.bodyMedium)
                                    Text(Fmt.iso(u), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onAdd(shown.map { it.first }.filter { it in chosen }) }, enabled = shown.any { it.first in chosen }) { Text(stringResource(R.string.add_title)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun ext(url: String) = BrowserTabs.ext(url)
