package com.voidfullstack.strata.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voidfullstack.strata.data.local.CycleEntity
import com.voidfullstack.strata.data.local.IssuePriority
import com.voidfullstack.strata.data.local.IssueState
import com.voidfullstack.strata.data.local.IssueWithDetails
import com.voidfullstack.strata.data.local.LabelEntity
import com.voidfullstack.strata.data.local.ProjectEntity
import com.voidfullstack.strata.ui.theme.AccentPalette
import com.voidfullstack.strata.ui.theme.JetBrainsMono
import java.util.Locale
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateIssueSheet(
    projects: List<ProjectEntity>,
    initialProjectId: Long?,
    initialState: IssueState,
    cycles: List<CycleEntity>,
    labels: List<LabelEntity>,
    onDismiss: () -> Unit,
    onCreate: (
        projectId: Long,
        title: String,
        description: String,
        state: IssueState,
        priority: IssuePriority,
        cycleId: Long?,
        dueDate: Long?,
        reminderAt: Long?,
        labelIds: List<Long>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedProjectId by remember {
        mutableLongStateOf(initialProjectId ?: projects.firstOrNull()?.id ?: -1L)
    }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var state by remember { mutableStateOf(initialState) }
    var priority by remember { mutableStateOf(IssuePriority.MEDIUM) }
    var selectedCycleId by remember { mutableStateOf<Long?>(null) }
    var dueDate by remember { mutableStateOf<Long?>(null) }
    var enableReminder by remember { mutableStateOf(false) }
    var reminderOffsetHours by remember { mutableLongStateOf(2L) }
    val selectedLabelIds = remember { mutableStateListOf<Long>() }
    var showDatePicker by remember { mutableStateOf(false) }

    val projectCycles = remember(cycles, selectedProjectId) {
        cycles.filter { it.projectId == selectedProjectId && !it.isCompleted }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "New Issue",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OfflineVaultBadge()
            }

            if (projects.size > 1) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    projects.forEach { proj ->
                        FilterChip(
                            selected = selectedProjectId == proj.id,
                            onClick = {
                                selectedProjectId = proj.id
                                selectedCycleId = null
                            },
                            label = { Text("${proj.key} · ${proj.name}") }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Issue title") },
                placeholder = { Text("e.g. Refine offline board filters") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_issue_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / notes") },
                placeholder = { Text("Acceptance criteria, links, or details...") },
                minLines = 3,
                maxLines = 5,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )

            // State Selection
            Text("State", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IssueState.entries.forEach { s ->
                    FilterChip(
                        selected = state == s,
                        onClick = { state = s },
                        label = { Text(s.displayName) },
                        leadingIcon = {
                            Icon(s.icon(), contentDescription = null, modifier = Modifier.size(15.dp), tint = s.accentColor())
                        }
                    )
                }
            }

            // Priority Selection
            Text("Priority", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IssuePriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.displayName) },
                        leadingIcon = {
                            Icon(p.icon(), contentDescription = null, modifier = Modifier.size(15.dp), tint = p.accentColor())
                        }
                    )
                }
            }

            // Cycle Selection
            if (projectCycles.isNotEmpty()) {
                Text("Cycle", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCycleId == null,
                        onClick = { selectedCycleId = null },
                        label = { Text("No Cycle") }
                    )
                    projectCycles.forEach { c ->
                        FilterChip(
                            selected = selectedCycleId == c.id,
                            onClick = { selectedCycleId = c.id },
                            label = { Text(c.name) }
                        )
                    }
                }
            }

            // Labels
            if (labels.isNotEmpty()) {
                Text("Labels", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    labels.forEach { lbl ->
                        val active = lbl.id in selectedLabelIds
                        val color = parseHexColor(lbl.colorHex)
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active) selectedLabelIds.remove(lbl.id) else selectedLabelIds.add(lbl.id)
                            },
                            label = { Text(lbl.name) },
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

            // Due Date & Local Reminder
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Event, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(dueDate?.let { "Due ${formatShortDate(it)}" } ?: "Set due date")
                }
                if (dueDate != null) {
                    TextButton(onClick = { dueDate = null }) { Text("Clear") }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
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
                                Text("Local Push Reminder", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Offline notification scheduled on device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = enableReminder,
                            onCheckedChange = { enableReminder = it },
                            modifier = Modifier.testTag("create_issue_reminder_switch")
                        )
                    }
                    if (enableReminder) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1L to "In 1h", 3L to "In 3h", 24L to "Tomorrow").forEach { (hrs, lbl) ->
                                FilterChip(
                                    selected = reminderOffsetHours == hrs,
                                    onClick = { reminderOffsetHours = hrs },
                                    label = { Text(lbl) }
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val reminderTime = if (enableReminder) {
                        System.currentTimeMillis() + TimeUnit.HOURS.toMillis(reminderOffsetHours)
                    } else null
                    onCreate(
                        selectedProjectId,
                        title,
                        description,
                        state,
                        priority,
                        selectedCycleId,
                        dueDate,
                        reminderTime,
                        selectedLabelIds.toList()
                    )
                },
                enabled = title.isNotBlank() && selectedProjectId > 0L,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("create_issue_submit_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Create Issue")
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDate ?: (System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1))
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dueDate = datePickerState.selectedDateMillis
                        showDatePicker = false
                    }
                ) { Text("Set") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun CreateProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, key: String, description: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(AccentPalette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Local Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (key.isBlank()) {
                            key = it.trim().uppercase(Locale.US).filter { ch -> ch.isLetter() }.take(3)
                        }
                    },
                    label = { Text("Project name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_project_name_input")
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it.uppercase(Locale.US).filter { ch -> ch.isLetterOrDigit() }.take(5) },
                    label = { Text("Key prefix (e.g. APP)") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AccentPalette.take(6).forEach { hex ->
                        val color = parseHexColor(hex)
                        val selected = selectedHex == hex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, key.ifBlank { "PRJ" }, description, selectedHex) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("create_project_confirm_button")
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCycleDialog(
    projects: List<ProjectEntity>,
    initialProjectId: Long?,
    onDismiss: () -> Unit,
    onCreate: (projectId: Long, name: String, description: String, startDate: Long, endDate: Long) -> Unit
) {
    var selectedProjectId by remember { mutableLongStateOf(initialProjectId ?: projects.firstOrNull()?.id ?: -1L) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var durationDays by remember { mutableLongStateOf(14L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Cycle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (projects.size > 1) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        projects.forEach { proj ->
                            FilterChip(
                                selected = selectedProjectId == proj.id,
                                onClick = { selectedProjectId = proj.id },
                                label = { Text(proj.key) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Cycle name") },
                    placeholder = { Text("e.g. Sprint 3 · Beta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Goal") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(7L to "1 wk", 14L to "2 wks", 28L to "4 wks").forEach { (days, lbl) ->
                        FilterChip(
                            selected = durationDays == days,
                            onClick = { durationDays = days },
                            label = { Text(lbl) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val start = System.currentTimeMillis()
                    val end = start + TimeUnit.DAYS.toMillis(durationDays)
                    onCreate(selectedProjectId, name, description, start, end)
                },
                enabled = name.isNotBlank() && selectedProjectId > 0L
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickStateMoveSheet(
    item: IssueWithDetails,
    onDismiss: () -> Unit,
    onSelectState: (IssueState) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Move ${item.issue.issueKey}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.issue.title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            IssueState.entries.forEach { state ->
                val isCurrent = item.issue.state == state
                val color = state.accentColor()
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable {
                            onSelectState(state)
                            onDismiss()
                        },
                    color = if (isCurrent) color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        1.dp,
                        if (isCurrent) color else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(state.icon(), contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                            Text(
                                text = state.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isCurrent) color else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (isCurrent) {
                            Icon(Icons.Outlined.Check, contentDescription = "Current state", tint = color)
                        }
                    }
                }
            }
        }
    }
}
