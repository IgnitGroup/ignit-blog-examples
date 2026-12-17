package com.ignitgroup.todoapp.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme

/** Filter chip with the app's selected colors. */
@Composable
fun TodoFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = TodoTheme.typography.labelLarge) },
        modifier = modifier,
        shape = TodoTheme.shapes.small,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = TodoTheme.extendedColors.card,
            selectedContainerColor = TodoTheme.colors.primary,
            selectedLabelColor = TodoTheme.colors.onPrimary,
        ),
    )
}

data class TodoSegment(val label: String, val color: Color? = null)

/** Single-choice segmented control. A segment's optional color tints it when selected. */
@Composable
fun TodoSegmentedControl(
    segments: List<TodoSegment>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        segments.forEachIndexed { index, segment ->
            val activeColor = segment.color ?: TodoTheme.colors.primary
            SegmentedButton(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = segments.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = activeColor.copy(alpha = 0.14f),
                    activeContentColor = activeColor,
                    activeBorderColor = activeColor,
                    inactiveContainerColor = TodoTheme.extendedColors.card,
                ),
                label = { Text(segment.label, style = TodoTheme.typography.labelLarge) },
            )
        }
    }
}

/** Confirmation dialog. Set [destructive] when confirming deletes data. */
@Composable
fun TodoConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = TodoTheme.typography.titleLarge) },
        text = { Text(text, style = TodoTheme.typography.bodyMedium) },
        confirmButton = { TodoTextButton(confirmLabel, onClick = onConfirm, destructive = destructive) },
        dismissButton = { TodoTextButton(dismissLabel, onClick = onDismiss) },
        shape = TodoTheme.shapes.large,
        containerColor = TodoTheme.extendedColors.card,
    )
}

@Preview(showBackground = true)
@Composable
private fun TodoSelectionPreview() {
    TodoTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TodoFilterChip(selected = true, onClick = {}, label = "All 5")
                TodoFilterChip(selected = false, onClick = {}, label = "Active 3")
            }
            TodoSegmentedControl(
                segments = listOf(
                    TodoSegment("Low", TodoTheme.extendedColors.priorityLow),
                    TodoSegment("Medium", TodoTheme.extendedColors.priorityMedium),
                    TodoSegment("High", TodoTheme.extendedColors.priorityHigh),
                ),
                selectedIndex = 2,
                onSelect = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
