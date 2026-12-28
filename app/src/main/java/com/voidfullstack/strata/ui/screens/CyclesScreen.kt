package com.voidfullstack.strata.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.voidfullstack.strata.R
import com.voidfullstack.strata.data.local.CycleEntity
import com.voidfullstack.strata.data.local.IssueState
import com.voidfullstack.strata.data.local.IssueWithDetails
import com.voidfullstack.strata.data.local.ProjectEntity
import com.voidfullstack.strata.ui.components.EmptyStatePanel
import com.voidfullstack.strata.ui.components.IssueCard
import com.voidfullstack.strata.ui.components.formatShortDate
import com.voidfullstack.strata.ui.components.parseHexColor
import com.voidfullstack.strata.ui.theme.JetBrainsMono
import java.util.concurrent.TimeUnit

@Composable
fun CyclesScreen(
    cycles: List<CycleEntity>,
    projects: List<ProjectEntity>,
    allIssues: List<IssueWithDetails>,
    onCreateCycle: () -> Unit,
    onToggleCycleCompleted: (CycleEntity) -> Unit,
    onDeleteCycle: (CycleEntity) -> Unit,
    onOpenIssue: (Long) -> Unit,
    onQuickMoveIssue: (IssueWithDetails) -> Unit,
    onToggleStarIssue: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val now = System.currentTimeMillis()
    val projectMap = remember(projects) { projects.associateBy { it.id } }
    val dueAgendaIssues = remember(allIssues) {
        allIssues
            .filter {
                it.issue.dueDate != null &&
                    it.issue.state != IssueState.DONE &&
                    it.issue.state != IssueState.CANCELLED
            }
            .sortedBy { it.issue.dueDate }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.nav_cycles),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Time-boxed sprints & upcoming due dates",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onCreateCycle,
                    modifier = Modifier.testTag("new_cycle_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.action_new_cycle))
                }
            }
        }

        if (cycles.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.Autorenew,
                    title = "No cycles planned",
                    message = "Group issues into focused 1- or 2-week cycles to keep momentum offline."
                )
            }
        } else {
            items(cycles, key = { it.id }) { cycle ->
                var expanded by remember(cycle.id) { mutableStateOf(!cycle.isCompleted) }
                val cycleIssues = allIssues.filter { it.issue.cycleId == cycle.id }
                val total = cycleIssues.size
                val done = cycleIssues.count { it.issue.state == IssueState.DONE }
                val progress = if (total == 0) 0f else done.toFloat() / total.toFloat()
                val project = projectMap[cycle.projectId]
                val accent = project?.let { parseHexColor(it.colorHex) } ?: MaterialTheme.colorScheme.primary
                val daysLeft = TimeUnit.MILLISECONDS.toDays(cycle.endDate - now)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(accent.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = project?.key ?: "PRJ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                                Text(
                                    text = cycle.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onToggleCycleCompleted(cycle) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = if (cycle.isCompleted) "Reopen cycle" else "Complete cycle",
                                        tint = if (cycle.isCompleted) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteCycle(cycle) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete cycle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (cycle.description.isNotBlank()) {
                            Text(
                                text = cycle.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Event,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${formatShortDate(cycle.startDate)} – ${formatShortDate(cycle.endDate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = when {
                                    cycle.isCompleted -> "Completed"
                                    daysLeft < 0 -> "${-daysLeft}d past due"
                                    daysLeft == 0L -> "Ends today"
                                    else -> "${daysLeft}d left"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = when {
                                    cycle.isCompleted -> Color(0xFF059669)
                                    daysLeft < 0 -> MaterialTheme.colorScheme.error
                                    else -> accent
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (cycle.isCompleted) Color(0xFF059669) else accent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { expanded = !expanded }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$done of $total completed (${(progress * 100).toInt()}%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (expanded) "Collapse cycle issues" else "Expand cycle issues",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(visible = expanded && cycleIssues.isNotEmpty()) {
                            Column(
                                modifier = Modifier.padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                cycleIssues.forEach { item ->
                                    IssueCard(
                                        item = item,
                                        onClick = { onOpenIssue(item.issue.id) },
                                        onQuickStateClick = { onQuickMoveIssue(item) },
                                        onToggleStar = { onToggleStarIssue(item.issue.id) },
                                        showStateBadge = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Upcoming & Overdue Agenda
        if (dueAgendaIssues.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Due Date Radar (${dueAgendaIssues.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(dueAgendaIssues, key = { "due_${it.issue.id}" }) { item ->
                IssueCard(
                    item = item,
                    onClick = { onOpenIssue(item.issue.id) },
                    onQuickStateClick = { onQuickMoveIssue(item) },
                    onToggleStar = { onToggleStarIssue(item.issue.id) },
                    showStateBadge = true
                )
            }
        }
    }
}
