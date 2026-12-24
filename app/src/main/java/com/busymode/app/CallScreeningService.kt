package com.busymode.app

import android.telecom.Call
import android.telecom.CallScreeningService

class CallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val prefs = getSharedPreferences("busy", MODE_PRIVATE)
        val isOn = prefs.getBoolean("isOn", false)
        val number = callDetails.handle?.schemeSpecificPart ?: ""

        // Whitelist check - always ring
        val whitelist = prefs.getStringSet("whitelist", emptySet()) ?: emptySet()
        if (whitelist.contains(number)) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        if (isOn) {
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
