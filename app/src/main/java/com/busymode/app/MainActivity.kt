 package com.busymode.app

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val BgColor = Color(0xFF070B0E)
val CardColor = Color(0xFF0F151A)
val CardBorder = Color(0xFF1C262E)
val NeonGreen = Color(0xFF00E676)
val NeonGreenDark = Color(0xFF00A152)
val OrangeColor = Color(0xFFFFA726)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("busy", MODE_PRIVATE)
        if (!prefs.contains("whitelist")) {
            prefs.edit().putStringSet("whitelist", setOf("112", "999", "911")).apply()
        }
        setContent { BusyApp() }
    }
}

@Composable
fun BusyApp() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("busy", Context.MODE_PRIVATE) }

    var isOn by remember { mutableStateOf(prefs.getBoolean("isOn", false)) }
    var isAuto by remember { mutableStateOf(prefs.getBoolean("isAuto", false)) }
var minutes by remember { mutableStateOf(prefs.getInt("minutes", 30)) }
var autoEndTime by remember { mutableStateOf(prefs.getLong("autoEndTime", 0L)) }
var remaining by remember {
    mutableStateOf(
        if (autoEndTime > System.currentTimeMillis())
            ((autoEndTime - System.currentTimeMillis()) / 1000).toInt()
        else 0
    )
}
    var tab by remember { mutableStateOf("Home") }
    var lockedTab by remember { mutableStateOf<String?>(null) }
var pinInput by remember { mutableStateOf("") }
var unlocked by remember { mutableStateOf(false) }

    LaunchedEffect(isOn) {
    prefs.edit().putBoolean("isOn", isOn).apply()

    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
    if (isOn) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "busy_mode_channel",
                "Busy Mode",
                android.app.NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }

        val turnOffIntent = android.content.Intent(ctx, TurnOffReceiver::class.java).apply {
            action = "com.busymode.app.TURN_OFF"
        }
        val turnOffPending = android.app.PendingIntent.getBroadcast(
            ctx,
            0,
            turnOffIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val openIntent = android.content.Intent(ctx, MainActivity::class.java)
        val openPending = android.app.PendingIntent.getActivity(
            ctx,
            1,
            openIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val notification = androidx.core.app.NotificationCompat.Builder(ctx, "busy_mode_channel")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode)
            .setContentTitle("Busy Mode is on")
            .setContentText("Blocking normal calls. Caller hears Busy.")
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(0, "Turn Off", turnOffPending)
            .build()

        nm.notify(1001, notification)
    } else {
        nm.cancel(1001)
    }
}
    LaunchedEffect(Unit) {
    while (true) {
        val sleepOn = prefs.getBoolean("sleepSchedule", false)
        if (sleepOn) {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val shouldBeOn = hour >= 23 || hour < 6
            if (shouldBeOn && !isOn) {
                isOn = true
                isAuto = false
            } else if (!shouldBeOn && isOn && !isAuto) {
                isOn = false
            }
        }
        delay(30_000)
    }
}

    LaunchedEffect(isOn, isAuto, minutes) {
    if (isOn && isAuto) {
        if (autoEndTime <= 0L || autoEndTime <= System.currentTimeMillis()) {
            autoEndTime = System.currentTimeMillis() + minutes * 60_000L
            prefs.edit().putLong("autoEndTime", autoEndTime).apply()
        }
        prefs.edit().putBoolean("isAuto", true).putInt("minutes", minutes).apply()

        while (isOn && isAuto) {
            val left = ((autoEndTime - System.currentTimeMillis()) / 1000).toInt()
            if (left <= 0) {
                isOn = false
                isAuto = false
                prefs.edit().putBoolean("isAuto", false).putLong("autoEndTime", 0L).apply()
                break
            }
            remaining = left
            delay(1000)
        }
    } else {
        prefs.edit().putBoolean("isAuto", false).apply()
    }
}

    Column(
        Modifier.fillMaxSize().background(BgColor).padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(18.dp))

        // Header
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).background(CardColor, CircleShape)
                    .border(1.dp, CardBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) { Text("🔔", fontSize = 18.sp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("BUSY MODE", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(NeonGreen, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text("Incoming Call Blocker", color = Color(0xFF8A96A3), fontSize = 12.sp)
                }
            }
            Box(
                Modifier.size(44.dp).background(CardColor, CircleShape)
                    .border(1.dp, CardBorder, CircleShape)
                    .clickable { tab = "Settings" },
                contentAlignment = Alignment.Center
            ) { Text("⚙️", fontSize = 18.sp) }
        }

        Spacer(Modifier.height(20.dp))
 if (tab == "Home") {
            HomeContent(
                isOn = isOn, onToggle = { isOn = !isOn },
                isAuto = isAuto, setAuto = { isAuto = it },
               minutes = minutes, setMinutes = { m ->
    minutes = m
    remaining = m * 60
    autoEndTime = System.currentTimeMillis() + m * 60_000L
    prefs.edit().putLong("autoEndTime", autoEndTime).apply()
    isAuto = true
    isOn = true
},
                remaining = remaining
            )
        } else if (tab == "History") {
    HistoryScreen(prefs)

       } else if (tab == "Whitelist") {
    WhitelistScreen(prefs)
        } else {
            SettingsScreen(prefs)
        }

        Spacer(Modifier.weight(1f))

        // Bottom nav
        Row(
            Modifier.fillMaxWidth().padding(bottom = 14.dp, top = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            listOf(
                Triple("Home", "🏠", "Home"),
                Triple("History", "🕒", "History"),
                Triple("Whitelist", "👥", "Whitelist"),
                Triple("Settings", "⚙️", "Settings")
            ).forEach { (t, icon, label) ->
                val selected = tab == t
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                   modifier = Modifier.clickable {
    if ((t == "History" || t == "Whitelist") && !unlocked && (prefs.getString("appPin", "") ?: "").isNotEmpty()) {
        lockedTab = t
    } else {
        tab = t
    }
}.padding(6.dp)
                ) {
                    Text(icon, fontSize = 18.sp)
                    Text(
                        label,
                        color = if (selected) NeonGreen else Color(0xFF8A96A3),
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        Modifier.width(22.dp).height(2.dp).background(
                            if (selected) NeonGreen else Color.Transparent,
                            RoundedCornerShape(2.dp)
                        )
                    )
                }
            }
        }
    }
   val ctxUnlock = LocalContext.current
val forgotLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
    androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
) { result ->
    if (result.resultCode == android.app.Activity.RESULT_OK) {
        prefs.edit().putString("appPin", "").apply()
        unlocked = true
        tab = lockedTab ?: "Home"
        lockedTab = null
        pinInput = ""
    }
}

lockedTab?.let { target ->
    AlertDialog(
        onDismissRequest = { lockedTab = null; pinInput = "" },
        title = { Text("Enter PIN") },
        text = {
            Column {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pinInput = it },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Forgot PIN?",
                    color = NeonGreen,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable {
                        val km = ctxUnlock.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
                        val intent = km.createConfirmDeviceCredentialIntent("Reset App Lock PIN", "Verify screen lock")
                        if (intent != null) {
                            forgotLauncher.launch(intent)
                        } else {
                            prefs.edit().putString("appPin", "").apply()
                            unlocked = true
                            tab = target
                            lockedTab = null
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (pinInput == (prefs.getString("appPin", "") ?: "")) {
                    unlocked = true
                    tab = target
                    lockedTab = null
                    pinInput = ""
                } else {
                    pinInput = ""
                }
            }) { Text("Unlock", color = NeonGreen) }
        },
        dismissButton = {
            TextButton(onClick = { lockedTab = null; pinInput = "" }) { Text("Cancel") }
        }
    )
}
}

@Composable
fun HomeContent(
    isOn: Boolean, onToggle: () -> Unit,
    isAuto: Boolean, setAuto: (Boolean) -> Unit,
    minutes: Int, setMinutes: (Int) -> Unit,
    remaining: Int
) {
    val ctx = LocalContext.current

    Box(
        Modifier.size(240.dp).clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = if (isOn) listOf(Color(0x3300E676), Color.Transparent)
                    else listOf(Color(0x33D32F2F), Color.Transparent)
                )
            )
            .clickable { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(200.dp).clip(CircleShape)
                .background(CardColor)
                .border(4.dp, if (isOn) NeonGreen else Color(0xFFD32F2F), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (isOn) "ON" else "OFF",
                    color = if (isOn) NeonGreen else Color(0xFFFF5252),
                    fontSize = 46.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    if (isOn) "BLOCKING" else "TAP TO BLOCK",
                    color = Color(0xFFB0BEC5), fontSize = 12.sp, letterSpacing = 2.sp
                )
                if (isOn && isAuto) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        String.format("%02d:%02d:%02d", remaining / 3600, (remaining % 3600) / 60, remaining % 60),
                        color = NeonGreen, fontSize = 14.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
 Spacer(Modifier.height(10.dp))
    Text(
        if (isOn) "All normal calls blocked" else "All calls will ring normally",
        color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(4.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("📞", fontSize = 13.sp)
        Spacer(Modifier.width(6.dp))
        val callerHears = ctx.getSharedPreferences("busy", Context.MODE_PRIVATE)
    .getString("callerHears", "Busy") ?: "Busy"
Text(
    if (isOn) "Caller hears " + (if (callerHears == "PhoneOff") "Phone Off" else "Busy")
    else "No blocking active",
    color = if (isOn) NeonGreen else Color(0xFF8A96A3),
    fontSize = 13.sp
)
    }

    Spacer(Modifier.height(18.dp))

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
val caps = cm.getNetworkCapabilities(cm.activeNetwork)
val isWifi = caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true
val isMobile = caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) == true
val dataLabel = when {
    isWifi -> "Wi-Fi ON"
    isMobile -> "Data ON"
    else -> "Data OFF"
}
val dataColor = if (isWifi || isMobile) NeonGreen else Color(0xFFFF5252)

StatusCard("📶", "Data", dataLabel, dataColor, Modifier.weight(1f)) {
    ctx.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
}
        StatusCard("💬", "WhatsApp", "messages ON", NeonGreen, Modifier.weight(1f)) {}
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatusCard("📞", "WhatsApp", "calls RING", OrangeColor, Modifier.weight(1f)) {}
        StatusCard("💸", "M-Pesa", "WORKS", NeonGreen, Modifier.weight(1f)) {}
    }

    Spacer(Modifier.height(20.dp))

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("🕒", fontSize = 14.sp)
        Spacer(Modifier.width(6.dp))
        Text("Busy Timer", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text("Tap to schedule", color = Color(0xFF8A96A3), fontSize = 11.sp)
    }
    Spacer(Modifier.height(10.dp))

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TimerModeButton("MANUAL", !isAuto, Modifier.weight(1f)) {
    setAuto(false)
    if (!isOn) onToggle()
}
        TimerModeButton("AUTO TIMER", isAuto, Modifier.weight(1f)) { setAuto(true) }
    }
    Spacer(Modifier.height(10.dp))

    val options = listOf(30 to "30 min", 60 to "1 hour", 120 to "2 hours", 240 to "4 hours", 480 to "8 hours")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.take(3).forEach { (m, label) ->
            TimeChip(label, minutes == m && isAuto, Modifier.weight(1f)) { setMinutes(m) }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.drop(3).forEach { (m, label) ->
            TimeChip(label, minutes == m && isAuto, Modifier.weight(1f)) { setMinutes(m) }
        }
        TimeChip(" 🌙 Until 6am", isAuto && minutes > 480, Modifier.weight(1f)) {
    val now = java.util.Calendar.getInstance()
    val target = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 6)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
    }
    if (target.timeInMillis <= now.timeInMillis) {
        target.add(java.util.Calendar.DAY_OF_YEAR, 1)
    }
    setMinutes(((target.timeInMillis - now.timeInMillis) / 60000).toInt())
}
    }

    Spacer(Modifier.height(16.dp))

    Row(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(12.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("🛡️", fontSize = 20.sp)
        Spacer(Modifier.width(10.dp))
        Column {
    val autoSmsOn = ctx.getSharedPreferences("busy", Context.MODE_PRIVATE).getBoolean("autoSms", false)
    val callerHearsTone = ctx.getSharedPreferences("busy", Context.MODE_PRIVATE).getString("callerHears", "Busy") ?: "Busy"
    val toneText = if (callerHearsTone == "PhoneOff") "phone off" else "busy tone"
    val smsText = if (autoSmsOn) "Auto SMS reply is ON." else "No SMS sent."
    Text("Blocked calls are not notified", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Text("Callers hear a $toneText. $smsText", color = Color(0xFF8A96A3), fontSize = 11.sp)
}
    }
}

@Composable
fun StatusCard(icon: String, title: String, status: String, statusColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.background(CardColor, RoundedCornerShape(14.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 20.sp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
 Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("● $status", color = statusColor, fontSize = 10.sp)
        }
        Box(
            Modifier.width(36.dp).height(20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (statusColor == OrangeColor) OrangeColor else NeonGreen),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(Modifier.size(14.dp).padding(end = 3.dp).background(Color.White, CircleShape))
        }
    }
}

@Composable
fun TimerModeButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(40.dp)
            .background(
                if (selected) NeonGreenDark.copy(alpha = 0.35f) else CardColor,
                RoundedCornerShape(10.dp)
            )
            .border(1.dp, if (selected) NeonGreen else CardBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (selected) NeonGreen else Color(0xFF8A96A3),
            fontSize = 12.sp, fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TimeChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(38.dp)
            .background(if (selected) NeonGreenDark.copy(alpha = 0.35f) else CardColor, RoundedCornerShape(10.dp))
            .border(1.dp, if (selected) NeonGreen else CardBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (selected) NeonGreen else Color(0xFF8A96A3), fontSize = 12.sp)
    }
}

@Composable
fun PlaceholderScreen(title: String, message: String) {
    Column(
        Modifier.fillMaxWidth().padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = NeonGreen, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text(message, color = Color(0xFF8A96A3), fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}
 @Composable
fun HistoryScreen(prefs: android.content.SharedPreferences) {
    var raw by remember { mutableStateOf(prefs.getString("history", "") ?: "") }
    val entries = raw.trim().split("\n").filter { it.isNotBlank() }
    var selectedNumber by remember { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current

    Column(
        Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("History", color = NeonGreen, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${entries.size} calls blocked recently", color = Color(0xFF8A96A3), fontSize = 12.sp)
            Spacer(Modifier.width(10.dp))
            if (entries.isNotEmpty()) {
                Text(
                    "Clear All",
                    color = Color(0xFFFF5252),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        raw = ""
                        prefs.edit().putString("history", "").apply()
                    }
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        if (entries.isEmpty()) {
            Text("No blocked calls yet.", color = Color(0xFF8A96A3), fontSize = 14.sp)
        } else {
            androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                val entryList = entries
                items(entryList.size) { i ->
                    val parts = entryList[i].split("|")
                    val num = parts.getOrNull(0) ?: "Unknown"
                    val time = parts.getOrNull(1) ?: ""
                    val tone = parts.getOrNull(2) ?: "Busy"
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            .background(CardColor, RoundedCornerShape(12.dp))
                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedNumber = num }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📵", fontSize = 18.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(num, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(time, color = Color(0xFF8A96A3), fontSize = 11.sp)
                        }
                        Text(tone, color = NeonGreen, fontSize = 11.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "✕",
                            color = Color(0xFFFF5252),
                            fontSize = 14.sp,
                            modifier = Modifier.clickable {
                                val updatedList = entryList.toMutableList()
                                updatedList.removeAt(i)
                                raw = updatedList.joinToString("\n")
                                prefs.edit().putString("history", raw).apply()
                            }
                        )
                    }
                }
            }
        }
    }

    selectedNumber?.let { num ->
        AlertDialog(
            onDismissRequest = { selectedNumber = null },
            title = { Text("Call $num?") },
            text = { Text("Choose how to proceed") },
            confirmButton = {
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:$num"))
 ctx.startActivity(intent)
                    selectedNumber = null
                }) { Text("Call back", color = NeonGreen) }
            },
            dismissButton = {
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_DIAL)
                    ctx.startActivity(intent)
                    selectedNumber = null
                }) { Text("Open dial pad", color = Color(0xFF8A96A3)) }
            }
        )
    }
}
@Composable
fun WhitelistScreen(prefs: android.content.SharedPreferences) {
    var list by remember {
        mutableStateOf(prefs.getStringSet("whitelist", setOf("112", "999", "911"))?.toSet() ?: setOf("112", "999", "911"))
    }
    var newNumber by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Whitelist", color = NeonGreen, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Numbers here always ring, even when Busy is ON", color = Color(0xFF8A96A3), fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newNumber,
                onValueChange = { newNumber = it },
                placeholder = { Text("+ Add number", color = Color(0xFF8A96A3)) },
                singleLine = true,
                modifier = Modifier.weight(1f).background(CardColor, RoundedCornerShape(10.dp)),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonGreen,
                    unfocusedBorderColor = CardBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    val num = normalizePhoneNumber(newNumber.trim())
                    if (num.isNotEmpty()) {
                        val updated = list + num
                        list = updated
                        prefs.edit().putStringSet("whitelist", updated).apply()
                        newNumber = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen)
            ) {
                Text("Add", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(16.dp))

        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            items(list.size) { i ->
                val num = list.toList()[i]
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        .background(CardColor, RoundedCornerShape(12.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("⭐", fontSize = 18.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(num, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("✕", color = Color(0xFFFF5252), fontSize = 16.sp,
                        modifier = Modifier.clickable {
                            val updated = list - num
                            list = updated
                            prefs.edit().putStringSet("whitelist", updated).apply()
                        }
                    )
                }
            }
        }
    }
}
@Composable
fun SettingsScreen(prefs: android.content.SharedPreferences) {
    var autoSms by remember { mutableStateOf(prefs.getBoolean("autoSms", false)) }
    var callerHears by remember { mutableStateOf(prefs.getString("callerHears", "Busy") ?: "Busy") }

    Column(
        Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Settings", color = NeonGreen, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        // Auto SMS Reply
        Row(
            Modifier.fillMaxWidth()
                .background(CardColor, RoundedCornerShape(12.dp))
                .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Auto SMS Reply", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Blocked caller gets: \"I'm busy, I'll call you back.\"", color = Color(0xFF8A96A3), fontSize = 11.sp)
            }
            Switch(
                checked = autoSms,
                onCheckedChange = {
                    autoSms = it
                    prefs.edit().putBoolean("autoSms", it).apply()
                },
                colors = SwitchDefaults.colors(checkedThumbColor = NeonGreen)
            )
        }
        if (autoSms) {
    val ctx = LocalContext.current
    val isDefaultSms = android.provider.Settings.Secure.getString(
        ctx.contentResolver,
        "sms_default_application"
    ) == "com.busymode.app"
    if (!isDefaultSms) {
        Spacer(Modifier.height(6.dp))
        Text(
            "Note: On Android 10+, Auto SMS only sends if Busy Mode is the default SMS app.",
            color = Color(0xFFFFA726),
            fontSize = 11.sp
        )
    }
}

        Spacer(Modifier.height(12.dp))

        // Caller Hears
        Column(
            Modifier.fillMaxWidth()
                .background(CardColor, RoundedCornerShape(12.dp))
                .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Text("Caller Hears", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimerModeButton("Busy tone", callerHears == "Busy", Modifier.weight(1f)) {
                    callerHears = "Busy"
                    prefs.edit().putString("callerHears", "Busy").apply()
                }
                TimerModeButton("Phone Off", callerHears == "PhoneOff", Modifier.weight(1f)) {
                    callerHears = "PhoneOff"
                    prefs.edit().putString("callerHears", "PhoneOff").apply()
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        var pinText by remember { mutableStateOf("") }
var showPinDialog by remember { mutableStateOf(false) }
val ctxPin = LocalContext.current
val launcherPin = androidx.activity.compose.rememberLauncherForActivityResult(
    androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
) { result ->
    if (result.resultCode == android.app.Activity.RESULT_OK) {
        pinText = ""
        showPinDialog = true
    }
}
fun verifyScreenLock() {
    val km = ctxPin.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
    val intent = km.createConfirmDeviceCredentialIntent("Verify to change App Lock PIN", "Confirm your screen lock")
    if (intent != null) {
        launcherPin.launch(intent)
    } else {
        pinText = ""
        showPinDialog = true
    }
}

Row(
    Modifier.fillMaxWidth().padding(bottom = 12.dp)
        .background(CardColor, RoundedCornerShape(12.dp))
        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
        .clickable { verifyScreenLock() }
        .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Column(Modifier.weight(1f)) {
        Text("App Lock PIN", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(
            if (pinText.isEmpty()) "Not set — tap to set PIN" else "PIN is set — tap to change",
            color = Color(0xFF8A96A3), fontSize = 11.sp
        )
    }
    Text("🔒", fontSize = 18.sp)
}

if (showPinDialog) {
    AlertDialog(
        onDismissRequest = { showPinDialog = false },
        title = { Text("Set App Lock PIN") },
        text = {
           OutlinedTextField(
    value = pinText,
    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) pinText = it },
    singleLine = true,
    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
    modifier = Modifier.fillMaxWidth()
)
        },
        confirmButton = {
            TextButton(onClick = {
                prefs.edit().putString("appPin", pinText).apply()
                showPinDialog = false
            }) { Text("Save", color = NeonGreen) }
        },
        dismissButton = {
            TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
        }
    )
}

        // Sleep Schedule + Widget (coming soon placeholders)
       Row(
    Modifier.fillMaxWidth()
        .background(CardColor, RoundedCornerShape(12.dp))
        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
        .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Column(Modifier.weight(1f)) {
        Text("Sleep Schedule", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text("Auto ON: 11:00 PM – 6:00 AM", color = Color(0xFF8A96A3), fontSize = 11.sp)
    }
    var sleepOn by remember { mutableStateOf(prefs.getBoolean("sleepSchedule", false)) }
    Switch(
        checked = sleepOn,
        onCheckedChange = {
            sleepOn = it
            prefs.edit().putBoolean("sleepSchedule", it).apply()
        },
        colors = SwitchDefaults.colors(checkedThumbColor = NeonGreen)
    )
}
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth()
                .background(CardColor, RoundedCornerShape(12.dp))
                .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Quick Widget", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Long-press home screen → Widgets → Busy Mode", color = Color(0xFF8A96A3), fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
Text(
    "Built by Shaanbilal",
    color = Color(0xFF4A5560),
    fontSize = 11.sp,
    fontWeight = FontWeight.Medium
)
Spacer(Modifier.height(8.dp))
    }
}
fun normalizePhoneNumber(raw: String): String {
    val digits = raw.replace(Regex("[^0-9+]"), "")
    return when {
        digits.startsWith("+254") -> digits
        digits.startsWith("254") -> "+$digits"
        digits.startsWith("0") && digits.length >= 10 -> "+254" + digits.substring(1)
        else -> digits
    }
}
