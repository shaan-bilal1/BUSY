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
        if (number.startsWith("*") || number.startsWith("#")) {
    respondToCall(callDetails, CallResponse.Builder().build())
    return
}

        val whitelist = prefs.getStringSet("whitelist", emptySet()) ?: emptySet()
val normalizedNumber = normalizePhoneNumber(number)
val normalizedWhitelist = whitelist.map { normalizePhoneNumber(it) }.toSet()
if (normalizedWhitelist.contains(normalizedNumber)) {
    respondToCall(callDetails, CallResponse.Builder().build())
    return
}

        if (isOn) {
            val now = System.currentTimeMillis()
            // Emergency 3 calls in 5 minutes check
            val lastKey = "call_times_$number"
            val saved = prefs.getString(lastKey, "") ?: ""
            val times = saved.split(",").mapNotNull { it.toLongOrNull() }
                .filter { now - it <= 5 * 60_000L }
                .toMutableList()
            times.add(now)
            prefs.edit().putString(lastKey, times.joinToString(",")).apply()

            if (times.size >= 3) {
                // 3rd call in 5 minutes -> let it ring (emergency)
                prefs.edit().putString(lastKey, "").apply()
                respondToCall(callDetails, CallResponse.Builder().build())
                return
            }

            val callerHears = prefs.getString("callerHears", "Busy") ?: "Busy"
            val autoSms = prefs.getBoolean("autoSms", false)

            try {
                val time = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date())
                val oldHistory = prefs.getString("history", "") ?: ""
                val toneLabel = if (callerHears == "PhoneOff") "Phone Off" else "Busy"
                val newEntry = "$number|$time|$toneLabel\n"
                val updated = (newEntry + oldHistory).take(4000)
                prefs.edit().putString("history", updated).apply()
            } catch (_: Exception) {
            }

            if (autoSms) {
                try {
                    val sms = SmsManager.getDefault()
                    sms.sendTextMessage(number, null, "I'm busy, I'll call you back.", null, null)
                } catch (_: Exception) {
                }
            }

            val builder = CallResponse.Builder()
                .setDisallowCall(true)
                .setRejectCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(true)
            respondToCall(callDetails, builder.build())
        } else {
            respondToCall(callDetails, CallResponse.Builder().build())
        }
    }
}
