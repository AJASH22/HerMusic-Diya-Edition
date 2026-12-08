package com.ajash.music.streaming

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Spotify Web API catalogue metadata. This repository never requests or downloads audio. */
data class SpotifyTrackMetadata(
    val id: String,
    val title: String,
    val artistNames: String,
    val artistIds: List<String>,
    val albumTitle: String,
    val albumImageUrl: String?,
    val releaseDate: String?,
    val durationMs: Long,
    val spotifyUrl: String,
    val isrc: String?
)

data class SpotifyArtistMetadata(
    val id: String,
    val name: String,
    val imageUrl: String?,
    val spotifyUrl: String,
    val genres: List<String>
)

data class SpotifyAlbumMetadata(
    val id: String,
    val name: String,
    val artistNames: String,
    val imageUrl: String?,
    val releaseDate: String?,
    val spotifyUrl: String
)

data class SpotifyCatalogResults(
    val tracks: List<SpotifyTrackMetadata>,
    val artists: List<SpotifyArtistMetadata>,
    val albums: List<SpotifyAlbumMetadata>
)

object SpotifyMetadataRepository {
    const val PREF_CLIENT_ID = "spotify_client_id"
    // Public Spotify OAuth client ID supplied by the app owner.
    const val DEFAULT_CLIENT_ID = "d1905be2a0ac4a9ba6f675ab573634d4"
    private const val PREF_ACCESS_TOKEN = "spotify_access_token"
    private const val PREF_REFRESH_TOKEN = "spotify_refresh_token"
    private const val PREF_EXPIRES_AT = "spotify_token_expires_at"
    private const val PREF_CACHE_PREFIX = "spotify_track_cache_"
    private const val API_BASE = "https://api.spotify.com/v1"
    private const val TOKEN_URL = "https://accounts.spotify.com/api/token"
    private const val AUTHORIZE_URL = "https://accounts.spotify.com/authorize"
    private const val MARKET = "IN"
    private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L

    fun isConfigured(prefs: SharedPreferences): Boolean =
        prefs.getString(PREF_CLIENT_ID, DEFAULT_CLIENT_ID).orEmpty().trim().ifBlank { DEFAULT_CLIENT_ID }.isNotEmpty()

    fun isConnected(prefs: SharedPreferences): Boolean {
        val access = prefs.getString(PREF_ACCESS_TOKEN, null)
        val refresh = prefs.getString(PREF_REFRESH_TOKEN, null)
        val expiresAt = prefs.getLong(PREF_EXPIRES_AT, 0L)
        return !access.isNullOrBlank() && (expiresAt > System.currentTimeMillis() || !refresh.isNullOrBlank())
    }

    fun disconnect(prefs: SharedPreferences) {
        prefs.edit()
            .remove(PREF_ACCESS_TOKEN)
            .remove(PREF_REFRESH_TOKEN)
            .remove(PREF_EXPIRES_AT)
            .apply()
    }

    /** Authorization Code + PKCE. The only app credential stored is the public client ID. */
    suspend fun connect(context: Context, prefs: SharedPreferences, rawClientId: String): String =
        withContext(Dispatchers.IO) {
            val clientId = rawClientId.trim().ifBlank { DEFAULT_CLIENT_ID }
            require(clientId.isNotBlank()) { "Enter your Spotify Client ID first." }
            require(clientId.matches(Regex("[A-Za-z0-9]+"))) { "That does not look like a Spotify Client ID." }

            val verifierBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(verifierBytes)
            val challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(StandardCharsets.US_ASCII))
            )
            val stateBytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
            val state = Base64.getUrlEncoder().withoutPadding().encodeToString(stateBytes)

            // Spotify requires the redirect URI used in the authorize request to match
            // the URI registered in the developer dashboard. A random port made login fail.
            ServerSocket().use { server ->
                server.reuseAddress = true
                server.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 4381))
                server.soTimeout = 180_000
                val redirectUri = "http://127.0.0.1:4381"
                val authUrl = "$AUTHORIZE_URL?" + listOf(
                    "client_id=${enc(clientId)}",
                    "response_type=code",
                    "redirect_uri=${enc(redirectUri)}",
                    "code_challenge_method=S256",
                    "code_challenge=${enc(challenge)}",
                    "state=${enc(state)}",
                    "show_dialog=true"
                ).joinToString("&")

                val launchFailure = AtomicReference<Throwable?>(null)
                val launchLatch = CountDownLatch(1)
                Handler(Looper.getMainLooper()).post {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(authUrl))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (error: Throwable) {
                        launchFailure.set(error)
                    } finally {
                        launchLatch.countDown()
                    }
                }
                if (!launchLatch.await(10, TimeUnit.SECONDS)) {
                    throw IllegalStateException("Could not open Spotify authorization in the browser.")
                }
                launchFailure.get()?.let { throw IllegalStateException("Could not open Spotify authorization: ${it.message}") }

                val callback = server.accept().use { socket ->
                    socket.soTimeout = 10_000
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                    val requestLine = reader.readLine().orEmpty()
                    while (true) {
                        val header = reader.readLine() ?: break
                        if (header.isEmpty()) break
                    }
                    val target = requestLine.split(' ').getOrNull(1).orEmpty()
                    val uri = Uri.parse("http://127.0.0.1$target")
                    val callbackState = uri.getQueryParameter("state")
                    val code = uri.getQueryParameter("code")
                    val error = uri.getQueryParameter("error")
                    val page = if (code != null && callbackState == state) {
                        "<html><body><h3>Spotify connected</h3><p>You can return to HerMusic now.</p></body></html>"
                    } else {
                        "<html><body><h3>Spotify was not connected</h3><p>Return to HerMusic and try again.</p></body></html>"
                    }
                    val bytes = page.toByteArray(StandardCharsets.UTF_8)
                    val response = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nConnection: close\r\nContent-Length: ${bytes.size}\r\n\r\n"
                    socket.getOutputStream().apply {
                        write(response.toByteArray(StandardCharsets.UTF_8))
                        write(bytes)
                        flush()
                    }
                    if (callbackState != state) throw IllegalStateException("Spotify authorization state did not match. Please try again.")
                    if (!error.isNullOrBlank()) throw IllegalStateException("Spotify authorization was cancelled: $error")
                    code ?: throw IllegalStateException("Spotify did not return an authorization code.")
                }

                val tokenJson = postForm(TOKEN_URL, mapOf(
                    "client_id" to clientId,
                    "grant_type" to "authorization_code",
                    "code" to callback,
                    "redirect_uri" to redirectUri,
                    "code_verifier" to verifier
                ))
                val accessToken = tokenJson.optString("access_token")
                if (accessToken.isBlank()) throw IllegalStateException("Spotify did not issue an access token.")
                prefs.edit()
                    .putString(PREF_CLIENT_ID, clientId)
                    .putString(PREF_ACCESS_TOKEN, accessToken)
                    .putString(PREF_REFRESH_TOKEN, tokenJson.optString("refresh_token").takeIf { it.isNotBlank() }
                        ?: prefs.getString(PREF_REFRESH_TOKEN, null))
                    .putLong(PREF_EXPIRES_AT, System.currentTimeMillis() + tokenJson.optLong("expires_in", 3600L) * 1000L)
                    .apply()
            }
            "Spotify metadata connected. Search and artwork can now be enriched from Spotify."
        }

    fun searchTracks(prefs: SharedPreferences, query: String, limit: Int = 10): List<SpotifyTrackMetadata> {
        if (query.isBlank()) return emptyList()
        val q = query.trim()
        val json = authorizedGet(prefs, "/search?q=${enc(q)}&type=track&market=$MARKET&limit=${limit.coerceIn(1, 10)}")
        val items = json.optJSONObject("tracks")?.optJSONArray("items") ?: JSONArray()
        return (0 until items.length()).mapNotNull { items.optJSONObject(it)?.let(::parseTrack) }
    }

    fun searchCatalog(prefs: SharedPreferences, query: String, limit: Int = 10): SpotifyCatalogResults {
        if (query.isBlank()) return SpotifyCatalogResults(emptyList(), emptyList(), emptyList())
        val json = authorizedGet(
            prefs,
            "/search?q=${enc(query.trim())}&type=track,artist,album&market=$MARKET&limit=${limit.coerceIn(1, 10)}"
        )
        val tracksJson = json.optJSONObject("tracks")?.optJSONArray("items") ?: JSONArray()
        val artistsJson = json.optJSONObject("artists")?.optJSONArray("items") ?: JSONArray()
        val albumsJson = json.optJSONObject("albums")?.optJSONArray("items") ?: JSONArray()
        return SpotifyCatalogResults(
            tracks = (0 until tracksJson.length()).mapNotNull { tracksJson.optJSONObject(it)?.let(::parseTrack) },
            artists = (0 until artistsJson.length()).mapNotNull { artistsJson.optJSONObject(it)?.let(::parseArtist) },
            albums = (0 until albumsJson.length()).mapNotNull { albumsJson.optJSONObject(it)?.let(::parseAlbum) }
        )
    }

    /** Uses cached metadata for up to 24 hours, then refreshes from Spotify. */
    fun enrichTrack(
        prefs: SharedPreferences,
        track: OnlineTrack,
        forceRefresh: Boolean = false
    ): OnlineTrack {
        if (track.videoId.startsWith("local:") || RemoteFlacSource.isRemoteFlacTrack(track) || MonochromeRepository.isTrack(track) || EchoLosslessRepository.isTrack(track)) return track
        val cacheKey = cacheKey(track.title, track.uploader)
        val now = System.currentTimeMillis()
        val cached = prefs.getString(PREF_CACHE_PREFIX + cacheKey, null)?.let { runCatching { JSONObject(it) }.getOrNull() }
        val metadata = if (!forceRefresh && cached != null && now - cached.optLong("cachedAt", 0L) < CACHE_TTL_MS) {
            cached.optJSONObject("track")?.let(::parseCachedTrack)
        } else {
            val found = runCatching {
                searchTracks(prefs, "${track.title} ${track.uploader}", 10)
                    .let {
                        SpotifyTrackMatcher.bestMatch(
                            track.title, track.uploader, track.durationSeconds, it,
                            expectedAlbum = track.albumTitle,
                            expectedIsrc = track.spotifyIsrc
                        )
                    }
            }.getOrNull()
            if (found != null) {
                prefs.edit().putString(PREF_CACHE_PREFIX + cacheKey,
                    JSONObject().put("cachedAt", now).put("track", trackToJson(found)).toString()).apply()
            }
            found
        } ?: return track
        return SpotifyTrackMatcher.apply(track, metadata)
    }

    /** Enriches a single YouTube search batch with one Spotify search request, not one request per row. */
    fun enrichSearchResults(
        prefs: SharedPreferences,
        youtubeTracks: List<OnlineTrack>,
        query: String
    ): List<OnlineTrack> {
        if (youtubeTracks.isEmpty() || query.isBlank()) return youtubeTracks
        val spotifyTracks = searchTracks(prefs, query, 10)
        if (spotifyTracks.isEmpty()) return youtubeTracks
        return youtubeTracks.map { youtube ->
            val match = SpotifyTrackMatcher.bestMatch(
                youtube.title, youtube.uploader, youtube.durationSeconds, spotifyTracks,
                expectedAlbum = youtube.albumTitle,
                expectedIsrc = youtube.spotifyIsrc
            )
            if (match == null) youtube else SpotifyTrackMatcher.apply(youtube, match)
        }
    }

    private fun authorizedGet(prefs: SharedPreferences, path: String): JSONObject {
        val token = accessToken(prefs)
        val connection = (URL(API_BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 18_000
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HerMusic Android")
        }
        return try {
            val status = connection.responseCode
            val body = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status == 429) throw IllegalStateException("Spotify rate limit reached. Try again shortly.")
            if (status !in 200..299) throw IllegalStateException("Spotify metadata request failed (HTTP $status). Check your Spotify connection in Settings.")
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun accessToken(prefs: SharedPreferences): String {
        val now = System.currentTimeMillis()
        val current = prefs.getString(PREF_ACCESS_TOKEN, null)
        val expiresAt = prefs.getLong(PREF_EXPIRES_AT, 0L)
        if (!current.isNullOrBlank() && expiresAt > now + 60_000L) return current
        val refresh = prefs.getString(PREF_REFRESH_TOKEN, null)
            ?: throw IllegalStateException("Connect Spotify in Settings to enable Spotify metadata.")
        val clientId = prefs.getString(PREF_CLIENT_ID, DEFAULT_CLIENT_ID).orEmpty().ifBlank { DEFAULT_CLIENT_ID }
        val json = postForm(TOKEN_URL, mapOf(
            "client_id" to clientId,
            "grant_type" to "refresh_token",
            "refresh_token" to refresh
        ))
        val token = json.optString("access_token")
        if (token.isBlank()) throw IllegalStateException("Spotify could not refresh its access token. Reconnect in Settings.")
        prefs.edit()
            .putString(PREF_ACCESS_TOKEN, token)
            .putString(PREF_REFRESH_TOKEN, json.optString("refresh_token").takeIf { it.isNotBlank() } ?: refresh)
            .putLong(PREF_EXPIRES_AT, now + json.optLong("expires_in", 3600L) * 1000L)
            .apply()
        return token
    }

    private fun postForm(endpoint: String, fields: Map<String, String>): JSONObject {
        val body = fields.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = 18_000
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            connection.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
            val status = connection.responseCode
            val response = (if (status in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val message = runCatching { JSONObject(response).optString("error_description") }.getOrNull()
                throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "Spotify authorization failed (HTTP $status).")
            }
            JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseTrack(item: JSONObject): SpotifyTrackMetadata {
        val album = item.optJSONObject("album") ?: JSONObject()
        val artists = item.optJSONArray("artists") ?: JSONArray()
        val names = mutableListOf<String>()
        val ids = mutableListOf<String>()
        for (index in 0 until artists.length()) {
            val artist = artists.optJSONObject(index) ?: continue
            artist.optString("name").takeIf { it.isNotBlank() }?.let(names::add)
            artist.optString("id").takeIf { it.isNotBlank() }?.let(ids::add)
        }
        return SpotifyTrackMetadata(
            id = item.optString("id"),
            title = item.optString("name"),
            artistNames = names.joinToString(", "),
            artistIds = ids,
            albumTitle = album.optString("name"),
            albumImageUrl = firstImage(album.optJSONArray("images")),
            releaseDate = album.optString("release_date").takeIf { it.isNotBlank() },
            durationMs = item.optLong("duration_ms", 0L),
            spotifyUrl = item.optJSONObject("external_urls")?.optString("spotify").orEmpty(),
            isrc = item.optJSONObject("external_ids")?.optString("isrc")?.takeIf { it.isNotBlank() }
        )
    }

    private fun parseArtist(item: JSONObject): SpotifyArtistMetadata {
        val genres = item.optJSONArray("genres") ?: JSONArray()
        return SpotifyArtistMetadata(
            id = item.optString("id"),
            name = item.optString("name"),
            imageUrl = firstImage(item.optJSONArray("images")),
            spotifyUrl = item.optJSONObject("external_urls")?.optString("spotify").orEmpty(),
            genres = (0 until genres.length()).mapNotNull { genres.optString(it).takeIf(String::isNotBlank) }
        )
    }

    private fun parseAlbum(item: JSONObject): SpotifyAlbumMetadata {
        val artists = item.optJSONArray("artists") ?: JSONArray()
        val names = (0 until artists.length()).mapNotNull { artists.optJSONObject(it)?.optString("name")?.takeIf { name -> name.isNotBlank() } }
        return SpotifyAlbumMetadata(
            id = item.optString("id"),
            name = item.optString("name"),
            artistNames = names.joinToString(", "),
            imageUrl = firstImage(item.optJSONArray("images")),
            releaseDate = item.optString("release_date").takeIf { it.isNotBlank() },
            spotifyUrl = item.optJSONObject("external_urls")?.optString("spotify").orEmpty()
        )
    }

    private fun firstImage(images: JSONArray?): String? = images?.optJSONObject(0)?.optString("url")
        ?.takeIf { it.startsWith("https://") }

    private fun trackToJson(track: SpotifyTrackMetadata): JSONObject = JSONObject()
        .put("id", track.id)
        .put("title", track.title)
        .put("artistNames", track.artistNames)
        .put("artistIds", JSONArray(track.artistIds))
        .put("albumTitle", track.albumTitle)
        .put("albumImageUrl", track.albumImageUrl ?: "")
        .put("releaseDate", track.releaseDate ?: "")
        .put("durationMs", track.durationMs)
        .put("spotifyUrl", track.spotifyUrl)
        .put("isrc", track.isrc ?: "")

    private fun parseCachedTrack(json: JSONObject): SpotifyTrackMetadata {
        val artistIdsJson = json.optJSONArray("artistIds") ?: JSONArray()
        return SpotifyTrackMetadata(
            id = json.optString("id"),
            title = json.optString("title"),
            artistNames = json.optString("artistNames"),
            artistIds = (0 until artistIdsJson.length()).map { artistIdsJson.optString(it) },
            albumTitle = json.optString("albumTitle"),
            albumImageUrl = json.optString("albumImageUrl").takeIf { it.isNotBlank() },
            releaseDate = json.optString("releaseDate").takeIf { it.isNotBlank() },
            durationMs = json.optLong("durationMs", 0L),
            spotifyUrl = json.optString("spotifyUrl"),
            isrc = json.optString("isrc").takeIf { it.isNotBlank() }
        )
    }

    private fun cacheKey(title: String, artist: String): String {
        val raw = (title.trim().lowercase(Locale.ROOT) + "|" + artist.trim().lowercase(Locale.ROOT))
        return MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(StandardCharsets.UTF_8))
            .take(12).joinToString("") { "%02x".format(Locale.US, it) }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}

/**
 * Conservative Spotify metadata matcher. It uses stable identifiers first, then title,
 * artist, album and duration. Explicit version tags (live/remix/remaster/etc.) must agree
 * so a studio recording is not silently substituted for a different recording.
 */
object SpotifyTrackMatcher {
    fun bestMatch(
        title: String,
        artist: String,
        durationSeconds: Long,
        candidates: List<SpotifyTrackMetadata>,
        expectedAlbum: String? = null,
        expectedIsrc: String? = null
    ): SpotifyTrackMetadata? = candidates
        .map { candidate -> candidate to score(title, artist, durationSeconds, candidate, expectedAlbum, expectedIsrc) }
        .filter { it.second >= 82 }
        .maxByOrNull { it.second }
        ?.first

    fun score(
        title: String,
        artist: String,
        durationSeconds: Long,
        candidate: SpotifyTrackMetadata,
        expectedAlbum: String? = null,
        expectedIsrc: String? = null
    ): Int {
        val wantedIsrc = normalizeIsrc(expectedIsrc)
        val candidateIsrc = normalizeIsrc(candidate.isrc)
        if (wantedIsrc.isNotBlank() && wantedIsrc == candidateIsrc) return 250

        if (!versionsCompatible(title, candidate.title)) return 0
        val titleScore = textScore(title, candidate.title)
        val artistScore = textScore(artist, candidate.artistNames)
        if (titleScore < 65 || artistScore < 55) return 0

        var score = titleScore + artistScore
        val wantedAlbum = expectedAlbum.orEmpty()
        if (wantedAlbum.isNotBlank()) {
            val albumScore = textScore(wantedAlbum, candidate.albumTitle)
            if (albumScore >= 75) score += 8
            else if (albumScore == 0) score -= 3
        }
        if (durationSeconds > 0 && candidate.durationMs > 0) {
            val difference = kotlin.math.abs(durationSeconds * 1000L - candidate.durationMs)
            if (difference > 30_000L) return 0
            score += when {
                difference <= 2_000L -> 12
                difference <= 4_000L -> 10
                difference <= 10_000L -> 6
                difference <= 20_000L -> 2
                else -> -15
            }
        }
        return score
    }

    fun apply(track: OnlineTrack, metadata: SpotifyTrackMetadata): OnlineTrack = track.copy(
        title = metadata.title.ifBlank { track.title },
        uploader = metadata.artistNames.ifBlank { track.uploader },
        durationSeconds = metadata.durationMs.takeIf { it > 0 }?.div(1000L) ?: track.durationSeconds,
        artworkUrl = metadata.albumImageUrl ?: track.artworkUrl,
        albumTitle = metadata.albumTitle.ifBlank { track.albumTitle.orEmpty() }.ifBlank { null },
        spotifyId = metadata.id,
        spotifyUrl = metadata.spotifyUrl,
        spotifyArtworkUrl = metadata.albumImageUrl,
        spotifyReleaseDate = metadata.releaseDate,
        spotifyIsrc = metadata.isrc
    )

    private fun versionsCompatible(left: String, right: String): Boolean =
        versionTags(left) == versionTags(right)

    private fun versionTags(value: String): Set<String> {
        val normalized = java.text.Normalizer
            .normalize(value.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
        val tags = linkedSetOf<String>()
        val patterns = linkedMapOf(
            "live" to Regex("\\blive\\b"),
            "remix" to Regex("\\bremix\\b"),
            "remaster" to Regex("\\b(remaster|remastered)\\b"),
            "acoustic" to Regex("\\bacoustic\\b"),
            "instrumental" to Regex("\\binstrumental\\b"),
            "karaoke" to Regex("\\bkaraoke\\b"),
            "demo" to Regex("\\bdemo\\b"),
            "radio-edit" to Regex("\\bradio edit\\b"),
            "sped-up" to Regex("\\bsped up\\b"),
            "slowed" to Regex("\\bslowed\\b"),
            "taylors-version" to Regex("\\btaylor s version\\b|\\btaylors version\\b")
        )
        patterns.forEach { (tag, regex) -> if (regex.containsMatchIn(normalized)) tags += tag }
        return tags
    }

    private fun normalizeIsrc(value: String?): String = value.orEmpty()
        .uppercase(Locale.ROOT).filter(Char::isLetterOrDigit)

    private fun textScore(left: String, right: String): Int {
        val a = normalize(left)
        val b = normalize(right)
        if (a.isBlank() || b.isBlank()) return 0
        if (a == b) return 100
        if (a.contains(b) || b.contains(a)) return 82
        val aa = a.split(' ').filter(String::isNotBlank).toSet()
        val bb = b.split(' ').filter(String::isNotBlank).toSet()
        if (aa.isEmpty() || bb.isEmpty()) return 0
        val overlap = aa.intersect(bb).size.toDouble() / maxOf(aa.size, bb.size).toDouble()
        return (overlap * 100.0).toInt()
    }

    private fun normalize(value: String): String = java.text.Normalizer
        .normalize(value.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("\\(.*?\\)|\\[.*?\\]"), " ")
        .replace(Regex("\\b(feat|featuring|ft)\\b.*$"), " ")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")
}
