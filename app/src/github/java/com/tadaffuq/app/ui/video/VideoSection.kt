package com.tadaffuq.app.ui.video

import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.tadaffuq.video.Video

/** قسم الفيديو (محرك سَيْل) كما تراه بقية الواجهة. نسخة Play لها بديل فارغ في src/play. */
object VideoSection {
    const val AVAILABLE = true
    fun start(ctx: Context) = Video.start(ctx)
    fun handles(url: String) = Video.isVideoLink(url)

    @Composable fun activity(): VideoActivity? {
        val ctx = LocalContext.current
        val tick by Video.changes.collectAsState()
        return remember(tick) {
            val jobs = Video.jobs(ctx)
            val run = jobs.filter { it.state == "running" }
            VideoActivity(run.size, jobs.count { it.pending }, run.sumOf { it.speed }, run.filter { it.total > 0 }.sumOf { it.downloaded }, run.sumOf { it.total })
        }
    }

    @Composable fun Screen(link: String?, onLinkUsed: () -> Unit, openSite: (String) -> Unit, openSettings: () -> Unit, padding: PaddingValues) =
        VideoScreen(link, onLinkUsed, openSite, openSettings, padding)

    @Composable fun SettingsScreen(padding: PaddingValues, onBack: () -> Unit) = VideoSettingsScreen(padding, onBack)
}
