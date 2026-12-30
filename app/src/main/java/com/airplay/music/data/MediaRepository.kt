package com.airplay.music.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaRepository(private val context: Context) {

    suspend fun scanDeviceSongs(minDurationMs: Long = 10_000L): List<Song> =
        withContext(Dispatchers.IO) {
            val songs = mutableListOf<Song>()
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            val projection = mutableListOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATE_ADDED,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.SIZE
            )

            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
            val selectionArgs = arrayOf(minDurationMs.toString())
            val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

            runCatching {
                context.contentResolver.query(
                    collection,
                    projection.toTypedArray(),
                    selection,
                    selectionArgs,
                    sortOrder
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                    val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Untitled"
                        val artist = cursor.getString(artistCol) ?: ""
                        val album = cursor.getString(albumCol) ?: ""
                        val albumId = cursor.getLong(albumIdCol)
                        val duration = cursor.getLong(durationCol)
                        val dateAdded = cursor.getLong(dateCol)
                        val path = cursor.getString(dataCol) ?: ""
                        val size = cursor.getLong(sizeCol)

                        val parentFile = if (path.isNotBlank()) File(path).parentFile else null
                        val folderPath = parentFile?.absolutePath ?: "Music"
                        val folderName = parentFile?.name ?: "Music"

                        val contentUri = ContentUris.withAppendedId(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                        val albumArtUri = ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId
                        )

                        songs += Song(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = duration,
                            dateAddedSec = dateAdded,
                            folderPath = folderPath,
                            folderName = folderName,
                            contentUri = contentUri,
                            albumArtUri = albumArtUri,
                            sizeBytes = size
                        )
                    }
                }
            }
            songs
        }

    fun groupByAlbum(songs: List<Song>): List<AlbumGroup> =
        songs.groupBy { it.albumId }
            .map { (albumId, tracks) ->
                AlbumGroup(
                    albumId = albumId,
                    name = tracks.first().displayAlbum,
                    artist = tracks.first().displayArtist,
                    albumArtUri = tracks.first().albumArtUri,
                    songs = tracks
                )
            }
            .sortedBy { it.name.lowercase() }

    fun groupByArtist(songs: List<Song>): List<ArtistGroup> =
        songs.groupBy { it.displayArtist }
            .map { (name, tracks) ->
                ArtistGroup(
                    name = name,
                    songs = tracks,
                    albumCount = tracks.map { it.albumId }.distinct().size,
                    sampleArtUri = tracks.firstOrNull()?.albumArtUri
                )
            }
            .sortedBy { it.name.lowercase() }

    fun groupByFolder(songs: List<Song>): List<FolderGroup> =
        songs.groupBy { it.folderPath }
            .map { (path, tracks) ->
                FolderGroup(
                    path = path,
                    name = tracks.first().folderName,
                    songs = tracks
                )
            }
            .sortedBy { it.name.lowercase() }

    fun sortSongs(songs: List<Song>, option: SortOption): List<Song> = when (option) {
        SortOption.TITLE -> songs.sortedBy { it.title.lowercase() }
        SortOption.DATE_ADDED -> songs.sortedByDescending { it.dateAddedSec }
        SortOption.DURATION -> songs.sortedByDescending { it.durationMs }
    }

    /**
     * Reads a matching .lrc file sitting next to the audio file on device storage if present.
     */
    suspend fun loadSidecarLyrics(song: Song): List<LyricLine> = withContext(Dispatchers.IO) {
        val rawText = runCatching {
            val filePath = queryRealPath(song.contentUri)
            if (!filePath.isNullOrBlank()) {
                val base = filePath.substringBeforeLast('.')
                val lrc = File("$base.lrc")
                if (lrc.exists() && lrc.canRead()) lrc.readText() else null
            } else null
        }.getOrNull()
        if (rawText.isNullOrBlank()) emptyList() else parseLrc(rawText)
    }

    private fun queryRealPath(uri: Uri): String? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(MediaStore.Audio.Media.DATA),
            null,
            null,
            null
        )?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    fun shareSong(song: Song) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, song.contentUri)
            putExtra(Intent.EXTRA_TITLE, "${song.title} — ${song.displayArtist}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Share ${song.title}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun setAsRingtone(song: Song): Boolean {
        if (!Settings.System.canWrite(context)) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
            Toast.makeText(context, "Allow modify system settings to set ringtone", Toast.LENGTH_LONG).show()
            return false
        }
        return runCatching {
            RingtoneManager.setActualDefaultRingtoneUri(
                context,
                RingtoneManager.TYPE_RINGTONE,
                song.contentUri
            )
            Toast.makeText(context, "Ringtone set to ${song.title}", Toast.LENGTH_SHORT).show()
            true
        }.getOrElse {
            Toast.makeText(context, "Could not set ringtone", Toast.LENGTH_SHORT).show()
            false
        }
    }

    companion object {
        private val LRC_REGEX = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?](.*)")

        fun parseLrc(raw: String): List<LyricLine> {
            val lines = mutableListOf<LyricLine>()
            raw.lines().forEach { line ->
                val trimmed = line.trim()
                val match = LRC_REGEX.find(trimmed)
                if (match != null) {
                    val min = match.groupValues[1].toLongOrNull() ?: 0L
                    val sec = match.groupValues[2].toLongOrNull() ?: 0L
                    val fracStr = match.groupValues[3]
                    val msPart = when (fracStr.length) {
                        0 -> 0L
                        1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                        else -> fracStr.take(3).toLongOrNull() ?: 0L
                    }
                    val text = match.groupValues[4].trim()
                    if (text.isNotEmpty()) {
                        lines += LyricLine(min * 60_000L + sec * 1_000L + msPart, text)
                    }
                } else if (trimmed.isNotEmpty() && !trimmed.startsWith("[")) {
                    // Plain unsynced lyrics fallback
                    lines += LyricLine(lines.size * 4_000L, trimmed)
                }
            }
            return lines.sortedBy { it.timeMs }
        }
    }
}
