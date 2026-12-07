package com.ajash.music.playlists

import com.ajash.music.streaming.OnlineTrack

data class UserPlaylist(
    val id: Long,
    val name: String,
    val albumIds: List<String>,
    val tracks: List<OnlineTrack> = emptyList()
)

/** Pure playlist operations: persistence stays in the UI layer, edits stay testable. */
object PlaylistEdits {
    fun create(name: String, id: Long): UserPlaylist? {
        val normalized = name.trim()
        return normalized.takeIf { it.isNotEmpty() }?.let { UserPlaylist(id, it, emptyList()) }
    }

    fun addAlbum(playlist: UserPlaylist, albumId: String): UserPlaylist {
        if (albumId.isBlank() || albumId in playlist.albumIds) return playlist
        return playlist.copy(albumIds = playlist.albumIds + albumId)
    }

    fun addTrack(playlist: UserPlaylist, track: OnlineTrack): UserPlaylist =
        addTracks(playlist, listOf(track))

    fun addTracks(playlist: UserPlaylist, tracks: List<OnlineTrack>): UserPlaylist {
        if (tracks.isEmpty()) return playlist
        val seen = playlist.tracks.mapTo(mutableSetOf()) { it.videoId }
        val additions = tracks.filter { it.videoId.isNotBlank() && seen.add(it.videoId) }
        return if (additions.isEmpty()) playlist else playlist.copy(tracks = playlist.tracks + additions)
    }

    fun removeTrack(playlist: UserPlaylist, videoId: String): UserPlaylist =
        playlist.copy(tracks = playlist.tracks.filterNot { it.videoId == videoId })

    fun removeAlbum(playlist: UserPlaylist, albumId: String): UserPlaylist =
        playlist.copy(albumIds = playlist.albumIds.filterNot { it == albumId })

    fun rename(playlist: UserPlaylist, newName: String): UserPlaylist? {
        val normalized = newName.trim()
        return normalized.takeIf { it.isNotEmpty() }?.let { playlist.copy(name = it) }
    }
}
