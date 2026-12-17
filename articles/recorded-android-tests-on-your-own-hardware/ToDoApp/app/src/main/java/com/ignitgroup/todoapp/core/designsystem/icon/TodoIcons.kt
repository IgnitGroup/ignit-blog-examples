package com.ignitgroup.todoapp.core.designsystem.icon

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.ignitgroup.todoapp.R

/** App icon set, backed by Material Symbols vector drawables in `res/drawable`. */
object TodoIcons {
    val Add: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_add)
    val ArrowBack: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_arrow_back)
    val Calendar: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_calendar)
    val Check: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_check)
    val ClearAll: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_clear_all)
    val Close: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_close)
    val Delete: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_delete)
    val Edit: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_edit)
    val Flag: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_flag)
    val MoreVert: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_more_vert)
    val TaskAlt: ImageVector @Composable get() = ImageVector.vectorResource(R.drawable.ic_task_alt)
}
