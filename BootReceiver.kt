package com.devicegateway.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// Phone restart ke baad service apne aap chalu
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Prefs(context).registered) GatewayService.start(context)
    }
}
