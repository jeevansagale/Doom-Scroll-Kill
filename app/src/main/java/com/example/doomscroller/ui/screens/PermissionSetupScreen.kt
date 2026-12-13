package com.example.doomscroller.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.DoomscrollerTheme
import com.example.doomscroller.ui.theme.colors
import com.example.doomscroller.ui.theme.semanticColors
import com.example.doomscroller.ui.theme.shapes
import com.example.doomscroller.ui.theme.typography

@Composable
fun PermissionSetupScreen(
    hasUsageAccess: Boolean = false,
    hasNotificationPermission: Boolean = false,
    onUsageAccessClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onRefreshPermissions: () -> Unit = {},
    onContinueClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val motionScheme = MaterialTheme.motionScheme
    val effectsSpec = motionScheme.defaultEffectsSpec<Float>()

    // Recheck system authorization state dynamically every time the screen resumes (e.g. returning from Settings)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onNotificationClick()
        onRefreshPermissions()
    }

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
            Column(modifier = Modifier.fillMaxWidth()) {
                ExpressiveText(
                    text = "System permissions",
                    style = Style {
                        textStyle(typography.headlineMedium)
                        contentColor(colors.onSurface)
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveText(
                    text = "Grant usage access so Doomscroller can measure app time accurately. Notifications are optional.",
                    style = Style {
                        textStyle(typography.bodyMedium)
                        contentColor(colors.onSurfaceVariant)
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Permission 1: Usage Access (Mandatory)
            ExpressiveCard(
                variant = if (hasUsageAccess) ExpressiveCardVariant.Tonal else ExpressiveCardVariant.Standard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QueryStats,
                            contentDescription = null,
                            tint = if (hasUsageAccess) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        ExpressiveText(
                            text = "1. Usage stats access",
                            style = Style {
                                textStyle(typography.titleMedium)
                                contentColor(colors.onSurface)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    ExpressiveStatusBadge(
                        text = if (hasUsageAccess) "Granted" else "Required",
                        tone = if (hasUsageAccess) ExpressiveBadgeTone.Positive else ExpressiveBadgeTone.Error
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveText(
                    text = if (hasUsageAccess) {
                        "Active authorization confirmed. Doomscroller can monitor foreground app usage and evaluate daily limits."
                    } else {
                        "Required to measure on-screen durations and enforce daily quotas. Doomscroller cannot monitor limits without this permission."
                    },
                    style = Style {
                        textStyle(typography.bodyMedium)
                        contentColor(colors.onSurfaceVariant)
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))
                AnimatedContent(
                    targetState = hasUsageAccess,
                    transitionSpec = { fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) },
                    label = "usage_access_action"
                ) { granted ->
                    if (granted) {
                        ExpressiveCard(
                            variant = ExpressiveCardVariant.Tonal,
                            modifier = Modifier.fillMaxWidth(),
                            style = Style {
                                shape(shapes.medium)
                                background(semanticColors.positiveContainer)
                                contentColor(semanticColors.onPositiveContainer)
                                contentPadding(12.dp)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = DoomscrollerTheme.semanticColors.onPositiveContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                ExpressiveText(
                                    text = "Usage access authorized",
                                    style = Style {
                                        textStyle(typography.labelLarge)
                                        contentColor(semanticColors.onPositiveContainer)
                                    }
                                )
                            }
                        }
                    } else {
                        ExpressiveButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                                onUsageAccessClick()
                            },
                            variant = ExpressiveButtonVariant.Primary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ExpressiveText(text = "Authorize usage access")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Permission 2: Notifications (Optional)
            ExpressiveCard(
                variant = if (hasNotificationPermission) ExpressiveCardVariant.Tonal else ExpressiveCardVariant.Standard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (hasNotificationPermission) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        ExpressiveText(
                            text = "2. Notifications",
                            style = Style {
                                textStyle(typography.titleMedium)
                                contentColor(colors.onSurface)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    ExpressiveStatusBadge(
                        text = if (hasNotificationPermission) "Granted" else "Optional",
                        tone = if (hasNotificationPermission) ExpressiveBadgeTone.Positive else ExpressiveBadgeTone.Neutral
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveText(
                    text = if (hasNotificationPermission) {
                        "Notifications are enabled. Warning banners, cooldown countdowns, and note reminders will be delivered."
                    } else {
                        "Used to deliver heads-up reminders, cooldown updates, and Recall Library revisit prompts. You can skip this for now."
                    },
                    style = Style {
                        textStyle(typography.bodyMedium)
                        contentColor(colors.onSurfaceVariant)
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))
                AnimatedContent(
                    targetState = hasNotificationPermission,
                    transitionSpec = { fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) },
                    label = "notification_access_action"
                ) { granted ->
                    if (granted) {
                        ExpressiveCard(
                            variant = ExpressiveCardVariant.Tonal,
                            modifier = Modifier.fillMaxWidth(),
                            style = Style {
                                shape(shapes.medium)
                                background(semanticColors.positiveContainer)
                                contentColor(semanticColors.onPositiveContainer)
                                contentPadding(12.dp)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = DoomscrollerTheme.semanticColors.onPositiveContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                ExpressiveText(
                                    text = "Notifications authorized",
                                    style = Style {
                                        textStyle(typography.labelLarge)
                                        contentColor(semanticColors.onPositiveContainer)
                                    }
                                )
                            }
                        }
                    } else {
                        ExpressiveButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    context.startActivity(intent)
                                    onNotificationClick()
                                }
                            },
                            variant = ExpressiveButtonVariant.Tonal,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ExpressiveText(text = "Enable notifications")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Proceed Button (Guarded by mandatory Usage Access)
            ExpressiveButton(
                onClick = onContinueClick,
                enabled = hasUsageAccess,
                variant = ExpressiveButtonVariant.Primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                ExpressiveText(
                    text = if (hasUsageAccess) "Continue to dashboard" else "Usage access required"
                )
            }

            AnimatedVisibility(
                visible = !hasUsageAccess,
                enter = fadeIn(effectsSpec) + expandVertically(),
                exit = fadeOut(effectsSpec) + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Grant Usage Stats Access above to unlock the dashboard and enable monitoring.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
