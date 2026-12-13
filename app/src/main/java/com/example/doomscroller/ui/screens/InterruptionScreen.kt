package com.example.doomscroller.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.style.border
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.doomscroller.ui.AppViewModel
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveProgressBar
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.colors
import com.example.doomscroller.ui.theme.shapes
import kotlinx.coroutines.delay
import java.util.Locale

private enum class InterruptionPhase {
    PENDING_INTERVENTION,
    PENALTY_COOLDOWN,
    CLEARED
}

@Composable
fun InterruptionScreen(
    packageName: String,
    viewModel: AppViewModel,
    onLeaveAppClick: () -> Unit,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onLeaveAppClick()
    }

    val reminderIntervalMinutes by viewModel.reminderIntervalMinutes.collectAsState()
    val ignoredLimit by viewModel.ignoredReminderLimit.collectAsState()
    val restrictionDurationMinutes by viewModel.restrictionDurationMinutes.collectAsState()
    val pendingInterventions by viewModel.pendingInterventions.collectAsState()
    val activePenalties by viewModel.activePenalties.collectAsState()
    val activePenaltyFallback by viewModel.activePenalty.collectAsState()

    val appName = remember(packageName) { viewModel.getAppName(packageName) }

    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            currentTime = System.currentTimeMillis()
        }
    }

    val session = remember(packageName, currentTime, pendingInterventions, activePenalties) {
        viewModel.getReminderSession(packageName)
    }
    val pendingIntervention = pendingInterventions[packageName] ?: remember(packageName, currentTime) {
        viewModel.getPendingIntervention(packageName)
    }
    val isPendingIntervention = pendingIntervention != null &&
        !pendingIntervention.isAcknowledged &&
        !pendingIntervention.isTimedOut
    val ackRemainingMillis = if (isPendingIntervention) {
        (pendingIntervention!!.deadlineMillis - currentTime).coerceAtLeast(0L)
    } else {
        0L
    }
    val ackRemainingSeconds = (ackRemainingMillis / 1000).toInt()

    LaunchedEffect(isPendingIntervention, ackRemainingMillis <= 0L) {
        if (isPendingIntervention && ackRemainingMillis <= 0L) {
            viewModel.triggerNoAckTimeoutAsync(packageName, pendingIntervention?.eventId)
        }
    }

    val activePenalty = activePenalties[packageName] ?: activePenaltyFallback
    val isPenaltyActive = activePenalty != null &&
        !activePenalty.isExpired(currentTime) &&
        (activePenalty.packageName == packageName || packageName.isEmpty() || packageName == "unknown")
    val remainingMillis = if (isPenaltyActive) {
        (activePenalty!!.endTimeMillis - currentTime).coerceAtLeast(0L)
    } else {
        0L
    }
    val remainingSeconds = (remainingMillis / 1000).toInt()
    val countdownMinutes = remainingSeconds / 60
    val countdownSeconds = remainingSeconds % 60
    val countdownFormatted = String.format(Locale.US, "%02d:%02d", countdownMinutes, countdownSeconds)

    val totalPenaltyMillis = (restrictionDurationMinutes.coerceAtLeast(1) * 60_000L).toFloat()
    val timerProgress = when {
        isPendingIntervention -> (ackRemainingMillis / 60_000f).coerceIn(0f, 1f)
        isPenaltyActive -> (remainingMillis / totalPenaltyMillis).coerceIn(0f, 1f)
        else -> 0f
    }

    InterruptionContent(
        appName = appName,
        isPendingIntervention = isPendingIntervention,
        isPenaltyActive = isPenaltyActive,
        ackRemainingSeconds = ackRemainingSeconds,
        countdownFormatted = countdownFormatted,
        timerProgress = timerProgress,
        ignoredCount = session.ignoredCount,
        ignoredLimit = ignoredLimit,
        reminderIntervalMinutes = reminderIntervalMinutes,
        qualifyingUsageMinutes = (session.qualifyingUsageMillis / 60_000L).toInt(),
        restrictionDurationMinutes = restrictionDurationMinutes,
        onLeaveAppClick = onLeaveAppClick,
        onAcknowledgeClick = {
            if (isPendingIntervention) {
                viewModel.acknowledgeIntervention(packageName, pendingIntervention?.eventId)
            } else if (isPenaltyActive) {
                viewModel.acknowledgePenalty(packageName)
            }
            onContinueClick()
        },
        modifier = modifier
    )
}

@Composable
fun InterruptionContent(
    appName: String,
    isPendingIntervention: Boolean,
    isPenaltyActive: Boolean,
    ackRemainingSeconds: Int,
    countdownFormatted: String,
    timerProgress: Float,
    ignoredCount: Int,
    ignoredLimit: Int,
    reminderIntervalMinutes: Int,
    qualifyingUsageMinutes: Int,
    restrictionDurationMinutes: Int,
    onLeaveAppClick: () -> Unit,
    onAcknowledgeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phase = when {
        isPendingIntervention -> InterruptionPhase.PENDING_INTERVENTION
        isPenaltyActive -> InterruptionPhase.PENALTY_COOLDOWN
        else -> InterruptionPhase.CLEARED
    }
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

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
                variant = if (isPendingIntervention || isPenaltyActive) {
                    ExpressiveCardVariant.Alert
                } else {
                    ExpressiveCardVariant.Hero
                },
                style = Style {
                    shape(shapes.extraLarge)
                    contentPadding(24.dp)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ExpressiveStatusBadge(
                        text = "Enforcement notice",
                        tone = if (isPendingIntervention || isPenaltyActive) {
                            ExpressiveBadgeTone.Error
                        } else {
                            ExpressiveBadgeTone.Primary
                        }
                    )
                    ExpressiveStatusBadge(
                        text = appName,
                        tone = ExpressiveBadgeTone.Secondary
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isPendingIntervention) {
                            Icons.Rounded.NotificationsActive
                        } else if (isPenaltyActive) {
                            Icons.Rounded.HourglassTop
                        } else {
                            Icons.Rounded.Shield
                        },
                        contentDescription = null,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = when (phase) {
                            InterruptionPhase.PENDING_INTERVENTION -> "Pause and check in"
                            InterruptionPhase.PENALTY_COOLDOWN -> "Penalty cooldown active"
                            InterruptionPhase.CLEARED -> "Daily limit reached"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (isPendingIntervention) {
                        "Your 60-second check-in window is active. Acknowledge now or a $restrictionDurationMinutes-minute cooldown will start automatically."
                    } else {
                        "Your daily boundary for $appName was reached after sustained foreground use without acknowledgment. Take a calm $restrictionDurationMinutes-minute break."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            ExpressiveCard(
                variant = ExpressiveCardVariant.Tonal,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    StatColumn(
                        label = "Ignored alerts",
                        value = "$ignoredCount / $ignoredLimit",
                        highlightError = ignoredCount >= ignoredLimit
                    )
                    StatColumn(
                        label = "Interval",
                        value = "${reminderIntervalMinutes}m",
                        highlightError = false
                    )
                    StatColumn(
                        label = "Qualifying use",
                        value = "${qualifyingUsageMinutes}m",
                        highlightError = false
                    )
                }
            }

            AnimatedContent(
                targetState = phase,
                transitionSpec = {
                    fadeIn(animationSpec = effectsSpec) togetherWith fadeOut(animationSpec = effectsSpec)
                },
                label = "interruption_timer_panel"
            ) { currentPhase ->
                when (currentPhase) {
                    InterruptionPhase.PENDING_INTERVENTION -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            ExpressiveCard(
                                variant = ExpressiveCardVariant.Standard,
                                style = Style {
                                    border(1.5.dp, colors.error)
                                    contentPadding(20.dp)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Automatic restriction in",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${ackRemainingSeconds}s",
                                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    ExpressiveProgressBar(
                                        progress = timerProgress,
                                        isWarning = true
                                    )
                                }
                            }
                        }
                    }

                    InterruptionPhase.PENALTY_COOLDOWN -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            ExpressiveCard(
                                variant = ExpressiveCardVariant.Standard,
                                style = Style {
                                    border(1.dp, colors.outlineVariant)
                                    contentPadding(20.dp)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "Time remaining in cooldown",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = countdownFormatted,
                                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    ExpressiveProgressBar(
                                        progress = timerProgress,
                                        isWarning = false
                                    )
                                }
                            }
                        }
                    }

                    InterruptionPhase.CLEARED -> {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            ExpressiveButton(
                onClick = onLeaveAppClick,
                variant = ExpressiveButtonVariant.Primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                ExpressiveText(text = "Exit to home screen")
            }

            Spacer(modifier = Modifier.height(12.dp))

            ExpressiveButton(
                onClick = onAcknowledgeClick,
                variant = ExpressiveButtonVariant.Tonal,
                modifier = Modifier.fillMaxWidth()
            ) {
                ExpressiveText(
                    text = when {
                        isPendingIntervention -> "Acknowledge & continue"
                        isPenaltyActive -> "Acknowledge & go to dashboard"
                        else -> "Return to dashboard"
                    }
                )
            }
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    highlightError: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (highlightError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}
