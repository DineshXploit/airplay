package com.airplay.music

import com.airplay.music.data.ThemeMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.CompositionLocalProvider
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.airplay.music.data.AppTab
import com.airplay.music.data.Song
import com.airplay.music.ui.AirplayViewModel
import com.airplay.music.ui.components.AmbientGlassBackground
import com.airplay.music.ui.components.ArtworkImage
import com.airplay.music.ui.components.GlassSurface
import com.airplay.music.ui.components.LiquidProgressSlider
import com.airplay.music.ui.screens.*
import com.airplay.music.ui.theme.AirplayTheme
import com.airplay.music.ui.theme.LocalGlassTokens

class MainActivity : ComponentActivity() {

    private val viewModel: AirplayViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val state by viewModel.state.collectAsState()
            var actionSong by remember { mutableStateOf<Song?>(null) }

            val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                viewModel.setPermissionGranted(granted)
            }

            val deleteLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                if (result.resultCode == RESULT_OK) {
                    Toast.makeText(this, "Song deleted", Toast.LENGTH_SHORT).show()
                    viewModel.rescanLibrary()
                }
            }

            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(Unit) {
                val granted = ContextCompat.checkSelfPermission(
                    this@MainActivity, audioPermission
                ) == PackageManager.PERMISSION_GRANTED
                viewModel.setPermissionGranted(granted)
                if (!granted) {
                    permissionLauncher.launch(audioPermission)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val nGranted = ContextCompat.checkSelfPermission(
                        this@MainActivity, Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!nGranted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            val requestDeleteSong: (Song) -> Unit = { song ->
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val pi = MediaStore.createDeleteRequest(contentResolver, listOf(song.contentUri))
                        deleteLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                    } else {
                        contentResolver.delete(song.contentUri, null, null)
                        Toast.makeText(this, "Song deleted", Toast.LENGTH_SHORT).show()
                        viewModel.rescanLibrary()
                    }
                }.onFailure {
                    Toast.makeText(this, "Could not delete file", Toast.LENGTH_SHORT).show()
                }
            }

            AirplayTheme(
                themeMode = state.themeMode,
                dynamicAccent = state.dynamicAccent
            ) {
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val hasMiniPlayer = state.currentSong != null
                // Exact bottom clearance so scrollable content is NEVER covered by Mini Player or Tab Bar (fixes #2, #3, #20)
                val bottomContentPadding = navBarBottom + 86.dp + if (hasMiniPlayer) 76.dp else 0.dp

                Box(modifier = Modifier.fillMaxSize()) {
                    AmbientGlassBackground {
                        when (state.activeTab) {
                            AppTab.HOME -> HomeScreen(
                                state = state,
                                bottomContentPadding = bottomContentPadding,
                                onRequestPermission = { permissionLauncher.launch(audioPermission) },
                                onRescan = { viewModel.rescanLibrary() },
                                onPlaySong = { s, list -> viewModel.playSong(s, list) },
                                onShuffleAll = { viewModel.shuffleAll() },
                                onOpenAlbum = { album ->
                                    viewModel.selectTab(AppTab.LIBRARY)
                                    viewModel.openAlbum(album)
                                },
                                onOpenNowPlaying = { viewModel.setShowNowPlaying(true) },
                                onSongMore = { actionSong = it }
                            )

                            AppTab.LIBRARY -> LibraryScreen(
                                state = state,
                                bottomContentPadding = bottomContentPadding,
                                onSelectSubTab = { viewModel.selectLibrarySubTab(it) },
                                onSelectSort = { viewModel.setSortOption(it) },
                                onPlaySong = { s, list -> viewModel.playSong(s, list) },
                                onShuffleList = { viewModel.shuffleAll(it) },
                                onSongMore = { actionSong = it },
                                onOpenAlbum = { viewModel.openAlbum(it) },
                                onOpenArtist = { viewModel.openArtist(it) },
                                onOpenFolder = { viewModel.openFolder(it) },
                                onOpenPlaylist = { viewModel.openPlaylist(it) },
                                onCreatePlaylist = { viewModel.createPlaylist(it) },
                                onDeletePlaylist = { viewModel.deletePlaylist(it) }
                            )

                            AppTab.SEARCH -> SearchScreen(
                                state = state,
                                bottomContentPadding = bottomContentPadding,
                                onQueryChange = { viewModel.setSearchQuery(it) },
                                onPlaySong = { s, list -> viewModel.playSong(s, list) },
                                onSongMore = { actionSong = it },
                                onOpenAlbum = { album ->
                                    viewModel.selectTab(AppTab.LIBRARY)
                                    viewModel.openAlbum(album)
                                },
                                onOpenArtist = { artist ->
                                    viewModel.selectTab(AppTab.LIBRARY)
                                    viewModel.openArtist(artist)
                                }
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                state = state,
                                bottomContentPadding = bottomContentPadding,
                                onSelectTheme = { viewModel.setThemeMode(it) },
                                onOpenEqualizer = { viewModel.setShowEqSheet(true) },
                                onOpenSleepTimer = { viewModel.setShowSleepTimerSheet(true) },
                                onSetCrossfade = { viewModel.setCrossfadeSec(it) },
                                onSetGapless = { viewModel.setGaplessEnabled(it) },
                                onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                                onSetMinDuration = { viewModel.setMinDurationSec(it) },
                                onRescan = { viewModel.rescanLibrary() }
                            )
                        }

                        // Floating Bottom Mini Player + Liquid Glass Tab Bar with proper navigationBarsPadding
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            state.currentSong?.let { song ->
                                val progress = if (state.durationMs > 0L) {
                                    (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                MiniPlayerBar(
                                    song = song,
                                    isPlaying = state.isPlaying,
                                    progressFraction = progress,
                                    onClick = { viewModel.setShowNowPlaying(true) },
                                    onTogglePlay = { viewModel.togglePlayPause() },
                                    onNext = { viewModel.skipNext() }
                                )
                            }

                            FloatingGlassTabBar(
                                activeTab = state.activeTab,
                                onSelectTab = { viewModel.selectTab(it) }
                            )
                        }
                    }

                    // Full-screen Now Playing Overlay
                    AnimatedVisibility(
                        visible = state.showNowPlaying && state.currentSong != null,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                    ) {
                        AirplayTheme(themeMode = ThemeMode.DARK, dynamicAccent = Color.White) {
                        NowPlayingScreen(
                            state = state,
                            onDismiss = { viewModel.setShowNowPlaying(false) },
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onNext = { viewModel.skipNext() },
                            onPrevious = { viewModel.skipPrevious() },
                            onSeekFraction = { viewModel.seekToFraction(it) },
                            onToggleShuffle = { viewModel.toggleShuffle() },
                            onCycleRepeat = { viewModel.cycleRepeatMode() },
                            onPlaySongFromQueue = { viewModel.playSong(it, state.queue) },
                            onOpenQueue = { viewModel.setShowQueueSheet(true) },
                            onOpenLyrics = { viewModel.setShowLyricsSheet(true) },
                            onOpenEq = { viewModel.setShowEqSheet(true) },
                            onOpenSleepTimer = { viewModel.setShowSleepTimerSheet(true) },
                            onMoreSong = { actionSong = it }
                        )
                        }
                    }
                }

                // Bottom Sheets
                if (state.showQueueSheet) {
                    QueueSheet(
                        state = state,
                        onDismiss = { viewModel.setShowQueueSheet(false) },
                        onPlaySong = { viewModel.playSong(it, state.queue) },
                        onRemoveAt = { viewModel.removeFromQueue(it) }
                    )
                }
                if (state.showLyricsSheet) {
                    LyricsSheet(
                        state = state,
                        onDismiss = { viewModel.setShowLyricsSheet(false) },
                        onSaveLyrics = { id, text -> viewModel.saveCustomLyrics(id, text) }
                    )
                }
                if (state.showEqSheet) {
                    EqualizerSheet(
                        state = state,
                        onDismiss = { viewModel.setShowEqSheet(false) },
                        onToggleEq = { viewModel.setEqEnabled(it) },
                        onPreset = { viewModel.applyEqPreset(it) },
                        onBandChange = { idx, lvl -> viewModel.setEqBandLevel(idx, lvl) },
                        onBassBoostChange = { viewModel.setBassBoost(it) }
                    )
                }
                if (state.showSleepTimerSheet) {
                    SleepTimerSheet(
                        remainingSec = state.sleepTimerRemainingSec,
                        onDismiss = { viewModel.setShowSleepTimerSheet(false) },
                        onStartTimer = { viewModel.startSleepTimer(it) }
                    )
                }
                actionSong?.let { song ->
                    SongActionsSheet(
                        song = song,
                        playlists = state.playlists,
                        onDismiss = { actionSong = null },
                        onPlayNext = { viewModel.playNextInQueue(it) },
                        onAddToQueue = { viewModel.addToQueue(it) },
                        onAddToPlaylist = { pid, sid -> viewModel.addSongToPlaylist(pid, sid) },
                        onShare = { viewModel.shareSong(it) },
                        onSetRingtone = { viewModel.setAsRingtone(it) },
                        onDelete = requestDeleteSong
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    song: Song,
    isPlaying: Boolean,
    progressFraction: Float,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    val dark = LocalGlassTokens.current.copy(
        surfaceStrong = Color(0xEB3A3A3C), textPrimary = Color.White,
        textSecondary = Color(0xFFC7C7CC), accent = Color.White, accentReadable = Color.White
    )
    CompositionLocalProvider(LocalGlassTokens provides dark) {
        MiniPlayerContent(song, isPlaying, progressFraction, onClick, onTogglePlay, onNext)
    }
}

@Composable
private fun MiniPlayerContent(
    song: Song,
    isPlaying: Boolean,
    progressFraction: Float,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        strong = true,
        elevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkImage(
                    uri = song.albumArtUri,
                    seedText = song.displayAlbum,
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(10.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.displayArtist,
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onTogglePlay, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = tokens.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            // Same unified progress style as Now Playing (non-interactive hairline bar)
            LiquidProgressSlider(
                valueFraction = progressFraction,
                onValueChangeFinished = {},
                interactive = false,
                height = 3.dp
            )
        }
    }
}

/**
 * Floating Liquid Glass Tab Bar matching Apple's iOS 26/27 pattern:
 * - Main capsule: Home, Library, Settings (unified monochrome vector icons — filled when active, outline when inactive)
 * - Separate circular Search glass button (ONLY shown when not already on Search screen, avoiding duplicate search controls!)
 */
@Composable
private fun FloatingGlassTabBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        strong = true,
        elevation = 8.dp
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(6.dp)) {
            TabPillItem("Home", activeTab == AppTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home,
                { onSelectTab(AppTab.HOME) }, Modifier.weight(1f))
            TabPillItem("Search", activeTab == AppTab.SEARCH, Icons.Rounded.Search, Icons.Outlined.Search,
                { onSelectTab(AppTab.SEARCH) }, Modifier.weight(1f))
            TabPillItem("Library", activeTab == AppTab.LIBRARY, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic,
                { onSelectTab(AppTab.LIBRARY) }, Modifier.weight(1f))
            TabPillItem("Settings", activeTab == AppTab.SETTINGS, Icons.Rounded.Settings, Icons.Outlined.Settings,
                { onSelectTab(AppTab.SETTINGS) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TabPillItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val pillBg = if (selected) {
        if (tokens.isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF0F172A).copy(alpha = 0.08f)
    } else Color.Transparent
    val tint = if (selected) tokens.accentReadable else tokens.textSecondary

    Column(
        modifier = modifier
            .clip(CircleShape)
            .background(pillBg)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            maxLines = 1
        )
    }
}
