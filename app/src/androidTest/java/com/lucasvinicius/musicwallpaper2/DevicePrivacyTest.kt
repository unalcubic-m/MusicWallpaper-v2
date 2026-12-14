package com.lucasvinicius.musicwallpaper2

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import java.io.ByteArrayOutputStream
import android.security.NetworkSecurityPolicy
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class DevicePrivacyTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun platformBlocksCleartext() {
        val policy = NetworkSecurityPolicy.getInstance()
        assertFalse(policy.isCleartextTrafficPermitted)
        assertFalse(policy.isCleartextTrafficPermitted("itunes.apple.com"))
    }

    @Test fun listenerIsOnlyBoundByAndroid() {
        val name = ComponentName(context, MusicNotificationListener::class.java)
        val info = context.packageManager.getServiceInfo(name, 0)
        assertFalse(info.exported)
        assertEquals("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE", info.permission)
    }

    @Test fun noConsentOnFreshPreferencesOrLegacyBackupKeys() {
        val prefs = context.getSharedPreferences("test_consent", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        assertEquals(ArtworkPolicy.OFFLINE, ArtworkPolicy.mode(prefs))
        prefs.edit().putInt("search_mode", 0).putBoolean("offline_only_mode", false).apply()
        assertEquals(ArtworkPolicy.OFFLINE, ArtworkPolicy.mode(prefs))
    }

    @Test fun settingsLaunchWithoutPermission() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { assertFalse(it.isFinishing) }
        }
    }

    @Test fun maxByDefaultAndLargestSharedCoverWins() {
        val prefs = context.getSharedPreferences("test_quality", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        assertEquals(CoverSettings.MAX, CoverSettings.limit(prefs))
        val data = MediaMetadata.Builder()
            .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888))
            .putBitmap(MediaMetadata.METADATA_KEY_ART, Bitmap.createBitmap(384, 384, Bitmap.Config.ARGB_8888))
            .putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888))
            .build()
        assertEquals(384, data.embeddedArt("com.spotify.music")?.width)
    }

    private fun spotifyRecord(): Bitmap {
        val record = Bitmap.createBitmap(675, 675, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(record)
        val paint = android.graphics.Paint().apply {
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 56.25f
            color = 0xffb3b3b3.toInt()
        }
        canvas.drawCircle(337.5f, 337.5f, 84.375f, paint)
        canvas.drawCircle(337.5f, 337.5f, 281.25f, paint)
        return record
    }

    @Test fun spotifyRecordNeverCompetesWithActualPlayerArt() {
        val metadata = MediaMetadata.Builder().putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, spotifyRecord())
        assertNull(metadata.build().embeddedArt("com.spotify.music"))
        val art = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        metadata.putBitmap(MediaMetadata.METADATA_KEY_ART, art)
        assertEquals(300, metadata.build().embeddedArt("com.spotify.music")?.width)
        assertEquals(675, metadata.build().embeddedArt("other.player")?.width)
    }

    @Test fun spotifyHardwareArtKeepsOriginalResolutionAndSkipsRecord() {
        val record = spotifyRecord().copy(Bitmap.Config.HARDWARE, false)
        val art = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).copy(Bitmap.Config.HARDWARE, false)
        org.junit.Assume.assumeNotNull(record, art)
        val metadata = MediaMetadata.Builder()
            .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, record)
            .putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, art)
            .build()
        assertEquals(300, metadata.embeddedArt("com.spotify.music")?.width)
    }

    @Test fun artistAlbumLookupReadsAppleRowsAndRequestsTheConfiguredSize() {
        val artist = """{"wrapperType":"artist","artistId":4500000000,"artistName":"North Star"}"""
        val album = """{"wrapperType":"collection","collectionType":"Album","artistId":4500000000,
            "artistName":"North Star","collectionName":"Moon - Single",
            "collectionViewUrl":"https://music.apple.com/tr/album/moon/6000000000?uo=4",
            "artworkUrl100":"https://is1-ssl.mzstatic.com/image/100x100bb.jpg"}"""
        val match = ArtistAlbumLookup(1).find("North Star", "Moon", "Moon", "tr") { url ->
            val rows = if (url.contains("/search?")) artist else "$artist,$album"
            ArtistAlbumLookup.parse("""{"results":[$rows]}""".toByteArray())
        }
        assertEquals("https://music.apple.com/tr/album/moon/6000000000", match?.collectionUrl)
        assertEquals("https://is1-ssl.mzstatic.com/image/4096x4096bb.jpg",
            CoverSettings.catalogSize(requireNotNull(match).artworkUrl, CoverSettings.MAX))
    }

    @Test fun decoderPreservesNativePixelsAndEnforcesLimit() {
        val source = Bitmap.createBitmap(2050, 128, Bitmap.Config.ARGB_8888)
        val bytes = ByteArrayOutputStream().use { out ->
            assertTrue(source.compress(Bitmap.CompressFormat.PNG, 100, out))
            out.toByteArray()
        }
        assertEquals(2050, CoverSettings.decode(bytes, CoverSettings.MAX)?.width)
        assertEquals(2048, CoverSettings.decode(bytes, 2048)?.width)
        assertNull(CoverSettings.decode(byteArrayOf(10, 1), 2048))
    }
}
