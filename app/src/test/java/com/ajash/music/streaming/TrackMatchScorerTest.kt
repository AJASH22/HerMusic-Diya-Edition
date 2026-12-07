package com.ajash.music.streaming

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackMatchScorerTest {
    @Test fun exactTitleAndArtistWins() {
        assertEquals(130, TrackMatchScorer.score("Cruel Summer", "Taylor Swift", "Cruel Summer", "Taylor Swift"))
    }

    @Test fun rejectsSameTitleFromDifferentArtist() {
        assertNull(TrackMatchScorer.score("drivers license", "Olivia Rodrigo", "drivers license", "Another Artist"))
    }

    @Test fun permitsMissingArtistButScoresItLower() {
        assertEquals(95, TrackMatchScorer.score("Espresso", "Sabrina Carpenter", "Espresso", "Artist unavailable"))
    }

    @Test fun rejectsUnrelatedTitle() {
        assertNull(TrackMatchScorer.score("vampire", "Olivia Rodrigo", "bad idea right?", "Olivia Rodrigo"))
    }

    @Test fun normalizesPunctuation() {
        assertEquals(130, TrackMatchScorer.score("I Love You, I'm Sorry", "Gracie Abrams", "I Love You I'm Sorry", "Gracie Abrams"))
    }
}
