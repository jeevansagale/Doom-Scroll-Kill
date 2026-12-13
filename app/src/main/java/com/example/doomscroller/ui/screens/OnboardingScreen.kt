package com.example.doomscroller.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.doomscroller.R
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.colors
import com.example.doomscroller.ui.theme.shapes
import com.example.doomscroller.ui.theme.typography

@Composable
fun OnboardingScreen(
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ExpressiveCard(
                variant = ExpressiveCardVariant.Tonal,
                style = Style {
                    shape(shapes.extraLarge)
                    contentPadding(16.dp)
                }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "Doomscroller logo",
                    modifier = Modifier
                        .size(104.dp)
                        .clip(MaterialTheme.shapes.large)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            ExpressiveCard(
                variant = ExpressiveCardVariant.Hero,
                modifier = Modifier.fillMaxWidth(),
                style = Style {
                    contentPadding(24.dp)
                }
            ) {
                ExpressiveStatusBadge(
                    text = "Mindful limits",
                    tone = ExpressiveBadgeTone.Secondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                ExpressiveText(
                    text = "Doomscroller",
                    style = Style {
                        textStyle(typography.displayMedium)
                        contentColor(colors.onPrimaryContainer)
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                ExpressiveText(
                    text = "Focus with intention",
                    style = Style {
                        textStyle(typography.titleMedium)
                        contentColor(colors.onPrimaryContainer.copy(alpha = 0.85f))
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                ExpressiveText(
                    text = "Choose the apps you want to limit and set clear daily boundaries. " +
                        "When reminders are repeatedly ignored, a calm cooldown and short learning step help you pause. " +
                        "Use the time you reclaim to save and revisit what matters.",
                    style = Style {
                        textStyle(typography.bodyLarge)
                        contentColor(colors.onPrimaryContainer)
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            ExpressiveCard(
                variant = ExpressiveCardVariant.Tonal,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    ExpressiveText(
                        text = "Your usage stats and saved notes remain private on this device.",
                        style = Style {
                            textStyle(typography.bodyMedium)
                            contentColor(colors.onSurfaceVariant)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    ExpressiveText(
                        text = "Clear daily quotas, non-shaming reminders, and deliberate exits.",
                        style = Style {
                            textStyle(typography.bodyMedium)
                            contentColor(colors.onSurfaceVariant)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            ExpressiveButton(
                onClick = onContinueClick,
                variant = ExpressiveButtonVariant.Primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                ExpressiveText(text = "Begin setup")
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
