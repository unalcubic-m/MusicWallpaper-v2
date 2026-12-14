package com.lucasvinicius.musicwallpaper2

internal object PlayerArtwork {
    fun canPrepare(visible: Boolean, preview: Boolean, powerSave: Boolean) =
        visible || (!preview && !powerSave)

    fun canBePlaceholder(player: String, width: Int, height: Int) =
        player == "com.spotify.music" && width == height && width >= 48

    // Spotify can send a large temporary album glyph before a smaller real cover.
    // Match its two narrow gray rings and the gaps on eight spokes, independent of density.
    fun isPlaceholder(player: String, width: Int, height: Int, pixelAt: (Int, Int) -> Int): Boolean {
        if (!canBePlaceholder(player, width, height)) return false
        val center = width / 2
        if (!matchesGray(pixelAt(center, center), 0)) return false
        for (dx in -1..1) {
            for (dy in -1..1) {
                if (dx == 0 && dy == 0) continue
                val unit = width / 24.0 * if (dx != 0 && dy != 0) 0.70710678 else 1.0
                fun sample(radius: Double) = pixelAt(
                    (width * 0.5 + dx * unit * radius).toInt(),
                    (height * 0.5 + dy * unit * radius).toInt()
                )
                // The rings span radii 2–4 and 9–11 on a 24-unit square.
                if (!matchesGray(sample(3.0), 179) || !matchesGray(sample(1.0), 0) ||
                    !matchesGray(sample(5.0), 0) || !matchesGray(sample(6.0), 0) ||
                    !matchesGray(sample(8.0), 0) ||
                    !matchesGray(sample(10.0), 179) || !matchesGray(sample(11.6), 0)
                ) return false
            }
        }
        return true
    }

    private fun matchesGray(color: Int, level: Int): Boolean {
        // Transparent pixels in the player icon render against black.
        val alpha = color ushr 24
        val range = (level - 8)..(level + 8)
        return ((color ushr 16) and 255) * alpha / 255 in range &&
            ((color ushr 8) and 255) * alpha / 255 in range &&
            (color and 255) * alpha / 255 in range
    }
}
