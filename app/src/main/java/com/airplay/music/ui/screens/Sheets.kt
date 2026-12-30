package com.airplay.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airplay.music.data.Playlist
import com.airplay.music.data.Song
import com.airplay.music.ui.AirplayUiState
import com.airplay.music.ui.components.GlassSurface
import com.airplay.music.ui.theme.LocalGlassTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    state: AirplayUiState,
    onDismiss: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onRemoveAt: (Int) -> Unit
) {
    val tokens = LocalGlassTokens.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.backgroundMid,
        contentColor = tokens.textPrimary
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                text = "Up Next (${state.queue.size})",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                itemsIndexed(state.queue) { idx, song ->
                    val current = state.currentSong?.id == song.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlaySong(song) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                                color = if (current) tokens.accentReadable else tokens.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.displayArtist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!current) {
                            IconButton(onClick = { onRemoveAt(idx) }) {
                                Icon(Icons.Rounded.Close, "Remove", tint = tokens.textSecondary)
                            }
                        }
                    }
                    HorizontalDivider(color = tokens.divider)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsSheet(
    state: AirplayUiState,
    onDismiss: () -> Unit,
    onSaveLyrics: (Long, String) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val song = state.currentSong ?: return
    var editing by remember { mutableStateOf(state.lyrics.isEmpty()) }
    var draft by remember(song.id, state.rawLyricsText) { mutableStateOf(state.rawLyricsText) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.backgroundMid,
        contentColor = tokens.textPrimary
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lyrics", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                TextButton(onClick = { editing = !editing }) {
                    Text(if (editing) "View" else "Edit")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (editing) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Paste lyrics or LRC lines...") },
                    modifier = Modifier.fillMaxWidth().height(200.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSaveLyrics(song.id, draft)
                        editing = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accent,
                        contentColor = tokens.onAccent
                    ),
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Lyrics")
                }
            } else if (state.lyrics.isEmpty()) {
                Text(
                    text = "No lyrics found for this song yet. Tap Edit to paste lyrics or add a matching .lrc file.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                val activeIdx = state.lyrics.indexOfLast { it.timeMs <= state.positionMs }.coerceAtLeast(0)
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    itemsIndexed(state.lyrics) { idx, line ->
                        val active = idx == activeIdx
                        Text(
                            text = line.text,
                            style = if (active) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) tokens.accentReadable else tokens.textSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    state: AirplayUiState,
    onDismiss: () -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onPreset: (String) -> Unit,
    onBandChange: (Short, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val presets = listOf("Flat", "Bass", "Vocal", "Rock", "Pop")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.backgroundMid,
        contentColor = tokens.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Equalizer", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
                Switch(
                    checked = state.eqEnabled,
                    onCheckedChange = onToggleEq,
                    colors = SwitchDefaults.colors(checkedTrackColor = tokens.accent)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    val selected = state.eqPresetName == preset
                    GlassSurface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onPreset(preset) },
                        shape = CircleShape,
                        elevation = 2.dp,
                        tint = if (selected) tokens.accent else tokens.surface
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) tokens.onAccent else tokens.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (state.eqBands.isEmpty()) {
                Text(
                    text = "Start playing a song to adjust frequency bands.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textSecondary
                )
            } else {
                state.eqBands.forEach { band ->
                    val hzLabel = if (band.centerFreqHz >= 1000) "${band.centerFreqHz / 1000} kHz" else "${band.centerFreqHz} Hz"
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(hzLabel, style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                            Text("${band.levelMb / 100} dB", style = MaterialTheme.typography.labelMedium, color = tokens.accentReadable)
                        }
                        Slider(
                            value = band.levelMb.toFloat(),
                            onValueChange = { onBandChange(band.index, it.toInt()) },
                            valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                            enabled = state.eqEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = tokens.accentReadable,
                                activeTrackColor = tokens.accentReadable
                            )
                        )
                    }
                }
            }

            // Bass Boost
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Bass Boost", style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
                    Text("${state.eqBassBoost / 10}%", style = MaterialTheme.typography.labelMedium, color = tokens.accentReadable)
                }
                Slider(
                    value = state.eqBassBoost.toFloat(),
                    onValueChange = { onBassBoostChange(it.toInt()) },
                    valueRange = 0f..1000f,
                    enabled = state.eqEnabled,
                    colors = SliderDefaults.colors(
                        thumbColor = tokens.accentReadable,
                        activeTrackColor = tokens.accentReadable
                    )
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    remainingSec: Int,
    onDismiss: () -> Unit,
    onStartTimer: (Int) -> Unit
) {
    val tokens = LocalGlassTokens.current
    val options = listOf(0 to "Off", 10 to "10 min", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.backgroundMid,
        contentColor = tokens.textPrimary
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("Sleep Timer", style = MaterialTheme.typography.titleLarge, color = tokens.textPrimary)
            if (remainingSec > 0) {
                Text(
                    text = "Stops in ${(remainingSec / 60)}m ${remainingSec % 60}s",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.accentReadable,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            options.forEach { (mins, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onStartTimer(mins)
                            onDismiss()
                        }
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                }
                HorizontalDivider(color = tokens.divider)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionsSheet(
    song: Song,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (String, Long) -> Unit,
    onShare: (Song) -> Unit,
    onSetRingtone: (Song) -> Unit,
    onDelete: (Song) -> Unit
) {
    val tokens = LocalGlassTokens.current
    var showPlaylists by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.backgroundMid,
        contentColor = tokens.textPrimary
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.displayArtist,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            HorizontalDivider(color = tokens.divider)

            if (showPlaylists) {
                if (playlists.isEmpty()) {
                    Text(
                        text = "Create a playlist in Library first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.textSecondary,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    playlists.forEach { pl ->
                        ActionRow(
                            icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            label = pl.name,
                            onClick = {
                                onAddToPlaylist(pl.id, song.id)
                                onDismiss()
                            }
                        )
                    }
                }
            } else {
                ActionRow(Icons.Rounded.PlayArrow, "Play Next") { onPlayNext(song); onDismiss() }
                ActionRow(Icons.AutoMirrored.Rounded.QueueMusic, "Add to Queue") { onAddToQueue(song); onDismiss() }
                ActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist") { showPlaylists = true }
                ActionRow(Icons.Rounded.Share, "Share Song") { onShare(song); onDismiss() }
                ActionRow(Icons.Rounded.NotificationsActive, "Set as Ringtone") { onSetRingtone(song); onDismiss() }
                ActionRow(Icons.Rounded.DeleteOutline, "Delete from Device", isDanger = true) { onDelete(song); onDismiss() }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val tint = if (isDanger) tokens.danger else tokens.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}
