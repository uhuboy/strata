package com.voidfullstack.strata.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.voidfullstack.strata.StrataApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as? StrataApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val scheduler = app.container.reminderScheduler
                val pendingIssues = app.container.repository.getPendingReminderIssues()
                pendingIssues.forEach { scheduler.scheduleIssueReminder(it) }

                val settings = app.container.preferencesRepository.settingsFlow.first()
                if (settings.dailyDigestEnabled) {
                    scheduler.scheduleDailyDigest(true, settings.digestHour, settings.digestMinute)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
