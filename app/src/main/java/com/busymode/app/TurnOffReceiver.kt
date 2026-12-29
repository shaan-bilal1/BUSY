package com.busymode.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TurnOffReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("busy", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("isOn", false)
            .putBoolean("isAuto", false)
            .putLong("autoEndTime", 0L)
            .apply()
    }
}
