package com.tadaffuq.app.ui.video

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tadaffuq.app.R
import com.tadaffuq.app.core.Fmt
import com.tadaffuq.app.core.sr
import com.tadaffuq.app.ui.components.Card
import com.tadaffuq.app.ui.components.ChoiceRow
import com.tadaffuq.app.ui.components.Hairline
import com.tadaffuq.app.ui.components.HowItWorks
import com.tadaffuq.app.ui.components.Role
import com.tadaffuq.app.ui.components.RoleButton
import com.tadaffuq.app.ui.components.SectionHeader
import com.tadaffuq.app.ui.components.SettingRow
import com.tadaffuq.app.ui.components.Tint
import com.tadaffuq.app.ui.components.ToggleRow
import com.tadaffuq.app.ui.more.SubTitle
import com.tadaffuq.app.ui.theme.T
import com.tadaffuq.video.EngineState
import com.tadaffuq.video.Formats
import com.tadaffuq.video.Schedule
import com.tadaffuq.video.VideoSettings

@Composable
fun VideoSettingsScreen(padding: PaddingValues, back: () -> Unit, vm: VideoViewModel = viewModel()) {
    val s by vm.settings.collectAsState()
    val engine by vm.engine.collectAsState()
    val update by vm.update.collectAsState()
    val cookies by vm.cookies.collectAsState()
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { vm.loadEngine() }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importCookies(uri) { ok -> android.widget.Toast.makeText(ctx, if (ok) R.string.v_cookies_ok else R.string.v_cookies_bad, android.widget.Toast.LENGTH_LONG).show() }
    }
    VideoSettingsContent(s, engine, update, cookies, vm::set, vm::updateEngine, { runCatching { pick.launch(arrayOf("*/*")) } }, vm::clearCookies, padding, back)
}

@Composable
fun VideoSettingsContent(
    s: VideoSettings, engine: EngineState?, update: Update, cookies: Boolean, set: ((VideoSettings) -> VideoSettings) -> Unit,
    onUpdate: () -> Unit, pickCookies: () -> Unit, clearCookies: () -> Unit, padding: PaddingValues, back: () -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp)) {
        item { SubTitle(stringResource(R.string.v_settings), onBack = back) }
        item {
            Text(stringResource(R.string.v_settings_sub), style = MaterialTheme.typography.bodyMedium, color = T.extra.secondaryText, modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp))
            SectionHeader(stringResource(R.string.v_engine))
            Card {
                Text(stringResource(R.string.v_engine_name), style = MaterialTheme.typography.titleSmall)
                Text(when { engine == null -> stringResource(R.string.v_engine_loading); engine.version == null -> stringResource(R.string.v_engine_missing); else -> sr(R.string.v_engine_ver, Fmt.iso(engine.version!!)) },
                    style = MaterialTheme.typography.bodyMedium, color = if (engine != null && engine.version == null) T.extra.danger else MaterialTheme.colorScheme.onSurface)
                if (engine != null && engine.updatedAt > 0) Text(sr(R.string.v_engine_updated, Fmt.date(engine.updatedAt)), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText)
                Text(stringResource(R.string.v_engine_desc), style = MaterialTheme.typography.bodySmall, color = T.extra.secondaryText, modifier = Modifier.padding(vertical = 4.dp))
                when (update) {
                    Update.DONE -> Text(stringResource(R.string.v_upd_done), color = T.extra.success, style = MaterialTheme.typography.labelLarge)
                    Update.LATEST -> Text(stringResource(R.string.v_upd_latest), color = T.extra.success, style = MaterialTheme.typography.labelLarge)
                    Update.FAILED -> Text(stringResource(R.string.v_upd_failed), color = T.extra.danger, style = MaterialTheme.typography.labelLarge)
                    else -> Unit
                }
                RoleButton(Role.ADD, stringResource(if (update == Update.RUNNING) R.string.v_upd_running else R.string.v_upd), onUpdate, Modifier.padding(top = 8.dp), filled = true, enabled = update != Update.RUNNING, icon = Icons.Rounded.Refresh)
            }
            Card(padding = PaddingValues(vertical = 4.dp)) {
                ToggleRow(stringResource(R.string.v_auto_server), stringResource(R.string.v_auto_server_desc), s.autoServer) { v -> set { it.copy(autoServer = v) } }
                HowItWorks(stringResource(R.string.v_server1) + "\n" + stringResource(R.string.v_server2) + "\n" + stringResource(R.string.v_server3))
                Hairline()
                ToggleRow(stringResource(R.string.v_nightly), stringResource(R.string.v_nightly_desc), s.nightly) { v -> set { it.copy(nightly = v) } }
            }
        }
        item {
            SectionHeader(stringResource(R.string.v_defaults))
            Card(padding = PaddingValues(vertical = 4.dp)) {
                ChoiceRow(stringResource(R.string.v_quality), stringResource(R.string.v_quality_def), listOf(0 to stringResource(R.string.v_best)) + Formats.HEIGHTS.map { it to Fmt.iso(Formats.resName(it)) }, s.height) { v -> set { it.copy(height = v) } }
                Hairline()
                ChoiceRow(stringResource(R.string.v_audio_format), stringResource(R.string.v_audio_format_desc), audioOptions(), if (s.format == "m4a") 0 else s.kbps) { v -> set { if (v == 0) it.copy(format = "m4a") else it.copy(format = "mp3", kbps = v) } }
                Hairline()
                SettingRow(stringResource(R.string.v_folder), stringResource(R.string.v_folder_desc), Icons.Rounded.Folder, tint = Tint.AMBER)
            }
        }
        item {
            SectionHeader(stringResource(R.string.v_speed))
            Card(padding = PaddingValues(vertical = 4.dp)) {
                ChoiceRow(stringResource(R.string.v_parallel), stringResource(R.string.v_parallel_desc), listOf(1, 2, 3).map { it to Fmt.iso("$it") }, s.parallel) { v -> set { it.copy(parallel = v) } }
                Hairline()
                ChoiceRow(stringResource(R.string.v_parts), stringResource(R.string.v_parts_desc), listOf(2, 4, 8).map { it to Fmt.iso("$it") }, s.connections) { v -> set { it.copy(connections = v) } }
                Hairline()
                ToggleRow(stringResource(R.string.v_aria2), stringResource(R.string.v_aria2_desc), s.aria2) { v -> set { it.copy(aria2 = v) } }
                Hairline()
                ChoiceRow(stringResource(R.string.v_retries), stringResource(R.string.v_retries_desc), listOf(0, 3, 5, 10).map { it to Fmt.iso("$it") }, s.retries) { v -> set { it.copy(retries = v) } }
            }
        }
        item {
            SectionHeader(stringResource(R.string.v_when))
            Card(padding = PaddingValues(vertical = 4.dp)) {
                ToggleRow(stringResource(R.string.wifi_only), stringResource(R.string.v_wifi_desc), s.wifiOnly) { v -> set { it.copy(wifiOnly = v) } }
                Hairline()
                ToggleRow(stringResource(R.string.v_window), stringResource(R.string.v_window_desc), s.window.on) { v -> set { it.copy(window = it.window.copy(on = v)) } }
                if (s.window.on) {
                    fun hours(list: List<Int>) = list.map { it * 60 to Fmt.iso("%02d:00".format(java.util.Locale.ROOT, it)) }
                    ChoiceRow(stringResource(R.string.vt_from), null, hours(listOf(22, 23, 0, 1, 2, 3)), s.window.fromMin) { v -> set { it.copy(window = Schedule.Window(true, v, it.window.toMin)) } }
                    ChoiceRow(stringResource(R.string.vt_to), null, hours(listOf(5, 6, 7, 8, 9)), s.window.toMin) { v -> set { it.copy(window = Schedule.Window(true, it.window.fromMin, v)) } }
                }
            }
        }
        item {
            SectionHeader(stringResource(R.string.v_account))
            Card(padding = PaddingValues(vertical = 4.dp)) {
                SettingRow(stringResource(R.string.v_cookies), stringResource(R.string.v_cookies_desc), Icons.Rounded.Cookie, onClick = pickCookies, tint = Tint.CORAL, value = stringResource(if (cookies) R.string.v_cookies_on else R.string.v_cookies_off))
                if (cookies) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) { RoleButton(Role.DELETE, stringResource(R.string.v_cookies_clear), clearCookies) }
            }
        }
    }
}
