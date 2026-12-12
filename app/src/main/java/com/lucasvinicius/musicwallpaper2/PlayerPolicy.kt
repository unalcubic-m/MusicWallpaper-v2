package com.lucasvinicius.musicwallpaper2

import android.content.SharedPreferences

internal data class PlayerPolicy(val allowOnly: Boolean, val packages: Set<String>) {
    fun permits(name: String): Boolean = name.isNotBlank() && (name in packages) == allowOnly

    companion object {
        const val KEY = "only_selected_players"
        fun listKey(allowOnly: Boolean) = if (allowOnly) "allowed_packages" else "excluded_packages"
        fun read(prefs: SharedPreferences): PlayerPolicy {
            val allowOnly = prefs.getBoolean(KEY, false)
            return PlayerPolicy(allowOnly, prefs.getStringSet(listKey(allowOnly), emptySet()).orEmpty())
        }
    }
}
