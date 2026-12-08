package com.ajash.music.streaming

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Native client for Monochrome's documented tracks.monochrome.st catalogue API. */
object MonochromeRepository {
    const val API_BASE_URL = "https://tracks.monochrome.st"
    private const val TRACK_PREFIX = "monochrome:"

    data class VerifiedStream(
        val url: String,
        val contentType: String?,
        val sampleRateHz: Int,
        val bitDepth: Int,
        val channels: Int
    ) {
        val qualityLabel: String
            get() = buildString {
                append("FLAC · ")
                if (bitDepth > 0) append("${bitDepth}-bit") else append("Lossless")
                if (sampleRateHz > 0) {
                    val rate = if (sampleRateHz % 1000 == 0) "${sampleRateHz / 1000}" else
                        String.format(java.util.Locale.US, "%.1f", sampleRateHz / 1000f)
                    append(" / ${rate} kHz")
                }
            }
    }

    fun isTrack(track: OnlineTrack): Boolean = track.videoId.startsWith(TRACK_PREFIX)

    fun search(query: String, limit: Int = 20): List<OnlineTrack> {
        require(query.isNotBlank()) { "Enter a song or artist to search." }
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
        val safeLimit = limit.coerceIn(1, 50)
        val json = requestJson("$API_BASE_URL/search/tracks?q=$encoded&limit=$safeLimit")
        val tracks = json.optJSONArray("tracks") ?: return emptyList()
        return (0 until tracks.length()).mapNotNull { index ->
            val item = tracks.optJSONObject(index) ?: return@mapNotNull null
            if (item.optBoolean("playable", true).not()) return@mapNotNull null
            val id = item.optString("trackId").ifBlank { item.optString("id") }
            if (!id.matches(Regex("[A-Za-z0-9_-]{1,80}"))) return@mapNotNull null
            val title = item.optString("title").trim()
            if (title.isBlank()) return@mapNotNull null
            val artistNames = item.optJSONArray("artistNames")
            val artists = item.optJSONArray("artists")
            val artist = when {
                artistNames != null && artistNames.length() > 0 -> artistNames.optString(0)
                artists != null && artists.length() > 0 -> artists.optJSONObject(0)?.optString("name").orEmpty()
                else -> ""
            }.ifBlank { "Unknown artist" }
            val durationValue = item.optLong("duration", 0L).coerceAtLeast(0L)
            val durationSeconds = if (durationValue > 1000L) durationValue / 1000L else durationValue
            val artwork = item.optString("artwork").ifBlank { item.optString("cover") }
            val album = item.optString("albumTitle").ifBlank { item.optString("releaseTitle") }
            OnlineTrack(
                videoId = TRACK_PREFIX + id,
                title = title,
                uploader = artist,
                url = API_BASE_URL,
                durationSeconds = durationSeconds,
                artworkUrl = artwork.takeIf { it.startsWith("https://") },
                albumTitle = album.takeIf { it.isNotBlank() }
            )
        }
    }

    /** Resolve the documented direct track endpoint and verify actual FLAC STREAMINFO. */
    fun resolveAndInspect(trackKey: String): VerifiedStream {
        require(trackKey.startsWith(TRACK_PREFIX)) { "This is not a Monochrome track." }
        val id = trackKey.removePrefix(TRACK_PREFIX)
        require(id.matches(Regex("[A-Za-z0-9_-]{1,80}"))) { "The Monochrome track ID is invalid." }
        val encodedId = URLEncoder.encode(id, StandardCharsets.UTF_8.name())
        val streamUrl = "$API_BASE_URL/track/$encodedId"
        val connection = (URL(streamUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("Range", "bytes=0-41")
            setRequestProperty("Accept", "audio/flac, application/octet-stream;q=0.9, */*;q=0.5")
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
        }
        try {
            val status = connection.responseCode
            require(status in 200..299) {
                when (status) {
                    401, 403 -> "Monochrome denied this stream request (HTTP $status). Its API may require an approved client or endpoint."
                    404 -> "This Monochrome track is no longer available."
                    else -> "Monochrome stream check failed (HTTP $status)."
                }
            }
            require(connection.url.protocol.equals("https", true)) {
                "Monochrome redirected the stream away from HTTPS."
            }
            val header = ByteArray(42)
            var offset = 0
            connection.inputStream.use { input ->
                while (offset < header.size) {
                    val count = input.read(header, offset, header.size - offset)
                    if (count <= 0) break
                    offset += count
                }
            }
            val streamInfo = RemoteFlacSource.parseStreamInfoHeader(header.copyOf(offset))
                ?: throw IllegalStateException("Monochrome did not return a verifiable FLAC stream. No lossless label was applied.")
            val contentType = connection.contentType?.substringBefore(';')?.trim()?.lowercase()
            return VerifiedStream(
                url = connection.url.toString(),
                contentType = contentType,
                sampleRateHz = streamInfo.sampleRateHz,
                bitDepth = streamInfo.bitDepth,
                channels = streamInfo.channels
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun requestJson(rawUrl: String): JSONObject {
        val connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7_000
            readTimeout = 9_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw IllegalStateException(
                    when (status) {
                        401, 403 -> "Monochrome API denied this request (HTTP $status). The service may only accept approved clients."
                        else -> "Monochrome search failed (HTTP $status)."
                    }
                )
            }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
