package com.ignitgroup.todoapp.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ignitgroup.todoapp.core.designsystem.icon.TodoIcons
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme

private val ButtonMinHeight = 52.dp
private val ButtonIconSize = 18.dp
private val ButtonPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)

/** High-emphasis button for the main action on a screen. */
@Composable
fun TodoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = ButtonMinHeight),
        enabled = enabled,
        shape = TodoTheme.shapes.medium,
        contentPadding = ButtonPadding,
    ) {
        ButtonContent(text, leadingIcon)
    }
}

/** Medium-emphasis button for secondary actions. */
@Composable
fun TodoSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = ButtonMinHeight),
        enabled = enabled,
        shape = TodoTheme.shapes.medium,
        contentPadding = ButtonPadding,
    ) {
        ButtonContent(text, leadingIcon)
    }
}

/** Low-emphasis button, e.g. in dialogs. Set [destructive] for irreversible actions. */
@Composable
fun TodoTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = if (destructive) {
            ButtonDefaults.textButtonColors(contentColor = TodoTheme.colors.error)
        } else {
            ButtonDefaults.textButtonColors()
        },
    ) {
        Text(text = text, style = TodoTheme.typography.labelLarge)
    }
}

/** Floating action button with an icon and a label. Collapses to the icon when [expanded] is false. */
@Composable
fun TodoFloatingActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
) {
    ExtendedFloatingActionButton(
        text = { Text(text = text, style = TodoTheme.typography.labelLarge) },
        icon = { Icon(imageVector = icon, contentDescription = null) },
        onClick = onClick,
        modifier = modifier,
        expanded = expanded,
        shape = TodoTheme.shapes.medium,
        containerColor = TodoTheme.colors.primary,
        contentColor = TodoTheme.colors.onPrimary,
    )
}

@Composable
private fun ButtonContent(text: String, leadingIcon: ImageVector?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (leadingIcon != null) {
            Icon(imageVector = leadingIcon, contentDescription = null, modifier = Modifier.size(ButtonIconSize))
            Spacer(Modifier.width(TodoTheme.spacing.sm))
        }
        Text(text = text, style = TodoTheme.typography.labelLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun TodoButtonsPreview() {
    TodoTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TodoPrimaryButton("Save task", onClick = {}, leadingIcon = TodoIcons.Check, modifier = Modifier.fillMaxWidth())
            TodoSecondaryButton("Mark as active", onClick = {}, modifier = Modifier.fillMaxWidth())
            TodoTextButton("Delete", onClick = {}, destructive = true)
            TodoFloatingActionButton("New task", TodoIcons.Add, onClick = {})
        }
    }
}
