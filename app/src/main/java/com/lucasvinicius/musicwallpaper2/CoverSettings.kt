package com.lucasvinicius.musicwallpaper2

import android.content.SharedPreferences

internal object CoverSettings {
    const val BACKGROUND = "original_art_background"
    const val LIMIT = "cover_max_edge"
    const val BLACK = 0
    const val BLUR = 1
    const val DRIFT = 2
    const val DEFAULT_LIMIT = 1440
    val limits = listOf(1024, DEFAULT_LIMIT, 2048)

    fun background(raw: Int) = if (raw in BLACK..DRIFT) raw else DRIFT
    fun limit(raw: Int) = if (raw in limits) raw else DEFAULT_LIMIT
    fun background(prefs: SharedPreferences) = background(prefs.getInt(BACKGROUND, DRIFT))
    fun limit(prefs: SharedPreferences) = limit(prefs.getInt(LIMIT, DEFAULT_LIMIT))

    // Only change the size token of a catalog thumbnail. The HTTPS client still checks the host.
    fun catalogSize(url: String, pixels: Int): String {
        val size = limit(pixels)
        return url.substringBefore('?').replace("/100x100bb.", "/${size}x${size}bb.") +
            url.substringAfter('?', "").let { if ('?' in url) "?$it" else "" }
    }
}
