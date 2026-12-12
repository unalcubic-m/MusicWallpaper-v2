package com.lucasvinicius.musicwallpaper2

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverSettingsTest {
    @Test fun malformedSettingsUseBoundedDefaults() {
        for (value in listOf(-1, 999999, Int.MIN_VALUE, Int.MAX_VALUE)) {
            assertEquals(1440, CoverSettings.limit(value))
            assertEquals(CoverSettings.DRIFT, CoverSettings.background(value))
        }
        for (value in 0..2) assertEquals(value, CoverSettings.background(value))
    }

    @Test fun resizeOnlyTheCatalogThumbnail() {
        val base = "https://is1-ssl.mzstatic.com/image/"
        val suffix = ".jpg?q=/100x100bb.jpg"
        for (limit in CoverSettings.limits) {
            assertEquals("$base${limit}x${limit}bb$suffix",
                CoverSettings.catalogSize("${base}100x100bb$suffix", limit))
        }
        assertEquals(base, CoverSettings.catalogSize(base, 2048))
        assertEquals("", CoverSettings.catalogSize("", 2048))
    }
}
