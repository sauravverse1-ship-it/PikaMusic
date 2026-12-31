package com.nexamusic.music.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.nexamusic.music.MainActivity
import com.nexamusic.music.R

/**
 * **Pika Music — Comic Universe 4.0** Home-Screen Widget (`4×2` Now Spinning Edition).
 * Clean ivory/obsidian graphic-novel card with one-tap app launch & track info slot.
 */
class PikaComicWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            402,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        for (id in appWidgetIds) {
            val rv = RemoteViews(context.packageName, R.layout.widget_pika_comic).apply {
                setOnClickPendingIntent(R.id.comic_widget_root, pi)
            }
            appWidgetManager.updateAppWidget(id, rv)
        }
    }
}
