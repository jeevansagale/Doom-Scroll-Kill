package com.example.doomscroller.ui.theme

import androidx.compose.foundation.style.MutableStyleState
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.StyleScope
import androidx.compose.foundation.style.StyleStateKey
import androidx.compose.foundation.style.animate
import androidx.compose.foundation.style.border
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.style.contentPaddingHorizontal
import androidx.compose.foundation.style.contentPaddingVertical
import androidx.compose.foundation.style.disabled
import androidx.compose.foundation.style.fillHeight
import androidx.compose.foundation.style.focused
import androidx.compose.foundation.style.hovered
import androidx.compose.foundation.style.pressed
import androidx.compose.foundation.style.scale
import androidx.compose.foundation.style.selected
import androidx.compose.foundation.style.then
import androidx.compose.foundation.style.transformOrigin
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.dp

// Subsystem token bridges for Compose Styles phase
val StyleScope.colors: ColorScheme
    get() = LocalDoomscrollerTokens.currentValue.colorScheme

val StyleScope.semanticColors: DoomscrollerSemanticColors
    get() = LocalDoomscrollerTokens.currentValue.semanticColors

val StyleScope.typography: Typography
    get() = LocalDoomscrollerTokens.currentValue.typography

val StyleScope.shapes: Shapes
    get() = LocalDoomscrollerTokens.currentValue.shapes

// Custom StyleStateKey for tonal surface variations
enum class ExpressiveSurfaceTone {
    Default,
    Tonal,
    Hero,
    Alert,
    Positive,
    Caution
}

val surfaceToneKey = StyleStateKey(ExpressiveSurfaceTone.Default)

var MutableStyleState.surfaceTone: ExpressiveSurfaceTone
    get() = this[surfaceToneKey]
    set(value) {
        this[surfaceToneKey] = value
    }

fun StyleScope.toneTonal(block: () -> Unit) {
    state(surfaceToneKey, block) { key, state -> state[key] == ExpressiveSurfaceTone.Tonal }
}

fun StyleScope.toneHero(block: () -> Unit) {
    state(surfaceToneKey, block) { key, state -> state[key] == ExpressiveSurfaceTone.Hero }
}

fun StyleScope.toneAlert(block: () -> Unit) {
    state(surfaceToneKey, block) { key, state -> state[key] == ExpressiveSurfaceTone.Alert }
}

fun StyleScope.tonePositive(block: () -> Unit) {
    state(surfaceToneKey, block) { key, state -> state[key] == ExpressiveSurfaceTone.Positive }
}

fun StyleScope.toneCaution(block: () -> Unit) {
    state(surfaceToneKey, block) { key, state -> state[key] == ExpressiveSurfaceTone.Caution }
}

// Atomic Styles (Layer 2)
val pillShapeAtomic: Style = Style {
    shape(PillShape)
}

val touchTargetMinHeightAtomic: Style = Style {
    minHeight(48.dp)
}

val iconTouchTargetAtomic: Style = Style {
    minWidth(48.dp)
    minHeight(48.dp)
}

val pressScaleAtomic: Style = Style {
    transformOrigin(TransformOrigin.Center)
    pressed {
        animate(DoomscrollerMotion.pressSpring) {
            scale(0.97f)
        }
    }
}

val subtlePressScaleAtomic: Style = Style {
    transformOrigin(TransformOrigin.Center)
    pressed {
        animate(DoomscrollerMotion.pressSpring) {
            scale(0.985f)
        }
    }
}

val disabledFadeAtomic: Style = Style {
    disabled {
        animate(DoomscrollerMotion.stateColorSpring) {
            alpha(0.48f)
        }
    }
}

// Component Styles (Layer 3)
object DoomscrollerStyles {
    val primaryButtonStyle: Style = pillShapeAtomic then
        touchTargetMinHeightAtomic then
        pressScaleAtomic then
        disabledFadeAtomic then
        Style {
            background(colors.primary)
            contentColor(colors.onPrimary)
            contentPaddingHorizontal(24.dp)
            contentPaddingVertical(12.dp)
            textStyle(typography.labelLarge)
            hovered {
                animate(DoomscrollerMotion.stateColorSpring) {
                    background(colors.primary.copy(alpha = 0.90f))
                }
            }
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(2.dp, colors.secondary)
                }
            }
        }

    val tonalButtonStyle: Style = pillShapeAtomic then
        touchTargetMinHeightAtomic then
        pressScaleAtomic then
        disabledFadeAtomic then
        Style {
            background(colors.secondaryContainer)
            contentColor(colors.onSecondaryContainer)
            contentPaddingHorizontal(24.dp)
            contentPaddingVertical(12.dp)
            textStyle(typography.labelLarge)
            hovered {
                animate(DoomscrollerMotion.stateColorSpring) {
                    background(colors.primaryContainer)
                    contentColor(colors.onPrimaryContainer)
                }
            }
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(2.dp, colors.primary)
                }
            }
        }

    val outlinedButtonStyle: Style = pillShapeAtomic then
        touchTargetMinHeightAtomic then
        pressScaleAtomic then
        disabledFadeAtomic then
        Style {
            background(Color.Transparent)
            border(1.dp, colors.outline)
            contentColor(colors.primary)
            contentPaddingHorizontal(24.dp)
            contentPaddingVertical(12.dp)
            textStyle(typography.labelLarge)
            hovered {
                animate(DoomscrollerMotion.stateColorSpring) {
                    background(colors.surfaceContainerHigh)
                }
            }
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(2.dp, colors.primary)
                }
            }
        }

    val destructiveButtonStyle: Style = pillShapeAtomic then
        touchTargetMinHeightAtomic then
        pressScaleAtomic then
        disabledFadeAtomic then
        Style {
            background(colors.error)
            contentColor(colors.onError)
            contentPaddingHorizontal(24.dp)
            contentPaddingVertical(12.dp)
            textStyle(typography.labelLarge)
            hovered {
                animate(DoomscrollerMotion.stateColorSpring) {
                    background(colors.error.copy(alpha = 0.90f))
                }
            }
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(2.dp, colors.onErrorContainer)
                }
            }
        }

    val cardStyle: Style = subtlePressScaleAtomic then
        Style {
            shape(shapes.large)
            background(colors.surfaceContainerLow)
            contentColor(colors.onSurface)
            border(1.dp, colors.outlineVariant)
            contentPadding(16.dp)
            hovered {
                animate(DoomscrollerMotion.stateColorSpring) {
                    background(colors.surfaceContainer)
                }
            }
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(1.5.dp, colors.primary)
                }
            }
        }

    val tonalCardStyle: Style = subtlePressScaleAtomic then
        Style {
            shape(shapes.large)
            background(colors.surfaceContainer)
            contentColor(colors.onSurface)
            contentPadding(16.dp)
            hovered {
                animate(DoomscrollerMotion.stateColorSpring) {
                    background(colors.surfaceContainerHigh)
                }
            }
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(1.5.dp, colors.primary)
                }
            }
        }

    val heroCardStyle: Style = subtlePressScaleAtomic then
        Style {
            shape(shapes.extraLarge)
            background(colors.primaryContainer)
            contentColor(colors.onPrimaryContainer)
            contentPadding(20.dp)
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(2.dp, colors.primary)
                }
            }
        }

    val alertCardStyle: Style = subtlePressScaleAtomic then
        Style {
            shape(shapes.large)
            background(colors.errorContainer)
            contentColor(colors.onErrorContainer)
            contentPadding(16.dp)
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(2.dp, colors.error)
                }
            }
        }

    val selectableOptionStyle: Style = touchTargetMinHeightAtomic then
        subtlePressScaleAtomic then
        disabledFadeAtomic then
        Style {
            shape(shapes.medium)
            background(colors.surfaceContainerLow)
            contentColor(colors.onSurface)
            border(1.dp, colors.outlineVariant)
            contentPaddingHorizontal(16.dp)
            contentPaddingVertical(14.dp)
            textStyle(typography.bodyLarge)
            selected {
                animate(DoomscrollerMotion.selectionSpring) {
                    background(colors.secondaryContainer)
                    border(1.5.dp, colors.primary)
                    contentColor(colors.onSecondaryContainer)
                }
            }
            hovered {
                animate(DoomscrollerMotion.stateColorSpring) {
                    background(colors.surfaceContainer)
                }
            }
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(2.dp, colors.primary)
                }
            }
        }

    val filterChipStyle: Style = touchTargetMinHeightAtomic then
        subtlePressScaleAtomic then
        disabledFadeAtomic then
        Style {
            shape(shapes.small)
            background(colors.surfaceContainerLow)
            contentColor(colors.onSurfaceVariant)
            border(1.dp, colors.outlineVariant)
            contentPaddingHorizontal(16.dp)
            contentPaddingVertical(10.dp)
            textStyle(typography.labelLarge)
            selected {
                animate(DoomscrollerMotion.selectionSpring) {
                    background(colors.secondaryContainer)
                    border(1.dp, colors.primary)
                    contentColor(colors.onSecondaryContainer)
                }
            }
            hovered {
                animate(DoomscrollerMotion.stateColorSpring) {
                    background(colors.surfaceContainer)
                }
            }
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(2.dp, colors.primary)
                }
            }
        }

    val badgeStyle: Style = Style {
        shape(shapes.extraSmall)
        background(colors.secondaryContainer)
        contentColor(colors.onSecondaryContainer)
        contentPaddingHorizontal(10.dp)
        contentPaddingVertical(4.dp)
        textStyle(typography.labelMedium)
        tonePositive {
            background(semanticColors.positiveContainer)
            contentColor(semanticColors.onPositiveContainer)
        }
        toneCaution {
            background(semanticColors.cautionContainer)
            contentColor(semanticColors.onCautionContainer)
        }
        toneAlert {
            background(colors.errorContainer)
            contentColor(colors.onErrorContainer)
        }
        toneHero {
            background(colors.primaryContainer)
            contentColor(colors.onPrimaryContainer)
        }
    }

    val iconButtonStyle: Style = iconTouchTargetAtomic then
        pillShapeAtomic then
        pressScaleAtomic then
        disabledFadeAtomic then
        Style {
            background(colors.surfaceContainerHigh)
            contentColor(colors.onSurface)
            contentPadding(12.dp)
            hovered {
                animate(DoomscrollerMotion.stateColorSpring) {
                    background(colors.surfaceContainerHighest)
                }
            }
            focused {
                animate(DoomscrollerMotion.stateColorSpring) {
                    border(2.dp, colors.primary)
                }
            }
        }

    val progressTrackStyle: Style = pillShapeAtomic then
        Style {
            background(colors.surfaceContainerHighest)
            clip(true)
            minHeight(10.dp)
        }

    val progressIndicatorStyle: Style = pillShapeAtomic then
        Style {
            background(colors.primary)
            fillHeight()
            toneAlert {
                animate(DoomscrollerMotion.stateColorSpring) {
                    background(colors.error)
                }
            }
        }
}
