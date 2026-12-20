package com.devicegateway.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.telephony.SmsManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

// Foreground service: heartbeat, command poll, aur owner ke bheje SMS. Notification hamesha dikhta hai.
class GatewayService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val note: Notification = NotificationCompat.Builder(this, CH)
            .setContentTitle("Device Gateway")
            .setContentText("Server se connected, live sync chal raha hai")
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(1, note)
        }
        if (job == null) {
            val appCtx = applicationContext
            job = scope.launch { loop(appCtx) }
        }
        return START_STICKY
    }

    private suspend fun loop(ctx: Context) {
        val p = Prefs(ctx)
        var lastBeat = 0L
        while (true) {
            try {
                if (p.serverUrl.isNotBlank()) {
                    if (!p.registered) {
                        val r = Api.register(p)
                        p.status = r.optString("status", "pending")
                        p.registered = true
                        p.log("Register ho gaya. Owner panel par approve karo.")
                    }
                    if (System.currentTimeMillis() - lastBeat > 30_000) {
                        val r = Api.heartbeat(p)
                        p.status = r.optString("status", p.status)
                        lastBeat = System.currentTimeMillis()
                        p.lastSync = lastBeat
                    }
                    if (p.status == "active") {
                        val cmds = Api.poll(p)
                        for (i in 0 until cmds.length()) handleCommand(p, cmds.getJSONObject(i))
                        SyncWorker.enqueue(ctx)
                    }
                }
            } catch (e: HttpError) {
                if (e.code == 401) p.log("Token galat hai ya device server par nahi hai")
                else p.log("Server: ${e.message}")
            } catch (e: Exception) {
                p.log("Network: ${e.message ?: "error"}")
            }
            delay(4000)
        }
    }

    private suspend fun handleCommand(p: Prefs, c: JSONObject) {
        if (c.optString("action") != "sms") return
        val id = c.optString("id")
        val to = c.optString("to")
        val msg = c.optString("message")
        try {
            sendSms(to, msg)
            Api.result(p, id, true, "")
            p.log("SMS bheja: $to")
        } catch (e: Exception) {
            p.log("SMS fail: ${e.message}")
            try {
                Api.result(p, id, false, e.message ?: "send failed")
            } catch (e2: Exception) {
                p.log("Result nahi bhej paaya: ${e2.message}")
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun sendSms(to: String, msg: String) {
        require(to.isNotBlank()) { "number khaali hai" }
        val sm = if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(SmsManager::class.java)
        } else {
            SmsManager.getDefault()
        }
        sm.sendMultipartTextMessage(to, null, sm.divideMessage(msg), null, null)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CH, "Device Gateway", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    override fun onDestroy() {
        job?.cancel()
        super.onDestroy()
    }

    companion object {
        const val CH = "dg_live"

        fun start(ctx: Context) {
            ContextCompat.startForegroundService(ctx, Intent(ctx, GatewayService::class.java))
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, GatewayService::class.java))
        }
    }
}
