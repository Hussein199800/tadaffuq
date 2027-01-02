package com.tadaffuq.video

import org.json.JSONArray
import org.json.JSONObject

/** ترجمة يطلبها المستخدم مع الفيديو: ملف SRT بجانبه، أو مدمجة فيه. */
data class Sub(val lang: String, val auto: Boolean, val embed: Boolean = false)

/** ما الذي ننزّله: فيديو بدقة ([height] = 0 للأفضل) أو صوت بصيغة وجودة. */
data class Choice(
    val audio: Boolean = false,
    val height: Int = 0,
    val format: String = "mp3",
    val kbps: Int = 192,
    val sub: Sub? = null,
    /** نسخة إضافية مضغوطة H.264 للإرسال في واتساب، بعد اكتمال التنزيل */
    val whatsapp: Boolean = false,
) {
    val kind get() = if (audio) "audio" else "video"

    /** الشكل الذي يقرؤه السيرفر 2 وخطوات ما بعد التنزيل */
    fun toJson(): JSONObject = JSONObject().put("type", kind).apply {
        if (audio) put("format", format).put("kbps", kbps)
        else {
            put("height", if (height > 0) height.toString() else "best")
            if (whatsapp) put("after", JSONArray().put(JSONObject().put("op", "compress").put("params", JSONObject().put("level", "strong").put("codec", "h264"))))
        }
    }
}

/** أوامر yt-dlp من اختيار المستخدم، ولا مكان آخر يبنيها. مسار الإخراج يضيفه Engine وحده، وArgGuard يرفض ما يغيّره. */
object Formats {
    val HEIGHTS = listOf(2160, 1440, 1080, 720, 480, 360)
    val KBPS = listOf(128, 192, 320)

    fun resName(h: Int) = if (h >= 2160) "4K" else "${h}p"

    fun args(c: Choice, connections: Int = 4, aria2: Boolean = false): List<String> {
        // إعادة المحاولة داخل yt-dlp لكل طلب؛ إعادة المهمة كلها يتولاها العامل
        val a = mutableListOf("--no-playlist", "--windows-filenames", "--no-mtime", "--retries", "10", "--fragment-retries", "10")
        if (c.audio) {
            // دمج الصورة في M4A يحتاج مكتبة غير مضمّنة، فيقتصر على MP3
            a += if (c.format == "m4a") listOf("-f", "ba[ext=m4a]/ba", "-x", "--audio-format", "m4a", "--embed-metadata")
            else listOf("-f", "ba/b", "-x", "--audio-format", "mp3", "--audio-quality", "${c.kbps}K", "--embed-thumbnail", "--embed-metadata")
        } else {
            val h = c.height
            // عند تساوي الدقة يُفضَّل H.264 وصوت M4A لأنهما يعملان على كل الأجهزة
            a += listOf("-f", if (h > 0) "bv*[height<=$h]+ba/b[height<=$h]/b" else "bv*+ba/b", "-S", "res,vcodec:h264,acodec:m4a", "--merge-output-format", "mp4", "--embed-metadata")
            c.sub?.let { s ->
                a += listOf(if (s.auto) "--write-auto-subs" else "--write-subs", "--sub-langs", s.lang, "--convert-subs", "srt")
                if (s.embed) a += "--embed-subs"
            }
        }
        val n = connections.toString()
        // المنزّل الأصلي مع أجزاء متوازية وقطع 10 م.ب أثبت مع يوتيوب من aria2c
        a += if (aria2) listOf("--downloader", "libaria2c.so", "--downloader-args", "aria2c:-x$n -s$n") else listOf("-N", n, "--http-chunk-size", "10M")
        return a
    }
}

data class SubTrack(val lang: String, val auto: Boolean)

/** نتيجة فحص رابط. */
sealed interface Info {
    val title: String

    data class Single(
        override val title: String, val uploader: String, val durationSec: Long, val thumb: String?, val url: String,
        val heights: List<Int>, val subs: List<SubTrack>,
    ) : Info

    data class Entry(val title: String, val url: String?, val durationSec: Long, val available: Boolean)

    data class Playlist(override val title: String, val entries: List<Entry>) : Info

    data class Photo(val index: Int, val urls: List<String>)

    data class Album(val id: String, override val title: String, val uploader: String, val url: String, val photos: List<Photo>, val audio: String?) : Info {
        /** اسم مجلد الألبوم: أول سطر من الوصف مقصوراً، ثم المعرّف كاملاً دائماً */
        val folder: String get() {
            val first = title.lines().first().replace(Regex("""[\\/:*?"<>|]"""), " ").replace(Regex("\\s+"), " ").trim()
            return "${first.take(50).trim().ifEmpty { "منشور" }} [$id]"
        }
    }

    companion object {
        private val UNAVAILABLE = Regex("""^\[(private|deleted) video]$""", RegexOption.IGNORE_CASE)

        private fun JSONObject.text(k: String): String? = if (isNull(k)) null else optString(k).ifBlank { null }
        private fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

        fun parse(json: String): Info {
            val j = JSONObject(json.substring(json.indexOf('{').coerceAtLeast(0)))
            if (j.optString("_type") == "album") return album(j)
            if (j.optString("_type") == "playlist" || j.optJSONArray("entries") != null) {
                return Playlist(j.text("title").orEmpty(), j.optJSONArray("entries").objects().map { e ->
                    val url = entryUrl(e)
                    val title = e.text("title")
                    Entry(title.orEmpty(), url, e.optDouble("duration", 0.0).let { if (it.isNaN()) 0 else it.toLong() }, title != null && url != null && !UNAVAILABLE.matches(title))
                })
            }
            val heights = j.optJSONArray("formats").objects().filter { it.optInt("height") > 0 && it.optString("vcodec") != "none" }.map { it.optInt("height") }.distinct().sortedDescending()
            return Single(
                j.text("title").orEmpty(), j.text("uploader") ?: j.text("channel").orEmpty(), j.optDouble("duration", 0.0).let { if (it.isNaN()) 0 else it.toLong() },
                j.text("thumbnail"), j.text("webpage_url") ?: j.text("original_url") ?: j.text("url").orEmpty(), heights, subs(j),
            )
        }

        private fun entryUrl(e: JSONObject): String? {
            val u = e.text("url")
            if (u != null && u.startsWith("http")) return u
            e.text("webpage_url")?.let { return it }
            val id = e.text("id")
            return if (id != null && e.optString("ie_key").contains("youtube", true)) "https://www.youtube.com/watch?v=$id" else u
        }

        private fun album(j: JSONObject) = Album(
            j.optString("id"), j.text("title").orEmpty(), j.text("uploader").orEmpty(), j.text("webpage_url").orEmpty(),
            j.optJSONArray("entries").objects().mapNotNull { e ->
                val u = e.optJSONArray("urls")?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()
                if (u.isEmpty()) null else Photo(e.optInt("index"), u)
            },
            j.text("audio"),
        )

        /**
         * اليدوية كلها، ومن التلقائية لغة المقطع الأصلية والعربية والإنجليزية فقط
         * (يوتيوب يعرض مئات الترجمات الآلية). العربية أولاً ثم اليدوية.
         */
        fun subs(j: JSONObject): List<SubTrack> {
            val out = LinkedHashMap<String, SubTrack>()
            fun add(lang: String, auto: Boolean) {
                val key = lang.removeSuffix("-orig")
                if (key !in out && lang != "live_chat") out[key] = SubTrack(lang, auto)
            }
            j.optJSONObject("subtitles")?.keys()?.forEach { add(it, false) }
            val auto = j.optJSONObject("automatic_captions")?.keys()?.asSequence()?.toList().orEmpty()
            auto.filter { it.endsWith("-orig") }.forEach { add(it, true) }
            auto.filter { it == "ar" || it == "en" }.forEach { add(it, true) }
            return out.values.sortedBy { (if (it.lang.startsWith("ar")) 0 else 2) + (if (it.auto) 1 else 0) }
        }
    }
}

/** سبب الفشل بصيغة تختار لها الواجهة عنواناً وحلاً وزراً. */
enum class Problem {
    SPACE, BOT, LOGIN, UNSUPPORTED, NETWORK, SITE_CHANGED, UNKNOWN;

    companion object {
        private val RULES = listOf(
            SPACE to "errno 28|no space left|enospc",
            BOT to Failure.BOT.pattern,
            LOGIN to "sign in|login required|log in|private|cookies|members only|age-restricted|confirm your age",
            UNSUPPORTED to "unsupported url",
            NETWORK to "timed out|network is unreachable|connection (reset|refused|aborted)|temporary failure in name resolution|getaddrinfo|no address associated|failed to resolve|unable to resolve host|unable to download webpage|http error 5\\d\\d",
            SITE_CHANGED to "unable to extract|unable to download json|no video formats|signature|nsig|http error 403|requested format is not available",
        ).map { (p, r) -> p to Regex(r, RegexOption.IGNORE_CASE) }

        fun of(message: String?): Problem = RULES.firstOrNull { it.second.containsMatchIn(message.orEmpty()) }?.first ?: UNKNOWN
    }
}
