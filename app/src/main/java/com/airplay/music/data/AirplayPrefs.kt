package com.airplay.music.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class AirplayPrefs(context: Context) {

    private val prefs = context.getSharedPreferences("airplay_prefs", Context.MODE_PRIVATE)

    // Theme mode (stored & toggled ONLY inside Settings)
    var themeMode: ThemeMode
        get() = runCatching {
            ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.DARK.name) ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)
        set(value) { prefs.edit().putString("theme_mode", value.name).apply() }

    // Last played track + position persistence
    var lastSongId: Long
        get() = prefs.getLong("last_song_id", -1L)
        set(value) { prefs.edit().putLong("last_song_id", value).apply() }

    var lastPositionMs: Long
        get() = prefs.getLong("last_position_ms", 0L)
        set(value) { prefs.edit().putLong("last_position_ms", value).apply() }

    // Playback tuning
    var playbackSpeed: Float
        get() = prefs.getFloat("playback_speed", 1.0f).coerceIn(0.5f, 2.0f)
        set(value) { prefs.edit().putFloat("playback_speed", value.coerceIn(0.5f, 2.0f)).apply() }

    var crossfadeSec: Int
        get() = prefs.getInt("crossfade_sec", 0).coerceIn(0, 12)
        set(value) { prefs.edit().putInt("crossfade_sec", value.coerceIn(0, 12)).apply() }

    var gaplessEnabled: Boolean
        get() = prefs.getBoolean("gapless_enabled", true)
        set(value) { prefs.edit().putBoolean("gapless_enabled", value).apply() }

    var minDurationSec: Int
        get() = prefs.getInt("min_duration_sec", 10)
        set(value) { prefs.edit().putInt("min_duration_sec", value).apply() }

    var sortOption: SortOption
        get() = runCatching {
            SortOption.valueOf(prefs.getString("sort_option", SortOption.TITLE.name) ?: SortOption.TITLE.name)
        }.getOrDefault(SortOption.TITLE)
        set(value) { prefs.edit().putString("sort_option", value.name).apply() }

    // Equalizer state
    var eqEnabled: Boolean
        get() = prefs.getBoolean("eq_enabled", false)
        set(value) { prefs.edit().putBoolean("eq_enabled", value).apply() }

    var eqBassBoost: Int
        get() = prefs.getInt("eq_bass_boost", 0).coerceIn(0, 1000)
        set(value) { prefs.edit().putInt("eq_bass_boost", value.coerceIn(0, 1000)).apply() }

    var eqPresetName: String
        get() = prefs.getString("eq_preset_name", "Flat") ?: "Flat"
        set(value) { prefs.edit().putString("eq_preset_name", value).apply() }

    // Recently played IDs (newest first)
    fun getRecentlyPlayedIds(): List<Long> {
        val raw = prefs.getString("recently_played", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getLong(it) }
        }.getOrDefault(emptyList())
    }

    fun recordPlayed(songId: Long) {
        val recent = getRecentlyPlayedIds().toMutableList()
        recent.remove(songId)
        recent.add(0, songId)
        val trimmed = recent.take(40)
        prefs.edit().putString("recently_played", JSONArray(trimmed).toString()).apply()

        val counts = getPlayCounts().toMutableMap()
        counts[songId] = (counts[songId] ?: 0) + 1
        val obj = JSONObject()
        counts.forEach { (id, count) -> obj.put(id.toString(), count) }
        prefs.edit().putString("play_counts", obj.toString()).apply()
    }

    fun getPlayCounts(): Map<Long, Int> {
        val raw = prefs.getString("play_counts", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<Long, Int>()
            obj.keys().forEach { key ->
                key.toLongOrNull()?.let { id -> map[id] = obj.optInt(key, 0) }
            }
            map
        }.getOrDefault(emptyMap())
    }

    // Playlists
    fun getPlaylists(): List<Playlist> {
        val raw = prefs.getString("playlists", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                val idsArr = obj.optJSONArray("songIds") ?: JSONArray()
                val ids = List(idsArr.length()) { i -> idsArr.getLong(i) }
                Playlist(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    songIds = ids,
                    createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun savePlaylists(list: List<Playlist>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("songIds", JSONArray(p.songIds))
                    put("createdAtMs", p.createdAtMs)
                }
            )
        }
        prefs.edit().putString("playlists", arr.toString()).apply()
    }

    fun createPlaylist(name: String): List<Playlist> {
        val list = getPlaylists().toMutableList()
        list.add(0, Playlist(id = UUID.randomUUID().toString(), name = name.trim(), songIds = emptyList()))
        savePlaylists(list)
        return list
    }

    fun deletePlaylist(playlistId: String): List<Playlist> {
        val list = getPlaylists().filterNot { it.id == playlistId }
        savePlaylists(list)
        return list
    }

    fun addSongToPlaylist(playlistId: String, songId: Long): List<Playlist> {
        val list = getPlaylists().map { p ->
            if (p.id == playlistId && songId !in p.songIds) {
                p.copy(songIds = p.songIds + songId)
            } else p
        }
        savePlaylists(list)
        return list
    }

    fun removeSongFromPlaylist(playlistId: String, songId: Long): List<Playlist> {
        val list = getPlaylists().map { p ->
            if (p.id == playlistId) p.copy(songIds = p.songIds - songId) else p
        }
        savePlaylists(list)
        return list
    }

    // Custom saved lyrics per track ID
    fun getLyricsText(songId: Long): String? = prefs.getString("lyrics_$songId", null)

    fun saveLyricsText(songId: Long, text: String) {
        prefs.edit().putString("lyrics_$songId", text.trim()).apply()
    }
}
