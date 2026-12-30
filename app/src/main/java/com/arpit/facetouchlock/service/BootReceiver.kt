package com.arpit.facetouchlock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.arpit.facetouchlock.data.LockPrefs

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = LockPrefs(context)
            if (prefs.isLockEnabled || prefs.appLockEnabled) {
                LockScreenService.start(context)
            }
        }
    }
}
