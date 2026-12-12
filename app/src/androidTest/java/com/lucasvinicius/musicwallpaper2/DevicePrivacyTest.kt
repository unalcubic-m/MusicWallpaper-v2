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
        assertEquals(384, data.embeddedArt()?.width)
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
