package com.airplay.music.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.airplay.music.data.*
import com.airplay.music.playback.AirplayPlaybackService
import com.airplay.music.widget.AirplayWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

data class AirplayUiState(
    val hasPermission: Boolean = false,
    val isScanning: Boolean = false,
    val songs: List<Song> = emptyList(),
    val albums: List<AlbumGroup> = emptyList(),
    val artists: List<ArtistGroup> = emptyList(),
    val folders: List<FolderGroup> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val recentlyPlayed: List<Song> = emptyList(),
    val mostPlayed: List<Song> = emptyList(),
    val queue: List<Song> = emptyList(),
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val dynamicAccent: Color = Color(0xFF0E6BA8),
    val themeMode: ThemeMode = ThemeMode.DARK,
    val sortOption: SortOption = SortOption.TITLE,
    val playbackSpeed: Float = 1.0f,
    val crossfadeSec: Int = 0,
    val gaplessEnabled: Boolean = true,
    val minDurationSec: Int = 10,
    val sleepTimerRemainingSec: Int = 0,
    val lyrics: List<LyricLine> = emptyList(),
    val rawLyricsText: String = "",
    val eqEnabled: Boolean = false,
    val eqBassBoost: Int = 0,
    val eqBands: List<EqBandInfo> = emptyList(),
    val eqPresetName: String = "Flat",
    val searchQuery: String = "",
    val activeTab: AppTab = AppTab.HOME,
    val activeLibrarySubTab: LibrarySubTab = LibrarySubTab.SONGS,
    val showNowPlaying: Boolean = false,
    val showQueueSheet: Boolean = false,
    val showLyricsSheet: Boolean = false,
    val showEqSheet: Boolean = false,
    val showSleepTimerSheet: Boolean = false,
    val selectedAlbum: AlbumGroup? = null,
    val selectedArtist: ArtistGroup? = null,
    val selectedFolder: FolderGroup? = null,
    val selectedPlaylist: Playlist? = null,
    val lastRestoredSongId: Long = -1L
)

class AirplayViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = MediaRepository(application)
    private val prefs = AirplayPrefs(application)
    private val imageLoader = ImageLoader(application)

    private val _state = MutableStateFlow(
        AirplayUiState(
            themeMode = prefs.themeMode,
            sortOption = prefs.sortOption,
            playbackSpeed = prefs.playbackSpeed,
            crossfadeSec = prefs.crossfadeSec,
            gaplessEnabled = prefs.gaplessEnabled,
            minDurationSec = prefs.minDurationSec,
            eqEnabled = prefs.eqEnabled,
            eqBassBoost = prefs.eqBassBoost,
            eqPresetName = prefs.eqPresetName,
            playlists = prefs.getPlaylists(),
            lastRestoredSongId = prefs.lastSongId
        )
    )
    val state: StateFlow<AirplayUiState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var sleepTimerJob: Job? = null
    private var positionJob: Job? = null
    private var lastSavedPosMs: Long = 0L

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            syncWidget()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId?.toLongOrNull() ?: return
            val song = _state.value.songs.find { it.id == id }
                ?: _state.value.queue.find { it.id == id }
            if (song != null) {
                prefs.lastSongId = song.id
                prefs.recordPlayed(song.id)
                _state.update { it.copy(currentSong = song, durationMs = song.durationMs, positionMs = 0L) }
                refreshHistoryLists()
                extractAccentColor(song)
                loadLyricsFor(song)
                syncWidget()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val p = controller ?: return
            if (playbackState == Player.STATE_READY) {
                _state.update { it.copy(durationMs = p.duration.coerceAtLeast(it.currentSong?.durationMs ?: 0L)) }
                initAudioEffects(0)
            }
        }
    }

    init {
        connectController()
        startPositionTicker()
    }

    private fun connectController() {
        viewModelScope.launch {
            runCatching {
                val token = SessionToken(
                    getApplication(),
                    ComponentName(getApplication(), AirplayPlaybackService::class.java)
                )
                val mc = MediaController.Builder(getApplication(), token).buildAsync().await()
                controller = mc
                mc.addListener(playerListener)
                mc.playbackParameters = PlaybackParameters(prefs.playbackSpeed)
                initAudioEffects(0)
            }
        }
    }

    private fun initAudioEffects(audioSessionId: Int) {
        if (equalizer != null) return
        runCatching {
            val eq = Equalizer(0, audioSessionId).apply {
                enabled = _state.value.eqEnabled
            }
            val bb = BassBoost(0, audioSessionId).apply {
                enabled = _state.value.eqEnabled
                if (strengthSupported) {
                    setStrength(_state.value.eqBassBoost.toShort())
                }
            }
            equalizer = eq
            bassBoost = bb
            refreshEqBands()
        }
    }

    private fun refreshEqBands() {
        val eq = equalizer ?: return
        val range = eq.bandLevelRange
        val bands = (0 until eq.numberOfBands).map { i ->
            val idx = i.toShort()
            EqBandInfo(
                index = idx,
                centerFreqHz = eq.getCenterFreq(idx) / 1000,
                levelMb = eq.getBandLevel(idx),
                minMb = range[0],
                maxMb = range[1]
            )
        }
        _state.update { it.copy(eqBands = bands) }
    }

    fun setPermissionGranted(granted: Boolean) {
        _state.update { it.copy(hasPermission = granted) }
        if (granted) rescanLibrary()
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            _state.update { it.copy(isScanning = true) }
            val rawSongs = repo.scanDeviceSongs(minDurationMs = _state.value.minDurationSec * 1000L)
            val sorted = repo.sortSongs(rawSongs, _state.value.sortOption)
            val albums = repo.groupByAlbum(sorted)
            val artists = repo.groupByArtist(sorted)
            val folders = repo.groupByFolder(sorted)

            _state.update {
                it.copy(
                    isScanning = false,
                    songs = sorted,
                    albums = albums,
                    artists = artists,
                    folders = folders,
                    playlists = prefs.getPlaylists()
                )
            }
            refreshHistoryLists()
            restoreLastSongIfNeeded(sorted)
        }
    }

    private fun restoreLastSongIfNeeded(songs: List<Song>) {
        if (_state.value.currentSong != null || songs.isEmpty()) return
        val savedId = prefs.lastSongId
        val restored = songs.find { it.id == savedId } ?: songs.firstOrNull() ?: return
        val savedPos = if (restored.id == savedId) prefs.lastPositionMs else 0L
        _state.update {
            it.copy(
                currentSong = restored,
                positionMs = savedPos,
                durationMs = restored.durationMs,
                queue = songs
            )
        }
        extractAccentColor(restored)
        loadLyricsFor(restored)
        syncWidget()
    }

    private fun refreshHistoryLists() {
        val byId = _state.value.songs.associateBy { it.id }
        val recent = prefs.getRecentlyPlayedIds().mapNotNull { byId[it] }
        val counts = prefs.getPlayCounts()
        val most = _state.value.songs
            .filter { (counts[it.id] ?: 0) > 0 }
            .sortedByDescending { counts[it.id] ?: 0 }
            .take(20)
        _state.update { it.copy(recentlyPlayed = recent, mostPlayed = most) }
    }

    private fun startPositionTicker() {
        positionJob?.cancel()
        positionJob = viewModelScope.launch {
            while (true) {
                val p = controller
                if (p != null && _state.value.isPlaying) {
                    val pos = p.currentPosition.coerceAtLeast(0L)
                    val dur = p.duration.coerceAtLeast(_state.value.currentSong?.durationMs ?: 0L)
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }

                    // Persist position every ~4 seconds
                    if (abs(pos - lastSavedPosMs) > 4_000L) {
                        lastSavedPosMs = pos
                        prefs.lastPositionMs = pos
                    }

                    // Crossfade volume envelope near end of track
                    val cfSec = _state.value.crossfadeSec
                    if (cfSec > 0 && dur > cfSec * 2000L && p.hasNextMediaItem()) {
                        val remainingMs = dur - pos
                        val fadeWindowMs = cfSec * 1000L
                        if (remainingMs in 1..fadeWindowMs) {
                            val vol = (remainingMs.toFloat() / fadeWindowMs.toFloat()).coerceIn(0.08f, 1f)
                            p.volume = vol
                        } else if (pos < fadeWindowMs) {
                            val vol = (pos.toFloat() / fadeWindowMs.toFloat()).coerceIn(0.15f, 1f)
                            p.volume = vol
                        } else if (p.volume < 0.99f) {
                            p.volume = 1f
                        }
                    } else if (p.volume < 0.99f) {
                        p.volume = 1f
                    }
                }
                delay(450L)
            }
        }
    }

    // --- Playback actions ---

    fun playSong(song: Song, fromList: List<Song> = _state.value.songs) {
        val p = controller
        val queue = if (fromList.isEmpty()) listOf(song) else fromList
        val startIndex = queue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        val resumePos = if (song.id == prefs.lastSongId && _state.value.currentSong?.id == song.id && _state.value.positionMs > 0L && !(_state.value.isPlaying)) {
            _state.value.positionMs
        } else 0L

        _state.update {
            it.copy(
                queue = queue,
                currentSong = song,
                durationMs = song.durationMs,
                positionMs = resumePos,
                isPlaying = true
            )
        }
        prefs.lastSongId = song.id
        prefs.recordPlayed(song.id)
        refreshHistoryLists()
        extractAccentColor(song)
        loadLyricsFor(song)

        if (p != null) {
            p.setMediaItems(queue.map { it.toMediaItem() }, startIndex, resumePos)
            p.prepare()
            p.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
            p.play()
        }
        syncWidget()
    }

    fun togglePlayPause() {
        val p = controller ?: return
        val current = _state.value.currentSong
        if (p.mediaItemCount == 0 && current != null) {
            playSong(current, _state.value.queue.ifEmpty { _state.value.songs })
            return
        }
        if (p.isPlaying) {
            p.pause()
            prefs.lastPositionMs = p.currentPosition
        } else {
            p.play()
        }
    }

    fun seekToFraction(fraction: Float) {
        val dur = _state.value.durationMs.coerceAtLeast(1L)
        val targetMs = (dur * fraction.coerceIn(0f, 1f)).toLong()
        controller?.seekTo(targetMs)
        prefs.lastPositionMs = targetMs
        _state.update { it.copy(positionMs = targetMs) }
    }

    fun skipNext() {
        val p = controller ?: return
        if (p.hasNextMediaItem()) {
            p.seekToNext()
        } else if (_state.value.queue.isNotEmpty()) {
            playSong(_state.value.queue.first(), _state.value.queue)
        }
    }

    fun skipPrevious() {
        val p = controller ?: return
        if (p.currentPosition > 3_500L) {
            p.seekTo(0L)
        } else if (p.hasPreviousMediaItem()) {
            p.seekToPrevious()
        } else if (_state.value.queue.isNotEmpty()) {
            playSong(_state.value.queue.last(), _state.value.queue)
        }
    }

    fun shuffleAll(list: List<Song> = _state.value.songs) {
        if (list.isEmpty()) return
        val shuffled = list.shuffled()
        _state.update { it.copy(shuffleEnabled = true) }
        playSong(shuffled.first(), shuffled)
    }

    fun toggleShuffle() {
        val next = !_state.value.shuffleEnabled
        controller?.shuffleModeEnabled = next
        _state.update { it.copy(shuffleEnabled = next) }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        controller?.repeatMode = when (next) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun playNextInQueue(song: Song) {
        val p = controller
        val currentQueue = _state.value.queue.toMutableList()
        val currentIdx = currentQueue.indexOfFirst { it.id == _state.value.currentSong?.id }
        val insertIdx = if (currentIdx >= 0) currentIdx + 1 else 0
        currentQueue.add(insertIdx.coerceIn(0, currentQueue.size), song)
        _state.update { it.copy(queue = currentQueue) }
        p?.addMediaItem(insertIdx.coerceAtMost(p.mediaItemCount), song.toMediaItem())
        Toast.makeText(getApplication(), "Added to Play Next", Toast.LENGTH_SHORT).show()
    }

    fun addToQueue(song: Song) {
        val p = controller
        val currentQueue = _state.value.queue.toMutableList()
        currentQueue.add(song)
        _state.update { it.copy(queue = currentQueue) }
        p?.addMediaItem(song.toMediaItem())
        Toast.makeText(getApplication(), "Added to Queue", Toast.LENGTH_SHORT).show()
    }

    fun removeFromQueue(index: Int) {
        val q = _state.value.queue.toMutableList()
        if (index !in q.indices) return
        q.removeAt(index)
        _state.update { it.copy(queue = q) }
        controller?.removeMediaItem(index)
    }

    // --- Audio Settings ---

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        prefs.playbackSpeed = clamped
        controller?.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setCrossfadeSec(sec: Int) {
        val clamped = sec.coerceIn(0, 12)
        prefs.crossfadeSec = clamped
        _state.update { it.copy(crossfadeSec = clamped) }
    }

    fun setGaplessEnabled(enabled: Boolean) {
        prefs.gaplessEnabled = enabled
        _state.update { it.copy(gaplessEnabled = enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.themeMode = mode
        _state.update { it.copy(themeMode = mode) }
    }

    fun setSortOption(option: SortOption) {
        prefs.sortOption = option
        val sorted = repo.sortSongs(_state.value.songs, option)
        _state.update { it.copy(sortOption = option, songs = sorted) }
    }

    fun setMinDurationSec(sec: Int) {
        prefs.minDurationSec = sec
        _state.update { it.copy(minDurationSec = sec) }
        if (_state.value.hasPermission) rescanLibrary()
    }

    // --- Sleep Timer ---

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = 0) }
            return
        }
        val totalSec = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSec) }
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            controller?.pause()
            Toast.makeText(getApplication(), "Sleep timer ended — paused playback", Toast.LENGTH_SHORT).show()
        }
    }

    // --- Equalizer ---

    fun setEqEnabled(enabled: Boolean) {
        prefs.eqEnabled = enabled
        equalizer?.enabled = enabled
        bassBoost?.enabled = enabled
        _state.update { it.copy(eqEnabled = enabled) }
    }

    fun setEqBandLevel(index: Short, levelMb: Int) {
        runCatching { equalizer?.setBandLevel(index, levelMb.toShort()) }
        refreshEqBands()
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        prefs.eqBassBoost = clamped
        runCatching {
            if (bassBoost?.strengthSupported == true) {
                bassBoost?.setStrength(clamped.toShort())
            }
        }
        _state.update { it.copy(eqBassBoost = clamped) }
    }

    fun applyEqPreset(presetName: String) {
        val eq = equalizer ?: return
        val range = eq.bandLevelRange
        val min = range[0].toInt()
        val max = range[1].toInt()
        val mid = 0
        val count = eq.numberOfBands.toInt()
        val curve = when (presetName) {
            "Bass" -> List(count) { i -> if (i <= 1) (max * 0.65f).toInt() else mid }
            "Vocal" -> List(count) { i -> if (i in 1..count - 2) (max * 0.45f).toInt() else (min * 0.15f).toInt() }
            "Rock" -> List(count) { i -> if (i == 0 || i == count - 1) (max * 0.55f).toInt() else (min * 0.1f).toInt() }
            "Pop" -> List(count) { i -> if (i == count / 2) (max * 0.45f).toInt() else mid }
            else -> List(count) { mid }
        }
        curve.forEachIndexed { idx, lvl ->
            runCatching { eq.setBandLevel(idx.toShort(), lvl.coerceIn(min, max).toShort()) }
        }
        prefs.eqPresetName = presetName
        _state.update { it.copy(eqPresetName = presetName) }
        refreshEqBands()
    }

    // --- Playlists ---

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        val updated = prefs.createPlaylist(name)
        _state.update { it.copy(playlists = updated) }
    }

    fun deletePlaylist(id: String) {
        val updated = prefs.deletePlaylist(id)
        _state.update {
            it.copy(
                playlists = updated,
                selectedPlaylist = if (it.selectedPlaylist?.id == id) null else it.selectedPlaylist
            )
        }
    }

    fun addSongToPlaylist(playlistId: String, songId: Long) {
        val updated = prefs.addSongToPlaylist(playlistId, songId)
        _state.update { st ->
            st.copy(
                playlists = updated,
                selectedPlaylist = updated.find { it.id == st.selectedPlaylist?.id }
            )
        }
        Toast.makeText(getApplication(), "Added to playlist", Toast.LENGTH_SHORT).show()
    }

    fun removeSongFromPlaylist(playlistId: String, songId: Long) {
        val updated = prefs.removeSongFromPlaylist(playlistId, songId)
        _state.update { st ->
            st.copy(
                playlists = updated,
                selectedPlaylist = updated.find { it.id == st.selectedPlaylist?.id }
            )
        }
    }

    // --- Lyrics ---

    private fun loadLyricsFor(song: Song) {
        viewModelScope.launch {
            val saved = prefs.getLyricsText(song.id)
            if (!saved.isNullOrBlank()) {
                _state.update {
                    it.copy(
                        rawLyricsText = saved,
                        lyrics = MediaRepository.parseLrc(saved)
                    )
                }
                return@launch
            }
            val sidecar = repo.loadSidecarLyrics(song)
            _state.update {
                it.copy(
                    lyrics = sidecar,
                    rawLyricsText = sidecar.joinToString("\n") { line -> line.text }
                )
            }
        }
    }

    fun saveCustomLyrics(songId: Long, text: String) {
        prefs.saveLyricsText(songId, text)
        _state.update {
            it.copy(
                rawLyricsText = text,
                lyrics = MediaRepository.parseLrc(text)
            )
        }
    }

    // --- Dynamic Accent Color from Album Art ---

    private fun extractAccentColor(song: Song) {
        viewModelScope.launch(Dispatchers.IO) {
            val defaultColor = Color(0xFF0E6BA8)
            val extracted = runCatching {
                val request = ImageRequest.Builder(getApplication())
                    .data(song.albumArtUri)
                    .allowHardware(false)
                    .size(128)
                    .build()
                val result = imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bmp: Bitmap? = (result.drawable as? BitmapDrawable)?.bitmap
                    if (bmp != null) {
                        val palette = Palette.from(bmp).generate()
                        val intColor = palette.getVibrantColor(
                            palette.getDominantColor(0xFF0E6BA8.toInt())
                        )
                        Color(intColor)
                    } else defaultColor
                } else defaultColor
            }.getOrDefault(defaultColor)

            withContext(Dispatchers.Main) {
                _state.update { it.copy(dynamicAccent = extracted) }
            }
        }
    }

    // --- Track Actions ---

    fun shareSong(song: Song) = repo.shareSong(song)
    fun setAsRingtone(song: Song) = repo.setAsRingtone(song)

    private fun syncWidget() {
        val song = _state.value.currentSong
        AirplayWidgetProvider.updateAll(
            context = getApplication(),
            title = song?.title ?: "Airplay",
            artist = song?.displayArtist ?: "Tap to play music",
            isPlaying = _state.value.isPlaying
        )
    }

    // --- Navigation & Sheet State ---

    fun selectTab(tab: AppTab) = _state.update {
        it.copy(
            activeTab = tab,
            selectedAlbum = null,
            selectedArtist = null,
            selectedFolder = null,
            selectedPlaylist = null
        )
    }

    fun selectLibrarySubTab(sub: LibrarySubTab) = _state.update {
        it.copy(
            activeLibrarySubTab = sub,
            selectedAlbum = null,
            selectedArtist = null,
            selectedFolder = null,
            selectedPlaylist = null
        )
    }

    fun setSearchQuery(q: String) = _state.update { it.copy(searchQuery = q) }
    fun setShowNowPlaying(show: Boolean) = _state.update { it.copy(showNowPlaying = show) }
    fun setShowQueueSheet(show: Boolean) = _state.update { it.copy(showQueueSheet = show) }
    fun setShowLyricsSheet(show: Boolean) = _state.update { it.copy(showLyricsSheet = show) }
    fun setShowEqSheet(show: Boolean) = _state.update { it.copy(showEqSheet = show) }
    fun setShowSleepTimerSheet(show: Boolean) = _state.update { it.copy(showSleepTimerSheet = show) }
    fun openAlbum(album: AlbumGroup?) = _state.update { it.copy(selectedAlbum = album) }
    fun openArtist(artist: ArtistGroup?) = _state.update { it.copy(selectedArtist = artist) }
    fun openFolder(folder: FolderGroup?) = _state.update { it.copy(selectedFolder = folder) }
    fun openPlaylist(playlist: Playlist?) = _state.update { it.copy(selectedPlaylist = playlist) }

    private fun Song.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(displayArtist)
                    .setAlbumTitle(displayAlbum)
                    .setArtworkUri(albumArtUri)
                    .build()
            )
            .build()

    override fun onCleared() {
        positionJob?.cancel()
        sleepTimerJob?.cancel()
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        controller?.release()
        super.onCleared()
    }
}
