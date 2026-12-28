package com.voidfullstack.strata.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.voidfullstack.strata.R
import com.voidfullstack.strata.data.local.ActivityEntity
import com.voidfullstack.strata.data.local.ActivityType
import com.voidfullstack.strata.data.local.CycleEntity
import com.voidfullstack.strata.data.local.IssuePriority
import com.voidfullstack.strata.data.local.IssueState
import com.voidfullstack.strata.data.local.IssueWithDetails
import com.voidfullstack.strata.data.local.LabelEntity
import com.voidfullstack.strata.data.local.SubTaskEntity
import com.voidfullstack.strata.ui.components.accentColor
import com.voidfullstack.strata.ui.components.formatDateTime
import com.voidfullstack.strata.ui.components.formatRelativeTime
import com.voidfullstack.strata.ui.components.formatShortDate
import com.voidfullstack.strata.ui.components.icon
import com.voidfullstack.strata.ui.components.parseHexColor
import com.voidfullstack.strata.ui.theme.JetBrainsMono
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IssueDetailScreen(
    item: IssueWithDetails?,
    activities: List<ActivityEntity>,
    cycles: List<CycleEntity>,
    allLabels: List<LabelEntity>,
    onBack: () -> Unit,
    onSaveDetails: (title: String, description: String) -> Unit,
    onUpdateState: (IssueState) -> Unit,
    onUpdatePriority: (IssuePriority) -> Unit,
    onUpdateCycle: (Long?, String?) -> Unit,
    onUpdateDueDate: (Long?) -> Unit,
    onUpdateReminder: (Long?, Boolean) -> Unit,
    onToggleStar: () -> Unit,
    onToggleLabel: (Long, Boolean) -> Unit,
    onAddSubTask: (String, Int) -> Unit,
    onToggleSubTask: (SubTaskEntity) -> Unit,
    onDeleteSubTask: (Long) -> Unit,
    onAddComment: (String) -> Unit,
    onDeleteIssue: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    if (item == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Issue") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    }
                )
            }
        ) { inner ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
                contentAlignment = Alignment.Center
            ) {
                Text("Issue not found", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    val issue = item.issue
    var titleText by remember(issue.id) { mutableStateOf(issue.title) }
    var descText by remember(issue.id) { mutableStateOf(issue.description) }
    var newSubTaskText by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(issue.title, issue.description) {
        if (titleText != issue.title && titleText.isBlank()) titleText = issue.title
    }

    val isDirty = titleText != issue.title || descText != issue.description
    val projectCycles = remember(cycles, issue.projectId) {
        cycles.filter { it.projectId == issue.projectId }
    }
    val completedSubTasks = item.subTasks.count { it.isCompleted }
    val subTaskProgress = if (item.subTasks.isEmpty()) 0f else completedSubTasks.toFloat() / item.subTasks.size.toFloat()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Text(
                        text = issue.issueKey,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = onToggleStar) {
                        Icon(
                            imageVector = if (issue.isStarred) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Toggle star",
                            tint = if (issue.isStarred) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val summary = buildString {
                                append("${issue.issueKey}: ${issue.title}\n")
                                append("State: ${issue.state.displayName} · Priority: ${issue.priority.displayName}\n")
                                if (issue.dueDate != null) append("Due: ${formatShortDate(issue.dueDate)}\n")
                                if (issue.description.isNotBlank()) append("\n${issue.description}")
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share issue summary"))
                        }
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.action_share))
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editable Title & Description Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = titleText,
                            onValueChange = { titleText = it },
                            label = { Text("Title") },
                            textStyle = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_title_input")
                        )
                        OutlinedTextField(
                            value = descText,
                            onValueChange = { descText = it },
                            label = { Text("Description & notes") },
                            minLines = 3,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (isDirty) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = {
                                    titleText = issue.title
                                    descText = issue.description
                                }) {
                                    Text("Revert")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { onSaveDetails(titleText, descText) },
                                    modifier = Modifier.testTag("detail_save_button")
                                ) {
                                    Text(stringResource(R.string.action_save))
                                }
                            }
                        }
                    }
                }
            }

            // Properties Card (State, Priority, Cycle, Due Date, Reminder, Labels)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("State", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IssueState.entries.forEach { state ->
                                FilterChip(
                                    selected = issue.state == state,
                                    onClick = { onUpdateState(state) },
                                    label = { Text(state.displayName) },
                                    leadingIcon = {
                                        Icon(state.icon(), contentDescription = null, modifier = Modifier.size(15.dp), tint = state.accentColor())
                                    },
                                    modifier = Modifier.testTag("detail_state_${state.name}")
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text("Priority", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IssuePriority.entries.forEach { prio ->
                                FilterChip(
                                    selected = issue.priority == prio,
                                    onClick = { onUpdatePriority(prio) },
                                    label = { Text(prio.displayName) },
                                    leadingIcon = {
                                        Icon(prio.icon(), contentDescription = null, modifier = Modifier.size(15.dp), tint = prio.accentColor())
                                    }
                                )
                            }
                        }

                        if (projectCycles.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Cycle", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = issue.cycleId == null,
                                    onClick = { onUpdateCycle(null, null) },
                                    label = { Text("None") }
                                )
                                projectCycles.forEach { c ->
                                    FilterChip(
                                        selected = issue.cycleId == c.id,
                                        onClick = { onUpdateCycle(c.id, c.name) },
                                        label = { Text(c.name) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Due Date
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showDatePicker = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(issue.dueDate?.let { "Due ${formatShortDate(it)}" } ?: "Set due date")
                            }
                            if (issue.dueDate != null) {
                                IconButton(onClick = { onUpdateDueDate(null) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear due date")
                                }
                            }
                        }

                        // Local Push Reminder Controls
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Outlined.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Local Notification", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (issue.reminderEnabled && issue.reminderAt != null) {
                                                formatDateTime(issue.reminderAt)
                                            } else {
                                                "Off · schedule offline reminder"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = issue.reminderEnabled,
                                    onCheckedChange = { enabled ->
                                        if (enabled) {
                                            val defaultTime = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(2)
                                            onUpdateReminder(defaultTime, true)
                                        } else {
                                            onUpdateReminder(null, false)
                                        }
                                    }
                                )
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    1L to "+1 hour",
                                    4L to "+4 hours",
                                    24L to "Tomorrow"
                                ).forEach { (hrs, lbl) ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            onUpdateReminder(
                                                System.currentTimeMillis() + TimeUnit.HOURS.toMillis(hrs),
                                                true
                                            )
                                        },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }

                        if (allLabels.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Labels", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allLabels.forEach { label ->
                                    val attached = item.labels.any { it.id == label.id }
                                    val color = parseHexColor(label.colorHex)
                                    FilterChip(
                                        selected = attached,
                                        onClick = { onToggleLabel(label.id, attached) },
                                        label = { Text(label.name) },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .background(color, CircleShape)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sub-tasks Checklist Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sub-tasks", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            if (item.subTasks.isNotEmpty()) {
                                Text(
                                    text = "$completedSubTasks/${item.subTasks.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (item.subTasks.isNotEmpty()) {
                            LinearProgressIndicator(
                                progress = { subTaskProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                strokeCap = StrokeCap.Round
                            )
                        }

                        item.subTasks.sortedBy { it.sortOrder }.forEach { sub ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = sub.isCompleted,
                                    onCheckedChange = { onToggleSubTask(sub) }
                                )
                                Text(
                                    text = sub.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (sub.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteSubTask(sub.id) }) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Remove sub-task",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newSubTaskText,
                                onValueChange = { newSubTaskText = it },
                                placeholder = { Text("Add checklist step...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    if (newSubTaskText.isNotBlank()) {
                                        onAddSubTask(newSubTaskText, item.subTasks.size)
                                        newSubTaskText = ""
                                    }
                                },
                                enabled = newSubTaskText.isNotBlank()
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add sub-task")
                            }
                        }
                    }
                }
            }

            // Activity & Notes Log
            item {
                Text(
                    text = "Activity & Local Notes",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Leave a local note or update...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_comment_input")
                    )
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                onAddComment(commentText)
                                commentText = ""
                            }
                        },
                        enabled = commentText.isNotBlank()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Post note",
                            tint = if (commentText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(activities, key = { it.id }) { act ->
                val isComment = act.type == ActivityType.COMMENT
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (isComment) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shape = MaterialTheme.shapes.medium,
                    border = if (isComment) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = if (isComment) 12.dp else 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = act.message,
                            style = if (isComment) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                            color = if (isComment) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatRelativeTime(act.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = issue.dueDate ?: (System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1))
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateDueDate(state.selectedDateMillis)
                    showDatePicker = false
                }) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${issue.issueKey}?") },
            text = { Text("This removes the issue, its checklist, and scheduled reminder from your local vault.") },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDeleteIssue()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
