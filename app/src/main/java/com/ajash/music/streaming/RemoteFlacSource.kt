package com.ajash.music.streaming

import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Direct online FLAC playback for files hosted by the user or a provider they are
 * authorized to access. This deliberately does not scrape, decrypt, or bypass a
 * streaming service. The URL is handed to Media3 as an ordinary HTTPS media item.
 */
object RemoteFlacSource {
    data class FlacStreamInfo(
        val sampleRateHz: Int,
        val bitDepth: Int,
        val channels: Int,
        val totalSamples: Long
    )

    data class Inspection(
        val contentType: String?,
        val contentLength: Long?,
        val streamInfo: FlacStreamInfo?,
        val qualityLabel: String
    )

    fun createTrack(rawUrl: String, title: String = "", artist: String = ""): OnlineTrack {
        val safeUrl = validateHttpsUrl(rawUrl)
        val uri = URI(safeUrl)
        val fileName = uri.path.substringAfterLast('/').takeIf { it.isNotBlank() }
            ?.let { runCatching { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }.getOrDefault(it) }
            .orEmpty()
        val resolvedTitle = title.trim().ifBlank {
            fileName.removeSuffix(".flac").removeSuffix(".FLAC").ifBlank { "Online FLAC track" }
        }
        val id = MessageDigest.getInstance("SHA-256")
            .digest(safeUrl.toByteArray(StandardCharsets.UTF_8))
            .take(12).joinToString("") { "%02x".format(it) }
        return OnlineTrack(
            videoId = "remote-flac:$id",
            title = resolvedTitle,
            uploader = artist.trim().ifBlank { "Online FLAC" },
            url = safeUrl,
            durationSeconds = 0L,
            artworkUrl = null
        )
    }

    /**
     * Performs a small HEAD check before playback. A .flac path or FLAC MIME type is
     * required; a generic URL is never automatically labelled lossless. Some hosts
     * do not implement HEAD, so a .flac URL may still be used without metadata.
     */
    fun inspect(rawUrl: String): Inspection {
        val safeUrl = validateHttpsUrl(rawUrl)
        val pathLooksFlac = URI(safeUrl).path.endsWith(".flac", ignoreCase = true)
        val connection = (URL(safeUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
            setRequestProperty("Accept", "audio/flac, audio/*;q=0.8, */*;q=0.5")
        }
        return try {
            val status = connection.responseCode
            val contentType = connection.contentType?.substringBefore(';')?.trim()?.lowercase()
            val isFlacMime = contentType in setOf("audio/flac", "audio/x-flac", "application/flac")
            val isGenericBinary = contentType == null || contentType == "application/octet-stream"
            require(connection.url.protocol.equals("https", ignoreCase = true)) {
                "The FLAC host redirected away from HTTPS. Use a secure HTTPS media URL."
            }
            require(status in 200..399 || (pathLooksFlac && status in setOf(401, 403, 405, 501))) {
                "The FLAC URL could not be checked (HTTP $status). Check the link or its access permissions."
            }
            require(isFlacMime || (pathLooksFlac && isGenericBinary) || (pathLooksFlac && status in setOf(401, 403, 405, 501))) {
                "The server did not identify this URL as a FLAC file. Use a direct .flac URL or a host that returns an audio/flac content type."
            }
            val length = connection.getHeaderFieldLong("Content-Length", -1L).takeIf { it > 0L }
            val streamInfo = readStreamInfo(safeUrl)
            val quality = streamInfo?.let {
                "FLAC · ${it.bitDepth}-bit / ${formatSampleRate(it.sampleRateHz)}"
            } ?: if (isFlacMime) "FLAC · server MIME confirmed" else "FLAC · file URL declared"
            Inspection(
                contentType = contentType,
                contentLength = length,
                streamInfo = streamInfo,
                qualityLabel = quality
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun readStreamInfo(url: String): FlacStreamInfo? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
            setRequestProperty("Range", "bytes=0-41")
            setRequestProperty("User-Agent", "HerMusic/1.0 (Android)")
        }
        try {
            if (connection.responseCode !in 200..299 || !connection.url.protocol.equals("https", true)) return null
            val buffer = ByteArray(42)
            var offset = 0
            connection.inputStream.use { input ->
                while (offset < buffer.size) {
                    val count = input.read(buffer, offset, buffer.size - offset)
                    if (count <= 0) break
                    offset += count
                }
            }
            parseStreamInfoHeader(buffer.copyOf(offset))
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    /** Parses the FLAC marker and STREAMINFO fields without downloading the audio body. */
    internal fun parseStreamInfoHeader(bytes: ByteArray): FlacStreamInfo? {
        if (bytes.size < 26) return null
        if (bytes[0] != 'f'.code.toByte() || bytes[1] != 'L'.code.toByte() ||
            bytes[2] != 'a'.code.toByte() || bytes[3] != 'C'.code.toByte()) return null
        val blockType = bytes[4].toInt() and 0x7f
        val blockLength = ((bytes[5].toInt() and 0xff) shl 16) or
            ((bytes[6].toInt() and 0xff) shl 8) or (bytes[7].toInt() and 0xff)
        if (blockType != 0 || blockLength < 34) return null
        var packed = 0L
        for (index in 18..25) packed = (packed shl 8) or (bytes[index].toLong() and 0xffL)
        val sampleRate = (packed ushr 44).toInt()
        val channels = (((packed ushr 41) and 0x7L).toInt()) + 1
        val bitDepth = (((packed ushr 36) and 0x1fL).toInt()) + 1
        val totalSamples = packed and ((1L shl 36) - 1L)
        if (sampleRate !in 1..655_350 || bitDepth !in 4..32 || channels !in 1..8) return null
        return FlacStreamInfo(sampleRate, bitDepth, channels, totalSamples)
    }

    private fun formatSampleRate(sampleRateHz: Int): String = if (sampleRateHz % 1000 == 0) {
        "${sampleRateHz / 1000} kHz"
    } else {
        String.format(java.util.Locale.US, "%.1f kHz", sampleRateHz / 1000f)
    }

    fun validateHttpsUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        require(trimmed.isNotBlank()) { "Enter a direct FLAC URL." }
        val uri = runCatching { URI(trimmed) }.getOrElse {
            throw IllegalArgumentException("Enter a valid HTTPS URL.")
        }
        require(uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
            "For online FLAC, use a secure HTTPS URL."
        }
        require(uri.userInfo.isNullOrBlank()) { "URLs containing embedded usernames or passwords are not supported." }
        require(uri.fragment.isNullOrBlank()) { "Remove the #fragment from the media URL." }
        return uri.toASCIIString()
    }

    fun isRemoteFlacTrack(track: OnlineTrack): Boolean = track.videoId.startsWith("remote-flac:")
}
