package com.devicegateway.app

import android.content.Context
import org.json.JSONArray
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

// Phone ki local settings, device identity, status, log aur pending SMS queue
class Prefs(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("devicegateway", Context.MODE_PRIVATE)

    init {
        // Pehli baar chalne par device_id aur token ek baar banta hai
        if (p.getString("token", null) == null) {
            val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val token = bytes.joinToString("") { "%02x".format(it) }
            p.edit()
                .putString("device_id", UUID.randomUUID().toString())
                .putString("token", token)
                .apply()
        }
    }

    val deviceId: String get() = p.getString("device_id", "") ?: ""
    val token: String get() = p.getString("token", "") ?: ""

    var serverUrl: String
        get() = p.getString("url", "") ?: ""
        set(v) { p.edit().putString("url", v.trim().trimEnd('/')).apply() }

    var phone: String
        get() = p.getString("phone", "") ?: ""
        set(v) { p.edit().putString("phone", v.trim()).apply() }

    var name: String
        get() = p.getString("name", "My Phone") ?: "My Phone"
        set(v) { p.edit().putString("name", v.trim()).apply() }

    var status: String
        get() = p.getString("status", "") ?: ""
        set(v) { p.edit().putString("status", v).apply() }

    var registered: Boolean
        get() = p.getBoolean("registered", false)
        set(v) { p.edit().putBoolean("registered", v).apply() }

    var lastSync: Long
        get() = p.getLong("last_sync", 0L)
        set(v) { p.edit().putLong("last_sync", v).apply() }

    @Synchronized
    fun log(msg: String) {
        val arr = JSONArray(p.getString("log", "[]") ?: "[]")
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val list = mutableListOf("$time  $msg")
        for (i in 0 until minOf(arr.length(), 39)) list.add(arr.getString(i))
        p.edit().putString("log", JSONArray(list).toString()).apply()
    }

    fun logLines(): List<String> {
        val arr = JSONArray(p.getString("log", "[]") ?: "[]")
        return List(arr.length()) { arr.getString(it) }
    }

    @Synchronized
    fun queue(): List<String> {
        val arr = JSONArray(p.getString("queue", "[]") ?: "[]")
        return List(arr.length()) { arr.getString(it) }
    }

    @Synchronized
    fun enqueue(item: String) {
        val l = queue().toMutableList()
        l.add(item)
        saveQueue(l.takeLast(500))   // 500 se zyada na ho
    }

    @Synchronized
    fun dequeue(item: String) {
        val l = queue().toMutableList()
        l.remove(item)
        saveQueue(l)
    }

    private fun saveQueue(l: List<String>) {
        p.edit().putString("queue", JSONArray(l).toString()).apply()
    }
}
