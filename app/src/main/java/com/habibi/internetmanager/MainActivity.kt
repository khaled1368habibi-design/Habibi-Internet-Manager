package com.habibi.internetmanager

import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.net.VpnService
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import java.util.Calendar

class MainActivity : ComponentActivity() {
    private var vpnGranted by mutableStateOf(false)
    private val vpnPermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        vpnGranted = result.resultCode == Activity.RESULT_OK
        if (vpnGranted) startFirewall()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Screen(
                onStart = { requestVpn() },
                onStop = { stopService(Intent(this, AppBlockVpnService::class.java)) },
                onUsagePermission = { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                readUsage = { readImoUsageToday() }
            )
        }
    }

    private fun requestVpn() {
        val prepare = VpnService.prepare(this)
        if (prepare == null) startFirewall() else vpnPermission.launch(prepare)
    }

    private fun startFirewall() {
        startForegroundService(Intent(this, AppBlockVpnService::class.java))
    }

    private fun hasUsageAccess(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun readImoUsageToday(): String {
        if (!hasUsageAccess()) return "برای مشاهده مصرف، دسترسی «Usage access» را فعال کن."
        return try {
            val uid = packageManager.getApplicationInfo("com.imo.android.imoim", 0).uid
            val start = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val end = System.currentTimeMillis()
            val manager = getSystemService(Context.NETWORK_STATS_SERVICE) as NetworkStatsManager
            var rx = 0L
            var tx = 0L
            for (type in intArrayOf(ConnectivityManager.TYPE_WIFI, ConnectivityManager.TYPE_MOBILE)) {
                var stats: NetworkStats? = null
                try {
                    stats = manager.queryDetailsForUid(type, null, start, end, uid)
                    val bucket = NetworkStats.Bucket()
                    while (stats.hasNextBucket()) {
                        stats.getNextBucket(bucket)
                        rx += bucket.rxBytes
                        tx += bucket.txBytes
                    }
                } finally {
                    stats?.close()
                }
            }
            "دریافت امروز: ${formatBytes(rx)}\nارسال امروز: ${formatBytes(tx)}\nمجموع: ${formatBytes(rx + tx)}"
        } catch (_: Exception) {
            "مصرف ایمو در دسترس نیست؛ مطمئن شو ایمو نصب است و دسترسی آمار مصرف فعال شده."
        }
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes بایت"
        val kb = bytes / 1024.0
        if (kb < 1024) return "%.1f KB".format(kb)
        val mb = kb / 1024.0
        if (mb < 1024) return "%.1f MB".format(mb)
        return "%.2f GB".format(mb / 1024.0)
    }
}

@Composable
private fun Screen(
    onStart: () -> Unit,
    onStop: () -> Unit,
    onUsagePermission: () -> Unit,
    readUsage: () -> String
) {
    var running by remember { mutableStateOf(false) }
    var usage by remember { mutableStateOf("برای خواندن مصرف امروز، دکمه تازه‌سازی را بزن.") }
    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("مدیر اینترنت حبیبی", style = MaterialTheme.typography.headlineMedium)
                Text("کنترول مصرف اینترنت برنامه‌ها")
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("کنترول ایمو", style = MaterialTheme.typography.titleMedium)
                        Text("با فعال‌کردن فایروال، اینترنت ایمو قطع می‌شود؛ برنامه‌های دیگر از VPN عبور نمی‌کنند.")
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { onStart(); running = true }, modifier = Modifier.fillMaxWidth(), enabled = !running) {
                            Text("قطع اینترنت ایمو")
                        }
                        OutlinedButton(onClick = { onStop(); running = false }, modifier = Modifier.fillMaxWidth(), enabled = running) {
                            Text("وصل‌کردن دوباره اینترنت ایمو")
                        }
                        Text(if (running) "درخواست فعال‌سازی ارسال شد." else "فایروال خاموش است.")
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("مصرف اینترنت ایمو امروز", style = MaterialTheme.typography.titleMedium)
                        Text(usage)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onUsagePermission, modifier = Modifier.fillMaxWidth()) {
                            Text("فعال‌کردن دسترسی آمار مصرف")
                        }
                        Button(onClick = { usage = readUsage() }, modifier = Modifier.fillMaxWidth()) {
                            Text("تازه‌سازی مصرف امروز")
                        }
                    }
                }
                Text("یادآوری: آمار اندروید ممکن است با تأخیر به‌روز شود. این نسخه هنوز محدودکننده سرعت یا سقف روزانه نیست.")
                Text("برای قطع اینترنت، اجازه VPN را تأیید کن. هم‌زمان VPN دیگری فعال نباشد.")
            }
        }
    }
}
