package com.tadaffuq.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.tadaffuq.app.download.DownloadManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TadaffuqApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var manager: DownloadManager
    @Inject lateinit var torrents: com.tadaffuq.app.download.TorrentManager

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        com.tadaffuq.app.download.StorageDirs.init(this)
        manager.start()
        torrents.start()
        com.tadaffuq.app.ui.video.VideoSection.start(this)
    }
}
