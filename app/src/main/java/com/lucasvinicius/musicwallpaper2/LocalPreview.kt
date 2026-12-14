package com.lucasvinicius.musicwallpaper2

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper

internal val Bitmap.pixelCount: Long get() = width.toLong() * height

// A player can provide both a small album thumbnail and a larger ART or DISPLAY_ICON.
// Prefer the most source pixels. For ties prefer the album field.
internal fun MediaMetadata.embeddedArt(player: String): Bitmap? =
    listOfNotNull(
        getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART),
        getBitmap(MediaMetadata.METADATA_KEY_ART),
        getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
    ).filter { it.isUsableArt(player) }.maxByOrNull { it.pixelCount }

private fun Bitmap.isUsableArt(player: String): Boolean {
    if (isRecycled) return false
    if (!PlayerArtwork.canBePlaceholder(player, width, height)) return true
    return try {
        // Hardware pixels need a software copy for sampling. Keep the original for display.
        val sample = if (config == Bitmap.Config.HARDWARE) {
            Bitmap.createScaledBitmap(this, 96, 96, false)
                .copy(Bitmap.Config.ARGB_8888, false) ?: return false
        } else this
        !PlayerArtwork.isPlaceholder(player, sample.width, sample.height, sample::getPixel)
    } catch (_: RuntimeException) {
        // A failed readback should only exclude this metadata field.
        false
    }
}

// Observe only selected players while the settings screen is in the foreground.
// Never read notification contents or start an artwork search from the activity.
internal class LocalPreview(context: Context, private val render: (Bitmap?) -> Unit) {
    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val access = context.getSystemService(NotificationManager::class.java)
    private val component = ComponentName(context, MusicNotificationListener::class.java)
    private val prefs = context.getSharedPreferences("wallpaper_prefs", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())
    private var controllers = emptyList<MediaController>()
    private var started = false
    private val listener = MediaSessionManager.OnActiveSessionsChangedListener { if (started) refresh() }
    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = update()
        override fun onPlaybackStateChanged(state: PlaybackState?) = update()
        override fun onSessionDestroyed() = refresh()
    }

    fun start() {
        if (started || !access.isNotificationListenerAccessGranted(component)) return
        try {
            manager.addOnActiveSessionsChangedListener(listener, component, handler)
            started = true
            refresh()
        } catch (_: SecurityException) {
            stop()
        }
    }

    fun refresh() {
        if (!started) return
        controllers.forEach { it.unregisterCallback(callback) }
        try {
            val policy = PlayerPolicy.read(prefs)
            controllers = manager.getActiveSessions(component).filter { policy.permits(it.packageName) }
            controllers.forEach { it.registerCallback(callback, handler) }
            update()
        } catch (_: SecurityException) {
            stop()
        }
    }

    private fun update() {
        if (!started) return
        if (!access.isNotificationListenerAccessGranted(component)) return stop()
        val selected = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        render(selected?.metadata?.embeddedArt(selected.packageName))
    }

    fun stop() {
        started = false
        controllers.forEach { it.unregisterCallback(callback) }
        controllers = emptyList()
        manager.removeOnActiveSessionsChangedListener(listener)
        render(null)
    }
}
