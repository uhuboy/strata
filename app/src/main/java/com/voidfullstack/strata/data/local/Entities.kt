package com.voidfullstack.strata.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class IssueState(val displayName: String, val sortOrder: Int) {
    BACKLOG("Backlog", 0),
    TODO("Todo", 1),
    IN_PROGRESS("In Progress", 2),
    DONE("Done", 3),
    CANCELLED("Cancelled", 4)
}

enum class IssuePriority(val displayName: String, val sortOrder: Int) {
    URGENT("Urgent", 0),
    HIGH("High", 1),
    MEDIUM("Medium", 2),
    LOW("Low", 3),
    NONE("None", 4)
}

enum class ActivityType {
    CREATED,
    STATE_CHANGED,
    PRIORITY_CHANGED,
    CYCLE_CHANGED,
    DUE_DATE_CHANGED,
    COMMENT
}

enum class NotificationType {
    REMINDER,
    DIGEST,
    STATUS_UPDATE
}

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val key: String,
    val name: String,
    val description: String = "",
    val colorHex: String = "#335CFF",
    val iconName: String = "layers",
    val nextIssueNumber: Int = 1,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "cycles",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class CycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val name: String,
    val description: String = "",
    val startDate: Long,
    val endDate: Long,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "labels")
data class LabelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String = "#335CFF"
)

@Entity(
    tableName = "issues",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycleId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("projectId"), Index("cycleId"), Index("state"), Index("dueDate")]
)
data class IssueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val sequenceNumber: Int,
    val issueKey: String,
    val title: String,
    val description: String = "",
    val state: IssueState = IssueState.TODO,
    val priority: IssuePriority = IssuePriority.MEDIUM,
    val cycleId: Long? = null,
    val dueDate: Long? = null,
    val reminderAt: Long? = null,
    val reminderEnabled: Boolean = false,
    val isStarred: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "issue_labels",
    primaryKeys = ["issueId", "labelId"],
    foreignKeys = [
        ForeignKey(
            entity = IssueEntity::class,
            parentColumns = ["id"],
            childColumns = ["issueId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = LabelEntity::class,
            parentColumns = ["id"],
            childColumns = ["labelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("labelId")]
)
data class IssueLabelCrossRef(
    val issueId: Long,
    val labelId: Long
)

@Entity(
    tableName = "sub_tasks",
    foreignKeys = [
        ForeignKey(
            entity = IssueEntity::class,
            parentColumns = ["id"],
            childColumns = ["issueId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("issueId")]
)
data class SubTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val issueId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "activities",
    foreignKeys = [
        ForeignKey(
            entity = IssueEntity::class,
            parentColumns = ["id"],
            childColumns = ["issueId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("issueId")]
)
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val issueId: Long,
    val type: ActivityType,
    val message: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    indices = [Index("isRead"), Index("createdAt")]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val issueId: Long? = null,
    val issueKey: String? = null,
    val title: String,
    val body: String,
    val type: NotificationType = NotificationType.REMINDER,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class IssueWithDetails(
    @Embedded val issue: IssueEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = IssueLabelCrossRef::class,
            parentColumn = "issueId",
            entityColumn = "labelId"
        )
    )
    val labels: List<LabelEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "issueId"
    )
    val subTasks: List<SubTaskEntity> = emptyList()
)
