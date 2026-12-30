package com.tadaffuq.app.ui.home

import android.content.ClipboardManager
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as A11yRole
import androidx.compose.ui.unit.dp
import com.tadaffuq.app.R
import com.tadaffuq.app.core.Fmt
import com.tadaffuq.app.core.pr
import com.tadaffuq.app.core.sr
import com.tadaffuq.app.ui.MainViewModel
import com.tadaffuq.app.ui.components.Card
import com.tadaffuq.app.ui.components.Hero
import com.tadaffuq.app.ui.components.Role
import com.tadaffuq.app.ui.components.RoleBanner
import com.tadaffuq.app.ui.components.SectionHeader
import com.tadaffuq.app.ui.components.ServiceCard
import com.tadaffuq.app.ui.components.SpeedChart
import com.tadaffuq.app.ui.components.Tint
import com.tadaffuq.app.ui.downloads.TaskCard
import com.tadaffuq.app.ui.downloads.TaskDetailSheet
import com.tadaffuq.app.ui.downloads.primary
import com.tadaffuq.app.ui.holdText
import com.tadaffuq.app.ui.theme.T
import com.tadaffuq.data.TaskStatus

private data class Service(val title: String, val text: String, val art: Int, val tint: Tint, val onClick: () -> Unit)

/**
 * الرئيسية: خانة رابط واحدة في الرأس، ثم بطاقات الأقسام، ثم ما يجري الآن.
 * السرعة ورسمها يظهران أثناء التنزيل فقط (لا رسوم فارغة ولا أصفار).
 */
@Composable
fun HomeScreen(vm: MainViewModel, clipboardLink: String?, onAdd: (String?) -> Unit, onOpen: (String) -> Unit, onTorrent: () -> Unit, padding: PaddingValues) {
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

    val services = listOf(
        Service(stringResource(R.string.tab_browser), stringResource(R.string.card_browser), R.drawable.art_browser, Tint.VIOLET) { onOpen("browser") },
        Service(stringResource(R.string.f_torrent), stringResource(R.string.card_torrent), R.drawable.art_torrent, Tint.ROSE, onTorrent),
        Service(stringResource(R.string.link_hub), if (links.isEmpty()) stringResource(R.string.card_links) else pr(R.plurals.links_n, links.size, links.size), R.drawable.art_links, Tint.MINT) { onOpen("links") },
        Service(stringResource(R.string.vault), stringResource(R.string.card_vault), R.drawable.art_vault, Tint.CORAL) { onOpen("vault") },
        Service(stringResource(R.string.reports), if (todayBytes > 0) sr(R.string.card_reports_today, Fmt.bytes(todayBytes)) else stringResource(R.string.card_reports), R.drawable.art_reports, Tint.BLUE) { onOpen("reports") },
        Service(stringResource(R.string.trash), stringResource(R.string.card_trash), R.drawable.art_trash, Tint.AMBER) { onOpen("trash") },
    )

    LazyColumn(contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 20.dp)) {
        item {
            Hero(bleed = !wide) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.ic_launcher_fg), null, Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.12f)))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(if (running.isEmpty()) stringResource(R.string.home_idle) else sr(R.string.downloads_sub, running.size, waiting),
                            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinkBox(clipboardLink, onAdd)
            }
        }
        hold?.let { item { RoleBanner(Role.PAUSE, holdText(it), Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) } }
        if (running.isNotEmpty() && (speed > 0 || history.any { it > 0 })) item {
            Card(onClick = { onOpen("downloads") }, padding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.speed_now), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText, modifier = Modifier.weight(1f))
                    Text(Fmt.speed(speed), style = MaterialTheme.typography.titleMedium, color = T.extra.chartLine)
                }
                Spacer(Modifier.height(6.dp))
                SpeedChart(history, description = sr(R.string.chart_a11y, Fmt.speed(speed)), height = 40.dp)
            }
        }
        items(services.chunked(if (wide) 3 else 2)) { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = 16.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { s -> ServiceCard(s.title, s.text, s.art, s.tint, Modifier.weight(1f).fillMaxHeight(), s.onClick) }
            }
        }
        val focus = (running + tasks.filter { it.status.isWaiting || it.status == TaskStatus.PAUSED }).take(3)
        if (focus.isNotEmpty()) {
            item { SectionHeader(stringResource(R.string.status_in_progress), stringResource(R.string.see_all)) { onOpen("downloads") } }
            items(focus, key = { "f" + it.id }) { t ->
                TaskCard(t, live[t.id], false, false, { detail = t.id }, { detail = t.id }, { primary(vm, t) })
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

/** خانة الرابط: ضغطة تفتح نافذة الإضافة، وزر اللصق يقرأ الحافظة عند الضغط فقط. الرابط المنسوخ يظهر فيها إن فُعّل اقتراحه. */
@Composable
private fun LinkBox(clipboardLink: String?, onAdd: (String?) -> Unit) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).background(T.extra.card)
            .clickable(role = A11yRole.Button) { onAdd(clipboardLink) }.padding(start = 14.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Link, null, tint = T.extra.info, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 6.dp)) {
            if (clipboardLink == null) Text(stringResource(R.string.home_link_hint), style = MaterialTheme.typography.bodyMedium, color = T.extra.secondaryText)
            else {
                Text(stringResource(R.string.clip_found), style = MaterialTheme.typography.labelMedium, color = T.extra.info)
                Text(Fmt.iso(clipboardLink), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        IconButton(onClick = {
            val text = runCatching { ctx.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString() }.getOrNull()
            onAdd(text?.ifBlank { null })
        }) { Icon(Icons.Rounded.ContentPaste, stringResource(R.string.paste), tint = T.extra.info, modifier = Modifier.size(20.dp)) }
    }
}
