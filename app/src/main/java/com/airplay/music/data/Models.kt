package com.airplay.music.data

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val dateAddedSec: Long,
    val folderPath: String,
    val folderName: String,
    val contentUri: Uri,
    val albumArtUri: Uri,
    val sizeBytes: Long = 0L
) {
    val displayArtist: String
        get() = artist.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown artist"

    val displayAlbum: String
        get() = album.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Single"
}

data class AlbumGroup(
    val albumId: Long,
    val name: String,
    val artist: String,
    val albumArtUri: Uri,
    val songs: List<Song>
)

data class ArtistGroup(
    val name: String,
    val songs: List<Song>,
    val albumCount: Int,
    val sampleArtUri: Uri?
)

data class FolderGroup(
    val path: String,
    val name: String,
    val songs: List<Song>
)

data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<Long>,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class LyricLine(
    val timeMs: Long,
    val text: String
)

enum class SortOption(val label: String) {
    TITLE("Name"),
    DATE_ADDED("Recent"),
    DURATION("Duration")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class RepeatModeState {
    OFF,
    ALL,
    ONE
}

enum class AppTab(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    SETTINGS("Settings"),
    SEARCH("Search")
}

enum class LibrarySubTab(val label: String) {
    SONGS("Songs"),
    PLAYLISTS("Playlists"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders")
}

data class EqState(
    val enabled: Boolean = false,
    val bassBoostStrength: Int = 0, // 0..1000
    val bandLevelsMb: List<Int> = emptyList(),
    val presetName: String = "Flat"
)

data class EqBandInfo(
    val index: Short,
    val centerFreqHz: Int,
    val levelMb: Short,
    val minMb: Short,
    val maxMb: Short
)
