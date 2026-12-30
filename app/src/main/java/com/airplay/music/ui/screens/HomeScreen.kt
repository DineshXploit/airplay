package com.airplay.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airplay.music.data.AlbumGroup
import com.airplay.music.data.Song
import com.airplay.music.ui.AirplayUiState
import com.airplay.music.ui.components.ArtworkImage
import com.airplay.music.ui.components.GlassSurface
import com.airplay.music.ui.components.SongRow
import com.airplay.music.ui.theme.LocalGlassTokens

@Composable
fun HomeScreen(
    state: AirplayUiState,
    bottomContentPadding: Dp,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onShuffleAll: () -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onSongMore: (Song) -> Unit
) {
    val tokens = LocalGlassTokens.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 0.dp,
            bottom = bottomContentPadding
        )
    ) {
        // Compact single-row header respecting status bar insets (fixes #1 and #5)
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
                    text = "Music",
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.textPrimary
                )
                if (state.songs.isNotEmpty()) {
                    GlassSurface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onShuffleAll),
                        shape = CircleShape,
                        elevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = null,
                                tint = tokens.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Shuffle",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Permission or Empty State
        if (!state.hasPermission || state.songs.isEmpty()) {
            item {
                EmptyLibraryState(
                    hasPermission = state.hasPermission,
                    isScanning = state.isScanning,
                    onRequestPermission = onRequestPermission,
                    onRescan = onRescan,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
                )
            }
            return@LazyColumn
        }

        // Hero Continue Listening card — clear primary hierarchy (#13)
        // Opens Now Playing on tap; single Play CTA only if paused (#8)
        val heroSong = state.currentSong ?: state.songs.first()
        item {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(onClick = onOpenNowPlaying),
                shape = RoundedCornerShape(26.dp),
                strong = true,
                elevation = 8.dp
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(200.dp)) {
                    ArtworkImage(
                        uri = heroSong.albumArtUri,
                        seedText = heroSong.displayAlbum,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(26.dp)
                    )
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))))
                    Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                        Text(heroSong.title, style = MaterialTheme.typography.titleLarge,
                            color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("Play now \u25B6", style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.clickable { onPlaySong(heroSong, state.songs) }
                                .padding(vertical = 10.dp))
                    }
                }
            }
        }

        // Albums Horizontal Carousel
        if (state.albums.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(22.dp))
                SectionHeader(title = "Albums", count = "${state.albums.size}")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.albums.take(12), key = { it.albumId }) { album ->
                        Column(
                            modifier = Modifier
                                .width(136.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenAlbum(album) }
                        ) {
                            ArtworkImage(
                                uri = album.albumArtUri,
                                seedText = album.name,
                                modifier = Modifier.size(136.dp),
                                shape = RoundedCornerShape(18.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = album.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Recently Played
        if (state.recentlyPlayed.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                SectionHeader(title = "Recently Played", count = null)
                Spacer(modifier = Modifier.height(4.dp))
            }
            items(state.recentlyPlayed.take(6), key = { "recent_${it.id}" }) { song ->
                SongRow(
                    song = song,
                    isCurrent = state.currentSong?.id == song.id,
                    isPlaying = state.isPlaying,
                    onClick = { onPlaySong(song, state.recentlyPlayed) },
                    onMoreClick = { onSongMore(song) }
                )
            }
        }

        // Most Played
        if (state.mostPlayed.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(20.dp))
                SectionHeader(title = "Most Played", count = null)
                Spacer(modifier = Modifier.height(4.dp))
            }
            items(state.mostPlayed.take(5), key = { "most_${it.id}" }) { song ->
                SongRow(
                    song = song,
                    isCurrent = state.currentSong?.id == song.id,
                    isPlaying = state.isPlaying,
                    onClick = { onPlaySong(song, state.mostPlayed) },
                    onMoreClick = { onSongMore(song) }
                )
            }
        }

        // All Tracks
        item {
            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = tokens.divider
            )
            Spacer(modifier = Modifier.height(16.dp))
            SectionHeader(title = "Your Music", count = "${state.songs.size} songs")
            Spacer(modifier = Modifier.height(4.dp))
        }
        items(state.songs.take(25), key = { "home_${it.id}" }) { song ->
            SongRow(
                song = song,
                isCurrent = state.currentSong?.id == song.id,
                isPlaying = state.isPlaying,
                onClick = { onPlaySong(song, state.songs) },
                onMoreClick = { onSongMore(song) }
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: String?) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = tokens.textPrimary
        )
        if (!count.isNullOrBlank()) {
            Text(
                text = count,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.textSecondary
            )
        }
    }
}

@Composable
private fun EmptyLibraryState(
    hasPermission: Boolean,
    isScanning: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        strong = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = tokens.accentReadable,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = if (!hasPermission) "Access your music" else "No songs found yet",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary
            )
            Text(
                text = if (!hasPermission) {
                    "Allow audio access so Airplay can scan songs stored on your phone."
                } else {
                    "Add MP3, M4A, or FLAC files to your phone and tap rescan."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (isScanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = tokens.accentReadable,
                    strokeWidth = 2.5.dp
                )
            } else {
                Button(
                    onClick = if (!hasPermission) onRequestPermission else onRescan,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accent,
                        contentColor = tokens.onAccent
                    ),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = if (!hasPermission) Icons.Rounded.LibraryMusic else Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (!hasPermission) "Allow Access" else "Rescan Storage")
                }
            }
        }
    }
}
