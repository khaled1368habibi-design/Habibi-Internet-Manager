package com.habibi.internetmanager

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicBoolean

class AppBlockVpnService : VpnService() {
    private var tun: ParcelFileDescriptor? = null
    private val running = AtomicBoolean(false)
    private var worker: Thread? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotification()
        startForeground(41, Notification.Builder(this, CHANNEL)
            .setContentTitle("مدیر اینترنت حبیبی")
            .setContentText("فایروال ایمو فعال است")
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .build())
        if (!running.get()) startBlocking()
        return START_STICKY
    }

    private fun startBlocking() {
        try {
            val builder = Builder()
                .setSession("Habibi Internet Manager")
                .addAddress("10.77.0.1", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("10.77.0.1")
                .setMtu(1500)
            builder.addAllowedApplication(IMO_PACKAGE)
            tun = builder.establish()
            val fd = tun ?: run { stopSelf(); return }
            running.set(true)
            worker = Thread {
                val buffer = ByteArray(32767)
                try {
                    FileInputStream(fd.fileDescriptor).use { input ->
                        while (running.get()) {
                            // Deliberately discard packets: this is a per-app pause firewall,
                            // not a bandwidth shaper or a forwarding VPN.
                            if (input.read(buffer) < 0) break
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    running.set(false)
                }
            }.apply { name = "HabibiVpnDropper"; isDaemon = true; start() }
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun createNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "کنترول اینترنت", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    override fun onDestroy() {
        running.set(false)
        try { tun?.close() } catch (_: Exception) {}
        tun = null
        worker?.interrupt()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = super.onBind(intent)

    companion object {
        private const val CHANNEL = "habibi_firewall"
        private const val IMO_PACKAGE = "com.imo.android.imoim"
    }
}
