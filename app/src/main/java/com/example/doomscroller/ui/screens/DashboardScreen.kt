package com.example.doomscroller.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.contentPadding
import com.example.doomscroller.R
import com.example.doomscroller.data.AppRule
import com.example.doomscroller.data.PenaltyInfo
import com.example.doomscroller.data.monitor.UsageDataState
import com.example.doomscroller.domain.quotes.MotivationalQuote
import com.example.doomscroller.ui.AppViewModel
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveIconButton
import com.example.doomscroller.ui.components.ExpressiveProgressBar
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.colors
import com.example.doomscroller.ui.theme.typography
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    viewModel: AppViewModel,
    onAddAppClick: () -> Unit,
    onAppClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onRecommendationGuidanceClick: () -> Unit = {},
    onDiscoveryClick: () -> Unit = {},
    onNotesClick: () -> Unit = {},
    onPermissionsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val rules by viewModel.rules.collectAsState()
    val hasUsageAccess by viewModel.hasUsageAccess.collectAsState()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsState()
    val todayUsage by viewModel.todayUsage.collectAsState()
    val totalExternalUsageMillis by viewModel.totalExternalUsageMillis.collectAsState()
    val usageDataState by viewModel.usageDataState.collectAsState()
    val sessionQuote by viewModel.sessionQuote.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val activePenalty by viewModel.activePenalty.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.checkPermissions()
        }
    }

    val appNamesByPackage = remember(installedApps) { installedApps.associate { it.packageName to it.name } }
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activePenalty) {
        currentTime = System.currentTimeMillis()
        while (activePenalty != null && !activePenalty!!.isExpired(currentTime)) {
            delay(1000L)
            currentTime = System.currentTimeMillis()
        }
    }

    DashboardContent(
        rules = rules,
        hasUsageAccess = hasUsageAccess,
        hasNotificationPermission = hasNotificationPermission,
        todayUsage = todayUsage,
        totalExternalUsageMillis = totalExternalUsageMillis,
        usageDataState = usageDataState,
        sessionQuote = sessionQuote,
        appNamesByPackage = appNamesByPackage,
        activePenalty = activePenalty,
        currentTimeMillis = currentTime,
        onAddAppClick = onAddAppClick,
        onAppClick = onAppClick,
        onSettingsClick = onSettingsClick,
        onRecommendationGuidanceClick = onRecommendationGuidanceClick,
        onDiscoveryClick = onDiscoveryClick,
        onNotesClick = onNotesClick,
        onPermissionsClick = onPermissionsClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    rules: List<AppRule>,
    hasUsageAccess: Boolean,
    hasNotificationPermission: Boolean,
    todayUsage: Map<String, Long>,
    totalExternalUsageMillis: Long,
    usageDataState: UsageDataState,
    sessionQuote: MotivationalQuote,
    appNamesByPackage: Map<String, String>,
    activePenalty: PenaltyInfo?,
    currentTimeMillis: Long,
    onAddAppClick: () -> Unit,
    onAppClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onRecommendationGuidanceClick: () -> Unit = {},
    onDiscoveryClick: () -> Unit = {},
    onNotesClick: () -> Unit = {},
    onPermissionsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val monitoredUsedMillis = rules.sumOf { rule -> todayUsage[rule.packageName] ?: 0L }
    val monitoredUsedMinutes = (monitoredUsedMillis / 1000 / 60).toInt()
    val totalExternalMinutes = (totalExternalUsageMillis / 1000 / 60).toInt()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val showPenaltyBanner = activePenalty != null && !activePenalty.isExpired(currentTimeMillis)
    val showPermissionBanner = !hasUsageAccess || !hasNotificationPermission
    var lastDisplayedPenalty by remember { mutableStateOf(activePenalty) }
    if (activePenalty != null && !activePenalty.isExpired(currentTimeMillis)) {
        lastDisplayedPenalty = activePenalty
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
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = "Doomscroller logo",
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            ExpressiveText(
                                text = "Doomscroller",
                                style = Style {
                                    textStyle(typography.titleLarge)
                                    contentColor(colors.onSurface)
                                }
                            )
                        }
                    },
                    actions = {
                        ExpressiveIconButton(
                            onClick = onSettingsClick,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    }
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        },
        floatingActionButton = {
            ExpressiveButton(
                onClick = onAddAppClick,
                variant = ExpressiveButtonVariant.Primary
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                ExpressiveText(text = "Add app")
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 300.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Hero Screen-Time Metric Panel
            item(span = { GridItemSpan(maxLineSpan) }) {
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Hero,
                    modifier = Modifier.fillMaxWidth(),
                    style = Style {
                        contentPadding(20.dp)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveText(
                            text = "Device screen time",
                            style = Style {
                                textStyle(typography.labelLarge)
                                contentColor(colors.onPrimaryContainer)
                            }
                        )
                        ExpressiveStatusBadge(
                            text = "Today",
                            tone = ExpressiveBadgeTone.Secondary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedContent(
                        targetState = usageDataState,
                        transitionSpec = { fadeIn(effectsSpec) togetherWith fadeOut(effectsSpec) },
                        label = "usage_hero_state"
                    ) { state ->
                        Column {
                            when (state) {
                                is UsageDataState.PermissionRequired -> {
                                    ExpressiveText(
                                        text = "--",
                                        style = Style {
                                            textStyle(typography.displayLarge)
                                            contentColor(colors.onPrimaryContainer)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ExpressiveStatusBadge(
                                        text = "Usage access required",
                                        tone = ExpressiveBadgeTone.Error
                                    )
                                }
                                is UsageDataState.QueryFailed -> {
                                    ExpressiveText(
                                        text = "Unavailable",
                                        style = Style {
                                            textStyle(typography.displayMedium)
                                            contentColor(colors.onPrimaryContainer)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    ExpressiveText(
                                        text = "Usage data is currently inaccessible",
                                        style = Style {
                                            textStyle(typography.bodySmall)
                                            contentColor(colors.onPrimaryContainer.copy(alpha = 0.8f))
                                        }
                                    )
                                }
                                is UsageDataState.Success -> {
                                    ExpressiveText(
                                        text = "${totalExternalMinutes / 60}h ${totalExternalMinutes % 60}m",
                                        style = Style {
                                            textStyle(typography.displayLarge)
                                            contentColor(colors.onPrimaryContainer)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val subtitle = if (monitoredUsedMinutes > 0) {
                                        "External apps · ${monitoredUsedMinutes}m across ${rules.size} monitored apps"
                                    } else {
                                        "External device usage · excludes Doomscroller"
                                    }
                                    ExpressiveText(
                                        text = subtitle,
                                        style = Style {
                                            textStyle(typography.bodySmall)
                                            contentColor(colors.onPrimaryContainer.copy(alpha = 0.8f))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Mindful Quote of the Session
            item(span = { GridItemSpan(maxLineSpan) }) {
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Tonal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ExpressiveText(
                            text = "Mindfulness & intention",
                            style = Style {
                                textStyle(typography.labelLarge)
                                contentColor(colors.onSurfaceVariant)
                            }
                        )
                        ExpressiveStatusBadge(
                            text = sessionQuote.category.displayName,
                            tone = ExpressiveBadgeTone.Tertiary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ExpressiveText(
                        text = "“${sessionQuote.text}”",
                        style = Style {
                            textStyle(typography.bodyLarge)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ExpressiveText(
                        text = "— ${sessionQuote.author}",
                        style = Style {
                            textStyle(typography.labelMedium)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                }
            }

            // Active Penalty Alert Banner
            item(key = "penalty_banner", span = { GridItemSpan(maxLineSpan) }) {
                AnimatedVisibility(
                    visible = showPenaltyBanner,
                    enter = fadeIn(effectsSpec) + expandVertically(),
                    exit = fadeOut(effectsSpec) + shrinkVertically()
                ) {
                    val penalty = lastDisplayedPenalty
                    if (penalty != null) {
                        val penalizedName = appNamesByPackage[penalty.packageName] ?: penalty.packageName
                        val remainingSec = (penalty.remainingMillis(currentTimeMillis) / 1000).coerceAtLeast(0)
                        ExpressiveCard(
                            variant = ExpressiveCardVariant.Alert,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    ExpressiveText(
                                        text = "Active cooldown",
                                        style = Style {
                                            textStyle(typography.titleMedium)
                                            contentColor(colors.onErrorContainer)
                                        }
                                    )
                                    ExpressiveText(
                                        text = "$penalizedName: ${remainingSec / 60}m ${remainingSec % 60}s remaining",
                                        style = Style {
                                            textStyle(typography.bodyMedium)
                                            contentColor(colors.onErrorContainer)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Permissions Alert Banner
            item(key = "permission_banner", span = { GridItemSpan(maxLineSpan) }) {
                AnimatedVisibility(
                    visible = showPermissionBanner,
                    enter = fadeIn(effectsSpec) + expandVertically(),
                    exit = fadeOut(effectsSpec) + shrinkVertically()
                ) {
                    ExpressiveCard(
                        variant = ExpressiveCardVariant.Alert,
                        onClick = onPermissionsClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                ExpressiveText(
                                    text = if (!hasUsageAccess) {
                                        "Usage access required. Monitoring is paused."
                                    } else {
                                        "Notifications disabled. Reminders are paused."
                                    },
                                    style = Style {
                                        textStyle(typography.titleSmall)
                                        contentColor(colors.onErrorContainer)
                                    }
                                )
                                ExpressiveText(
                                    text = "Tap to review permissions",
                                    style = Style {
                                        textStyle(typography.labelMedium)
                                        contentColor(colors.onErrorContainer.copy(alpha = 0.85f))
                                    }
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Monitored Apps Section Header
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExpressiveText(
                        text = "Monitored apps",
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Empty State or Monitored Rules Grid
            if (rules.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ExpressiveCard(
                        variant = ExpressiveCardVariant.Standard,
                        modifier = Modifier.fillMaxWidth(),
                        style = Style {
                            contentPadding(24.dp)
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            ExpressiveText(
                                text = "No apps monitored yet",
                                style = Style {
                                    textStyle(typography.titleMedium)
                                    contentColor(colors.onSurface)
                                }
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            ExpressiveText(
                                text = "Tap Add app to set your first daily quota.",
                                style = Style {
                                    textStyle(typography.bodyMedium)
                                    contentColor(colors.onSurfaceVariant)
                                }
                            )
                        }
                    }
                }
            } else {
                items(
                    items = rules,
                    key = { it.packageName },
                    contentType = { "rule_item" }
                ) { rule ->
                    val usedMillis = todayUsage[rule.packageName] ?: 0L
                    val usedMinutes = (usedMillis / 1000 / 60).toInt()
                    val appName = appNamesByPackage[rule.packageName] ?: rule.packageName
                    AppUsageCard(
                        rule = rule,
                        appName = appName,
                        usedMinutes = usedMinutes,
                        onClick = { onAppClick(rule.packageName) }
                    )
                }
            }

            // Alternatives & Tools Header
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExpressiveText(
                        text = "Intentional tools",
                        style = Style {
                            textStyle(typography.titleMedium)
                            contentColor(colors.onSurface)
                        }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Discovery Card
            item(span = { GridItemSpan(maxLineSpan) }) {
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Standard,
                    onClick = onDiscoveryClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            ExpressiveText(
                                text = "Intentional topic discovery",
                                style = Style {
                                    textStyle(typography.titleMedium)
                                    contentColor(colors.onSurface)
                                }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            ExpressiveText(
                                text = "Explore educational YouTube videos and Instagram resources without entering recommendation loops.",
                                style = Style {
                                    textStyle(typography.bodySmall)
                                    contentColor(colors.onSurfaceVariant)
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Recall Library Card
            item(span = { GridItemSpan(maxLineSpan) }) {
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Tonal,
                    onClick = onNotesClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmarks,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            ExpressiveText(
                                text = "Recall library",
                                style = Style {
                                    textStyle(typography.titleMedium)
                                    contentColor(colors.onSurface)
                                }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            ExpressiveText(
                                text = "Save conversations, study notes, PDFs, and handwritten pages with reminders to revisit them.",
                                style = Style {
                                    textStyle(typography.bodySmall)
                                    contentColor(colors.onSurfaceVariant)
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Algorithm Curation Guidance Card
            item(span = { GridItemSpan(maxLineSpan) }) {
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Standard,
                    onClick = onRecommendationGuidanceClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            ExpressiveText(
                                text = "Algorithm curation guidance",
                                style = Style {
                                    textStyle(typography.titleMedium)
                                    contentColor(colors.onSurface)
                                }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            ExpressiveText(
                                text = "Learn how to reset or guide YouTube and Instagram feeds toward intentional focus topics.",
                                style = Style {
                                    textStyle(typography.bodySmall)
                                    contentColor(colors.onSurfaceVariant)
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
fun AppUsageCard(
    rule: AppRule,
    appName: String,
    usedMinutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (rule.limitMinutes > 0) (usedMinutes.toFloat() / rule.limitMinutes).coerceIn(0f, 1f) else 0f
    val isWarning = progress >= 0.9f
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    ExpressiveCard(
        variant = ExpressiveCardVariant.Standard,
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveText(
                text = appName,
                style = Style {
                    textStyle(typography.titleMedium)
                    contentColor(colors.onSurface)
                },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            ExpressiveText(
                text = "${usedMinutes}m / ${rule.limitMinutes}m",
                style = Style {
                    textStyle(typography.labelLarge)
                    contentColor(if (isWarning) colors.error else colors.primary)
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        ExpressiveProgressBar(
            progress = progress,
            isWarning = isWarning
        )

        AnimatedVisibility(
            visible = !rule.isEnabled,
            enter = fadeIn(effectsSpec) + expandVertically(),
            exit = fadeOut(effectsSpec) + shrinkVertically()
        ) {
            Column {
                Spacer(modifier = Modifier.height(10.dp))
                ExpressiveStatusBadge(
                    text = "Paused",
                    tone = ExpressiveBadgeTone.Caution
                )
            }
        }
    }
}
