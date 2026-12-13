package com.example.doomscroller.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.foundation.ComposeFoundationFlags
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.style.MutableStyleState
import androidx.compose.foundation.style.Style
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAndStyleContractTest {

    private fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertContrastAtLeast(
        label: String,
        foreground: Color,
        background: Color,
        minimumRatio: Double = 4.5
    ) {
        val ratio = contrastRatio(foreground, background)
        assertTrue(
            "$label contrast ratio was %.2f:1, expected >= %.2f:1".format(ratio, minimumRatio),
            ratio >= minimumRatio
        )
    }

    private fun assertSchemeContrasts(schemeName: String, scheme: ColorScheme) {
        assertContrastAtLeast("$schemeName onPrimary/primary", scheme.onPrimary, scheme.primary)
        assertContrastAtLeast(
            "$schemeName onPrimaryContainer/primaryContainer",
            scheme.onPrimaryContainer,
            scheme.primaryContainer
        )
        assertContrastAtLeast("$schemeName onSecondary/secondary", scheme.onSecondary, scheme.secondary)
        assertContrastAtLeast(
            "$schemeName onSecondaryContainer/secondaryContainer",
            scheme.onSecondaryContainer,
            scheme.secondaryContainer
        )
        assertContrastAtLeast("$schemeName onTertiary/tertiary", scheme.onTertiary, scheme.tertiary)
        assertContrastAtLeast(
            "$schemeName onTertiaryContainer/tertiaryContainer",
            scheme.onTertiaryContainer,
            scheme.tertiaryContainer
        )
        assertContrastAtLeast("$schemeName onSurface/surface", scheme.onSurface, scheme.surface)
        assertContrastAtLeast(
            "$schemeName onSurface/surfaceContainerLow",
            scheme.onSurface,
            scheme.surfaceContainerLow
        )
        assertContrastAtLeast(
            "$schemeName onSurface/surfaceContainerHighest",
            scheme.onSurface,
            scheme.surfaceContainerHighest
        )
        assertContrastAtLeast(
            "$schemeName onSurfaceVariant/surface",
            scheme.onSurfaceVariant,
            scheme.surface
        )
        assertContrastAtLeast("$schemeName onError/error", scheme.onError, scheme.error)
        assertContrastAtLeast(
            "$schemeName onErrorContainer/errorContainer",
            scheme.onErrorContainer,
            scheme.errorContainer
        )
    }

    @Test
    fun color_schemes_preserve_wcag_aa_contrast_and_distinct_light_dark_roles() {
        assertSchemeContrasts("ExpressiveLight", ExpressiveLightColorScheme)
        assertSchemeContrasts("ExpressiveDark", ExpressiveDarkColorScheme)

        assertContrastAtLeast(
            "Light positive semantic pairing",
            LightDoomscrollerSemanticColors.onPositiveContainer,
            LightDoomscrollerSemanticColors.positiveContainer
        )
        assertContrastAtLeast(
            "Light caution semantic pairing",
            LightDoomscrollerSemanticColors.onCautionContainer,
            LightDoomscrollerSemanticColors.cautionContainer
        )
        assertContrastAtLeast(
            "Dark positive semantic pairing",
            DarkDoomscrollerSemanticColors.onPositiveContainer,
            DarkDoomscrollerSemanticColors.positiveContainer
        )
        assertContrastAtLeast(
            "Dark caution semantic pairing",
            DarkDoomscrollerSemanticColors.onCautionContainer,
            DarkDoomscrollerSemanticColors.cautionContainer
        )

        assertNotEquals(ExpressiveLightColorScheme.surface, ExpressiveDarkColorScheme.surface)
        assertNotEquals(ExpressiveLightColorScheme.primary, ExpressiveDarkColorScheme.primary)
        assertNotEquals(
            ExpressiveLightColorScheme.primaryContainer,
            ExpressiveDarkColorScheme.primaryContainer
        )
        assertNotEquals(ExpressiveLightColorScheme.onSurface, ExpressiveDarkColorScheme.onSurface)
    }

    @Test
    fun color_schemes_follow_tonal_surface_hierarchy() {
        val lightLuminances = listOf(
            relativeLuminance(ExpressiveLightColorScheme.surfaceContainerLowest),
            relativeLuminance(ExpressiveLightColorScheme.surface),
            relativeLuminance(ExpressiveLightColorScheme.surfaceContainerLow),
            relativeLuminance(ExpressiveLightColorScheme.surfaceContainer),
            relativeLuminance(ExpressiveLightColorScheme.surfaceContainerHigh),
            relativeLuminance(ExpressiveLightColorScheme.surfaceContainerHighest)
        )
        for (i in 0 until lightLuminances.lastIndex) {
            assertTrue(
                "Light surface hierarchy expected descending luminance at step $i: $lightLuminances",
                lightLuminances[i] >= lightLuminances[i + 1]
            )
        }

        val darkLuminances = listOf(
            relativeLuminance(ExpressiveDarkColorScheme.surfaceContainerLowest),
            relativeLuminance(ExpressiveDarkColorScheme.surface),
            relativeLuminance(ExpressiveDarkColorScheme.surfaceContainerLow),
            relativeLuminance(ExpressiveDarkColorScheme.surfaceContainer),
            relativeLuminance(ExpressiveDarkColorScheme.surfaceContainerHigh),
            relativeLuminance(ExpressiveDarkColorScheme.surfaceContainerHighest)
        )
        for (i in 0 until darkLuminances.lastIndex) {
            assertTrue(
                "Dark surface hierarchy expected ascending luminance at step $i: $darkLuminances",
                darkLuminances[i] <= darkLuminances[i + 1]
            )
        }
    }

    private fun resolveUniformCornerPx(shape: CornerBasedShape): Float {
        val density = Density(1f)
        val size = Size(1000f, 1000f)
        val tl = shape.topStart.toPx(size, density)
        val tr = shape.topEnd.toPx(size, density)
        val br = shape.bottomEnd.toPx(size, density)
        val bl = shape.bottomStart.toPx(size, density)
        assertEquals(tl, tr, 0.001f)
        assertEquals(tl, br, 0.001f)
        assertEquals(tl, bl, 0.001f)
        return tl
    }

    @Test
    fun expressive_shapes_are_strictly_rounded_and_monotonically_ordered() {
        val orderedShapes = listOf(
            "extraSmall" to ExpressiveShapes.extraSmall,
            "small" to ExpressiveShapes.small,
            "medium" to ExpressiveShapes.medium,
            "large" to ExpressiveShapes.large,
            "largeIncreased" to ExpressiveShapes.largeIncreased,
            "extraLarge" to ExpressiveShapes.extraLarge,
            "extraLargeIncreased" to ExpressiveShapes.extraLargeIncreased,
            "extraExtraLarge" to ExpressiveShapes.extraExtraLarge
        )

        val resolvedSizes = orderedShapes.map { (name, shape) ->
            val px = resolveUniformCornerPx(shape)
            assertTrue("$name corner radius must be > 0.dp (got $px)", px > 0f)
            name to px
        }

        for (i in 0 until resolvedSizes.lastIndex) {
            val (currName, currPx) = resolvedSizes[i]
            val (nextName, nextPx) = resolvedSizes[i + 1]
            assertTrue(
                "Expected $currName ($currPx) < $nextName ($nextPx)",
                currPx < nextPx
            )
        }

        val density = Density(1f)
        val widePill = Size(240f, 48f)
        val squarePill = Size(64f, 64f)
        assertEquals(24f, PillShape.topStart.toPx(widePill, density), 0.001f)
        assertEquals(24f, PillShape.bottomEnd.toPx(widePill, density), 0.001f)
        assertEquals(32f, PillShape.topStart.toPx(squarePill, density), 0.001f)
        assertEquals(32f, PillShape.bottomStart.toPx(squarePill, density), 0.001f)
    }

    @Test
    fun expressive_typography_maintains_distinct_scale_hierarchy() {
        val t = ExpressiveTypography

        assertTrue(t.displayLarge.fontSize > t.displayMedium.fontSize)
        assertTrue(t.displayMedium.fontSize > t.headlineMedium.fontSize)
        assertTrue(t.headlineMedium.fontSize > t.headlineSmall.fontSize)
        assertTrue(t.headlineSmall.fontSize > t.titleLarge.fontSize)
        assertTrue(t.titleLarge.fontSize > t.titleMedium.fontSize)
        assertTrue(t.titleMedium.fontSize >= t.bodyLarge.fontSize)
        assertTrue(t.bodyLarge.fontSize > t.bodyMedium.fontSize)
        assertTrue(t.bodyMedium.fontSize > t.bodySmall.fontSize)

        assertTrue(t.labelLarge.fontSize > t.labelMedium.fontSize)
        assertTrue(t.labelMedium.fontSize > t.labelSmall.fontSize)

        val allStyles = listOf(
            t.displayLarge,
            t.displayMedium,
            t.headlineMedium,
            t.headlineSmall,
            t.titleLarge,
            t.titleMedium,
            t.bodyLarge,
            t.bodyMedium,
            t.bodySmall,
            t.labelLarge,
            t.labelMedium,
            t.labelSmall
        )
        allStyles.forEach { style ->
            assertTrue(style.lineHeight >= style.fontSize)
            assertTrue(style.letterSpacing <= 0.5.sp)
        }
    }

    @Test
    fun doomscroller_motion_exposes_expressive_scheme_and_spring_specs() {
        assertNotNull(DoomscrollerMotion.expressiveness)

        assertEquals(Spring.DampingRatioMediumBouncy, DoomscrollerMotion.pressSpring.dampingRatio, 0.0001f)
        assertEquals(Spring.StiffnessMedium, DoomscrollerMotion.pressSpring.stiffness, 0.0001f)

        assertEquals(Spring.DampingRatioLowBouncy, DoomscrollerMotion.selectionSpring.dampingRatio, 0.0001f)
        assertEquals(Spring.StiffnessMediumLow, DoomscrollerMotion.selectionSpring.stiffness, 0.0001f)

        assertEquals(Spring.DampingRatioNoBouncy, DoomscrollerMotion.stateColorSpring.dampingRatio, 0.0001f)
        assertEquals(Spring.StiffnessMedium, DoomscrollerMotion.stateColorSpring.stiffness, 0.0001f)
    }

    @Test
    fun component_styles_surface_tone_key_and_inherited_text_flag_contracts_hold() {
        assertSame(DoomscrollerStyles, DoomscrollerTheme.styles)

        val componentStyles = listOf(
            DoomscrollerTheme.styles.primaryButtonStyle,
            DoomscrollerTheme.styles.tonalButtonStyle,
            DoomscrollerTheme.styles.outlinedButtonStyle,
            DoomscrollerTheme.styles.destructiveButtonStyle,
            DoomscrollerTheme.styles.cardStyle,
            DoomscrollerTheme.styles.tonalCardStyle,
            DoomscrollerTheme.styles.heroCardStyle,
            DoomscrollerTheme.styles.alertCardStyle,
            DoomscrollerTheme.styles.selectableOptionStyle,
            DoomscrollerTheme.styles.filterChipStyle,
            DoomscrollerTheme.styles.badgeStyle,
            DoomscrollerTheme.styles.iconButtonStyle,
            DoomscrollerTheme.styles.progressTrackStyle,
            DoomscrollerTheme.styles.progressIndicatorStyle
        )
        componentStyles.forEach { style ->
            assertNotNull(style)
            assertNotEquals(Style, style)
        }

        val state = MutableStyleState(null)
        assertEquals(ExpressiveSurfaceTone.Default, state[surfaceToneKey])
        assertEquals(ExpressiveSurfaceTone.Default, state.surfaceTone)

        ExpressiveSurfaceTone.entries.forEach { tone ->
            state.surfaceTone = tone
            assertEquals(tone, state[surfaceToneKey])
        }

        val defaultTokens = DoomscrollerTokens()
        assertEquals(ExpressiveLightColorScheme, defaultTokens.colorScheme)
        assertEquals(ExpressiveTypography, defaultTokens.typography)
        assertEquals(ExpressiveShapes, defaultTokens.shapes)
        assertSame(DoomscrollerMotion.expressiveness, defaultTokens.motionScheme)
        assertEquals(LightDoomscrollerSemanticColors, defaultTokens.semanticColors)

        val previousFlag = ComposeFoundationFlags.isInheritedTextStyleEnabled
        try {
            ComposeFoundationFlags.isInheritedTextStyleEnabled = true
            assertTrue(ComposeFoundationFlags.isInheritedTextStyleEnabled)
        } finally {
            ComposeFoundationFlags.isInheritedTextStyleEnabled = previousFlag
        }
    }
}
