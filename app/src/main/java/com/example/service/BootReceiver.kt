package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.prefs.AlertPreferences

/**
 * Automatically resumes 24/7 seismic surveillance after device reboot
 * when the user has enabled continuous protection.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val settings = AlertPreferences(context).settings.value
            if (settings.alertsEnabled && settings.backgroundMonitorEnabled) {
                SismoMonitorService.start(context)
            }
        }
    }
}
