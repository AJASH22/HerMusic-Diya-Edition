package com.ajash.music.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import android.content.Context
import android.content.Intent
import android.media.audiofx.Equalizer
import android.media.audiofx.BassBoost
import android.media.audiofx.Virtualizer
import android.media.MediaMetadataRetriever
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import android.content.SharedPreferences
import android.content.ComponentName
import android.net.Uri
import android.provider.OpenableColumns
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.ajash.music.playback.MusicPlaybackService
import com.ajash.music.playback.QueueNavigation
import com.ajash.music.playlists.PlaylistEdits
import com.ajash.music.playlists.UserPlaylist
import com.ajash.music.streaming.OnlineTrack
import com.ajash.music.streaming.LocalAudioQuality
import com.ajash.music.streaming.RemoteFlacSource
import com.ajash.music.streaming.EchoLosslessRepository
import com.ajash.music.streaming.MonochromeRepository
import com.ajash.music.streaming.ArtistTrackPick
import com.ajash.music.streaming.SpotifyRankedTrack
import com.ajash.music.streaming.SpotifyMetadataRepository
import com.ajash.music.streaming.SpotifyArtistMetadata
import com.ajash.music.streaming.YouTubeStreamingRepository
import com.ajash.music.streaming.TrackLyrics
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajash.music.R
import org.json.JSONArray
import org.json.JSONObject

private enum class HerWorld { SWIFTIE, SCARLET }
private enum class HerPage { HOME, SEARCH, ALBUM, LIBRARY, PLAYER, LYRICS, PLAYLISTS, REMINDERS, SETTINGS }
private enum class AppearanceMode { LIGHT, WARM, DARK, AMOLED, CUSTOM }

private data class HerPalette(
    val background: Color,
    val surface: Color,
    val card: Color,
    val elevated: Color,
    val accent: Color,
    val accentSoft: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val gradient: List<Color>
)

private val classicPalette = HerPalette(
    background = Color(0xFF101010),
    surface = Color(0xFF181818),
    card = Color(0xFF202020),
    elevated = Color(0xFF292929),
    accent = Color(0xFFFFB6CF),
    accentSoft = Color(0xFFE89AB8),
    ink = Color(0xFFF4F1EA),
    muted = Color(0xFFA6A29A),
    line = Color(0xFF34322E),
    gradient = listOf(Color(0xFF393039), Color(0xFF242124), Color(0xFF171717))
)

private val lightPalette = HerPalette(
    background = Color(0xFFFFF8FA),
    surface = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    elevated = Color(0xFFF4EAF0),
    accent = Color(0xFFE88EAF),
    accentSoft = Color(0xFFD9789D),
    ink = Color(0xFF29232A),
    muted = Color(0xFF827781),
    line = Color(0xFFE8DDE3),
    gradient = listOf(Color(0xFFF3DCE6), Color(0xFFF8EEF2), Color(0xFFFFFFFF))
)

private val warmPalette = HerPalette(
    background = Color(0xFFFFF7ED),
    surface = Color(0xFFFFFBF5),
    card = Color(0xFFFFFDF8),
    elevated = Color(0xFFF3E7D8),
    accent = Color(0xFFB87568),
    accentSoft = Color(0xFFD49A83),
    ink = Color(0xFF49382F),
    muted = Color(0xFF927B6D),
    line = Color(0xFFE8D7C5),
    gradient = listOf(Color(0xFFF3DFCC), Color(0xFFFFF2E4), Color(0xFFFFFBF5))
)

private val amoledPalette = HerPalette(
    background = Color(0xFF000000),
    surface = Color(0xFF050505),
    card = Color(0xFF101010),
    elevated = Color(0xFF191919),
    accent = Color(0xFFFFB6CF),
    accentSoft = Color(0xFFE89AB8),
    ink = Color(0xFFF7F3F5),
    muted = Color(0xFFA7A0A5),
    line = Color(0xFF292529),
    gradient = listOf(Color(0xFF211820), Color(0xFF0D0B0D), Color(0xFF000000))
)

private data class MusicAlbum(
    val id: String,
    val title: String,
    val artwork: Int,
    val year: String,
    val releaseInfo: String,
    val isLive: Boolean = false
)

private val studioAlbums = listOf(
    MusicAlbum("debut", "Taylor Swift", R.drawable.album_debut, "2006", "October 24, 2006"),
    MusicAlbum("fearless", "Fearless", R.drawable.album_fearless, "2008", "November 11, 2008 · Taylor's Version: April 9, 2021"),
    MusicAlbum("speak_now", "Speak Now", R.drawable.album_speak_now, "2010", "October 25, 2010 · Taylor's Version: July 7, 2023"),
    MusicAlbum("red", "Red", R.drawable.album_red, "2012", "October 22, 2012 · Taylor's Version: November 12, 2021"),
    MusicAlbum("1989", "1989", R.drawable.album_1989, "2014", "October 27, 2014 · Taylor's Version: October 27, 2023"),
    MusicAlbum("reputation", "reputation", R.drawable.album_reputation, "2017", "November 10, 2017"),
    MusicAlbum("lover", "Lover", R.drawable.album_lover, "2019", "August 23, 2019"),
    MusicAlbum("folklore", "folklore", R.drawable.album_folklore, "2020", "July 24, 2020"),
    MusicAlbum("evermore", "evermore", R.drawable.album_evermore, "2020", "December 11, 2020"),
    MusicAlbum("midnights", "Midnights", R.drawable.album_midnights, "2022", "October 21, 2022"),
    MusicAlbum("ttpd", "The Tortured Poets Department", R.drawable.album_ttpd, "2024", "April 19, 2024"),
    MusicAlbum("showgirl", "The Life of a Showgirl", R.drawable.album_life_of_a_showgirl, "2025", "October 3, 2025")
)

private val liveAlbums = listOf(
    MusicAlbum("speak_now_live", "Speak Now World Tour – Live", R.drawable.album_speak_now, "2011", "2011 · Official live album", true),
    MusicAlbum("clear_channel_live", "Live from Clear Channel Stripped 2008", R.drawable.album_debut, "2020", "Released 2020 · Stripped performance from 2008", true),
    MusicAlbum("long_pond_live", "folklore: The Long Pond Studio Sessions", R.drawable.album_folklore, "2020", "2020 · From the Disney+ special", true),
    MusicAlbum("lover_paris_live", "Lover (Live from Paris)", R.drawable.album_lover, "2023", "2023 · Live from Paris", true)
)

private val allAlbums = studioAlbums + liveAlbums

private const val PREFS_NAME = "hermusic_refined_settings"
private const val KEY_THEME = "theme"
private const val KEY_ACCENTS = "show_accents"
private const val KEY_COMPACT = "compact_grid"
private const val KEY_PLAYLISTS = "playlists"
private const val KEY_RECENTLY_PLAYED = "recently_played_tracks"
private const val KEY_APPEARANCE = "appearance_mode"
private const val KEY_CUSTOM_ACCENT = "custom_accent"
private const val KEY_AUTOPLAY_NEXT = "autoplay_next"
private const val KEY_REMEMBER_HISTORY = "remember_history"
private const val KEY_LOCAL_TRACKS = "local_audio_tracks"
private const val KEY_PROFILE_NAME = "profile_name"
private const val KEY_MONOCHROME_ENABLED = "monochrome_source_enabled"
private const val KEY_YOUTUBE_ENABLED = "youtube_music_source_enabled"
private const val KEY_ECHO_ENABLED = "echo_source_enabled"

private const val KEY_LIKED_TRACKS = "liked_tracks_metadata"

private fun trackToJson(track: OnlineTrack): JSONObject = JSONObject()
    .put("videoId", track.videoId)
    .put("title", track.title)
    .put("uploader", track.uploader)
    .put("url", track.url)
    .put("durationSeconds", track.durationSeconds)
    .put("artworkUrl", track.artworkUrl ?: "")
    .put("albumTitle", track.albumTitle ?: "")
    .put("spotifyId", track.spotifyId ?: "")
    .put("spotifyUrl", track.spotifyUrl ?: "")
    .put("spotifyArtworkUrl", track.spotifyArtworkUrl ?: "")
    .put("spotifyReleaseDate", track.spotifyReleaseDate ?: "")
    .put("spotifyIsrc", track.spotifyIsrc ?: "")

private fun jsonToTrack(item: JSONObject): OnlineTrack? {
    val videoId = item.optString("videoId").takeIf { it.isNotBlank() } ?: return null
    return OnlineTrack(
        videoId = videoId,
        title = item.optString("title", "Unknown track"),
        uploader = item.optString("uploader", "Artist unavailable"),
        url = item.optString("url", "https://music.youtube.com/watch?v=$videoId"),
        durationSeconds = item.optLong("durationSeconds", 0L),
        artworkUrl = item.optString("artworkUrl").takeIf { it.isNotBlank() },
        albumTitle = item.optString("albumTitle").takeIf { it.isNotBlank() },
        spotifyId = item.optString("spotifyId").takeIf { it.isNotBlank() },
        spotifyUrl = item.optString("spotifyUrl").takeIf { it.isNotBlank() },
        spotifyArtworkUrl = item.optString("spotifyArtworkUrl").takeIf { it.isNotBlank() },
        spotifyReleaseDate = item.optString("spotifyReleaseDate").takeIf { it.isNotBlank() },
        spotifyIsrc = item.optString("spotifyIsrc").takeIf { it.isNotBlank() }
    )
}

private fun readLikedTracks(prefs: SharedPreferences): List<OnlineTrack> = runCatching {
    val array = JSONArray(prefs.getString(KEY_LIKED_TRACKS, "[]") ?: "[]")
    (0 until array.length()).mapNotNull { jsonToTrack(array.optJSONObject(it) ?: return@mapNotNull null) }
}.getOrDefault(emptyList())

private fun saveLikedTrack(prefs: SharedPreferences, track: OnlineTrack, liked: Boolean) {
    val tracks = readLikedTracks(prefs).filterNot { it.videoId == track.videoId }.toMutableList()
    if (liked) tracks.add(0, track)
    val array = JSONArray()
    tracks.forEach { array.put(trackToJson(it)) }
    val ids = prefs.getStringSet("liked_track_ids", emptySet()).orEmpty().toMutableSet()
    if (liked) ids.add(track.videoId) else ids.remove(track.videoId)
    prefs.edit().putString(KEY_LIKED_TRACKS, array.toString()).putStringSet("liked_track_ids", ids).apply()
}

private fun readPlaylists(prefs: SharedPreferences): List<UserPlaylist> {
    return try {
        val array = JSONArray(prefs.getString(KEY_PLAYLISTS, "[]") ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val ids = item.optJSONArray("albumIds") ?: JSONArray()
            val trackArray = item.optJSONArray("tracks") ?: JSONArray()
            val tracks = (0 until trackArray.length()).mapNotNull { trackIndex ->
                val track = trackArray.optJSONObject(trackIndex) ?: return@mapNotNull null
                val videoId = track.optString("videoId").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                OnlineTrack(
                    videoId = videoId,
                    title = track.optString("title", "Unknown track"),
                    uploader = track.optString("uploader", "Artist unavailable").takeUnless { it.isBlank() || it.equals("Unknown artist", true) } ?: "Artist unavailable",
                    url = track.optString("url", "https://music.youtube.com/watch?v=$videoId"),
                    durationSeconds = track.optLong("durationSeconds", 0L),
                    artworkUrl = track.optString("artworkUrl").takeIf { it.isNotBlank() },
                    albumTitle = track.optString("albumTitle").takeIf { it.isNotBlank() },
                    spotifyId = track.optString("spotifyId").takeIf { it.isNotBlank() },
                    spotifyUrl = track.optString("spotifyUrl").takeIf { it.isNotBlank() },
                    spotifyArtworkUrl = track.optString("spotifyArtworkUrl").takeIf { it.isNotBlank() },
                    spotifyReleaseDate = track.optString("spotifyReleaseDate").takeIf { it.isNotBlank() },
                    spotifyIsrc = track.optString("spotifyIsrc").takeIf { it.isNotBlank() }
                )
            }
            UserPlaylist(
                id = item.optLong("id", index.toLong()),
                name = item.optString("name", "My playlist"),
                albumIds = (0 until ids.length()).mapNotNull { ids.optString(it, null) },
                tracks = tracks
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}


private fun readRecentlyPlayed(prefs: SharedPreferences): List<OnlineTrack> {
    return runCatching {
        val array = JSONArray(prefs.getString(KEY_RECENTLY_PLAYED, "[]") ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val videoId = item.optString("videoId").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            OnlineTrack(
                videoId = videoId,
                title = item.optString("title", "Unknown track"),
                uploader = item.optString("uploader", "Artist unavailable").takeUnless { it.isBlank() || it.equals("Unknown artist", true) } ?: "Artist unavailable",
                url = item.optString("url", "https://music.youtube.com/watch?v=$videoId"),
                durationSeconds = item.optLong("durationSeconds", 0L),
                artworkUrl = item.optString("artworkUrl").takeIf { it.isNotBlank() },
                albumTitle = item.optString("albumTitle").takeIf { it.isNotBlank() },
                spotifyId = item.optString("spotifyId").takeIf { it.isNotBlank() },
                spotifyUrl = item.optString("spotifyUrl").takeIf { it.isNotBlank() },
                spotifyArtworkUrl = item.optString("spotifyArtworkUrl").takeIf { it.isNotBlank() },
                spotifyReleaseDate = item.optString("spotifyReleaseDate").takeIf { it.isNotBlank() },
                spotifyIsrc = item.optString("spotifyIsrc").takeIf { it.isNotBlank() }
            )
        }
    }.getOrDefault(emptyList())
}

private fun writeRecentlyPlayed(prefs: SharedPreferences, tracks: List<OnlineTrack>) {
    val array = JSONArray()
    tracks.take(20).forEach { track ->
        array.put(JSONObject()
            .put("videoId", track.videoId)
            .put("title", track.title)
            .put("uploader", track.uploader)
            .put("url", track.url)
            .put("durationSeconds", track.durationSeconds)
            .put("artworkUrl", track.artworkUrl ?: "")
                .put("albumTitle", track.albumTitle ?: "")
                .put("spotifyId", track.spotifyId ?: "")
                .put("spotifyUrl", track.spotifyUrl ?: "")
                .put("spotifyArtworkUrl", track.spotifyArtworkUrl ?: "")
                .put("spotifyReleaseDate", track.spotifyReleaseDate ?: "")
                .put("spotifyIsrc", track.spotifyIsrc ?: ""))
    }
    prefs.edit().putString(KEY_RECENTLY_PLAYED, array.toString()).apply()
}

private fun readLocalTracks(prefs: SharedPreferences): List<OnlineTrack> = runCatching {
    val array = JSONArray(prefs.getString(KEY_LOCAL_TRACKS, "[]") ?: "[]")
    (0 until array.length()).mapNotNull { index ->
        val item = array.optJSONObject(index) ?: return@mapNotNull null
        val uri = item.optString("url").takeIf { it.startsWith("content://") || it.startsWith("file://") }
            ?: return@mapNotNull null
        OnlineTrack(
            videoId = item.optString("videoId").ifBlank { "local:$uri" },
            title = item.optString("title").ifBlank { "Local audio" },
            uploader = item.optString("uploader").ifBlank { "On this device" },
            url = uri,
            durationSeconds = item.optLong("durationSeconds", 0L),
            artworkUrl = item.optString("artworkUrl").takeIf { it.isNotBlank() },
            albumTitle = item.optString("albumTitle").takeIf { it.isNotBlank() }
        )
    }
}.getOrDefault(emptyList())

private fun writeLocalTracks(prefs: SharedPreferences, tracks: List<OnlineTrack>) {
    val array = JSONArray()
    tracks.forEach { track ->
        array.put(JSONObject()
            .put("videoId", track.videoId)
            .put("title", track.title)
            .put("uploader", track.uploader)
            .put("url", track.url)
            .put("durationSeconds", track.durationSeconds)
            .put("artworkUrl", track.artworkUrl ?: "")
            .put("albumTitle", track.albumTitle ?: ""))
    }
    prefs.edit().putString(KEY_LOCAL_TRACKS, array.toString()).apply()
}

private fun readLocalAudioTrack(context: Context, sourceUri: Uri): OnlineTrack? {
    var audioFile: File? = null
    val retriever = MediaMetadataRetriever()
    return try {
        val displayName = context.contentResolver.query(
            sourceUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }.orEmpty().ifBlank { sourceUri.lastPathSegment ?: "local-audio" }
        val safeName = displayName.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(80)
        val extension = safeName.substringAfterLast('.', "audio").takeIf { it.length in 2..6 } ?: "audio"
        val directory = File(context.filesDir, "offline-audio").apply { mkdirs() }
        val stableId = Integer.toHexString(sourceUri.toString().hashCode())
        val destination = File(directory, "$stableId.$extension")
        audioFile = destination
        val sourceStream = context.contentResolver.openInputStream(sourceUri)
            ?: throw IllegalStateException("The selected audio file could not be opened.")
        sourceStream.use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
        // Tag extraction is best-effort: some Android builds cannot read FLAC tags
        // even though Media3's bundled FLAC decoder can play the audio itself.
        val hasReadableMetadata = runCatching {
            retriever.setDataSource(destination.absolutePath)
            true
        }.getOrDefault(false)
        fun readTag(key: Int): String? = if (hasReadableMetadata) {
            runCatching { retriever.extractMetadata(key) }.getOrNull()?.takeIf { it.isNotBlank() }
        } else null
        val title = readTag(MediaMetadataRetriever.METADATA_KEY_TITLE)
            ?: safeName.substringBeforeLast('.', safeName)
        val artist = readTag(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "On this device"
        val album = readTag(MediaMetadataRetriever.METADATA_KEY_ALBUM)
        val duration = readTag(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()?.div(1000L) ?: 0L
        val artworkUri = (if (hasReadableMetadata) {
            runCatching { retriever.embeddedPicture }.getOrNull()
        } else null)?.let { bytes ->
            val coverDirectory = File(context.filesDir, "offline-covers").apply { mkdirs() }
            val coverFile = File(coverDirectory, "$stableId.jpg")
            coverFile.writeBytes(bytes)
            Uri.fromFile(coverFile).toString()
        }
        OnlineTrack(
            videoId = "local:$stableId",
            title = title,
            uploader = artist,
            url = Uri.fromFile(destination).toString(),
            durationSeconds = duration,
            artworkUrl = artworkUri,
            albumTitle = album
        )
    } catch (_: Exception) {
        audioFile?.delete()
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private fun songArtworkResource(title: String): Int = when (title.lowercase()) {
    "cruel summer", "lover" -> R.drawable.album_lover
    "blank space", "shake it off", "style" -> R.drawable.album_1989
    "i don't wanna live forever", "call it what you want", "i did something bad" -> R.drawable.album_reputation
    "cardigan", "august", "mirrorball", "this is me trying" -> R.drawable.album_folklore
    "anti-hero" -> R.drawable.album_midnights
    "the fate of ophelia" -> R.drawable.album_life_of_a_showgirl
    "right where you left me" -> R.drawable.album_evermore
    else -> R.drawable.taylor_swift_disc
}

private fun writePlaylists(prefs: SharedPreferences, playlists: List<UserPlaylist>) {
    val array = JSONArray()
    playlists.forEach { playlist ->
        val ids = JSONArray()
        playlist.albumIds.forEach { ids.put(it) }
        val tracks = JSONArray()
        playlist.tracks.forEach { track ->
            tracks.put(JSONObject()
                .put("videoId", track.videoId)
                .put("title", track.title)
                .put("uploader", track.uploader)
                .put("url", track.url)
                .put("durationSeconds", track.durationSeconds)
                .put("artworkUrl", track.artworkUrl ?: "")
                .put("albumTitle", track.albumTitle ?: "")
                .put("spotifyId", track.spotifyId ?: "")
                .put("spotifyUrl", track.spotifyUrl ?: "")
                .put("spotifyArtworkUrl", track.spotifyArtworkUrl ?: "")
                .put("spotifyReleaseDate", track.spotifyReleaseDate ?: "")
                .put("spotifyIsrc", track.spotifyIsrc ?: ""))
        }
        array.put(
            JSONObject()
                .put("id", playlist.id)
                .put("name", playlist.name)
                .put("albumIds", ids)
                .put("tracks", tracks)
        )
    }
    prefs.edit().putString(KEY_PLAYLISTS, array.toString()).apply()
}

@Composable
fun HerMusicRoot() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    // Apply the clean first-run source defaults once for existing installations too.
    if (!prefs.getBoolean("music_sources_defaults_v2", false)) {
        prefs.edit()
            .putBoolean(KEY_YOUTUBE_ENABLED, true)
            .putBoolean(KEY_ECHO_ENABLED, false)
            .putBoolean(KEY_MONOCHROME_ENABLED, false)
            .putBoolean("music_sources_defaults_v2", true)
            .apply()
    }

    var world by remember {
        mutableStateOf(
            if (prefs.getString(KEY_THEME, "swiftie") == "scarlet") HerWorld.SCARLET
            else HerWorld.SWIFTIE
        )
    }
    var showAccents by remember { mutableStateOf(prefs.getBoolean(KEY_ACCENTS, false)) }
    var compactGrid by remember { mutableStateOf(prefs.getBoolean(KEY_COMPACT, false)) }
    var autoplayNext by remember { mutableStateOf(prefs.getBoolean(KEY_AUTOPLAY_NEXT, true)) }
    var youtubeEnabled by remember(prefs) { mutableStateOf(prefs.getBoolean(KEY_YOUTUBE_ENABLED, true)) }
    var echoEnabled by remember(prefs) { mutableStateOf(prefs.getBoolean(KEY_ECHO_ENABLED, false)) }
    var monochromeEnabled by remember(prefs) { mutableStateOf(prefs.getBoolean(KEY_MONOCHROME_ENABLED, false)) }
    var rememberHistory by remember { mutableStateOf(prefs.getBoolean(KEY_REMEMBER_HISTORY, true)) }
    var profileName by remember { mutableStateOf(prefs.getString(KEY_PROFILE_NAME, "Music lover") ?: "Music lover") }
    var localTracks by remember(prefs) { mutableStateOf(readLocalTracks(prefs)) }
    var showEqualizer by remember { mutableStateOf(false) }
    var showRemoteFlacDialog by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(HerPage.HOME) }
    var searchQuery by remember { mutableStateOf("") }
    var libraryTab by remember { mutableStateOf("All") }
    var selectedAlbumId by remember { mutableStateOf("showgirl") }
    var albumReturnPage by remember { mutableStateOf(HerPage.HOME) }
    var albumDetailTracks by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var albumDetailLoading by remember { mutableStateOf(false) }
    var albumDetailError by remember { mutableStateOf<String?>(null) }
    var albumReloadToken by remember { mutableIntStateOf(0) }
    var playlistOperationMessage by remember { mutableStateOf<String?>(null) }
    var settingsMessage by remember { mutableStateOf<String?>(null) }
    var spotifyClientId by remember(prefs) {
        mutableStateOf(prefs.getString(SpotifyMetadataRepository.PREF_CLIENT_ID, SpotifyMetadataRepository.DEFAULT_CLIENT_ID) ?: SpotifyMetadataRepository.DEFAULT_CLIENT_ID)
    }
    var losslessServerUrl by remember(prefs) {
        mutableStateOf(
            prefs.getString("lossless_server_url", null)
                ?.takeIf { it.isNotBlank() }
                ?: EchoLosslessRepository.DEFAULT_SERVER_URL
        )
    }
    var spotifyConnected by remember(prefs) { mutableStateOf(SpotifyMetadataRepository.isConnected(prefs)) }
    var spotifyConnecting by remember { mutableStateOf(false) }
    var spotifyStatus by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var selectedTrackName by remember { mutableStateOf<String?>(null) }
    var selectedTrackArtist by remember { mutableStateOf<String?>(null) }
    var selectedArtworkUrl by remember { mutableStateOf<String?>(null) }
    var selectedSpotifyUrl by remember { mutableStateOf<String?>(null) }
    var currentSourceLabel by remember { mutableStateOf("YouTube Music") }
    var selectedAudioQuality by remember { mutableStateOf("") }
    var onlineQueue by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var recentlyPlayed by remember(prefs) { mutableStateOf(readRecentlyPlayed(prefs)) }
    var likedTracks by remember(prefs) { mutableStateOf(readLikedTracks(prefs)) }
    LaunchedEffect(page) { if (page == HerPage.LIBRARY) likedTracks = readLikedTracks(prefs) }
    val updateLikedTrack: (OnlineTrack, Boolean) -> Unit = { track, liked ->
        saveLikedTrack(prefs, track, liked)
        likedTracks = readLikedTracks(prefs)
    }
    var queueIndex by remember { mutableIntStateOf(-1) }
    var playbackRequestId by remember { mutableIntStateOf(0) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var currentDurationMs by remember { mutableLongStateOf(0L) }
    var playbackEnded by remember { mutableStateOf(false) }
    var lyrics by remember { mutableStateOf<TrackLyrics?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsError by remember { mutableStateOf<String?>(null) }
    var onlineResults by remember { mutableStateOf<List<OnlineTrack>>(emptyList()) }
    var onlineSearchRequestId by remember { mutableIntStateOf(0) }
    var isOnlineSearching by remember { mutableStateOf(false) }
    var onlineSearchError by remember { mutableStateOf<String?>(null) }
    var mediaController by remember { mutableStateOf<MediaController?>(null) }
    // Player callbacks are long-lived; these updated references prevent the listener
    // from capturing the initial empty queue/history from its first composition.
    val latestOnlineQueue by rememberUpdatedState(onlineQueue)
    val latestQueueIndex by rememberUpdatedState(queueIndex)
    val latestRememberHistory by rememberUpdatedState(rememberHistory)
    val latestRecentlyPlayed by rememberUpdatedState(recentlyPlayed)
    val rootScope = rememberCoroutineScope()
    val localAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { selectedUris ->
        if (selectedUris.isNotEmpty()) {
            rootScope.launch {
                val imported = withContext(Dispatchers.IO) {
                    selectedUris.mapNotNull { uri ->
                        runCatching { readLocalAudioTrack(context, uri) }.getOrNull()
                    }
                }
                localTracks = (localTracks + imported).distinctBy { it.videoId }
                writeLocalTracks(prefs, localTracks)
            }
        }
    }

    DisposableEffect(context) {
        val token = SessionToken(
            context,
            ComponentName(context, MusicPlaybackService::class.java)
        )
        val future = MediaController.Builder(context, token).buildAsync()

        future.addListener({
            runCatching { future.get() }
                .onSuccess { mediaController = it }
        }, context.mainExecutor)

        onDispose {
            MediaController.releaseFuture(future)
            mediaController = null
        }
    }

    DisposableEffect(mediaController) {
        val listener = object : Player.Listener {
            private fun recordCurrentTrack() {
                val current = latestOnlineQueue.getOrNull(latestQueueIndex)
                if (current != null && latestRememberHistory) {
                    val updated = (listOf(current) + latestRecentlyPlayed.filterNot { it.videoId == current.videoId })
                        .distinctBy { it.videoId }.take(20)
                    recentlyPlayed = updated
                    writeRecentlyPlayed(prefs, updated)
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) recordCurrentTrack()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val metadata = mediaItem?.mediaMetadata
                metadata?.title?.toString()?.takeIf { it.isNotBlank() }?.let { selectedTrackName = it }
                metadata?.artist?.toString()?.takeIf { it.isNotBlank() }?.let { selectedTrackArtist = it }
                selectedArtworkUrl = metadata?.artworkUri?.toString()
                selectedSpotifyUrl = latestOnlineQueue.getOrNull(latestQueueIndex)?.spotifyUrl
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    progress = 0f
                    playbackEnded = true
                } else if (state == Player.STATE_READY || state == Player.STATE_BUFFERING) {
                    playbackEnded = false
                }
            }
        }
        mediaController?.addListener(listener)
        mediaController?.currentMediaItem?.mediaMetadata?.let { metadata ->
            selectedTrackName = metadata.title?.toString()
            selectedTrackArtist = metadata.artist?.toString()
            selectedArtworkUrl = metadata.artworkUri?.toString()
        }
        mediaController?.let { isPlaying = it.isPlaying }
        onDispose { mediaController?.removeListener(listener) }
    }

    LaunchedEffect(mediaController) {
        while (true) {
            val controller = mediaController
            val duration = controller?.duration ?: 0L
            if (controller != null) {
                currentPositionMs = controller.currentPosition.coerceAtLeast(0L)
                currentDurationMs = duration.coerceAtLeast(0L)
                if (duration > 0L) {
                    progress = (controller.currentPosition.toFloat() / duration)
                        .coerceIn(0f, 1f)
                }
            }
            delay(500)
        }
    }

    fun togglePlayback() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) return
        if (controller.isPlaying) controller.pause() else controller.play()
    }

    fun searchOnline(query: String) {
        if (query.isBlank()) {
            onlineSearchRequestId += 1
            onlineResults = emptyList()
            onlineSearchError = null
            isOnlineSearching = false
            return
        }
        onlineSearchRequestId += 1
        val requestId = onlineSearchRequestId
        onlineResults = emptyList()
        isOnlineSearching = true
        onlineSearchError = null
        // Return the first enabled catalogue quickly, then append the other enabled
        // catalogues as they finish. This keeps the screen useful during slower APIs.
        rootScope.launch {
            val collected = linkedMapOf<String, OnlineTrack>()
            var lastError: String? = null
            suspend fun publish() {
                if (searchQuery == query && onlineSearchRequestId == requestId) {
                    onlineResults = collected.values.sortedBy { track ->
                        when {
                            EchoLosslessRepository.isTrack(track) -> 0
                            MonochromeRepository.isTrack(track) -> 1
                            else -> 2
                        }
                    }
                    // Stop showing the blocking search state as soon as the first
                    // catalogue has results; slower enabled sources can fill in later.
                    if (collected.isNotEmpty()) isOnlineSearching = false
                }
            }
            if (youtubeEnabled) {
                val youtubeAttempt = withContext(Dispatchers.IO) {
                    runCatching { YouTubeStreamingRepository.search(query) }
                }
                val youtubeResults = youtubeAttempt.getOrElse {
                    lastError = it.message
                    emptyList()
                }
                val enrichedYoutube = if (youtubeResults.isNotEmpty() && SpotifyMetadataRepository.isConnected(prefs)) {
                    withContext(Dispatchers.IO) {
                        runCatching { SpotifyMetadataRepository.enrichSearchResults(prefs, youtubeResults, query) }
                            .getOrDefault(youtubeResults)
                    }
                } else youtubeResults
                enrichedYoutube.forEach { collected[it.videoId] = it }
                publish()
            }
            if (echoEnabled) {
                val echoAttempt = withContext(Dispatchers.IO) {
                    runCatching { EchoLosslessRepository.search(losslessServerUrl, query) }
                }
                echoAttempt.onFailure { if (lastError == null) lastError = it.message }
                echoAttempt.getOrDefault(emptyList()).forEach { collected[it.videoId] = it }
                publish()
            }
            if (monochromeEnabled) {
                val monochromeAttempt = withContext(Dispatchers.IO) {
                    runCatching { MonochromeRepository.search(query) }
                }
                monochromeAttempt.onFailure { if (lastError == null) lastError = it.message }
                monochromeAttempt.getOrDefault(emptyList()).forEach { collected[it.videoId] = it }
                publish()
            }
            if (searchQuery == query && onlineSearchRequestId == requestId) {
                // Keep the familiar catalogue order without exposing provider names.
                onlineResults = collected.values.sortedBy { track ->
                    when {
                        EchoLosslessRepository.isTrack(track) -> 0
                        MonochromeRepository.isTrack(track) -> 1
                        else -> 2
                    }
                }
                if (onlineResults.isEmpty()) {
                    onlineSearchError = lastError ?: if (!youtubeEnabled && !echoEnabled && !monochromeEnabled) {
                        "Turn on at least one music source in Settings."
                    } else "No online results found. Try another song or artist."
                }
                isOnlineSearching = false
            }
        }
    }

    fun playOnline(track: OnlineTrack, keepCurrentQueue: Boolean = false) {
        val controller = mediaController
        if (controller == null) {
            onlineSearchError = "Player is still connecting. Try again in a moment."
            return
        }
        val searchQueue = onlineResults.toList()
        if (!keepCurrentQueue && searchQueue.any { it.videoId == track.videoId }) {
            onlineQueue = searchQueue
            queueIndex = searchQueue.indexOfFirst { it.videoId == track.videoId }
        } else if (onlineQueue.none { it.videoId == track.videoId }) {
            onlineQueue = listOf(track)
            queueIndex = 0
        } else {
            queueIndex = onlineQueue.indexOfFirst { it.videoId == track.videoId }
        }
        playbackRequestId += 1
        val thisRequest = playbackRequestId
        onlineSearchError = null
        playbackEnded = false
        selectedTrackName = track.title
        selectedTrackArtist = track.uploader
        selectedArtworkUrl = track.artworkUrl
        selectedSpotifyUrl = track.spotifyUrl
        val isLocal = YouTubeStreamingRepository.isLocalTrack(track)
        val isRemoteFlac = YouTubeStreamingRepository.isRemoteFlacTrack(track)
        val isEchoLossless = EchoLosslessRepository.isTrack(track)
        val isMonochrome = MonochromeRepository.isTrack(track)
        selectedAudioQuality = when {
            isLocal -> "On-device audio"
            isRemoteFlac -> "Checking remote FLAC source…"
            isEchoLossless -> "Resolving lossless FLAC…"
            isMonochrome -> "Verifying Monochrome FLAC…"
            else -> "Resolving best available stream…"
        }
        currentSourceLabel = when {
            isLocal -> "On this device"
            isRemoteFlac -> "Online FLAC"
            isEchoLossless -> "Lossless catalogue"
            isMonochrome -> "Monochrome"
            else -> "YouTube Music"
        }
        rootScope.launch {
            runCatching {
                // Older saved results can contain a placeholder artist. Refresh the
                // selected title once before play, but never substitute a different artist.
                val playableTrack = if (!isLocal && !isRemoteFlac && !isEchoLossless && !isMonochrome && (
                    track.uploader.isBlank() || track.uploader.equals("Unknown artist", true) ||
                        track.uploader.equals("Artist unavailable", true)
                    )) {
                    withContext(Dispatchers.IO) { YouTubeStreamingRepository.refreshTrackMetadata(track) }
                } else track
                if (thisRequest != playbackRequestId) {
                    null
                } else {
                    if (playableTrack.videoId == track.videoId) {
                        val currentIndex = onlineQueue.indexOfFirst { it.videoId == track.videoId }
                        if (currentIndex >= 0 && onlineQueue[currentIndex] != playableTrack) {
                            onlineQueue = onlineQueue.toMutableList().also { it[currentIndex] = playableTrack }
                        }
                    }
                    selectedTrackName = playableTrack.title
                    selectedTrackArtist = playableTrack.uploader
                    selectedArtworkUrl = playableTrack.artworkUrl
                    val mediaUri = when {
                        isLocal -> {
                            selectedAudioQuality = withContext(Dispatchers.IO) {
                                LocalAudioQuality.labelFor(playableTrack.url)
                            }
                            playableTrack.url
                        }
                        isRemoteFlac -> {
                            val inspection = withContext(Dispatchers.IO) {
                                RemoteFlacSource.inspect(playableTrack.url)
                            }
                            selectedAudioQuality = inspection.qualityLabel
                            playableTrack.url
                        }
                        isEchoLossless -> {
                            val resolved = withContext(Dispatchers.IO) {
                                EchoLosslessRepository.resolve(playableTrack.url, playableTrack.videoId)
                            }
                            selectedAudioQuality = resolved.qualityLabel
                            currentSourceLabel = "Echo Lossless · ${resolved.codec.ifBlank { "FLAC" }}"
                            resolved.url
                        }
                        isMonochrome -> {
                            val resolved = withContext(Dispatchers.IO) {
                                MonochromeRepository.resolveAndInspect(playableTrack.videoId)
                            }
                            selectedAudioQuality = resolved.qualityLabel
                            currentSourceLabel = "Monochrome · FLAC"
                            resolved.url
                        }
                        else -> {
                            val resolved = withContext(Dispatchers.IO) {
                                YouTubeStreamingRepository.resolveAudio(playableTrack.videoId)
                            }
                            selectedAudioQuality = resolved.qualityLabel
                            resolved.url
                        }
                    }
                    playableTrack to mediaUri
                }
            }.onSuccess { prepared ->
                if (prepared == null || thisRequest != playbackRequestId) return@onSuccess
                val (playableTrack, mediaUri) = prepared
                val metadataBuilder = MediaMetadata.Builder()
                    .setTitle(playableTrack.title)
                    .setArtist(playableTrack.uploader)
                    .setAlbumTitle(playableTrack.albumTitle)
                    .setDisplayTitle(playableTrack.title)
                playableTrack.artworkUrl?.let { artwork ->
                    runCatching { metadataBuilder.setArtworkUri(Uri.parse(artwork)) }
                }
                controller.setMediaItem(
                    MediaItem.Builder()
                        .setUri(Uri.parse(mediaUri))
                        .setMediaMetadata(metadataBuilder.build())
                        .build()
                )
                controller.shuffleModeEnabled = shuffleEnabled
                controller.repeatMode = Player.REPEAT_MODE_OFF
                controller.prepare()
                controller.play()
                // Resolve the next stream in the background before the listener
                // reaches the end of this song. Manual and automatic Next can then
                // reuse the short-lived cached URL instead of waiting on extraction.
                if (!shuffleEnabled && onlineQueue.size > 1) {
                    val upcoming = onlineQueue.getOrNull(queueIndex + 1)
                    if (upcoming != null && !YouTubeStreamingRepository.isLocalTrack(upcoming) &&
                        !YouTubeStreamingRepository.isRemoteFlacTrack(upcoming) &&
                        !EchoLosslessRepository.isTrack(upcoming) &&
                        !MonochromeRepository.isTrack(upcoming)) {
                        rootScope.launch {
                            withContext(Dispatchers.IO) {
                                YouTubeStreamingRepository.prefetchAudio(upcoming.videoId)
                            }
                        }
                    }
                }
                page = HerPage.PLAYER
            }.onFailure { error ->
                if (thisRequest == playbackRequestId) {
                    onlineSearchError = error.message ?: "Could not start this track."
                    if (isRemoteFlac) settingsMessage = error.message ?: "Could not open the remote FLAC URL."
                }
            }
        }
    }

    fun playCatalogueSong(title: String, artist: String) {
        rootScope.launch {
            val query = "$artist $title"
            val results = runCatching {
                withContext(Dispatchers.IO) { YouTubeStreamingRepository.search(query) }
            }.getOrDefault(emptyList())
            val match = YouTubeStreamingRepository.findBestTrackMatch(results, title, artist)
            if (match == null) {
                searchQuery = query
                page = HerPage.SEARCH
                onlineSearchError = "No confident playable match was found. Choose the correct version from Search results."
                if (results.isNotEmpty()) onlineResults = results
            } else {
                val playableMatch = match.copy(
                    uploader = match.uploader.takeUnless { it.isBlank() || it.equals("Unknown artist", true) || it.equals("Artist unavailable", true) }
                        ?: artist
                )
                onlineQueue = results.map { result -> if (result.videoId == match.videoId) playableMatch else result }
                queueIndex = onlineQueue.indexOfFirst { it.videoId == match.videoId }.coerceAtLeast(0)
                playOnline(playableMatch, keepCurrentQueue = true)
            }
        }
    }

    fun skipOnlineTrack(direction: Int) {
        val queue = onlineQueue
        if (queue.isEmpty()) return
        val current = queueIndex.coerceIn(0, queue.lastIndex)
        val nextIndex = QueueNavigation.nextIndex(
            currentIndex = current,
            queueSize = queue.size,
            direction = direction,
            shuffle = shuffleEnabled,
            repeatAll = repeatMode == Player.REPEAT_MODE_ALL,
            repeatOne = repeatMode == Player.REPEAT_MODE_ONE,
            naturalCompletion = false,
            shuffledIndex = if (shuffleEnabled && direction > 0 && queue.size > 1) {
                queue.indices.filterNot { it == current }.randomOrNull()
            } else null
        ) ?: return
        queueIndex = nextIndex
        playOnline(queue[nextIndex], keepCurrentQueue = true)
    }

    fun toggleShuffle() {
        shuffleEnabled = !shuffleEnabled
        mediaController?.shuffleModeEnabled = shuffleEnabled
    }

    fun cycleRepeat() {
        repeatMode = when (repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        mediaController?.repeatMode = Player.REPEAT_MODE_OFF
    }

    LaunchedEffect(playbackEnded, repeatMode, shuffleEnabled, queueIndex, onlineQueue, autoplayNext) {
        if (playbackEnded && onlineQueue.isNotEmpty() && autoplayNext) {
            val nextIndex = QueueNavigation.nextIndex(
                currentIndex = queueIndex.coerceIn(0, onlineQueue.lastIndex),
                queueSize = onlineQueue.size,
                direction = 1,
                shuffle = shuffleEnabled,
                repeatAll = repeatMode == Player.REPEAT_MODE_ALL,
                repeatOne = repeatMode == Player.REPEAT_MODE_ONE,
                naturalCompletion = true,
                shuffledIndex = if (shuffleEnabled && onlineQueue.size > 1) {
                    onlineQueue.indices.filterNot { it == queueIndex }.randomOrNull()
                } else null
            )
            if (nextIndex != null) {
                playbackEnded = false
                queueIndex = nextIndex
                playOnline(onlineQueue[nextIndex], keepCurrentQueue = true)
            }
        }
    }

    LaunchedEffect(selectedTrackName, selectedTrackArtist, queueIndex) {
        val title = selectedTrackName
        if (title.isNullOrBlank()) {
            lyrics = null
            lyricsError = null
            lyricsLoading = false
        } else {
            lyricsLoading = true
            lyricsError = null
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    YouTubeStreamingRepository.fetchLyrics(
                        title,
                        selectedTrackArtist,
                        onlineQueue.getOrNull(queueIndex)?.durationSeconds ?: 0L
                    )
                }
            }
            lyrics = result.getOrNull()
            lyricsError = if (result.isFailure) result.exceptionOrNull()?.message
                else if (lyrics == null) "No matching lyrics were found for this track."
                else null
            lyricsLoading = false
        }
    }
    var addAlbumTarget by remember { mutableStateOf<MusicAlbum?>(null) }
    var addTrackTarget by remember { mutableStateOf<OnlineTrack?>(null) }
    var quickPlaylistName by remember { mutableStateOf("") }
    var activePlaylistId by remember { mutableStateOf<Long?>(null) }

    val playlists = remember(prefs) {
        mutableStateListOf<UserPlaylist>().apply { addAll(readPlaylists(prefs)) }
    }

    // Refresh metadata for saved history and playlist tracks on every app launch.
    // A bounded batch protects the public catalogue from a burst of requests.
    LaunchedEffect(page, prefs) {
        // Avoid a burst of metadata requests during app startup. Refresh saved items
        // only when the user opens Library, where that information is actually shown.
        if (page != HerPage.LIBRARY) return@LaunchedEffect
        val combined = (recentlyPlayed + playlists.flatMap { it.tracks })
            .filterNot { YouTubeStreamingRepository.isLocalTrack(it) || EchoLosslessRepository.isTrack(it) || MonochromeRepository.isTrack(it) }
            .distinctBy { it.videoId }
            .take(50)
        if (combined.isNotEmpty()) {
            val spotifyTargets = combined.take(12).map { it.videoId }.toSet()
            val limiter = Semaphore(2)
            val refreshed = coroutineScope {
                combined.map { track ->
                    async(Dispatchers.IO) {
                        limiter.withPermit {
                            val base = if (EchoLosslessRepository.isTrack(track) || MonochromeRepository.isTrack(track)) track else
                                runCatching { YouTubeStreamingRepository.refreshTrackMetadata(track) }.getOrDefault(track)
                            if (SpotifyMetadataRepository.isConnected(prefs) && track.videoId in spotifyTargets) {
                                runCatching { SpotifyMetadataRepository.enrichTrack(prefs, base, forceRefresh = true) }.getOrDefault(base)
                            } else base
                        }
                    }
                }.awaitAll()
            }
            val refreshedById = refreshed.associateBy { it.videoId }
            val updatedHistory = recentlyPlayed
                .map { refreshedById[it.videoId] ?: it }
                .distinctBy { it.videoId }.take(20)
            recentlyPlayed = updatedHistory
            writeRecentlyPlayed(prefs, updatedHistory)
            playlists.indices.forEach { index ->
                val playlist = playlists[index]
                playlists[index] = playlist.copy(
                    tracks = playlist.tracks.map { refreshedById[it.videoId] ?: it }
                        .distinctBy { it.videoId }
                )
            }
            writePlaylists(prefs, playlists)
        }
    }
    var appearanceMode by remember {
        mutableStateOf(
            runCatching {
                AppearanceMode.valueOf(prefs.getString(KEY_APPEARANCE, "LIGHT") ?: "LIGHT")
            }.getOrDefault(AppearanceMode.LIGHT)
        )
    }
    var customAccent by remember {
        mutableIntStateOf(prefs.getInt(KEY_CUSTOM_ACCENT, 0xFFFFB6CF.toInt()))
    }

    val basePalette = when (appearanceMode) {
        AppearanceMode.LIGHT -> lightPalette
        AppearanceMode.WARM -> warmPalette
        AppearanceMode.AMOLED -> amoledPalette
        AppearanceMode.DARK, AppearanceMode.CUSTOM -> classicPalette
    }
    val palette = basePalette.copy(
        accent = if (appearanceMode == AppearanceMode.CUSTOM) Color(customAccent) else basePalette.accent,
        accentSoft = if (appearanceMode == AppearanceMode.CUSTOM) Color(customAccent).copy(alpha = 0.78f) else basePalette.accentSoft
    )
    val selectedAlbum = allAlbums.firstOrNull { it.id == selectedAlbumId } ?: studioAlbums.last()

    suspend fun resolveAlbumTracks(album: MusicAlbum): List<OnlineTrack> {
        val picks = withContext(Dispatchers.IO) {
            YouTubeStreamingRepository.fetchAlbumTracklist("Taylor Swift", album.title)
        }
        if (picks.isEmpty()) return emptyList()
        val semaphore = Semaphore(3)
        return coroutineScope {
            picks.map { pick ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val artist = pick.artistName ?: "Taylor Swift"
                        val searchResults = runCatching {
                            YouTubeStreamingRepository.search("$artist ${pick.title}")
                        }.getOrDefault(emptyList())
                        YouTubeStreamingRepository.findBestTrackMatch(searchResults, pick.title, "Taylor Swift")
                            ?.let { match ->
                                match.copy(
                                    uploader = match.uploader.takeUnless { it.isBlank() || it.equals("Unknown artist", true) || it.equals("Artist unavailable", true) }
                                        ?: artist,
                                    artworkUrl = match.artworkUrl ?: pick.artworkUrl,
                                    albumTitle = match.albumTitle ?: pick.albumTitle ?: album.title
                                )
                            }
                    }
                }
            }.awaitAll().filterNotNull().distinctBy { it.videoId }
        }
    }


    LaunchedEffect(page, selectedAlbumId, albumReloadToken) {
        if (page == HerPage.ALBUM) {
            albumDetailLoading = true
            albumDetailError = null
            albumDetailTracks = emptyList()
            val result = runCatching { resolveAlbumTracks(selectedAlbum) }
            albumDetailTracks = result.getOrDefault(emptyList())
            albumDetailError = when {
                result.isFailure -> result.exceptionOrNull()?.message ?: "Could not load this album's tracklist."
                albumDetailTracks.isEmpty() -> "No reliable tracklist was found in the current catalogue. Check your connection or retry."
                else -> null
            }
            albumDetailLoading = false
        }
    }

    fun savePlaylists() = writePlaylists(prefs, playlists)

    fun createPlaylist(name: String) {
        PlaylistEdits.create(name, System.currentTimeMillis())?.let { playlist ->
            playlists.add(playlist)
            savePlaylists()
        }
    }

    fun addAlbumToPlaylist(playlistId: Long, albumId: String) {
        val album = allAlbums.firstOrNull { it.id == albumId } ?: return
        val index = playlists.indexOfFirst { it.id == playlistId }
        if (index < 0) return
        val current = playlists[index]
        val updated = PlaylistEdits.addAlbum(current, albumId)
        if (updated != current) {
            playlists[index] = updated
            savePlaylists()
        }
        playlistOperationMessage = "Loading the official catalogue tracklist for ${album.title}…"
        rootScope.launch {
            val resolvedTracks = runCatching { resolveAlbumTracks(album) }.getOrDefault(emptyList())
            val latestIndex = playlists.indexOfFirst { it.id == playlistId }
            if (latestIndex >= 0) {
                val latest = playlists[latestIndex]
                if (resolvedTracks.isNotEmpty()) {
                    playlists[latestIndex] = PlaylistEdits.addTracks(latest, resolvedTracks)
                    savePlaylists()
                    playlistOperationMessage = "Added ${resolvedTracks.size} playable tracks from ${album.title}."
                } else {
                    playlistOperationMessage = "The catalogue did not return a reliable tracklist for ${album.title}. The album reference was saved; try LOAD TRACKS again later."
                }
            }
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: OnlineTrack) {
        val index = playlists.indexOfFirst { it.id == playlistId }
        if (index >= 0) {
            val updated = PlaylistEdits.addTrack(playlists[index], track)
            if (updated != playlists[index]) {
                playlists[index] = updated
                savePlaylists()
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, videoId: String) {
        val index = playlists.indexOfFirst { it.id == playlistId }
        if (index >= 0) {
            playlists[index] = PlaylistEdits.removeTrack(playlists[index], videoId)
            savePlaylists()
        }
    }

    fun playPlaylistTracks(tracks: List<OnlineTrack>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        onlineQueue = tracks
        queueIndex = startIndex.coerceIn(0, tracks.lastIndex)
        playOnline(tracks[queueIndex], keepCurrentQueue = true)
    }

    fun removeAlbumFromPlaylist(playlistId: Long, albumId: String) {
        val index = playlists.indexOfFirst { it.id == playlistId }
        if (index >= 0) {
            playlists[index] = PlaylistEdits.removeAlbum(playlists[index], albumId)
            savePlaylists()
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        val index = playlists.indexOfFirst { it.id == playlistId }
        if (index >= 0) {
            val renamed = PlaylistEdits.rename(playlists[index], newName)
            if (renamed != null) {
                playlists[index] = renamed
                savePlaylists()
            }
        }
    }

    fun openAlbum(album: MusicAlbum) {
        albumReturnPage = page
        selectedAlbumId = album.id
        page = HerPage.ALBUM
    }

    Surface(modifier = Modifier.fillMaxSize(), color = palette.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeader(
                p = palette,
                page = page,
                onSettings = { page = HerPage.SETTINGS }
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (page) {
                    HerPage.HOME -> HomePage(
                        p = palette,
                        spotifyPrefs = prefs,
                        world = world,
                        compact = compactGrid,
                        showAccents = showAccents,
                        onOpenAlbum = ::openAlbum,
                        onAddAlbum = { addAlbumTarget = it },
                        onViewLibrary = { libraryTab = "Studio"; page = HerPage.LIBRARY },
                        onSearch = { page = HerPage.SEARCH },
                        onPlaySuggestion = ::playCatalogueSong,
                        onAddSuggestion = { title, artist ->
                            rootScope.launch {
                                val results = runCatching { withContext(Dispatchers.IO) { YouTubeStreamingRepository.search("$artist $title") } }.getOrDefault(emptyList())
                                val match = YouTubeStreamingRepository.findBestTrackMatch(results, title, artist)
                                if (match != null) addTrackTarget = match.copy(uploader = match.uploader.takeUnless { it.isBlank() || it.equals("Unknown artist", true) || it.equals("Artist unavailable", true) } ?: artist)
                                else { searchQuery = "$artist $title"; onlineResults = results; page = HerPage.SEARCH; onlineSearchError = "Choose the correct version from Search results to add it." }
                            }
                        },
                        onSearchArtist = { artist -> searchQuery = artist; page = HerPage.SEARCH },
                        recentlyPlayed = recentlyPlayed,
                        onPlayRecent = { track ->
                            val localQueue = if (YouTubeStreamingRepository.isLocalTrack(track)) localTracks else emptyList()
                            onlineQueue = if (localQueue.isNotEmpty()) localQueue else listOf(track)
                            queueIndex = onlineQueue.indexOfFirst { it.videoId == track.videoId }.coerceAtLeast(0)
                            playOnline(track, keepCurrentQueue = true)
                        },
                        onAddRecent = { addTrackTarget = it }
                    )

                    HerPage.SEARCH -> SearchPage(
                        p = palette,
                        query = searchQuery,
                        onQuery = { searchQuery = it },
                        onOpenAlbum = ::openAlbum,
                        onAddAlbum = { addAlbumTarget = it },
                        onlineResults = onlineResults,
                        isOnlineSearching = isOnlineSearching,
                        onlineSearchError = onlineSearchError,
                        onSearchOnline = ::searchOnline,
                        onPlayOnline = ::playOnline,
                        onAddTrack = { addTrackTarget = it }
                    )

                    HerPage.ALBUM -> AlbumDetailPage(
                        p = palette,
                        album = selectedAlbum,
                        tracks = albumDetailTracks,
                        loading = albumDetailLoading,
                        error = albumDetailError,
                        onBack = { page = albumReturnPage },
                        onRetry = { albumReloadToken += 1 },
                        onPlayAll = { tracks ->
                            if (tracks.isNotEmpty()) {
                                onlineQueue = tracks
                                queueIndex = 0
                                playOnline(tracks.first(), keepCurrentQueue = true)
                            }
                        },
                        onPlayTrack = { tracks, index ->
                            if (tracks.isNotEmpty()) {
                                onlineQueue = tracks
                                queueIndex = index.coerceIn(0, tracks.lastIndex)
                                playOnline(tracks[queueIndex], keepCurrentQueue = true)
                            }
                        },
                        onAddTrack = { addTrackTarget = it },
                        onAddAlbum = { addAlbumTarget = selectedAlbum }
                    )

                    HerPage.LIBRARY -> LibraryPage(
                        p = palette,
                        tab = libraryTab,
                        onTab = { libraryTab = it },
                        playlists = playlists,
                        localTracks = localTracks,
                        likedTracks = likedTracks,
                        onUnlikeTrack = { updateLikedTrack(it, false) },
                        onOpenAlbum = ::openAlbum,
                        onAddAlbum = { addAlbumTarget = it },
                        onOpenPlaylist = { activePlaylistId = it; page = HerPage.PLAYLISTS },
                        onImportLocal = { localAudioPicker.launch(arrayOf("audio/*")) },
                        onSearchArtist = { artist -> searchQuery = artist; page = HerPage.SEARCH },
                        onPlayTrack = { track ->
                            val localQueue = if (YouTubeStreamingRepository.isLocalTrack(track)) localTracks else emptyList()
                            onlineQueue = if (localQueue.isNotEmpty()) localQueue else listOf(track)
                            queueIndex = onlineQueue.indexOfFirst { it.videoId == track.videoId }.coerceAtLeast(0)
                            playOnline(track, keepCurrentQueue = true)
                        },
                        onAddTrack = { addTrackTarget = it }
                    )

                    HerPage.PLAYER -> PlayerPage(
                        p = palette,
                        album = selectedAlbum,
                        isPlaying = isPlaying,
                        progress = progress,
                        trackName = selectedTrackName,
                        sourceLabel = currentSourceLabel,
                        artistName = selectedTrackArtist,
                        artworkUrl = selectedArtworkUrl,
                        spotifyUrl = selectedSpotifyUrl,
                        currentTrack = onlineQueue.getOrNull(queueIndex),
                        onAddCurrentTrack = { onlineQueue.getOrNull(queueIndex)?.let { addTrackTarget = it } },
                        onToggleLike = updateLikedTrack,
                        positionMs = currentPositionMs,
                        durationMs = currentDurationMs,
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode,
                        audioQualityLabel = selectedAudioQuality,
                        onPlayPause = ::togglePlayback,
                        onPrevious = { if (currentPositionMs > 3_000L) mediaController?.seekTo(0L) else skipOnlineTrack(-1) },
                        onNext = { skipOnlineTrack(1) },
                        onShuffle = ::toggleShuffle,
                        onRepeat = ::cycleRepeat,
                        onProgress = { fraction ->
                            val duration = mediaController?.duration ?: 0L
                            if (duration > 0L) {
                                mediaController?.seekTo((duration * fraction).toLong())
                            }
                        },
                        onLyrics = { page = HerPage.LYRICS },
                        onEqualizer = { showEqualizer = true }
                    )

                    HerPage.LYRICS -> LyricsPage(
                        p = palette,
                        album = selectedAlbum,
                        trackName = selectedTrackName ?: selectedAlbum.title,
                        artistName = selectedTrackArtist ?: "YouTube Music",
                        artworkUrl = selectedArtworkUrl,
                        lyrics = lyrics,
                        loading = lyricsLoading,
                        error = lyricsError,
                        positionMs = currentPositionMs
                    )
                    HerPage.PLAYLISTS -> PlaylistsPage(
                        p = palette,
                        playlists = playlists,
                        activePlaylistId = activePlaylistId,
                        onCreate = ::createPlaylist,
                        onOpenPlaylist = { activePlaylistId = it },
                        onBack = { activePlaylistId = null },
                        onDelete = { id ->
                            playlists.removeAll { it.id == id }
                            if (activePlaylistId == id) activePlaylistId = null
                            savePlaylists()
                        },
                        onRemoveAlbum = ::removeAlbumFromPlaylist,
                        onRemoveTrack = ::removeTrackFromPlaylist,
                        onRename = ::renamePlaylist,
                        onOpenAlbum = ::openAlbum,
                        onPlayTracks = ::playPlaylistTracks,
                        onPlayShuffle = { tracks ->
                            if (tracks.isNotEmpty()) {
                                val shuffled = tracks.shuffled()
                                onlineQueue = shuffled
                                queueIndex = 0
                                playOnline(shuffled.first(), keepCurrentQueue = true)
                            }
                        },
                        onLoadAlbumTracks = ::addAlbumToPlaylist,
                        operationMessage = playlistOperationMessage
                    )
                    HerPage.REMINDERS -> RemindersPage(palette, world)
                    HerPage.SETTINGS -> SettingsPage(
                        p = palette,
                        appearanceMode = appearanceMode,
                        customAccent = customAccent,
                        onAppearanceMode = {
                            appearanceMode = it
                            prefs.edit().putString(KEY_APPEARANCE, it.name).apply()
                        },
                        onCustomAccent = {
                            customAccent = it
                            prefs.edit().putInt(KEY_CUSTOM_ACCENT, it).apply()
                        },
                        compactGrid = compactGrid,
                        onCompact = {
                            compactGrid = it
                            prefs.edit().putBoolean(KEY_COMPACT, it).apply()
                        },
                        autoplayNext = autoplayNext,
                        onAutoplayNext = {
                            autoplayNext = it
                            prefs.edit().putBoolean(KEY_AUTOPLAY_NEXT, it).apply()
                        },
                        rememberHistory = rememberHistory,
                        onRememberHistory = {
                            rememberHistory = it
                            prefs.edit().putBoolean(KEY_REMEMBER_HISTORY, it).apply()
                            if (!it) { recentlyPlayed = emptyList(); writeRecentlyPlayed(prefs, emptyList()) }
                        },
                        profileName = profileName,
                        onProfileName = {
                            profileName = it
                            prefs.edit().putString(KEY_PROFILE_NAME, it).apply()
                        },
                        youtubeEnabled = youtubeEnabled,
                        onYoutubeEnabled = { enabled ->
                            youtubeEnabled = enabled
                            prefs.edit().putBoolean(KEY_YOUTUBE_ENABLED, enabled).apply()
                            if (searchQuery.isNotBlank()) searchOnline(searchQuery)
                        },
                        echoEnabled = echoEnabled,
                        onEchoEnabled = { enabled ->
                            echoEnabled = enabled
                            prefs.edit().putBoolean(KEY_ECHO_ENABLED, enabled).apply()
                            if (searchQuery.isNotBlank()) searchOnline(searchQuery)
                        },
                        monochromeEnabled = monochromeEnabled,
                        onMonochromeEnabled = { enabled ->
                            monochromeEnabled = enabled
                            prefs.edit().putBoolean(KEY_MONOCHROME_ENABLED, enabled).apply()
                            if (searchQuery.isNotBlank()) searchOnline(searchQuery)
                        },
                        losslessServerUrl = losslessServerUrl,
                        onLosslessServerUrl = {
                            losslessServerUrl = it
                            prefs.edit().putString("lossless_server_url", it.trim().trimEnd('/')).apply()
                        },
                        spotifyClientId = spotifyClientId,
                        onSpotifyClientId = {
                            spotifyClientId = it
                            prefs.edit().putString(SpotifyMetadataRepository.PREF_CLIENT_ID, it.trim()).apply()
                        },
                        spotifyConnected = spotifyConnected,
                        spotifyConnecting = spotifyConnecting,
                        spotifyStatus = spotifyStatus,
                        onSpotifyConnect = {
                            if (spotifyClientId.isBlank()) {
                                spotifyStatus = "Enter your Spotify Client ID first."
                            } else {
                                rootScope.launch {
                                    spotifyConnecting = true
                                    spotifyStatus = "Opening Spotify authorization…"
                                    runCatching {
                                        SpotifyMetadataRepository.connect(context, prefs, spotifyClientId)
                                    }.onSuccess {
                                        spotifyConnected = SpotifyMetadataRepository.isConnected(prefs)
                                        spotifyStatus = it
                                    }.onFailure { error ->
                                        spotifyStatus = error.message ?: "Spotify connection failed."
                                    }
                                    spotifyConnecting = false
                                }
                            }
                        },
                        onSpotifyDisconnect = {
                            SpotifyMetadataRepository.disconnect(prefs)
                            spotifyConnected = false
                            spotifyStatus = "Spotify disconnected. Existing saved metadata is kept."
                        },
                        onOpenEqualizer = { showEqualizer = true },
                        onAddRemoteFlac = { showRemoteFlacDialog = true },
                        onClearCache = {
                            YouTubeStreamingRepository.clearArtworkCaches()
                            context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                            settingsMessage = "Temporary artwork and app cache cleared. Your playlists and imported music were kept."
                        },
                        statusMessage = settingsMessage
                    )
                }
            }

            if (page != HerPage.PLAYER && selectedTrackName != null) {
                MiniPlayer(
                    p = palette,
                    album = selectedAlbum,
                    isPlaying = isPlaying,
                    trackName = selectedTrackName,
                    artistName = selectedTrackArtist,
                    artworkUrl = selectedArtworkUrl,
                    spotifyUrl = selectedSpotifyUrl,
                    progress = progress,
                    onPlayPause = ::togglePlayback,
                    onOpen = { page = HerPage.PLAYER }
                )
            }

            BottomNavigation(palette, page) { page = it }
        }
    }

    if (showEqualizer) {
        val audioSessionId = prefs.getInt("audio_session_id", 0)
        BuiltInEqualizerDialog(
            p = palette,
            audioSessionId = audioSessionId,
            prefs = prefs,
            onDismiss = { showEqualizer = false }
        )
    }

    if (showRemoteFlacDialog) {
        RemoteFlacDialog(
            p = palette,
            onDismiss = { showRemoteFlacDialog = false },
            onPlay = { url, title, artist ->
                showRemoteFlacDialog = false
                runCatching { RemoteFlacSource.createTrack(url, title, artist) }
                    .onSuccess { track -> playOnline(track) }
                    .onFailure { error -> settingsMessage = error.message ?: "Could not add this FLAC stream." }
            }
        )
    }

    if (addTrackTarget != null) {
        val target = addTrackTarget!!
        AlertDialog(
            onDismissRequest = { addTrackTarget = null },
            containerColor = palette.elevated,
            title = { Text("Add song to playlist", color = palette.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(target.title, color = palette.muted, fontSize = 12.sp)
                    Text("Add to an existing playlist", color = palette.muted, fontSize = 10.sp)
                    playlists.forEach { playlist ->
                        TextButton(onClick = {
                            addTrackToPlaylist(playlist.id, target)
                            addTrackTarget = null
                        }) { Text("＋  ${playlist.name}", color = palette.accent) }
                    }
                    DividerLine(palette)
                    Text("Or create a new playlist", color = palette.muted, fontSize = 10.sp)
                    BasicTextField(
                        value = quickPlaylistName,
                        onValueChange = { quickPlaylistName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.ink, fontSize = 12.sp),
                        decorationBox = { inner -> Box { if (quickPlaylistName.isEmpty()) Text("Playlist name", color = palette.muted, fontSize = 11.sp); inner() } },
                        modifier = Modifier.fillMaxWidth().background(palette.card, RoundedCornerShape(10.dp)).padding(10.dp)
                    )
                    TextButton(onClick = {
                        if (quickPlaylistName.isNotBlank()) {
                            createPlaylist(quickPlaylistName)
                            playlists.lastOrNull()?.let { addTrackToPlaylist(it.id, target) }
                            quickPlaylistName = ""
                            addTrackTarget = null
                        }
                    }, enabled = quickPlaylistName.isNotBlank()) { Text("CREATE & ADD SONG", color = palette.accent) }
                }
            },
            confirmButton = { TextButton(onClick = { addTrackTarget = null }) { Text("Done", color = palette.ink) } }
        )
    }

    if (addAlbumTarget != null) {
        val target = addAlbumTarget!!
        AlertDialog(
            onDismissRequest = { addAlbumTarget = null },
            containerColor = palette.elevated,
            title = { Text("Add to a playlist", color = palette.ink, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.title, color = palette.muted, fontSize = 12.sp)
                    Text("Add to an existing playlist", color = palette.muted, fontSize = 10.sp)
                    playlists.forEach { playlist ->
                        TextButton(onClick = {
                            addAlbumToPlaylist(playlist.id, target.id)
                            addAlbumTarget = null
                        }) { Text("＋  ${playlist.name}", color = palette.accent) }
                    }
                    DividerLine(palette)
                    Text("Or create a new playlist", color = palette.muted, fontSize = 10.sp)
                    BasicTextField(
                        value = quickPlaylistName,
                        onValueChange = { quickPlaylistName = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.ink, fontSize = 12.sp),
                        decorationBox = { inner -> Box { if (quickPlaylistName.isEmpty()) Text("Playlist name", color = palette.muted, fontSize = 11.sp); inner() } },
                        modifier = Modifier.fillMaxWidth().background(palette.card, RoundedCornerShape(10.dp)).padding(10.dp)
                    )
                    TextButton(onClick = {
                        if (quickPlaylistName.isNotBlank()) {
                            createPlaylist(quickPlaylistName)
                            playlists.lastOrNull()?.let { addAlbumToPlaylist(it.id, target.id) }
                            quickPlaylistName = ""
                            addAlbumTarget = null
                        }
                    }, enabled = quickPlaylistName.isNotBlank()) { Text("CREATE & ADD ALBUM", color = palette.accent) }
                }
            },
            confirmButton = {
                TextButton(onClick = { addAlbumTarget = null }) {
                    Text("Done", color = palette.ink)
                }
            }
        )
    }
}

@Composable
private fun AppHeader(p: HerPalette, page: HerPage, onSettings: () -> Unit) {
    val heading = when (page) {
        HerPage.HOME -> "Home"
        HerPage.SEARCH -> "Search"
        HerPage.ALBUM -> "Album"
        HerPage.LIBRARY -> "Library"
        HerPage.PLAYER -> "Now playing"
        HerPage.LYRICS -> "Lyrics"
        HerPage.PLAYLISTS -> "Playlists"
        HerPage.REMINDERS -> "Reminders"
        HerPage.SETTINGS -> "Settings"
    }
    Row(
        modifier = Modifier.fillMaxWidth().background(p.background)
            .statusBarsPadding().padding(start = 20.dp, end = 18.dp, top = 10.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("H E R M U S I C", color = p.muted, fontSize = 9.sp,
                letterSpacing = 2.2.sp, fontWeight = FontWeight.Bold)
            Text(heading, color = p.ink, fontSize = 25.sp, fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp)
        }
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(p.card)
                .border(1.dp, p.line, CircleShape).clickable(onClick = onSettings),
            contentAlignment = Alignment.Center
        ) {
            Text("✿", color = p.accent, fontSize = 19.sp)
        }
    }
}

@Composable
private fun PageColumn(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp).padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        content = content
    )
}

@Composable
private fun SectionTitle(
    title: String,
    detail: String? = null,
    p: HerPalette,
    action: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = p.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp)
            if (detail != null) Text(detail, color = p.muted, fontSize = 10.sp)
        }
        if (action != null) {
            Text(action, color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(enabled = onAction != null) { onAction?.invoke() })
        }
    }
}

@Composable
private fun AlbumArtwork(album: MusicAlbum, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(album.artwork),
        contentDescription = "${album.title} album artwork",
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun AlbumCard(
    p: HerPalette,
    album: MusicAlbum,
    compact: Boolean,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(19.dp))
            .background(p.card)
            .border(1.dp, p.line.copy(alpha = 0.75f), RoundedCornerShape(19.dp))
            .padding(if (compact) 8.dp else 10.dp)
    ) {
        Box {
            AlbumArtwork(
                album,
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(13.dp))
                    .clickable(onClick = onOpen)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(7.dp)
                    .size(29.dp)
                    .clip(CircleShape)
                    .background(p.card.copy(alpha = 0.94f))
                    .border(1.dp, p.line, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("▶", color = p.accent, fontSize = 11.sp)
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            album.title,
            color = p.ink,
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(3.dp))

        Text(
            album.year + if (album.isLive) "  ·  Live" else "  ·  Studio",
            color = p.muted,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(p.accent.copy(alpha = 0.10f))
                .clickable(onClick = onAdd)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "＋  ADD TO PLAYLIST",
                color = p.accent,
                fontSize = 8.sp,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AlbumGrid(
    p: HerPalette,
    albums: List<MusicAlbum>,
    compact: Boolean,
    onOpen: (MusicAlbum) -> Unit,
    onAdd: (MusicAlbum) -> Unit
) {
    albums.chunked(2).forEach { pair ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.Top
        ) {
            pair.forEach { album ->
                AlbumCard(
                    p = p,
                    album = album,
                    compact = compact,
                    onOpen = { onOpen(album) },
                    onAdd = { onAdd(album) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(11.dp))
    }
}

@Composable
private fun HomePage(
    p: HerPalette,
    spotifyPrefs: SharedPreferences,
    world: HerWorld,
    compact: Boolean,
    showAccents: Boolean,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onAddAlbum: (MusicAlbum) -> Unit,
    onViewLibrary: () -> Unit,
    onSearch: () -> Unit,
    onPlaySuggestion: (String, String) -> Unit,
    onAddSuggestion: (String, String) -> Unit,
    onSearchArtist: (String) -> Unit,
    recentlyPlayed: List<OnlineTrack>,
    onPlayRecent: (OnlineTrack) -> Unit,
    onAddRecent: (OnlineTrack) -> Unit
) {
    val fallbackMostPlayed = listOf(
        "Cruel Summer" to "Last saved reference · Kworb",
        "Blank Space" to "Last saved reference · Kworb",
        "I Don't Wanna Live Forever" to "Last saved reference · Kworb",
        "Lover" to "Last saved reference · Kworb",
        "cardigan" to "Last saved reference · Kworb",
        "Anti-Hero" to "Last saved reference · Kworb",
        "Shake It Off" to "Last saved reference · Kworb",
        "Style" to "Last saved reference · Kworb",
        "august" to "Last saved reference · Kworb",
        "The Fate of Ophelia" to "Last saved reference · Kworb"
    )
    var liveRankings by remember { mutableStateOf<List<SpotifyRankedTrack>>(emptyList()) }
    var taylorArtworkPicks by remember { mutableStateOf<List<ArtistTrackPick>>(emptyList()) }
    var latestReleases by remember { mutableStateOf<List<ArtistTrackPick>>(emptyList()) }
    var liveArtistPicks by remember { mutableStateOf<Map<String, List<ArtistTrackPick>>>(emptyMap()) }
    var spotifyArtistProfiles by remember { mutableStateOf<Map<String, SpotifyArtistMetadata>>(emptyMap()) }
    var spotifyArtistPicks by remember { mutableStateOf<Map<String, List<ArtistTrackPick>>>(emptyMap()) }
    var catalogueRefreshComplete by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val loaded = coroutineScope {
            val rankingsJob = async(Dispatchers.IO) { runCatching { YouTubeStreamingRepository.fetchTaylorSpotifyRankings(100) }.getOrDefault(emptyList()) }
            val taylorArtJob = async(Dispatchers.IO) { runCatching { YouTubeStreamingRepository.fetchArtistSongPicks("Taylor Swift", 20) }.getOrDefault(emptyList()) }
            val releasesJob = async(Dispatchers.IO) { runCatching { YouTubeStreamingRepository.fetchArtistReleases("Taylor Swift", 12) }.getOrDefault(emptyList()) }
            val otherArtistsJob = async(Dispatchers.IO) {
                coroutineScope {
                    listOf("Olivia Rodrigo", "Sabrina Carpenter", "Gracie Abrams").map { artist ->
                        async(Dispatchers.IO) {
                            artist to runCatching {
                                YouTubeStreamingRepository.fetchArtistSongPicks(artist, 4)
                            }.getOrDefault(emptyList())
                        }
                    }.awaitAll().toMap()
                }
            }
            listOf(rankingsJob.await(), taylorArtJob.await(), releasesJob.await(), otherArtistsJob.await())
        }
        @Suppress("UNCHECKED_CAST")
        liveRankings = loaded[0] as List<SpotifyRankedTrack>
        @Suppress("UNCHECKED_CAST")
        taylorArtworkPicks = loaded[1] as List<ArtistTrackPick>
        @Suppress("UNCHECKED_CAST")
        latestReleases = loaded[2] as List<ArtistTrackPick>
        @Suppress("UNCHECKED_CAST")
        liveArtistPicks = loaded[3] as Map<String, List<ArtistTrackPick>>
        if (SpotifyMetadataRepository.isConnected(spotifyPrefs)) {
            val artistNames = listOf("Taylor Swift", "Olivia Rodrigo", "Sabrina Carpenter", "Gracie Abrams")
            val catalogues = coroutineScope {
                artistNames.map { artist ->
                    async(Dispatchers.IO) {
                        artist to runCatching {
                            SpotifyMetadataRepository.searchCatalog(spotifyPrefs, "artist:$artist", 10)
                        }.getOrNull()
                    }
                }.awaitAll().toMap()
            }
            spotifyArtistProfiles = catalogues.mapNotNull { (artist, catalogue) ->
                val profile = catalogue?.artists?.firstOrNull { it.name.equals(artist, ignoreCase = true) }
                if (profile != null) artist to profile else null
            }.toMap()
            spotifyArtistPicks = catalogues.mapNotNull { (artist, catalogue) ->
                val picks = catalogue?.tracks.orEmpty()
                    .filter { track -> track.artistNames.split(",").any { it.trim().equals(artist, ignoreCase = true) } }
                    .map { track ->
                        ArtistTrackPick(
                            title = track.title,
                            artworkUrl = track.albumImageUrl,
                            releaseDate = track.releaseDate,
                            albumTitle = track.albumTitle,
                            artistName = artist,
                            spotifyUrl = track.spotifyUrl
                        )
                    }
                if (picks.isNotEmpty()) artist to picks else null
            }.toMap()
        }
        catalogueRefreshComplete = true
    }
    val artworkFor: (String) -> String? = { title ->
        taylorArtworkPicks.firstOrNull { it.title.equals(title, ignoreCase = true) }?.artworkUrl
    }
    val recentReleases = latestReleases.filter { release ->
        val releaseDate = release.releaseDate?.take(10)
        releaseDate != null && runCatching {
            java.time.LocalDate.parse(releaseDate) >= java.time.LocalDate.now().minusDays(365)
        }.getOrDefault(false)
    }.take(8)

    PageColumn {
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painter = painterResource(R.drawable.taylor_home_portrait), contentDescription = "Taylor Swift",
                contentScale = ContentScale.Crop, modifier = Modifier.size(68.dp).clip(CircleShape).border(2.dp, p.accent, CircleShape))
            Column {
                Text("THE TAYLOR SWIFT EDIT", color = p.accent, fontSize = 9.sp,
                    letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                Text("Taylor, on repeat.", color = p.ink, fontSize = 25.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
            }
        }
        Text("Real tracks and attributed data snapshots. Sources are dated below.", color = p.muted,
            fontSize = 12.sp, lineHeight = 17.sp)
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(p.card).border(1.dp, p.line, RoundedCornerShape(18.dp))
                .clickable(onClick = onSearch).padding(horizontal = 15.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⌕", color = p.accent, fontSize = 22.sp)
            Spacer(Modifier.width(10.dp))
            Text("Search Taylor songs, albums and eras", color = p.muted, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("↗", color = p.muted, fontSize = 16.sp)
        }
        Spacer(Modifier.height(9.dp))
        ArtistBrowseRow(
            p, "Taylor Swift",
            spotifyArtistProfiles["Taylor Swift"]?.imageUrl,
            spotifyArtistProfiles["Taylor Swift"]?.spotifyUrl
        ) { onSearchArtist("Taylor Swift") }

        Spacer(Modifier.height(23.dp))
        SectionTitle("Recently played", "Your latest listening · saved on this device", p)
        Spacer(Modifier.height(8.dp))
        if (recentlyPlayed.isEmpty()) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(p.card)
                .border(1.dp, p.line, RoundedCornerShape(15.dp)).padding(14.dp)) {
                Text("Nothing played yet. Start a song and it will appear here.", color = p.muted, fontSize = 11.sp)
            }
        } else {
            recentlyPlayed.take(8).forEachIndexed { index, track ->
                OnlineTrackRow(p, track, onClick = { onPlayRecent(track) }, onAdd = { onAddRecent(track) })
            }
        }

        Spacer(Modifier.height(25.dp))
        SectionTitle("Popular Taylor songs", "Fan favourites · refreshed when Home opens", p)
        Spacer(Modifier.height(9.dp))
        val displayedRankings = liveRankings.take(10)
        if (displayedRankings.isNotEmpty()) {
            displayedRankings.forEachIndexed { index, item ->
                TaylorSongRow(p, index + 1, item.title,
                    "Taylor Swift · Popular", artworkFor(item.title), onAdd = { onAddSuggestion(item.title, "Taylor Swift") }) {
                    onPlaySuggestion(item.title, "Taylor Swift")
                }
            }
        } else {
            fallbackMostPlayed.forEachIndexed { index, item ->
                TaylorSongRow(p, index + 1, item.first, item.second, artworkFor(item.first), onAdd = { onAddSuggestion(item.first, "Taylor Swift") }) { onPlaySuggestion(item.first, "Taylor Swift") }
            }
            Text(if (catalogueRefreshComplete) "Live chart could not be reached; showing the bundled reference list." else "Refreshing the current chart…",
                color = p.muted, fontSize = 9.sp, modifier = Modifier.padding(top = 5.dp))
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("New releases", "Recent catalogue entries and release dates · Apple Search", p)
        Spacer(Modifier.height(9.dp))
        if (recentReleases.isNotEmpty()) {
            recentReleases.forEachIndexed { index, release ->
                ArtistSuggestionRow(p, "Taylor Swift", release.title, index + 1, release.artworkUrl) {
                    onPlaySuggestion(release.title, "Taylor Swift")
                }
                Text(listOfNotNull(release.albumTitle, release.releaseDate?.take(10)).joinToString(" · "),
                    color = p.muted, fontSize = 8.sp, modifier = Modifier.padding(start = 61.dp, bottom = 3.dp))
            }
        } else {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
                .background(p.card).border(1.dp, p.line, RoundedCornerShape(17.dp)).padding(14.dp)) {
                Text(if (catalogueRefreshComplete) "No recent release dates were returned by the catalogue search. This is not a confirmation that no release exists." else "Checking the current catalogue…",
                    color = p.muted, fontSize = 10.sp)
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("Underrated deep cuts", "Hidden gems worth another listen", p)
        Spacer(Modifier.height(8.dp))
        val underrated = liveRankings.drop(40).take(6)
        if (underrated.isNotEmpty()) {
            underrated.forEachIndexed { index, item ->
                TaylorSongRow(p, index + 41, item.title,
                    "Taylor Swift · Popular", artworkFor(item.title), onAdd = { onAddSuggestion(item.title, "Taylor Swift") }) {
                    onPlaySuggestion(item.title, "Taylor Swift")
                }
            }
        } else {
            listOf("right where you left me", "I Did Something Bad", "mirrorball", "this is me trying", "Call It What You Want")
                .forEachIndexed { index, title -> TaylorSongRow(p, index + 1, title, "Curated deep-cut pick", artworkFor(title), onAdd = { onAddSuggestion(title, "Taylor Swift") }) { onPlaySuggestion(title, "Taylor Swift") } }
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("More artists to explore", "Catalogue picks refreshed when Home opens · Apple Search", p)
        Spacer(Modifier.height(9.dp))
        val otherArtistPicks = listOf(
            "Olivia Rodrigo" to listOf("vampire", "drivers license", "good 4 u", "deja vu"),
            "Sabrina Carpenter" to listOf("Espresso", "Please Please Please", "Feather", "Nonsense"),
            "Gracie Abrams" to listOf("That's So True", "I Love You, I'm Sorry", "Risk", "I miss you, I'm sorry")
        )
        otherArtistPicks.forEach { (artist, fallbackSongs) ->
            val spotifyProfile = spotifyArtistProfiles[artist]
            ArtistBrowseRow(
                p, artist,
                spotifyImageUrl = spotifyProfile?.imageUrl,
                spotifyUrl = spotifyProfile?.spotifyUrl
            ) { onSearchArtist(artist) }
            val spotifyPicks = spotifyArtistPicks[artist].orEmpty()
            val cataloguePicks = liveArtistPicks[artist].orEmpty()
            val songs = when {
                spotifyPicks.isNotEmpty() -> spotifyPicks
                cataloguePicks.isNotEmpty() -> cataloguePicks
                else -> fallbackSongs.map { title -> ArtistTrackPick(title, null, artistName = artist) }
            }
            songs.take(6).forEachIndexed { index, song ->
                ArtistSuggestionRow(
                    p, artist, song.title, index + 1, song.artworkUrl,
                    spotifyUrl = song.spotifyUrl
                ) { onPlaySuggestion(song.title, artist) }
            }
            Spacer(Modifier.height(7.dp))
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle("Explore her eras", "Browse the complete album collection", p, "LIBRARY", onViewLibrary)
        Spacer(Modifier.height(11.dp))
        AlbumGrid(p, studioAlbums, compact, onOpenAlbum, onAddAlbum)
    }
}

@Composable
private fun ArtistBrowseRow(
    p: HerPalette,
    artist: String,
    spotifyImageUrl: String? = null,
    spotifyUrl: String? = null,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    // Use the user's supplied Taylor portrait only in the Taylor Swift browse card.
    // Other artist portraits keep their existing assets; this photo is not repeated elsewhere.
    val localArtistPortrait = when (artist) {
        "Taylor Swift" -> R.drawable.taylor_diaya_browse_portrait
        "Olivia Rodrigo" -> R.drawable.artist_olivia_rodrigo
        "Sabrina Carpenter" -> R.drawable.artist_sabrina_carpenter
        "Gracie Abrams" -> R.drawable.artist_gracie_abrams
        else -> 0
    }
    var artistImage by remember(artist, spotifyImageUrl) { mutableStateOf(spotifyImageUrl) }
    LaunchedEffect(artist, spotifyImageUrl) {
        if (localArtistPortrait != 0) {
            artistImage = null
        } else if (spotifyImageUrl.isNullOrBlank()) {
            artistImage = withContext(Dispatchers.IO) {
                runCatching { YouTubeStreamingRepository.fetchArtistImage(artist) }.getOrNull()
            }
        } else artistImage = spotifyImageUrl
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .clip(RoundedCornerShape(17.dp)).background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(17.dp))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (localArtistPortrait != 0) {
            Image(painter = painterResource(localArtistPortrait), contentDescription = "$artist artist photo",
                contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(CircleShape)
                    .border(2.dp, p.accent.copy(alpha = 0.75f), CircleShape))
        } else if (artistImage != null) {
            AsyncImage(model = artistImage, contentDescription = "$artist artist photo",
                contentScale = ContentScale.Crop, filterQuality = FilterQuality.High,
                modifier = Modifier.size(52.dp).clip(CircleShape))
        } else {
            Box(Modifier.size(52.dp).clip(CircleShape).background(Brush.linearGradient(p.gradient)),
                contentAlignment = Alignment.Center) {
                Text(artist.firstOrNull()?.uppercase() ?: "♪", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(artist, color = p.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("Explore songs and albums", color = p.muted, fontSize = 10.sp)
            if (!spotifyUrl.isNullOrBlank()) {
                Text("Spotify ↗", color = Color(0xFF1DB954), fontSize = 9.sp,
                    modifier = Modifier.clickable {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(spotifyUrl))) }
                    })
            }
        }
        Text("›", color = p.accent, fontSize = 24.sp)
    }
}

@Composable
private fun ArtistSuggestionRow(
    p: HerPalette,
    artist: String,
    title: String,
    rank: Int,
    suppliedArtworkUrl: String? = null,
    spotifyUrl: String? = null,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var artworkUrl by remember(artist, title, suppliedArtworkUrl) { mutableStateOf(suppliedArtworkUrl) }
    var artistImage by remember(artist) { mutableStateOf<String?>(null) }
    LaunchedEffect(artist, title, suppliedArtworkUrl) {
        val images = withContext(Dispatchers.IO) {
            val trackImage = suppliedArtworkUrl ?: runCatching { YouTubeStreamingRepository.fetchTrackArtwork(title, artist) }.getOrNull()
            val portrait = runCatching { YouTubeStreamingRepository.fetchArtistImage(artist) }.getOrNull()
            trackImage to portrait
        }
        artworkUrl = images.first
        artistImage = images.second
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 3.dp, bottom = 3.dp)
            .clip(RoundedCornerShape(13.dp)).background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val image = artworkUrl ?: artistImage
        if (image != null) {
            AsyncImage(model = image, contentDescription = "$title artwork",
                contentScale = ContentScale.Crop, modifier = Modifier.size(43.dp).clip(RoundedCornerShape(9.dp)))
        } else {
            Box(Modifier.size(43.dp).clip(RoundedCornerShape(9.dp)).background(Brush.linearGradient(p.gradient)),
                contentAlignment = Alignment.Center) {
                Text("♫", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artist, color = p.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!spotifyUrl.isNullOrBlank()) {
                Text("Spotify ↗", color = Color(0xFF1DB954), fontSize = 8.sp,
                    modifier = Modifier.clickable {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(spotifyUrl))) }
                    })
            }
        }
        Text("▶", color = p.accent, fontSize = 14.sp)
    }
}

@Composable
private fun TaylorSongRow(
    p: HerPalette,
    rank: Int,
    title: String,
    detail: String,
    artworkUrl: String? = null,
    onAdd: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val likedPrefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    val likedKey = "catalogue:Taylor Swift::$title"
    var isLiked by remember(title) { mutableStateOf(likedPrefs.getStringSet("liked_track_ids", emptySet()).orEmpty().contains(likedKey)) }
    var resolvedArtwork by remember(title, artworkUrl) { mutableStateOf(artworkUrl) }
    LaunchedEffect(title, artworkUrl) {
        if (artworkUrl.isNullOrBlank()) {
            resolvedArtwork = withContext(Dispatchers.IO) {
                runCatching { YouTubeStreamingRepository.fetchTrackArtwork(title, "Taylor Swift") }.getOrNull()
            }
        } else resolvedArtwork = artworkUrl
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp)).background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(rank.toString().padStart(2, '0'), color = p.accent, fontSize = 12.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.width(25.dp))
        if (!resolvedArtwork.isNullOrBlank()) {
            AsyncImage(model = resolvedArtwork, contentDescription = "$title album artwork",
                contentScale = ContentScale.Crop, modifier = Modifier.size(43.dp).clip(RoundedCornerShape(8.dp)))
        } else {
            Image(painter = painterResource(songArtworkResource(title)), contentDescription = "$title album artwork",
                contentScale = ContentScale.Crop, modifier = Modifier.size(43.dp).clip(RoundedCornerShape(8.dp)))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = p.muted, fontSize = 9.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(if (isLiked) "♥" else "♡", color = if (isLiked) p.accent else p.muted, fontSize = 18.sp,
            modifier = Modifier.clickable {
                isLiked = !isLiked
                val updated = likedPrefs.getStringSet("liked_track_ids", emptySet()).orEmpty().toMutableSet()
                if (isLiked) updated.add(likedKey) else updated.remove(likedKey)
                likedPrefs.edit().putStringSet("liked_track_ids", updated).apply()
            }.padding(horizontal = 6.dp))
        if (onAdd != null) Text("⋮", color = p.accent, fontSize = 22.sp,
            modifier = Modifier.clickable(onClick = onAdd).padding(horizontal = 5.dp))
        Text("▶", color = p.accent, fontSize = 15.sp, modifier = Modifier.padding(start = 5.dp))
    }
}

@Composable
private fun SearchField(p: HerPalette, value: String, onValue: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(p.card)
            .border(1.dp, p.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(horizontal = 15.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("⌕", color = p.accent, fontSize = 24.sp)
        Spacer(Modifier.width(11.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text("Search songs, artists, albums...", color = p.muted, fontSize = 12.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValue,
                singleLine = true,
                textStyle = TextStyle(color = p.ink, fontSize = 13.sp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(27.dp)
                    .clip(CircleShape)
                    .background(p.accent.copy(alpha = 0.12f))
                    .clickable { onValue("") },
                contentAlignment = Alignment.Center
            ) {
                Text("×", color = p.accent, fontSize = 17.sp)
            }
        }
    }
}

@Composable
private fun SearchPage(
    p: HerPalette,
    query: String,
    onQuery: (String) -> Unit,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onAddAlbum: (MusicAlbum) -> Unit,
    onlineResults: List<OnlineTrack>,
    isOnlineSearching: Boolean,
    onlineSearchError: String?,
    onSearchOnline: (String) -> Unit,
    onPlayOnline: (OnlineTrack) -> Unit,
    onAddTrack: (OnlineTrack) -> Unit
) {
    var selectedCollection by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(query) {
        if (query.isBlank()) {
            onSearchOnline("")
        } else {
            delay(550)
            onSearchOnline(query)
        }
    }
    PageColumn {
        Spacer(Modifier.height(3.dp))
        Text("YOUR MUSIC, YOUR MOMENT", color = p.accent, fontSize = 9.sp,
            letterSpacing = 1.7.sp, fontWeight = FontWeight.Bold)
        Text("Find your favourite.", color = p.ink, fontSize = 28.sp,
            fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
        Text("Search across every era and release.", color = p.muted,
            fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
        SearchField(p, query, onQuery)
        Spacer(Modifier.height(18.dp))

        if (query.isBlank()) {
            if (selectedCollection == null) {
                SectionTitle("Browse by collection", "Open a real album collection", p)
                Spacer(Modifier.height(9.dp))
                BrowseRow(p, "Studio albums", "${studioAlbums.size} releases", "♫") { selectedCollection = "Studio albums" }
                BrowseRow(p, "Official live albums", "${liveAlbums.size} performances", "◉") { selectedCollection = "Official live albums" }
                BrowseRow(p, "The 2020s", "folklore to The Life of a Showgirl", "✧") { selectedCollection = "The 2020s" }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("‹  COLLECTIONS", color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { selectedCollection = null }.padding(vertical = 8.dp))
                }
                val collectionAlbums = when (selectedCollection) {
                    "Studio albums" -> studioAlbums
                    "Official live albums" -> liveAlbums
                    else -> studioAlbums.filter { it.year >= "2020" }
                }
                SectionTitle(selectedCollection ?: "Collection", "${collectionAlbums.size} albums", p)
                Spacer(Modifier.height(10.dp))
                AlbumGrid(p, collectionAlbums, false, onOpenAlbum, onAddAlbum)
            }
        } else {
            SectionTitle("Search results", "Songs from your enabled music sources", p)
            Spacer(Modifier.height(9.dp))
            when {
                isOnlineSearching -> Text(
                    "Searching online…",
                    color = p.muted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                onlineSearchError != null -> EmptyPanel(
                    p,
                    "Online search unavailable",
                    onlineSearchError
                )
                onlineResults.isEmpty() -> Text(
                    "No online results found. Try another song or artist.",
                    color = p.muted,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                else -> onlineResults.forEach { track ->
                    OnlineTrackRow(p, track, onClick = { onPlayOnline(track) }, onAdd = { onAddTrack(track) }, loadFallbackArtwork = false)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun formatTrackDuration(seconds: Long): String {
    if (seconds <= 0L) return ""
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun OnlineTrackRow(
    p: HerPalette,
    track: OnlineTrack,
    onClick: () -> Unit,
    onAdd: (() -> Unit)? = null,
    onLikeChanged: ((Boolean) -> Unit)? = null,
    loadFallbackArtwork: Boolean = true
) {
    val context = LocalContext.current
    val likedPrefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var isLiked by remember(track.videoId) {
        mutableStateOf(likedPrefs.getStringSet("liked_track_ids", emptySet()).orEmpty().contains(track.videoId))
    }
    var fallbackArtwork by remember(track.videoId) { mutableStateOf<String?>(null) }
    LaunchedEffect(track.videoId, track.artworkUrl, loadFallbackArtwork) {
        if (loadFallbackArtwork && track.artworkUrl.isNullOrBlank()) {
            fallbackArtwork = withContext(Dispatchers.IO) {
                runCatching { YouTubeStreamingRepository.fetchTrackArtwork(track.title, track.uploader) }.getOrNull()
                    ?: if (track.uploader.equals("Artist unavailable", true) || track.uploader.equals("Unknown artist", true)) null
                       else runCatching { YouTubeStreamingRepository.fetchArtistImage(track.uploader) }.getOrNull()
            }
        } else fallbackArtwork = null
    }
    val displayArtwork = track.artworkUrl ?: fallbackArtwork
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp)).background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (displayArtwork != null) {
            AsyncImage(
                model = displayArtwork,
                contentDescription = "${track.title} artwork",
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(11.dp))
            )
        } else {
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(11.dp))
                .background(Brush.linearGradient(p.gradient)), contentAlignment = Alignment.Center) {
                Text("♫", color = Color.White, fontSize = 22.sp)
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val providerName = when {
                EchoLosslessRepository.isTrack(track) -> "Echo"
                MonochromeRepository.isTrack(track) -> "Monochrome"
                else -> "YouTube Music"
            }
            Text(providerName, color = p.accent, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp, maxLines = 1)
            Text(track.title, color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(track.uploader, formatTrackDuration(track.durationSeconds))
                    .filter { it.isNotBlank() }.joinToString(" · "),
                color = p.muted, fontSize = 10.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!track.spotifyUrl.isNullOrBlank()) {
                Text("Metadata by Spotify · Open ↗", color = Color(0xFF1DB954), fontSize = 8.sp,
                    modifier = Modifier.clickable {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(track.spotifyUrl))) }
                    })
            }
        }
        Text(if (isLiked) "♥" else "♡", color = if (isLiked) p.accent else p.muted,
            fontSize = 19.sp, modifier = Modifier.clickable {
                isLiked = !isLiked
                saveLikedTrack(likedPrefs, track, isLiked)
                onLikeChanged?.invoke(isLiked)
            }.padding(horizontal = 7.dp))
        if (onAdd != null) {
            Text("⋮", color = p.accent, fontSize = 22.sp,
                modifier = Modifier.clickable(onClick = onAdd).padding(horizontal = 7.dp))
        }
        Text("▶", color = p.accent, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 5.dp))
    }
}

private fun formatClock(milliseconds: Long): String {
    val seconds = (milliseconds.coerceAtLeast(0L) / 1000L)
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

@Composable
private fun BrowseRow(
    p: HerPalette,
    title: String,
    subtitle: String,
    symbol: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.linearGradient(p.gradient)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                symbol,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.width(13.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                title,
                color = p.ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                color = p.muted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            "›",
            color = p.accent,
            fontSize = 25.sp,
            fontWeight = FontWeight.Light
        )
    }
}

@Composable
private fun AlbumDetailPage(
    p: HerPalette,
    album: MusicAlbum,
    tracks: List<OnlineTrack>,
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPlayAll: (List<OnlineTrack>) -> Unit,
    onPlayTrack: (List<OnlineTrack>, Int) -> Unit,
    onAddTrack: (OnlineTrack) -> Unit,
    onAddAlbum: () -> Unit
) {
    PageColumn {
        Text("‹  BACK", color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AlbumArtwork(album, Modifier.size(118.dp).clip(RoundedCornerShape(16.dp)))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(if (album.isLive) "LIVE ALBUM" else "STUDIO ALBUM", color = p.accent,
                    fontSize = 8.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                Text(album.title, color = p.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text("Taylor Swift · ${album.year}", color = p.muted, fontSize = 10.sp)
                Text(album.releaseInfo, color = p.muted, fontSize = 9.sp, lineHeight = 12.sp)
            }
        }
        Spacer(Modifier.height(15.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(p.accent)
                .clickable(enabled = tracks.isNotEmpty()) { onPlayAll(tracks) }.padding(vertical = 12.dp),
                contentAlignment = Alignment.Center) {
                Text("▶  PLAY ALBUM", color = Color(0xFF24171D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.clip(RoundedCornerShape(12.dp)).background(p.card)
                .border(1.dp, p.line, RoundedCornerShape(12.dp)).clickable(onClick = onAddAlbum)
                .padding(horizontal = 15.dp, vertical = 12.dp)) {
                Text("＋ PLAYLIST", color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(18.dp))
        SectionTitle("Album tracks", if (tracks.isEmpty()) "Catalogue tracklist" else "${tracks.size} playable tracks", p)
        Spacer(Modifier.height(8.dp))
        when {
            loading -> Text("Loading the official catalogue tracklist and matching playable songs…",
                color = p.muted, fontSize = 11.sp, lineHeight = 16.sp)
            error != null -> {
                EmptyPanel(p, "Tracklist unavailable", error)
                Text("RETRY", color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onRetry).padding(vertical = 10.dp))
            }
            tracks.isEmpty() -> EmptyPanel(p, "No tracks found", "This album could not be matched to playable catalogue entries.")
            else -> tracks.forEachIndexed { index, track ->
                OnlineTrackRow(p, track,
                    onClick = { onPlayTrack(tracks, index) },
                    onAdd = { onAddTrack(track) })
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Track metadata is sourced from Apple's public catalogue. Playback is resolved separately through the linked YouTube Music source.",
            color = p.muted, fontSize = 9.sp, lineHeight = 13.sp)
    }
}

@Composable
private fun LibraryPage(
    p: HerPalette,
    tab: String,
    onTab: (String) -> Unit,
    playlists: List<UserPlaylist>,
    localTracks: List<OnlineTrack>,
    likedTracks: List<OnlineTrack>,
    onUnlikeTrack: (OnlineTrack) -> Unit,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onAddAlbum: (MusicAlbum) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onImportLocal: () -> Unit,
    onSearchArtist: (String) -> Unit,
    onPlayTrack: (OnlineTrack) -> Unit,
    onAddTrack: (OnlineTrack) -> Unit
) {
    PageColumn {
        Spacer(Modifier.height(3.dp))
        Text("YOUR COLLECTION", color = p.accent, fontSize = 9.sp,
            letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold)
        Text("Your library", color = p.ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("A home for every album and live memory.", color = p.muted, fontSize = 11.sp)
        Spacer(Modifier.height(13.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            listOf("All", "Liked", "Studio", "Live", "Artists", "Playlists", "Offline").forEach { label ->
                FilterChip(p, label, selected = tab == label) { onTab(label) }
            }
        }
        Spacer(Modifier.height(17.dp))

        when (tab) {
            "Liked" -> {
                SectionTitle("Liked songs", "${likedTracks.size} saved songs", p)
                Spacer(Modifier.height(10.dp))
                if (likedTracks.isEmpty()) {
                    EmptyPanel(p, "No liked songs yet", "Tap the heart on any song to save it here. Your liked songs stay on this device.")
                } else {
                    likedTracks.forEach { track ->
                        OnlineTrackRow(p, track, onClick = { onPlayTrack(track) }, onAdd = { onAddTrack(track) },
                            onLikeChanged = { onUnlikeTrack(track) })
                    }
                }
            }
            "All" -> {
                SectionTitle("Studio albums", "${studioAlbums.size} albums", p)
                Spacer(Modifier.height(10.dp))
                AlbumGrid(p, studioAlbums, false, onOpenAlbum, onAddAlbum)
                SectionTitle("Live releases", "${liveAlbums.size} albums", p)
                Spacer(Modifier.height(10.dp))
                AlbumGrid(p, liveAlbums, false, onOpenAlbum, onAddAlbum)
            }
            "Studio" -> {
                SectionTitle("Studio albums", "Original release dates with Taylor's Version notes", p)
                Spacer(Modifier.height(10.dp))
                AlbumGrid(p, studioAlbums, false, onOpenAlbum, onAddAlbum)
            }
            "Live" -> {
                SectionTitle("Official live albums", "Four live releases", p)
                Spacer(Modifier.height(10.dp))
                AlbumGrid(p, liveAlbums, false, onOpenAlbum, onAddAlbum)
            }
            "Artists" -> {
                SectionTitle("Artists", "Your artist collection", p)
                Spacer(Modifier.height(10.dp))
                listOf("Taylor Swift", "Olivia Rodrigo", "Sabrina Carpenter", "Gracie Abrams").forEach { artist ->
                    ArtistBrowseRow(p, artist) { onSearchArtist(artist) }
                }
            }
            "Playlists" -> {
                SectionTitle("Your playlists", "${playlists.size} saved playlists", p)
                Spacer(Modifier.height(10.dp))
                if (playlists.isEmpty()) {
                    EmptyPanel(p, "Your first playlist is waiting", "Open Playlists to create a collection of your own.")
                } else {
                    playlists.forEach { playlist ->
                        PlaylistSummary(p, playlist, onClick = { onOpenPlaylist(playlist.id) })
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            "Offline" -> {
                SectionTitle("On-device music", "Audio copied to this device for offline playback", p)
                Spacer(Modifier.height(9.dp))
                SettingActionRow(p, "IMPORT AUDIO FILES", "Import FLAC for lossless playback, or other audio files for offline listening") {
                    onImportLocal()
                }
                Spacer(Modifier.height(8.dp))
                if (localTracks.isEmpty()) {
                    EmptyPanel(p, "No offline music yet", "Choose audio files you own or are allowed to use. HerMusic copies them into app storage so they remain available offline and can be added to playlists.")
                } else {
                    localTracks.forEach { track ->
                        OnlineTrackRow(p, track, onClick = { onPlayTrack(track) }, onAdd = { onAddTrack(track) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChip(p: HerPalette, label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) p.elevated else p.card, label = "filterChip")
    Box(
        modifier = Modifier.clip(RoundedCornerShape(30.dp)).background(bg)
            .border(1.dp, if (selected) p.accent.copy(alpha = 0.55f) else p.line, RoundedCornerShape(30.dp))
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(label, color = if (selected) p.accent else p.muted, fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun PlaylistSummary(p: HerPalette, playlist: UserPlaylist, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp))
            .background(Brush.linearGradient(p.gradient)), contentAlignment = Alignment.Center) {
            Text("♫", color = Color.White, fontSize = 23.sp)
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(playlist.name, color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text("${playlist.tracks.size} songs · ${playlist.albumIds.size} albums", color = p.muted, fontSize = 10.sp)
        }
        Text("›", color = p.muted, fontSize = 22.sp)
    }
}

@Composable
private fun MiniPlayer(
    p: HerPalette,
    album: MusicAlbum,
    isPlaying: Boolean,
    trackName: String?,
    artistName: String?,
    artworkUrl: String?,
    spotifyUrl: String?,
    progress: Float,
    onPlayPause: () -> Unit,
    onOpen: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(20.dp)).background(p.elevated)
            .border(1.dp, p.line, RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen).padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (artworkUrl != null) {
                AsyncImage(artworkUrl, contentDescription = "Current track artwork",
                    contentScale = ContentScale.Crop, filterQuality = FilterQuality.High,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
            } else {
                AlbumArtwork(album, Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(trackName ?: album.title, color = p.ink, fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artistName ?: "YouTube Music", color = p.muted, fontSize = 9.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!spotifyUrl.isNullOrBlank()) {
                    Text("Spotify ↗", color = Color(0xFF1DB954), fontSize = 8.sp,
                        modifier = Modifier.clickable {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(spotifyUrl))) }
                        })
                }
            }
            Text(if (isPlaying) "Ⅱ" else "▶", color = p.ink, fontSize = 18.sp,
                modifier = Modifier.clickable(onClick = onPlayPause).padding(horizontal = 8.dp))
        }
        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).clip(CircleShape).background(p.line)) {
            Box(modifier = Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(p.accent))
        }
    }
}

@Composable
private fun BottomNavigation(p: HerPalette, page: HerPage, onSelect: (HerPage) -> Unit) {
    val tabs = listOf(
        Triple(HerPage.HOME, "⌂", "Home"),
        Triple(HerPage.SEARCH, "⌕", "Search"),
        Triple(HerPage.LIBRARY, "▤", "Library"),
        Triple(HerPage.PLAYLISTS, "♫", "Playlists")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(p.surface)
            .navigationBarsPadding()
            .border(width = 0.5.dp, color = p.line)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { (target, symbol, label) ->
            val selected = page == target ||
                (target == HerPage.LIBRARY &&
                 page in listOf(HerPage.LYRICS, HerPage.REMINDERS, HerPage.SETTINGS))

            val tint by animateColorAsState(
                if (selected) p.accent else p.muted,
                label = "navTint"
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) p.accent.copy(alpha = 0.10f) else Color.Transparent)
                    .clickable { onSelect(target) }
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    symbol,
                    color = tint,
                    fontSize = 21.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )

                Text(
                    label,
                    color = tint,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )

                Box(
                    modifier = Modifier
                        .width(if (selected) 17.dp else 5.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(if (selected) p.accent else Color.Transparent)
                )
            }
        }
    }
}

@Composable
private fun PlayerWaveform(
    progress: Float,
    palette: HerPalette,
    modifier: Modifier = Modifier
) {
    // Lightweight waveform timeline; no microphone permission or audio Visualizer needed.
    val heights = remember {
        List(88) { index ->
            (0.20f + 0.80f * kotlin.math.abs(kotlin.math.sin(index * 0.19f)) *
                (0.62f + 0.38f * kotlin.math.abs(kotlin.math.cos(index * 0.071f)))).coerceIn(0.12f, 1f)
        }
    }
    Canvas(modifier) {
        val step = size.width / heights.size
        val barWidth = (step * 0.58f).coerceAtLeast(1.dp.toPx())
        val centerY = size.height / 2f
        val maxHeight = size.height * 0.82f
        heights.forEachIndexed { index, value ->
            val x = index * step + (step - barWidth) / 2f
            val h = maxHeight * value
            val active = index.toFloat() / heights.size <= progress.coerceIn(0f, 1f)
            val warm = index < heights.size * 0.58f
            val color = when {
                active && warm -> Color(0xFFFF8A45)
                active -> Color(0xFFFFD1B0)
                warm -> Color(0xFFB85F36).copy(alpha = 0.42f)
                else -> palette.muted.copy(alpha = 0.42f)
            }
            drawRoundRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(x, centerY - h / 2f),
                size = androidx.compose.ui.geometry.Size(barWidth, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
            )
        }
        val markerX = size.width * progress.coerceIn(0f, 1f)
        drawLine(
            color = Color.White.copy(alpha = 0.76f),
            start = androidx.compose.ui.geometry.Offset(markerX, centerY - maxHeight * 0.52f),
            end = androidx.compose.ui.geometry.Offset(markerX, centerY + maxHeight * 0.52f),
            strokeWidth = 1.dp.toPx()
        )
    }
}

@Composable
private fun PlayerPage(
    p: HerPalette,
    album: MusicAlbum,
    isPlaying: Boolean,
    progress: Float,
    trackName: String?,
    sourceLabel: String,
    artistName: String?,
    artworkUrl: String?,
    spotifyUrl: String?,
    currentTrack: OnlineTrack?,
    onAddCurrentTrack: () -> Unit,
    onToggleLike: (OnlineTrack, Boolean) -> Unit,
    positionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    audioQualityLabel: String,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onProgress: (Float) -> Unit,
    onLyrics: () -> Unit,
    onEqualizer: () -> Unit
) {
    val context = LocalContext.current
    val likedPrefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var isCurrentTrackLiked by remember(currentTrack?.videoId) {
        mutableStateOf(currentTrack?.videoId?.let { likedPrefs.getStringSet("liked_track_ids", emptySet()).orEmpty().contains(it) } ?: false)
    }
    val artworkTransition = rememberInfiniteTransition(label = "lover-player-artwork")
    val artworkScale by artworkTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "artwork-pulse"
    )

    PageColumn(modifier = Modifier
        .background(Brush.verticalGradient(listOf(p.background, p.surface, p.background)))) {
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("NOW PLAYING", color = p.muted, fontSize = 10.sp,
                letterSpacing = 2.1.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 340.dp),
            contentAlignment = Alignment.Center
        ) {
            // Echo-inspired material player: prominent square artwork with softly rounded edges.
            Box(
                modifier = Modifier.fillMaxWidth(0.82f).aspectRatio(1f)
                    .graphicsLayer(scaleX = artworkScale, scaleY = artworkScale)
                    .clip(RoundedCornerShape(28.dp))
                    .background(p.elevated)
                    .border(1.dp, Color.White.copy(alpha = 0.13f), RoundedCornerShape(28.dp))
            ) {
                if (artworkUrl != null) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = "${trackName ?: album.title} artwork",
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AlbumArtwork(album, Modifier.fillMaxSize())
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(78.dp), contentAlignment = Alignment.Center) {
            PlayerWaveform(progress = progress, palette = p, modifier = Modifier.fillMaxWidth().height(72.dp))
        }

        Spacer(Modifier.height(7.dp))
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(trackName ?: "Nothing playing", color = p.ink, fontSize = 21.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center)
            Spacer(Modifier.height(5.dp))
            Text(
                if (trackName != null) artistName ?: sourceLabel else "Search YouTube Music to start listening",
                color = p.muted, fontSize = 12.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
            )
            if (!spotifyUrl.isNullOrBlank()) {
                Text("Metadata provided by Spotify · OPEN SPOTIFY ↗", color = Color(0xFF1DB954),
                    fontSize = 9.sp, modifier = Modifier.clickable {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(spotifyUrl))) }
                    }.padding(top = 4.dp))
            }
        }

        if (currentTrack != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isCurrentTrackLiked) "♥  Liked" else "♡  Like song",
                    color = if (isCurrentTrackLiked) p.accent else p.muted, fontSize = 12.sp,
                    modifier = Modifier.clickable {
                        isCurrentTrackLiked = !isCurrentTrackLiked
                        saveLikedTrack(likedPrefs, currentTrack, isCurrentTrackLiked)
                        onToggleLike(currentTrack, isCurrentTrackLiked)
                    }.padding(horizontal = 18.dp, vertical = 8.dp))
                Text("⋮  Add to playlist", color = p.accent, fontSize = 12.sp,
                    modifier = Modifier.clickable(onClick = onAddCurrentTrack).padding(horizontal = 18.dp, vertical = 8.dp))
            }
        }

        Spacer(Modifier.height(12.dp))
        Spacer(Modifier.height(18.dp))
        Slider(
            value = progress.coerceIn(0f, 1f),
            onValueChange = onProgress,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp)
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatClock(positionMs), color = p.ink, fontSize = 10.sp)
            Text(if (durationMs > 0L) formatClock(durationMs) else "—:—", color = p.muted, fontSize = 10.sp)
        }

        Spacer(Modifier.height(10.dp))

        Spacer(Modifier.height(19.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⇄", color = if (shuffleEnabled) p.accent else p.muted, fontSize = 21.sp,
                modifier = Modifier.clickable(onClick = onShuffle).padding(8.dp))
            Text("|◀", color = p.ink, fontSize = 20.sp,
                modifier = Modifier.clickable(onClick = onPrevious).padding(8.dp))
            Box(
                Modifier.size(68.dp).clip(CircleShape)
                    .background(Brush.linearGradient(p.gradient))
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center
            ) {
                Text(if (isPlaying) "Ⅱ" else "▶", color = Color.White,
                    fontSize = 27.sp, fontWeight = FontWeight.Bold)
            }
            Text("▶|", color = p.ink, fontSize = 20.sp,
                modifier = Modifier.clickable(onClick = onNext).padding(8.dp))
            Text(
                if (repeatMode == Player.REPEAT_MODE_ONE) "↻¹" else "↻",
                color = if (repeatMode == Player.REPEAT_MODE_OFF) p.muted else p.accent,
                fontSize = 21.sp, modifier = Modifier.clickable(onClick = onRepeat).padding(8.dp)
            )
        }

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                    .background(p.card.copy(alpha = 0.72f))
                    .border(1.dp, p.line.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onLyrics).padding(horizontal = 13.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("♫", color = p.accent, fontSize = 21.sp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Lyrics", color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("Sing along", color = p.muted, fontSize = 10.sp)
                }
            }
            Row(
                Modifier.clip(RoundedCornerShape(18.dp))
                    .background(p.card.copy(alpha = 0.72f))
                    .border(1.dp, p.line.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onEqualizer).padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("≋", color = p.accent, fontSize = 21.sp)
                Spacer(Modifier.width(7.dp))
                Text("EQ", color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (audioQualityLabel.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(audioQualityLabel, color = p.muted, fontSize = 9.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LyricsPage(
    p: HerPalette,
    album: MusicAlbum,
    trackName: String,
    artistName: String,
    artworkUrl: String?,
    lyrics: TrackLyrics?,
    loading: Boolean,
    error: String?,
    positionMs: Long
) {
    val currentLyrics = lyrics
    val activeIndex = currentLyrics?.syncedLines?.indexOfLast { it.timestampMs <= positionMs } ?: -1
    val lyricListState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) lyricListState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
    }
    PageColumn {
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("SING ALONG", color = p.accent, fontSize = 9.sp,
                    letterSpacing = 1.7.sp, fontWeight = FontWeight.Bold)
                Text("Lyrics", color = p.ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            }
            if (artworkUrl != null) {
                AsyncImage(artworkUrl, contentDescription = "Track artwork",
                    contentScale = ContentScale.Crop, filterQuality = FilterQuality.High,
                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(13.dp)))
            } else {
                AlbumArtwork(album, Modifier.size(54.dp).clip(RoundedCornerShape(13.dp)))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(trackName, color = p.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(artistName, color = p.muted, fontSize = 10.sp)
        Spacer(Modifier.height(18.dp))
        when {
            loading -> EmptyPanel(p, "Finding lyrics…", "Looking for a matching version of this song.")
            lyrics == null -> EmptyPanel(p, "Lyrics unavailable", error ?: "No matching lyrics were found.")
            currentLyrics.syncedLines.isNotEmpty() -> {
                LazyColumn(
                    state = lyricListState,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp, max = 560.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 48.dp)
                ) {
                    itemsIndexed(currentLyrics.syncedLines) { index, line ->
                        val active = index == activeIndex
                        Text(
                            line.text,
                            color = if (active) p.ink else p.muted.copy(alpha = 0.55f),
                            fontSize = if (active) 23.sp else 17.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            lineHeight = if (active) 31.sp else 25.sp,
                            modifier = Modifier.fillMaxWidth()
                                .padding(vertical = 11.dp, horizontal = 2.dp)
                        )
                    }
                }
            }
            !currentLyrics.plainLyrics.isNullOrBlank() -> {
                Text(currentLyrics.plainLyrics.orEmpty(), color = p.ink,
                    fontSize = 17.sp, lineHeight = 29.sp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Lyrics matching and synchronization depend on provider availability.",
            color = p.muted, fontSize = 9.sp)
    }
}

@Composable
private fun PlaylistsPage(
    p: HerPalette,
    playlists: List<UserPlaylist>,
    activePlaylistId: Long?,
    onCreate: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onBack: () -> Unit,
    onDelete: (Long) -> Unit,
    onRemoveAlbum: (Long, String) -> Unit,
    onRemoveTrack: (Long, String) -> Unit,
    onRename: (Long, String) -> Unit,
    onOpenAlbum: (MusicAlbum) -> Unit,
    onPlayTracks: (List<OnlineTrack>, Int) -> Unit,
    onPlayShuffle: (List<OnlineTrack>) -> Unit,
    onLoadAlbumTracks: (Long, String) -> Unit,
    operationMessage: String?
) {
    var newName by remember { mutableStateOf("") }
    val active = playlists.firstOrNull { it.id == activePlaylistId }
    var renameDraft by remember(activePlaylistId) { mutableStateOf(active?.name ?: "") }

    PageColumn {
        Spacer(Modifier.height(4.dp))
        if (active != null) {
            Text("YOUR COLLECTION", color = p.accent, fontSize = 9.sp,
                letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("‹", color = p.accent, fontSize = 27.sp,
                    modifier = Modifier.clickable(onClick = onBack).padding(end = 8.dp))
                Text(active.name, color = p.ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            Text("${active.tracks.size} songs · ${active.albumIds.size} albums", color = p.muted, fontSize = 10.sp)
            operationMessage?.let { Text(it, color = p.accent, fontSize = 9.sp, lineHeight = 13.sp) }
            if (active.tracks.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("▶  PLAY ALL", color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onPlayTracks(active.tracks, 0) }.padding(vertical = 7.dp))
                    Text("⇄  SHUFFLE PLAY", color = p.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onPlayShuffle(active.tracks) }.padding(vertical = 7.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(p.card).padding(horizontal = 11.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(color = p.ink, fontSize = 11.sp),
                    decorationBox = { inner ->
                        Box {
                            if (renameDraft.isEmpty()) Text("Playlist name", color = p.muted, fontSize = 10.sp)
                            inner()
                        }
                    }
                )
                Text("SAVE NAME", color = p.accent, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = renameDraft.isNotBlank()) {
                        onRename(active.id, renameDraft)
                    }.padding(start = 9.dp, top = 4.dp, end = 0.dp, bottom = 4.dp))
            }
            Spacer(Modifier.height(14.dp))
            if (active.albumIds.isEmpty() && active.tracks.isEmpty()) {
                EmptyPanel(p, "This playlist is ready", "Add songs from Search or import tracks from a Studio Album using LOAD TRACKS below after adding an album from Library.")
            }
            active.tracks.forEachIndexed { trackIndex, track ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp))
                    .background(p.card).clickable { onPlayTracks(active.tracks, trackIndex) }.padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (track.artworkUrl != null) AsyncImage(model = track.artworkUrl, contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.size(45.dp).clip(RoundedCornerShape(8.dp)))
                    else Box(Modifier.size(45.dp).clip(RoundedCornerShape(8.dp)).background(p.elevated), contentAlignment = Alignment.Center) {
                        Text("♫", color = p.accent)
                    }
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(track.title, color = p.ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(track.uploader, color = p.muted, fontSize = 9.sp, maxLines = 1)
                    }
                    Text("REMOVE", color = p.accent, fontSize = 8.sp,
                        modifier = Modifier.clickable { onRemoveTrack(active.id, track.videoId) }.padding(5.dp))
                }
            }
            if (active.albumIds.isNotEmpty()) {
                active.albumIds.mapNotNull { id -> allAlbums.firstOrNull { it.id == id } }.forEach { album ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(12.dp)).background(p.card).padding(9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AlbumArtwork(album, Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenAlbum(album) })
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(album.title, color = p.ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text(album.year, color = p.muted, fontSize = 9.sp)
                        }
                        Text("LOAD TRACKS", color = p.accent, fontSize = 7.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onLoadAlbumTracks(active.id, album.id) }.padding(4.dp))
                        Text("OPEN", color = p.accent, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onOpenAlbum(album) }.padding(5.dp))
                        Text("REMOVE", color = p.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onRemoveAlbum(active.id, album.id) }.padding(5.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("DELETE PLAYLIST", color = p.muted, fontSize = 9.sp, letterSpacing = 0.8.sp,
                modifier = Modifier.clickable { onDelete(active.id) }.padding(vertical = 8.dp))
        } else {
            Text("MADE BY YOU", color = p.accent, fontSize = 9.sp,
                letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
            Text("Your playlists", color = p.ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("Keep albums together by mood, era or memory.", color = p.muted, fontSize = 11.sp)
            Spacer(Modifier.height(15.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(p.card).border(1.dp, p.line, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(color = p.ink, fontSize = 12.sp),
                    decorationBox = { inner ->
                        Box {
                            if (newName.isEmpty()) Text("Name your new playlist…", color = p.muted, fontSize = 11.sp)
                            inner()
                        }
                    }
                )
                Text("CREATE", color = p.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = newName.isNotBlank()) {
                        onCreate(newName)
                        newName = ""
                    }.padding(start = 10.dp, top = 4.dp, end = 0.dp, bottom = 4.dp))
            }
            Spacer(Modifier.height(15.dp))
            SectionTitle("Your collections", "${playlists.size} playlists", p)
            Spacer(Modifier.height(9.dp))
            if (playlists.isEmpty()) {
                EmptyPanel(p, "Your first playlist starts here", "Create a playlist above, then add albums from any album card.")
            } else {
                playlists.forEach { playlist ->
                    PlaylistSummary(p, playlist) { onOpenPlaylist(playlist.id) }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun RemindersPage(p: HerPalette, world: HerWorld) {
    PageColumn {
        Spacer(Modifier.height(4.dp))
        Text("A MOMENT FOR MUSIC", color = p.accent, fontSize = 9.sp,
            letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
        Text("Reminders", color = p.ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(13.dp))
        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(p.gradient)).padding(15.dp)) {
            Column {
                Text("Make room for a favourite song ♡", color = Color.White,
                    fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(if (world == HerWorld.SWIFTIE) "Take a moment for music." else "Take a moment for music.",
                    color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        EmptyPanel(p, "Reminder scheduling comes next", "The screen is ready for Android notification scheduling and permission handling.")
    }
}

@Composable
private fun SettingsPage(
    p: HerPalette,
    appearanceMode: AppearanceMode,
    customAccent: Int,
    onAppearanceMode: (AppearanceMode) -> Unit,
    onCustomAccent: (Int) -> Unit,
    compactGrid: Boolean,
    onCompact: (Boolean) -> Unit,
    autoplayNext: Boolean,
    onAutoplayNext: (Boolean) -> Unit,
    rememberHistory: Boolean,
    onRememberHistory: (Boolean) -> Unit,
    profileName: String,
    onProfileName: (String) -> Unit,
    youtubeEnabled: Boolean,
    onYoutubeEnabled: (Boolean) -> Unit,
    echoEnabled: Boolean,
    onEchoEnabled: (Boolean) -> Unit,
    monochromeEnabled: Boolean,
    onMonochromeEnabled: (Boolean) -> Unit,
    losslessServerUrl: String,
    onLosslessServerUrl: (String) -> Unit,
    spotifyClientId: String,
    onSpotifyClientId: (String) -> Unit,
    spotifyConnected: Boolean,
    spotifyConnecting: Boolean,
    spotifyStatus: String?,
    onSpotifyConnect: () -> Unit,
    onSpotifyDisconnect: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onAddRemoteFlac: () -> Unit,
    onClearCache: () -> Unit,
    statusMessage: String?
) {
    val context = LocalContext.current
    var showPrivacyDetails by remember { mutableStateOf(false) }
    PageColumn {
        Spacer(Modifier.height(4.dp))
        Text("PREFERENCES", color = p.accent, fontSize = 9.sp,
            letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
        Text("Settings", color = p.ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Make HerMusic look the way you like.", color = p.muted, fontSize = 11.sp)

        Spacer(Modifier.height(20.dp))
        SectionTitle("Appearance", "Choose your preferred look", p)
        Spacer(Modifier.height(10.dp))

        AppearanceChoice(p, "Light", "LIGHT", appearanceMode == AppearanceMode.LIGHT) {
            onAppearanceMode(AppearanceMode.LIGHT)
        }
        AppearanceChoice(p, "Warm", "Soft cream, beige and warm rose colours", appearanceMode == AppearanceMode.WARM) {
            onAppearanceMode(AppearanceMode.WARM)
        }
        AppearanceChoice(p, "Dark", "DARK", appearanceMode == AppearanceMode.DARK) {
            onAppearanceMode(AppearanceMode.DARK)
        }
        AppearanceChoice(p, "AMOLED", "Pure black background", appearanceMode == AppearanceMode.AMOLED) {
            onAppearanceMode(AppearanceMode.AMOLED)
        }
        AppearanceChoice(p, "Custom", "Choose your accent colour", appearanceMode == AppearanceMode.CUSTOM) {
            onAppearanceMode(AppearanceMode.CUSTOM)
        }

        if (appearanceMode == AppearanceMode.CUSTOM) {
            Spacer(Modifier.height(13.dp))
            SectionTitle("Accent colour", "Select a colour for controls and highlights", p)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    0xFFFFB6CF.toInt(),
                    0xFFE9A1B5.toInt(),
                    0xFFC5A6F5.toInt(),
                    0xFF9CC7F5.toInt(),
                    0xFF9ED9C0.toInt(),
                    0xFFE7C17E.toInt(),
                    0xFFF08C78.toInt(),
                    0xFFFFFFFF.toInt()
                ).forEach { shade ->
                    Box(
                        modifier = Modifier.size(35.dp).clip(CircleShape)
                            .background(Color(shade))
                            .border(
                                if (customAccent == shade) 3.dp else 1.dp,
                                if (customAccent == shade) p.ink else p.line,
                                CircleShape
                            )
                            .clickable { onCustomAccent(shade) }
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle("Display", "Saved on this device", p)
        Spacer(Modifier.height(8.dp))
        SettingRow(p, "Compact album cards", "Use tighter spacing in album shelves",
            compactGrid, onCompact)

        Spacer(Modifier.height(22.dp))
        SectionTitle("Playback", "Player behaviour", p)
        Spacer(Modifier.height(8.dp))
        SettingInfoRow(p, "Background playback", "Playback continues through the media-session service and notification controls.")
        SettingRow(p, "Autoplay next", "Continue to the next track when the current track ends", autoplayNext, onAutoplayNext)
        SettingActionRow(p, "Equalizer", "Open HerMusic's built-in equalizer for the current playback session", onOpenEqualizer)
        SettingInfoRow(p, "Bass boost and spatial effect", "Controls appear in Equalizer when the active Android audio session and device expose those effects.")
        SettingInfoRow(p, "Online audio quality", "HerMusic selects the highest-bitrate audio stream exposed by YouTube Music and shows its reported codec and bitrate in the player. The source is compressed, so a higher bitrate does not make it true lossless audio.")
        SettingInfoRow(p, "Lossless local playback", "Import FLAC files from Library → Offline. HerMusic decodes FLAC locally; online YouTube Music streams remain compressed.")
        SettingActionRow(p, "PLAY AN ONLINE FLAC URL", "Stream a direct HTTPS FLAC file from a server you own or are authorized to use", onAddRemoteFlac)
        SettingInfoRow(p, "Online FLAC quality", "The player checks the server's MIME type or .flac path before labelling a remote stream. Sample rate and bit depth are shown only when the source exposes them.")
        Spacer(Modifier.height(10.dp))
        SectionTitle("Music sources", "Turn each catalogue on or off", p)
        SettingRow(p, "YouTube Music", "Search songs and artists from YouTube Music", youtubeEnabled, onYoutubeEnabled)
        SettingRow(p, "Echo", "Include your connected Echo music catalogue", echoEnabled, onEchoEnabled)
        SettingRow(p, "Monochrome", "Include the Monochrome catalogue", monochromeEnabled, onMonochromeEnabled)
        Spacer(Modifier.height(10.dp))
        if (echoEnabled) {
            Text("ECHO SERVER", color = p.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            RemoteFlacInput(p, "HTTPS server URL", losslessServerUrl, onLosslessServerUrl, singleLine = true)
        }

        Spacer(Modifier.height(22.dp))
        SectionTitle("Your profile", "Personalize this device's HerMusic profile", p)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(p.card)
                .border(1.dp, p.line, RoundedCornerShape(15.dp)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(Brush.linearGradient(p.gradient)), contentAlignment = Alignment.Center) {
                Text(profileName.trim().firstOrNull()?.uppercase() ?: "♪", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text("Profile name", color = p.ink, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                BasicTextField(
                    value = profileName,
                    onValueChange = onProfileName,
                    singleLine = true,
                    textStyle = TextStyle(color = p.ink, fontSize = 12.sp),
                    modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                    decorationBox = { inner -> Box { if (profileName.isBlank()) Text("Name your profile", color = p.muted, fontSize = 11.sp); inner() } }
                )
            }
        }
        SettingRow(p, "Listening history", "Remember Recently Played on this device", rememberHistory, onRememberHistory)
        SettingInfoRow(p, "Playlists", "Your playlists are stored locally on this device. Songs and imported audio can be added to them.")
        SettingInfoRow(p, "Account", "HerMusic currently uses local preferences and does not require an online account.")
        SettingActionRow(p, "PRIVACY DETAILS", "How HerMusic stores your music data", { showPrivacyDetails = true })

        Spacer(Modifier.height(22.dp))
        SectionTitle("Spotify metadata", "Enrich songs, albums and artist artwork from Spotify", p)
        Spacer(Modifier.height(8.dp))
        SettingInfoRow(p, "Spotify account", "HerMusic is configured with your Spotify Developer app. Tap Connect Spotify to sign in securely.")
        Spacer(Modifier.height(4.dp))
        SettingActionRow(
            p,
            if (spotifyConnected) "DISCONNECT SPOTIFY" else if (spotifyConnecting) "CONNECTING…" else "CONNECT SPOTIFY",
            if (spotifyConnected) "Spotify catalogue metadata is connected" else "Connect to enable official Spotify track, album and artist metadata",
            if (spotifyConnected) onSpotifyDisconnect else onSpotifyConnect
        )
        Text("Metadata by Spotify · Search and cover art link back to Spotify. HerMusic continues to use its separate audio source for playback.",
            color = p.muted, fontSize = 9.sp, lineHeight = 13.sp)
        spotifyStatus?.let { Text(it, color = p.accent, fontSize = 9.sp, lineHeight = 13.sp) }

        Spacer(Modifier.height(22.dp))
        SectionTitle("Storage", "Manage temporary app files", p)
        Spacer(Modifier.height(8.dp))
        SettingActionRow(p, "CLEAR TEMPORARY CACHE", "Remove temporary artwork and cached responses; keep playlists and imported audio", onClearCache)
        statusMessage?.let { Text(it, color = p.accent, fontSize = 9.sp, lineHeight = 13.sp) }
        SettingInfoRow(p, "Offline music", "Imported audio is copied into HerMusic's private storage and remains on this device until the app is uninstalled.")

        Spacer(Modifier.height(22.dp))
        SectionTitle("About", p = p)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(p.card)
                .border(1.dp, p.line, RoundedCornerShape(24.dp))
                .padding(22.dp)
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("♡", color = p.accent, fontSize = 30.sp)
                Text(
                    "HerMusic",
                    color = p.ink,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )
                Text(
                    "Some songs feel like home.",
                    color = p.accent,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Cursive,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    "A little music, a little magic, and memories in every melody.",
                    color = p.muted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(top = 7.dp)
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    "Made by Ajash",
                    color = p.ink,
                    fontSize = 17.sp,
                    fontFamily = FontFamily.Cursive
                )
                Text(
                    "Made for Diya ♡",
                    color = p.accent,
                    fontSize = 22.sp,
                    fontFamily = FontFamily.Cursive,
                    modifier = Modifier.padding(top = 5.dp)
                )
                Text(
                    "GITHUB  ·  AJASH22 ↗",
                    color = p.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/AJASH22")
                                    )
                                )
                            }
                        }
                        .padding(12.dp)
                )
                Text(
                    "CRAFTED WITH LOVE · HER MUSIC",
                    color = p.muted,
                    fontSize = 8.sp,
                    letterSpacing = 1.5.sp
                )
            }
        }
    }
    if (showPrivacyDetails) {
        AlertDialog(
            onDismissRequest = { showPrivacyDetails = false },
            containerColor = p.elevated,
            title = { Text("Privacy in HerMusic", color = p.ink, fontWeight = FontWeight.Bold) },
            text = { Text("Playlists, listening history and imported audio are stored locally on this device. Spotify is used for catalogue metadata after you connect it; audio playback uses a separate source or your imported files. You can disconnect Spotify in Settings. Imported audio remains in app storage until removed or the app is uninstalled.", color = p.muted, fontSize = 12.sp, lineHeight = 18.sp) },
            confirmButton = { TextButton(onClick = { showPrivacyDetails = false }) { Text("Close", color = p.accent) } }
        )
    }
}

@Composable
private fun RemoteFlacDialog(
    p: HerPalette,
    onDismiss: () -> Unit,
    onPlay: (url: String, title: String, artist: String) -> Unit
) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.elevated,
        title = { Text("Play online FLAC", color = p.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Paste a direct HTTPS .flac file URL from a server or provider you are authorized to access. This does not unlock paid services or convert YouTube audio into lossless audio.", color = p.muted, fontSize = 11.sp, lineHeight = 16.sp)
                RemoteFlacInput(p, "Direct HTTPS FLAC URL", url, { url = it }, singleLine = true)
                RemoteFlacInput(p, "Track title (optional)", title, { title = it }, singleLine = true)
                RemoteFlacInput(p, "Artist (optional)", artist, { artist = it }, singleLine = true)
                error?.let { Text(it, color = p.accent, fontSize = 10.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                runCatching { RemoteFlacSource.validateHttpsUrl(url) }
                    .onSuccess { onPlay(it, title, artist) }
                    .onFailure { error = it.message ?: "Enter a valid HTTPS FLAC URL." }
            }) { Text("PLAY", color = p.accent, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL", color = p.muted) } }
    )
}

@Composable
private fun RemoteFlacInput(
    p: HerPalette,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(12.dp)).padding(11.dp)
    ) {
        Text(label, color = p.muted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = TextStyle(color = p.ink, fontSize = 12.sp),
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isBlank()) Text("Enter $label", color = p.muted.copy(alpha = 0.7f), fontSize = 11.sp)
                    inner()
                }
            }
        )
    }
}

private fun equalizerPresetCurve(name: String, bandCount: Int): List<Float> {
    if (bandCount <= 0) return emptyList()
    val source = when (name) {
        "Pop" -> listOf(-1f, 1f, 3f, 4f, 2f, 0f, -1f, -1f, 0f, 1f)
        "Rock" -> listOf(4f, 3f, 1f, -1f, -2f, 1f, 3f, 4f, 4f, 4f)
        "Classical" -> listOf(4f, 3f, 2f, 1f, -1f, -1f, 0f, 2f, 3f, 4f)
        "Jazz" -> listOf(3f, 2f, 1f, 2f, -2f, -1f, 1f, 2f, 3f, 4f)
        else -> List(10) { 0f }
    }
    if (bandCount == 1) return listOf(source[source.lastIndex / 2])
    return List(bandCount) { index ->
        val position = index.toFloat() / (bandCount - 1) * (source.lastIndex)
        val lower = position.toInt().coerceIn(source.indices)
        val upper = (lower + 1).coerceAtMost(source.lastIndex)
        val fraction = position - lower
        source[lower] + (source[upper] - source[lower]) * fraction
    }
}

@Composable
private fun BuiltInEqualizerDialog(
    p: HerPalette,
    audioSessionId: Int,
    prefs: SharedPreferences,
    onDismiss: () -> Unit
) {
    val equalizer = remember(audioSessionId) {
        if (audioSessionId > 0) runCatching { Equalizer(0, audioSessionId) }.getOrNull() else null
    }
    val bassBoost = remember(audioSessionId) {
        if (audioSessionId > 0) runCatching { BassBoost(0, audioSessionId) }.getOrNull() else null
    }
    val virtualizer = remember(audioSessionId) {
        if (audioSessionId > 0) runCatching { Virtualizer(0, audioSessionId) }.getOrNull() else null
    }
    val bandCount = remember(equalizer) {
        runCatching { equalizer?.numberOfBands?.toInt() ?: 0 }.getOrDefault(0).coerceAtLeast(0)
    }
    val bassStrengthSupported = remember(bassBoost) {
        runCatching { bassBoost?.getStrengthSupported() == true }.getOrDefault(false)
    }
    val virtualizerStrengthSupported = remember(virtualizer) {
        runCatching { virtualizer?.getStrengthSupported() == true }.getOrDefault(false)
    }
    val levelRange = remember(equalizer) {
        runCatching { equalizer?.bandLevelRange }.getOrNull()?.let { range ->
            if (range.size >= 2) (range[0].toFloat() / 100f) to (range[1].toFloat() / 100f) else -12f to 12f
        } ?: (-12f to 12f)
    }
    val savedLevels = remember(audioSessionId, bandCount) {
        prefs.getString("eq_band_levels_$bandCount", null).orEmpty()
            .split(',').mapNotNull { it.toFloatOrNull() }
    }
    val levels = remember(equalizer, bandCount) {
        mutableStateListOf<Float>().apply {
            repeat(bandCount) { index ->
                val current = runCatching { equalizer?.getBandLevel(index.toShort())?.toFloat()?.div(100f) ?: 0f }
                    .getOrDefault(0f)
                add(savedLevels.getOrNull(index)?.coerceIn(levelRange.first, levelRange.second) ?: current)
            }
        }
    }
    var enabled by remember(equalizer) { mutableStateOf(prefs.getBoolean("eq_enabled", true)) }
    var bassEnabled by remember(bassBoost) { mutableStateOf(prefs.getBoolean("bass_enabled", false)) }
    var bassStrength by remember(bassBoost) {
        mutableFloatStateOf(prefs.getInt("bass_strength", 350).coerceIn(0, 1000) / 10f)
    }
    var virtualizerEnabled by remember(virtualizer) { mutableStateOf(prefs.getBoolean("virtualizer_enabled", false)) }
    var virtualizerStrength by remember(virtualizer) {
        mutableFloatStateOf(prefs.getInt("virtualizer_strength", 250).coerceIn(0, 1000) / 10f)
    }
    var message by remember { mutableStateOf<String?>(null) }
    val presets = listOf("Normal", "Pop", "Rock", "Classical", "Jazz")

    DisposableEffect(equalizer, bassBoost, virtualizer) {
        if (bandCount > 0) {
            runCatching {
                levels.forEachIndexed { index, value ->
                    equalizer?.setBandLevel(index.toShort(), (value * 100f).roundToInt().toShort())
                }
                equalizer?.enabled = enabled
            }
        }
        runCatching { bassBoost?.setStrength((bassStrength * 10f).roundToInt().toShort()); bassBoost?.enabled = bassEnabled }
        runCatching { virtualizer?.setStrength((virtualizerStrength * 10f).roundToInt().toShort()); virtualizer?.enabled = virtualizerEnabled }
        onDispose {
            runCatching { equalizer?.release() }
            runCatching { bassBoost?.release() }
            runCatching { virtualizer?.release() }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.elevated,
        title = { Text("Equalizer & audio effects", color = p.ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (audioSessionId <= 0) {
                    Text("Start playing a song, then open Equalizer again. Android has not provided an audio session yet.", color = p.muted, fontSize = 11.sp)
                } else if (equalizer == null || bandCount == 0) {
                    Text("This device does not expose an equalizer effect for the current audio session. Bass or virtualizer may still be available below.", color = p.muted, fontSize = 11.sp)
                } else {
                    SettingRow(p, "Equalizer enabled", "Apply the custom frequency bands to the current session", enabled) { value ->
                        enabled = value
                        prefs.edit().putBoolean("eq_enabled", value).apply()
                        message = runCatching { equalizer.enabled = value; null }.getOrElse { "Equalizer could not be enabled on this device." }
                    }
                    Text("PRESETS", color = p.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        presets.forEach { preset ->
                            TextButton(onClick = {
                                val curve = equalizerPresetCurve(preset, bandCount)
                                curve.forEachIndexed { index, value ->
                                    val clamped = value.coerceIn(levelRange.first, levelRange.second)
                                    levels[index] = clamped
                                    runCatching { equalizer.setBandLevel(index.toShort(), (clamped * 100f).roundToInt().toShort()) }
                                }
                                enabled = true
                                runCatching { equalizer.enabled = true }
                                prefs.edit().putBoolean("eq_enabled", true)
                                    .putString("eq_band_levels_$bandCount", levels.joinToString(",")).apply()
                                message = "$preset preset applied."
                            }) { Text(preset, color = p.accent, fontSize = 9.sp) }
                        }
                    }
                    Text("FREQUENCY BANDS · dB", color = p.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    for (band in 0 until bandCount) {
                        val frequency = runCatching { equalizer.getCenterFreq(band.toShort()).toInt() / 1000 }.getOrDefault(0)
                        val label = if (frequency >= 1000) "${frequency / 1000.0} kHz" else "$frequency Hz"
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(label, color = p.ink, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                Text(String.format(Locale.US, "%.1f dB", levels.getOrElse(band) { 0f }), color = p.muted, fontSize = 9.sp)
                            }
                            Slider(
                                value = levels[band].coerceIn(levelRange.first, levelRange.second),
                                onValueChange = { value ->
                                    levels[band] = value
                                    runCatching { equalizer.setBandLevel(band.toShort(), (value * 100f).roundToInt().toShort()) }
                                        .onFailure { message = "This frequency band is not supported on this device." }
                                    prefs.edit().putString("eq_band_levels_$bandCount", levels.joinToString(",")).apply()
                                },
                                valueRange = levelRange.first..levelRange.second
                            )
                        }
                    }
                }

                if (bassBoost != null && bassStrengthSupported) {
                    DividerLine(p)
                    SettingRow(p, "Bass boost", "Enhance low frequencies", bassEnabled) { value ->
                        bassEnabled = value
                        prefs.edit().putBoolean("bass_enabled", value).apply()
                        message = runCatching { bassBoost.enabled = value; null }.getOrElse { "Bass boost could not be enabled." }
                    }
                    Text("Strength · ${bassStrength.toInt()}%", color = p.muted, fontSize = 10.sp)
                    Slider(value = bassStrength, onValueChange = { value ->
                        bassStrength = value
                        runCatching { bassBoost.setStrength((value * 10f).roundToInt().toShort()) }
                        prefs.edit().putInt("bass_strength", (value * 10f).roundToInt()).apply()
                    }, valueRange = 0f..100f)
                } else {
                    SettingInfoRow(p, "Bass boost", "This Android device does not expose a BassBoost effect for the active session.")
                }

                if (virtualizer != null && virtualizerStrengthSupported) {
                    DividerLine(p)
                    SettingRow(p, "Spatial / virtualizer", "Widen the stereo presentation where supported", virtualizerEnabled) { value ->
                        virtualizerEnabled = value
                        prefs.edit().putBoolean("virtualizer_enabled", value).apply()
                        message = runCatching { virtualizer.enabled = value; null }.getOrElse { "Virtualizer could not be enabled." }
                    }
                    Text("Strength · ${virtualizerStrength.toInt()}%", color = p.muted, fontSize = 10.sp)
                    Slider(value = virtualizerStrength, onValueChange = { value ->
                        virtualizerStrength = value
                        runCatching { virtualizer.setStrength((value * 10f).roundToInt().toShort()) }
                        prefs.edit().putInt("virtualizer_strength", (value * 10f).roundToInt()).apply()
                    }, valueRange = 0f..100f)
                } else {
                    SettingInfoRow(p, "Spatial audio", "This Android device does not expose a Virtualizer effect for the active session.")
                }
                Text("Effect availability and sound vary by Android device, audio route and active player session.", color = p.muted, fontSize = 9.sp, lineHeight = 13.sp)
                message?.let { Text(it, color = p.accent, fontSize = 10.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                runCatching { equalizer?.enabled = enabled }
                runCatching { bassBoost?.enabled = bassEnabled }
                runCatching { virtualizer?.enabled = virtualizerEnabled }
                onDismiss()
            }) { Text("DONE", color = p.accent) }
        }
    )
}

@Composable
private fun DividerLine(p: HerPalette) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
}

@Composable
private fun AppearanceChoice(
    p: HerPalette,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(p.card)
            .border(1.dp, if (selected) p.accent else p.line, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = p.muted, fontSize = 9.sp)
        }
        Text(if (selected) "✓" else "○", color = p.accent, fontSize = 17.sp)
    }
}

@Composable
private fun SettingRow(
    p: HerPalette,
    title: String,
    subtitle: String,
    value: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .clip(RoundedCornerShape(15.dp)).background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(15.dp)).clickable { onToggle(!value) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = p.muted, fontSize = 9.sp)
        }
        Box(
            modifier = Modifier.width(42.dp).height(25.dp).clip(CircleShape)
                .background(if (value) p.accent else p.line).padding(3.dp),
            contentAlignment = if (value) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(modifier = Modifier.size(19.dp).clip(CircleShape).background(Color.White))
        }
    }
}

@Composable
private fun SettingActionRow(p: HerPalette, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp)).background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = p.muted, fontSize = 9.sp)
        }
        Text("OPEN  ›", color = p.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SettingInfoRow(p: HerPalette, title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp)).background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(14.dp)).padding(12.dp)
    ) {
        Text(title, color = p.ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = p.muted, fontSize = 9.sp, lineHeight = 13.sp)
    }
}

@Composable
private fun EmptyPanel(p: HerPalette, title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp))
            .background(p.card)
            .border(1.dp, p.line, RoundedCornerShape(19.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("✧", color = p.accent, fontSize = 27.sp, fontWeight = FontWeight.Light)
        Spacer(Modifier.height(7.dp))
        Text(title, color = p.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = p.muted, fontSize = 10.sp, lineHeight = 14.sp,
            textAlign = TextAlign.Center)
    }
}
