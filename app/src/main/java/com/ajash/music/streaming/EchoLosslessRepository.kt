package com.ajash.music.streaming

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Android client for the self-hosted Echo Lossless Extension HTTP API. */
object EchoLosslessRepository {
    /** Default Cloudflare Worker deployed for this HerMusic build. */
    const val DEFAULT_SERVER_URL = "https://lossless-extension.lpr-hermusic-lossless.workers.dev"

    data class ResolvedStream(
        val url: String,
        val codec: String,
        val format: String,
        val sampleRate: Int,
        val bitDepth: Int
    ) {
        val qualityLabel: String
            get() = buildString {
                append(codec.ifBlank { "FLAC" })
                if (bitDepth > 0 && sampleRate > 0) append(" · ${bitDepth}-bit / ${if (sampleRate % 1000 == 0) sampleRate / 1000 else String.format(java.util.Locale.US, "%.1f", sampleRate / 1000f)} kHz")
                else if (sampleRate > 0) append(" · ${sampleRate} Hz")
                else append(" · Lossless stream")
            }
    }

    fun isTrack(track: OnlineTrack): Boolean = track.videoId.startsWith("echo-lossless:")

    fun search(serverUrl: String, query: String): List<OnlineTrack> {
        val base = validateServerUrl(serverUrl)
        require(query.isNotBlank()) { "Enter a song or artist to search." }
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
        val json = requestJson("$base/search?q=$encoded&quality=LOSSLESS")
        val tracks = json.optJSONArray("tracks") ?: return emptyList()
        return (0 until tracks.length()).mapNotNull { index ->
            val item = tracks.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val title = item.optString("title").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val artist = item.optString("artist").ifBlank { "Unknown artist" }
            OnlineTrack(
                videoId = "echo-lossless:$id",
                title = title,
                uploader = artist,
                url = base,
                durationSeconds = item.optLong("duration", 0L).coerceAtLeast(0L),
                artworkUrl = item.optString("artworkURL").takeIf { it.startsWith("https://") },
                albumTitle = item.optString("album").takeIf { it.isNotBlank() }
            )
        }
    }

    fun resolve(serverUrl: String, trackKey: String): ResolvedStream {
        val base = validateServerUrl(serverUrl)
        require(isEchoId(trackKey)) { "This is not a lossless catalogue track." }
        val id = trackKey.removePrefix("echo-lossless:")
        val encoded = URLEncoder.encode(id, StandardCharsets.UTF_8.name())
        val json = requestJson("$base/stream/$encoded?quality=LOSSLESS")
        val streamUrl = json.optString("url")
        val streamUri = runCatching { java.net.URI(streamUrl) }.getOrNull()
        require(streamUri?.scheme.equals("https", ignoreCase = true) && !streamUri?.host.isNullOrBlank()) {
            "The lossless provider did not return a secure HTTPS stream."
        }
        val format = json.optString("format", json.optString("container")).lowercase()
        val codec = json.optString("codec", format).uppercase()
        require(!json.optBoolean("encrypted", false)) { "The returned stream is encrypted and cannot be played by HerMusic." }
        require(json.optString("manifest", "none").equals("none", true)) {
            "This provider returned a segmented stream; direct FLAC playback is not available for this result."
        }
        require(format.contains("flac") || codec.contains("flac")) {
            "The lossless server returned ${format.ifBlank { codec.ifBlank { "an unknown format" } }} instead of FLAC."
        }
        return ResolvedStream(
            url = streamUrl,
            codec = codec.ifBlank { "FLAC" },
            format = format,
            sampleRate = json.optInt("sampleRate", 0),
            bitDepth = json.optInt("bitDepth", 0)
        )
    }

    private fun isEchoId(trackKey: String): Boolean = trackKey.startsWith("echo-lossless:") &&
        trackKey.removePrefix("echo-lossless:").matches(Regex("qobuz_[A-Za-z0-9_-]{10,120}"))

    private fun validateServerUrl(raw: String): String {
        val value = raw.trim().trimEnd('/')
        require(value.isNotBlank()) { "Add your deployed lossless server URL in Settings." }
        val uri = runCatching { java.net.URI(value) }.getOrElse { throw IllegalArgumentException("Enter a valid lossless server URL.") }
        require(uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() && uri.userInfo.isNullOrBlank()) {
            "Use the HTTPS URL printed by your Cloudflare or Vercel deployment."
        }
        require((uri.path.isNullOrBlank() || uri.path == "/") && uri.query == null && uri.fragment == null) {
            "Enter only the server's base URL; do not add /search, /stream, a query, or a fragment."
        }
        return value
    }

    private fun requestJson(rawUrl: String): JSONObject {
        val connection = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7_000
            readTimeout = 9_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "HerMusic/1.0 Android")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val message = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
                throw IllegalStateException(message.ifBlank { "Lossless server request failed (HTTP $status)." })
            }
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
