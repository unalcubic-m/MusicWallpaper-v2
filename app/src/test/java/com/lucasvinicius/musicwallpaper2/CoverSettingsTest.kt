package com.lucasvinicius.musicwallpaper2

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverSettingsTest {
    @Test fun malformedSettingsUseBoundedDefaults() {
        for (value in listOf(-1, 999999, Int.MIN_VALUE, Int.MAX_VALUE)) {
            assertEquals(CoverSettings.MAX, CoverSettings.limit(value))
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

    @Test fun nativeSizeHasNoPowerOfTwoCliffOrUpscaling() {
        assertEquals(3000 to 3000, CoverSettings.targetSize(3000, 3000, 4096))
        assertEquals(2048 to 1024, CoverSettings.targetSize(3000, 1500, 2048))
        assertEquals(2048 to 2048, CoverSettings.targetSize(2049, 2049, 2048))
        assertEquals(384 to 512, CoverSettings.targetSize(384, 512, 4096))
        assertEquals(null, CoverSettings.targetSize(9000, 9000, 4096))
        assertEquals(null, CoverSettings.targetSize(-1, 1, 4096))
    }

    @Test fun maxRespectsHeapAndGpu() {
        val mb = 1024L * 1024L
        assertEquals(4096, CoverSettings.safeEdge(CoverSettings.MAX, 512 * mb, 8192))
        assertEquals(3000, CoverSettings.safeEdge(CoverSettings.MAX, 256 * mb, 4096))
        assertEquals(2048, CoverSettings.safeEdge(CoverSettings.MAX, 512 * mb, 2048))
        assertEquals(1440, CoverSettings.safeEdge(CoverSettings.MAX, 64 * mb, 4096))
        assertEquals(1024, CoverSettings.safeEdge(1024, 512 * mb, 4096))
    }
}
