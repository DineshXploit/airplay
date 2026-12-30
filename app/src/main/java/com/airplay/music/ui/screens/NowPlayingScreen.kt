package com.airplay.music.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airplay.music.data.RepeatModeState
import com.airplay.music.data.Song
import com.airplay.music.ui.AirplayUiState
import com.airplay.music.ui.components.AmbientGlassBackground
import com.airplay.music.ui.components.ArtworkImage
import com.airplay.music.ui.components.LiquidProgressSlider
import com.airplay.music.ui.components.formatDurationMs
import com.airplay.music.ui.theme.LocalGlassTokens

/**
 * Full-screen Now Playing player:
 * - Rounded-square album art (NO vinyl/CD hole cutout — fixes #18)
 * - Swipe left/right HorizontalPager for Next/Previous track (feature #10)
 * - Unified LiquidProgressSlider (fixes #15)
 * - Plain high-contrast symbols inside glass container (no glass-on-glass)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    state: AirplayUiState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onPlaySongFromQueue: (Song) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenEq: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onMoreSong: (Song) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val song = state.currentSong ?: return
    val queue = state.queue.ifEmpty { listOf(song) }
    val currentIndex = queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)

    val pagerState = rememberPagerState(initialPage = currentIndex, pageCount = { queue.size })

    // Sync pager when track changes from notification/buttons
    LaunchedEffect(currentIndex, queue.size) {
        if (pagerState.currentPage != currentIndex && currentIndex in queue.indices) {
            pagerState.animateScrollToPage(currentIndex)
        }
    }

    // Trigger track change when user swipes artwork
    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage != currentIndex && pagerState.settledPage in queue.indices) {
            onPlaySongFromQueue(queue[pagerState.settledPage])
        }
    }

    var draggingFraction by remember { mutableStateOf<Float?>(null) }
    var lastPosFraction by remember { mutableFloatStateOf(0f) }
    val progress = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    lastPosFraction = draggingFraction ?: progress

    AmbientGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = song.displayAlbum,
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
                IconButton(onClick = { onMoreSong(song) }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "More options",
                        tint = tokens.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Swipeable rounded-square artwork pager (no vinyl/CD cutout!)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) { page ->
                val item = queue[page]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .shadow(18.dp, RoundedCornerShape(28.dp))
                ) {
                    ArtworkImage(
                        uri = item.albumArtUri,
                        seedText = item.displayAlbum,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Track title & artist
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = tokens.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.displayArtist,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Normal,
                    color = tokens.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Unified straight progress slider
            LiquidProgressSlider(
                valueFraction = lastPosFraction,
                onValueChanging = { draggingFraction = it },
                onValueChangeFinished = {
                    draggingFraction = null
                    onSeekFraction(it)
                }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val displayedMs = ((draggingFraction ?: progress) * state.durationMs).toLong()
                Text(
                    text = formatDurationMs(displayedMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary
                )
                Text(
                    text = formatDurationMs(state.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Transport Controls (plain clean symbols, NO glass-on-glass)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (state.shuffleEnabled) tokens.accentReadable else tokens.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.size(52.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(68.dp)) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) "Pause" else "Play",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(50.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(52.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (state.repeatMode == RepeatModeState.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (state.repeatMode != RepeatModeState.OFF) tokens.accentReadable else tokens.textSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Secondary tool row: Lyrics, Equalizer, Sleep Timer, Queue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenLyrics) {
                    Icon(Icons.Rounded.Lyrics, "Lyrics", tint = tokens.textSecondary)
                }
                IconButton(onClick = onOpenEq) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        "Equalizer",
                        tint = if (state.eqEnabled) tokens.accentReadable else tokens.textSecondary
                    )
                }
                IconButton(onClick = onOpenSleepTimer) {
                    Icon(
                        Icons.Rounded.Bedtime,
                        "Sleep timer",
                        tint = if (state.sleepTimerRemainingSec > 0) tokens.accentReadable else tokens.textSecondary
                    )
                }
                IconButton(onClick = onOpenQueue) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", tint = tokens.textSecondary)
                }
            }
        }
    }
}
