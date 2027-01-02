package com.tadaffuq.app.ui.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private val cache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) { override fun sizeOf(key: String, value: Bitmap) = value.byteCount }
private const val MAX = 4 * 1024 * 1024

/** صورة المقطع: من الملف المحفوظ إن وُجد، وإلا من رابط الصورة الذي أعطاه الموقع. null = لا صورة (تبقى الأيقونة). */
@Composable
fun rememberThumb(fileUri: String?, link: String?): State<ImageBitmap?> {
    val ctx = LocalContext.current
    return produceState<ImageBitmap?>(null, fileUri, link) {
        value = withContext(Dispatchers.IO) { (fileUri?.let { load(ctx, it) } ?: link?.let { load(ctx, it) })?.asImageBitmap() }
    }
}

private fun load(ctx: Context, src: String): Bitmap? {
    cache.get(src)?.let { return it }
    val b = runCatching {
        when {
            src.startsWith("content:") -> if (Build.VERSION.SDK_INT >= 29) ctx.contentResolver.loadThumbnail(Uri.parse(src), Size(320, 320), null) else null
            src.startsWith("https://") -> {
                val c = (URL(src).openConnection() as HttpURLConnection).apply { connectTimeout = 10_000; readTimeout = 10_000 }
                try {
                    val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(32 * 1024)
                    c.inputStream.use { i -> while (out.size() <= MAX) { val n = i.read(buf); if (n < 0) break; out.write(buf, 0, n) } }
                    val bytes = out.toByteArray()
                    if (bytes.size > MAX) null else {
                        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                        var s = 1
                        while (o.outWidth / (s * 2) >= 640) s *= 2
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = s })
                    }
                } finally { c.disconnect() }
            }
            else -> null
        }
    }.getOrNull()
    if (b != null) cache.put(src, b)
    return b
}
