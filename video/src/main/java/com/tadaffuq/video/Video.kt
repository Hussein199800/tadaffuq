package com.tadaffuq.video

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** إعدادات قسم الفيديو وحده؛ لا علاقة لها بإعدادات تنزيل الملفات. */
data class VideoSettings(
    val height: Int = 0,
    val format: String = "mp3",
    val kbps: Int = 192,
    val parallel: Int = 1,
    val connections: Int = 4,
    val aria2: Boolean = false,
    val retries: Int = 5,
    val autoServer: Boolean = true,
    val wifiOnly: Boolean = false,
    val nightly: Boolean = false,
    val window: Schedule.Window = Schedule.Window(false, 60, 420),
)

data class EngineState(val version: String?, val updatedAt: Long, val ready: Boolean)

/** باب قسم الفيديو الوحيد: الواجهة لا تلمس المحركات ولا الطابور مباشرة. */
object Video {
    const val ACTION_OPEN = "com.tadaffuq.app.VIDEO"
    val changes get() = Bus.changes

    /** عند بدء العملية: ما كان «يعمل» انقطع، فيعود إلى الطابور ويكمل ملفه الجزئي. */
    fun start(ctx: Context) {
        val store = Bus.store(ctx)
        store.recoverInterrupted()
        if (store.all().any { it.pending }) { DownloadWorker.kick(ctx); DownloadWorker.scheduleNext(ctx) }
        EngineUpdateWorker.schedule(ctx)
        val tasks = Bus.tasks(ctx)
        tasks.recoverInterrupted()
        if (tasks.all().any { it.state == "queued" }) MediaWorker.kick(ctx)
    }

    /** موقع فيديو أو صوت معروف: رابطه يذهب إلى قسم الفيديو لا إلى مدير الملفات. */
    fun isVideoLink(url: String): Boolean {
        val u = runCatching { java.net.URI(url.trim()) }.getOrNull() ?: return false
        if (u.scheme?.lowercase() !in setOf("http", "https")) return false
        val host = u.host?.lowercase() ?: return false
        val path = u.path.orEmpty().trim('/')
        // الصفحة الرئيسية للموقع ليست مقطعاً، إلا القنوات والحسابات فلها مسار
        if (path.isEmpty() && u.query.isNullOrEmpty()) return false
        return Sites.of(url) != "other" || MORE.any { host == it || host.endsWith(".$it") }
    }

    private val MORE = listOf("soundcloud.com", "bandcamp.com", "vimeo.com", "dailymotion.com", "dai.ly", "twitch.tv", "reddit.com", "pinterest.com", "pin.it", "threads.net", "snapchat.com", "likee.video", "ted.com", "bilibili.com", "rumble.com", "ok.ru", "vk.com")

    // ---------- فحص الرابط ----------

    /** يحجب: يُستدعى من خيط خلفي. السيرفر 1 ثم البدائل التي تدعم الرابط. */
    fun info(ctx: Context, url: String): Info {
        if (TikTokPhotos.isPhotoUrl(url)) return Info.parse(TikTokPhotos.toJson(TikTokPhotos.read(url)))
        val json = try {
            Engine.info(ctx, url, Bus.cookies(ctx).takeIf { it.exists() })
        } catch (e: Exception) {
            // رابط تيك توك مختصر لمنشور صور يُعرف بعد فتحه؛ وفيديو تيك توك يقرؤه السيرفر 3 من الصفحة نفسها
            (if (Sites.of(url) == "tiktok") runCatching { TikTokPhotos.toJson(TikTokPhotos.read(url)) }.getOrNull() else null)
                ?: (if (TikTokVideo.supports(url)) runCatching { TikTokVideo.toJson(TikTokVideo.read(url).video) }.getOrNull() else null)
                ?: (if (Server2.supports(url) && Failure.classify(e.message) != Failure.Kind.PERMANENT) runCatching { Server2.info(url) }.getOrNull() else null)
                ?: throw e
        }
        return Info.parse(json)
    }

    /** السيرفرات التي تدعم الرابط بترتيب التجربة التلقائية. */
    fun serversFor(url: String): List<Int> = buildList {
        add(1)
        if (Server2.supports(url)) add(2)
        if (TikTokVideo.supports(url)) add(3)
    }

    /** رقم السيرفر الظاهر من محرك المهمة؛ null لصور تيك توك. */
    fun serverOf(engine: Int): Int? = when (engine) { 1 -> 1; 2 -> 2; 4 -> 3; else -> null }

    // ---------- الطابور ----------

    fun jobs(ctx: Context): List<Job> = Bus.store(ctx).all()
    fun tasks(ctx: Context): List<MediaTask> = Bus.tasks(ctx).all()

    private fun id() = UUID.randomUUID().toString().replace("-", "").take(16)

    private fun job(ctx: Context, url: String, title: String, c: Choice, thumb: String?, author: String?, folder: String?, server: Int, now: Long): Job {
        val s = settings(ctx)
        return Job(
            id = id(), url = url, title = title.ifBlank { url }, kind = c.kind, args = Formats.args(c, s.connections, s.aria2), thumb = thumb,
            site = Sites.of(url), folder = folder, author = author, choice = c.toJson().toString(), engine = Bus.engineOf(server) ?: 1, wifiOnly = s.wifiOnly, createdAt = now,
        )
    }

    fun add(ctx: Context, i: Info.Single, c: Choice, server: Int = 0): Int =
        enqueue(ctx, listOf(job(ctx, i.url, i.title, c, i.thumb, i.uploader.ifBlank { null }, null, server, System.currentTimeMillis())))

    fun add(ctx: Context, p: Info.Playlist, picked: Set<Int>, c: Choice): Int {
        val now = System.currentTimeMillis()
        return enqueue(ctx, p.entries.withIndex().filter { it.index in picked && it.value.available }.mapIndexed { n, (_, e) ->
            job(ctx, e.url!!, e.title, c, null, null, p.title.ifBlank { null }, 0, now + n)
        })
    }

    /** منشور صور: كل صورة مهمة مستقلة في مجلد المنشور. */
    fun add(ctx: Context, a: Info.Album, picked: Set<Int>, audio: Boolean): Int {
        val now = System.currentTimeMillis()
        fun one(kind: String, index: Int, urls: List<String>, n: Int) = Job(
            id = id(), url = "${a.url}#${if (kind == "music") "audio" else "%03d".format(java.util.Locale.ROOT, index)}", title = a.title.ifBlank { a.url }, kind = kind, args = emptyList(),
            site = Sites.of(a.url), folder = a.folder, author = a.uploader.ifBlank { null }, group = "tiktok:${a.id}", engine = 3, wifiOnly = settings(ctx).wifiOnly,
            choice = JSONObject().put("index", index).put("urls", JSONArray(urls)).put("page", a.url).toString(), createdAt = now + n,
        )
        val list = a.photos.filter { it.index in picked }.mapIndexed { n, p -> one("image", p.index, p.urls, n) }.toMutableList()
        if (audio && a.audio != null) list += one("music", 0, listOf(a.audio), list.size)
        return enqueue(ctx, list)
    }

    private fun enqueue(ctx: Context, jobs: List<Job>): Int {
        jobs.forEach { j -> ArgGuard.check(j.args)?.let { throw IllegalArgumentException("خيار غير مسموح: $it") } }
        val added = Bus.store(ctx).add(jobs)
        if (added.isNotEmpty()) { DownloadWorker.kick(ctx); DownloadWorker.scheduleNext(ctx) }
        Bus.touch()
        return added.size
    }

    fun pause(ctx: Context, id: String) { Actions.apply(ctx, ActionReceiver.PAUSE, id) }
    fun resume(ctx: Context, id: String) { Actions.apply(ctx, ActionReceiver.RESUME, id) }
    fun cancel(ctx: Context, id: String) { Actions.apply(ctx, ActionReceiver.CANCEL, id) }

    /** «ابدأ الآن»: يتجاوز نافذة الوقت وانتظار الواي فاي وإعادة المحاولة. */
    fun startNow(ctx: Context, id: String) {
        Bus.store(ctx).update(id) { if (it.pending) it.copy(state = "queued", scheduledAt = Schedule.FORCE, retryAt = 0, wifiOnly = false) else it }
        Bus.touch()
        DownloadWorker.kick(ctx)
    }

    /** server = 1 أو 2 أو 3 لتجربة سيرفر بعينه؛ 0 يُبقي السيرفر نفسه. */
    fun retry(ctx: Context, id: String, server: Int = 0) {
        val engine = Bus.engineOf(server)
        Bus.store(ctx).update(id) {
            if (it.active) it else it.copy(state = "queued", attempts = 0, error = null, retryAt = 0, pct = 0f, downloaded = 0, total = 0, scheduledAt = Schedule.FORCE, engine = engine ?: it.engine)
        }
        Bus.touch()
        DownloadWorker.kick(ctx)
    }

    /** يزيل السجل؛ والملف نفسه فقط إن طلب المستخدم ذلك صراحة. */
    fun remove(ctx: Context, id: String, deleteFile: Boolean) {
        val store = Bus.store(ctx)
        val j = store.get(id) ?: return
        if (j.active) Engine.cancel(id)
        if (deleteFile) Saver.delete(ctx, j.uri)
        store.remove(id)
        DownloadWorker.workDir(ctx, id).deleteRecursively()
        Bus.touch()
    }

    fun mime(path: String?): String = Saver.mime(path.orEmpty())

    // ---------- المعالجة ----------

    /** استخراج الصوت والضغط والقص على مقطع منزَّل؛ الناتج ملف جديد بجانبه والأصل لا يُمس. */
    fun process(ctx: Context, j: Job, op: String, params: JSONObject = JSONObject()) {
        val uri = j.uri ?: return
        val path = j.path.orEmpty()
        params.put("saveIn", JSONArray(listOfNotNull(Sites.folder(j.site, j.url), j.folder)))
        val ref = MediaRef(uri, path.substringAfterLast('/'), MediaIO.meta(ctx, Uri.parse(uri)).size, path, Saver.mime(path))
        Bus.tasks(ctx).add(listOf(MediaTask(id = id(), op = op, title = j.title, inputs = listOf(ref), params = params)))
        Bus.touch()
        MediaWorker.kick(ctx)
    }

    fun cancelTask(ctx: Context, id: String) = MediaWorker.cancel(ctx, id)
    fun removeTask(ctx: Context, id: String) { Bus.tasks(ctx).remove(id); Bus.touch() }

    // ---------- الإعدادات والمحرك ----------

    fun settings(ctx: Context): VideoSettings = Bus.prefs(ctx).let { p ->
        VideoSettings(
            height = p.getInt("height", 0).takeIf { it in Formats.HEIGHTS } ?: 0,
            format = if (p.getString("format", "mp3") == "m4a") "m4a" else "mp3",
            kbps = p.getInt("kbps", 192).takeIf { it in Formats.KBPS } ?: 192,
            parallel = Bus.parallel(ctx), connections = p.getInt("connections", 4).takeIf { it in listOf(2, 4, 8) } ?: 4, aria2 = p.getBoolean("aria2", false),
            retries = Bus.maxRetries(ctx), autoServer = Bus.autoServer(ctx), wifiOnly = p.getBoolean("wifiOnly", false), nightly = Bus.channel(ctx) == "nightly", window = Bus.window(ctx),
        )
    }

    fun save(ctx: Context, s: VideoSettings) {
        Bus.prefs(ctx).edit().putInt("height", s.height).putString("format", s.format).putInt("kbps", s.kbps).putInt("connections", s.connections).putBoolean("aria2", s.aria2).putBoolean("wifiOnly", s.wifiOnly).apply()
        Bus.setParallel(ctx, s.parallel)
        Bus.setAutoServer(ctx, s.autoServer)
        Bus.setChannel(ctx, if (s.nightly) "nightly" else "stable")
        Bus.setConfig(ctx, s.retries, s.window)
        // ما ينتظر في الطابور يتبع نافذة الوقت الجديدة فوراً
        if (Bus.store(ctx).all().any { it.pending }) { DownloadWorker.scheduleNext(ctx); DownloadWorker.kick(ctx) }
    }

    fun engine(ctx: Context): EngineState {
        val v = runCatching { Engine.version(ctx) }.getOrNull()
        return EngineState(v, Bus.lastEngineUpdate(ctx), v != null)
    }

    /** true إن نُزّلت نسخة أحدث من yt-dlp. يحجب. */
    fun updateEngine(ctx: Context): Boolean = Engine.update(ctx) == "DONE"

    fun hasCookies(ctx: Context) = Bus.cookies(ctx).exists()
    fun clearCookies(ctx: Context) { Bus.cookies(ctx).delete() }

    /** ملف cookies.txt بصيغة Netscape، حتى 2 م.ب؛ يبقى في مساحة التطبيق الخاصة ولا يُرسل إلا إلى yt-dlp. */
    fun importCookies(ctx: Context, uri: Uri): Boolean {
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { i ->
            val buf = java.io.ByteArrayOutputStream(); val b = ByteArray(64 * 1024)
            while (buf.size() <= MAX_COOKIES) { val n = i.read(b); if (n < 0) break; buf.write(b, 0, n) }
            buf.toByteArray()
        } ?: return false
        if (bytes.size > MAX_COOKIES) return false
        val text = bytes.toString(Charsets.UTF_8)
        if (!isCookies(text)) return false
        val f: File = Bus.cookies(ctx)
        f.writeText(text)
        return true
    }

    fun isCookies(text: String) = text.contains("# Netscape HTTP Cookie File") || text.lines().any { it.split('\t').size == 7 }

    private const val MAX_COOKIES = 2_000_000
}
