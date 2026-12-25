package com.locknote.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.locknote.app.LockNoteApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val app = context.applicationContext as LockNoteApp
            LockNoteNotifier.syncNotifications(context, app.repository)
        }
    }
}
