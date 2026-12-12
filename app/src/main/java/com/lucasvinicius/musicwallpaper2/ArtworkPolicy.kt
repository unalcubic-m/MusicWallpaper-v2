package com.lucasvinicius.musicwallpaper2

import android.content.SharedPreferences
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit

internal object ArtworkPolicy {
    // Deliberately independent of the original search_mode and of all backup fields.
    const val MODE_KEY = "consented_apple_artwork_mode"
    const val OFFLINE = 2

    fun mode(prefs: SharedPreferences) = sanitize(prefs.getInt(MODE_KEY, OFFLINE))
    fun sanitize(mode: Int): Int = if (mode == 0 || mode == 1) mode else OFFLINE

    fun allowed(mode: Int, url: HttpUrl): Boolean =
        sanitize(mode) != OFFLINE && url.isHttps && url.port == 443 &&
            url.username.isEmpty() && url.password.isEmpty() &&
            (url.host == "itunes.apple.com" || url.host == "music.apple.com" ||
                url.host.endsWith(".mzstatic.com") || url.host == "play.itunes.apple.com")

    // Apple can canonicalize an album slug. Keep the host and numeric album ID.
    fun albumRedirect(mode: Int, from: HttpUrl, location: String): HttpUrl? {
        if (from.host != "music.apple.com" || !allowed(mode, from)) return null
        val id = from.pathSegments.last()
        if (id.isEmpty() || !id.all { it in '0'..'9' } || "album" !in from.pathSegments) return null
        val next = from.resolve(location) ?: return null
        return next.takeIf {
            it.host == from.host && allowed(mode, it) &&
                "album" in it.pathSegments && it.pathSegments.last() == id
        }
    }

    // Shared by searches, images and Media3 (including nested playlists, keys and segments).
    // Check the canonical URL before DNS and prohibit automatic redirect hops.
    fun client(mode: () -> Int): OkHttpClient = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request()
            if (request.method != "GET" || !allowed(mode(), request.url)) {
                throw IOException("Artwork request blocked")
            }
            chain.proceed(request)
        }.build()
}

internal fun InputStream.readBounded(limit: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val count = read(buffer)
        if (count == -1) return output.toByteArray()
        if (count > limit - output.size()) throw IOException("Input too large")
        output.write(buffer, 0, count)
    }
}
