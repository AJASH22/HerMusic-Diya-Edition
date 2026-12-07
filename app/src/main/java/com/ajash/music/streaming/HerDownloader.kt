package com.ajash.music.streaming

import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import java.net.HttpURLConnection
import java.net.URL

/**
 * Small HttpURLConnection-backed downloader used by NewPipeExtractor.
 * It performs ordinary HTTP requests and does not bypass DRM or account restrictions.
 */
internal class HerDownloader : Downloader() {
    override fun execute(request: Request): Response {
        val connection = (URL(request.url()).openConnection() as HttpURLConnection).apply {
            requestMethod = request.httpMethod()
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept-Language", "en-US,en;q=0.9")
        }

        request.headers()?.forEach { (name, values) ->
            values.forEach { value -> connection.addRequestProperty(name, value) }
        }

        val body = request.dataToSend()
        if (body != null) {
            connection.doOutput = true
            connection.outputStream.use { it.write(body) }
        }

        return try {
            val status = connection.responseCode
            val responseStream = if (status in 200..399) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val responseBody = responseStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            val responseHeaders = connection.headerFields
                .filterKeys { it != null }
                .mapKeys { it.key!! }
                .mapValues { it.value ?: emptyList() }

            Response(
                status,
                connection.responseMessage ?: "",
                responseHeaders,
                responseBody,
                connection.url.toString()
            )
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36"
    }
}
