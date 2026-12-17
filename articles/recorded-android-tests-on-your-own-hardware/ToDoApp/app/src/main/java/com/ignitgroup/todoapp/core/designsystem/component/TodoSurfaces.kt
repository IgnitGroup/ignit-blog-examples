package com.ignitgroup.todoapp.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ignitgroup.todoapp.core.designsystem.icon.TodoIcons
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme

/** Card container with a hairline border. Clickable when [onClick] is set. */
@Composable
fun TodoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = TodoTheme.shapes.medium
    val color = TodoTheme.extendedColors.card
    val border = BorderStroke(1.dp, TodoTheme.colors.outlineVariant)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = shape, color = color, border = border) {
            Column(content = content)
        }
    } else {
        Surface(modifier = modifier, shape = shape, color = color, border = border) {
            Column(content = content)
        }
    }
}

/** Small pill label, e.g. for priority or due date. */
@Composable
fun TodoTag(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = 0.12f),
        contentColor = color,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = TodoTheme.spacing.sm, vertical = TodoTheme.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TodoTheme.spacing.xs),
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(text = text, style = TodoTheme.typography.labelMedium)
        }
    }
}

/** Centered illustration, title and message for empty or missing content. */
@Composable
fun TodoEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.padding(horizontal = TodoTheme.spacing.xxl, vertical = TodoTheme.spacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .padding(TodoTheme.spacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            Surface(shape = CircleShape, color = TodoTheme.colors.primaryContainer, modifier = Modifier.fillMaxSize()) {}
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TodoTheme.colors.primary,
                modifier = Modifier.size(44.dp),
            )
        }
        Spacer(Modifier.height(TodoTheme.spacing.xl))
        Text(
            text = title,
            style = TodoTheme.typography.titleLarge,
            color = TodoTheme.colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(TodoTheme.spacing.sm))
        Text(
            text = message,
            style = TodoTheme.typography.bodyMedium,
            color = TodoTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(TodoTheme.spacing.xl))
            action()
        }
    }
}

@Composable
fun TodoLoadingIndicator(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = TodoTheme.colors.primary)
    }
}

@Preview(showBackground = true)
@Composable
private fun TodoSurfacesPreview() {
    TodoTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TodoCard(modifier = Modifier.fillMaxWidth()) {
                Text("Card content", modifier = Modifier.padding(16.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TodoTag("High", TodoTheme.extendedColors.priorityHigh, icon = TodoIcons.Flag)
                TodoTag("Tomorrow", TodoTheme.colors.onSurfaceVariant, icon = TodoIcons.Calendar)
            }
            TodoEmptyState(icon = TodoIcons.TaskAlt, title = "All done", message = "Nothing left to do.")
        }
    }
}
