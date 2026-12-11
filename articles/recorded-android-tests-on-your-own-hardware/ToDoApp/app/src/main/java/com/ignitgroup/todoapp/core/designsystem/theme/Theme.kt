package com.ignitgroup.todoapp.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext

/**
 * App theme. Brand colors are used by default; [dynamicColor] opts into Material You
 * wallpaper colors (minSdk is 31, so always available) while keeping the extended (priority/status) colors.
 */
@Composable
fun TodoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalTodoExtendedColors provides extendedColors,
        LocalTodoSpacing provides TodoSpacing(),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TodoTypography,
            shapes = TodoShapes,
            content = content,
        )
    }
}

/** Single entry point for design tokens, e.g. `TodoTheme.spacing.lg`. */
object TodoTheme {
    val colors: ColorScheme
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme

    val extendedColors: TodoExtendedColors
        @Composable @ReadOnlyComposable get() = LocalTodoExtendedColors.current

    val typography: Typography
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography

    val shapes: Shapes
        @Composable @ReadOnlyComposable get() = MaterialTheme.shapes

    val spacing: TodoSpacing
        @Composable @ReadOnlyComposable get() = LocalTodoSpacing.current
}
