package com.voidfullstack.strata.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.voidfullstack.strata.MainActivity
import com.voidfullstack.strata.R

object NotificationHelper {
    const val CHANNEL_REMINDERS = "strata_reminders"
    const val CHANNEL_DIGEST = "strata_digest"

    const val EXTRA_ISSUE_ID = "extra_issue_id"
    const val EXTRA_ISSUE_KEY = "extra_issue_key"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_ACTION = "extra_action"

    const val ACTION_SHOW_REMINDER = "com.voidfullstack.strata.ACTION_SHOW_REMINDER"
    const val ACTION_SHOW_DIGEST = "com.voidfullstack.strata.ACTION_SHOW_DIGEST"
    const val ACTION_MARK_DONE = "com.voidfullstack.strata.ACTION_MARK_DONE"

    const val DIGEST_NOTIFICATION_ID = 900_001

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notification_channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_reminders_desc)
                enableVibration(true)
            }
            val digestChannel = NotificationChannel(
                CHANNEL_DIGEST,
                context.getString(R.string.notification_channel_digest_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_digest_desc)
            }
            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(digestChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showIssueReminder(
        context: Context,
        issueId: Long,
        issueKey: String,
        title: String,
        body: String
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        createChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ISSUE_ID, issueId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            issueId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MARK_DONE
            putExtra(EXTRA_ISSUE_ID, issueId)
            putExtra(EXTRA_ISSUE_KEY, issueKey)
        }
        val markDonePending = PendingIntent.getBroadcast(
            context,
            (issueId.toInt() + 100_000),
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_strata)
            .setContentTitle("$issueKey · $title")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(
                R.drawable.ic_notification_strata,
                context.getString(R.string.action_done),
                markDonePending
            )
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(issueId.toInt(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showDigestNotification(context: Context, title: String, summary: String): Boolean {
        if (!hasNotificationPermission(context)) return false
        createChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            DIGEST_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_DIGEST)
            .setSmallIcon(R.drawable.ic_notification_strata)
            .setContentTitle(title)
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(DIGEST_NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
