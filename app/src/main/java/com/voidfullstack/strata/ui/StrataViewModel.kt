package com.voidfullstack.strata.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.voidfullstack.strata.AppContainer
import com.voidfullstack.strata.data.local.ActivityEntity
import com.voidfullstack.strata.data.local.CycleEntity
import com.voidfullstack.strata.data.local.IssuePriority
import com.voidfullstack.strata.data.local.IssueState
import com.voidfullstack.strata.data.local.IssueWithDetails
import com.voidfullstack.strata.data.local.LabelEntity
import com.voidfullstack.strata.data.local.NotificationEntity
import com.voidfullstack.strata.data.local.ProjectEntity
import com.voidfullstack.strata.data.local.SubTaskEntity
import com.voidfullstack.strata.data.preferences.BoardViewMode
import com.voidfullstack.strata.data.preferences.ThemeMode
import com.voidfullstack.strata.data.preferences.UserSettings
import com.voidfullstack.strata.notifications.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BoardFilterState(
    val searchQuery: String = "",
    val selectedState: IssueState? = null,
    val selectedPriority: IssuePriority? = null,
    val selectedLabelId: Long? = null,
    val starredOnly: Boolean = false
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() ||
            selectedState != null ||
            selectedPriority != null ||
            selectedLabelId != null ||
            starredOnly
}

class StrataViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {
    private val repository = container.repository
    private val prefs = container.preferencesRepository
    private val scheduler = container.reminderScheduler
    private val backupManager = container.backupManager

    val settings: StateFlow<UserSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    val projects: StateFlow<List<ProjectEntity>> = repository.activeProjects.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cycles: StateFlow<List<CycleEntity>> = repository.allCycles.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val labels: StateFlow<List<LabelEntity>> = repository.allLabels.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allIssues: StateFlow<List<IssueWithDetails>> = repository.allIssues.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val notifications: StateFlow<List<NotificationEntity>> = repository.allNotifications.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val unreadCount: StateFlow<Int> = repository.unreadNotificationCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val activeProject: StateFlow<ProjectEntity?> = combine(projects, settings) { list, s ->
        list.firstOrNull { it.id == s.selectedProjectId } ?: list.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _boardFilter = MutableStateFlow(BoardFilterState())
    val boardFilter: StateFlow<BoardFilterState> = _boardFilter.asStateFlow()

    val filteredProjectIssues: StateFlow<List<IssueWithDetails>> =
        combine(allIssues, activeProject, _boardFilter) { issues, project, filter ->
            val projectIssues = if (project != null) {
                issues.filter { it.issue.projectId == project.id }
            } else {
                issues
            }
            projectIssues.filter { item ->
                val matchesQuery = filter.searchQuery.isBlank() ||
                    item.issue.title.contains(filter.searchQuery, ignoreCase = true) ||
                    item.issue.issueKey.contains(filter.searchQuery, ignoreCase = true) ||
                    item.issue.description.contains(filter.searchQuery, ignoreCase = true)
                val matchesState = filter.selectedState == null || item.issue.state == filter.selectedState
                val matchesPriority = filter.selectedPriority == null || item.issue.priority == filter.selectedPriority
                val matchesLabel = filter.selectedLabelId == null ||
                    item.labels.any { it.id == filter.selectedLabelId }
                val matchesStar = !filter.starredOnly || item.issue.isStarred
                matchesQuery && matchesState && matchesPriority && matchesLabel && matchesStar
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun observeIssue(issueId: Long) = repository.observeIssueWithDetails(issueId)
    fun observeActivities(issueId: Long) = repository.observeActivitiesForIssue(issueId)

    // Filter Controls
    fun updateSearchQuery(query: String) {
        _boardFilter.value = _boardFilter.value.copy(searchQuery = query)
    }

    fun toggleStateFilter(state: IssueState?) {
        val current = _boardFilter.value.selectedState
        _boardFilter.value = _boardFilter.value.copy(selectedState = if (current == state) null else state)
    }

    fun togglePriorityFilter(priority: IssuePriority?) {
        val current = _boardFilter.value.selectedPriority
        _boardFilter.value = _boardFilter.value.copy(selectedPriority = if (current == priority) null else priority)
    }

    fun toggleLabelFilter(labelId: Long?) {
        val current = _boardFilter.value.selectedLabelId
        _boardFilter.value = _boardFilter.value.copy(selectedLabelId = if (current == labelId) null else labelId)
    }

    fun toggleStarredFilter() {
        _boardFilter.value = _boardFilter.value.copy(starredOnly = !_boardFilter.value.starredOnly)
    }

    fun clearFilters() {
        _boardFilter.value = BoardFilterState()
    }

    // Preferences
    fun selectProject(projectId: Long) {
        viewModelScope.launch { prefs.setSelectedProjectId(projectId) }
    }

    fun setBoardViewMode(mode: BoardViewMode) {
        viewModelScope.launch { prefs.setBoardViewMode(mode) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setDailyDigest(enabled: Boolean, hour: Int = 9, minute: Int = 0) {
        viewModelScope.launch {
            prefs.setDailyDigest(enabled, hour, minute)
            scheduler.scheduleDailyDigest(enabled, hour, minute)
            emitMessage(if (enabled) "Daily digest scheduled for ${"%02d:%02d".format(hour, minute)}" else "Daily digest paused")
        }
    }

    // Projects
    fun createProject(name: String, key: String, description: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.createProject(name, key, description, colorHex)
            prefs.setSelectedProjectId(id)
            emitMessage("Created project \"$name\"")
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            repository.deleteProject(project)
            emitMessage("Deleted ${project.name}")
        }
    }

    // Cycles
    fun createCycle(projectId: Long, name: String, description: String, startDate: Long, endDate: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCycle(projectId, name, description, startDate, endDate)
            emitMessage("Created cycle \"$name\"")
        }
    }

    fun toggleCycleCompleted(cycle: CycleEntity) {
        viewModelScope.launch {
            repository.toggleCycleCompleted(cycle)
            emitMessage(if (!cycle.isCompleted) "Marked cycle complete" else "Reopened cycle")
        }
    }

    fun deleteCycle(cycle: CycleEntity) {
        viewModelScope.launch {
            repository.deleteCycle(cycle)
            emitMessage("Removed cycle")
        }
    }

    // Labels
    fun createLabel(name: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createLabel(name, colorHex)
            emitMessage("Added label \"$name\"")
        }
    }

    // Issues
    fun createIssue(
        projectId: Long,
        title: String,
        description: String,
        state: IssueState,
        priority: IssuePriority,
        cycleId: Long?,
        dueDate: Long?,
        reminderAt: Long?,
        labelIds: List<Long>,
        onCreated: (Long) -> Unit = {}
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val id = repository.createIssue(
                projectId = projectId,
                title = title,
                description = description,
                state = state,
                priority = priority,
                cycleId = cycleId,
                dueDate = dueDate,
                reminderAt = reminderAt,
                labelIds = labelIds
            )
            if (id > 0L) {
                emitMessage(if (reminderAt != null && reminderAt > System.currentTimeMillis()) "Issue saved with local reminder" else "Issue created locally")
                onCreated(id)
            }
        }
    }

    fun updateIssueDetails(issueId: Long, title: String, description: String) {
        viewModelScope.launch {
            repository.updateIssueDetails(issueId, title, description)
            emitMessage("Changes saved")
        }
    }

    fun updateIssueState(issueId: Long, state: IssueState) {
        viewModelScope.launch { repository.updateIssueState(issueId, state) }
    }

    fun updateIssuePriority(issueId: Long, priority: IssuePriority) {
        viewModelScope.launch { repository.updateIssuePriority(issueId, priority) }
    }

    fun updateIssueCycle(issueId: Long, cycleId: Long?, cycleName: String?) {
        viewModelScope.launch { repository.updateIssueCycle(issueId, cycleId, cycleName) }
    }

    fun updateIssueDueDate(issueId: Long, dueDate: Long?) {
        viewModelScope.launch { repository.updateIssueDueDate(issueId, dueDate) }
    }

    fun updateIssueReminder(issueId: Long, reminderAt: Long?, enabled: Boolean) {
        viewModelScope.launch {
            repository.updateIssueReminder(issueId, reminderAt, enabled)
            emitMessage(if (enabled && reminderAt != null) "Reminder scheduled locally" else "Reminder cleared")
        }
    }

    fun toggleStarred(issueId: Long) {
        viewModelScope.launch { repository.toggleStarred(issueId) }
    }

    fun toggleLabelOnIssue(issueId: Long, labelId: Long, attached: Boolean) {
        viewModelScope.launch { repository.toggleLabelOnIssue(issueId, labelId, attached) }
    }

    fun deleteIssue(issueId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteIssue(issueId)
            emitMessage("Issue deleted")
            onDeleted()
        }
    }

    fun addSubTask(issueId: Long, title: String, currentCount: Int) {
        viewModelScope.launch { repository.addSubTask(issueId, title, currentCount) }
    }

    fun toggleSubTask(subTask: SubTaskEntity) {
        viewModelScope.launch { repository.toggleSubTask(subTask) }
    }

    fun deleteSubTask(subTaskId: Long) {
        viewModelScope.launch { repository.deleteSubTask(subTaskId) }
    }

    fun addComment(issueId: Long, message: String) {
        viewModelScope.launch { repository.addComment(issueId, message) }
    }

    // Notifications
    fun markNotificationRead(id: Long) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
            emitMessage("All notifications marked read")
        }
    }

    fun deleteNotification(id: Long) {
        viewModelScope.launch { repository.deleteNotification(id) }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repository.clearAllNotifications()
            emitMessage("Inbox cleared")
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val logged = repository.recordTestNotification()
            val posted = NotificationHelper.showDigestNotification(ctx, logged.title, logged.body)
            emitMessage(
                if (posted) "Test push notification sent!" else "Logged to Inbox (enable notifications to show banner)"
            )
        }
    }

    // Offline JSON Export & Import (Zero-Permission SAF)
    fun exportWorkspace(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = backupManager.exportToJson()
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file")
                }
            }
            if (result.isSuccess) {
                emitMessage("Offline JSON backup exported")
            } else {
                emitMessage("Export failed: ${result.exceptionOrNull()?.localizedMessage ?: "error"}")
            }
        }
    }

    fun importWorkspace(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val content = getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        it.readText()
                    } ?: error("Unable to read selected file")
                    backupManager.importFromJson(content).getOrThrow()
                }
            }
            if (result.isSuccess) {
                emitMessage("Restored ${result.getOrDefault(0)} issues from backup")
            } else {
                emitMessage("Import failed: ${result.exceptionOrNull()?.localizedMessage ?: "invalid JSON"}")
            }
        }
    }

    private suspend fun emitMessage(text: String) {
        _messages.emit(text)
    }

    companion object {
        fun factory(application: Application, container: AppContainer): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StrataViewModel(application, container) as T
                }
            }
        }
    }
}
