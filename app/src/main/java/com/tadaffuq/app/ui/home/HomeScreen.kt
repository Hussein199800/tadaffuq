package com.tadaffuq.app.ui.home

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as A11yRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tadaffuq.app.R
import com.tadaffuq.app.core.Fmt
import com.tadaffuq.app.core.pr
import com.tadaffuq.app.core.sr
import com.tadaffuq.app.ui.MainViewModel
import com.tadaffuq.app.ui.components.Flow
import com.tadaffuq.app.ui.components.FlowRing
import com.tadaffuq.app.ui.components.Role
import com.tadaffuq.app.ui.components.RoleBanner
import com.tadaffuq.app.ui.components.SectionCard
import com.tadaffuq.app.ui.components.SectionHeader
import com.tadaffuq.app.ui.components.Stream
import com.tadaffuq.app.ui.components.Tint
import com.tadaffuq.app.ui.components.ToolTile
import com.tadaffuq.app.ui.components.glass
import com.tadaffuq.app.ui.downloads.TaskCard
import com.tadaffuq.app.ui.downloads.TaskDetailSheet
import com.tadaffuq.app.ui.downloads.primary
import com.tadaffuq.app.ui.holdText
import com.tadaffuq.app.ui.theme.T
import com.tadaffuq.app.ui.video.VideoActivity
import com.tadaffuq.data.TaskStatus

private data class Tool(val title: String, val text: String, val icon: ImageVector, val tint: Tint, val onClick: () -> Unit)

/** يُقرأ عند ضغط المستخدم فقط. */
private fun clipText(ctx: Context): String? =
    runCatching { ctx.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString() }.getOrNull()?.ifBlank { null }

/**
 * الرئيسية: حلقة التدفّق (رافد الفيديو ورافد الملفات بسرعتهما الفعلية)، ثم القسمان الكبيران كل بلونه، ثم الأدوات، ثم ما يجري.
 * [video] = null في نسخة بلا قسم فيديو.
 */
@Composable
fun HomeScreen(vm: MainViewModel, clipboardLink: String?, onAdd: (String?) -> Unit, onOpen: (String) -> Unit, onTorrent: () -> Unit, padding: PaddingValues, video: VideoActivity? = null) {
    val ctx = LocalContext.current
    val tasks by vm.tasks.collectAsState()
    val live by vm.live.collectAsState()
    val history by vm.speedHistory.collectAsState()
    val hold by vm.hold.collectAsState()
    val usage by vm.usage.collectAsState()
    val links by vm.links.collectAsState()
    var detail by remember { mutableStateOf<Long?>(null) }

    val running = tasks.filter { it.status.isActive }
    val waiting = tasks.count { it.status.isWaiting }
    val speed = live.values.sumOf { it.speedBps }
    val today = Fmt.day(System.currentTimeMillis())
    val todayBytes = usage.filter { it.day == today }.sumOf { it.bytes }
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    // التقدم الكلي مما عُرف حجمه فقط
    val known = running.filter { it.totalBytes > 0 }
    val total = known.sumOf { it.totalBytes } + (video?.total ?: 0)
    val got = known.sumOf { live[it.id]?.downloaded ?: it.downloadedBytes } + (video?.done ?: 0)
    val allRunning = running.size + (video?.running ?: 0)
    val allWaiting = waiting + (video?.waiting ?: 0)

    val streams = listOfNotNull(
        video?.let { Stream(stringResource(R.string.tab_video), Icons.Rounded.SmartDisplay, Tint.VIOLET, it.speed, it.running > 0) { onOpen("video") } },
        Stream(stringResource(R.string.tab_files), Icons.Rounded.Download, Tint.BLUE, speed, running.isNotEmpty()) { onOpen("downloads") },
    )
    val tools = listOf(
        Tool(stringResource(R.string.tab_files), stringResource(R.string.card_files), Icons.Rounded.Folder, Tint.AMBER) { onOpen("files") },
        Tool(stringResource(R.string.f_torrent), stringResource(R.string.card_torrent), Icons.Rounded.Hub, Tint.ROSE, onTorrent),
        Tool(stringResource(R.string.link_hub), if (links.isEmpty()) stringResource(R.string.card_links) else pr(R.plurals.links_n, links.size, links.size), Icons.Rounded.Bookmarks, Tint.MINT) { onOpen("links") },
        Tool(stringResource(R.string.vault), stringResource(R.string.card_vault), Icons.Rounded.Lock, Tint.VIOLET) { onOpen("vault") },
        Tool(stringResource(R.string.reports), if (todayBytes > 0) sr(R.string.card_reports_today, Fmt.bytes(todayBytes)) else stringResource(R.string.card_reports), Icons.Rounded.BarChart, Tint.BLUE) { onOpen("reports") },
        Tool(stringResource(R.string.trash), stringResource(R.string.card_trash), Icons.Rounded.DeleteOutline, Tint.CORAL) { onOpen("trash") },
    )

    LazyColumn(contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 20.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_launcher_fg), null, Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Flow.FILES.brush))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                val on = allRunning > 0
                val c = if (on) T.extra.success else T.extra.secondaryText
                Row(Modifier.clip(CircleShape).background(c.copy(alpha = 0.12f)).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Spacer(Modifier.size(8.dp).clip(CircleShape).background(c))
                    Text(if (on || allWaiting > 0) sr(R.string.downloads_sub, allRunning, allWaiting) else stringResource(R.string.home_ready), style = MaterialTheme.typography.labelMedium, color = c)
                }
            }
            FlowRing(streams, if (total > 0) (got.toDouble() / total).toFloat() else null, if (speed > 0) history else emptyList(),
                if (allRunning > 0) sr(R.string.chart_a11y, Fmt.speed(speed + (video?.speed ?: 0))) else stringResource(R.string.home_idle),
                Icons.Rounded.ContentPaste, stringResource(R.string.home_paste), stringResource(if (video != null) R.string.home_paste_text else R.string.home_link_hint), size = if (LocalConfiguration.current.screenHeightDp < 500) 150.dp else 196.dp) {
                if (allRunning > 0) onOpen(if (running.isNotEmpty()) "downloads" else "video") else onAdd(clipText(ctx))
            }
            Spacer(Modifier.height(10.dp))
            LinkBox(clipboardLink, onAdd)
        }
        hold?.let { item { RoleBanner(Role.PAUSE, holdText(it), Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) } }
        item {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (video != null) SectionCard(stringResource(R.string.home_video), stringResource(R.string.home_video_text), busy(video.running, video.waiting), Icons.Rounded.SmartDisplay, Flow.VIDEO, Modifier.weight(1f).fillMaxHeight()) { onOpen("video") }
                SectionCard(stringResource(R.string.home_files), stringResource(R.string.home_files_text), busy(running.size, waiting), Icons.Rounded.Download, Flow.FILES, Modifier.weight(1f).fillMaxHeight()) { onOpen("downloads") }
            }
        }
        val focus = (running + tasks.filter { it.status.isWaiting || it.status == TaskStatus.PAUSED }).take(3)
        if (focus.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.status_in_progress), stringResource(R.string.see_all)) { onOpen("downloads") } }
            items(focus, key = { "f" + it.id }) { t ->
                TaskCard(t, live[t.id], false, false, { detail = t.id }, { detail = t.id }, { primary(vm, t) })
            }
        }
        item { SectionHeader(stringResource(R.string.home_tools)) }
        items(tools.chunked(if (wide) 6 else 3)) { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 16.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { s -> ToolTile(s.title, s.text, s.icon, s.tint, Modifier.weight(1f).fillMaxHeight(), s.onClick) }
            }
        }
        val recent = tasks.filter { it.status == TaskStatus.COMPLETED }.sortedByDescending { it.completedAt }.take(3)
        if (recent.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.recent_done)) }
            items(recent, key = { "r" + it.id }) { t -> TaskCard(t, null, false, false, { detail = t.id }, { detail = t.id }, {}) }
        }
    }
    detail?.let { id -> tasks.firstOrNull { it.id == id }?.let { TaskDetailSheet(it, live[id], vm) { detail = null } } }
}

@Composable
private fun busy(running: Int, waiting: Int): String? = if (running + waiting > 0) sr(R.string.downloads_sub, running, waiting) else null

/** خانة الرابط: ضغطة تفتح نافذة الإضافة. الرابط المنسوخ يظهر فيها إن فُعّل اقتراحه. */
@Composable
private fun LinkBox(clipboardLink: String?, onAdd: (String?) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 54.dp).glass(27, if (clipboardLink != null) T.extra.info else null)
            .clickable(role = A11yRole.Button) { onAdd(clipboardLink) }.padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Rounded.Link, null, tint = T.extra.info, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            if (clipboardLink == null) Text(stringResource(R.string.home_type_link), style = MaterialTheme.typography.bodyMedium, color = T.extra.secondaryText)
            else {
                Text(stringResource(R.string.clip_found), style = MaterialTheme.typography.labelMedium, color = T.extra.info, fontWeight = FontWeight.SemiBold)
                Text(Fmt.iso(clipboardLink), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
