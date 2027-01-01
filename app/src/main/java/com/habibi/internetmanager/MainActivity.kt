package com.habibi.internetmanager

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Screen(
            onStart = { requestVpn() },
            onStop = { stopService(Intent(this, AppBlockVpnService::class.java)) }
        ) }
    }

    private var pendingStart: (() -> Unit)? = null
    private val vpnPermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startForegroundService(Intent(this, AppBlockVpnService::class.java))
        }
    }

    private fun requestVpn() {
        val prepare = VpnService.prepare(this)
        if (prepare == null) startForegroundService(Intent(this, AppBlockVpnService::class.java))
        else vpnPermission.launch(prepare)
    }
}

@Composable
private fun Screen(onStart: () -> Unit, onStop: () -> Unit) {
    var running by remember { mutableStateOf(false) }
    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("مدیر اینترنت حبیبی", style = MaterialTheme.typography.headlineMedium)
                Text("کنترول اینترنت برنامه‌ها")
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("برنامه هدف", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("imo")
                        Text("بسته‌های اینترنتی ایمو از مسیر فایروال محلی عبور می‌کند.")
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { onStart(); running = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !running
                        ) { Text("قطع اینترنت ایمو") }
                        OutlinedButton(
                            onClick = { onStop(); running = false },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = running
                        ) { Text("وصل‌کردن دوباره اینترنت ایمو") }
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("وضعیت")
                        Text(if (running) "درخواست فعال‌سازی فایروال ارسال شد؛ اجازه VPN را تأیید کن." else "فایروال خاموش است.")
                    }
                }
                Text("یادداشت: این نسخه اینترنت ایمو را قطع/وصل می‌کند؛ محدودیت سرعت دانلود و آپلود و شمارش دقیق حجم هنوز در حال توسعه است.")
                Text("برای کارکرد، اجازه اتصال VPN را در گوشی تأیید کن. هم‌زمان VPN دیگری فعال نباشد.")
            }
        }
    }
}
