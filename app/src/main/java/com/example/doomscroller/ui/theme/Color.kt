package com.example.doomscroller.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light expressive fallback tokens (Android 9–11 or when dynamic color is disabled)
private val LightPrimary = Color(0xFF3454B4)
private val LightOnPrimary = Color(0xFFFFFFFF)
private val LightPrimaryContainer = Color(0xFFDCE2FF)
private val LightOnPrimaryContainer = Color(0xFF00164E)

private val LightSecondary = Color(0xFF535E78)
private val LightOnSecondary = Color(0xFFFFFFFF)
private val LightSecondaryContainer = Color(0xFFD9E2F9)
private val LightOnSecondaryContainer = Color(0xFF101B32)

private val LightTertiary = Color(0xFF7D5700)
private val LightOnTertiary = Color(0xFFFFFFFF)
private val LightTertiaryContainer = Color(0xFFFEE0A7)
private val LightOnTertiaryContainer = Color(0xFF271900)

private val LightError = Color(0xFFB3261E)
private val LightOnError = Color(0xFFFFFFFF)
private val LightErrorContainer = Color(0xFFF9DEDC)
private val LightOnErrorContainer = Color(0xFF410E0B)

private val LightBackground = Color(0xFFFAF9F6)
private val LightOnBackground = Color(0xFF1A1B20)
private val LightSurface = Color(0xFFFAF9F6)
private val LightOnSurface = Color(0xFF1A1B20)
private val LightSurfaceVariant = Color(0xFFE3E2EC)
private val LightOnSurfaceVariant = Color(0xFF45464F)
private val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
private val LightSurfaceContainerLow = Color(0xFFF4F2EE)
private val LightSurfaceContainer = Color(0xFFEEECE6)
private val LightSurfaceContainerHigh = Color(0xFFE8E6DF)
private val LightSurfaceContainerHighest = Color(0xFFE2DFD7)
private val LightOutline = Color(0xFF757780)
private val LightOutlineVariant = Color(0xFFC5C5D0)

// Dark expressive fallback tokens
private val DarkPrimary = Color(0xFFB6C4FF)
private val DarkOnPrimary = Color(0xFF09287E)
private val DarkPrimaryContainer = Color(0xFF1F3E9B)
private val DarkOnPrimaryContainer = Color(0xFFDCE2FF)

private val DarkSecondary = Color(0xFFBCC6DC)
private val DarkOnSecondary = Color(0xFF263047)
private val DarkSecondaryContainer = Color(0xFF3C475F)
private val DarkOnSecondaryContainer = Color(0xFFD9E2F9)

private val DarkTertiary = Color(0xFFF6C05B)
private val DarkOnTertiary = Color(0xFF422C00)
private val DarkTertiaryContainer = Color(0xFF5F4100)
private val DarkOnTertiaryContainer = Color(0xFFFEE0A7)

private val DarkError = Color(0xFFF2B8B5)
private val DarkOnError = Color(0xFF601410)
private val DarkErrorContainer = Color(0xFF8C1D18)
private val DarkOnErrorContainer = Color(0xFFF9DEDC)

private val DarkBackground = Color(0xFF121318)
private val DarkOnBackground = Color(0xFFE4E2E7)
private val DarkSurface = Color(0xFF121318)
private val DarkOnSurface = Color(0xFFE4E2E7)
private val DarkSurfaceVariant = Color(0xFF45464F)
private val DarkOnSurfaceVariant = Color(0xFFC5C6D0)
private val DarkSurfaceContainerLowest = Color(0xFF0D0E12)
private val DarkSurfaceContainerLow = Color(0xFF1A1C22)
private val DarkSurfaceContainer = Color(0xFF1E2027)
private val DarkSurfaceContainerHigh = Color(0xFF292B33)
private val DarkSurfaceContainerHighest = Color(0xFF34363F)
private val DarkOutline = Color(0xFF8F909A)
private val DarkOutlineVariant = Color(0xFF45464F)

val ExpressiveLightColorScheme: ColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

val ExpressiveDarkColorScheme: ColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

@Immutable
data class DoomscrollerSemanticColors(
    val positiveContainer: Color,
    val onPositiveContainer: Color,
    val cautionContainer: Color,
    val onCautionContainer: Color
)

val LightDoomscrollerSemanticColors = DoomscrollerSemanticColors(
    positiveContainer = Color(0xFFD2F1DF),
    onPositiveContainer = Color(0xFF0B3822),
    cautionContainer = Color(0xFFFCE6B8),
    onCautionContainer = Color(0xFF3A2500)
)

val DarkDoomscrollerSemanticColors = DoomscrollerSemanticColors(
    positiveContainer = Color(0xFF164A30),
    onPositiveContainer = Color(0xFFC4F0D6),
    cautionContainer = Color(0xFF543900),
    onCautionContainer = Color(0xFFFEE0A7)
)
