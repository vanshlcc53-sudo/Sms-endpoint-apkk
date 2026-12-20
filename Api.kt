package com.devicegateway.app

import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class HttpError(val code: Int, message: String) : Exception(message)

// Ye sab calls tumhare server ke /device/... routes par jaate hain
object Api {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val json = "application/json".toMediaType()

    private suspend fun call(base: String, method: String, path: String, body: JSONObject? = null): String =
        withContext(Dispatchers.IO) {
            val reqBody = when {
                body != null -> body.toString().toRequestBody(json)
                method == "POST" -> "".toRequestBody(json)
                else -> null
            }
            val req = Request.Builder().url(base + path).method(method, reqBody).build()
            http.newCall(req).execute().use { r ->
                val text = r.body?.string().orEmpty()
                if (!r.isSuccessful) throw HttpError(r.code, errorOf(text))
                text
            }
        }

    private fun errorOf(t: String): String = try {
        JSONObject(t).optString("error", t.take(120))
    } catch (e: Exception) {
        t.take(120)
    }

    private fun identity(p: Prefs): JSONObject =
        JSONObject().put("device_id", p.deviceId).put("token", p.token)

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    suspend fun register(p: Prefs): JSONObject =
        JSONObject(call(p.serverUrl, "POST", "/device/register",
            identity(p).put("phone_number", p.phone).put("name", p.name).put("model", Build.MODEL)))

    suspend fun heartbeat(p: Prefs): JSONObject =
        JSONObject(call(p.serverUrl, "POST", "/device/heartbeat",
            identity(p).put("phone_number", p.phone)))

    suspend fun forwardSms(p: Prefs, from: String, body: String) {
        call(p.serverUrl, "POST", "/device/sms", identity(p).put("from", from).put("body", body))
    }

    suspend fun poll(p: Prefs): JSONArray {
        val q = "device_id=${enc(p.deviceId)}&token=${enc(p.token)}"
        return JSONArray(call(p.serverUrl, "GET", "/device/poll?$q"))
    }

    suspend fun result(p: Prefs, commandId: String, ok: Boolean, error: String) {
        call(p.serverUrl, "POST", "/device/result",
            identity(p).put("command_id", commandId).put("ok", ok).put("error", error))
    }
}
