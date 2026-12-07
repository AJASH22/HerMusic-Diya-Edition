package com.ajash.music.streaming

/** Strict, deterministic metadata matching used before a Home recommendation auto-plays. */
object TrackMatchScorer {
    fun score(
        expectedTitle: String,
        expectedArtist: String,
        candidateTitle: String,
        candidateArtist: String
    ): Int? {
        val wantedTitle = normalize(expectedTitle)
        val foundTitle = normalize(candidateTitle)
        val wantedArtist = normalize(expectedArtist)
        val foundArtist = normalize(candidateArtist)
        if (wantedTitle.isBlank() || foundTitle.isBlank()) return null

        val titleScore = when {
            foundTitle == wantedTitle -> 100
            foundTitle.contains(wantedTitle) || wantedTitle.contains(foundTitle) -> 75
            else -> {
                val wantedWords = wantedTitle.split(' ').filter { it.length > 1 }.toSet()
                val foundWords = foundTitle.split(' ').toSet()
                val overlap = wantedWords.intersect(foundWords).size
                if (wantedWords.isNotEmpty() && overlap.toFloat() / wantedWords.size >= 0.75f) 55 else 0
            }
        }
        if (titleScore < 55) return null

        val artistKnown = wantedArtist.isNotBlank() && !isPlaceholder(candidateArtist)
        val artistMatches = !artistKnown || foundArtist == wantedArtist ||
            foundArtist.contains(wantedArtist) || wantedArtist.contains(foundArtist)
        if (!artistMatches) return null

        val artistScore = when {
            !artistKnown -> -5
            foundArtist == wantedArtist -> 30
            else -> 20
        }
        return titleScore + artistScore
    }

    private fun isPlaceholder(value: String): Boolean = value.isBlank() ||
        value.equals("unknown artist", true) || value.equals("artist unavailable", true) ||
        value.equals("youtube music", true)

    private fun normalize(value: String): String = value.lowercase()
        .replace(Regex("[^a-z0-9]+"), " ").trim()
}
