package com.ignitgroup.todoapp.core.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.ignitgroup.todoapp.core.designsystem.icon.TodoIcons
import com.ignitgroup.todoapp.core.designsystem.theme.TodoTheme

/**
 * Top app bar. Pass [onNavigationClick] to show a navigation icon (back arrow by default).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onNavigationClick: (() -> Unit)? = null,
    navigationIcon: ImageVector = TodoIcons.ArrowBack,
    navigationContentDescription: String? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = TodoTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier,
        navigationIcon = {
            if (onNavigationClick != null) {
                IconButton(onClick = onNavigationClick) {
                    Icon(imageVector = navigationIcon, contentDescription = navigationContentDescription)
                }
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = TodoTheme.colors.background,
            scrolledContainerColor = TodoTheme.colors.surfaceContainer,
        ),
    )
}

/** Icon-only action for [TodoTopAppBar]. */
@Composable
fun TodoTopAppBarAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun TodoTopAppBarPreview() {
    TodoTheme {
        TodoTopAppBar(
            title = "Task details",
            onNavigationClick = {},
            actions = { TodoTopAppBarAction(TodoIcons.Edit, "Edit", onClick = {}) },
        )
    }
}
