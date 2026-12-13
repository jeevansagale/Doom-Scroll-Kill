package com.example.doomscroller.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.style.MutableStyleState
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.rememberUpdatedStyleState
import androidx.compose.foundation.style.styleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.doomscroller.ui.theme.DoomscrollerTheme
import com.example.doomscroller.ui.theme.ExpressiveSurfaceTone
import com.example.doomscroller.ui.theme.colors
import com.example.doomscroller.ui.theme.semanticColors
import com.example.doomscroller.ui.theme.surfaceTone

enum class ExpressiveButtonVariant {
    Primary,
    Tonal,
    Outlined,
    Destructive
}

enum class ExpressiveCardVariant {
    Standard,
    Tonal,
    Hero,
    Alert
}

enum class ExpressiveBadgeTone {
    Neutral,
    Primary,
    Secondary,
    Tertiary,
    Error,
    Positive,
    Caution
}

@Composable
fun ExpressiveText(
    text: String,
    modifier: Modifier = Modifier,
    style: Style = Style,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true
) {
    val styleState = remember { MutableStyleState(null) }
    BasicText(
        text = text,
        modifier = modifier.styleable(styleState, style),
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap
    )
}

@Composable
fun ExpressiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ExpressiveButtonVariant = ExpressiveButtonVariant.Primary,
    style: Style = Style,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val styleState = rememberUpdatedStyleState(resolvedInteractionSource) { state ->
        state.isEnabled = enabled
    }
    val baseStyle = when (variant) {
        ExpressiveButtonVariant.Primary -> DoomscrollerTheme.styles.primaryButtonStyle
        ExpressiveButtonVariant.Tonal -> DoomscrollerTheme.styles.tonalButtonStyle
        ExpressiveButtonVariant.Outlined -> DoomscrollerTheme.styles.outlinedButtonStyle
        ExpressiveButtonVariant.Destructive -> DoomscrollerTheme.styles.destructiveButtonStyle
    }
    val contentColor = when (variant) {
        ExpressiveButtonVariant.Primary -> MaterialTheme.colorScheme.onPrimary
        ExpressiveButtonVariant.Tonal -> MaterialTheme.colorScheme.onSecondaryContainer
        ExpressiveButtonVariant.Outlined -> MaterialTheme.colorScheme.primary
        ExpressiveButtonVariant.Destructive -> MaterialTheme.colorScheme.onError
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier = modifier
                .clickable(
                    onClick = onClick,
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = resolvedInteractionSource,
                    indication = null
                )
                .styleable(styleState, baseStyle, style),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    variant: ExpressiveCardVariant = ExpressiveCardVariant.Standard,
    style: Style = Style,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val styleState = rememberUpdatedStyleState(resolvedInteractionSource) { state ->
        state.isEnabled = enabled
    }
    val baseStyle = when (variant) {
        ExpressiveCardVariant.Standard -> DoomscrollerTheme.styles.cardStyle
        ExpressiveCardVariant.Tonal -> DoomscrollerTheme.styles.tonalCardStyle
        ExpressiveCardVariant.Hero -> DoomscrollerTheme.styles.heroCardStyle
        ExpressiveCardVariant.Alert -> DoomscrollerTheme.styles.alertCardStyle
    }
    val contentColor = when (variant) {
        ExpressiveCardVariant.Standard,
        ExpressiveCardVariant.Tonal -> MaterialTheme.colorScheme.onSurface
        ExpressiveCardVariant.Hero -> MaterialTheme.colorScheme.onPrimaryContainer
        ExpressiveCardVariant.Alert -> MaterialTheme.colorScheme.onErrorContainer
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            onClick = onClick,
            enabled = enabled,
            role = Role.Button,
            interactionSource = resolvedInteractionSource,
            indication = null
        )
    } else {
        Modifier
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            modifier = modifier
                .then(clickModifier)
                .styleable(styleState, baseStyle, style),
            content = content
        )
    }
}

@Composable
fun ExpressiveSelectableCard(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: Style = Style,
    enabled: Boolean = true,
    role: Role = Role.RadioButton,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val styleState = rememberUpdatedStyleState(resolvedInteractionSource) { state ->
        state.isEnabled = enabled
        state.isSelected = selected
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier = modifier
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    enabled = enabled,
                    role = role,
                    interactionSource = resolvedInteractionSource,
                    indication = null
                )
                .styleable(styleState, DoomscrollerTheme.styles.selectableOptionStyle, style),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun ExpressiveFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    style: Style = Style,
    enabled: Boolean = true,
    role: Role = Role.Button,
    leadingIcon: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val styleState = rememberUpdatedStyleState(resolvedInteractionSource) { state ->
        state.isEnabled = enabled
        state.isSelected = selected
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Row(
            modifier = modifier
                .clickable(
                    onClick = onClick,
                    enabled = enabled,
                    role = role,
                    interactionSource = resolvedInteractionSource,
                    indication = null
                )
                .semantics {
                    this.selected = selected
                }
                .styleable(styleState, DoomscrollerTheme.styles.filterChipStyle, style),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            ExpressiveText(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun ExpressiveStatusBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: ExpressiveBadgeTone = ExpressiveBadgeTone.Neutral,
    style: Style = Style
) {
    val styleState = remember { MutableStyleState(null) }
    styleState.surfaceTone = when (tone) {
        ExpressiveBadgeTone.Positive -> ExpressiveSurfaceTone.Positive
        ExpressiveBadgeTone.Caution -> ExpressiveSurfaceTone.Caution
        ExpressiveBadgeTone.Error -> ExpressiveSurfaceTone.Alert
        ExpressiveBadgeTone.Primary -> ExpressiveSurfaceTone.Hero
        ExpressiveBadgeTone.Neutral,
        ExpressiveBadgeTone.Secondary,
        ExpressiveBadgeTone.Tertiary -> ExpressiveSurfaceTone.Default
    }

    val toneStyle = when (tone) {
        ExpressiveBadgeTone.Secondary -> Style {
            background(colors.secondaryContainer)
            contentColor(colors.onSecondaryContainer)
        }
        ExpressiveBadgeTone.Tertiary -> Style {
            background(colors.tertiaryContainer)
            contentColor(colors.onTertiaryContainer)
        }
        ExpressiveBadgeTone.Neutral -> Style {
            background(colors.surfaceContainerHigh)
            contentColor(colors.onSurfaceVariant)
        }
        ExpressiveBadgeTone.Primary -> Style {
            background(colors.primaryContainer)
            contentColor(colors.onPrimaryContainer)
        }
        ExpressiveBadgeTone.Error -> Style {
            background(colors.errorContainer)
            contentColor(colors.onErrorContainer)
        }
        ExpressiveBadgeTone.Positive -> Style {
            background(semanticColors.positiveContainer)
            contentColor(semanticColors.onPositiveContainer)
        }
        ExpressiveBadgeTone.Caution -> Style {
            background(semanticColors.cautionContainer)
            contentColor(semanticColors.onCautionContainer)
        }
    }

    val contentColor = when (tone) {
        ExpressiveBadgeTone.Primary -> MaterialTheme.colorScheme.onPrimaryContainer
        ExpressiveBadgeTone.Secondary -> MaterialTheme.colorScheme.onSecondaryContainer
        ExpressiveBadgeTone.Tertiary -> MaterialTheme.colorScheme.onTertiaryContainer
        ExpressiveBadgeTone.Error -> MaterialTheme.colorScheme.onErrorContainer
        ExpressiveBadgeTone.Positive -> DoomscrollerTheme.semanticColors.onPositiveContainer
        ExpressiveBadgeTone.Caution -> DoomscrollerTheme.semanticColors.onCautionContainer
        ExpressiveBadgeTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(
            modifier = modifier.styleable(
                styleState,
                DoomscrollerTheme.styles.badgeStyle,
                toneStyle,
                style
            ),
            contentAlignment = Alignment.Center
        ) {
            ExpressiveText(
                text = text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ExpressiveProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    isWarning: Boolean = false,
    style: Style = Style
) {
    val clampedProgress = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "expressive_progress"
    )
    val trackState = remember { MutableStyleState(null) }
    val indicatorState = remember { MutableStyleState(null) }
    indicatorState.surfaceTone = if (isWarning) {
        ExpressiveSurfaceTone.Alert
    } else {
        ExpressiveSurfaceTone.Default
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .styleable(trackState, DoomscrollerTheme.styles.progressTrackStyle, style)
    ) {
        if (animatedProgress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .styleable(indicatorState, DoomscrollerTheme.styles.progressIndicatorStyle)
            )
        }
    }
}

@Composable
fun ExpressiveIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: Style = Style,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val styleState = rememberUpdatedStyleState(resolvedInteractionSource) { state ->
        state.isEnabled = enabled
    }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Box(
            modifier = modifier
                .clickable(
                    onClick = onClick,
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = resolvedInteractionSource,
                    indication = null
                )
                .styleable(styleState, DoomscrollerTheme.styles.iconButtonStyle, style),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
