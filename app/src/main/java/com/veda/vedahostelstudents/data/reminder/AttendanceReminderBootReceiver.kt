package com.veda.vedahostelstudents.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.veda.vedahostelstudents.data.model.AttendanceSessionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * BroadcastReceiver triggered when device reboots.
 *
 * Restores local attendance reminders from local Room database without contacting Firebase.
 */
class AttendanceReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                AttendanceReminderManager.restoreOffline(context)
            } catch (_: Exception) {
                // Ignore error on boot restore
            } finally {
                pendingResult.finish()
            }
        }
    }
}
