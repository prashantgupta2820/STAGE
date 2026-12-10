package com.example.ui.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object ImageCodec {
    private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"
    private val memoryCache = LruCache<Int, ImageBitmap>(24)

    suspend fun uriToCompactDataUri(context: Context, uri: Uri, maxSidePx: Int = 720): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = decodeScaledBitmap(context, uri, maxSidePx) ?: return@runCatching null
                val out = ByteArrayOutputStream()
                var quality = 78
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                while (out.size() > 240_000 && quality > 40) {
                    out.reset()
                    quality -= 12
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                }
                DATA_URI_PREFIX + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }.getOrNull()
        }

    suspend fun uriToBitmap(context: Context, uri: Uri, maxSidePx: Int = 1024): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching { decodeScaledBitmap(context, uri, maxSidePx) }.getOrNull()
        }

    fun decodeDataUri(raw: String): ImageBitmap? {
        if (!raw.startsWith("data:image")) return null
        val cacheKey = raw.hashCode()
        memoryCache.get(cacheKey)?.let { return it }
        return runCatching {
            val base64Part = raw.substringAfter("base64,", "")
            if (base64Part.isEmpty()) return null
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val imageBmp = bmp.asImageBitmap()
            memoryCache.put(cacheKey, imageBmp)
            imageBmp
        }.getOrNull()
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxSidePx: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val origW = boundsOpts.outWidth
        val origH = boundsOpts.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / sampleSize > maxSidePx * 2 || origH / sampleSize > maxSidePx * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val maxDim = maxOf(decoded.width, decoded.height)
        if (maxDim <= maxSidePx) return decoded
        val scale = maxSidePx.toFloat() / maxDim.toFloat()
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
    }
}
