package com.lucasvinicius.musicwallpaper2

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class PrivacyTest {
    @Test fun offlineIsFailClosed() {
        assertEquals(2, ArtworkPolicy.OFFLINE)
        for (mode in listOf(2, -1, 3, Int.MAX_VALUE)) {
            assertFalse(ArtworkPolicy.allowed(mode, "https://itunes.apple.com/search".toHttpUrl()))
        }
    }

    @Test fun onlyHttpsAppleEndpointsAreAllowed() {
        for (mode in 0..1) {
            for (host in listOf("itunes.apple.com", "music.apple.com", "is1-ssl.mzstatic.com", "play.itunes.apple.com")) {
                assertTrue(ArtworkPolicy.allowed(mode, "https://$host/".toHttpUrl()))
            }
            for (url in listOf("http://music.apple.com/", "https://music.apple.com:8443/",
                "https://name@music.apple.com/", "https://music.apple.com.example.org/",
                "https://example.org/?host=music.apple.com", "https://evilmzstatic.com/",
                "https://localhost/", "https://127.0.0.1/", "https://[::1]/")) {
                assertFalse(url, ArtworkPolicy.allowed(mode, url.toHttpUrl()))
            }
        }
    }

    @Test fun albumRedirectsStayOnTheSameSecureAlbum() {
        val from = "https://music.apple.com/us/album/title/42".toHttpUrl()
        val path = "/us/album/renamed/42"
        assertEquals(from.resolve(path), ArtworkPolicy.albumRedirect(0, from, path))
        for (bad in listOf("http://music.apple.com$path", "//itunes.apple.com$path",
            "//example.org$path", "/us/album/renamed/43", "/us/song/title/42")) {
            assertNull(ArtworkPolicy.albumRedirect(0, from, bad))
        }
        assertNull(ArtworkPolicy.albumRedirect(2, from, path))
    }

    @Test fun interceptorRechecksConsentBeforeDns() {
        var mode = 0
        val client = ArtworkPolicy.client { mode }.newBuilder()
            .dns { throw AssertionError("Unexpected DNS lookup") }.build()
        assertFalse(client.followRedirects)
        assertFalse(client.followSslRedirects)
        val call = client.newCall(Request.Builder().url("https://music.apple.com/").build())
        mode = 2
        val error = assertThrows(IOException::class.java) { call.execute().close() }
        assertEquals("Artwork request blocked", error.message)
    }

    @Test fun playerSelectionIsExactAndEmptyAllowlistBlocksAll() {
        assertFalse(PlayerPolicy(true, emptySet()).permits("player"))
        assertFalse(PlayerPolicy(false, emptySet()).permits(""))
        val selection = setOf("player")
        assertTrue(PlayerPolicy(true, selection).permits("player"))
        assertFalse(PlayerPolicy(true, selection).permits("player.other"))
        assertFalse(PlayerPolicy(false, selection).permits("player"))
        assertTrue(PlayerPolicy(false, selection).permits("player.other"))
        assertNotEquals(PlayerPolicy.listKey(true), PlayerPolicy.listKey(false))
    }

    @Test fun boundedInputRejectsOversizedBodies() {
        assertEquals(1024, ByteArray(1024).inputStream().readBounded(1024).size)
        assertThrows(IOException::class.java) { ByteArray(1025).inputStream().readBounded(1024) }
    }
}
