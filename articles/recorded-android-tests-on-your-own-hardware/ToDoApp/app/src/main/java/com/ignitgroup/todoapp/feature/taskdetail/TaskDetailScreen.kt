package com.ignitgroup.todoapp.feature.taskdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ignitgroup.todoapp.R
import com.ignitgroup.todoapp.core.designsystem.component.TodoCard
import com.ignitgroup.todoapp.core.designsystem.component.TodoConfirmDialog
import com.ignitgroup.todoapp.core.designsystem.component.TodoEmptyState
import com.ignitgroup.todoapp.core.designsystem.component.TodoLoadingIndicator
import com.ignitgroup.todoapp.core.designsystem.component.TodoPrimaryButton
import com.ignitgroup.todoapp.core.designsystem.component.TodoSecondaryButton
import com.ignitgroup.todoapp.core.designsystem.component.TodoTag
import com.ignitgroup.todoapp.core.designsystem.component.TodoTopAppBar
import com.ignitgroup.todoapp.core.designsystem.component.TodoTopAppBarAction
import com.ignitgroup.todoapp.core.designsystem.icon.TodoIcons
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme
import com.ignitgroup.todoapp.core.ui.DueDateTag
import com.ignitgroup.todoapp.core.ui.PriorityTag
import com.ignitgroup.todoapp.core.ui.formatDate
import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.domain.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun TaskDetailScreen(
    taskId: Long,
    onNavigateBack: () -> Unit,
    onEditTask: (Long) -> Unit,
    viewModel: TaskDetailViewModel = hiltViewModel<TaskDetailViewModel, TaskDetailViewModel.Factory>(
        creationCallback = { factory -> factory.create(taskId) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Leave the screen once the task is gone (deleted here or on another screen).
    LaunchedEffect(uiState) {
        if (uiState is TaskDetailUiState.NotFound) onNavigateBack()
    }

    TaskDetailContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onEditTask = onEditTask,
        onCompletedChange = viewModel::onCompletedChange,
        onDelete = viewModel::onDelete,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailContent(
    uiState: TaskDetailUiState,
    onNavigateBack: () -> Unit,
    onEditTask: (Long) -> Unit,
    onCompletedChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    val task = (uiState as? TaskDetailUiState.Success)?.task

    Scaffold(
        containerColor = TodoTheme.colors.background,
        topBar = {
            TodoTopAppBar(
                title = stringResource(R.string.task_detail_title),
                onNavigationClick = onNavigateBack,
                navigationContentDescription = stringResource(R.string.action_back),
                actions = {
                    if (task != null) {
                        TodoTopAppBarAction(TodoIcons.Edit, stringResource(R.string.action_edit), { onEditTask(task.id) })
                        TodoTopAppBarAction(TodoIcons.Delete, stringResource(R.string.action_delete), { showDeleteDialog = true })
                    }
                },
            )
        },
        bottomBar = {
            if (task != null) {
                Surface(color = TodoTheme.colors.background) {
                    val modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(TodoTheme.spacing.lg)
                    if (task.isCompleted) {
                        TodoSecondaryButton(
                            text = stringResource(R.string.task_detail_mark_active),
                            onClick = { onCompletedChange(false) },
                            modifier = modifier,
                        )
                    } else {
                        TodoPrimaryButton(
                            text = stringResource(R.string.task_detail_mark_complete),
                            onClick = { onCompletedChange(true) },
                            leadingIcon = TodoIcons.Check,
                            modifier = modifier,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        when {
            task != null -> TaskDetails(task, Modifier.padding(innerPadding))
            uiState is TaskDetailUiState.NotFound -> TodoEmptyState(
                icon = TodoIcons.TaskAlt,
                title = stringResource(R.string.task_detail_not_found_title),
                message = stringResource(R.string.task_detail_not_found_message),
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxWidth(),
            )
            else -> TodoLoadingIndicator(Modifier.padding(innerPadding))
        }
    }

    if (showDeleteDialog && task != null) {
        TodoConfirmDialog(
            title = stringResource(R.string.delete_dialog_title),
            text = stringResource(R.string.delete_dialog_message, task.title),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false },
            destructive = true,
        )
    }
}

@Composable
private fun TaskDetails(task: Task, modifier: Modifier = Modifier) {
    val today = LocalDate.now()
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TodoTheme.spacing.screenHorizontal, vertical = TodoTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(TodoTheme.spacing.lg),
    ) {
        TodoTag(
            text = stringResource(
                if (task.isCompleted) R.string.task_detail_status_completed else R.string.task_detail_status_active,
            ),
            color = if (task.isCompleted) TodoTheme.extendedColors.success else TodoTheme.colors.primary,
            icon = if (task.isCompleted) TodoIcons.Check else null,
        )
        Text(
            text = task.title,
            style = TodoTheme.typography.headlineMedium,
            color = TodoTheme.colors.onSurface,
            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
        )
        Text(
            text = task.description.ifBlank { stringResource(R.string.task_detail_no_description) },
            style = TodoTheme.typography.bodyLarge,
            color = if (task.description.isBlank()) {
                TodoTheme.colors.onSurfaceVariant
            } else {
                TodoTheme.colors.onSurface
            },
        )
        Spacer(Modifier.height(TodoTheme.spacing.xs))
        TodoCard(modifier = Modifier.fillMaxWidth()) {
            DetailRow(label = stringResource(R.string.task_detail_priority)) { PriorityTag(task.priority) }
            HorizontalDivider(color = TodoTheme.colors.outlineVariant)
            DetailRow(label = stringResource(R.string.task_detail_due)) {
                if (task.dueDate != null) {
                    DueDateTag(task.dueDate, isOverdue = task.isOverdue(today), today = today)
                } else {
                    ValueText(stringResource(R.string.task_detail_no_due_date))
                }
            }
            HorizontalDivider(color = TodoTheme.colors.outlineVariant)
            DetailRow(label = stringResource(R.string.task_detail_created)) {
                ValueText(formatDate(task.createdAt.atZone(ZoneId.systemDefault()).toLocalDate()))
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TodoTheme.spacing.lg, vertical = TodoTheme.spacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = TodoTheme.typography.bodyMedium, color = TodoTheme.colors.onSurfaceVariant)
        value()
    }
}

@Composable
private fun ValueText(text: String) {
    Text(text, style = TodoTheme.typography.bodyMedium, color = TodoTheme.colors.onSurface)
}

@Preview
@Composable
private fun TaskDetailContentPreview() {
    TodoTheme {
        TaskDetailContent(
            uiState = TaskDetailUiState.Success(
                Task(
                    id = 1,
                    title = "Prepare the benchmark devices",
                    description = "Charge all three phones, disable system updates and connect them to the powered USB hub.",
                    priority = Priority.HIGH,
                    dueDate = LocalDate.now().plusDays(1),
                    createdAt = Instant.now(),
                ),
            ),
            onNavigateBack = {}, onEditTask = {}, onCompletedChange = {}, onDelete = {},
        )
    }
}
