package com.ajash.music.streaming

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteFlacSourceTest {
    @Test fun acceptsSecureDirectFlacUrl() {
        val track = RemoteFlacSource.createTrack("https://media.example.com/music/song.flac", "Song", "Artist")
        assertTrue(RemoteFlacSource.isRemoteFlacTrack(track))
        assertEquals("Song", track.title)
        assertEquals("https://media.example.com/music/song.flac", track.url)
    }

    @Test fun rejectsPlainHttpAndEmbeddedCredentials() {
        assertFalse(runCatching { RemoteFlacSource.validateHttpsUrl("http://media.example.com/song.flac") }.isSuccess)
        assertFalse(runCatching { RemoteFlacSource.validateHttpsUrl("https://user:pass@media.example.com/song.flac") }.isSuccess)
    }

    @Test fun derivesTitleFromFlacFilename() {
        val track = RemoteFlacSource.createTrack("https://media.example.com/music/Blue%20Sky.flac")
        assertEquals("Blue Sky", track.title)
    }

    @Test fun parsesFlacStreamInfoBitDepthAndSampleRate() {
        val bytes = ByteArray(26)
        bytes[0] = 'f'.code.toByte(); bytes[1] = 'L'.code.toByte()
        bytes[2] = 'a'.code.toByte(); bytes[3] = 'C'.code.toByte()
        bytes[4] = 0 // STREAMINFO block
        bytes[5] = 0; bytes[6] = 0; bytes[7] = 34
        val packed = (96_000L shl 44) or (1L shl 41) or (23L shl 36) or 10_000L
        for (index in 0..7) bytes[18 + index] = (packed ushr (56 - index * 8)).toByte()
        val info = RemoteFlacSource.parseStreamInfoHeader(bytes)
        assertEquals(96_000, info?.sampleRateHz)
        assertEquals(24, info?.bitDepth)
        assertEquals(2, info?.channels)
    }

}
