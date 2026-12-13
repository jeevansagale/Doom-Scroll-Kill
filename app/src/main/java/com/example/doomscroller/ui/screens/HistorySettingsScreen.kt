package com.example.doomscroller.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.doomscroller.ui.AppViewModel
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveFilterChip
import com.example.doomscroller.ui.components.ExpressiveIconButton
import com.example.doomscroller.ui.components.ExpressiveSelectableCard
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.colors
import com.example.doomscroller.ui.theme.shapes
import com.example.doomscroller.ui.theme.typography

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HistorySettingsScreen(
    viewModel: AppViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reminderInterval by viewModel.reminderIntervalMinutes.collectAsState()
    val ignoredLimit by viewModel.ignoredReminderLimit.collectAsState()
    val reminderCap by viewModel.reminderCapPer15Min.collectAsState()
    val restrictionDuration by viewModel.restrictionDurationMinutes.collectAsState()
    val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsState()
    val destinationPackage by viewModel.destinationPackage.collectAsState()
    val destAppName by viewModel.destinationAppName.collectAsState()
    val isDestValid by viewModel.isDestinationValid.collectAsState()
    val appVersionName by viewModel.appVersionName.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    var showAppPicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Column {
                TopAppBar(
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        ExpressiveIconButton(
                            onClick = onBackClick,
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    title = {
                        ExpressiveText(
                            text = "Settings",
                            style = Style {
                                textStyle(typography.titleLarge)
                                contentColor(colors.onSurface)
                            }
                        )
                    }
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Reminder Policy Configuration
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Standard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpressiveText(
                        text = "Reminder policy",
                        style = Style {
                            textStyle(typography.labelLarge)
                            contentColor(colors.primary)
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 1A: Reminder Interval
                    ExpressiveText(
                        text = "Repeat reminder interval",
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveText(
                        text = "How often repeat reminders appear while a limit is exceeded.",
                        style = Style {
                            textStyle(typography.bodySmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpressiveStatusBadge(
                            text = "$reminderInterval min",
                            tone = ExpressiveBadgeTone.Primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExpressiveButton(
                                onClick = { viewModel.setReminderIntervalMinutes(reminderInterval - 1) },
                                enabled = reminderInterval > 1,
                                variant = ExpressiveButtonVariant.Tonal
                            ) {
                                ExpressiveText(text = "-1m")
                            }
                            ExpressiveButton(
                                onClick = { viewModel.setReminderIntervalMinutes(reminderInterval + 1) },
                                enabled = reminderInterval < 60,
                                variant = ExpressiveButtonVariant.Tonal
                            ) {
                                ExpressiveText(text = "+1m")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = reminderInterval.toFloat(),
                        onValueChange = { viewModel.setReminderIntervalMinutes(it.toInt()) },
                        valueRange = 1f..60f,
                        steps = 58
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpressiveText(
                            text = "Min: 1m",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveText(
                            text = "Default: 5m",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveText(
                            text = "Max: 60m",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    // 1B: Ignored Reminder Limit
                    ExpressiveText(
                        text = "Ignored reminder threshold",
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveText(
                        text = "Consecutive reminders that may be ignored before activating a $restrictionDuration-minute cooldown.",
                        style = Style {
                            textStyle(typography.bodySmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpressiveStatusBadge(
                            text = "$ignoredLimit reminders",
                            tone = ExpressiveBadgeTone.Error
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExpressiveButton(
                                onClick = { viewModel.setIgnoredReminderLimit(ignoredLimit - 1) },
                                enabled = ignoredLimit > 1,
                                variant = ExpressiveButtonVariant.Tonal
                            ) {
                                ExpressiveText(text = "-")
                            }
                            ExpressiveButton(
                                onClick = { viewModel.setIgnoredReminderLimit(ignoredLimit + 1) },
                                enabled = ignoredLimit < 10,
                                variant = ExpressiveButtonVariant.Tonal
                            ) {
                                ExpressiveText(text = "+")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpressiveText(
                            text = "Min: 1",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveText(
                            text = "Default: 3",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveText(
                            text = "Max: 10",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    // 1C: Reminder Frequency Cap
                    ExpressiveText(
                        text = "Maximum reminder frequency",
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveText(
                        text = "Rolling 15-minute upper limit. Reminders beyond this cap are suppressed.",
                        style = Style {
                            textStyle(typography.bodySmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpressiveStatusBadge(
                            text = "$reminderCap alerts / 15 min",
                            tone = ExpressiveBadgeTone.Tertiary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExpressiveButton(
                                onClick = { viewModel.setReminderCapPer15Min(reminderCap - 1) },
                                enabled = reminderCap > 1,
                                variant = ExpressiveButtonVariant.Tonal
                            ) {
                                ExpressiveText(text = "-")
                            }
                            ExpressiveButton(
                                onClick = { viewModel.setReminderCapPer15Min(reminderCap + 1) },
                                enabled = reminderCap < 6,
                                variant = ExpressiveButtonVariant.Tonal
                            ) {
                                ExpressiveText(text = "+")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpressiveText(
                            text = "Min: 1 / 15m",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveText(
                            text = "Default: 3 / 15m",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveText(
                            text = "Max: 6 / 15m",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    ExpressiveCard(
                        variant = ExpressiveCardVariant.Tonal,
                        modifier = Modifier.fillMaxWidth(),
                        style = Style {
                            shape(shapes.medium)
                            contentPadding(12.dp)
                        }
                    ) {
                        ExpressiveText(
                            text = "The restriction cooldown is separate from the reminder interval. At $ignoredLimit ignored reminders or on a 60s acknowledgment timeout, enforcement activates for the configured duration.",
                            style = Style {
                                textStyle(typography.bodySmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                    }
                }

                // Section 2: Restriction Cooldown Duration
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Standard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpressiveText(
                        text = "Cooldown duration",
                        style = Style {
                            textStyle(typography.labelLarge)
                            contentColor(colors.primary)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveText(
                        text = "Penalty & learning gate duration",
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveText(
                        text = "Duration of the educational reflection gate and cooldown period when an intervention times out or the threshold is reached.",
                        style = Style {
                            textStyle(typography.bodySmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpressiveStatusBadge(
                            text = "$restrictionDuration min",
                            tone = ExpressiveBadgeTone.Tertiary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExpressiveButton(
                                onClick = { viewModel.setRestrictionDurationMinutes(restrictionDuration - 1) },
                                enabled = restrictionDuration > 1,
                                variant = ExpressiveButtonVariant.Tonal
                            ) {
                                ExpressiveText(text = "-1m")
                            }
                            ExpressiveButton(
                                onClick = { viewModel.setRestrictionDurationMinutes(restrictionDuration + 1) },
                                enabled = restrictionDuration < 1440,
                                variant = ExpressiveButtonVariant.Tonal
                            ) {
                                ExpressiveText(text = "+1m")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    ExpressiveText(
                        text = "Quick presets",
                        style = Style {
                            textStyle(typography.labelMedium)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val presets = listOf(1, 5, 10, 15, 30, 60)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            ExpressiveFilterChip(
                                selected = preset == restrictionDuration,
                                onClick = { viewModel.setRestrictionDurationMinutes(preset) },
                                label = "${preset}m",
                                role = Role.RadioButton
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Slider(
                        value = restrictionDuration.coerceIn(1, 60).toFloat(),
                        onValueChange = { viewModel.setRestrictionDurationMinutes(it.toInt()) },
                        valueRange = 1f..60f,
                        steps = 58
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpressiveText(
                            text = "1m",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveText(
                            text = "Default: 5m",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveText(
                            text = "60m (up to 1440m)",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveText(
                        text = "Changes take effect on the next restriction cycle.",
                        style = Style {
                            textStyle(typography.bodySmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                }

                // Section 3: Full-Screen Overlay Enforcement
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Standard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveText(
                            text = "Full-screen overlay",
                            style = Style {
                                textStyle(typography.titleMedium)
                                contentColor(colors.onSurface)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        ExpressiveStatusBadge(
                            text = if (hasOverlayPermission) "Active" else "Heads-up only",
                            tone = if (hasOverlayPermission) ExpressiveBadgeTone.Positive else ExpressiveBadgeTone.Caution
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveText(
                        text = if (hasOverlayPermission) {
                            "Warning screens launch directly on top of monitored apps when the escalation threshold is reached."
                        } else {
                            "Without 'Display over other apps' permission, warnings appear as high-priority heads-up notifications with action buttons."
                        },
                        style = Style {
                            textStyle(typography.bodySmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )

                    AnimatedVisibility(
                        visible = !hasOverlayPermission,
                        enter = fadeIn(effectsSpec) + expandVertically(),
                        exit = fadeOut(effectsSpec) + shrinkVertically()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(14.dp))
                            ExpressiveButton(
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    context.startActivity(intent)
                                },
                                variant = ExpressiveButtonVariant.Primary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ExpressiveText(text = "Grant overlay permission")
                            }
                        }
                    }
                }

                // Section 4: Enforcement Destination App
                val isConfigured = !destinationPackage.isNullOrBlank()
                val isValid = isConfigured && isDestValid

                ExpressiveCard(
                    variant = ExpressiveCardVariant.Standard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpressiveText(
                        text = "Enforcement redirect",
                        style = Style {
                            textStyle(typography.labelLarge)
                            contentColor(colors.primary)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveText(
                        text = "Destination application",
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveText(
                        text = "When reminder escalation reaches the penalty threshold, Doomscroller can launch a chosen productivity or focus app (such as Notes, Tasks, or Calendar).",
                        style = Style {
                            textStyle(typography.bodySmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ExpressiveCard(
                        variant = if (isConfigured && !isValid) {
                            ExpressiveCardVariant.Alert
                        } else {
                            ExpressiveCardVariant.Tonal
                        },
                        modifier = Modifier.fillMaxWidth(),
                        style = Style {
                            shape(shapes.medium)
                            contentPadding(14.dp)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                ExpressiveText(
                                    text = destAppName,
                                    style = Style {
                                        textStyle(typography.titleMedium)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isConfigured) {
                                    ExpressiveText(
                                        text = destinationPackage.orEmpty(),
                                        style = Style {
                                            textStyle(typography.bodySmall)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            ExpressiveStatusBadge(
                                text = when {
                                    !isConfigured -> "None"
                                    isValid -> "Active"
                                    else -> "Invalid"
                                },
                                tone = when {
                                    !isConfigured -> ExpressiveBadgeTone.Neutral
                                    isValid -> ExpressiveBadgeTone.Positive
                                    else -> ExpressiveBadgeTone.Error
                                }
                            )
                        }
                        AnimatedVisibility(
                            visible = isConfigured && !isValid,
                            enter = fadeIn(effectsSpec) + expandVertically(),
                            exit = fadeOut(effectsSpec) + shrinkVertically()
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(6.dp))
                                ExpressiveText(
                                    text = "Selected application is uninstalled or disabled. Please select a replacement app.",
                                    style = Style {
                                        textStyle(typography.bodySmall)
                                        contentColor(colors.onErrorContainer)
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpressiveButton(
                            onClick = {
                                searchQuery = ""
                                showAppPicker = true
                            },
                            variant = ExpressiveButtonVariant.Primary,
                            modifier = Modifier.weight(1f)
                        ) {
                            ExpressiveText(
                                text = if (isConfigured) "Change destination" else "Select destination app"
                            )
                        }

                        AnimatedVisibility(visible = isConfigured) {
                            ExpressiveButton(
                                onClick = { viewModel.setDestinationPackage(null) },
                                variant = ExpressiveButtonVariant.Outlined
                            ) {
                                ExpressiveText(text = "Clear")
                            }
                        }
                    }
                }

                // Section 5: Daily Reset Schedule
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Tonal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpressiveText(
                        text = "Enforcement schedule",
                        style = Style {
                            textStyle(typography.labelLarge)
                            contentColor(colors.primary)
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ExpressiveText(
                        text = "Daily quota reset: 00:00 midnight",
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveText(
                        text = "Usage statistics accumulate per calendar day and reset at midnight.",
                        style = Style {
                            textStyle(typography.bodySmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                }

                // Section 6: Privacy & Data Autonomy
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Standard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpressiveText(
                        text = "Data autonomy",
                        style = Style {
                            textStyle(typography.labelLarge)
                            contentColor(colors.primary)
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ExpressiveText(
                        text = "Zero network telemetry",
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveText(
                        text = "All app usage queries, evaluation calculations, notes, and penalty states stay locally on-device. No telemetry is collected or transmitted.",
                        style = Style {
                            textStyle(typography.bodyMedium)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                }

                // Section 7: Architecture
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Tonal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpressiveText(
                        text = "Architecture",
                        style = Style {
                            textStyle(typography.labelLarge)
                            contentColor(colors.primary)
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ExpressiveText(
                        text = "Doomscroller engine v$appVersionName",
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveText(
                        text = "Bounded reminder rate limiting, 15-minute rolling window enforcement, and adaptive power-state throttling.",
                        style = Style {
                            textStyle(typography.bodySmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                }
            }
        }
    }

    if (showAppPicker) {
        val filteredApps = installedApps.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }

        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            shape = MaterialTheme.shapes.largeIncreased,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = {
                Text(
                    text = "Select destination app",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Choose a productivity or utility app to open when enforcement activates:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        placeholder = {
                            Text(
                                text = "Search installed apps…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    if (filteredApps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No matching apps found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                val isSelected = app.packageName == destinationPackage
                                ExpressiveSelectableCard(
                                    selected = isSelected,
                                    onClick = {
                                        viewModel.setDestinationPackage(app.packageName)
                                        showAppPicker = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .background(
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ExpressiveText(
                                            text = app.name.take(1).uppercase(),
                                            style = Style {
                                                textStyle(typography.labelLarge)
                                                contentColor(
                                                    if (isSelected) {
                                                        colors.onPrimary
                                                    } else {
                                                        colors.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        ExpressiveText(
                                            text = app.name,
                                            style = Style {
                                                textStyle(typography.titleSmall)
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        ExpressiveText(
                                            text = app.packageName,
                                            style = Style {
                                                textStyle(typography.bodySmall)
                                                contentColor(colors.onSurfaceVariant)
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                ExpressiveButton(
                    onClick = { showAppPicker = false },
                    variant = ExpressiveButtonVariant.Tonal
                ) {
                    ExpressiveText(text = "Close")
                }
            }
        )
    }
}
