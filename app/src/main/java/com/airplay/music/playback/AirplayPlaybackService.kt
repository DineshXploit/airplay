package com.airplay.music.playback

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.airplay.music.MainActivity
import com.airplay.music.widget.AirplayWidgetProvider

/**
 * Background Media3 service powering:
 * - Background playback
 * - System notification & lock screen controls
 * - Wired/Bluetooth headphone button controls (handled automatically by MediaSession)
 * - Auto-pause when headphones are unplugged (ACTION_AUDIO_BECOMING_NOISY)
 * - Home screen widget sync
 */
class AirplayPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                if (::player.isInitialized && player.isPlaying) {
                    player.pause()
                }
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            broadcastWidgetUpdate()
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            broadcastWidgetUpdate()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(playerListener)

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityIntent)
            .build()

        runCatching {
            registerReceiver(
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            )
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PLAY -> {
                if (player.isPlaying) player.pause() else player.play()
            }
            ACTION_NEXT -> if (player.hasNextMediaItem()) player.seekToNext()
            ACTION_PREV -> if (player.hasPreviousMediaItem()) player.seekToPrevious()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun broadcastWidgetUpdate() {
        val meta = player.currentMediaItem?.mediaMetadata
        val title = meta?.title?.toString() ?: "Airplay"
        val artist = meta?.artist?.toString() ?: "Ready to play"
        AirplayWidgetProvider.updateAll(
            context = this,
            title = title,
            artist = artist,
            isPlaying = player.isPlaying
        )
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(becomingNoisyReceiver) }
        mediaSession?.run {
            player.removeListener(playerListener)
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE_PLAY = "com.airplay.music.ACTION_TOGGLE_PLAY"
        const val ACTION_NEXT = "com.airplay.music.ACTION_NEXT"
        const val ACTION_PREV = "com.airplay.music.ACTION_PREV"
    }
}
