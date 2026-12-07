package com.ajash.music.playback

/** Pure queue-navigation rules kept separate so they can be unit tested. */
object QueueNavigation {
    /**
     * Returns the next queue index, or null when the queue should stop.
     * Shuffle is applied only to forward navigation. A manual skip ignores repeat-one;
     * repeat-one applies only after natural track completion.
     */
    fun nextIndex(
        currentIndex: Int,
        queueSize: Int,
        direction: Int,
        shuffle: Boolean,
        repeatAll: Boolean,
        repeatOne: Boolean,
        naturalCompletion: Boolean,
        shuffledIndex: Int? = null
    ): Int? {
        if (queueSize <= 0) return null
        val current = currentIndex.coerceIn(0, queueSize - 1)
        val step = if (direction < 0) -1 else 1

        if (naturalCompletion && repeatOne) return current

        val candidate = if (step > 0 && shuffle && queueSize > 1 &&
            shuffledIndex != null && shuffledIndex in 0 until queueSize && shuffledIndex != current
        ) {
            shuffledIndex
        } else {
            current + step
        }

        if (candidate in 0 until queueSize) return candidate
        if (!repeatAll) return null
        return if (step > 0) 0 else queueSize - 1
    }
}
