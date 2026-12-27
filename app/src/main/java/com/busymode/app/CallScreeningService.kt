package com.busymode.app

import android.telecom.Call
import android.telecom.CallScreeningService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val prefs = getSharedPreferences("busy", MODE_PRIVATE)
        val isOn = prefs.getBoolean("isOn", false)
        val number = callDetails.handle?.schemeSpecificPart ?: "Unknown"

        // Whitelist check - always ring
        val whitelist = prefs.getStringSet("whitelist", emptySet()) ?: emptySet()
        if (whitelist.contains(number)) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        if (isOn) {
            // Save blocked call to history
            val time = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date())
            val oldHistory = prefs.getString("history", "") ?: ""
            val newEntry = "$number|$time|Busy\n"
            val updated = (newEntry + oldHistory).takeLast(4000) // keep last ~4000 chars
            prefs.edit().putString("history", updated).apply()

            val response = CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(true)
                .build()
            respondToCall(callDetails, response)
        } else {
            respondToCall(callDetails, CallResponse.Builder().build())
        }
    }
}
