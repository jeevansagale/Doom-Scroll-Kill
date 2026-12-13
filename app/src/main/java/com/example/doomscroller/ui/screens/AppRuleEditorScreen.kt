package com.example.doomscroller.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.example.doomscroller.data.AppRule
import com.example.doomscroller.ui.AppViewModel
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveIconButton
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.colors
import com.example.doomscroller.ui.theme.typography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRuleEditorScreen(
    packageName: String,
    viewModel: AppViewModel,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit = onSaveClick,
    modifier: Modifier = Modifier
) {
    val rules by viewModel.rules.collectAsState()
    val restrictionDuration by viewModel.restrictionDurationMinutes.collectAsState()
    val ignoredLimit by viewModel.ignoredReminderLimit.collectAsState()
    val existingRule = rules.find { it.packageName == packageName }

    var limitMinutes by remember(packageName, existingRule) {
        mutableFloatStateOf(existingRule?.limitMinutes?.toFloat() ?: 60f)
    }
    var isEnabled by remember(packageName, existingRule) {
        mutableStateOf(existingRule?.isEnabled ?: true)
    }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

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
                            text = "Rule parameters",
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
                    .padding(20.dp)
            ) {
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Tonal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpressiveText(
                        text = "Monitored app",
                        style = Style {
                            textStyle(typography.labelMedium)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ExpressiveText(
                        text = packageName,
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                ExpressiveCard(
                    variant = ExpressiveCardVariant.Standard,
                    onClick = { isEnabled = !isEnabled },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ExpressiveText(
                                    text = "Enforcement active",
                                    style = Style {
                                        textStyle(typography.titleMedium)
                                        contentColor(colors.onSurface)
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                ExpressiveStatusBadge(
                                    text = if (isEnabled) "Active" else "Paused",
                                    tone = if (isEnabled) ExpressiveBadgeTone.Positive else ExpressiveBadgeTone.Caution
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            AnimatedContent(
                                targetState = isEnabled,
                                transitionSpec = { fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) },
                                label = "rule_enabled_status"
                            ) { active ->
                                ExpressiveText(
                                    text = if (active) {
                                        "Daily quota will be measured and enforced."
                                    } else {
                                        "Monitoring is currently paused for this app."
                                    },
                                    style = Style {
                                        textStyle(typography.bodySmall)
                                        contentColor(colors.onSurfaceVariant)
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { isEnabled = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                ExpressiveCard(
                    variant = ExpressiveCardVariant.Tonal,
                    modifier = Modifier.fillMaxWidth(),
                    style = Style {
                        contentPadding(20.dp)
                    }
                ) {
                    ExpressiveText(
                        text = "Daily quota limit",
                        style = Style {
                            textStyle(typography.labelLarge)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        ExpressiveText(
                            text = "${limitMinutes.toInt()}",
                            style = Style {
                                textStyle(typography.displayMedium)
                                contentColor(colors.onSurface)
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        ExpressiveText(
                            text = "minutes / day",
                            style = Style {
                                textStyle(typography.titleMedium)
                                contentColor(colors.primary)
                            },
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Slider(
                        value = limitMinutes,
                        onValueChange = { limitMinutes = it },
                        valueRange = 1f..300f,
                        steps = 298
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ExpressiveText(
                            text = "1 min",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveText(
                            text = "300 min",
                            style = Style {
                                textStyle(typography.labelSmall)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                            text = "Cooldown: $restrictionDuration min",
                            style = Style {
                                textStyle(typography.labelMedium)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveText(
                            text = "Max warnings: $ignoredLimit",
                            style = Style {
                                textStyle(typography.labelMedium)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                AnimatedVisibility(
                    visible = existingRule != null,
                    enter = fadeIn(effectsSpec) + expandVertically(),
                    exit = fadeOut(effectsSpec) + shrinkVertically()
                ) {
                    Column {
                        ExpressiveButton(
                            onClick = {
                                viewModel.removeRule(packageName)
                                onSaveClick()
                            },
                            variant = ExpressiveButtonVariant.Destructive,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            ExpressiveText(text = "Delete rule")
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                ExpressiveButton(
                    onClick = {
                        viewModel.saveRule(AppRule(packageName, limitMinutes.toInt(), isEnabled))
                        onSaveClick()
                    },
                    variant = ExpressiveButtonVariant.Primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ExpressiveText(text = "Save rule")
                }
            }
        }
    }
}
