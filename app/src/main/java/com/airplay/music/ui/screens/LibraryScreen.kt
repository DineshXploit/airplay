package com.airplay.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airplay.music.data.*
import com.airplay.music.ui.AirplayUiState
import com.airplay.music.ui.components.ArtworkImage
import com.airplay.music.ui.components.GlassSurface
import com.airplay.music.ui.components.SongRow
import com.airplay.music.ui.theme.LocalGlassTokens

@Composable
fun LibraryScreen(
    state: AirplayUiState,
    bottomContentPadding: Dp,
    onSelectSubTab: (LibrarySubTab) -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onShuffleList: (List<Song>) -> Unit,
    onSongMore: (Song) -> Unit,
    onOpenAlbum: (AlbumGroup?) -> Unit,
    onOpenArtist: (ArtistGroup?) -> Unit,
    onOpenFolder: (FolderGroup?) -> Unit,
    onOpenPlaylist: (Playlist?) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var showCreatePlaylist by remember { mutableStateOf(false) }

    // Drill-down views for Album, Artist, Folder, Playlist
    state.selectedAlbum?.let { album ->
        DetailSongList(
            title = album.name,
            subtitle = "${album.artist} · ${album.songs.size} songs",
            songs = album.songs,
            currentSong = state.currentSong,
            isPlaying = state.isPlaying,
            bottomContentPadding = bottomContentPadding,
            onBack = { onOpenAlbum(null) },
            onShuffle = { onShuffleList(album.songs) },
            onPlaySong = { onPlaySong(it, album.songs) },
            onSongMore = onSongMore
        )
        return
    }
    state.selectedArtist?.let { artist ->
        DetailSongList(
            title = artist.name,
            subtitle = "${artist.albumCount} albums · ${artist.songs.size} songs",
            songs = artist.songs,
            currentSong = state.currentSong,
            isPlaying = state.isPlaying,
            bottomContentPadding = bottomContentPadding,
            onBack = { onOpenArtist(null) },
            onShuffle = { onShuffleList(artist.songs) },
            onPlaySong = { onPlaySong(it, artist.songs) },
            onSongMore = onSongMore
        )
        return
    }
    state.selectedFolder?.let { folder ->
        DetailSongList(
            title = folder.name,
            subtitle = "${folder.songs.size} songs",
            songs = folder.songs,
            currentSong = state.currentSong,
            isPlaying = state.isPlaying,
            bottomContentPadding = bottomContentPadding,
            onBack = { onOpenFolder(null) },
            onShuffle = { onShuffleList(folder.songs) },
            onPlaySong = { onPlaySong(it, folder.songs) },
            onSongMore = onSongMore
        )
        return
    }
    state.selectedPlaylist?.let { playlist ->
        val byId = state.songs.associateBy { it.id }
        val pSongs = playlist.songIds.mapNotNull { byId[it] }
        DetailSongList(
            title = playlist.name,
            subtitle = "${pSongs.size} songs",
            songs = pSongs,
            currentSong = state.currentSong,
            isPlaying = state.isPlaying,
            bottomContentPadding = bottomContentPadding,
            onBack = { onOpenPlaylist(null) },
            onShuffle = { onShuffleList(pSongs) },
            onPlaySong = { onPlaySong(it, pSongs) },
            onSongMore = onSongMore
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomContentPadding)
    ) {
        // Compact header respecting status bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.textPrimary
                )
                if (state.activeLibrarySubTab == LibrarySubTab.PLAYLISTS) {
                    GlassSurface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showCreatePlaylist = true },
                        shape = CircleShape,
                        elevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = tokens.textPrimary, modifier = Modifier.size(16.dp))
                            Text("New", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                        }
                    }
                }
            }
        }

        // Sub-tab chip strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibrarySubTab.entries.forEach { tab ->
                    val selected = state.activeLibrarySubTab == tab
                    GlassSurface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectSubTab(tab) },
                        shape = CircleShape,
                        elevation = if (selected) 4.dp else 1.dp,
                        tint = if (selected) tokens.accent else tokens.surface
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) tokens.onAccent else tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        when (state.activeLibrarySubTab) {
            LibrarySubTab.SONGS -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sort:", style = MaterialTheme.typography.labelMedium, color = tokens.textSecondary)
                        SortOption.entries.forEach { opt ->
                            val selected = state.sortOption == opt
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) tokens.accentReadable else tokens.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectSort(opt) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                items(state.songs, key = { "lib_${it.id}" }) { song ->
                    SongRow(
                        song = song,
                        isCurrent = state.currentSong?.id == song.id,
                        isPlaying = state.isPlaying,
                        onClick = { onPlaySong(song, state.songs) },
                        onMoreClick = { onSongMore(song) }
                    )
                }
            }

            LibrarySubTab.PLAYLISTS -> {
                if (state.playlists.isEmpty()) {
                    item {
                        Text(
                            text = "No playlists yet. Tap New to create one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.textSecondary,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else {
                    items(state.playlists, key = { it.id }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(pl) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassSurface(
                                modifier = Modifier.size(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                elevation = 2.dp
                            ) {
                                Icon(
                                    Icons.Rounded.QueueMusic,
                                    null,
                                    tint = tokens.accentReadable,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${pl.songIds.size} songs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = tokens.textSecondary
                                )
                            }
                            IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete playlist", tint = tokens.textSecondary)
                            }
                        }
                    }
                }
            }

            LibrarySubTab.ALBUMS -> {
                items(state.albums, key = { "alb_${it.albumId}" }) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAlbum(album) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(
                            uri = album.albumArtUri,
                            seedText = album.name,
                            modifier = Modifier.size(54.dp),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${album.artist} · ${album.songs.size} songs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            LibrarySubTab.ARTISTS -> {
                items(state.artists, key = { "art_${it.name}" }) { artist ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArtist(artist) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassSurface(
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            elevation = 2.dp
                        ) {
                            Icon(
                                Icons.Rounded.Person,
                                null,
                                tint = tokens.accentReadable,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${artist.albumCount} albums · ${artist.songs.size} songs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
            }

            LibrarySubTab.FOLDERS -> {
                items(state.folders, key = { "fld_${it.path}" }) { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenFolder(folder) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassSurface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            elevation = 2.dp
                        ) {
                            Icon(
                                Icons.Rounded.Folder,
                                null,
                                tint = tokens.accentReadable,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${folder.songs.size} songs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Playlist name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) onCreatePlaylist(name)
                        showCreatePlaylist = false
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DetailSongList(
    title: String,
    subtitle: String,
    songs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onShuffle: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onSongMore: (Song) -> Unit
) {
    val tokens = LocalGlassTokens.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomContentPadding)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = tokens.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary
                    )
                }
                if (songs.isNotEmpty()) {
                    IconButton(onClick = onShuffle) {
                        Icon(Icons.Rounded.Shuffle, "Shuffle", tint = tokens.accentReadable)
                    }
                }
            }
        }
        items(songs, key = { "det_${it.id}" }) { song ->
            SongRow(
                song = song,
                isCurrent = currentSong?.id == song.id,
                isPlaying = isPlaying,
                onClick = { onPlaySong(song) },
                onMoreClick = { onSongMore(song) }
            )
        }
    }
}
