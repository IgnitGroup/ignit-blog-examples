package com.ignitgroup.todoapp.feature.tasklist

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ignitgroup.todoapp.R
import com.ignitgroup.todoapp.core.designsystem.component.TodoCard
import com.ignitgroup.todoapp.core.designsystem.component.TodoConfirmDialog
import com.ignitgroup.todoapp.core.designsystem.component.TodoEmptyState
import com.ignitgroup.todoapp.core.designsystem.component.TodoFilterChip
import com.ignitgroup.todoapp.core.designsystem.component.TodoFloatingActionButton
import com.ignitgroup.todoapp.core.designsystem.component.TodoLoadingIndicator
import com.ignitgroup.todoapp.core.designsystem.component.TodoTopAppBar
import com.ignitgroup.todoapp.core.designsystem.component.TodoTopAppBarAction
import com.ignitgroup.todoapp.core.designsystem.icon.TodoIcons
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme
import com.ignitgroup.todoapp.core.ui.TestTags
import com.ignitgroup.todoapp.domain.model.Priority
import com.ignitgroup.todoapp.domain.model.Task
import com.ignitgroup.todoapp.domain.model.TaskFilter
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

@Composable
fun TaskListScreen(
    onAddTask: () -> Unit,
    onTaskClick: (Long) -> Unit,
    viewModel: TaskListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TaskListContent(
        uiState = uiState,
        onAddTask = onAddTask,
        onTaskClick = onTaskClick,
        onFilterChange = viewModel::onFilterChange,
        onTaskCheckedChange = viewModel::onTaskCheckedChange,
        onDeleteTask = viewModel::onDeleteTask,
        onUndoDelete = viewModel::onUndoDelete,
        onClearCompleted = viewModel::onClearCompleted,
        onMessageShown = viewModel::onMessageShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListContent(
    uiState: TaskListUiState,
    onAddTask: () -> Unit,
    onTaskClick: (Long) -> Unit,
    onFilterChange: (TaskFilter) -> Unit,
    onTaskCheckedChange: (Task, Boolean) -> Unit,
    onDeleteTask: (Task) -> Unit,
    onUndoDelete: (Task) -> Unit,
    onClearCompleted: () -> Unit,
    onMessageShown: (TaskListMessage) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    MessageSnackbar(uiState.messages.firstOrNull(), snackbarHostState, onUndoDelete, onMessageShown)

    if (showClearDialog) {
        TodoConfirmDialog(
            title = stringResource(R.string.clear_completed_dialog_title),
            text = pluralStringResource(
                R.plurals.clear_completed_dialog_message,
                uiState.completedCount,
                uiState.completedCount,
            ),
            confirmLabel = stringResource(R.string.action_clear),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                showClearDialog = false
                onClearCompleted()
            },
            onDismiss = { showClearDialog = false },
            destructive = true,
        )
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = TodoTheme.colors.background,
        topBar = {
            TodoTopAppBar(
                title = stringResource(R.string.task_list_title),
                scrollBehavior = scrollBehavior,
                actions = {
                    OverflowMenu(
                        clearCompletedEnabled = uiState.completedCount > 0,
                        onClearCompleted = { showClearDialog = true },
                    )
                },
            )
        },
        floatingActionButton = {
            TodoFloatingActionButton(
                text = stringResource(R.string.task_list_new_task),
                icon = TodoIcons.Add,
                onClick = onAddTask,
                expanded = fabExpanded,
                modifier = Modifier.testTag(TestTags.ADD_TASK_BUTTON),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (uiState.isLoading) {
            TodoLoadingIndicator(Modifier.padding(innerPadding))
            return@Scaffold
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag(TestTags.TASK_LIST),
            contentPadding = PaddingValues(
                start = TodoTheme.spacing.screenHorizontal,
                end = TodoTheme.spacing.screenHorizontal,
                top = innerPadding.calculateTopPadding() + TodoTheme.spacing.sm,
                bottom = innerPadding.calculateBottomPadding() + TodoTheme.spacing.fabClearance,
            ),
            verticalArrangement = Arrangement.spacedBy(TodoTheme.spacing.md),
        ) {
            item(key = "progress", contentType = "progress") {
                ProgressCard(completed = uiState.completedCount, total = uiState.totalCount)
            }
            item(key = "filters", contentType = "filters") {
                FilterRow(uiState = uiState, onFilterChange = onFilterChange)
            }
            if (uiState.tasks.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    EmptyTasks(filter = uiState.filter, modifier = Modifier.fillMaxWidth().animateItem())
                }
            } else {
                items(uiState.tasks, key = { it.id }, contentType = { "task" }) { task ->
                    SwipeableTaskItem(
                        task = task,
                        onClick = { onTaskClick(task.id) },
                        onCheckedChange = { onTaskCheckedChange(task, it) },
                        onDelete = { onDeleteTask(task) },
                        modifier = Modifier
                            .animateItem()
                            .testTag(TestTags.TASK_ITEM),
                    )
                }
            }
        }
    }
}

/** Shows [message], the oldest pending one, as a snackbar. */
@Composable
private fun MessageSnackbar(
    message: TaskListMessage?,
    snackbarHostState: SnackbarHostState,
    onUndoDelete: (Task) -> Unit,
    onMessageShown: (TaskListMessage) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val currentOnUndoDelete by rememberUpdatedState(onUndoDelete)

    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        // Take the message off the queue right away, so it is never shown twice (e.g. after
        // navigating away and back while it is visible). The snackbar runs in its own coroutine:
        // SnackbarHostState queues concurrent calls, so a newer message waits for this one
        // instead of cancelling it and its Undo.
        onMessageShown(message)
        scope.launch {
            val result = when (message) {
                is TaskListMessage.TaskDeleted -> snackbarHostState.showSnackbar(
                    message = resources.getString(R.string.task_deleted, message.task.title),
                    actionLabel = resources.getString(R.string.action_undo),
                    duration = SnackbarDuration.Short,
                )
                is TaskListMessage.CompletedCleared -> snackbarHostState.showSnackbar(
                    message = resources.getQuantityString(R.plurals.tasks_cleared, message.count, message.count),
                    duration = SnackbarDuration.Short,
                )
            }
            if (result == SnackbarResult.ActionPerformed && message is TaskListMessage.TaskDeleted) {
                currentOnUndoDelete(message.task)
            }
        }
    }
}

@Composable
private fun OverflowMenu(clearCompletedEnabled: Boolean, onClearCompleted: () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        TodoTopAppBarAction(
            icon = TodoIcons.MoreVert,
            contentDescription = stringResource(R.string.action_more_options),
            onClick = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.task_list_clear_completed)) },
                leadingIcon = { Icon(TodoIcons.ClearAll, contentDescription = null) },
                enabled = clearCompletedEnabled,
                onClick = {
                    expanded = false
                    onClearCompleted()
                },
            )
        }
    }
}

@Composable
private fun ProgressCard(completed: Int, total: Int) {
    val progress by animateFloatAsState(
        targetValue = if (total == 0) 0f else completed.toFloat() / total,
        label = "progress",
    )
    TodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(TodoTheme.spacing.lg)) {
            Text(
                text = when {
                    total == 0 -> stringResource(R.string.task_list_progress_none)
                    completed == total -> stringResource(R.string.task_list_progress_all_done)
                    else -> stringResource(R.string.task_list_progress, completed, total)
                },
                style = TodoTheme.typography.titleMedium,
                color = TodoTheme.colors.onSurface,
            )
            Spacer(Modifier.height(TodoTheme.spacing.md))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = TodoTheme.colors.primary,
                trackColor = TodoTheme.colors.surfaceContainerHigh,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun FilterRow(uiState: TaskListUiState, onFilterChange: (TaskFilter) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(TodoTheme.spacing.sm),
    ) {
        TaskFilter.entries.forEach { filter ->
            val label = when (filter) {
                TaskFilter.ALL -> stringResource(R.string.filter_all, uiState.totalCount)
                TaskFilter.ACTIVE -> stringResource(R.string.filter_active, uiState.activeCount)
                TaskFilter.COMPLETED -> stringResource(R.string.filter_completed, uiState.completedCount)
            }
            TodoFilterChip(
                selected = uiState.filter == filter,
                onClick = { onFilterChange(filter) },
                label = label,
            )
        }
    }
}

@Composable
private fun EmptyTasks(filter: TaskFilter, modifier: Modifier = Modifier) {
    val (title, message) = when (filter) {
        TaskFilter.ALL -> R.string.empty_all_title to R.string.empty_all_message
        TaskFilter.ACTIVE -> R.string.empty_active_title to R.string.empty_active_message
        TaskFilter.COMPLETED -> R.string.empty_completed_title to R.string.empty_completed_message
    }
    TodoEmptyState(
        icon = TodoIcons.TaskAlt,
        title = stringResource(title),
        message = stringResource(message),
        modifier = modifier,
    )
}

@Preview
@Composable
private fun TaskListContentPreview() {
    val tasks = listOf(
        Task(1, "Prepare the benchmark devices", "Charge all three phones", priority = Priority.HIGH,
            dueDate = LocalDate.now(), createdAt = Instant.now()),
        Task(2, "Write the blog outline", priority = Priority.MEDIUM, createdAt = Instant.now()),
        Task(3, "Order a powered USB hub", isCompleted = true, priority = Priority.LOW, createdAt = Instant.now()),
    )
    TodoTheme {
        TaskListContent(
            uiState = TaskListUiState(
                isLoading = false,
                tasks = tasks,
                totalCount = 3,
                activeCount = 2,
                completedCount = 1,
            ),
            onAddTask = {}, onTaskClick = {}, onFilterChange = {}, onTaskCheckedChange = { _, _ -> },
            onDeleteTask = {}, onUndoDelete = {}, onClearCompleted = {}, onMessageShown = {},
        )
    }
}

@Preview
@Composable
private fun TaskListEmptyPreview() {
    TodoTheme(darkTheme = true) {
        TaskListContent(
            uiState = TaskListUiState(isLoading = false),
            onAddTask = {}, onTaskClick = {}, onFilterChange = {}, onTaskCheckedChange = { _, _ -> },
            onDeleteTask = {}, onUndoDelete = {}, onClearCompleted = {}, onMessageShown = {},
        )
    }
}
