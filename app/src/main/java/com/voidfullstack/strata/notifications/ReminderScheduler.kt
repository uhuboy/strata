package com.voidfullstack.strata.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.voidfullstack.strata.data.local.IssueEntity
import java.util.Calendar

class ReminderScheduler(private val context: Context) {
    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun scheduleIssueReminder(issue: IssueEntity) {
        cancelIssueReminder(issue.id)
        val triggerAt = issue.reminderAt ?: return
        if (!issue.reminderEnabled) return
        if (triggerAt <= System.currentTimeMillis()) return

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = NotificationHelper.ACTION_SHOW_REMINDER
            putExtra(NotificationHelper.EXTRA_ISSUE_ID, issue.id)
            putExtra(NotificationHelper.EXTRA_ISSUE_KEY, issue.issueKey)
            putExtra(NotificationHelper.EXTRA_TITLE, issue.title)
            putExtra(
                NotificationHelper.EXTRA_BODY,
                issue.description.ifBlank { "Priority: ${issue.priority.displayName} · State: ${issue.state.displayName}" }
            )
        }
        val pending = PendingIntent.getBroadcast(
            context,
            issue.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager?.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pending
        )
    }

    fun cancelIssueReminder(issueId: Long) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = NotificationHelper.ACTION_SHOW_REMINDER
        }
        val pending = PendingIntent.getBroadcast(
            context,
            issueId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.cancel(pending)
    }

    fun scheduleDailyDigest(enabled: Boolean, hour: Int, minute: Int) {
        cancelDailyDigest()
        if (!enabled) return

        val nextCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = NotificationHelper.ACTION_SHOW_DIGEST
        }
        val pending = PendingIntent.getBroadcast(
            context,
            NotificationHelper.DIGEST_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            nextCalendar.timeInMillis,
            pending
        )
    }

    fun cancelDailyDigest() {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = NotificationHelper.ACTION_SHOW_DIGEST
        }
        val pending = PendingIntent.getBroadcast(
            context,
            NotificationHelper.DIGEST_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager?.cancel(pending)
    }
}
