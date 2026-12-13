package com.example.doomscroller.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveFilterChip
import com.example.doomscroller.ui.components.ExpressiveIconButton
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.PillShape

@Composable
fun RecommendationGuidanceScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val supportedInterests = remember {
        listOf(
            "Programming & Software Eng.",
            "DSA & Interview Prep",
            "AI & Machine Learning",
            "Science & Mathematics",
            "Technology & Engineering",
            "Education & Self-Improvement",
            "Gaming",
            "Music & Arts",
            "Productivity & Focus"
        )
    }

    val selectedInterests = remember {
        mutableStateListOf(
            "Programming & Software Eng.",
            "DSA & Interview Prep",
            "AI & Machine Learning"
        )
    }

    RecommendationGuidanceContent(
        selectedTab = selectedTab,
        selectedInterests = selectedInterests,
        supportedInterests = supportedInterests,
        onTabSelect = { selectedTab = it },
        onToggleInterest = { interest ->
            if (selectedInterests.contains(interest)) {
                selectedInterests.remove(interest)
            } else {
                selectedInterests.add(interest)
            }
        },
        onOpenInstagramClick = {
            try {
                val intent = context.packageManager.getLaunchIntentForPackage("com.instagram.android")
                if (intent != null) {
                    context.startActivity(intent)
                }
            } catch (_: Exception) {
                // Ignore if unavailable
            }
        },
        onOpenYouTubeHistoryClick = {
            try {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://myactivity.google.com/product/youtube")
                )
                context.startActivity(intent)
            } catch (_: Exception) {
                // Ignore if unavailable
            }
        },
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecommendationGuidanceContent(
    selectedTab: Int,
    selectedInterests: List<String>,
    supportedInterests: List<String>,
    onTabSelect: (Int) -> Unit,
    onToggleInterest: (String) -> Unit,
    onOpenInstagramClick: () -> Unit,
    onOpenYouTubeHistoryClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf("Instagram", "YouTube")
    val scrollState = rememberScrollState()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .safeDrawingPadding()
            .verticalScroll(scrollState),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(20.dp)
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
                    ExpressiveIconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Recommendation guidance",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                ExpressiveStatusBadge(
                    text = "Official tools",
                    tone = ExpressiveBadgeTone.Primary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            ExpressiveCard(
                variant = ExpressiveCardVariant.Tonal,
                modifier = Modifier.fillMaxWidth()
            ) {
                ExpressiveStatusBadge(
                    text = "Policy & transparency notice",
                    tone = ExpressiveBadgeTone.Secondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Doomscroller does not scrape, inject code, or claim direct control over third-party feeds. The procedures below use officially supported in-app settings to help you reset or guide recommendations toward intentional topics.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Your intended focus topics",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Select the subjects you want your digital feeds to prioritize:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                supportedInterests.forEach { interest ->
                    val isSelected = selectedInterests.contains(interest)
                    ExpressiveFilterChip(
                        selected = isSelected,
                        onClick = { onToggleInterest(interest) },
                        label = interest,
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier
                            .tabIndicatorOffset(selectedTab)
                            .clip(PillShape),
                        height = 3.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                divider = {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { onTabSelect(index) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(animationSpec = effectsSpec) togetherWith fadeOut(animationSpec = effectsSpec)
                },
                label = "guidance_platform_tab"
            ) { tab ->
                if (tab == 0) {
                    val focusSummary = selectedInterests.take(2).ifEmpty { listOf("your focus areas") }.joinToString(", ")
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GuidanceStepCard(
                            stepNumber = "01",
                            title = "Reset Explore & Reels algorithm",
                            instructions = "Instagram officially provides an algorithm reset tool:\n1. Open Instagram > Go to your Profile.\n2. Tap Menu (☰) > 'Settings and activity'.\n3. Under 'What you see', tap 'Suggested content'.\n4. Select 'Reset suggested content' and confirm.\nThis clears previously learned video habits and resets recommendations to baseline.",
                            badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                            badgeContent = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        GuidanceStepCard(
                            stepNumber = "02",
                            title = "Switch to chronological 'Following' feed",
                            instructions = "Avoid the infinite algorithmic Explore feed:\n1. On the Instagram Home tab, tap the top-left 'Instagram' logo.\n2. Tap 'Following' or 'Favorites'.\nThis loads a chronological feed containing only accounts you chose to follow.",
                            badgeContainer = MaterialTheme.colorScheme.secondaryContainer,
                            badgeContent = MaterialTheme.colorScheme.onSecondaryContainer
                        )

                        GuidanceStepCard(
                            stepNumber = "03",
                            title = "Train feed on intentional topics",
                            instructions = "Actively search and interact with your focus topics ($focusSummary):\n1. Search for educational creators in your focus areas.\n2. When an irrelevant Reel appears, tap the three dots (⋯) > 'Not interested'.\n3. In 'Suggested content', set 'Sensitive content' to 'Less'.",
                            badgeContainer = MaterialTheme.colorScheme.tertiaryContainer,
                            badgeContent = MaterialTheme.colorScheme.onTertiaryContainer
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        ExpressiveButton(
                            onClick = onOpenInstagramClick,
                            variant = ExpressiveButtonVariant.Primary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            ExpressiveText(text = "Open Instagram app settings")
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GuidanceStepCard(
                            stepNumber = "01",
                            title = "Pause or clear watch history",
                            instructions = "YouTube's recommendations are driven by your Watch History:\n1. Open YouTube > Tap your profile icon > Settings.\n2. Tap 'Manage all history'.\n3. Tap 'Controls' > 'Turn off' to pause watch history, or tap 'Delete' > 'Delete all time'.\nWhen Watch History is paused or empty, YouTube shows a clean search-first view.",
                            badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                            badgeContent = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        GuidanceStepCard(
                            stepNumber = "02",
                            title = "Use 'Not interested' feedback",
                            instructions = "To reduce viral shorts and sensational content:\n1. On any unwanted video card or Short, tap the three dots (⋮).\n2. Tap 'Not interested' or 'Don't recommend channel'.\n3. Within 10–15 ratings, YouTube stops suggesting that topic cluster.",
                            badgeContainer = MaterialTheme.colorScheme.secondaryContainer,
                            badgeContent = MaterialTheme.colorScheme.onSecondaryContainer
                        )

                        GuidanceStepCard(
                            stepNumber = "03",
                            title = "Browse via the 'Subscriptions' tab",
                            instructions = "Skip the default 'Home' feed:\n1. Keep only educational, high-signal channels subscribed.\n2. Open the 'Subscriptions' tab directly when opening YouTube.\n3. Turn off Autoplay in Settings > Autoplay to prevent algorithmic auto-progression.",
                            badgeContainer = MaterialTheme.colorScheme.tertiaryContainer,
                            badgeContent = MaterialTheme.colorScheme.onTertiaryContainer
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        ExpressiveButton(
                            onClick = onOpenYouTubeHistoryClick,
                            variant = ExpressiveButtonVariant.Primary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            ExpressiveText(text = "Manage YouTube history controls")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            ExpressiveButton(
                onClick = onBackClick,
                variant = ExpressiveButtonVariant.Outlined,
                modifier = Modifier.fillMaxWidth()
            ) {
                ExpressiveText(text = "Return to dashboard")
            }
        }
    }
}

@Composable
private fun GuidanceStepCard(
    stepNumber: String,
    title: String,
    instructions: String,
    badgeContainer: Color,
    badgeContent: Color
) {
    ExpressiveCard(
        variant = ExpressiveCardVariant.Standard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(badgeContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = badgeContent
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = instructions,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
