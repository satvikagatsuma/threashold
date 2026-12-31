package com.threshold.gatekeeper.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.threshold.gatekeeper.ThresholdApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Re-arms active holds, focus sessions, and pending anti-bypass unlock timers
 * after device reboot or app update so enforcement survives process death.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? ThresholdApp
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.repository.pruneExpiredStates()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
