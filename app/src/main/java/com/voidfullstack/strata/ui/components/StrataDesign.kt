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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.voidfullstack.strata.data.local.IssuePriority
import com.voidfullstack.strata.data.local.IssueState
import com.voidfullstack.strata.data.local.IssueWithDetails
import com.voidfullstack.strata.data.local.LabelEntity
import com.voidfullstack.strata.ui.theme.JetBrainsMono
import com.voidfullstack.strata.ui.theme.PriorityHighColor
import com.voidfullstack.strata.ui.theme.PriorityLowColor
import com.voidfullstack.strata.ui.theme.PriorityMediumColor
import com.voidfullstack.strata.ui.theme.PriorityNoneColor
import com.voidfullstack.strata.ui.theme.PriorityUrgentColor
import com.voidfullstack.strata.ui.theme.StateBacklogColor
import com.voidfullstack.strata.ui.theme.StateCancelledColor
import com.voidfullstack.strata.ui.theme.StateDoneColor
import com.voidfullstack.strata.ui.theme.StateInProgressColor
import com.voidfullstack.strata.ui.theme.StateTodoColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

fun parseHexColor(hex: String, fallback: Color = Color(0xFF335CFF)): Color {
    return try {
        val clean = hex.removePrefix("#")
        Color(android.graphics.Color.parseColor("#$clean"))
    } catch (_: Exception) {
        fallback
    }
}

fun IssueState.accentColor(): Color = when (this) {
    IssueState.BACKLOG -> StateBacklogColor
    IssueState.TODO -> StateTodoColor
    IssueState.IN_PROGRESS -> StateInProgressColor
    IssueState.DONE -> StateDoneColor
    IssueState.CANCELLED -> StateCancelledColor
}

fun IssueState.icon(): ImageVector = when (this) {
    IssueState.BACKLOG -> Icons.Outlined.MoreHoriz
    IssueState.TODO -> Icons.Outlined.RadioButtonUnchecked
    IssueState.IN_PROGRESS -> Icons.Outlined.Schedule
    IssueState.DONE -> Icons.Outlined.CheckCircle
    IssueState.CANCELLED -> Icons.Outlined.Cancel
}

fun IssuePriority.accentColor(): Color = when (this) {
    IssuePriority.URGENT -> PriorityUrgentColor
    IssuePriority.HIGH -> PriorityHighColor
    IssuePriority.MEDIUM -> PriorityMediumColor
    IssuePriority.LOW -> PriorityLowColor
    IssuePriority.NONE -> PriorityNoneColor
}

fun IssuePriority.icon(): ImageVector = when (this) {
    IssuePriority.URGENT -> Icons.Outlined.ErrorOutline
    IssuePriority.HIGH -> Icons.Outlined.KeyboardArrowUp
    IssuePriority.MEDIUM -> Icons.Outlined.Remove
    IssuePriority.LOW -> Icons.Outlined.KeyboardArrowDown
    IssuePriority.NONE -> Icons.Outlined.Circle
}

fun formatShortDate(millis: Long): String {
    val formatter = SimpleDateFormat("MMM d", Locale.getDefault())
    return formatter.format(Date(millis))
}

fun formatDateTime(millis: Long): String {
    val formatter = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
    return formatter.format(Date(millis))
}

fun formatRelativeTime(millis: Long): String {
    val diff = System.currentTimeMillis() - millis
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 7 -> "${days}d ago"
        else -> formatShortDate(millis)
    }
}

@Composable
fun OfflineVaultBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = "Offline local storage",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "Local Vault",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

@Composable
fun StatePill(
    state: IssueState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val color = state.accentColor()
    val baseModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        modifier = baseModifier,
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = state.icon(),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = state.displayName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PriorityBadge(
    priority: IssuePriority,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val color = priority.accentColor()
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.11f), RoundedCornerShape(6.dp))
            .padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = priority.icon(),
            contentDescription = "${priority.displayName} priority",
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        if (!compact) {
            Text(
                text = priority.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LabelChip(label: LabelEntity, modifier: Modifier = Modifier) {
    val color = parseHexColor(label.colorHex)
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(50))
            .border(0.5.dp, color.copy(alpha = 0.3f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label.name,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IssueCard(
    item: IssueWithDetails,
    onClick: () -> Unit,
    onQuickStateClick: () -> Unit,
    onToggleStar: () -> Unit,
    modifier: Modifier = Modifier,
    showStateBadge: Boolean = false
) {
    val issue = item.issue
    val isDone = issue.state == IssueState.DONE || issue.state == IssueState.CANCELLED
    val isOverdue = !isDone && issue.dueDate != null && issue.dueDate < System.currentTimeMillis()
    val completedSubTasks = item.subTasks.count { it.isCompleted }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("issue_card_${issue.issueKey}")
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = issue.issueKey,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PriorityBadge(priority = issue.priority, compact = true)
                    if (showStateBadge) {
                        StatePill(state = issue.state, onClick = onQuickStateClick)
                    }
                }
                IconButton(
                    onClick = onToggleStar,
                    modifier = Modifier.testTag("star_issue_${issue.issueKey}")
                ) {
                    Icon(
                        imageVector = if (issue.isStarred) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (issue.isStarred) "Unstar issue" else "Star issue",
                        tint = if (issue.isStarred) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = issue.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (issue.state == IssueState.DONE) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (item.labels.isNotEmpty() || issue.dueDate != null || issue.reminderEnabled || item.subTasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item.labels.take(3).forEach { label ->
                        LabelChip(label)
                    }
                    if (issue.dueDate != null) {
                        val dueColor = if (isOverdue) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Row(
                            modifier = Modifier
                                .background(
                                    if (isOverdue) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Event,
                                contentDescription = "Due date",
                                tint = dueColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = formatShortDate(issue.dueDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = dueColor
                            )
                        }
                    }
                    if (issue.reminderEnabled && issue.reminderAt != null && !isDone) {
                        Row(
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Alarm,
                                contentDescription = "Reminder active",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Reminder",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    if (item.subTasks.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckBox,
                                contentDescription = "Checklist progress",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$completedSubTasks/${item.subTasks.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
