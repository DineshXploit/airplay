package com.airplay.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.airplay.music.MainActivity
import com.airplay.music.R
import com.airplay.music.playback.AirplayPlaybackService

class AirplayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences("airplay_widget", Context.MODE_PRIVATE)
        val title = prefs.getString("title", "Airplay") ?: "Airplay"
        val artist = prefs.getString("artist", "Tap to play music") ?: "Tap to play music"
        val isPlaying = prefs.getBoolean("is_playing", false)

        appWidgetIds.forEach { widgetId ->
            updateSingle(context, appWidgetManager, widgetId, title, artist, isPlaying)
        }
    }

    companion object {
        fun updateAll(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean
        ) {
            context.getSharedPreferences("airplay_widget", Context.MODE_PRIVATE)
                .edit()
                .putString("title", title)
                .putString("artist", artist)
                .putBoolean("is_playing", isPlaying)
                .apply()

            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, AirplayWidgetProvider::class.java))
            ids.forEach { id ->
                updateSingle(context, mgr, id, title, artist, isPlaying)
            }
        }

        private fun updateSingle(
            context: Context,
            mgr: AppWidgetManager,
            widgetId: Int,
            title: String,
            artist: String,
            isPlaying: Boolean
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_airplay)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_artist, artist)
            views.setImageViewResource(
                R.id.widget_play_pause,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )

            val openIntent = PendingIntent.getActivity(
                context,
                100,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, openIntent)

            views.setOnClickPendingIntent(
                R.id.widget_prev,
                serviceIntent(context, AirplayPlaybackService.ACTION_PREV, 101)
            )
            views.setOnClickPendingIntent(
                R.id.widget_play_pause,
                serviceIntent(context, AirplayPlaybackService.ACTION_TOGGLE_PLAY, 102)
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                serviceIntent(context, AirplayPlaybackService.ACTION_NEXT, 103)
            )

            mgr.updateAppWidget(widgetId, views)
        }

        private fun serviceIntent(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, AirplayPlaybackService::class.java).apply {
                this.action = action
            }
            return PendingIntent.getService(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
    }
}
