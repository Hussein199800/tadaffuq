package com.tadaffuq.video

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatsTest {
    private fun List<String>.after(f: String) = this[indexOf(f) + 1]

    @Test fun videoHeights() {
        val a = Formats.args(Choice(height = 720))
        assertEquals("bv*[height<=720]+ba/b[height<=720]/b", a.after("-f"))
        assertEquals("res,vcodec:h264,acodec:m4a", a.after("-S"))
        assertEquals("mp4", a.after("--merge-output-format"))
        assertTrue("--no-playlist" in a && "--windows-filenames" in a)
        assertEquals("bv*+ba/b", Formats.args(Choice()).after("-f"))
    }

    @Test fun audioFormats() {
        val mp3 = Formats.args(Choice(audio = true, kbps = 320))
        assertEquals("320K", mp3.after("--audio-quality"))
        assertTrue("--embed-thumbnail" in mp3)
        val m4a = Formats.args(Choice(audio = true, format = "m4a"))
        assertEquals("ba[ext=m4a]/ba", m4a.after("-f"))
        assertFalse("--audio-quality" in m4a || "--embed-thumbnail" in m4a)
    }

    @Test fun downloader() {
        val a = Formats.args(Choice(), connections = 8)
        assertEquals("8", a.after("-N"))
        assertEquals("10M", a.after("--http-chunk-size"))
        assertEquals("aria2c:-x8 -s8", Formats.args(Choice(), 8, true).after("--downloader-args"))
    }

    @Test fun subtitlesForVideoOnly() {
        assertTrue(Formats.args(Choice(sub = Sub("ar", false))).joinToString(" ").contains("--write-subs --sub-langs ar --convert-subs srt"))
        val b = Formats.args(Choice(sub = Sub("en-orig", true, embed = true)))
        assertTrue("--write-auto-subs" in b && "--embed-subs" in b)
        assertFalse("--sub-langs" in Formats.args(Choice(audio = true, sub = Sub("ar", false))))
    }

    @Test fun neverTouchesOutputPath() {
        for (c in listOf(Choice(height = 1080, sub = Sub("ar", true, true)), Choice(audio = true), Choice(audio = true, format = "m4a")))
            for (aria in listOf(true, false)) assertNull(ArgGuard.check(Formats.args(c, 4, aria)))
    }

    @Test fun whatsappCopyIsAStepAfterDownload() {
        val after = Choice(height = 720, whatsapp = true).toJson().getJSONArray("after").getJSONObject(0)
        assertEquals("compress", after.getString("op"))
        assertFalse(Choice(audio = true, whatsapp = true).toJson().has("after"))
    }

    @Test fun singleInfo() {
        val i = Info.parse("""{"id":"x","title":"عنوان","channel":"القناة","duration":212.4,"webpage_url":"https://youtu.be/x",
            "formats":[{"height":360,"vcodec":"avc1"},{"height":1080,"vcodec":"vp9"},{"height":1080,"vcodec":"avc1"},{"height":720,"vcodec":"none"}]}""") as Info.Single
        assertEquals(listOf(1080, 360), i.heights)
        assertEquals("القناة", i.uploader)
        assertEquals(212L, i.durationSec)
        assertNull(i.thumb)
    }

    @Test fun playlistWithUnavailableEntries() {
        val p = Info.parse("""{"_type":"playlist","title":"قائمتي","entries":[{"id":"a1","title":"أ","ie_key":"Youtube"},{"id":"b","title":"[Private video]","url":"https://x/b"},{"id":"c","title":null,"url":"https://x/c"}]}""") as Info.Playlist
        assertEquals(listOf(true, false, false), p.entries.map { it.available })
        assertEquals("https://www.youtube.com/watch?v=a1", p.entries[0].url)
    }

    @Test fun subtitleOrder() {
        val l = Info.subs(JSONObject("""{"subtitles":{"fr":[],"ar":[],"live_chat":[]},"automatic_captions":{"en-orig":[],"en":[],"ar":[],"de":[]}}"""))
        assertEquals(listOf("ar" to false, "fr" to false, "en-orig" to true), l.map { it.lang to it.auto })
    }

    @Test fun problems() {
        assertEquals(Problem.LOGIN, Problem.of("ERROR: Sign in to confirm your age"))
        val bot = "ERROR: [youtube] x: Sign in to confirm you’re not a bot. Use --cookies"
        assertEquals(Problem.BOT, Problem.of(bot))
        assertEquals(Failure.Kind.EXTRACT, Failure.classify(bot))
        assertEquals(Failure.Kind.PERMANENT, Failure.classify("Sign in to confirm your age"))
        assertEquals(Problem.SITE_CHANGED, Problem.of("HTTP Error 403: Forbidden"))
        assertEquals(Problem.NETWORK, Problem.of("Unable to resolve host \"x\""))
        assertEquals(Problem.UNKNOWN, Problem.of(null))
    }

    @Test fun routesVideoSitesOnly() {
        assertTrue(Video.isVideoLink("https://youtu.be/abc"))
        assertTrue(Video.isVideoLink("https://www.tiktok.com/@a/photo/1"))
        assertTrue(Video.isVideoLink("https://vimeo.com/123"))
        assertFalse(Video.isVideoLink("https://www.youtube.com/"))
        assertFalse(Video.isVideoLink("https://example.org/movie.mp4"))
        assertFalse(Video.isVideoLink("https://notyoutube.com/watch?v=1"))
        assertFalse(Video.isVideoLink("magnet:?xt=urn:btih:1"))
    }

    @Test fun serversByLink() {
        assertEquals(listOf(1, 2), Video.serversFor("https://youtu.be/x"))
        assertEquals(listOf(1, 3), Video.serversFor("https://www.tiktok.com/@a/video/1"))
        assertEquals(listOf(1), Video.serversFor("https://vimeo.com/1"))
    }

    @Test fun cookiesFormat() {
        assertTrue(Video.isCookies(".x.com\tTRUE\t/\tTRUE\t0\ta\tb"))
        assertFalse(Video.isCookies("hello"))
    }
}
