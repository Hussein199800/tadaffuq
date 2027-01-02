package com.tadaffuq.app.ui.video

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as A11yRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tadaffuq.app.R
import com.tadaffuq.app.core.Fmt
import com.tadaffuq.app.core.sr
import com.tadaffuq.app.ui.components.EmptyState
import com.tadaffuq.app.ui.components.Flow
import com.tadaffuq.app.ui.components.Hairline
import com.tadaffuq.app.ui.components.HubRow
import com.tadaffuq.app.ui.components.LargeTitle
import com.tadaffuq.app.ui.components.ProgressLine
import com.tadaffuq.app.ui.components.RoundAction
import com.tadaffuq.app.ui.components.SectionHeader
import com.tadaffuq.app.ui.components.Segments
import com.tadaffuq.app.ui.components.Tint
import com.tadaffuq.app.ui.components.color
import com.tadaffuq.app.ui.components.glass
import com.tadaffuq.app.ui.theme.T
import com.tadaffuq.video.Job
import com.tadaffuq.video.MediaTask
import com.tadaffuq.video.Problem
import com.tadaffuq.video.Video
import com.tadaffuq.engine.LinkTools

private data class Site(val name: Int, val url: String, val dot: Color)

private val sites = listOf(
    Site(R.string.v_youtube, "https://m.youtube.com/", Color(0xFFFF6B6B)), Site(R.string.v_tiktok, "https://www.tiktok.com/", Color(0xFF6FE8E4)),
    Site(R.string.v_instagram, "https://www.instagram.com/", Color(0xFFFFB36B)), Site(R.string.v_facebook, "https://m.facebook.com/", Color(0xFF8DBBFF)),
    Site(R.string.v_x, "https://x.com/", Color(0xFFE6E6EE)),
)

fun siteName(id: String): Int = when (id) {
    "youtube" -> R.string.v_youtube; "tiktok" -> R.string.v_tiktok; "instagram" -> R.string.v_instagram; "facebook" -> R.string.v_facebook; "x" -> R.string.v_x; else -> R.string.v_other_site
}

@Composable
fun VideoScreen(link: String?, onLinkUsed: () -> Unit, openSite: (String) -> Unit, openSettings: () -> Unit, padding: PaddingValues, vm: VideoViewModel = viewModel()) {
    val list by vm.list.collectAsState()
    val look by vm.look.collectAsState()
    LaunchedEffect(link) { if (link != null) { vm.inspect(link); onLinkUsed() } }
    VideoContent(list, VideoActions(vm::inspect, openSite, openSettings, vm::pause, vm::resume, vm::cancel, vm::startNow, vm::retry, vm::remove, { j, op, p -> vm.process(j, op, p) }, vm::cancelTask, vm::removeTask), padding)
    look?.let { LookSheet(it, vm, openSettings) }
}

/** ما تطلبه الشاشة من القسم؛ منفصل حتى تُرسم في الاختبارات ببيانات جاهزة. */
class VideoActions(
    val inspect: (String) -> Unit = {}, val openSite: (String) -> Unit = {}, val settings: () -> Unit = {},
    val pause: (String) -> Unit = {}, val resume: (String) -> Unit = {}, val cancel: (String) -> Unit = {}, val startNow: (String) -> Unit = {},
    val retry: (String, Int) -> Unit = { _, _ -> }, val remove: (String, Boolean) -> Unit = { _, _ -> },
    val process: (Job, String, org.json.JSONObject) -> Unit = { _, _, _ -> }, val cancelTask: (String) -> Unit = {}, val removeTask: (String) -> Unit = {},
)

private val RANK = mapOf("running" to 0, "queued" to 1, "retrying" to 1, "waiting_network" to 1, "paused" to 2, "failed" to 3, "canceled" to 4)

@Composable
fun VideoContent(list: VideoList, act: VideoActions, padding: PaddingValues, initialTab: Int = 0) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var menu by remember { mutableStateOf<String?>(null) }
    val active = list.jobs.filter { it.state != "done" }.sortedWith(compareBy({ RANK[it.state] ?: 5 }, { it.order }))
    val done = list.jobs.filter { it.state == "done" }.sortedByDescending { it.finishedAt }
    val tasks = list.tasks.sortedByDescending { it.createdAt }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp)) {
        item { LargeTitle(stringResource(R.string.v_title), stringResource(R.string.v_sub)) { RoundAction(Icons.Rounded.Tune, stringResource(R.string.v_settings), act.settings) } }
        item { LinkPanel(act.inspect, act.openSite) }
        item {
            Segments(listOf(0 to sr(R.string.v_tab_queue, active.size), 1 to sr(R.string.v_tab_done, done.size)), tab, Tint.VIOLET.color(), Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { tab = it }
        }
        if (tab == 0) {
            if (active.isEmpty() && tasks.none { it.active }) item { EmptyState(Icons.Rounded.SmartDisplay, stringResource(R.string.v_empty), stringResource(R.string.v_empty_text)) }
            items(active, key = { it.id }) { j -> JobCard(j, act) { menu = j.id } }
        } else {
            if (done.isEmpty()) item { EmptyState(Icons.Rounded.SmartDisplay, stringResource(R.string.v_done_empty), stringResource(R.string.v_done_empty_text)) }
            items(done, key = { it.id }) { j -> JobCard(j, act) { menu = j.id } }
        }
        val shownTasks = if (tab == 0) tasks.filter { it.active || it.state == "failed" } else tasks.filter { it.state == "done" }
        if (shownTasks.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.v_tools)) }
            items(shownTasks, key = { "t" + it.id }) { TaskRow(it, act) }
        }
    }
    menu?.let { id -> list.jobs.firstOrNull { it.id == id }?.let { j -> JobMenu(j, act) { menu = null } } }
}

/** خانة الرابط بلون القسم، ومعها المواقع الأشهر: الضغط عليها يفتح الموقع في المتصفح المدمج. */
@Composable
private fun LinkPanel(inspect: (String) -> Unit, openSite: (String) -> Unit) {
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    var text by rememberSaveable { mutableStateOf("") }
    var bad by remember { mutableStateOf(false) }
    fun go(t: String) {
        val url = LinkTools.extract(t).firstOrNull(LinkTools::isSupported)
        bad = url == null
        if (url != null) { focus.clearFocus(); text = ""; inspect(url) }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(RoundedCornerShape(28.dp)).background(Flow.VIDEO.brush).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.v_paste_title), style = MaterialTheme.typography.titleMedium, color = Color.White)
        Row(Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(27.dp)).background(Color.White).padding(start = 16.dp, end = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).padding(vertical = 8.dp)) {
                if (text.isEmpty()) Text(stringResource(R.string.v_paste_hint), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF5B5470))
                BasicTextField(text, { text = it; bad = false }, maxLines = 3, modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF1B1230), textDirection = TextDirection.Content), cursorBrush = SolidColor(Flow.VIDEO.from),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { go(text) }))
            }
            Row(
                Modifier.heightIn(min = 44.dp).clip(CircleShape).background(Flow.VIDEO.from).clickable(role = A11yRole.Button) {
                    if (text.isNotBlank()) go(text)
                    else go(runCatching { ctx.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString() }.getOrNull().orEmpty())
                }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(if (text.isBlank()) Icons.Rounded.ContentPaste else Icons.Rounded.Search, null, tint = Color.White, modifier = Modifier.size(19.dp))
                Text(stringResource(if (text.isBlank()) R.string.paste else R.string.v_look), style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
        }
        if (bad) Text(stringResource(R.string.v_bad_link), style = MaterialTheme.typography.bodySmall, color = Color.White, fontWeight = FontWeight.SemiBold)
        androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            sites.forEach { s ->
                Row(Modifier.heightIn(min = 40.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.24f)).clickable(role = A11yRole.Button) { openSite(s.url) }.padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(s.dot))
                    Text(stringResource(s.name), style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
    }
}

private fun kindIcon(kind: String): ImageVector = when (kind) { "audio", "music" -> Icons.Rounded.MusicNote; "image" -> Icons.Rounded.Image; else -> Icons.Rounded.SmartDisplay }

@Composable
fun Thumb(uri: String?, link: String?, kind: String, modifier: Modifier) {
    val img by rememberThumb(uri, link)
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(Flow.VIDEO.brush), contentAlignment = Alignment.Center) {
        val b = img
        if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(kindIcon(kind), null, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

@Composable
fun problemTitle(p: Problem) = stringResource(when (p) {
    Problem.SPACE -> R.string.vp_space; Problem.BOT -> R.string.vp_bot; Problem.LOGIN -> R.string.vp_login; Problem.UNSUPPORTED -> R.string.vp_unsupported
    Problem.NETWORK -> R.string.vp_network; Problem.SITE_CHANGED -> R.string.vp_site; Problem.UNKNOWN -> R.string.vp_unknown
})

@Composable
fun problemFix(p: Problem) = stringResource(when (p) {
    Problem.SPACE -> R.string.vp_space_fix; Problem.BOT -> R.string.vp_bot_fix; Problem.LOGIN -> R.string.vp_login_fix; Problem.UNSUPPORTED -> R.string.vp_unsupported_fix
    Problem.NETWORK -> R.string.vp_network_fix; Problem.SITE_CHANGED -> R.string.vp_site_fix; Problem.UNKNOWN -> R.string.vp_unknown_fix
})

@Composable
private fun JobCard(j: Job, act: VideoActions, onMenu: () -> Unit) {
    val violet = Tint.VIOLET.color()
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp).glass(22, if (j.state == "running") violet else null).clickable { if (j.state == "done") openFile(ctx, j.uri, j.path) else onMenu() }.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Thumb(j.uri, j.thumb, j.kind, Modifier.size(84.dp, 60.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(j.title, style = MaterialTheme.typography.titleSmall)
                val server = Video.serverOf(j.engine)
                Text(listOfNotNull(stringResource(siteName(j.site)), quality(j), if (server != null && j.state != "done") sr(R.string.v_server_n, server) else null).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium, color = T.extra.secondaryText)
            }
            when (j.state) {
                "running", "queued", "retrying", "waiting_network" -> IconButton(onClick = { act.pause(j.id) }) { Icon(Icons.Rounded.Pause, stringResource(R.string.action_pause), tint = T.extra.warning) }
                "paused" -> IconButton(onClick = { act.resume(j.id) }) { Icon(Icons.Rounded.PlayArrow, stringResource(R.string.action_resume), tint = T.extra.success) }
                "failed", "canceled" -> IconButton(onClick = { act.retry(j.id, 0) }) { Icon(Icons.Rounded.Refresh, stringResource(R.string.action_retry), tint = T.extra.info) }
            }
            IconButton(onClick = onMenu) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more), tint = T.extra.secondaryText) }
        }
        when (j.state) {
            "running" -> {
                Spacer(Modifier.height(10.dp))
                ProgressLine(if (j.pct > 0) j.pct / 100f else null, violet, Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(Fmt.iso("${j.pct.toInt()}%"), style = MaterialTheme.typography.labelLarge, color = violet)
                    val size = if (j.total > 0) Fmt.bytes(j.downloaded) + " / " + Fmt.bytes(j.total) else null
                    Text(listOfNotNull(size, if (j.speed > 0) Fmt.speed(j.speed) else null, if (j.eta > 0) Fmt.duration(j.eta) else null).joinToString(" · ").ifEmpty { stringResource(R.string.v_preparing) },
                        style = MaterialTheme.typography.labelMedium, color = T.extra.secondaryText)
                }
            }
            "queued" -> Note(stringResource(R.string.v_queued), T.extra.secondaryText)
            "waiting_network" -> Note(stringResource(R.string.v_wait_net), T.extra.warning)
            "retrying" -> Note(stringResource(R.string.v_retrying), T.extra.warning)
            "paused" -> Note(stringResource(R.string.v_paused) + if (j.pct > 0) " · " + Fmt.iso("${j.pct.toInt()}%") else "", T.extra.warning)
            "canceled" -> Note(stringResource(R.string.v_canceled), T.extra.secondaryText)
            "failed" -> { val p = Problem.of(j.error); Note(problemTitle(p), T.extra.danger); Text(problemFix(p), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText) }
        }
    }
}

@Composable
private fun Note(text: String, color: Color) = Text(text, style = MaterialTheme.typography.labelLarge, color = color, modifier = Modifier.padding(top = 8.dp))

@Composable
private fun quality(j: Job): String? {
    val c = runCatching { org.json.JSONObject(j.choice ?: "{}") }.getOrNull() ?: return null
    return when (j.kind) {
        "image" -> stringResource(R.string.v_photo); "music" -> stringResource(R.string.v_post_audio)
        "audio" -> Fmt.iso(if (c.optString("format") == "m4a") "M4A" else "MP3 ${c.optInt("kbps", 192)}")
        else -> c.optString("height").toIntOrNull()?.let { Fmt.iso(com.tadaffuq.video.Formats.resName(it)) } ?: stringResource(R.string.v_best)
    }
}

@Composable
private fun taskName(op: String) = stringResource(when (op) { "audio" -> R.string.vt_audio; "compress" -> R.string.vt_compress; "trim" -> R.string.vt_trim; else -> R.string.v_tools })

@Composable
private fun TaskRow(t: MediaTask, act: VideoActions) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp).glass(20).clickable(enabled = t.state == "done") { t.outputs.firstOrNull()?.let { openFile(ctx, it.uri, it.path ?: it.name) } }.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(taskName(t.op), style = MaterialTheme.typography.titleSmall)
                Text(t.outputs.firstOrNull()?.name ?: t.title, style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText)
                if (t.state == "done" && t.op == "compress" && t.srcSize > 0) Text(Fmt.bytes(t.srcSize) + " ← " + Fmt.bytes(t.outSize), style = MaterialTheme.typography.labelMedium, color = T.extra.success)
                if (t.state == "failed") Text(t.error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = T.extra.danger)
            }
            IconButton(onClick = { if (t.active) act.cancelTask(t.id) else act.removeTask(t.id) }) { Icon(Icons.Rounded.Close, stringResource(if (t.active) R.string.cancel else R.string.v_remove), tint = T.extra.secondaryText) }
        }
        if (t.active) ProgressLine(if (t.pct > 0) t.pct / 100f else if (t.state == "running") null else 0f, Tint.MINT.color(), Modifier.padding(top = 8.dp).height(6.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JobMenu(j: Job, act: VideoActions, close: () -> Unit) {
    val ctx = LocalContext.current
    var ask by remember { mutableStateOf(false) }
    var trim by remember { mutableStateOf(false) }
    fun run(f: () -> Unit) { f(); close() }
    ModalBottomSheet(onDismissRequest = close, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        LazyColumn(Modifier.navigationBarsPadding()) {
            item { Text(j.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) }
            item {
                if (j.state == "done") {
                    j.path?.let { Text(Fmt.iso(it), style = MaterialTheme.typography.labelMedium, color = T.extra.secondaryText, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }
                    HubRow(Icons.Rounded.PlayArrow, Tint.MINT, stringResource(R.string.action_open), stringResource(R.string.v_open_desc)) { run { openFile(ctx, j.uri, j.path) } }
                    HubRow(Icons.Rounded.Share, Tint.BLUE, stringResource(R.string.action_share), stringResource(R.string.v_share_desc)) { run { openFile(ctx, j.uri, j.path, share = true) } }
                    if (j.kind == "video") {
                        HubRow(Icons.Rounded.MusicNote, Tint.VIOLET, stringResource(R.string.vt_audio), stringResource(R.string.vt_audio_desc)) { run { act.process(j, "audio", org.json.JSONObject().put("format", "mp3").put("kbps", 192)) } }
                        HubRow(Icons.Rounded.Compress, Tint.AMBER, stringResource(R.string.vt_compress), stringResource(R.string.vt_compress_desc)) { run { act.process(j, "compress", org.json.JSONObject().put("level", "strong").put("codec", "h264")) } }
                    }
                    if (j.kind == "video" || j.kind == "audio") HubRow(Icons.Rounded.ContentCut, Tint.ROSE, stringResource(R.string.vt_trim), stringResource(R.string.vt_trim_desc)) { trim = true }
                } else {
                    if (j.pending) HubRow(Icons.Rounded.PlayArrow, Tint.MINT, stringResource(R.string.v_start_now), stringResource(R.string.v_start_now_desc)) { run { act.startNow(j.id) } }
                    if (!j.active && j.state != "paused" && j.engine != 3) Video.serversFor(j.url).forEach { n ->
                        HubRow(Icons.Rounded.Refresh, Tint.BLUE, sr(R.string.v_try_server, n), stringResource(serverDesc(n))) { run { act.retry(j.id, n) } }
                    }
                    if (j.active || j.state == "paused") HubRow(Icons.Rounded.Close, Tint.CORAL, stringResource(R.string.cancel), stringResource(R.string.v_cancel_desc)) { run { act.cancel(j.id) } }
                }
                HubRow(Icons.AutoMirrored.Rounded.OpenInNew, Tint.SLATE, stringResource(R.string.v_source), Fmt.iso(j.url.substringBefore('#'))) { run { act.openSite(j.url.substringBefore('#')) } }
                Hairline()
                HubRow(Icons.Rounded.Delete, Tint.CORAL, stringResource(R.string.v_remove), stringResource(R.string.v_remove_desc)) { ask = true }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
    if (ask) androidx.compose.material3.AlertDialog(
        onDismissRequest = { ask = false }, title = { Text(stringResource(R.string.v_remove)) }, text = { Text(stringResource(if (j.state == "done") R.string.v_remove_ask_file else R.string.v_remove_ask)) },
        confirmButton = {
            Row {
                if (j.state == "done") TextButton(onClick = { run { act.remove(j.id, true) } }) { Text(stringResource(R.string.v_remove_with_file), color = T.extra.danger) }
                TextButton(onClick = { run { act.remove(j.id, false) } }) { Text(stringResource(R.string.v_remove)) }
            }
        },
        dismissButton = { TextButton(onClick = { ask = false }) { Text(stringResource(R.string.cancel)) } },
    )
    if (trim) TrimDialog({ trim = false }) { a, b -> run { act.process(j, "trim", org.json.JSONObject().put("start", a).put("end", b).put("precise", false)) } }
}

fun serverDesc(n: Int) = when (n) { 2 -> R.string.v_server2; 3 -> R.string.v_server3; else -> R.string.v_server1 }

/** «1:30» أو «90» إلى ثوانٍ، بالأرقام اللاتينية أو العربية؛ null إن لم يُفهم. */
fun parseTime(s: String): Double? {
    val p = s.trim().split(':')
    if (p.size > 3) return null
    return p.map { Fmt.parseNumber(it)?.takeIf { v -> v >= 0 } ?: return null }.fold(0.0) { a, v -> a * 60 + v }
}

@Composable
private fun TrimDialog(close: () -> Unit, done: (Double, Double) -> Unit) {
    var a by rememberSaveable { mutableStateOf("0:00") }
    var b by rememberSaveable { mutableStateOf("") }
    val from = parseTime(a); val to = parseTime(b)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = close, title = { Text(stringResource(R.string.vt_trim)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.vt_trim_help), style = MaterialTheme.typography.bodySmall)
                androidx.compose.material3.OutlinedTextField(a, { a = it }, label = { Text(stringResource(R.string.vt_from)) })
                androidx.compose.material3.OutlinedTextField(b, { b = it }, label = { Text(stringResource(R.string.vt_to)) })
            }
        },
        confirmButton = { TextButton(enabled = from != null && to != null && to > from, onClick = { done(from!!, to!!) }) { Text(stringResource(R.string.vt_trim)) } },
        dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.cancel)) } },
    )
}

fun openFile(ctx: Context, uri: String?, path: String?, share: Boolean = false) {
    val u = Uri.parse(uri ?: return)
    val mime = Video.mime(path)
    val i = if (share) Intent.createChooser(Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null)
    else Intent(Intent.ACTION_VIEW).setDataAndType(u, mime)
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { android.widget.Toast.makeText(ctx, R.string.no_app_to_open, android.widget.Toast.LENGTH_LONG).show() }
}
