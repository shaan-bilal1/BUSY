 package com.busymode.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import android.content.Context
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BusyApp() }
    }
}

@Composable
fun BusyApp() {
    val ctx = LocalContext.current
val prefs = ctx.getSharedPreferences("busy", Context.MODE_PRIVATE)
var isOn by remember { mutableStateOf(prefs.getBoolean("isOn", false)) }

LaunchedEffect(isOn) {
    prefs.edit().putBoolean("isOn", isOn).apply()
}
    var isAuto by remember { mutableStateOf(false) }
    var minutes by remember { mutableStateOf(30) }
    var remaining by remember { mutableStateOf(30 * 60) }
    var tab by remember { mutableStateOf("Home") }

    LaunchedEffect(isOn, isAuto) {
        if (isOn && isAuto) {
            remaining = minutes * 60
            while (remaining > 0 && isOn) {
                delay(1000)
                remaining--
            }
            if (remaining == 0) {
    isOn = false
    isAuto = false
}
        }
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF0B0F14)).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Busy Mode", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Block normal calls. Keep WhatsApp and internet on.", color = Color.Gray, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))

        if (tab == "Home") {
            Box(
                Modifier.size(220.dp).background(if (isOn) Color(0xFF00C853) else Color(0xFFD32F2F), CircleShape)
                    .clickable { isOn = !isOn },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (isOn) "ON" else "OFF", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                    Text(if (isOn) "BLOCKING" else "TAP TO BLOCK", color = Color.White, fontSize = 14.sp)
                    if (isOn && isAuto) Text(String.format("%02d:%02d:%02d", remaining/3600, (remaining%3600)/60, remaining%60), color = Color.White)
                }
            }
            Spacer(Modifier.height(20.dp))
            Row {
                Button(onClick = { isAuto = false }, colors = ButtonDefaults.buttonColors(containerColor = if (!isAuto) Color(0xFF00C853) else Color.DarkGray)) { Text("MANUAL") }
                Spacer(Modifier.width(10.dp))
                Button(onClick = { isAuto = true; minutes = 30; isOn = true }, colors = ButtonDefaults.buttonColors(containerColor = if (isAuto) Color(0xFF00C853) else Color.DarkGray)) { Text("AUTO TIMER") }
            }
            if (isAuto) {
                Spacer(Modifier.height(10.dp))
                Row {
                    listOf(30, 60, 120, 240, 480).forEach { m ->
                        Text(if (m < 60) "${m}m" else "${m/60}h", color = if (minutes == m) Color.Green else Color.White,
                            modifier = Modifier.padding(8.dp).clickable { minutes = m; remaining = m * 60 })
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161E27)), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
 Text("Data ON", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("WhatsApp messages ON", color = Color.White)
                    Text("WhatsApp calls RING", color = Color.White)
                    Text("M-Pesa WORKS", color = Color.White)
                }
            }
        } else {
            Text(tab, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(when(tab){
                "History" -> "Blocked calls will show here."
                "Whitelist" -> "Emergency numbers that always ring."
                else -> "Auto SMS, Caller Hears, Widget, Sleep Schedule."
            }, color = Color.Gray)
        }

        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            listOf("Home", "History", "Whitelist", "Settings").forEach { t ->
                Text(t, color = if (tab == t) Color.Green else Color.White, modifier = Modifier.clickable { tab = t }.padding(8.dp))
            }
        }
    }
}
