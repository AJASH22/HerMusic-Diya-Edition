package com.ajash.music.streaming

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SpotifyTrackMatcherTest {
    private fun candidate(
        title: String = "good 4 u",
        artist: String = "Olivia Rodrigo",
        durationMs: Long = 178_000L
    ) = SpotifyTrackMetadata(
        id = "spotify-track-id",
        title = title,
        artistNames = artist,
        artistIds = listOf("spotify-artist-id"),
        albumTitle = "SOUR",
        albumImageUrl = "https://i.scdn.co/image/example",
        releaseDate = "2021-05-21",
        durationMs = durationMs,
        spotifyUrl = "https://open.spotify.com/track/spotify-track-id",
        isrc = "USUG12101234"
    )

    @Test fun exactTitleArtistAndDurationMatch() {
        val match = SpotifyTrackMatcher.bestMatch(
            "good 4 u", "Olivia Rodrigo", 178L, listOf(candidate())
        )
        assertNotNull(match)
        assertEquals("spotify-track-id", match?.id)
    }

    @Test fun differentArtistDoesNotOverwriteMetadata() {
        val match = SpotifyTrackMatcher.bestMatch(
            "good 4 u", "Taylor Swift", 178L, listOf(candidate())
        )
        assertNull(match)
    }

    @Test fun titleAndArtistMatchingToleratesFeaturedArtistSuffix() {
        val match = SpotifyTrackMatcher.bestMatch(
            "good 4 u (feat. Guest)", "Olivia Rodrigo", 178L, listOf(candidate())
        )
        assertNotNull(match)
    }

    @Test fun exactIsrcIsTheStrongestMatchSignal() {
        val expected = candidate(title = "A Different Display Title", artist = "Different Artist")
        val match = SpotifyTrackMatcher.bestMatch(
            "good 4 u", "Olivia Rodrigo", 178L, listOf(expected), expectedIsrc = "USUG12101234"
        )
        assertNotNull(match)
    }

    @Test fun doesNotConfuseOriginalWithTaylorsVersion() {
        val version = candidate(title = "Love Story (Taylor's Version)", artist = "Taylor Swift")
        val match = SpotifyTrackMatcher.bestMatch("Love Story", "Taylor Swift", 235L, listOf(version))
        assertNull(match)
    }

    @Test fun albumMatchAddsConfidenceWithoutOverridingArtistChecks() {
        val match = SpotifyTrackMatcher.bestMatch(
            "good 4 u", "Olivia Rodrigo", 178L, listOf(candidate()), expectedAlbum = "SOUR"
        )
        assertNotNull(match)
    }


    @Test fun rejectsCandidatesWithVeryDifferentDuration() {
        val match = SpotifyTrackMatcher.bestMatch(
            "good 4 u", "Olivia Rodrigo", 178L, listOf(candidate(durationMs = 245_000L))
        )
        assertNull(match)
    }

}
