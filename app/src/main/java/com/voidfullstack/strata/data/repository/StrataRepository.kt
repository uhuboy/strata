package com.voidfullstack.strata.data.repository

import com.voidfullstack.strata.data.local.ActivityEntity
import com.voidfullstack.strata.data.local.ActivityType
import com.voidfullstack.strata.data.local.CycleEntity
import com.voidfullstack.strata.data.local.DatabaseSeeder
import com.voidfullstack.strata.data.local.IssueEntity
import com.voidfullstack.strata.data.local.IssueLabelCrossRef
import com.voidfullstack.strata.data.local.IssuePriority
import com.voidfullstack.strata.data.local.IssueState
import com.voidfullstack.strata.data.local.IssueWithDetails
import com.voidfullstack.strata.data.local.LabelEntity
import com.voidfullstack.strata.data.local.NotificationEntity
import com.voidfullstack.strata.data.local.NotificationType
import com.voidfullstack.strata.data.local.ProjectEntity
import com.voidfullstack.strata.data.local.StrataDao
import com.voidfullstack.strata.data.local.SubTaskEntity
import com.voidfullstack.strata.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class StrataRepository(
    private val dao: StrataDao,
    private val scheduler: ReminderScheduler
) {
    val activeProjects: Flow<List<ProjectEntity>> = dao.observeActiveProjects()
    val allCycles: Flow<List<CycleEntity>> = dao.observeAllCycles()
    val allLabels: Flow<List<LabelEntity>> = dao.observeAllLabels()
    val allIssues: Flow<List<IssueWithDetails>> = dao.observeAllIssuesWithDetails()
    val allNotifications: Flow<List<NotificationEntity>> = dao.observeAllNotifications()
    val unreadNotificationCount: Flow<Int> = dao.observeUnreadNotificationCount()

    fun observeIssuesForProject(projectId: Long): Flow<List<IssueWithDetails>> =
        dao.observeIssuesForProject(projectId)

    fun observeCyclesForProject(projectId: Long): Flow<List<CycleEntity>> =
        dao.observeCyclesForProject(projectId)

    fun observeIssueWithDetails(issueId: Long): Flow<IssueWithDetails?> =
        dao.observeIssueWithDetails(issueId)

    fun observeActivitiesForIssue(issueId: Long): Flow<List<ActivityEntity>> =
        dao.observeActivitiesForIssue(issueId)

    suspend fun seedIfEmpty() {
        DatabaseSeeder.seedIfEmpty(dao)
    }

    suspend fun getAllIssuesOnce(): List<IssueEntity> = dao.getAllIssuesOnce()

    suspend fun getPendingReminderIssues(): List<IssueEntity> = dao.getPendingReminderIssues()

    // Projects
    suspend fun createProject(
        name: String,
        key: String,
        description: String,
        colorHex: String
    ): Long {
        val cleanKey = key.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(5).ifBlank { "PRJ" }
        return dao.insertProject(
            ProjectEntity(
                key = cleanKey,
                name = name.trim(),
                description = description.trim(),
                colorHex = colorHex,
                nextIssueNumber = 1
            )
        )
    }

    suspend fun updateProject(project: ProjectEntity) {
        dao.updateProject(project)
    }

    suspend fun deleteProject(project: ProjectEntity) {
        dao.deleteProject(project)
    }

    // Cycles
    suspend fun createCycle(
        projectId: Long,
        name: String,
        description: String,
        startDate: Long,
        endDate: Long
    ): Long {
        return dao.insertCycle(
            CycleEntity(
                projectId = projectId,
                name = name.trim(),
                description = description.trim(),
                startDate = startDate,
                endDate = endDate,
                isCompleted = false
            )
        )
    }

    suspend fun toggleCycleCompleted(cycle: CycleEntity) {
        dao.updateCycle(cycle.copy(isCompleted = !cycle.isCompleted))
    }

    suspend fun deleteCycle(cycle: CycleEntity) {
        dao.deleteCycle(cycle)
    }

    // Labels
    suspend fun createLabel(name: String, colorHex: String): Long {
        return dao.insertLabel(LabelEntity(name = name.trim(), colorHex = colorHex))
    }

    suspend fun deleteLabel(label: LabelEntity) {
        dao.deleteLabel(label)
    }

    // Issues
    suspend fun createIssue(
        projectId: Long,
        title: String,
        description: String = "",
        state: IssueState = IssueState.TODO,
        priority: IssuePriority = IssuePriority.MEDIUM,
        cycleId: Long? = null,
        dueDate: Long? = null,
        reminderAt: Long? = null,
        labelIds: List<Long> = emptyList()
    ): Long {
        val project = dao.getProjectById(projectId) ?: return -1L
        val seq = project.nextIssueNumber
        val key = "${project.key}-$seq"
        dao.updateProject(project.copy(nextIssueNumber = seq + 1))

        val now = System.currentTimeMillis()
        val hasReminder = reminderAt != null && reminderAt > now
        val entity = IssueEntity(
            projectId = projectId,
            sequenceNumber = seq,
            issueKey = key,
            title = title.trim(),
            description = description.trim(),
            state = state,
            priority = priority,
            cycleId = cycleId,
            dueDate = dueDate,
            reminderAt = reminderAt,
            reminderEnabled = hasReminder,
            createdAt = now,
            updatedAt = now
        )
        val issueId = dao.insertIssue(entity)

        labelIds.forEach { labelId ->
            dao.insertIssueLabel(IssueLabelCrossRef(issueId, labelId))
        }
        dao.insertActivity(
            ActivityEntity(
                issueId = issueId,
                type = ActivityType.CREATED,
                message = "Created issue $key"
            )
        )
        if (hasReminder) {
            scheduler.scheduleIssueReminder(entity.copy(id = issueId))
        }
        return issueId
    }

    suspend fun updateIssueDetails(issueId: Long, title: String, description: String) {
        val existing = dao.getIssueById(issueId) ?: return
        val updated = existing.copy(
            title = title.trim().ifBlank { existing.title },
            description = description.trim(),
            updatedAt = System.currentTimeMillis()
        )
        dao.updateIssue(updated)
        if (updated.reminderEnabled) {
            scheduler.scheduleIssueReminder(updated)
        }
    }

    suspend fun updateIssueState(issueId: Long, newState: IssueState) {
        val existing = dao.getIssueById(issueId) ?: return
        if (existing.state == newState) return
        val updated = existing.copy(state = newState, updatedAt = System.currentTimeMillis())
        dao.updateIssue(updated)
        dao.insertActivity(
            ActivityEntity(
                issueId = issueId,
                type = ActivityType.STATE_CHANGED,
                message = "Moved from ${existing.state.displayName} to ${newState.displayName}"
            )
        )
        if (newState == IssueState.DONE || newState == IssueState.CANCELLED) {
            scheduler.cancelIssueReminder(issueId)
        } else if (updated.reminderEnabled && (updated.reminderAt ?: 0L) > System.currentTimeMillis()) {
            scheduler.scheduleIssueReminder(updated)
        }
    }

    suspend fun updateIssuePriority(issueId: Long, newPriority: IssuePriority) {
        val existing = dao.getIssueById(issueId) ?: return
        if (existing.priority == newPriority) return
        dao.updateIssue(existing.copy(priority = newPriority, updatedAt = System.currentTimeMillis()))
        dao.insertActivity(
            ActivityEntity(
                issueId = issueId,
                type = ActivityType.PRIORITY_CHANGED,
                message = "Priority set to ${newPriority.displayName}"
            )
        )
    }

    suspend fun updateIssueCycle(issueId: Long, cycleId: Long?, cycleName: String?) {
        val existing = dao.getIssueById(issueId) ?: return
        if (existing.cycleId == cycleId) return
        dao.updateIssue(existing.copy(cycleId = cycleId, updatedAt = System.currentTimeMillis()))
        dao.insertActivity(
            ActivityEntity(
                issueId = issueId,
                type = ActivityType.CYCLE_CHANGED,
                message = if (cycleName != null) "Assigned to $cycleName" else "Removed from cycle"
            )
        )
    }

    suspend fun updateIssueDueDate(issueId: Long, dueDate: Long?) {
        val existing = dao.getIssueById(issueId) ?: return
        dao.updateIssue(existing.copy(dueDate = dueDate, updatedAt = System.currentTimeMillis()))
        dao.insertActivity(
            ActivityEntity(
                issueId = issueId,
                type = ActivityType.DUE_DATE_CHANGED,
                message = if (dueDate != null) "Updated due date" else "Cleared due date"
            )
        )
    }

    suspend fun updateIssueReminder(issueId: Long, reminderAt: Long?, enabled: Boolean) {
        val existing = dao.getIssueById(issueId) ?: return
        val updated = existing.copy(
            reminderAt = reminderAt,
            reminderEnabled = enabled && reminderAt != null,
            updatedAt = System.currentTimeMillis()
        )
        dao.updateIssue(updated)
        if (updated.reminderEnabled && (updated.reminderAt ?: 0L) > System.currentTimeMillis()) {
            scheduler.scheduleIssueReminder(updated)
        } else {
            scheduler.cancelIssueReminder(issueId)
        }
    }

    suspend fun toggleStarred(issueId: Long) {
        val existing = dao.getIssueById(issueId) ?: return
        dao.updateIssue(existing.copy(isStarred = !existing.isStarred, updatedAt = System.currentTimeMillis()))
    }

    suspend fun toggleLabelOnIssue(issueId: Long, labelId: Long, currentlyAttached: Boolean) {
        if (currentlyAttached) {
            dao.deleteIssueLabel(issueId, labelId)
        } else {
            dao.insertIssueLabel(IssueLabelCrossRef(issueId, labelId))
        }
    }

    suspend fun deleteIssue(issueId: Long) {
        scheduler.cancelIssueReminder(issueId)
        dao.deleteIssueById(issueId)
    }

    // Sub-tasks
    suspend fun addSubTask(issueId: Long, title: String, sortOrder: Int) {
        if (title.isBlank()) return
        dao.insertSubTask(SubTaskEntity(issueId = issueId, title = title.trim(), sortOrder = sortOrder))
    }

    suspend fun toggleSubTask(subTask: SubTaskEntity) {
        dao.updateSubTask(subTask.copy(isCompleted = !subTask.isCompleted))
    }

    suspend fun deleteSubTask(subTaskId: Long) {
        dao.deleteSubTaskById(subTaskId)
    }

    // Comments
    suspend fun addComment(issueId: Long, message: String) {
        if (message.isBlank()) return
        dao.insertActivity(
            ActivityEntity(
                issueId = issueId,
                type = ActivityType.COMMENT,
                message = message.trim()
            )
        )
    }

    // Notifications (Local Inbox)
    suspend fun logNotification(notification: NotificationEntity) {
        dao.insertNotification(notification)
    }

    suspend fun markNotificationRead(id: Long) {
        dao.markNotificationRead(id)
    }

    suspend fun markAllNotificationsRead() {
        dao.markAllNotificationsRead()
    }

    suspend fun deleteNotification(id: Long) {
        dao.deleteNotificationById(id)
    }

    suspend fun clearAllNotifications() {
        dao.clearAllNotifications()
    }

    suspend fun recordTestNotification(): NotificationEntity {
        val entity = NotificationEntity(
            title = "Local reminder test",
            body = "Push notifications work fully offline without any server connection.",
            type = NotificationType.STATUS_UPDATE,
            isRead = false
        )
        val id = dao.insertNotification(entity)
        return entity.copy(id = id)
    }
}
