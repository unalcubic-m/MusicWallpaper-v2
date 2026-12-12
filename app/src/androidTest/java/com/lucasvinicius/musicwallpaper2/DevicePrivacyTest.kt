package com.lucasvinicius.musicwallpaper2

import android.content.ComponentName
import android.content.Context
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
}
