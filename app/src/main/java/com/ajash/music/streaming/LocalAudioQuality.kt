package com.ajash.music.streaming

/**
 * Describes the source format of imported on-device audio.
 *
 * Only FLAC is positively labelled lossless from its file extension. WAV/AIFF containers
 * can hold more than one encoding, and M4A can contain either AAC or ALAC, so those formats
 * are deliberately not advertised as lossless without inspecting their actual codec.
 */
object LocalAudioQuality {
    fun labelFor(uriOrPath: String): String {
        val cleanPath = uriOrPath.substringBefore('?').substringBefore('#')
        val fileName = cleanPath.substringAfterLast('/')
        val extension = fileName.substringAfterLast('.', missingDelimiterValue = "")
            .lowercase()
        return when (extension) {
            "flac" -> "FLAC · Lossless"
            "wav", "wave" -> "WAV · encoding-dependent"
            "aif", "aiff" -> "AIFF · encoding-dependent"
            "m4a", "mp4" -> "M4A · codec-dependent"
            else -> "On-device audio · $extension".trimEnd(' ', '.')
        }
    }

    fun isConfirmedLossless(uriOrPath: String): Boolean =
        labelFor(uriOrPath) == "FLAC · Lossless"
}
