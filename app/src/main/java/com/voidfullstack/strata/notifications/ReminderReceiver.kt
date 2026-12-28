package com.voidfullstack.strata.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.voidfullstack.strata.StrataApplication
import com.voidfullstack.strata.data.local.IssueState
import com.voidfullstack.strata.data.local.NotificationEntity
import com.voidfullstack.strata.data.local.NotificationType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? StrataApplication ?: return
        val repository = app.container.repository
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    NotificationHelper.ACTION_SHOW_REMINDER -> {
                        val issueId = intent.getLongExtra(NotificationHelper.EXTRA_ISSUE_ID, -1L)
                        val issueKey = intent.getStringExtra(NotificationHelper.EXTRA_ISSUE_KEY) ?: "TASK"
                        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "Scheduled reminder"
                        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: "Tap to review this issue."

                        NotificationHelper.showIssueReminder(context, issueId, issueKey, title, body)
                        repository.logNotification(
                            NotificationEntity(
                                issueId = issueId.takeIf { it > 0L },
                                issueKey = issueKey,
                                title = title,
                                body = body,
                                type = NotificationType.REMINDER
                            )
                        )
                    }

                    NotificationHelper.ACTION_MARK_DONE -> {
                        val issueId = intent.getLongExtra(NotificationHelper.EXTRA_ISSUE_ID, -1L)
                        if (issueId > 0L) {
                            repository.updateIssueState(issueId, IssueState.DONE)
                            NotificationHelper.cancelNotification(context, issueId.toInt())
                        }
                    }

                    NotificationHelper.ACTION_SHOW_DIGEST -> {
                        val allIssues = repository.getAllIssuesOnce()
                        val now = System.currentTimeMillis()
                        val openCount = allIssues.count {
                            it.state != IssueState.DONE && it.state != IssueState.CANCELLED
                        }
                        val overdueCount = allIssues.count {
                            it.state != IssueState.DONE &&
                                it.state != IssueState.CANCELLED &&
                                it.dueDate != null &&
                                it.dueDate < now
                        }
                        val summary = if (overdueCount > 0) {
                            "$openCount open issues in your offline vault · $overdueCount overdue need attention."
                        } else {
                            "$openCount open issues ready to move forward today."
                        }
                        NotificationHelper.showDigestNotification(
                            context,
                            "Daily Focus Digest",
                            summary
                        )
                        repository.logNotification(
                            NotificationEntity(
                                title = "Daily Focus Digest",
                                body = summary,
                                type = NotificationType.DIGEST
                            )
                        )
                        val settings = app.container.preferencesRepository.settingsFlow.first()
                        if (settings.dailyDigestEnabled) {
                            app.container.reminderScheduler.scheduleDailyDigest(
                                true,
                                settings.digestHour,
                                settings.digestMinute
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
