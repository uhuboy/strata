package com.voidfullstack.strata

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.ViewKanban
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.voidfullstack.strata.data.local.IssueState
import com.voidfullstack.strata.data.local.IssueWithDetails
import com.voidfullstack.strata.data.preferences.ThemeMode
import com.voidfullstack.strata.notifications.NotificationHelper
import com.voidfullstack.strata.ui.StrataViewModel
import com.voidfullstack.strata.ui.components.CreateCycleDialog
import com.voidfullstack.strata.ui.components.CreateIssueSheet
import com.voidfullstack.strata.ui.components.CreateProjectDialog
import com.voidfullstack.strata.ui.components.QuickStateMoveSheet
import com.voidfullstack.strata.ui.screens.BoardScreen
import com.voidfullstack.strata.ui.screens.CyclesScreen
import com.voidfullstack.strata.ui.screens.InboxScreen
import com.voidfullstack.strata.ui.screens.IssueDetailScreen
import com.voidfullstack.strata.ui.screens.ProjectsScreen
import com.voidfullstack.strata.ui.screens.SettingsSheet
import com.voidfullstack.strata.ui.theme.StrataTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class StrataTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    PROJECTS("projects", R.string.nav_projects, Icons.Filled.Folder, Icons.Outlined.Folder),
    BOARD("board", R.string.nav_board, Icons.Filled.ViewKanban, Icons.Outlined.ViewKanban),
    CYCLES("cycles", R.string.nav_cycles, Icons.Filled.Autorenew, Icons.Outlined.Autorenew),
    INBOX("inbox", R.string.nav_inbox, Icons.Filled.Inbox, Icons.Outlined.Inbox)
}

class MainActivity : ComponentActivity() {
    private val deepLinkIssueId = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readDeepLink(intent)

        val app = application as StrataApplication
        val viewModel = ViewModelProvider(
            this,
            StrataViewModel.factory(app, app.container)
        )[StrataViewModel::class.java]

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            StrataTheme(darkTheme = darkTheme) {
                StrataApp(
                    viewModel = viewModel,
                    pendingDeepLinkIssueId = deepLinkIssueId.value,
                    onConsumeDeepLink = { deepLinkIssueId.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readDeepLink(intent)
    }

    private fun readDeepLink(intent: Intent?) {
        val id = intent?.getLongExtra(NotificationHelper.EXTRA_ISSUE_ID, -1L) ?: -1L
        if (id > 0L) {
            deepLinkIssueId.value = id
        }
    }
}

@Composable
private fun StrataApp(
    viewModel: StrataViewModel,
    pendingDeepLinkIssueId: Long?,
    onConsumeDeepLink: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val cycles by viewModel.cycles.collectAsStateWithLifecycle()
    val labels by viewModel.labels.collectAsStateWithLifecycle()
    val allIssues by viewModel.allIssues.collectAsStateWithLifecycle()
    val filteredProjectIssues by viewModel.filteredProjectIssues.collectAsStateWithLifecycle()
    val boardFilter by viewModel.boardFilter.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(StrataTab.PROJECTS) }
    var selectedIssueId by remember { mutableStateOf<Long?>(null) }

    var showCreateIssueSheet by remember { mutableStateOf(false) }
    var createIssueInitialState by remember { mutableStateOf(IssueState.TODO) }
    var showCreateProjectDialog by remember { mutableStateOf(false) }
    var showCreateCycleDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var quickMoveItem by remember { mutableStateOf<IssueWithDetails?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pendingDeepLinkIssueId) {
        if (pendingDeepLinkIssueId != null) {
            selectedIssueId = pendingDeepLinkIssueId
            onConsumeDeepLink()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Zero-permission SAF Backup Export & Import launchers
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportWorkspace(it) }
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importWorkspace(it) }
    }

    val openIssueId = selectedIssueId
    if (openIssueId != null) {
        val issueFlow = remember(openIssueId) { viewModel.observeIssue(openIssueId) }
        val activitiesFlow = remember(openIssueId) { viewModel.observeActivities(openIssueId) }
        val detailItem by issueFlow.collectAsStateWithLifecycle(initialValue = null)
        val activities by activitiesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

        IssueDetailScreen(
            item = detailItem,
            activities = activities,
            cycles = cycles,
            allLabels = labels,
            onBack = { selectedIssueId = null },
            onSaveDetails = { t, d -> viewModel.updateIssueDetails(openIssueId, t, d) },
            onUpdateState = { viewModel.updateIssueState(openIssueId, it) },
            onUpdatePriority = { viewModel.updateIssuePriority(openIssueId, it) },
            onUpdateCycle = { cid, cname -> viewModel.updateIssueCycle(openIssueId, cid, cname) },
            onUpdateDueDate = { viewModel.updateIssueDueDate(openIssueId, it) },
            onUpdateReminder = { at, en -> viewModel.updateIssueReminder(openIssueId, at, en) },
            onToggleStar = { viewModel.toggleStarred(openIssueId) },
            onToggleLabel = { lblId, attached -> viewModel.toggleLabelOnIssue(openIssueId, lblId, attached) },
            onAddSubTask = { title, order -> viewModel.addSubTask(openIssueId, title, order) },
            onToggleSubTask = { viewModel.toggleSubTask(it) },
            onDeleteSubTask = { viewModel.deleteSubTask(it) },
            onAddComment = { viewModel.addComment(openIssueId, it) },
            onDeleteIssue = {
                viewModel.deleteIssue(openIssueId) {
                    selectedIssueId = null
                }
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentTab != StrataTab.INBOX && projects.isNotEmpty()) {
                    FloatingActionButton(
                        onClick = {
                            createIssueInitialState = IssueState.TODO
                            showCreateIssueSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_new_issue")
                    ) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.action_new_issue)
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        StrataTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        unreadCount = unreadCount
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        StrataTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        unreadCount = unreadCount
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        StrataTab.PROJECTS -> {
                            ProjectsScreen(
                                projects = projects,
                                allIssues = allIssues,
                                activeProjectId = activeProject?.id,
                                onSelectProjectAndOpenBoard = { id ->
                                    viewModel.selectProject(id)
                                    currentTab = StrataTab.BOARD
                                },
                                onOpenIssue = { selectedIssueId = it },
                                onNewProject = { showCreateProjectDialog = true },
                                onOpenSettings = { showSettingsSheet = true }
                            )
                        }

                        StrataTab.BOARD -> {
                            BoardScreen(
                                projects = projects,
                                activeProject = activeProject,
                                issues = filteredProjectIssues,
                                labels = labels,
                                viewMode = settings.boardViewMode,
                                filter = boardFilter,
                                onSelectProject = viewModel::selectProject,
                                onChangeViewMode = viewModel::setBoardViewMode,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onTogglePriorityFilter = viewModel::togglePriorityFilter,
                                onToggleLabelFilter = viewModel::toggleLabelFilter,
                                onToggleStarredFilter = viewModel::toggleStarredFilter,
                                onClearFilters = viewModel::clearFilters,
                                onOpenIssue = { selectedIssueId = it },
                                onQuickMoveIssue = { quickMoveItem = it },
                                onToggleStarIssue = viewModel::toggleStarred,
                                onQuickCreateInState = { state ->
                                    createIssueInitialState = state
                                    showCreateIssueSheet = true
                                }
                            )
                        }

                        StrataTab.CYCLES -> {
                            CyclesScreen(
                                cycles = cycles,
                                projects = projects,
                                allIssues = allIssues,
                                onCreateCycle = { showCreateCycleDialog = true },
                                onToggleCycleCompleted = viewModel::toggleCycleCompleted,
                                onDeleteCycle = viewModel::deleteCycle,
                                onOpenIssue = { selectedIssueId = it },
                                onQuickMoveIssue = { quickMoveItem = it },
                                onToggleStarIssue = viewModel::toggleStarred
                            )
                        }

                        StrataTab.INBOX -> {
                            InboxScreen(
                                notifications = notifications,
                                allIssues = allIssues,
                                dailyDigestEnabled = settings.dailyDigestEnabled,
                                digestHour = settings.digestHour,
                                onToggleDigest = { enabled ->
                                    viewModel.setDailyDigest(enabled, settings.digestHour, settings.digestMinute)
                                },
                                onSendTestNotification = viewModel::sendTestNotification,
                                onMarkRead = viewModel::markNotificationRead,
                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                onDeleteNotification = viewModel::deleteNotification,
                                onOpenIssue = { selectedIssueId = it }
                            )
                        }
                    }
                }
            }
        }
    }

    // Modals & Sheets
    if (showCreateIssueSheet) {
        CreateIssueSheet(
            projects = projects,
            initialProjectId = activeProject?.id,
            initialState = createIssueInitialState,
            cycles = cycles,
            labels = labels,
            onDismiss = { showCreateIssueSheet = false },
            onCreate = { projectId, title, desc, state, prio, cycleId, dueDate, reminderAt, labelIds ->
                viewModel.createIssue(
                    projectId = projectId,
                    title = title,
                    description = desc,
                    state = state,
                    priority = prio,
                    cycleId = cycleId,
                    dueDate = dueDate,
                    reminderAt = reminderAt,
                    labelIds = labelIds
                )
                showCreateIssueSheet = false
            }
        )
    }

    if (showCreateProjectDialog) {
        CreateProjectDialog(
            onDismiss = { showCreateProjectDialog = false },
            onCreate = { name, key, desc, colorHex ->
                viewModel.createProject(name, key, desc, colorHex)
                showCreateProjectDialog = false
            }
        )
    }

    if (showCreateCycleDialog) {
        CreateCycleDialog(
            projects = projects,
            initialProjectId = activeProject?.id,
            onDismiss = { showCreateCycleDialog = false },
            onCreate = { projId, name, desc, start, end ->
                viewModel.createCycle(projId, name, desc, start, end)
                showCreateCycleDialog = false
            }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = settings,
            projectCount = projects.size,
            issueCount = allIssues.size,
            cycleCount = cycles.size,
            onDismiss = { showSettingsSheet = false },
            onThemeModeChange = viewModel::setThemeMode,
            onDigestChange = { enabled, hour -> viewModel.setDailyDigest(enabled, hour, 0) },
            onExportBackup = {
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                exportLauncher.launch("strata_backup_$stamp.json")
                showSettingsSheet = false
            },
            onImportBackup = {
                importLauncher.launch(arrayOf("application/json", "*/*"))
                showSettingsSheet = false
            }
        )
    }

    quickMoveItem?.let { item ->
        QuickStateMoveSheet(
            item = item,
            onDismiss = { quickMoveItem = null },
            onSelectState = { newState ->
                viewModel.updateIssueState(item.issue.id, newState)
            }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: StrataTab,
    selected: Boolean,
    unreadCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    val label = stringResource(tab.labelRes)
    if (tab == StrataTab.INBOX && unreadCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (unreadCount > 9) "9+" else unreadCount.toString())
                }
            }
        ) {
            Icon(icon, contentDescription = label)
        }
    } else {
        Icon(icon, contentDescription = label)
    }
}
