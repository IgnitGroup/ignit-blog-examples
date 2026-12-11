package com.ignitgroup.todoapp.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.ignitgroup.todoapp.R
import com.ignitgroup.todoapp.core.designsystem.component.TodoTag
import com.ignitgroup.todoapp.core.designsystem.icon.TodoIcons
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme
import com.ignitgroup.todoapp.domain.model.Priority
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@get:StringRes
val Priority.labelRes: Int
    get() = when (this) {
        Priority.LOW -> R.string.priority_low
        Priority.MEDIUM -> R.string.priority_medium
        Priority.HIGH -> R.string.priority_high
    }

val Priority.color: Color
    @Composable @ReadOnlyComposable get() = when (this) {
        Priority.LOW -> TodoTheme.extendedColors.priorityLow
        Priority.MEDIUM -> TodoTheme.extendedColors.priorityMedium
        Priority.HIGH -> TodoTheme.extendedColors.priorityHigh
    }

@Composable
fun PriorityTag(priority: Priority, modifier: Modifier = Modifier) {
    TodoTag(
        text = stringResource(priority.labelRes),
        color = priority.color,
        icon = TodoIcons.Flag,
        modifier = modifier,
    )
}

/** Due date as a tag, highlighted when overdue. */
@Composable
fun DueDateTag(
    dueDate: LocalDate,
    isOverdue: Boolean,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
) {
    TodoTag(
        text = formatDueDate(dueDate, today),
        color = if (isOverdue) TodoTheme.extendedColors.overdue else TodoTheme.colors.onSurfaceVariant,
        icon = TodoIcons.Calendar,
        modifier = modifier,
    )
}

/** "Today", "Tomorrow", "Yesterday" or a localized medium date. */
@Composable
fun formatDueDate(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> stringResource(R.string.due_today)
    today.plusDays(1) -> stringResource(R.string.due_tomorrow)
    today.minusDays(1) -> stringResource(R.string.due_yesterday)
    else -> formatDate(date)
}

fun formatDate(date: LocalDate): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(date)
