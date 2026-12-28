package com.voidfullstack.strata.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voidfullstack.strata.data.local.IssuePriority
import com.voidfullstack.strata.data.local.IssueState
import com.voidfullstack.strata.data.local.IssueWithDetails
import com.voidfullstack.strata.data.local.LabelEntity
import com.voidfullstack.strata.data.local.ProjectEntity
import com.voidfullstack.strata.data.preferences.BoardViewMode
import com.voidfullstack.strata.ui.BoardFilterState
import com.voidfullstack.strata.ui.components.EmptyStatePanel
import com.voidfullstack.strata.ui.components.IssueCard
import com.voidfullstack.strata.ui.components.accentColor
import com.voidfullstack.strata.ui.components.icon
import com.voidfullstack.strata.ui.components.parseHexColor
import com.voidfullstack.strata.ui.theme.JetBrainsMono

@Composable
fun BoardScreen(
    projects: List<ProjectEntity>,
    activeProject: ProjectEntity?,
    issues: List<IssueWithDetails>,
    labels: List<LabelEntity>,
    viewMode: BoardViewMode,
    filter: BoardFilterState,
    onSelectProject: (Long) -> Unit,
    onChangeViewMode: (BoardViewMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onTogglePriorityFilter: (IssuePriority) -> Unit,
    onToggleLabelFilter: (Long) -> Unit,
    onToggleStarredFilter: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenIssue: (Long) -> Unit,
    onQuickMoveIssue: (IssueWithDetails) -> Unit,
    onToggleStarIssue: (Long) -> Unit,
    onQuickCreateInState: (IssueState) -> Unit,
    modifier: Modifier = Modifier
) {
    var projectMenuExpanded by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Header with Project Switcher + Search + View Toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { projectMenuExpanded = true }
                            .testTag("project_switcher_button"),
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val accent = activeProject?.let { parseHexColor(it.colorHex) }
                                ?: MaterialTheme.colorScheme.primary
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(accent, CircleShape)
                            )
                            Text(
                                text = activeProject?.key ?: "ALL",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accent
                            )
                            Text(
                                text = activeProject?.name ?: "All Projects",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = "Switch project",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = projectMenuExpanded,
                        onDismissRequest = { projectMenuExpanded = false }
                    ) {
                        projects.forEach { proj ->
                            val dotColor = parseHexColor(proj.colorHex)
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(dotColor, CircleShape)
                                        )
                                        Text("${proj.key} · ${proj.name}")
                                    }
                                },
                                onClick = {
                                    onSelectProject(proj.id)
                                    projectMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showSearch = !showSearch },
                        modifier = Modifier.testTag("toggle_search_button")
                    ) {
                        Icon(
                            imageVector = if (showSearch) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = "Search issues",
                            tint = if (showSearch || filter.searchQuery.isNotBlank()) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showSearch || filter.searchQuery.isNotBlank()) {
                OutlinedTextField(
                    value = filter.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search key, title, or notes...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filter.searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("board_search_input")
                )
            }

            // View Mode Segmented Control + Quick Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.weight(1f)
                ) {
                    SegmentedButton(
                        selected = viewMode == BoardViewMode.BOARD,
                        onClick = { onChangeViewMode(BoardViewMode.BOARD) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(
                                Icons.Outlined.ViewColumn,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("view_mode_board")
                    ) {
                        Text("Board")
                    }
                    SegmentedButton(
                        selected = viewMode == BoardViewMode.LIST,
                        onClick = { onChangeViewMode(BoardViewMode.LIST) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Outlined.FormatListBulleted,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("view_mode_list")
                    ) {
                        Text("List")
                    }
                }

                if (filter.hasActiveFilters) {
                    TextButton(onClick = onClearFilters) {
                        Icon(
                            Icons.Outlined.FilterListOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filter.starredOnly,
                        onClick = onToggleStarredFilter,
                        label = { Text("Starred") },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Star,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (filter.starredOnly) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
                items(listOf(IssuePriority.URGENT, IssuePriority.HIGH, IssuePriority.MEDIUM)) { prio ->
                    FilterChip(
                        selected = filter.selectedPriority == prio,
                        onClick = { onTogglePriorityFilter(prio) },
                        label = { Text(prio.displayName) },
                        leadingIcon = {
                            Icon(
                                prio.icon(),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = prio.accentColor()
                            )
                        }
                    )
                }
                items(labels, key = { it.id }) { label ->
                    val labelColor = parseHexColor(label.colorHex)
                    FilterChip(
                        selected = filter.selectedLabelId == label.id,
                        onClick = { onToggleLabelFilter(label.id) },
                        label = { Text(label.name) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(labelColor, CircleShape)
                            )
                        }
                    )
                }
            }
        }

        // Content: Horizontal Kanban Lanes or Grouped List
        if (viewMode == BoardViewMode.BOARD) {
            KanbanBoardView(
                issues = issues,
                onOpenIssue = onOpenIssue,
                onQuickMoveIssue = onQuickMoveIssue,
                onToggleStarIssue = onToggleStarIssue,
                onQuickCreateInState = onQuickCreateInState
            )
        } else {
            GroupedListView(
                issues = issues,
                onOpenIssue = onOpenIssue,
                onQuickMoveIssue = onQuickMoveIssue,
                onToggleStarIssue = onToggleStarIssue,
                onQuickCreateInState = onQuickCreateInState
            )
        }
    }
}

@Composable
private fun KanbanBoardView(
    issues: List<IssueWithDetails>,
    onOpenIssue: (Long) -> Unit,
    onQuickMoveIssue: (IssueWithDetails) -> Unit,
    onToggleStarIssue: (Long) -> Unit,
    onQuickCreateInState: (IssueState) -> Unit
) {
    val states = remember { IssueState.entries.sortedBy { it.sortOrder } }

    LazyRow(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(states, key = { it.name }) { state ->
            val laneIssues = issues
                .filter { it.issue.state == state }
                .sortedWith(compareBy({ it.issue.priority.sortOrder }, { -it.issue.updatedAt }))
            val accent = state.accentColor()

            Surface(
                modifier = Modifier
                    .width(292.dp)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Lane Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = state.icon(),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = state.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .background(accent.copy(alpha = 0.14f), RoundedCornerShape(50))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = laneIssues.size.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                        }

                        IconButton(
                            onClick = { onQuickCreateInState(state) },
                            modifier = Modifier.testTag("add_in_lane_${state.name}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Add issue to ${state.displayName}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (laneIssues.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 20.dp)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = MaterialTheme.shapes.medium
                                )
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onQuickCreateInState(state) }
                                .padding(vertical = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Tap to add issue",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(laneIssues, key = { it.issue.id }) { item ->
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
}

@Composable
private fun GroupedListView(
    issues: List<IssueWithDetails>,
    onOpenIssue: (Long) -> Unit,
    onQuickMoveIssue: (IssueWithDetails) -> Unit,
    onToggleStarIssue: (Long) -> Unit,
    onQuickCreateInState: (IssueState) -> Unit
) {
    val states = remember { IssueState.entries.sortedBy { it.sortOrder } }
    if (issues.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
            title = "No matching issues",
            message = "Try adjusting your search or filter chips, or tap + to add an issue."
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        states.forEach { state ->
            val group = issues
                .filter { it.issue.state == state }
                .sortedWith(compareBy({ it.issue.priority.sortOrder }, { -it.issue.updatedAt }))
            if (group.isNotEmpty()) {
                item(key = "header_${state.name}") {
                    val accent = state.accentColor()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(state.icon(), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = state.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${group.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                        IconButton(onClick = { onQuickCreateInState(state) }) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Add to ${state.displayName}",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                items(group, key = { it.issue.id }) { item ->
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
