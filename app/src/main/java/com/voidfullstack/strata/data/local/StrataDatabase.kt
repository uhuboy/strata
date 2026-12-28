package com.voidfullstack.strata.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ProjectEntity::class,
        CycleEntity::class,
        LabelEntity::class,
        IssueEntity::class,
        IssueLabelCrossRef::class,
        SubTaskEntity::class,
        ActivityEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(StrataConverters::class)
abstract class StrataDatabase : RoomDatabase() {
    abstract fun strataDao(): StrataDao

    companion object {
        @Volatile
        private var INSTANCE: StrataDatabase? = null

        fun getInstance(context: Context): StrataDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StrataDatabase::class.java,
                    "strata_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
