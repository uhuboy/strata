package com.voidfullstack.strata.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StrataDao {
    // Projects
    @Query("SELECT * FROM projects WHERE isArchived = 0 ORDER BY createdAt ASC")
    fun observeActiveProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY createdAt ASC")
    suspend fun getAllProjectsOnce(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Long): ProjectEntity?

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun getProjectCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    // Cycles
    @Query("SELECT * FROM cycles ORDER BY isCompleted ASC, startDate DESC")
    fun observeAllCycles(): Flow<List<CycleEntity>>

    @Query("SELECT * FROM cycles WHERE projectId = :projectId ORDER BY isCompleted ASC, startDate DESC")
    fun observeCyclesForProject(projectId: Long): Flow<List<CycleEntity>>

    @Query("SELECT * FROM cycles ORDER BY startDate ASC")
    suspend fun getAllCyclesOnce(): List<CycleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCycle(cycle: CycleEntity): Long

    @Update
    suspend fun updateCycle(cycle: CycleEntity)

    @Delete
    suspend fun deleteCycle(cycle: CycleEntity)

    // Labels
    @Query("SELECT * FROM labels ORDER BY name ASC")
    fun observeAllLabels(): Flow<List<LabelEntity>>

    @Query("SELECT * FROM labels ORDER BY name ASC")
    suspend fun getAllLabelsOnce(): List<LabelEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLabel(label: LabelEntity): Long

    @Delete
    suspend fun deleteLabel(label: LabelEntity)

    // Issues
    @Transaction
    @Query("SELECT * FROM issues ORDER BY updatedAt DESC")
    fun observeAllIssuesWithDetails(): Flow<List<IssueWithDetails>>

    @Transaction
    @Query("SELECT * FROM issues WHERE projectId = :projectId ORDER BY updatedAt DESC")
    fun observeIssuesForProject(projectId: Long): Flow<List<IssueWithDetails>>

    @Transaction
    @Query("SELECT * FROM issues WHERE id = :issueId LIMIT 1")
    fun observeIssueWithDetails(issueId: Long): Flow<IssueWithDetails?>

    @Query("SELECT * FROM issues WHERE id = :issueId LIMIT 1")
    suspend fun getIssueById(issueId: Long): IssueEntity?

    @Query("SELECT * FROM issues ORDER BY id ASC")
    suspend fun getAllIssuesOnce(): List<IssueEntity>

    @Query("SELECT * FROM issues WHERE reminderEnabled = 1 AND reminderAt IS NOT NULL AND state NOT IN ('DONE', 'CANCELLED')")
    suspend fun getPendingReminderIssues(): List<IssueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssue(issue: IssueEntity): Long

    @Update
    suspend fun updateIssue(issue: IssueEntity)

    @Query("DELETE FROM issues WHERE id = :issueId")
    suspend fun deleteIssueById(issueId: Long)

    // Issue <-> Label CrossRefs
    @Query("SELECT * FROM issue_labels")
    suspend fun getAllCrossRefsOnce(): List<IssueLabelCrossRef>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIssueLabel(crossRef: IssueLabelCrossRef)

    @Query("DELETE FROM issue_labels WHERE issueId = :issueId AND labelId = :labelId")
    suspend fun deleteIssueLabel(issueId: Long, labelId: Long)

    @Query("DELETE FROM issue_labels WHERE issueId = :issueId")
    suspend fun clearLabelsForIssue(issueId: Long)

    // SubTasks
    @Query("SELECT * FROM sub_tasks ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllSubTasksOnce(): List<SubTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubTask(subTask: SubTaskEntity): Long

    @Update
    suspend fun updateSubTask(subTask: SubTaskEntity)

    @Query("DELETE FROM sub_tasks WHERE id = :subTaskId")
    suspend fun deleteSubTaskById(subTaskId: Long)

    // Activities
    @Query("SELECT * FROM activities WHERE issueId = :issueId ORDER BY createdAt DESC")
    fun observeActivitiesForIssue(issueId: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities ORDER BY createdAt ASC")
    suspend fun getAllActivitiesOnce(): List<ActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityEntity): Long

    // Notifications (Local Inbox)
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun observeAllNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
    fun observeUnreadNotificationCount(): Flow<Int>

    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    suspend fun getAllNotificationsOnce(): List<NotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Query("UPDATE notifications SET isRead = 1")
    suspend fun markAllNotificationsRead()

    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun deleteNotificationById(id: Long)

    @Query("DELETE FROM notifications")
    suspend fun clearAllNotifications()

    // Full reset (for JSON restore)
    @Query("DELETE FROM activities")
    suspend fun deleteAllActivities()

    @Query("DELETE FROM sub_tasks")
    suspend fun deleteAllSubTasks()

    @Query("DELETE FROM issue_labels")
    suspend fun deleteAllCrossRefs()

    @Query("DELETE FROM issues")
    suspend fun deleteAllIssues()

    @Query("DELETE FROM cycles")
    suspend fun deleteAllCycles()

    @Query("DELETE FROM labels")
    suspend fun deleteAllLabels()

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()
}
