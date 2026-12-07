package com.ajash.music.playlists

import com.ajash.music.streaming.OnlineTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistEditsTest {
    private fun track(id: String, title: String = id) = OnlineTrack(
        videoId = id, title = title, uploader = "Taylor Swift",
        url = "https://music.youtube.com/watch?v=$id", durationSeconds = 180,
        artworkUrl = null
    )

    @Test fun createsTrimmedPlaylistAndRejectsBlankName() {
        assertEquals("Road trip", PlaylistEdits.create("  Road trip  ", 1L)?.name)
        assertNull(PlaylistEdits.create("   ", 2L))
    }

    @Test fun addsAlbumsOnlyOnce() {
        val initial = UserPlaylist(1L, "Swift", emptyList())
        val withAlbum = PlaylistEdits.addAlbum(initial, "1989")
        assertEquals(listOf("1989"), withAlbum.albumIds)
        assertEquals(withAlbum, PlaylistEdits.addAlbum(withAlbum, "1989"))
    }

    @Test fun addsTracksAndDeduplicatesByVideoId() {
        val initial = UserPlaylist(1L, "Swift", emptyList(), listOf(track("a")))
        val updated = PlaylistEdits.addTracks(initial, listOf(track("a", "Duplicate"), track("b")))
        assertEquals(listOf("a", "b"), updated.tracks.map { it.videoId })
        assertEquals("a", updated.tracks.first().title)
    }

    @Test fun removesTracksAndAlbums() {
        val initial = UserPlaylist(1L, "Swift", listOf("1989"), listOf(track("a"), track("b")))
        val updated = PlaylistEdits.removeTrack(PlaylistEdits.removeAlbum(initial, "1989"), "a")
        assertEquals(emptyList<String>(), updated.albumIds)
        assertEquals(listOf("b"), updated.tracks.map { it.videoId })
    }

    @Test fun renameRejectsBlankAndTrimsInput() {
        val initial = UserPlaylist(1L, "Old", emptyList())
        assertEquals("New name", PlaylistEdits.rename(initial, " New name ")?.name)
        assertNull(PlaylistEdits.rename(initial, "  "))
        assertNotNull(PlaylistEdits.rename(initial, "Still valid"))
    }
}
