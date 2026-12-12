package com.lucasvinicius.musicwallpaper2

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.core.view.descendants
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class EditorNavigationTest {
    private fun MainActivity.find(label: Int): View {
        val name = getString(label)
        return findViewById<android.view.ViewGroup>(android.R.id.content).descendants.first {
            it.isShown && (it.contentDescription == name || (it is TextView && it.text.toString() == name))
        }
    }

    @Test fun skipReopenRestoreAndBackLeaveConsentUnchanged() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("wallpaper_prefs", Context.MODE_PRIVATE)
        val visited = prefs.all["editor_visited"] as? Boolean
        val policy = PlayerPolicy.read(prefs)
        val artwork = ArtworkPolicy.mode(prefs)
        prefs.edit().remove("editor_visited").apply()
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    activity.find(R.string.setup_skip).performClick()
                    activity.find(R.string.preview_tab_home).performClick()
                    activity.find(R.string.editor_screens).performClick()
                    activity.find(R.string.editor_expand).performClick()
                }
                scenario.recreate()
                scenario.onActivity { activity ->
                    activity.find(R.string.editor_collapse).performClick()
                    activity.find(R.string.btn_pick_standby_photo)
                    activity.onBackPressedDispatcher.onBackPressed()
                    assertTrue(activity.find(R.string.preview_tab_home).isSelected)
                    activity.find(R.string.setup).performClick()
                    activity.onBackPressedDispatcher.onBackPressed()
                    activity.find(R.string.editor_system).performClick()
                    activity.find(R.string.btn_grant_perm)
                }
            }
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    activity.find(R.string.editor_playback).performClick()
                    activity.find(R.string.search_mode_title)
                    activity.find(R.string.editor_back).performClick()
                    activity.find(R.string.editor_artwork).performClick()
                    activity.find(R.string.cover_resolution)
                }
            }
            assertEquals(policy, PlayerPolicy.read(prefs))
            assertEquals(artwork, ArtworkPolicy.mode(prefs))
        } finally {
            val edit = prefs.edit()
            if (visited == null) edit.remove("editor_visited") else edit.putBoolean("editor_visited", visited)
            edit.apply()
        }
    }
}
