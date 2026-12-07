package com.ajash.music.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueNavigationTest {
    @Test fun nextMovesForward() {
        assertEquals(2, QueueNavigation.nextIndex(1, 4, 1, false, false, false, false))
    }

    @Test fun previousMovesBackwardEvenWhenShuffleIsOn() {
        assertEquals(1, QueueNavigation.nextIndex(2, 4, -1, true, false, false, false, 3))
    }

    @Test fun stopsAtEndWithoutRepeatAll() {
        assertNull(QueueNavigation.nextIndex(2, 3, 1, false, false, false, false))
    }

    @Test fun repeatAllWrapsAtEndAndBeginning() {
        assertEquals(0, QueueNavigation.nextIndex(2, 3, 1, false, true, false, false))
        assertEquals(2, QueueNavigation.nextIndex(0, 3, -1, false, true, false, false))
    }

    @Test fun repeatOneRepeatsOnlyOnNaturalCompletion() {
        assertEquals(1, QueueNavigation.nextIndex(1, 3, 1, false, false, true, true))
        assertEquals(2, QueueNavigation.nextIndex(1, 3, 1, false, false, true, false))
    }

    @Test fun shuffleDoesNotChooseCurrentTrack() {
        assertEquals(2, QueueNavigation.nextIndex(1, 4, 1, true, false, false, false, 2))
        assertEquals(2, QueueNavigation.nextIndex(1, 4, 1, true, false, false, false, 1))
    }

    @Test fun emptyQueueStops() {
        assertNull(QueueNavigation.nextIndex(0, 0, 1, false, true, false, false))
    }
}
