package com.lucasvinicius.musicwallpaper2

import org.json.JSONObject
import java.net.URLEncoder

/** One artist lookup per track, shared by the initial search and its delayed retries. */
internal class ArtistAlbumLookup(val generation: Int) {
    data class Entry(
        val type: String,
        val artistId: Long,
        val artistName: String,
        val album: String = "",
        val collectionUrl: String = "",
        val artworkUrl: String = ""
    )

    private var attempted = false
    private var match: Entry? = null

    fun find(
        artist: String, album: String, title: String, country: String,
        fetch: (String) -> List<Entry>
    ): Entry? {
        // Spotify separates multiple credits with commas. Preserve band names with & or /.
        val credit = artist.split(feature, limit = 2).first().trim()
        val primary = if ('&' in credit || '/' in credit) credit else credit.substringBefore(',').trim()
        if (primary.isBlank() || (album.isBlank() && title.isBlank())) return null
        if (attempted) return match
        attempted = true

        val term = URLEncoder.encode(primary, "UTF-8")
        val artists = fetch("https://itunes.apple.com/search?term=$term&country=$country&entity=musicArtist&limit=5")
        val name = key(primary)
        val id = artists.filter { it.type == "artist" && it.artistId > 0 && key(it.artistName) == name }
            .map { it.artistId }.distinct().singleOrNull() ?: return null

        val releases = fetch("https://itunes.apple.com/lookup?id=$id&country=$country&entity=album&limit=100")
        val expected = key(album.ifBlank { title })
        val candidates = releases.filter {
            it.type == "collection" && it.artworkUrl.isNotBlank() && it.credits(id, name)
        }
        // Preserve editions, remixes and live recordings. Only relax Apple's format suffix.
        val exact = if (album.isBlank()) emptyList() else candidates.filter { key(it.album) == expected }
        val matches = exact.ifEmpty {
            candidates.filter {
                val actual = key(it.album)
                if (album.isBlank()) actual == "$expected - single"
                else actual.replace(formatSuffix, "") == expected
            }
        }
        match = matches.distinctBy { it.artworkUrl }.singleOrNull()
        return match
    }

    private fun Entry.credits(id: Long, name: String): Boolean {
        if (artistId == id) return true
        // A joint album can be filed under another contributor's ID.
        val credits = artistName.split(',', '&')
        return credits.size > 1 && credits.any { key(it) == name }
    }

    companion object {
        private val spaces = Regex("""\s+""")
        private val feature = Regex("""\s+(?:feat|ft)\.?\s+""", RegexOption.IGNORE_CASE)
        private val formatSuffix = Regex("""\s+[-–—]\s+(?:single|ep)$""")
        private fun key(value: String) = value.trim().lowercase().replace(spaces, " ")

        fun parse(bytes: ByteArray): List<Entry> {
            val results = JSONObject(bytes.toString(Charsets.UTF_8)).optJSONArray("results") ?: return emptyList()
            return buildList {
                for (index in 0 until results.length()) {
                    val item = results.optJSONObject(index) ?: continue
                    val type = item.optString("wrapperType")
                    if (type != "artist" && (type != "collection" || item.optString("collectionType") != "Album")) continue
                    add(Entry(
                        type = type,
                        artistId = item.optLong("artistId"),
                        artistName = item.optString("artistName"),
                        album = item.optString("collectionName"),
                        collectionUrl = item.optString("collectionViewUrl").substringBefore('?'),
                        artworkUrl = item.optString("artworkUrl100")
                    ))
                }
            }
        }
    }
}
