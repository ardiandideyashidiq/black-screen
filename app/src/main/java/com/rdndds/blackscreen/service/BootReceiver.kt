package com.rdndds.blackscreen.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.rdndds.blackscreen.data.BlackScreenPrefs

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val prefs = BlackScreenPrefs.getInstance(context)
            if (prefs.settings.value.autoStartOnBoot && Settings.canDrawOverlays(context)) {
                BlackScreenService.start(context)
            }
        }
    }
}
