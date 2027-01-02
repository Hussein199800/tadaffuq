package com.tadaffuq.app.ui.video

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tadaffuq.video.Choice
import com.tadaffuq.video.EngineState
import com.tadaffuq.video.Info
import com.tadaffuq.video.Job
import com.tadaffuq.video.MediaTask
import com.tadaffuq.video.Problem
import com.tadaffuq.video.Video
import com.tadaffuq.video.VideoSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** فحص رابط: يجري، أو وصل، أو تعذّر بسبب معروف. */
sealed interface Look {
    val url: String
    data class Loading(override val url: String) : Look
    data class Ready(override val url: String, val info: Info) : Look
    data class Failed(override val url: String, val problem: Problem, val detail: String) : Look
}

data class VideoList(val jobs: List<Job> = emptyList(), val tasks: List<MediaTask> = emptyList())

enum class Update { IDLE, RUNNING, DONE, LATEST, FAILED }

class VideoViewModel(private val app: Application) : AndroidViewModel(app) {
    val list: StateFlow<VideoList> = Video.changes.map { VideoList(Video.jobs(app), Video.tasks(app)) }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VideoList())
    val look = MutableStateFlow<Look?>(null)
    val settings = MutableStateFlow(Video.settings(app))
    val engine = MutableStateFlow<EngineState?>(null)
    val update = MutableStateFlow(Update.IDLE)
    val cookies = MutableStateFlow(Video.hasCookies(app))

    fun inspect(url: String) {
        look.value = Look.Loading(url)
        viewModelScope.launch(Dispatchers.IO) {
            val r = runCatching { Look.Ready(url, Video.info(app, url)) }.getOrElse { Look.Failed(url, Problem.of(it.message), it.message ?: it.toString()) }
            // أُغلقت النافذة أو فُحص رابط آخر أثناء الانتظار
            if ((look.value as? Look.Loading)?.url == url) look.value = r
        }
    }

    fun closeLook() { look.value = null }

    private fun io(block: () -> Unit) { viewModelScope.launch(Dispatchers.IO) { block() } }

    fun add(i: Info.Single, c: Choice, server: Int) = io { Video.add(app, i, c, server) }
    fun add(p: Info.Playlist, picked: Set<Int>, c: Choice) = io { Video.add(app, p, picked, c) }
    fun add(a: Info.Album, picked: Set<Int>, audio: Boolean) = io { Video.add(app, a, picked, audio) }
    fun pause(id: String) = io { Video.pause(app, id) }
    fun resume(id: String) = io { Video.resume(app, id) }
    fun cancel(id: String) = io { Video.cancel(app, id) }
    fun startNow(id: String) = io { Video.startNow(app, id) }
    fun retry(id: String, server: Int = 0) = io { Video.retry(app, id, server) }
    fun remove(id: String, file: Boolean) = io { Video.remove(app, id, file) }
    fun process(j: Job, op: String, params: org.json.JSONObject = org.json.JSONObject()) = io { Video.process(app, j, op, params) }
    fun cancelTask(id: String) = io { Video.cancelTask(app, id) }
    fun removeTask(id: String) = io { Video.removeTask(app, id) }

    fun set(f: (VideoSettings) -> VideoSettings) {
        settings.value = f(settings.value)
        val s = settings.value
        io { Video.save(app, s) }
    }

    fun loadEngine() = io { engine.value = Video.engine(app) }
    fun updateEngine() {
        if (update.value == Update.RUNNING) return
        update.value = Update.RUNNING
        io {
            update.value = runCatching { if (Video.updateEngine(app)) Update.DONE else Update.LATEST }.getOrDefault(Update.FAILED)
            engine.value = Video.engine(app)
        }
    }
    fun importCookies(uri: Uri, done: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = kotlinx.coroutines.withContext(Dispatchers.IO) { runCatching { Video.importCookies(app, uri) }.getOrDefault(false) }
            cookies.value = Video.hasCookies(app)
            done(ok)
        }
    }
    fun clearCookies() { Video.clearCookies(app); cookies.value = false }
}
