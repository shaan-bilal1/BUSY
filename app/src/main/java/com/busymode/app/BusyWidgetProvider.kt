package com.busymode.app

import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class BusyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidget(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.busymode.app.WIDGET_TOGGLE") {
            val prefs = context.getSharedPreferences("busy", Context.MODE_PRIVATE)
            val newState = !prefs.getBoolean("isOn", false)

            prefs.edit()
                .putBoolean("isOn", newState)
                .putBoolean("isAuto", false)
                .putLong("autoEndTime", 0L)
                .apply()

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!newState) {
                nm.cancel(1001)
            }

            updateWidget(context)
        }
    }

    companion object {
        fun updateWidget(context: Context) {
            val prefs = context.getSharedPreferences("busy", Context.MODE_PRIVATE)
            val isOn = prefs.getBoolean("isOn", false)

            val views = RemoteViews(context.packageName, R.layout.busy_widget)
            views.setTextViewText(R.id.widgetStatus, if (isOn) "BUSY ON" else "BUSY OFF")
            views.setTextColor(R.id.widgetStatus, if (isOn) 0xFF00E676.toInt() else 0xFFFF5252.toInt())

            val toggleIntent = Intent(context, BusyWidgetProvider::class.java).apply {
                action = "com.busymode.app.WIDGET_TOGGLE"
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetStatus, pendingIntent)
            views.setOnClickPendingIntent(R.id.widgetHint, pendingIntent)

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BusyWidgetProvider::class.java))
            ids.forEach { id ->
                manager.updateAppWidget(id, views)
            }
        }
    }
}
