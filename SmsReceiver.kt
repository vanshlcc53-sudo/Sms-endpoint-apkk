package com.devicegateway.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import org.json.JSONObject

// Naya SMS aaye to queue me daalo, phir SyncWorker server par bhejega
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val from = msgs.firstOrNull()?.originatingAddress ?: ""
        val body = msgs.joinToString("") { it.messageBody ?: "" }
        if (body.isBlank()) return

        val item = JSONObject().put("from", from).put("body", body).toString()
        Prefs(context).enqueue(item)
        SyncWorker.enqueue(context)
    }
}
