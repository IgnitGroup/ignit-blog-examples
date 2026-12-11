package com.ignitgroup.todoapp.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Raw palette. Screens never use these directly; they go through [TodoTheme.colors] or [TodoTheme.extendedColors]. */
internal object TodoPalette {
    val Indigo50 = Color(0xFFEEF2FF)
    val Indigo100 = Color(0xFFE0E7FF)
    val Indigo300 = Color(0xFFA5B4FC)
    val Indigo600 = Color(0xFF4F46E5)
    val Indigo800 = Color(0xFF3730A3)
    val Indigo950 = Color(0xFF1E1B4B)

    val Teal100 = Color(0xFFCCFBF1)
    val Teal300 = Color(0xFF5EEAD4)
    val Teal700 = Color(0xFF0F766E)
    val Teal800 = Color(0xFF115E59)
    val Teal950 = Color(0xFF042F2E)

    val Amber100 = Color(0xFFFEF3C7)
    val Amber300 = Color(0xFFFCD34D)
    val Amber400 = Color(0xFFFBBF24)
    val Amber600 = Color(0xFFD97706)
    val Amber700 = Color(0xFFB45309)
    val Amber800 = Color(0xFF92400E)
    val Amber950 = Color(0xFF451A03)

    val Red100 = Color(0xFFFEE2E2)
    val Red400 = Color(0xFFF87171)
    val Red600 = Color(0xFFDC2626)
    val Red900 = Color(0xFF7F1D1D)
    val Red950 = Color(0xFF450A0A)

    val Green400 = Color(0xFF4ADE80)
    val Green600 = Color(0xFF16A34A)

    val Neutral0 = Color(0xFFFFFFFF)
    val Neutral25 = Color(0xFFF6F7FB)
    val Neutral50 = Color(0xFFF0F1F6)
    val Neutral100 = Color(0xFFEAEBF2)
    val Neutral150 = Color(0xFFE3E5ED)
    val Neutral200 = Color(0xFFE5E7EB)
    val Neutral300 = Color(0xFFD1D5DB)
    val Neutral400 = Color(0xFF9CA3AF)
    val Neutral600 = Color(0xFF4B5563)
    val Neutral700 = Color(0xFF374151)
    val Neutral800 = Color(0xFF1F2937)
    val Neutral850 = Color(0xFF262A34)
    val Neutral870 = Color(0xFF1E222B)
    val Neutral900 = Color(0xFF171A22)
    val Neutral920 = Color(0xFF13161D)
    val Neutral950 = Color(0xFF111827)
    val Neutral975 = Color(0xFF0B0D12)
    val Neutral1000 = Color(0xFF07080C)
}

internal val LightColorScheme = lightColorScheme(
    primary = TodoPalette.Indigo600,
    onPrimary = TodoPalette.Neutral0,
    primaryContainer = TodoPalette.Indigo100,
    onPrimaryContainer = TodoPalette.Indigo950,
    inversePrimary = TodoPalette.Indigo300,
    secondary = TodoPalette.Teal700,
    onSecondary = TodoPalette.Neutral0,
    secondaryContainer = TodoPalette.Teal100,
    onSecondaryContainer = TodoPalette.Teal950,
    tertiary = TodoPalette.Amber700,
    onTertiary = TodoPalette.Neutral0,
    tertiaryContainer = TodoPalette.Amber100,
    onTertiaryContainer = TodoPalette.Amber950,
    error = TodoPalette.Red600,
    onError = TodoPalette.Neutral0,
    errorContainer = TodoPalette.Red100,
    onErrorContainer = TodoPalette.Red900,
    background = TodoPalette.Neutral25,
    onBackground = TodoPalette.Neutral950,
    surface = TodoPalette.Neutral25,
    onSurface = TodoPalette.Neutral950,
    surfaceVariant = TodoPalette.Neutral200,
    onSurfaceVariant = TodoPalette.Neutral600,
    surfaceTint = TodoPalette.Indigo600,
    inverseSurface = TodoPalette.Neutral800,
    inverseOnSurface = TodoPalette.Neutral25,
    outline = TodoPalette.Neutral300,
    outlineVariant = TodoPalette.Neutral200,
    surfaceContainerLowest = TodoPalette.Neutral0,
    surfaceContainerLow = TodoPalette.Neutral0,
    surfaceContainer = TodoPalette.Neutral50,
    surfaceContainerHigh = TodoPalette.Neutral100,
    surfaceContainerHighest = TodoPalette.Neutral150,
)

internal val DarkColorScheme = darkColorScheme(
    primary = TodoPalette.Indigo300,
    onPrimary = TodoPalette.Indigo950,
    primaryContainer = TodoPalette.Indigo800,
    onPrimaryContainer = TodoPalette.Indigo100,
    inversePrimary = TodoPalette.Indigo600,
    secondary = TodoPalette.Teal300,
    onSecondary = TodoPalette.Teal950,
    secondaryContainer = TodoPalette.Teal800,
    onSecondaryContainer = TodoPalette.Teal100,
    tertiary = TodoPalette.Amber300,
    onTertiary = TodoPalette.Amber950,
    tertiaryContainer = TodoPalette.Amber800,
    onTertiaryContainer = TodoPalette.Amber100,
    error = TodoPalette.Red400,
    onError = TodoPalette.Red950,
    errorContainer = TodoPalette.Red900,
    onErrorContainer = TodoPalette.Red100,
    background = TodoPalette.Neutral975,
    onBackground = TodoPalette.Neutral200,
    surface = TodoPalette.Neutral975,
    onSurface = TodoPalette.Neutral200,
    surfaceVariant = TodoPalette.Neutral800,
    onSurfaceVariant = TodoPalette.Neutral400,
    surfaceTint = TodoPalette.Indigo300,
    inverseSurface = TodoPalette.Neutral200,
    inverseOnSurface = TodoPalette.Neutral950,
    outline = TodoPalette.Neutral700,
    outlineVariant = TodoPalette.Neutral800,
    surfaceContainerLowest = TodoPalette.Neutral1000,
    surfaceContainerLow = TodoPalette.Neutral920,
    surfaceContainer = TodoPalette.Neutral900,
    surfaceContainerHigh = TodoPalette.Neutral870,
    surfaceContainerHighest = TodoPalette.Neutral850,
)

/** Semantic colors that Material's [androidx.compose.material3.ColorScheme] has no slot for. */
@Immutable
data class TodoExtendedColors(
    val card: Color,
    val priorityHigh: Color,
    val priorityMedium: Color,
    val priorityLow: Color,
    val success: Color,
    val overdue: Color,
)

internal val LightExtendedColors = TodoExtendedColors(
    card = TodoPalette.Neutral0,
    priorityHigh = TodoPalette.Red600,
    priorityMedium = TodoPalette.Amber600,
    priorityLow = TodoPalette.Green600,
    success = TodoPalette.Green600,
    overdue = TodoPalette.Red600,
)

internal val DarkExtendedColors = TodoExtendedColors(
    card = TodoPalette.Neutral900,
    priorityHigh = TodoPalette.Red400,
    priorityMedium = TodoPalette.Amber400,
    priorityLow = TodoPalette.Green400,
    success = TodoPalette.Green400,
    overdue = TodoPalette.Red400,
)

internal val LocalTodoExtendedColors = staticCompositionLocalOf { LightExtendedColors }
