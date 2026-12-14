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
        val artists = fetch("https://itunes.apple.com/search?term=$term&country=$country&entity=musicArtist&limit=$MAX_ARTISTS")
        val name = key(primary)
        val ids = artists.filter { it.type == "artist" && it.artistId > 0 && key(it.artistName) == name }
            .map { it.artistId }.distinct().take(MAX_ARTISTS)
        if (ids.isEmpty()) return null

        // Look up all namesakes in the same request. Search order cannot identify the artist.
        val batch = ids.joinToString(",")
        val releases = fetch("https://itunes.apple.com/lookup?id=$batch&country=$country&entity=album&limit=100")
        val expected = key(album.ifBlank { title })
        // Preserve editions, remixes and live recordings. Only relax Apple's format suffix.
        val matches = releases.filter {
            if (it.type != "collection") return@filter false
            val actual = key(it.album)
            if (album.isBlank()) actual == "$expected - single"
            else actual == expected || actual.replace(formatSuffix, "") == expected
        }
        match = if (ids.size == 1) {
            val id = ids.single()
            val candidates = matches.filter { it.artworkUrl.isNotBlank() && it.credits(id, name) }
            val exact = candidates.filter { key(it.album) == expected }
            exact.ifEmpty { candidates }.distinctBy { it.artworkUrl }.singleOrNull()
        } else {
            // A shared cover or a missing thumbnail must not hide competing releases.
            val release = matches.distinct().singleOrNull() ?: return null
            if (release.artistId !in ids || release.artworkUrl.isBlank()) return null
            if (credit != primary) {
                val contributors = release.artistName.split(',', '&').map(::key)
                if (!credit.split(',').all { key(it) in contributors }) return null
            }
            release
        }
        return match
    }

    private fun Entry.credits(id: Long, name: String): Boolean {
        if (artistId == id) return true
        // A joint album can be filed under another contributor's ID.
        val credits = artistName.split(',', '&')
        return credits.size > 1 && credits.any { key(it) == name }
    }

    companion object {
        private const val MAX_ARTISTS = 5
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
