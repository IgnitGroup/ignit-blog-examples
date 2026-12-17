package com.ignitgroup.todoapp.feature.addedittask

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.DatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ignitgroup.todoapp.R
import com.ignitgroup.todoapp.core.designsystem.component.TodoCard
import com.ignitgroup.todoapp.core.designsystem.component.TodoLoadingIndicator
import com.ignitgroup.todoapp.core.designsystem.component.TodoPrimaryButton
import com.ignitgroup.todoapp.core.designsystem.component.TodoSegment
import com.ignitgroup.todoapp.core.designsystem.component.TodoSegmentedControl
import com.ignitgroup.todoapp.core.designsystem.component.TodoTextButton
import com.ignitgroup.todoapp.core.designsystem.component.TodoTextField
import com.ignitgroup.todoapp.core.designsystem.component.TodoTopAppBar
import com.ignitgroup.todoapp.core.designsystem.icon.TodoIcons
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme
import com.ignitgroup.todoapp.core.ui.TestTags
import com.ignitgroup.todoapp.core.ui.color
import com.ignitgroup.todoapp.core.ui.formatDueDate
import com.ignitgroup.todoapp.core.ui.labelRes
import com.ignitgroup.todoapp.domain.model.Priority
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@Composable
fun AddEditTaskScreen(
    taskId: Long?,
    onNavigateBack: () -> Unit,
    viewModel: AddEditTaskViewModel = hiltViewModel<AddEditTaskViewModel, AddEditTaskViewModel.Factory>(
        creationCallback = { factory -> factory.create(taskId) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isDone) {
        if (uiState.isDone) onNavigateBack()
    }

    AddEditTaskContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onPriorityChange = viewModel::onPriorityChange,
        onDueDateChange = viewModel::onDueDateChange,
        onSave = viewModel::onSave,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTaskContent(
    uiState: AddEditTaskUiState,
    onNavigateBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onDueDateChange: (LocalDate?) -> Unit,
    onSave: () -> Unit,
) {
    Scaffold(
        containerColor = TodoTheme.colors.background,
        topBar = {
            TodoTopAppBar(
                title = stringResource(if (uiState.isNewTask) R.string.add_task_title else R.string.edit_task_title),
                onNavigationClick = onNavigateBack,
                navigationIcon = TodoIcons.Close,
                navigationContentDescription = stringResource(R.string.action_cancel),
            )
        },
        bottomBar = {
            Surface(color = TodoTheme.colors.background) {
                TodoPrimaryButton(
                    text = stringResource(R.string.save_task),
                    onClick = onSave,
                    enabled = !uiState.isLoading && !uiState.isSaving,
                    leadingIcon = TodoIcons.Check,
                    modifier = Modifier
                        .testTag(TestTags.SAVE_TASK_BUTTON)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(TodoTheme.spacing.lg),
                )
            }
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            TodoLoadingIndicator(Modifier.padding(innerPadding))
        } else {
            TaskForm(
                uiState = uiState,
                onTitleChange = onTitleChange,
                onDescriptionChange = onDescriptionChange,
                onPriorityChange = onPriorityChange,
                onDueDateChange = onDueDateChange,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Composable
private fun TaskForm(
    uiState: AddEditTaskUiState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onDueDateChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val titleFocusRequester = remember { FocusRequester() }
    if (uiState.isNewTask) {
        LaunchedEffect(Unit) { titleFocusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TodoTheme.spacing.screenHorizontal, vertical = TodoTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(TodoTheme.spacing.lg),
    ) {
        TodoTextField(
            value = uiState.title,
            onValueChange = onTitleChange,
            label = stringResource(R.string.field_title),
            placeholder = stringResource(R.string.field_title_placeholder),
            errorText = if (uiState.showTitleError) stringResource(R.string.field_title_error) else null,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(titleFocusRequester)
                .testTag(TestTags.TITLE_FIELD),
        )
        TodoTextField(
            value = uiState.description,
            onValueChange = onDescriptionChange,
            label = stringResource(R.string.field_description),
            placeholder = stringResource(R.string.field_description_placeholder),
            singleLine = false,
            minLines = 4,
            imeAction = ImeAction.Default,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TestTags.DESCRIPTION_FIELD),
        )
        FormSection(title = stringResource(R.string.field_priority)) {
            TodoSegmentedControl(
                segments = Priority.entries.map { TodoSegment(stringResource(it.labelRes), it.color) },
                selectedIndex = uiState.priority.ordinal,
                onSelect = { onPriorityChange(Priority.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        FormSection(title = stringResource(R.string.field_due_date)) {
            DueDateField(dueDate = uiState.dueDate, onDueDateChange = onDueDateChange)
        }
    }
}

@Composable
private fun FormSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TodoTheme.spacing.sm)) {
        Text(title, style = TodoTheme.typography.titleSmall, color = TodoTheme.colors.onSurfaceVariant)
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueDateField(dueDate: LocalDate?, onDueDateChange: (LocalDate?) -> Unit) {
    var showPicker by rememberSaveable { mutableStateOf(false) }

    TodoCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TestTags.DUE_DATE_FIELD),
        onClick = { showPicker = true },
    ) {
        Row(
            modifier = Modifier.padding(start = TodoTheme.spacing.lg, end = TodoTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(TodoIcons.Calendar, contentDescription = null, tint = TodoTheme.colors.primary)
            Text(
                text = dueDate?.let { formatDueDate(it) } ?: stringResource(R.string.field_due_date_none),
                style = TodoTheme.typography.bodyLarge,
                color = if (dueDate == null) TodoTheme.colors.onSurfaceVariant else TodoTheme.colors.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = TodoTheme.spacing.md, vertical = TodoTheme.spacing.lg),
            )
            if (dueDate != null) {
                IconButton(onClick = { onDueDateChange(null) }) {
                    Icon(TodoIcons.Close, contentDescription = stringResource(R.string.field_due_date_clear))
                }
            }
        }
    }

    if (showPicker) {
        // DatePicker works with UTC midnight milliseconds. It takes the first day of the week
        // from its locale, so pass the device locale with the week starting on Monday.
        val configuration = LocalConfiguration.current
        val pickerState = remember(configuration) {
            DatePickerState(
                locale = configuration.locales[0].withMondayFirstDayOfWeek(),
                initialSelectedDateMillis = dueDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            )
        }
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TodoTextButton(
                    text = stringResource(R.string.date_picker_confirm),
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDueDateChange(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showPicker = false
                    },
                )
            },
            dismissButton = {
                TodoTextButton(stringResource(R.string.action_cancel), onClick = { showPicker = false })
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** Same language and formats, but weeks start on Monday (Unicode "fw" locale extension). */
private fun Locale.withMondayFirstDayOfWeek(): Locale =
    Locale.Builder().setLocale(this).setUnicodeLocaleKeyword("fw", "mon").build()

@Preview
@Composable
private fun AddEditTaskContentPreview() {
    TodoTheme {
        AddEditTaskContent(
            uiState = AddEditTaskUiState(
                isNewTask = false,
                title = "Prepare the benchmark devices",
                description = "Charge all three phones.",
                priority = Priority.HIGH,
                dueDate = LocalDate.now().plusDays(1),
            ),
            onNavigateBack = {}, onTitleChange = {}, onDescriptionChange = {}, onPriorityChange = {},
            onDueDateChange = {}, onSave = {},
        )
    }
}
