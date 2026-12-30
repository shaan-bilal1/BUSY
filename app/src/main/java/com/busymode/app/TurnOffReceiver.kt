package com.busymode.app

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TurnOffReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("busy", Context.MODE_PRIVATE)
        val editor = prefs.edit()
editor.putBoolean("isOn", false)
editor.putBoolean("isAuto", false)
editor.putLong("autoEndTime", 0L)
// Clear any saved 3-calls counters
prefs.all.keys.filter { it.startsWith("call_times_") }.forEach { key ->
    editor.remove(key)
}
editor.apply()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(1001)
    }
}
