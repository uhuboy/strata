package com.voidfullstack.strata.data.local

import androidx.room.TypeConverter

class StrataConverters {
    @TypeConverter
    fun fromIssueState(value: IssueState): String = value.name

    @TypeConverter
    fun toIssueState(value: String): IssueState =
        runCatching { IssueState.valueOf(value) }.getOrDefault(IssueState.TODO)

    @TypeConverter
    fun fromIssuePriority(value: IssuePriority): String = value.name

    @TypeConverter
    fun toIssuePriority(value: String): IssuePriority =
        runCatching { IssuePriority.valueOf(value) }.getOrDefault(IssuePriority.NONE)

    @TypeConverter
    fun fromActivityType(value: ActivityType): String = value.name

    @TypeConverter
    fun toActivityType(value: String): ActivityType =
        runCatching { ActivityType.valueOf(value) }.getOrDefault(ActivityType.COMMENT)

    @TypeConverter
    fun fromNotificationType(value: NotificationType): String = value.name

    @TypeConverter
    fun toNotificationType(value: String): NotificationType =
        runCatching { NotificationType.valueOf(value) }.getOrDefault(NotificationType.REMINDER)
}
