package com.tadaffuq.app.ui.video

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tadaffuq.app.R
import com.tadaffuq.app.core.Fmt
import com.tadaffuq.app.core.sr
import com.tadaffuq.app.ui.components.ChoiceRow
import com.tadaffuq.app.ui.components.Role
import com.tadaffuq.app.ui.components.RoleBanner
import com.tadaffuq.app.ui.components.RoleButton
import com.tadaffuq.app.ui.components.Segments
import com.tadaffuq.app.ui.components.Tint
import com.tadaffuq.app.ui.components.ToggleRow
import com.tadaffuq.app.ui.components.color
import com.tadaffuq.app.ui.theme.T
import com.tadaffuq.video.Choice
import com.tadaffuq.video.Formats
import com.tadaffuq.video.Info
import com.tadaffuq.video.Problem
import com.tadaffuq.video.Sub
import com.tadaffuq.video.Video
import com.tadaffuq.video.VideoSettings
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LookSheet(look: Look, vm: VideoViewModel, openSettings: () -> Unit) {
    val s by vm.settings.collectAsState()
    ModalBottomSheet(onDismissRequest = vm::closeLook, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        val ctx = LocalContext.current
        fun started() { vm.closeLook(); android.widget.Toast.makeText(ctx, R.string.v_added, android.widget.Toast.LENGTH_SHORT).show() }
        LookContent(look, s, retry = { vm.inspect(look.url) }, settings = { vm.closeLook(); openSettings() },
            single = { i, c, n -> vm.add(i, c, n); started() }, playlist = { p, k, c -> vm.add(p, k, c); started() }, album = { a, k, m -> vm.add(a, k, m); started() })
    }
}

@Composable
fun LookContent(look: Look, s: VideoSettings, retry: () -> Unit, settings: () -> Unit, single: (Info.Single, Choice, Int) -> Unit, playlist: (Info.Playlist, Set<Int>, Choice) -> Unit, album: (Info.Album, Set<Int>, Boolean) -> Unit) {
    when (look) {
        is Look.Loading -> Column(Modifier.fillMaxWidth().padding(32.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(color = Tint.VIOLET.color())
            Text(stringResource(R.string.v_looking), style = MaterialTheme.typography.titleMedium)
            Text(Fmt.iso(look.url), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText)
            Text(stringResource(R.string.v_looking_text), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText)
        }
        is Look.Failed -> Failed(look, retry, settings)
        is Look.Ready -> when (val i = look.info) {
            is Info.Single -> Single(i, s, single)
            is Info.Playlist -> Playlist(i, s, playlist)
            is Info.Album -> Album(i, album)
        }
    }
}

@Composable
private fun Failed(look: Look.Failed, retry: () -> Unit, settings: () -> Unit) {
    var detail by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RoleBanner(Role.DELETE, problemTitle(look.problem))
        Text(problemFix(look.problem), style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (look.problem != Problem.UNSUPPORTED) RoleButton(Role.ADD, stringResource(R.string.action_retry), retry, filled = true, icon = null)
            if (look.problem == Problem.LOGIN || look.problem == Problem.BOT || look.problem == Problem.SITE_CHANGED) RoleButton(Role.ADD, stringResource(R.string.v_settings), settings, icon = null)
        }
        TextButton(onClick = { detail = !detail }) { Text(stringResource(R.string.v_detail)) }
        if (detail) androidx.compose.foundation.text.selection.SelectionContainer { Text(Fmt.iso(look.detail.take(1200)), style = MaterialTheme.typography.labelSmall, color = T.extra.secondaryText) }
    }
}

/** فيديو بدقة أو صوت بصيغة؛ الدقات هي الموجودة فعلاً في المقطع. */
@Composable
private fun Picker(c: Choice, heights: List<Int>?, set: (Choice) -> Unit) {
    val max = heights?.firstOrNull()
    val avail = Formats.HEIGHTS.filter { max == null || it <= max * 1.1 }
    Segments(listOf(false to stringResource(R.string.v_kind_video), true to stringResource(R.string.v_kind_audio)), c.audio, Tint.VIOLET.color(), Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { set(c.copy(audio = it)) }
    if (!c.audio) ChoiceRow(stringResource(R.string.v_quality), stringResource(R.string.v_quality_desc), listOf(0 to stringResource(R.string.v_best)) + avail.map { it to Fmt.iso(Formats.resName(it)) }, c.height) { set(c.copy(height = it)) }
    else ChoiceRow(stringResource(R.string.v_audio_format), stringResource(R.string.v_audio_format_desc), audioOptions(), if (c.format == "m4a") 0 else c.kbps) { v -> set(if (v == 0) c.copy(format = "m4a") else c.copy(format = "mp3", kbps = v)) }
}

fun audioOptions() = Formats.KBPS.map { it to Fmt.iso("MP3 $it") } + (0 to Fmt.iso("M4A"))

private fun initial(s: VideoSettings, heights: List<Int>? = null): Choice {
    val max = heights?.firstOrNull() ?: Int.MAX_VALUE
    return Choice(height = if (s.height > max) 0 else s.height, format = s.format, kbps = s.kbps)
}

@Composable
private fun DownloadButton(label: String, enabled: Boolean = true, onClick: () -> Unit) =
    RoleButton(Role.START, label, onClick, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).heightIn(min = 54.dp), filled = true, enabled = enabled, icon = Icons.Rounded.Download)

@Composable
private fun Sheet(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit, button: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
    LazyColumn(Modifier.weight(1f, fill = false), content = content)
    button()
}

@Composable
private fun Single(i: Info.Single, s: VideoSettings, add: (Info.Single, Choice, Int) -> Unit) {
    var c by remember(i) { mutableStateOf(initial(s, i.heights).let { if (i.heights.isEmpty() && "soundcloud" in i.url) it.copy(audio = true) else it }) }
    var server by remember(i) { mutableStateOf(0) }
    var more by remember(i) { mutableStateOf(false) }
    val servers = Video.serversFor(i.url)
    Sheet({
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Thumb(null, i.thumb, c.kind, Modifier.fillMaxWidth().aspectRatio(16f / 8f))
                Text(i.title, style = MaterialTheme.typography.titleMedium)
                Text(listOfNotNull(i.uploader.ifBlank { null }, if (i.durationSec > 0) Fmt.duration(i.durationSec) else null, stringResource(siteName(com.tadaffuq.video.Sites.of(i.url)))).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText)
            }
        }
        item { Column { Picker(c, i.heights) { c = it } } }
        if (!c.audio) item { ToggleRow(stringResource(R.string.v_whatsapp), stringResource(R.string.v_whatsapp_desc), c.whatsapp) { c = c.copy(whatsapp = it) } }
        item { TextButton(onClick = { more = !more }, modifier = Modifier.padding(horizontal = 8.dp)) { Text(stringResource(if (more) R.string.v_less else R.string.v_more)) } }
        if (more) {
            if (!c.audio && i.subs.isNotEmpty()) item {
                ChoiceRow(stringResource(R.string.v_subs), stringResource(R.string.v_subs_desc), listOf<Pair<String?, String>>(null to stringResource(R.string.v_subs_none)) + i.subs.take(20).map { t ->
                    t.lang to langName(t.lang) + if (t.auto) " · " + stringResource(R.string.v_subs_auto) else ""
                }, c.sub?.lang) { l -> c = c.copy(sub = i.subs.firstOrNull { it.lang == l }?.let { Sub(it.lang, it.auto, c.sub?.embed ?: false) }) }
                c.sub?.let { sub -> ToggleRow(stringResource(R.string.v_subs_embed), stringResource(R.string.v_subs_embed_desc), sub.embed) { c = c.copy(sub = sub.copy(embed = it)) } }
            }
            item {
                ChoiceRow(stringResource(R.string.v_server), stringResource(if (server == 0) R.string.v_server_auto_desc else serverDesc(server)),
                    listOf(0 to stringResource(R.string.auto)) + servers.map { it to sr(R.string.v_server_n, it) }, server) { server = it }
            }
        }
    }) { DownloadButton(stringResource(R.string.v_download)) { add(i, c, server) } }
}

private fun langName(code: String): String {
    val base = code.removeSuffix("-orig")
    val l = Locale.forLanguageTag(base)
    return l.getDisplayName(Locale.getDefault()).ifBlank { base }
}

@Composable
private fun Playlist(p: Info.Playlist, s: VideoSettings, add: (Info.Playlist, Set<Int>, Choice) -> Unit) {
    val all = remember(p) { p.entries.indices.filter { p.entries[it].available }.toSet() }
    var picked by remember(p) { mutableStateOf(all) }
    var c by remember(p) { mutableStateOf(initial(s)) }
    Sheet({
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(p.title.ifBlank { stringResource(R.string.v_playlist) }, style = MaterialTheme.typography.titleMedium)
                Text(sr(R.string.v_picked_n, picked.size, p.entries.size), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText)
            }
        }
        item { Column { Picker(c, null) { c = it } } }
        item { TextButton(onClick = { picked = if (picked.size == all.size) emptySet() else all }, modifier = Modifier.padding(horizontal = 8.dp)) { Text(stringResource(if (picked.size == all.size) R.string.select_none else R.string.select_all)) } }
        itemsIndexed(p.entries) { n, e ->
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(enabled = e.available) { picked = if (n in picked) picked - n else picked + n }.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(n in picked, { picked = if (it) picked + n else picked - n }, enabled = e.available)
                Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                    Text(e.title.ifBlank { Fmt.iso("${n + 1}") }, style = MaterialTheme.typography.bodyMedium, color = if (e.available) MaterialTheme.colorScheme.onSurface else T.extra.secondaryText)
                    Text(if (!e.available) stringResource(R.string.v_unavailable) else if (e.durationSec > 0) Fmt.duration(e.durationSec) else "", style = MaterialTheme.typography.labelSmall, color = T.extra.secondaryText)
                }
            }
        }
    }) { DownloadButton(sr(R.string.v_download_n, picked.size), picked.isNotEmpty()) { add(p, picked, c) } }
}

@Composable
private fun Album(a: Info.Album, add: (Info.Album, Set<Int>, Boolean) -> Unit) {
    val all = remember(a) { a.photos.map { it.index }.toSet() }
    var picked by remember(a) { mutableStateOf(all) }
    var audio by remember(a) { mutableStateOf(false) }
    Sheet({
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(a.title.ifBlank { stringResource(R.string.v_album) }, style = MaterialTheme.typography.titleMedium)
                Text(sr(R.string.v_picked_n, picked.size, a.photos.size), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText)
            }
        }
        if (a.audio != null) item { ToggleRow(stringResource(R.string.v_post_audio), stringResource(R.string.v_post_audio_desc), audio) { audio = it } }
        itemsIndexed(a.photos.chunked(3)) { _, row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { p ->
                    Column(Modifier.weight(1f).clickable { picked = if (p.index in picked) picked - p.index else picked + p.index }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Thumb(null, p.urls.first(), "image", Modifier.fillMaxWidth().aspectRatio(1f))
                        Checkbox(p.index in picked, { picked = if (it) picked + p.index else picked - p.index })
                    }
                }
                repeat(3 - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
            }
        }
    }) { DownloadButton(sr(R.string.v_download_n, picked.size + if (audio) 1 else 0), picked.isNotEmpty() || audio) { add(a, picked, audio) } }
}
