package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

/**
 * Home-screen widget (#79) showing player streak, total spots, and quick jump to CARING.
 */
class CaringStreakWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (widgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val prefs = context.getSharedPreferences("caring_widget_cache", Context.MODE_PRIVATE)
            val streak = prefs.getLong("streak", 0L)
            val spots = prefs.getLong("spots", 0L)
            val lastCar = prefs.getString("last_car", "Tap to Spot!").orEmpty()
            val username = prefs.getString("username", "CARING").orEmpty()

            val views = RemoteViews(context.packageName, R.layout.widget_caring_streak).apply {
                setTextViewText(R.id.widget_title, "CARING • $username")
                setTextViewText(R.id.widget_streak, "STREAK: ${streak}d")
                setTextViewText(R.id.widget_spots, "$spots SPOTS")
                setTextViewText(R.id.widget_last_car, lastCar)
                val intent = Intent(context, MainActivity::class.java)
                val pi = PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_root, pi)
            }
            manager.updateAppWidget(widgetId, views)
        }

        fun saveSnapshot(context: Context, username: String, streak: Long, spots: Long, lastCar: String) {
            context.getSharedPreferences("caring_widget_cache", Context.MODE_PRIVATE)
                .edit()
                .putString("username", username)
                .putLong("streak", streak)
                .putLong("spots", spots)
                .putString("last_car", lastCar.ifBlank { "Tap to Spot!" })
                .apply()
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(android.content.ComponentName(context, CaringStreakWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }
    }
}
