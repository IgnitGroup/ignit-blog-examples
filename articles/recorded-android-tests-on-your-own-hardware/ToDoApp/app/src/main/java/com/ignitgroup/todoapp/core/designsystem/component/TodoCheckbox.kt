package com.ignitgroup.todoapp.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ignitgroup.todoapp.core.designsystem.icon.TodoIcons
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme

/**
 * Round, animated checkbox used for task completion. The ring takes [color] (e.g. the task
 * priority color) and fills with it when checked. The touch target is at least 48dp.
 * [contentDescription] labels the checkbox for accessibility services.
 */
@Composable
fun TodoCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    color: Color = TodoTheme.colors.primary,
    contentDescription: String? = null,
) {
    val fill by animateColorAsState(if (checked) color else Color.Transparent, label = "checkboxFill")
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(fill)
                .border(2.dp, color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(visible = checked, enter = scaleIn(), exit = scaleOut()) {
                Icon(
                    imageVector = TodoIcons.Check,
                    contentDescription = null,
                    tint = TodoTheme.colors.surface,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TodoCheckboxPreview() {
    TodoTheme {
        Row {
            TodoCheckbox(checked = false, onCheckedChange = {})
            TodoCheckbox(checked = true, onCheckedChange = {})
            TodoCheckbox(checked = true, onCheckedChange = {}, color = TodoTheme.extendedColors.priorityHigh)
        }
    }
}
