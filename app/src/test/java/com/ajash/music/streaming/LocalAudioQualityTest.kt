package com.ajash.music.streaming

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAudioQualityTest {
    @Test
    fun flacIsExplicitlyLabelledLossless() {
        assertEquals("FLAC · Lossless", LocalAudioQuality.labelFor("file:///music/song.flac"))
        assertTrue(LocalAudioQuality.isConfirmedLossless("file:///music/song.flac"))
    }

    @Test
    fun ambiguousContainersAreNotMislabelledLossless() {
        assertEquals("WAV · encoding-dependent", LocalAudioQuality.labelFor("file:///music/song.wav"))
        assertEquals("M4A · codec-dependent", LocalAudioQuality.labelFor("content://provider/music/song.m4a"))
        assertFalse(LocalAudioQuality.isConfirmedLossless("file:///music/song.wav"))
        assertFalse(LocalAudioQuality.isConfirmedLossless("file:///music/song.m4a"))
    }
}
