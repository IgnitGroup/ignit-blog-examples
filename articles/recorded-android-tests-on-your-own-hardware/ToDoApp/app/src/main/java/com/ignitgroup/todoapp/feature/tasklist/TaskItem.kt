package com.ignitgroup.todoapp.feature.tasklist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ignitgroup.todoapp.R
import com.ignitgroup.todoapp.core.designsystem.component.TodoCard
import com.ignitgroup.todoapp.core.designsystem.component.TodoCheckbox
import com.ignitgroup.todoapp.core.designsystem.icon.TodoIcons
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme
import com.ignitgroup.todoapp.core.ui.DueDateTag
import com.ignitgroup.todoapp.core.ui.PriorityTag
import com.ignitgroup.todoapp.core.ui.color
import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.domain.model.Task
import kotlinx.coroutines.flow.filter
import java.time.Instant
import java.time.LocalDate

/** Task row that deletes the task when swiped from end to start. */
@Composable
fun SwipeableTaskItem(
    task: Task,
    onClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    val currentOnDelete by rememberUpdatedState(onDelete)
    LaunchedEffect(dismissState) {
        // The swipe state is saved per list key, so a task restored by "Undo" (same id) would
        // come back already dismissed and be deleted again. Reset it, then react to new swipes only.
        dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        snapshotFlow { dismissState.currentValue }
            .filter { it == SwipeToDismissBoxValue.EndToStart }
            .collect { currentOnDelete() }
    }
    val deleteLabel = stringResource(R.string.action_delete)

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.semantics {
            // Swiping is not discoverable with TalkBack, so expose delete as a custom action.
            customActions = listOf(CustomAccessibilityAction(deleteLabel) { onDelete(); true })
        },
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(TodoTheme.shapes.medium)
                    .background(TodoTheme.colors.errorContainer)
                    .padding(horizontal = TodoTheme.spacing.xl),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = TodoIcons.Delete,
                    contentDescription = null,
                    tint = TodoTheme.colors.onErrorContainer,
                )
            }
        },
    ) {
        TaskItem(task = task, onClick = onClick, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun TaskItem(
    task: Task,
    onClick: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    val contentAlpha = if (task.isCompleted) 0.6f else 1f
    TodoCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.padding(
                start = TodoTheme.spacing.xs,
                end = TodoTheme.spacing.lg,
                top = TodoTheme.spacing.sm,
                bottom = TodoTheme.spacing.sm,
            ),
            verticalAlignment = Alignment.Top,
        ) {
            TodoCheckbox(
                checked = task.isCompleted,
                onCheckedChange = onCheckedChange,
                color = task.priority.color,
                contentDescription = task.title,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = TodoTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(TodoTheme.spacing.xs),
            ) {
                Text(
                    text = task.title,
                    style = TodoTheme.typography.titleMedium,
                    color = TodoTheme.colors.onSurface.copy(alpha = contentAlpha),
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = TodoTheme.typography.bodyMedium,
                        color = TodoTheme.colors.onSurfaceVariant.copy(alpha = contentAlpha),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!task.isCompleted) {
                    FlowRow(
                        modifier = Modifier.padding(top = TodoTheme.spacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(TodoTheme.spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(TodoTheme.spacing.xs),
                    ) {
                        PriorityTag(task.priority)
                        task.dueDate?.let { DueDateTag(it, isOverdue = task.isOverdue(today), today = today) }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TaskItemPreview() {
    TodoTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TaskItem(
                task = Task(
                    id = 1,
                    title = "Prepare the benchmark devices",
                    description = "Charge all three phones and disable system updates.",
                    priority = Priority.HIGH,
                    dueDate = LocalDate.now().minusDays(1),
                    createdAt = Instant.now(),
                ),
                onClick = {},
                onCheckedChange = {},
            )
            TaskItem(
                task = Task(id = 2, title = "Write the blog outline", isCompleted = true, createdAt = Instant.now()),
                onClick = {},
                onCheckedChange = {},
            )
        }
    }
}
