package com.lucasvinicius.musicwallpaper2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtistAlbumLookupTest {
    private val artist = ArtistAlbumLookup.Entry("artist", 4_500_000_000L, "North Star")
    private val release = ArtistAlbumLookup.Entry(
        "collection", artist.artistId, "North Star & Luna", "Night Drive EP",
        "https://music.apple.com/tr/album/night-drive/6780000000?uo=4",
        "https://is1-ssl.mzstatic.com/image/100x100bb.jpg"
    )

    @Test fun findsJointEpAndReusesItForTheSameTrack() {
        val calls = mutableListOf<String>()
        val lookup = ArtistAlbumLookup(1)
        repeat(3) {
            val result = lookup.find("North Star, Luna", "Night Drive EP", "Midnight", "tr") { url ->
                calls += url
                if (url.contains("/search?")) {
                    listOf(artist.copy(artistName = "Northstar", artistId = 1), artist)
                } else listOf(artist, release.copy(album = "Night Drive EP (Live)"), release)
            }
            assertEquals(release, result)
        }
        assertEquals(listOf(
            "https://itunes.apple.com/search?term=North+Star&country=tr&entity=musicArtist&limit=5",
            "https://itunes.apple.com/lookup?id=4500000000&country=tr&entity=album&limit=100"
        ), calls)
    }

    private fun match(album: String, vararg albums: ArtistAlbumLookup.Entry) =
        ArtistAlbumLookup(1).find("North Star", album, "Moon", "us") { url ->
            if (url.contains("/search?")) listOf(artist) else albums.toList()
        }

    @Test fun matchesSingleSuffixAndExactJointCredits() {
        val single = release.copy(album = "Moon - Single", artistName = "North Star")
        assertEquals(single, match("MOON", single))
        assertEquals(single, match("", single))
        val joint = release.copy(artistId = 2, artistName = "Luna & North Star")
        assertEquals(joint, match("Night Drive EP", joint))
    }

    @Test fun neverSubstitutesAnotherArtistEditionOrSameNamedTrack() {
        assertNull(match("Night Drive EP", release.copy(artistId = 3, artistName = "North Star Tribute")))
        assertNull(match("Night Drive EP (Deluxe)", release))
        assertNull(match("Night Drive EP", release.copy(album = "Moon - Single")))
        assertNull(match("Night Drive EP", release.copy(artworkUrl = "")))
        assertNull(match("Night Drive EP", release.copy(type = "song")))
        assertNull(match("Night Drive EP", release, release.copy(artworkUrl = "different")))
    }

    @Test fun keepsFormatWhenPlayerSpecifiesItAndPrefersAnExactAlbum() {
        val album = release.copy(album = "Moon")
        val single = release.copy(album = "Moon - Single", artworkUrl = "single")
        assertNull(match("Moon - EP", single))
        assertNull(match("Moon - Single", album))
        assertEquals(album, match("Moon", single, album))
    }

    @Test fun encodesTheArtistAndDoesNotGuessOnALookalike() {
        val calls = mutableListOf<String>()
        val result = ArtistAlbumLookup(1).find("Møon + Star", "Moon", "Moon", "tr") {
            calls += it
            listOf(artist.copy(artistName = "Møon + Star Tribute"))
        }
        assertNull(result)
        assertEquals("https://itunes.apple.com/search?term=M%C3%B8on+%2B+Star&country=tr&entity=musicArtist&limit=5",
            calls.single())
    }

    @Test fun keepsPunctuationInsideBandNames() {
        for ((name, encoded) in listOf("A/B" to "A%2FB", "North, East & West" to "North%2C+East+%26+West")) {
            val result = ArtistAlbumLookup(2).find(name, "Night Drive EP", "Song", "us") { url ->
                if (url.contains("/search?")) {
                    assertEquals(encoded, url.substringAfter("term=").substringBefore("&"))
                    listOf(artist.copy(artistName = name))
                } else listOf(release.copy(artistName = name))
            }
            assertEquals(release.artworkUrl, result?.artworkUrl)
        }
    }

    @Test fun skipsMissingMetadataAndStopsAfterAnAmbiguousArtist() {
        val lookup = ArtistAlbumLookup(1)
        assertNull(lookup.find("", "Moon", "Moon", "us") { error("No artist") })
        assertNull(lookup.find("North Star", "", "", "us") { error("No release") })
        var requests = 0
        repeat(2) {
            assertNull(lookup.find("North Star", "Moon", "Moon", "us") {
                requests++
                listOf(artist, artist.copy(artistId = 1))
            })
        }
        assertEquals(1, requests)
    }
}
