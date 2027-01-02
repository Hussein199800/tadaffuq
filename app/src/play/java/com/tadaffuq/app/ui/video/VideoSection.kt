package com.tadaffuq.app.ui.video

import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable

/** نسخة Google Play بلا قسم الفيديو ولا محركه (سياسة المتجر). نسخة GitHub في src/github بالواجهة نفسها. */
object VideoSection {
    const val AVAILABLE = false
    fun start(ctx: Context) = Unit
    fun handles(url: String) = false

    @Composable fun activity(): VideoActivity? = null
    @Composable fun Screen(link: String?, onLinkUsed: () -> Unit, openSite: (String) -> Unit, openSettings: () -> Unit, padding: PaddingValues) = Unit
    @Composable fun SettingsScreen(padding: PaddingValues, onBack: () -> Unit) = Unit
}
