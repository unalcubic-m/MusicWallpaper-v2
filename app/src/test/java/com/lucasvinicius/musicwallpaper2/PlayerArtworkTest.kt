package com.lucasvinicius.musicwallpaper2

import kotlin.math.hypot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerArtworkTest {
    private val spotify = "com.spotify.music"

    // The two bands measured on the phone were at 160–320 and 720–880
    // pixels in a 1920 px square. The player may scale its icon.
    private fun record(size: Int, background: Int = 0xff000000.toInt()): (Int, Int) -> Int = { x, y ->
        val radius = hypot(x + 0.5 - size / 2.0, y + 0.5 - size / 2.0) * 1920 / size
        if (radius in 160.0..320.0 || radius in 720.0..880.0) 0xffb3b3b3.toInt() else background
    }

    @Test fun rejectsTemporaryRecordAtDifferentResolutions() {
        assertTrue(PlayerArtwork.isPlaceholder(spotify, 675, 675, record(675)))
        assertTrue(PlayerArtwork.isPlaceholder(spotify, 256, 256, record(256, 0)))
        assertTrue(PlayerArtwork.isPlaceholder(spotify, 96, 96, record(96)))
        assertTrue(PlayerArtwork.isPlaceholder(spotify, 48, 48, record(48)))
    }

    @Test fun retainsMonochromeArtworkWithWiderRings() {
        val rings = record(675)
        for (extraBand in listOf(40.0..160.0, 320.0..440.0, 600.0..720.0)) {
            assertFalse("Extra gray band at $extraBand", PlayerArtwork.isPlaceholder(spotify, 675, 675) { x, y ->
                val radius = hypot(x - 337.0, y - 337.0) * 1920 / 675
                if (radius in extraBand) 0xffb3b3b3.toInt() else rings(x, y)
            })
        }
    }

    @Test fun retainsRealArtworkIncludingMonochromeAndOtherPlayers() {
        assertFalse(PlayerArtwork.isPlaceholder(spotify, 300, 300) { _, _ -> 0xff000000.toInt() })
        assertFalse(PlayerArtwork.isPlaceholder(spotify, 675, 675) { x, _ ->
            if (x < 337) 0xffb3b3b3.toInt() else 0xff000000.toInt()
        })
        val rings = record(675)
        assertFalse(PlayerArtwork.isPlaceholder(spotify, 675, 675) { x, y ->
            if (x > 337 && y < 337) 0xffb06060.toInt() else rings(x, y)
        })
        assertFalse(PlayerArtwork.isPlaceholder("other.player", 675, 675, rings))
        assertFalse(PlayerArtwork.isPlaceholder(spotify, 675, 400, rings))
    }

    @Test fun preparesWhileHiddenExceptInBatterySaverAndInactivePreviews() {
        assertTrue(PlayerArtwork.canPrepare(visible = false, preview = false, powerSave = false))
        assertFalse(PlayerArtwork.canPrepare(visible = false, preview = false, powerSave = true))
        assertFalse(PlayerArtwork.canPrepare(visible = false, preview = true, powerSave = false))
        assertTrue(PlayerArtwork.canPrepare(visible = true, preview = false, powerSave = true))
        assertTrue(PlayerArtwork.canPrepare(visible = true, preview = true, powerSave = false))
    }
}
