package com.lucasvinicius.musicwallpaper2

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import java.nio.ByteBuffer

internal object CoverSettings {
    const val BACKGROUND = "original_art_background"
    const val LIMIT = "cover_max_edge"
    const val BLACK = 0
    const val BLUR = 1
    const val DRIFT = 2
    const val MAX = 4096
    const val DEFAULT_LIMIT = MAX
    const val MAX_BYTES = 12 * 1024 * 1024
    val limits = listOf(1024, 1440, 2048, MAX)

    fun background(raw: Int) = if (raw in BLACK..DRIFT) raw else DRIFT
    fun limit(raw: Int) = if (raw in limits) raw else DEFAULT_LIMIT
    fun background(prefs: SharedPreferences) = background(prefs.getInt(BACKGROUND, DRIFT))
    fun limit(prefs: SharedPreferences) = limit(prefs.getInt(LIMIT, DEFAULT_LIMIT))

    // Budget for ARGB pixels as well as the GPU texture, cache and preview.
    fun safeEdge(request: Int, heapBytes: Long, textureEdge: Int): Int {
        val budget = when {
            heapBytes >= 384L * 1024 * 1024 -> MAX
            heapBytes >= 192L * 1024 * 1024 -> 3000
            heapBytes >= 96L * 1024 * 1024 -> 2048
            else -> 1440
        }
        return minOf(limit(request), budget, textureEdge.coerceAtLeast(1))
    }

    fun targetSize(width: Int, height: Int, edge: Int): Pair<Int, Int>? {
        if (width !in 1..8192 || height !in 1..8192 || edge !in 1..MAX) return null
        val longest = maxOf(width, height)
        if (longest <= edge) return width to height
        fun resize(n: Int) = ((n * edge + longest / 2) / longest).coerceAtLeast(1)
        return resize(width) to resize(height)
    }

    // Decode straight to the desired dimensions. A power-of-two sample can discard
    // a large fraction of a cover even when it is only one pixel above the limit.
    fun decode(bytes: ByteArray, edge: Int): Bitmap? {
        if (bytes.isEmpty() || bytes.size > MAX_BYTES) return null
        return try {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
                val (w, h) = requireNotNull(targetSize(info.size.width, info.size.height, edge))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                decoder.setTargetSize(w, h)
            }
        } catch (_: Exception) {
            null
        }
    }

    // Change only the Apple thumbnail filename. The HTTPS client still checks the host.
    fun catalogSize(url: String, pixels: Int): String {
        val size = limit(pixels)
        val path = url.substringBefore('?')
        if (!path.substringAfterLast('/').startsWith("100x100bb.")) return url
        return path.substringBeforeLast('/') + "/${size}x${size}bb." +
            path.substringAfterLast("/100x100bb.") + url.substring(path.length)
    }
}
