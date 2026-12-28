package com.voidfullstack.strata

import android.app.Application
import com.voidfullstack.strata.data.backup.BackupManager
import com.voidfullstack.strata.data.local.StrataDatabase
import com.voidfullstack.strata.data.preferences.UserPreferencesRepository
import com.voidfullstack.strata.data.repository.StrataRepository
import com.voidfullstack.strata.notifications.NotificationHelper
import com.voidfullstack.strata.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: StrataDatabase = StrataDatabase.getInstance(application)
    val reminderScheduler: ReminderScheduler = ReminderScheduler(application)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(application)
    val repository: StrataRepository = StrataRepository(database.strataDao(), reminderScheduler)
    val backupManager: BackupManager = BackupManager(database.strataDao(), reminderScheduler)
}

class StrataApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        container = AppContainer(this)
        appScope.launch {
            container.repository.seedIfEmpty()
        }
    }
}
