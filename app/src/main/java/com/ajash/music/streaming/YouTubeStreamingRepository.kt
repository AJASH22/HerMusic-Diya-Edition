package com.ajash.music.streaming

import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** A song result returned by YouTube Music search. */
data class OnlineTrack(
    val videoId: String,
    val title: String,
    val uploader: String,
    val url: String,
    val durationSeconds: Long,
    val artworkUrl: String?,
    val albumTitle: String? = null,
    val spotifyId: String? = null,
    val spotifyUrl: String? = null,
    val spotifyArtworkUrl: String? = null,
    val spotifyReleaseDate: String? = null,
    val spotifyIsrc: String? = null
)

data class ArtistTrackPick(
    val title: String,
    val artworkUrl: String?,
    val releaseDate: String? = null,
    val albumTitle: String? = null,
    val artistName: String? = null,
    val spotifyUrl: String? = null
)

data class SpotifyRankedTrack(
    val title: String,
    val totalStreams: Long,
    val dailyStreams: Long,
    val sourceUpdatedDate: String? = null
) {
    fun totalLabel(): String = String.format(java.util.Locale.US, "%,d streams", totalStreams)
    fun dailyLabel(): String = String.format(java.util.Locale.US, "%,d daily", dailyStreams)
}

data class LyricLine(val timestampMs: Long, val text: String)

data class ResolvedAudioStream(
    val url: String,
    val bitrateKbps: Int,
    val codec: String
) {
    val qualityLabel: String
        get() = if (bitrateKbps > 0) "Best available · ${bitrateKbps} kbps${codec.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()}" else "Best available stream"
}

data class TrackLyrics(
    val plainLyrics: String?,
    val syncedLines: List<LyricLine>,
    val source: String = "LRCLIB"
)

/**
 * Searches the YouTube Music WEB_REMIX catalogue. Audio delivery is resolved from the
 * corresponding video ID because YouTube Music songs are backed by YouTube media streams.
 * This is an unofficial integration; endpoints and availability can change.
 */
object YouTubeStreamingRepository {
    @Volatile private var extractorInitialized = false
    @Volatile private var cachedClientVersion: String? = null
    private val artistImageCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val trackArtworkCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    // YouTube media URLs are signed and temporary. Keep a short-lived cache so
    // a stream resolved while the current song is playing can be used on Next.
    private data class CachedAudio(val savedAtMs: Long, val stream: ResolvedAudioStream)
    private val audioStreamCache = java.util.concurrent.ConcurrentHashMap<String, CachedAudio>()
    private const val AUDIO_STREAM_CACHE_TTL_MS = 2 * 60 * 1000L

    /** Clears in-memory portrait and song-art caches when the user clears temporary data. */
    fun clearArtworkCaches() {
        artistImageCache.clear()
        trackArtworkCache.clear()
    }

    private const val MUSIC_SEARCH_URL = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false"
    private const val SONG_FILTER = "EgWKAQIIAWoKEAkQBRAKEAMQBA=="
    private const val FALLBACK_CLIENT_VERSION = "1.20241001.01.00"

    private fun initializeExtractor() {
        if (extractorInitialized) return
        synchronized(this) {
            if (!extractorInitialized) {
                NewPipe.init(HerDownloader())
                extractorInitialized = true
            }
        }
    }

    private fun clientVersion(): String {
        cachedClientVersion?.let { return it }
        val discovered = runCatching {
            val connection = (URL("https://music.youtube.com/").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val html = connection.inputStream.bufferedReader().use { it.readText() }
                Regex("\\\"INNERTUBE_CLIENT_VERSION\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"")
                    .find(html)?.groupValues?.getOrNull(1)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
        return (discovered ?: FALLBACK_CLIENT_VERSION).also { cachedClientVersion = it }
    }

    fun search(query: String): List<OnlineTrack> {
        require(query.isNotBlank()) { "Enter a song or artist to search." }
        val version = clientVersion()
        val requestBody = JSONObject()
            .put("context", JSONObject().put("client", JSONObject()
                .put("clientName", "WEB_REMIX")
                .put("clientVersion", version)
                .put("hl", "en")
                .put("gl", "IN")))
            .put("query", query.trim())
            .put("params", SONG_FILTER)
            .toString()

        val connection = (URL(MUSIC_SEARCH_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8_000
            readTimeout = 12_000
            doOutput = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Origin", "https://music.youtube.com")
            setRequestProperty("Referer", "https://music.youtube.com/")
            setRequestProperty("X-YouTube-Client-Name", "67")
            setRequestProperty("X-YouTube-Client-Version", version)
        }
        val responseText = try {
            connection.outputStream.use { it.write(requestBody.toByteArray(StandardCharsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw IllegalStateException("YouTube Music search returned HTTP $status")
            body
        } finally {
            connection.disconnect()
        }

        val root = JSONObject(responseText)
        val renderers = mutableListOf<JSONObject>()
        collectRenderers(root, renderers)
        return renderers.mapNotNull { renderer ->
            val videoId = findVideoId(renderer) ?: return@mapNotNull null
            val title = columnText(renderer, 0).ifBlank { return@mapNotNull null }
            val artist = extractArtistName(renderer)
            val durationText = findDuration(renderer)
            OnlineTrack(
                videoId = videoId,
                title = title,
                uploader = artist,
                url = "https://music.youtube.com/watch?v=$videoId",
                durationSeconds = parseDuration(durationText),
                artworkUrl = findThumbnail(renderer),
                albumTitle = extractAlbumName(renderer)
            )
        }.distinctBy { it.videoId }.take(25)
    }


    /** Refreshes catalogue metadata for a previously saved track without replacing it
     * with a different recording when the provider returns a loose match. */
    fun refreshTrackMetadata(track: OnlineTrack): OnlineTrack {
        if (isLocalTrack(track)) return track
        val knownArtist = track.uploader.takeUnless(::isPlaceholderArtist).orEmpty()
        val refreshed = runCatching {
            search(listOf(track.title, knownArtist).filter { it.isNotBlank() }.joinToString(" "))
                .firstOrNull { candidate ->
                    val oldTitle = normalize(track.title)
                    val newTitle = normalize(candidate.title)
                    val titleMatches = newTitle == oldTitle ||
                        (oldTitle.length >= 8 && (newTitle.contains(oldTitle) || oldTitle.contains(newTitle)))
                    val artistMatches = knownArtist.isBlank() || isPlaceholderArtist(candidate.uploader) ||
                        normalize(candidate.uploader).contains(normalize(knownArtist)) ||
                        normalize(knownArtist).contains(normalize(candidate.uploader))
                    titleMatches && artistMatches
                }
        }.getOrNull()
        // The YouTube Music renderer may omit artist text on some layouts. Use the
        // public Apple catalogue as a metadata fallback, not as an audio source.
        val catalogue = if (refreshed == null || isPlaceholderArtist(refreshed.uploader) ||
            refreshed.artworkUrl.isNullOrBlank() || refreshed.albumTitle.isNullOrBlank()) {
            runCatching { fetchCatalogueTrackMetadata(track.title, knownArtist) }.getOrNull()
        } else null
        return track.copy(
            title = refreshed?.title?.ifBlank { track.title } ?: catalogue?.title?.ifBlank { track.title } ?: track.title,
            uploader = refreshed?.uploader?.takeUnless(::isPlaceholderArtist)
                ?: catalogue?.artistName?.takeUnless(::isPlaceholderArtist)
                ?: track.uploader,
            url = refreshed?.url?.ifBlank { track.url } ?: track.url,
            durationSeconds = refreshed?.durationSeconds?.takeIf { it > 0L } ?: track.durationSeconds,
            artworkUrl = refreshed?.artworkUrl?.takeIf { it.isNotBlank() }
                ?: catalogue?.artworkUrl ?: track.artworkUrl,
            albumTitle = refreshed?.albumTitle?.takeIf { it.isNotBlank() }
                ?: catalogue?.albumTitle ?: track.albumTitle
        )
    }

    fun fetchTaylorSpotifyRankings(limit: Int = 80): List<SpotifyRankedTrack> {
        val url = URL("https://kworb.net/spotify/artist/06HL4z0CvFAxyc27GXpf02_songs.html")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "text/html")
        }
        return try {
            if (connection.responseCode !in 200..299) return emptyList()
            val html = connection.inputStream.bufferedReader().use { it.readText() }
            val sourceDate = Regex("""Last updated:\s*(\d{4}/\d{2}/\d{2})""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)
            Regex("""(?is)<tr\b[^>]*>(.*?)</tr>""").findAll(html).mapNotNull { row ->
                val rowHtml = row.groupValues[1]
                // Kworb includes a header row with the labels Streams / Daily / Tracks.
                // It was previously parsed as if those labels were song titles.
                if (Regex("""(?is)<th\b""").containsMatchIn(rowHtml)) return@mapNotNull null
                val cells = Regex("""(?is)<td\b[^>]*>(.*?)</td>""")
                    .findAll(rowHtml).map { it.groupValues[1] }.toList()
                if (cells.size < 3) return@mapNotNull null
                val titleCell = cells[0]
                val titleMarkup = Regex("""(?is)<a\b[^>]*>(.*?)</a>""").find(titleCell)?.groupValues?.get(1) ?: titleCell
                val title = decodeHtml(titleMarkup.replace(Regex("(?is)<[^>]+>"), " ")
                    .replace(Regex("""\s+"""), " ").trim().removePrefix("* "))
                val numbers = cells.drop(1).map { cell ->
                    decodeHtml(cell.replace(Regex("(?is)<[^>]+>"), " "))
                        .replace(",", "").replace("*", "").trim().toLongOrNull()
                }
                val total = numbers.getOrNull(0) ?: return@mapNotNull null
                val daily = numbers.getOrNull(1) ?: 0L
                val headerLabels = setOf("song title", "streams", "daily", "tracks", "total streams", "daily streams", "track")
                if (title.isBlank() || title.lowercase() in headerLabels || total <= 0L) null
                else SpotifyRankedTrack(title, total, daily, sourceDate)
            }.distinctBy { normalize(it.title) }.take(limit).toList()
        } finally {
            connection.disconnect()
        }
    }

    fun fetchArtistReleases(artist: String, limit: Int = 8): List<ArtistTrackPick> {
        val term = URLEncoder.encode(artist, "UTF-8")
        val connection = (URL("https://itunes.apple.com/search?term=$term&entity=song&limit=100").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
        }
        return try {
            if (connection.responseCode !in 200..299) return emptyList()
            val results = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).optJSONArray("results") ?: return emptyList()
            val expectedArtist = normalize(artist)
            (0 until results.length()).mapNotNull { results.optJSONObject(it) }
                .filter { normalize(it.optString("artistName")) == expectedArtist }
                .distinctBy { normalize(it.optString("trackName")) }
                .mapNotNull { item ->
                    val title = item.optString("trackName").trim()
                    if (title.isBlank()) null else ArtistTrackPick(
                        title = title,
                        artworkUrl = item.optString("artworkUrl100").takeIf { it.startsWith("https://") }
                            ?.replace("100x100bb", "600x600bb"),
                        releaseDate = item.optString("releaseDate").takeIf { it.isNotBlank() && it != "null" },
                        albumTitle = item.optString("collectionName").takeIf { it.isNotBlank() && it != "null" },
                        artistName = item.optString("artistName").takeIf { it.isNotBlank() && it != "null" }
                    )
                }
                .sortedByDescending { it.releaseDate.orEmpty() }
                .take(limit)
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Resolves the real track listing for an album through Apple's public catalogue.
     * This provides metadata only; each result still needs an independently playable source.
     */
    fun fetchAlbumTracklist(artist: String, album: String): List<ArtistTrackPick> {
        if (artist.isBlank() || album.isBlank()) return emptyList()
        val term = URLEncoder.encode("$artist $album", "UTF-8")
        val searchUrl = URL("https://itunes.apple.com/search?term=$term&entity=album&limit=30&country=US")
        val searchConnection = (searchUrl.openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
            setRequestProperty("Accept", "application/json")
        }
        val collectionId = try {
            if (searchConnection.responseCode !in 200..299) return emptyList()
            val results = JSONObject(searchConnection.inputStream.bufferedReader().use { it.readText() })
                .optJSONArray("results") ?: return emptyList()
            val expectedArtist = normalize(artist)
            val expectedAlbum = normalize(album)
            (0 until results.length()).mapNotNull { results.optJSONObject(it) }
                .mapNotNull { item ->
                    val foundArtist = normalize(item.optString("artistName"))
                    val foundAlbum = normalize(item.optString("collectionName"))
                    val artistMatch = foundArtist == expectedArtist || foundArtist.contains(expectedArtist)
                    val albumMatch = foundAlbum.isNotBlank() && (foundAlbum == expectedAlbum ||
                        foundAlbum.contains(expectedAlbum) || expectedAlbum.contains(foundAlbum))
                    if (!artistMatch || !albumMatch) null else {
                        val score = (if (foundArtist == expectedArtist) 4 else 2) +
                            (if (foundAlbum == expectedAlbum) 6 else 3)
                        score to item.optLong("collectionId", 0L)
                    }
                }
                .filter { it.second > 0L }
                .maxByOrNull { it.first }?.second ?: return emptyList()
        } finally {
            searchConnection.disconnect()
        }

        val lookupConnection = (URL("https://itunes.apple.com/lookup?id=$collectionId&entity=song&limit=100&country=US")
            .openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (lookupConnection.responseCode !in 200..299) return emptyList()
            val results = JSONObject(lookupConnection.inputStream.bufferedReader().use { it.readText() })
                .optJSONArray("results") ?: return emptyList()
            (0 until results.length()).mapNotNull { results.optJSONObject(it) }
                .filter { it.optString("wrapperType") == "track" && it.optString("kind") == "song" }
                .mapNotNull { item ->
                    val title = item.optString("trackName").trim()
                    if (title.isBlank()) null else ArtistTrackPick(
                        title = title,
                        artworkUrl = item.optString("artworkUrl100").takeIf { it.startsWith("https://") }
                            ?.replace("100x100bb", "600x600bb"),
                        releaseDate = item.optString("releaseDate").takeIf { it.isNotBlank() && it != "null" },
                        albumTitle = item.optString("collectionName").takeIf { it.isNotBlank() && it != "null" },
                        artistName = item.optString("artistName").takeIf { it.isNotBlank() && it != "null" }
                    )
                }
        } finally {
            lookupConnection.disconnect()
        }
    }

    /** Selects the best real catalogue match for a requested title and artist. */
    fun findBestTrackMatch(results: List<OnlineTrack>, title: String, artist: String): OnlineTrack? =
        results.mapNotNull { candidate ->
            TrackMatchScorer.score(title, artist, candidate.title, candidate.uploader)?.let { it to candidate }
        }.maxByOrNull { it.first }?.second

    private fun decodeHtml(value: String): String = value
        .replace("&amp;", "&").replace("&#39;", "'").replace("&quot;", "\"")
        .replace("&nbsp;", " ").replace("&rsquo;", "’").replace("&ldquo;", "“")
        .replace("&rdquo;", "”").replace("&mdash;", "—").replace("&ndash;", "–")

    fun isLocalTrack(track: OnlineTrack): Boolean = track.videoId.startsWith("local:") ||
        track.url.startsWith("content://") || track.url.startsWith("file://")

    fun isRemoteFlacTrack(track: OnlineTrack): Boolean = RemoteFlacSource.isRemoteFlacTrack(track)

    /** Returns current catalogue song suggestions from Apple's public Search API.
     * These are relevance-ranked catalogue results, not chart or streaming rankings. */
    fun fetchArtistSongPicks(artist: String, limit: Int = 4): List<ArtistTrackPick> {
        val term = URLEncoder.encode(artist, "UTF-8")
        val connection = (URL("https://itunes.apple.com/search?term=$term&entity=song&limit=20").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
        }
        return try {
            if (connection.responseCode !in 200..299) return emptyList()
            val results = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).optJSONArray("results") ?: return emptyList()
            val targetArtist = normalize(artist)
            (0 until results.length()).mapNotNull { results.optJSONObject(it) }
                .filter { normalize(it.optString("artistName")).contains(targetArtist) }
                .distinctBy { normalize(it.optString("trackName")) }
                .mapNotNull { item ->
                    val title = item.optString("trackName").trim()
                    if (title.isBlank()) null else ArtistTrackPick(
                        title,
                        item.optString("artworkUrl100").takeIf { it.startsWith("https://") }
                            ?.replace("100x100bb", "600x600bb"),
                        albumTitle = item.optString("collectionName").takeIf { it.isNotBlank() && it != "null" },
                        artistName = item.optString("artistName").takeIf { it.isNotBlank() && it != "null" }
                    )
                }.take(limit)
        } finally {
            connection.disconnect()
        }
    }

    /** Resolve a representative artist image from Wikipedia's public page-image API. */
    fun fetchArtistImage(artist: String): String? {
        artistImageCache[artist.lowercase()]?.let { return it }
        val page = when (artist.lowercase()) {
            "olivia rodrigo" -> "Olivia Rodrigo"
            "sabrina carpenter" -> "Sabrina Carpenter"
            "gracie abrams" -> "Gracie Abrams"
            "taylor swift" -> "Taylor Swift"
            else -> artist.trim()
        }
        val encodedTitle = URLEncoder.encode(page.replace(' ', '_'), "UTF-8")
        val connection = (URL("https://en.wikipedia.org/w/api.php?action=query&titles=$encodedTitle&prop=pageimages&format=json&redirects=1&pithumbsize=900").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            while (keys.hasNext()) {
                val pageObject = pages.optJSONObject(keys.next()) ?: continue
                val image = pageObject.optJSONObject("thumbnail")?.optString("source")
                    ?.takeIf { it.startsWith("https://") }
                if (image != null) {
                    artistImageCache[artist.lowercase()] = image
                    return image
                }
            }
            null
        } finally {
            connection.disconnect()
        }
    }

    /** Fetch title, artist, album and artwork metadata without using this catalogue as audio. */
    fun fetchCatalogueTrackMetadata(title: String, artistHint: String = ""): ArtistTrackPick? {
        if (title.isBlank()) return null
        val term = URLEncoder.encode(listOf(title, artistHint).filter { it.isNotBlank() }.joinToString(" "), "UTF-8")
        val connection = (URL("https://itunes.apple.com/search?term=$term&entity=song&limit=20").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            val results = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).optJSONArray("results") ?: return null
            val candidates = (0 until results.length()).mapNotNull { results.optJSONObject(it) }
            val matching = candidates.mapNotNull { item ->
                val candidateTitle = item.optString("trackName")
                val candidateArtist = item.optString("artistName")
                val score = if (artistHint.isBlank()) {
                    if (normalize(candidateTitle) == normalize(title) && candidateArtist.isNotBlank()) 100 else null
                } else {
                    TrackMatchScorer.score(title, artistHint, candidateTitle, candidateArtist)
                }
                score?.let { it to item }
            }
            // When the saved artist is unknown, don't guess between same-title songs by
            // different performers. Keep the old metadata until a confident match exists.
            val exactTitleArtists = matching.filter { it.first >= 100 }
                .map { normalize(it.second.optString("artistName")) }.distinct()
            if (artistHint.isBlank() && exactTitleArtists.size != 1) return null
            val best = matching.maxByOrNull { it.first }?.second ?: return null
            ArtistTrackPick(
                title = best.optString("trackName").trim().ifBlank { title },
                artworkUrl = best.optString("artworkUrl100").takeIf { it.startsWith("https://") }
                    ?.replace("100x100bb", "600x600bb"),
                releaseDate = best.optString("releaseDate").takeIf { it.isNotBlank() && it != "null" },
                albumTitle = best.optString("collectionName").takeIf { it.isNotBlank() && it != "null" },
                artistName = best.optString("artistName").takeIf { it.isNotBlank() && it != "null" }
            )
        } finally {
            connection.disconnect()
        }
    }

    /** Looks up a real cover image for a song recommendation via Apple's public catalogue. */
    fun fetchTrackArtwork(title: String, artist: String): String? {
        if (title.isBlank() || artist.isBlank()) return null
        val cacheKey = "${artist.lowercase()}|${title.lowercase()}"
        trackArtworkCache[cacheKey]?.let { return it }
        val term = URLEncoder.encode("$title $artist", "UTF-8")
        val connection = (URL("https://itunes.apple.com/search?term=$term&entity=song&limit=8").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            val results = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).optJSONArray("results") ?: return null
            val candidates = (0 until results.length()).mapNotNull { results.optJSONObject(it) }
            val best = candidates.mapNotNull { item ->
                TrackMatchScorer.score(title, artist, item.optString("trackName"), item.optString("artistName"))
                    ?.let { it to item }
            }.maxByOrNull { it.first }?.second ?: return null
            best.optString("artworkUrl100").takeIf { it.startsWith("https://") }
                ?.replace("100x100bb", "600x600bb")
                ?.also { trackArtworkCache[cacheKey] = it }
        } finally {
            connection.disconnect()
        }
    }

    private fun extractArtistName(renderer: JSONObject): String {
        val runs = renderer.optJSONArray("flexColumns")?.optJSONObject(1)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")?.optJSONArray("runs")
        if (runs != null) {
            val parsedRuns = (0 until runs.length()).mapNotNull { runs.optJSONObject(it) }
            val linkedArtist = parsedRuns.firstOrNull { run ->
                val text = run.optString("text").trim()
                val endpoint = run.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("browseEndpoint")
                val browseId = endpoint?.optString("browseId").orEmpty()
                text.isNotBlank() && !isGenericSubtitle(text) &&
                    !text.matches(Regex("(?i)\\d{1,2}:\\d{2}(:\\d{2})?")) &&
                    browseId.isNotBlank() && !browseId.startsWith("MPRE", true)
            }?.optString("text")?.trim()
            if (!linkedArtist.isNullOrBlank()) return linkedArtist
        }
        val parts = columnRuns(renderer, 1)
            .flatMap { it.split(" • ", " · ", " | ", " – ") }
            .map { it.trim() }
            .filter { it.isNotBlank() && !isGenericSubtitle(it) && !it.matches(Regex("(?i)\\d{1,2}:\\d{2}(:\\d{2})?")) }
        return parts.firstOrNull { !isPlaceholderArtist(it) } ?: "Artist unavailable"
    }

    private fun extractAlbumName(renderer: JSONObject): String? {
        val runs = renderer.optJSONArray("flexColumns")?.optJSONObject(1)
            ?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")?.optJSONArray("runs")
        if (runs != null) {
            val parsed = (0 until runs.length()).mapNotNull { runs.optJSONObject(it) }
            val linkedAlbum = parsed.firstOrNull { run ->
                val text = run.optString("text").trim()
                val browseId = run.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("browseEndpoint")?.optString("browseId").orEmpty()
                text.isNotBlank() && browseId.startsWith("MPRE", true)
            }?.optString("text")?.trim()
            if (!linkedAlbum.isNullOrBlank()) return linkedAlbum
            val textual = columnRuns(renderer, 1)
                .flatMap { it.split(" • ", " · ", " | ") }
                .map { it.trim() }
                .filter { it.isNotBlank() && !isGenericSubtitle(it) }
            return textual.getOrNull(1)
        }
        return null
    }

    private fun isGenericSubtitle(value: String): Boolean = value.trim().lowercase() in setOf(
        "song", "video", "album", "single", "ep", "playlist", "podcast", "music video", "various artists"
    )

    private fun isPlaceholderArtist(value: String): Boolean = value.isBlank() || value.equals("unknown artist", true) ||
        value.equals("artist unavailable", true) || value.equals("youtube music", true)

    private fun normalize(value: String): String = value.lowercase()
        .replace(Regex("[^a-z0-9]+"), " ").trim()

    fun resolveAudio(videoId: String): ResolvedAudioStream {
        require(videoId.isNotBlank()) { "Missing video ID." }
        val now = System.currentTimeMillis()
        audioStreamCache[videoId]?.let { cached ->
            if (now - cached.savedAtMs < AUDIO_STREAM_CACHE_TTL_MS) return cached.stream
            audioStreamCache.remove(videoId, cached)
        }
        initializeExtractor()
        val info = StreamInfo.getInfo("https://www.youtube.com/watch?v=$videoId")
        val available = info.audioStreams.filter { it.isUrl }
        // Ignore streams whose bitrate is unknown when a measured option is available.
        val measured = available.filter { it.averageBitrate > 0 }
        val audio = (measured.ifEmpty { available })
            .maxWithOrNull(
                compareBy<org.schabi.newpipe.extractor.stream.AudioStream> { it.averageBitrate }
                    .thenBy { if (it.codec?.contains("opus", ignoreCase = true) == true) 1 else 0 }
            )
            ?: throw IllegalStateException("No playable audio stream was found for this YouTube Music song.")
        val resolved = ResolvedAudioStream(
            url = audio.content,
            bitrateKbps = (audio.averageBitrate.coerceAtLeast(0) / 1000),
            codec = audio.codec.orEmpty()
        )
        audioStreamCache[videoId] = CachedAudio(System.currentTimeMillis(), resolved)
        return resolved
    }

    /** Resolve an upcoming track off the UI thread while the current track plays. */
    fun prefetchAudio(videoId: String) {
        if (videoId.isBlank()) return
        runCatching { resolveAudio(videoId) }
    }

    fun clearAudioStreamCache() {
        audioStreamCache.clear()
    }

    fun fetchLyrics(title: String, artist: String?, durationSeconds: Long): TrackLyrics? {
        if (title.isBlank()) return null
        val query = listOf(title, artist.orEmpty()).filter { it.isNotBlank() }.joinToString(" ")
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val searchConnection = (URL("https://lrclib.net/api/search?q=$encodedQuery").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
            setRequestProperty("Accept", "application/json")
        }
        val response = try {
            if (searchConnection.responseCode !in 200..299) return null
            searchConnection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            searchConnection.disconnect()
        }
        val results = JSONArray(response)
        if (results.length() == 0) return null
        val expectedArtist = artist.orEmpty()
        val selected = (0 until results.length())
            .mapNotNull { results.optJSONObject(it) }
            .minByOrNull { item ->
                val titlePenalty = if (item.optString("trackName").equals(title, true)) 0 else 4
                val artistPenalty = if (expectedArtist.isBlank() || item.optString("artistName").contains(expectedArtist, true)) 0 else 3
                val durationPenalty = if (durationSeconds <= 0L) 0 else kotlin.math.abs(item.optLong("duration") - durationSeconds).toInt().coerceAtMost(120)
                titlePenalty + artistPenalty + durationPenalty
            } ?: return null
        val synced = selected.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
        val plain = selected.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
        val parsed = synced?.let(::parseLrc).orEmpty()
        if (parsed.isEmpty() && plain == null) return null
        return TrackLyrics(plainLyrics = plain, syncedLines = parsed)
    }

    private fun collectRenderers(value: Any?, output: MutableList<JSONObject>) {
        when (value) {
            is JSONObject -> {
                value.optJSONObject("musicResponsiveListItemRenderer")?.let(output::add)
                val keys = value.keys()
                while (keys.hasNext()) collectRenderers(value.opt(keys.next()), output)
            }
            is JSONArray -> for (index in 0 until value.length()) collectRenderers(value.opt(index), output)
        }
    }

    private fun columnRuns(renderer: JSONObject, index: Int): List<String> {
        val columns = renderer.optJSONArray("flexColumns") ?: return emptyList()
        val column = columns.optJSONObject(index) ?: return emptyList()
        val text = column.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text") ?: return emptyList()
        val runs = text.optJSONArray("runs") ?: return listOf(text.optString("simpleText")).filter { it.isNotBlank() }
        return (0 until runs.length()).mapNotNull { runs.optJSONObject(it)?.optString("text") }
            .filter { it.isNotBlank() }
    }

    private fun columnText(renderer: JSONObject, index: Int): String = columnRuns(renderer, index).joinToString("").trim()

    private fun findVideoId(value: Any?): String? {
        when (value) {
            is JSONObject -> {
                val watchEndpoint = value.optJSONObject("watchEndpoint")
                if (watchEndpoint != null) {
                    val directId = watchEndpoint.optString("videoId")
                    if (directId.isNotBlank()) return directId
                }
                val playlistItem = value.optJSONObject("playlistItemData")
                if (playlistItem != null) {
                    val playlistVideoId = playlistItem.optString("videoId")
                    if (playlistVideoId.isNotBlank()) return playlistVideoId
                }
                val keys = value.keys()
                while (keys.hasNext()) findVideoId(value.opt(keys.next()))?.let { return it }
            }
            is JSONArray -> for (index in 0 until value.length()) findVideoId(value.opt(index))?.let { return it }
        }
        return null
    }

    private fun findThumbnail(renderer: JSONObject): String? {
        val thumbnailRoot = renderer.optJSONObject("thumbnail")
            ?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")
            ?: return null
        val thumbnails = thumbnailRoot.optJSONArray("thumbnails") ?: return null
        val best = (0 until thumbnails.length())
            .mapNotNull { thumbnails.optJSONObject(it) }
            .filter { it.optString("url").startsWith("https://") || it.optString("url").startsWith("http://") }
            .maxByOrNull { item ->
                val url = item.optString("url")
                val dimensions = Regex("""w(\d+)-h(\d+)""").find(url)
                val width = item.optInt("width", 0).takeIf { it > 0 }
                    ?: dimensions?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                val height = item.optInt("height", 0).takeIf { it > 0 }
                    ?: dimensions?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
                width.toLong() * height.toLong()
            } ?: return null
        val url = best.optString("url")
        // Prefer the largest supplied image, then request a 544px rendition from the
        // same Google image asset where YouTube exposes size variants.
        return if (url.contains("googleusercontent.com") && Regex("""=w\d+-h\d+""").containsMatchIn(url)) {
            url.replace(Regex("""=w\d+-h\d+[^?]*"""), "=w544-h544-l90-rj")
        } else url
    }

    private fun findDuration(renderer: JSONObject): String {
        val fixed = renderer.optJSONArray("fixedColumns") ?: return ""
        for (index in 0 until fixed.length()) {
            val text = fixed.optJSONObject(index)
                ?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")
                ?.optJSONObject("text")
            val candidate = text?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                ?: text?.optString("simpleText").orEmpty()
            if (candidate.matches(Regex("\\d{1,2}:\\d{2}(?::\\d{2})?"))) return candidate
        }
        return ""
    }

    private fun parseDuration(value: String): Long {
        val parts = value.split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> 0L
        }
    }

    private fun parseLrc(value: String): List<LyricLine> {
        val pattern = Regex("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?](.*)")
        return value.lineSequence().mapNotNull { line ->
            val match = pattern.matchEntire(line.trim()) ?: return@mapNotNull null
            val minutes = match.groupValues[1].toLongOrNull() ?: 0L
            val seconds = match.groupValues[2].toLongOrNull() ?: 0L
            val fraction = match.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
            val text = match.groupValues[4].trim()
            if (text.isBlank()) null else LyricLine((minutes * 60 + seconds) * 1000 + fraction, text)
        }.sortedBy { it.timestampMs }.toList()
    }

    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36"
}
