package com.airplay.music.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airplay.music.data.ThemeMode
import com.airplay.music.ui.AirplayUiState
import com.airplay.music.ui.components.GlassSurface
import com.airplay.music.ui.theme.LocalGlassTokens
import kotlin.math.roundToInt

/**
 * Settings screen (explicitly named "Settings", never "Glass").
 * Theme switcher lives exclusively here (no duplicate toggles on other screens).
 * Zero icon showcase grids.
 */
@Composable
fun SettingsScreen(
    state: AirplayUiState,
    bottomContentPadding: Dp,
    onSelectTheme: (ThemeMode) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onSetCrossfade: (Int) -> Unit,
    onSetGapless: (Boolean) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetMinDuration: (Int) -> Unit,
    onRescan: () -> Unit
) {
    val tokens = LocalGlassTokens.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomContentPadding)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = tokens.textPrimary,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }

        // Appearance (ONLY place theme switcher exists!)
        item {
            SettingsGroupLabel("Appearance")
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                elevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = state.themeMode == mode
                            GlassSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable { onSelectTheme(mode) },
                                shape = CircleShape,
                                elevation = if (selected) 3.dp else 0.dp,
                                tint = if (selected) tokens.accent else tokens.surface
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) tokens.onAccent else tokens.textPrimary,
                                    modifier = Modifier
                                        .padding(vertical = 10.dp)
                                        .align(Alignment.Center)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Audio
        item {
            Spacer(modifier = Modifier.height(18.dp))
            SettingsGroupLabel("Audio")
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                elevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Equalizer",
                        value = if (state.eqEnabled) state.eqPresetName else "Off",
                        onClick = onOpenEqualizer
                    )
                    HorizontalDivider(color = tokens.divider)
                    SettingsActionRow(
                        icon = Icons.Rounded.Bedtime,
                        title = "Sleep Timer",
                        value = if (state.sleepTimerRemainingSec > 0) {
                            "${(state.sleepTimerRemainingSec / 60) + 1}m left"
                        } else "Off",
                        onClick = onOpenSleepTimer
                    )
                    HorizontalDivider(color = tokens.divider)
                    // Crossfade slider
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Crossfade", style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                            Text(
                                text = if (state.crossfadeSec == 0) "Off" else "${state.crossfadeSec}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.accentReadable
                            )
                        }
                        Slider(
                            value = state.crossfadeSec.toFloat(),
                            onValueChange = { onSetCrossfade(it.roundToInt()) },
                            valueRange = 0f..12f,
                            steps = 11,
                            colors = SliderDefaults.colors(
                                thumbColor = tokens.accentReadable,
                                activeTrackColor = tokens.accentReadable
                            )
                        )
                    }
                    HorizontalDivider(color = tokens.divider)
                    // Gapless toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Gapless Playback", style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                        Switch(
                            checked = state.gaplessEnabled,
                            onCheckedChange = onSetGapless,
                            colors = SwitchDefaults.colors(checkedTrackColor = tokens.accent)
                        )
                    }
                    HorizontalDivider(color = tokens.divider)
                    // Playback Speed
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Playback Speed", style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                            Text(
                                text = "%.2f×".format(state.playbackSpeed),
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.accentReadable
                            )
                        }
                        Slider(
                            value = state.playbackSpeed,
                            onValueChange = { onSetSpeed((it * 20).roundToInt() / 20f) },
                            valueRange = 0.5f..2.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = tokens.accentReadable,
                                activeTrackColor = tokens.accentReadable
                            )
                        )
                    }
                }
            }
        }

        // Library
        item {
            Spacer(modifier = Modifier.height(18.dp))
            SettingsGroupLabel("Library")
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                elevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Refresh,
                        title = "Rescan Music",
                        value = "${state.songs.size} songs",
                        onClick = onRescan
                    )
                    HorizontalDivider(color = tokens.divider)
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Hide clips shorter than", style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary)
                            Text(
                                text = "${state.minDurationSec}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = tokens.accentReadable
                            )
                        }
                        Slider(
                            value = state.minDurationSec.toFloat(),
                            onValueChange = { onSetMinDuration(it.roundToInt()) },
                            valueRange = 0f..60f,
                            steps = 5,
                            colors = SliderDefaults.colors(
                                thumbColor = tokens.accentReadable,
                                activeTrackColor = tokens.accentReadable
                            )
                        )
                    }
                }
            }
        }

        // About
        item {
            Spacer(modifier = Modifier.height(18.dp))
            SettingsGroupLabel("About")
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                elevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Airplay", style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
                    Text("Version 1.0.0", style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsGroupLabel(text: String) {
    val tokens = LocalGlassTokens.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = tokens.textSecondary,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = tokens.accentReadable, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tokens.textPrimary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
        Icon(Icons.Rounded.ChevronRight, null, tint = tokens.textSecondary, modifier = Modifier.size(18.dp))
    }
}
