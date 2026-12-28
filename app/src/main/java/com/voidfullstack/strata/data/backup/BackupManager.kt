package com.voidfullstack.strata.data.backup

import com.voidfullstack.strata.data.local.ActivityEntity
import com.voidfullstack.strata.data.local.ActivityType
import com.voidfullstack.strata.data.local.CycleEntity
import com.voidfullstack.strata.data.local.IssueEntity
import com.voidfullstack.strata.data.local.IssueLabelCrossRef
import com.voidfullstack.strata.data.local.IssuePriority
import com.voidfullstack.strata.data.local.IssueState
import com.voidfullstack.strata.data.local.LabelEntity
import com.voidfullstack.strata.data.local.NotificationEntity
import com.voidfullstack.strata.data.local.NotificationType
import com.voidfullstack.strata.data.local.ProjectEntity
import com.voidfullstack.strata.data.local.StrataDao
import com.voidfullstack.strata.data.local.SubTaskEntity
import com.voidfullstack.strata.notifications.ReminderScheduler
import org.json.JSONArray
import org.json.JSONObject

class BackupManager(
    private val dao: StrataDao,
    private val scheduler: ReminderScheduler
) {
    suspend fun exportToJson(): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val projectsJson = JSONArray()
        dao.getAllProjectsOnce().forEach { p ->
            projectsJson.put(
                JSONObject()
                    .put("id", p.id)
                    .put("key", p.key)
                    .put("name", p.name)
                    .put("description", p.description)
                    .put("colorHex", p.colorHex)
                    .put("iconName", p.iconName)
                    .put("nextIssueNumber", p.nextIssueNumber)
                    .put("isArchived", p.isArchived)
                    .put("createdAt", p.createdAt)
            )
        }
        root.put("projects", projectsJson)

        val cyclesJson = JSONArray()
        dao.getAllCyclesOnce().forEach { c ->
            cyclesJson.put(
                JSONObject()
                    .put("id", c.id)
                    .put("projectId", c.projectId)
                    .put("name", c.name)
                    .put("description", c.description)
                    .put("startDate", c.startDate)
                    .put("endDate", c.endDate)
                    .put("isCompleted", c.isCompleted)
                    .put("createdAt", c.createdAt)
            )
        }
        root.put("cycles", cyclesJson)

        val labelsJson = JSONArray()
        dao.getAllLabelsOnce().forEach { l ->
            labelsJson.put(
                JSONObject()
                    .put("id", l.id)
                    .put("name", l.name)
                    .put("colorHex", l.colorHex)
            )
        }
        root.put("labels", labelsJson)

        val issuesJson = JSONArray()
        dao.getAllIssuesOnce().forEach { i ->
            issuesJson.put(
                JSONObject()
                    .put("id", i.id)
                    .put("projectId", i.projectId)
                    .put("sequenceNumber", i.sequenceNumber)
                    .put("issueKey", i.issueKey)
                    .put("title", i.title)
                    .put("description", i.description)
                    .put("state", i.state.name)
                    .put("priority", i.priority.name)
                    .put("cycleId", i.cycleId ?: JSONObject.NULL)
                    .put("dueDate", i.dueDate ?: JSONObject.NULL)
                    .put("reminderAt", i.reminderAt ?: JSONObject.NULL)
                    .put("reminderEnabled", i.reminderEnabled)
                    .put("isStarred", i.isStarred)
                    .put("createdAt", i.createdAt)
                    .put("updatedAt", i.updatedAt)
            )
        }
        root.put("issues", issuesJson)

        val refsJson = JSONArray()
        dao.getAllCrossRefsOnce().forEach { r ->
            refsJson.put(JSONObject().put("issueId", r.issueId).put("labelId", r.labelId))
        }
        root.put("issueLabels", refsJson)

        val subTasksJson = JSONArray()
        dao.getAllSubTasksOnce().forEach { s ->
            subTasksJson.put(
                JSONObject()
                    .put("id", s.id)
                    .put("issueId", s.issueId)
                    .put("title", s.title)
                    .put("isCompleted", s.isCompleted)
                    .put("sortOrder", s.sortOrder)
            )
        }
        root.put("subTasks", subTasksJson)

        val activitiesJson = JSONArray()
        dao.getAllActivitiesOnce().forEach { a ->
            activitiesJson.put(
                JSONObject()
                    .put("id", a.id)
                    .put("issueId", a.issueId)
                    .put("type", a.type.name)
                    .put("message", a.message)
                    .put("createdAt", a.createdAt)
            )
        }
        root.put("activities", activitiesJson)

        val notificationsJson = JSONArray()
        dao.getAllNotificationsOnce().forEach { n ->
            notificationsJson.put(
                JSONObject()
                    .put("id", n.id)
                    .put("issueId", n.issueId ?: JSONObject.NULL)
                    .put("issueKey", n.issueKey ?: JSONObject.NULL)
                    .put("title", n.title)
                    .put("body", n.body)
                    .put("type", n.type.name)
                    .put("isRead", n.isRead)
                    .put("createdAt", n.createdAt)
            )
        }
        root.put("notifications", notificationsJson)

        return root.toString(2)
    }

    suspend fun importFromJson(rawJson: String): Result<Int> = runCatching {
        val root = JSONObject(rawJson)
        val projects = root.getJSONArray("projects")
        val cycles = root.optJSONArray("cycles") ?: JSONArray()
        val labels = root.optJSONArray("labels") ?: JSONArray()
        val issues = root.optJSONArray("issues") ?: JSONArray()
        val refs = root.optJSONArray("issueLabels") ?: JSONArray()
        val subTasks = root.optJSONArray("subTasks") ?: JSONArray()
        val activities = root.optJSONArray("activities") ?: JSONArray()
        val notifications = root.optJSONArray("notifications") ?: JSONArray()

        // Clear existing local data before restoring
        dao.deleteAllActivities()
        dao.deleteAllSubTasks()
        dao.deleteAllCrossRefs()
        dao.deleteAllIssues()
        dao.deleteAllCycles()
        dao.deleteAllLabels()
        dao.deleteAllProjects()
        dao.clearAllNotifications()

        for (i in 0 until projects.length()) {
            val o = projects.getJSONObject(i)
            dao.insertProject(
                ProjectEntity(
                    id = o.getLong("id"),
                    key = o.getString("key"),
                    name = o.getString("name"),
                    description = o.optString("description", ""),
                    colorHex = o.optString("colorHex", "#335CFF"),
                    iconName = o.optString("iconName", "layers"),
                    nextIssueNumber = o.optInt("nextIssueNumber", 1),
                    isArchived = o.optBoolean("isArchived", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        for (i in 0 until labels.length()) {
            val o = labels.getJSONObject(i)
            dao.insertLabel(
                LabelEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    colorHex = o.optString("colorHex", "#335CFF")
                )
            )
        }
        for (i in 0 until cycles.length()) {
            val o = cycles.getJSONObject(i)
            dao.insertCycle(
                CycleEntity(
                    id = o.getLong("id"),
                    projectId = o.getLong("projectId"),
                    name = o.getString("name"),
                    description = o.optString("description", ""),
                    startDate = o.getLong("startDate"),
                    endDate = o.getLong("endDate"),
                    isCompleted = o.optBoolean("isCompleted", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        for (i in 0 until issues.length()) {
            val o = issues.getJSONObject(i)
            val entity = IssueEntity(
                id = o.getLong("id"),
                projectId = o.getLong("projectId"),
                sequenceNumber = o.getInt("sequenceNumber"),
                issueKey = o.getString("issueKey"),
                title = o.getString("title"),
                description = o.optString("description", ""),
                state = runCatching { IssueState.valueOf(o.getString("state")) }.getOrDefault(IssueState.TODO),
                priority = runCatching { IssuePriority.valueOf(o.getString("priority")) }.getOrDefault(IssuePriority.NONE),
                cycleId = if (o.isNull("cycleId")) null else o.getLong("cycleId"),
                dueDate = if (o.isNull("dueDate")) null else o.getLong("dueDate"),
                reminderAt = if (o.isNull("reminderAt")) null else o.getLong("reminderAt"),
                reminderEnabled = o.optBoolean("reminderEnabled", false),
                isStarred = o.optBoolean("isStarred", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
            dao.insertIssue(entity)
            if (entity.reminderEnabled && (entity.reminderAt ?: 0L) > System.currentTimeMillis()) {
                scheduler.scheduleIssueReminder(entity)
            }
        }
        for (i in 0 until refs.length()) {
            val o = refs.getJSONObject(i)
            dao.insertIssueLabel(IssueLabelCrossRef(o.getLong("issueId"), o.getLong("labelId")))
        }
        for (i in 0 until subTasks.length()) {
            val o = subTasks.getJSONObject(i)
            dao.insertSubTask(
                SubTaskEntity(
                    id = o.getLong("id"),
                    issueId = o.getLong("issueId"),
                    title = o.getString("title"),
                    isCompleted = o.optBoolean("isCompleted", false),
                    sortOrder = o.optInt("sortOrder", 0)
                )
            )
        }
        for (i in 0 until activities.length()) {
            val o = activities.getJSONObject(i)
            dao.insertActivity(
                ActivityEntity(
                    id = o.getLong("id"),
                    issueId = o.getLong("issueId"),
                    type = runCatching { ActivityType.valueOf(o.getString("type")) }.getOrDefault(ActivityType.COMMENT),
                    message = o.getString("message"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        for (i in 0 until notifications.length()) {
            val o = notifications.getJSONObject(i)
            dao.insertNotification(
                NotificationEntity(
                    id = o.getLong("id"),
                    issueId = if (o.isNull("issueId")) null else o.getLong("issueId"),
                    issueKey = if (o.isNull("issueKey")) null else o.getString("issueKey"),
                    title = o.getString("title"),
                    body = o.getString("body"),
                    type = runCatching { NotificationType.valueOf(o.getString("type")) }.getOrDefault(NotificationType.REMINDER),
                    isRead = o.optBoolean("isRead", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        issues.length()
    }
}
