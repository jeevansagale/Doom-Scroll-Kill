package com.example.doomscroller.ui.theme

import android.os.Build
import androidx.compose.foundation.ComposeFoundationFlags
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

@Immutable
data class DoomscrollerTokens(
    val colorScheme: ColorScheme = ExpressiveLightColorScheme,
    val typography: Typography = ExpressiveTypography,
    val shapes: Shapes = ExpressiveShapes,
    val motionScheme: MotionScheme = DoomscrollerMotion.expressiveness,
    val semanticColors: DoomscrollerSemanticColors = LightDoomscrollerSemanticColors
)

val LocalDoomscrollerTokens = staticCompositionLocalOf { DoomscrollerTokens() }

@Immutable
class DoomscrollerTheme private constructor() {
    companion object {
        val styles: DoomscrollerStyles = DoomscrollerStyles

        val colors: ColorScheme
            @Composable @ReadOnlyComposable
            get() = LocalDoomscrollerTokens.current.colorScheme

        val semanticColors: DoomscrollerSemanticColors
            @Composable @ReadOnlyComposable
            get() = LocalDoomscrollerTokens.current.semanticColors

        val typography: Typography
            @Composable @ReadOnlyComposable
            get() = LocalDoomscrollerTokens.current.typography

        val shapes: Shapes
            @Composable @ReadOnlyComposable
            get() = LocalDoomscrollerTokens.current.shapes
    }
}

@Composable
fun DoomscrollerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    ComposeFoundationFlags.isInheritedTextStyleEnabled = true

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ExpressiveDarkColorScheme
        else -> ExpressiveLightColorScheme
    }
    val semanticColors = if (darkTheme) {
        DarkDoomscrollerSemanticColors
    } else {
        LightDoomscrollerSemanticColors
    }

    val tokens = DoomscrollerTokens(
        colorScheme = colorScheme,
        typography = ExpressiveTypography,
        shapes = ExpressiveShapes,
        motionScheme = DoomscrollerMotion.expressiveness,
        semanticColors = semanticColors
    )

    CompositionLocalProvider(LocalDoomscrollerTokens provides tokens) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = DoomscrollerMotion.expressiveness,
            shapes = ExpressiveShapes,
            typography = ExpressiveTypography,
            content = content
        )
    }
}
