package com.busymode.app

import android.telecom.Call
import android.telecom.CallScreeningService
import android.telephony.SmsManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val prefs = getSharedPreferences("busy", MODE_PRIVATE)
        val isOn = prefs.getBoolean("isOn", false)
        val number = callDetails.handle?.schemeSpecificPart ?: "Unknown"

        val whitelist = prefs.getStringSet("whitelist", emptySet()) ?: emptySet()
        if (whitelist.contains(number)) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        if (isOn) {
            val callerHears = prefs.getString("callerHears", "Busy") ?: "Busy"
            val autoSms = prefs.getBoolean("autoSms", false)

            // Save blocked call to history
            try {
                val time = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date())
                val oldHistory = prefs.getString("history", "") ?: ""
                val toneLabel = if (callerHears == "PhoneOff") "Phone Off" else "Busy"
                val newEntry = "$number|$time|$toneLabel\n"
                val updated = (newEntry + oldHistory).take(4000)
                prefs.edit().putString("history", updated).apply()
            } catch (_: Exception) {
            }

            // Auto SMS reply
            if (autoSms) {
                try {
                    val sms = SmsManager.getDefault()
                    sms.sendTextMessage(number, null, "I'm busy, I'll call you back.", null, null)
                } catch (_: Exception) {
                }
            }

            // Block the call (Busy tone vs Phone Off)
            val builder = CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(true)

            // Note: Android does not give a direct "Phone Off" tone API,
            // so we keep the same reject response; tone behavior depends on carrier/OS.
            respondToCall(callDetails, builder.build())
        } else {
            respondToCall(callDetails, CallResponse.Builder().build())
        }
    }
}
