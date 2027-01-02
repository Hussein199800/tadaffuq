package com.tadaffuq.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.SmartDisplay
import com.tadaffuq.app.R
import com.tadaffuq.app.ui.components.AppTab
import com.tadaffuq.app.ui.components.Tint
import com.tadaffuq.app.ui.video.VideoSection

/** خمسة تبويبات: «الفيديو» قسم قائم بذاته. في نسخة Play (بلا قسم فيديو) تحل «الملفات» مكانه. */
fun appTabs(): List<AppTab> = listOfNotNull(
    AppTab("home", R.string.tab_home, Icons.Rounded.Home, Tint.BLUE),
    AppTab("video", R.string.tab_video, Icons.Rounded.SmartDisplay, Tint.ROSE).takeIf { VideoSection.AVAILABLE },
    AppTab("downloads", R.string.tab_downloads, Icons.Rounded.Download, Tint.MINT),
    AppTab("browser", R.string.tab_browser, Icons.Rounded.Language, Tint.VIOLET),
    AppTab("files", R.string.tab_files, Icons.Rounded.Folder, Tint.AMBER).takeIf { !VideoSection.AVAILABLE },
    AppTab("more", R.string.tab_more, Icons.Rounded.MoreHoriz, Tint.CORAL),
)
