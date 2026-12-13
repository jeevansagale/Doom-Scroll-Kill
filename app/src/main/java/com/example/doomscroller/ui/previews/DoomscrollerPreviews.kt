package com.example.doomscroller.ui.previews

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.doomscroller.data.AppRule
import com.example.doomscroller.data.PenaltyInfo
import com.example.doomscroller.data.monitor.UsageDataState
import com.example.doomscroller.domain.learning.EducationalQuestion
import com.example.doomscroller.domain.learning.QuestionCategory
import com.example.doomscroller.domain.learning.QuestionDifficulty
import com.example.doomscroller.domain.quotes.MotivationalQuote
import com.example.doomscroller.domain.quotes.QuoteCategory
import com.example.doomscroller.feature.discovery.domain.ContentItem
import com.example.doomscroller.feature.discovery.domain.ContentPlatform
import com.example.doomscroller.feature.discovery.ui.DiscoveryContent
import com.example.doomscroller.feature.discovery.ui.DiscoveryUiState
import com.example.doomscroller.feature.discovery.ui.components.ContentItemCard
import com.example.doomscroller.feature.discovery.ui.components.IntentionModalContent
import com.example.doomscroller.notes.FocusNote
import com.example.doomscroller.notes.FocusNoteType
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveFilterChip
import com.example.doomscroller.ui.components.ExpressiveIconButton
import com.example.doomscroller.ui.components.ExpressiveProgressBar
import com.example.doomscroller.ui.components.ExpressiveSelectableCard
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.screens.AppUsageCard
import com.example.doomscroller.ui.screens.DashboardContent
import com.example.doomscroller.ui.screens.InterruptionContent
import com.example.doomscroller.ui.screens.LearningGateContent
import com.example.doomscroller.ui.screens.NoteDetailContent
import com.example.doomscroller.ui.screens.NoteFilter
import com.example.doomscroller.ui.screens.NotesContent
import com.example.doomscroller.ui.screens.OnboardingScreen
import com.example.doomscroller.ui.screens.PermissionSetupScreen
import com.example.doomscroller.ui.screens.RecommendationGuidanceContent
import com.example.doomscroller.ui.theme.DoomscrollerTheme
import com.example.doomscroller.ui.theme.colors
import com.example.doomscroller.ui.theme.typography
import java.time.LocalDate

@Preview(name = "Light", uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
annotation class ThemePreviews

@Preview(name = "Phone", device = Devices.PHONE, showBackground = true)
@Preview(name = "Foldable", device = Devices.FOLDABLE, showBackground = true)
@Preview(name = "Tablet", device = Devices.TABLET, showBackground = true)
@Preview(name = "Desktop", device = Devices.DESKTOP, showBackground = true)
annotation class FormFactorPreviews

private object PreviewData {
    const val BASE_TIME_MILLIS = 1_760_000_000_000L

    val sampleRules = listOf(
        AppRule("com.instagram.android", limitMinutes = 20, isEnabled = true),
        AppRule("com.google.android.youtube", limitMinutes = 45, isEnabled = true),
        AppRule("com.zhiliaoapp.musically", limitMinutes = 15, isEnabled = false)
    )

    val sampleUsage = mapOf(
        "com.instagram.android" to 18L * 60_000L,
        "com.google.android.youtube" to 24L * 60_000L,
        "com.zhiliaoapp.musically" to 5L * 60_000L
    )

    val sampleAppNames = mapOf(
        "com.instagram.android" to "Instagram",
        "com.google.android.youtube" to "YouTube",
        "com.zhiliaoapp.musically" to "TikTok"
    )

    val samplePenalty = PenaltyInfo(
        packageName = "com.instagram.android",
        startTimeMillis = BASE_TIME_MILLIS - 60_000L,
        endTimeMillis = BASE_TIME_MILLIS + 240_000L,
        warningCount = 3,
        isAcknowledged = false
    )

    val sampleQuote = MotivationalQuote(
        id = "quote_preview_01",
        text = "Your attention is your life. What you pay attention to becomes your biography.",
        category = QuoteCategory.ATTENTION_FOCUS,
        author = "Mary Oliver"
    )

    val sampleQuestion = EducationalQuestion(
        id = "ref_preview_01",
        category = QuestionCategory.INTENTIONAL_VS_HABITUAL,
        difficulty = QuestionDifficulty.EASY,
        questionText = "What is the most effective way to distinguish between intentional phone use and automatic habit?",
        options = listOf(
            "State a specific purpose and time limit before unlocking the screen",
            "Keep checking notifications every few minutes just in case",
            "Rely entirely on willpower without changing any phone settings",
            "Open social media whenever you experience a brief pause"
        ),
        correctAnswer = "State a specific purpose and time limit before unlocking the screen",
        explanation = "Naming a concrete objective before unlocking brings conscious intention to an otherwise automatic motor reflex."
    )

    val sampleNotes = listOf(
        FocusNote(
            id = "note_1",
            title = "CUDA shared memory tiling",
            body = "Load sub-matrices into __shared__ memory tiles so global memory bandwidth stays coalesced across warps.",
            attachmentPath = "/notes/cuda_tiling.pdf",
            attachmentMimeType = "application/pdf",
            createdAtMillis = BASE_TIME_MILLIS - 86_400_000L,
            reminderAtMillis = BASE_TIME_MILLIS + 43_200_000L,
            reviewedAtMillis = null,
            type = FocusNoteType.AGENT_CONVERSATION
        ),
        FocusNote(
            id = "note_2",
            title = "Spaced repetition schedule",
            body = "Revisit high-signal architecture notes at 1 day, 3 days, and 7 days to move concepts into long-term recall.",
            attachmentPath = null,
            attachmentMimeType = null,
            createdAtMillis = BASE_TIME_MILLIS - 172_800_000L,
            reminderAtMillis = BASE_TIME_MILLIS - 3_600_000L,
            reviewedAtMillis = BASE_TIME_MILLIS - 1_800_000L,
            type = FocusNoteType.TEXT
        )
    )

    val sampleContentItems = listOf(
        ContentItem(
            id = "yt_preview_1",
            platform = ContentPlatform.YOUTUBE,
            title = "System Design Primer: Scalability & Caching",
            creator = "Gaurav Sen",
            url = "https://www.youtube.com/watch?v=xpDnVSmNFX0",
            durationText = "18 min",
            topic = "System Design",
            description = "Deep dive into distributed cache invalidation and read-through strategies.",
            isSaved = true
        ),
        ContentItem(
            id = "ig_preview_2",
            platform = ContentPlatform.INSTAGRAM,
            title = "Visualizing Attention Heads in Transformers",
            creator = "visual.ml",
            url = "https://www.instagram.com/",
            durationText = "4 min",
            topic = "AI & Mathematics",
            description = "Step-by-step geometric intuition for query-key dot products.",
            isSaved = false
        )
    )

    val sampleDiscoveryState = DiscoveryUiState(
        query = "System Design",
        selectedPlatform = ContentPlatform.ALL,
        isLoading = false,
        results = sampleContentItems,
        savedItems = listOf(sampleContentItems.first()),
        activeTab = 0,
        sourceNotice = "Curated educational resources without infinite feed recommendations."
    )
}

@OptIn(ExperimentalLayoutApi::class)
@ThemePreviews
@Composable
fun ExpressiveComponentsShowcasePreview() {
    DoomscrollerTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ExpressiveText(
                    text = "Compose Styles API showcase",
                    style = Style {
                        textStyle(typography.headlineSmall)
                        contentColor(colors.onSurface)
                    }
                )

                // Buttons
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpressiveText(
                        text = "ExpressiveButton variants",
                        style = Style {
                            textStyle(typography.titleSmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpressiveButton(
                            onClick = {},
                            variant = ExpressiveButtonVariant.Primary
                        ) {
                            ExpressiveText(text = "Primary")
                        }
                        ExpressiveButton(
                            onClick = {},
                            variant = ExpressiveButtonVariant.Tonal
                        ) {
                            ExpressiveText(text = "Tonal")
                        }
                        ExpressiveButton(
                            onClick = {},
                            variant = ExpressiveButtonVariant.Outlined
                        ) {
                            ExpressiveText(text = "Outlined")
                        }
                        ExpressiveButton(
                            onClick = {},
                            variant = ExpressiveButtonVariant.Destructive
                        ) {
                            ExpressiveText(text = "Destructive")
                        }
                        ExpressiveButton(
                            onClick = {},
                            variant = ExpressiveButtonVariant.Primary,
                            enabled = false
                        ) {
                            ExpressiveText(text = "Disabled")
                        }
                    }
                }

                // Icon buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveText(
                        text = "ExpressiveIconButton",
                        style = Style {
                            textStyle(typography.titleSmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    ExpressiveIconButton(onClick = {}) {
                        Icon(imageVector = Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                    ExpressiveIconButton(onClick = {}) {
                        Icon(imageVector = Icons.Rounded.Notifications, contentDescription = "Alerts")
                    }
                    ExpressiveIconButton(onClick = {}, enabled = false) {
                        Icon(imageVector = Icons.Rounded.Bookmark, contentDescription = "Saved")
                    }
                }

                // Cards
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressiveText(
                        text = "ExpressiveCard variants",
                        style = Style {
                            textStyle(typography.titleSmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    ExpressiveCard(
                        variant = ExpressiveCardVariant.Standard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ExpressiveText(text = "Standard card · surfaceContainerLow")
                    }
                    ExpressiveCard(
                        variant = ExpressiveCardVariant.Tonal,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ExpressiveText(text = "Tonal card · surfaceContainer")
                    }
                    ExpressiveCard(
                        variant = ExpressiveCardVariant.Hero,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ExpressiveText(text = "Hero card · primaryContainer")
                    }
                    ExpressiveCard(
                        variant = ExpressiveCardVariant.Alert,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ExpressiveText(text = "Alert card · errorContainer")
                    }
                }

                // Selectable cards & Filter chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpressiveText(
                        text = "Selectable & Filter controls",
                        style = Style {
                            textStyle(typography.titleSmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpressiveSelectableCard(
                            selected = true,
                            onClick = {},
                            modifier = Modifier.weight(1f)
                        ) {
                            ExpressiveText(text = "Selected option")
                        }
                        ExpressiveSelectableCard(
                            selected = false,
                            onClick = {},
                            modifier = Modifier.weight(1f)
                        ) {
                            ExpressiveText(text = "Unselected")
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpressiveFilterChip(
                            selected = true,
                            onClick = {},
                            label = "Focus active",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                        ExpressiveFilterChip(
                            selected = false,
                            onClick = {},
                            label = "Add topic",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                // Status badges
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpressiveText(
                        text = "ExpressiveStatusBadge tones",
                        style = Style {
                            textStyle(typography.titleSmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpressiveStatusBadge(text = "Neutral", tone = ExpressiveBadgeTone.Neutral)
                        ExpressiveStatusBadge(text = "Primary", tone = ExpressiveBadgeTone.Primary)
                        ExpressiveStatusBadge(text = "Secondary", tone = ExpressiveBadgeTone.Secondary)
                        ExpressiveStatusBadge(text = "Tertiary", tone = ExpressiveBadgeTone.Tertiary)
                        ExpressiveStatusBadge(text = "Positive", tone = ExpressiveBadgeTone.Positive)
                        ExpressiveStatusBadge(text = "Caution", tone = ExpressiveBadgeTone.Caution)
                        ExpressiveStatusBadge(text = "Error", tone = ExpressiveBadgeTone.Error)
                    }
                }

                // Progress bars
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpressiveText(
                        text = "ExpressiveProgressBar",
                        style = Style {
                            textStyle(typography.titleSmall)
                            contentColor(colors.onSurfaceVariant)
                        }
                    )
                    ExpressiveProgressBar(progress = 0.62f, isWarning = false)
                    Spacer(modifier = Modifier.height(2.dp))
                    ExpressiveProgressBar(progress = 0.94f, isWarning = true)
                }
            }
        }
    }
}

@FormFactorPreviews
@Composable
fun OnboardingScreenFormFactorPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        OnboardingScreen(onContinueClick = {})
    }
}

@ThemePreviews
@Composable
fun OnboardingScreenThemePreview() {
    DoomscrollerTheme(dynamicColor = false) {
        OnboardingScreen(onContinueClick = {})
    }
}

@FormFactorPreviews
@Composable
fun PermissionSetupScreenFormFactorPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        PermissionSetupScreen(
            hasUsageAccess = true,
            hasNotificationPermission = false
        )
    }
}

@ThemePreviews
@Composable
fun PermissionSetupScreenThemePreview() {
    DoomscrollerTheme(dynamicColor = false) {
        PermissionSetupScreen(
            hasUsageAccess = false,
            hasNotificationPermission = true
        )
    }
}

@ThemePreviews
@Composable
fun DashboardContentPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        DashboardContent(
            rules = PreviewData.sampleRules,
            hasUsageAccess = true,
            hasNotificationPermission = true,
            todayUsage = PreviewData.sampleUsage,
            totalExternalUsageMillis = 128L * 60_000L,
            usageDataState = UsageDataState.Success(
                date = LocalDate.of(2026, 4, 15),
                dayStartMillis = PreviewData.BASE_TIME_MILLIS - 28_800_000L,
                totalExternalUsageMillis = 128L * 60_000L,
                isEventsBased = true
            ),
            sessionQuote = PreviewData.sampleQuote,
            appNamesByPackage = PreviewData.sampleAppNames,
            activePenalty = PreviewData.samplePenalty,
            currentTimeMillis = PreviewData.BASE_TIME_MILLIS,
            onAddAppClick = {},
            onAppClick = {},
            onSettingsClick = {}
        )
    }
}

@ThemePreviews
@Composable
fun AppUsageCardPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppUsageCard(
                    rule = AppRule("com.instagram.android", limitMinutes = 20, isEnabled = true),
                    appName = "Instagram",
                    usedMinutes = 18,
                    onClick = {}
                )
                AppUsageCard(
                    rule = AppRule("com.zhiliaoapp.musically", limitMinutes = 15, isEnabled = false),
                    appName = "TikTok",
                    usedMinutes = 5,
                    onClick = {}
                )
            }
        }
    }
}

@ThemePreviews
@Composable
fun InterruptionPendingPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        InterruptionContent(
            appName = "Instagram",
            isPendingIntervention = true,
            isPenaltyActive = false,
            ackRemainingSeconds = 42,
            countdownFormatted = "00:42",
            timerProgress = 0.7f,
            ignoredCount = 2,
            ignoredLimit = 3,
            reminderIntervalMinutes = 5,
            qualifyingUsageMinutes = 16,
            restrictionDurationMinutes = 5,
            onLeaveAppClick = {},
            onAcknowledgeClick = {}
        )
    }
}

@ThemePreviews
@Composable
fun InterruptionPenaltyPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        InterruptionContent(
            appName = "Instagram",
            isPendingIntervention = false,
            isPenaltyActive = true,
            ackRemainingSeconds = 0,
            countdownFormatted = "04:15",
            timerProgress = 0.85f,
            ignoredCount = 3,
            ignoredLimit = 3,
            reminderIntervalMinutes = 5,
            qualifyingUsageMinutes = 21,
            restrictionDurationMinutes = 5,
            onLeaveAppClick = {},
            onAcknowledgeClick = {}
        )
    }
}

@ThemePreviews
@Composable
fun LearningGateQuestionPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        LearningGateContent(
            appName = "Instagram",
            quote = PreviewData.sampleQuote,
            isPenaltyActive = true,
            cooldownFormatted = "03:40",
            isGateFinished = false,
            answeredCount = 0,
            totalQuestions = 2,
            activeQuestion = PreviewData.sampleQuestion,
            shuffledOptions = PreviewData.sampleQuestion.options,
            selectedOption = PreviewData.sampleQuestion.options.first(),
            feedbackMessage = null,
            isIncorrectAnswer = false,
            isSubmitting = false,
            onOptionSelect = {},
            onSubmitAnswer = {},
            onReleaseRestriction = {},
            onLeaveAppClick = {}
        )
    }
}

@ThemePreviews
@Composable
fun LearningGateReflectionPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        LearningGateContent(
            appName = "Instagram",
            quote = PreviewData.sampleQuote,
            isPenaltyActive = false,
            cooldownFormatted = "00:00",
            isGateFinished = true,
            answeredCount = 2,
            totalQuestions = 2,
            activeQuestion = null,
            shuffledOptions = emptyList(),
            selectedOption = null,
            feedbackMessage = null,
            isIncorrectAnswer = false,
            isSubmitting = false,
            onOptionSelect = {},
            onSubmitAnswer = {},
            onReleaseRestriction = {},
            onLeaveAppClick = {}
        )
    }
}

@ThemePreviews
@Composable
fun RecommendationGuidanceContentPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        RecommendationGuidanceContent(
            selectedTab = 0,
            selectedInterests = listOf("Programming & Software Eng.", "AI & Machine Learning"),
            supportedInterests = listOf(
                "Programming & Software Eng.",
                "DSA & Interview Prep",
                "AI & Machine Learning",
                "Science & Mathematics"
            ),
            onTabSelect = {},
            onToggleInterest = {},
            onOpenInstagramClick = {},
            onOpenYouTubeHistoryClick = {},
            onBackClick = {}
        )
    }
}

@ThemePreviews
@Composable
fun NotesContentPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        NotesContent(
            notes = PreviewData.sampleNotes,
            title = "Attention mechanisms summary",
            body = "Scaled dot-product attention stabilizes softmax gradients by dividing by sqrt(d_k).",
            reminderAtMillis = PreviewData.BASE_TIME_MILLIS + 86_400_000L,
            selectedPresetDays = 1,
            canScheduleNotifications = true,
            errorMessage = null,
            selectedFilter = NoteFilter.ALL,
            pendingDeleteNote = null,
            onTitleChange = {},
            onBodyChange = {},
            onFilterChange = {},
            onImportDocumentClick = {},
            onQuickReminderClick = {},
            onChooseDateTimeClick = {},
            onSaveNoteClick = {},
            onEnableNotificationsClick = {},
            onDismissErrorClick = {},
            onOpenAttachment = {},
            onOpenQuickRead = {},
            onMarkReviewed = {},
            onRequestDelete = {},
            onConfirmDelete = {},
            onDismissDelete = {},
            onBackClick = {}
        )
    }
}

@ThemePreviews
@Composable
fun NoteDetailContentPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Box(modifier = Modifier.padding(16.dp)) {
                NoteDetailContent(
                    note = PreviewData.sampleNotes.first(),
                    onOpenAttachment = {},
                    onReviewed = {},
                    onSnooze = {}
                )
            }
        }
    }
}

@ThemePreviews
@Composable
fun DiscoveryContentPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        DiscoveryContent(
            uiState = PreviewData.sampleDiscoveryState,
            onBackClick = {},
            onTabSelect = {},
            onQueryChange = {},
            onTopicPillClick = {},
            onPlatformSelect = {},
            onOpenItemClick = {},
            onToggleSaveClick = {},
            onConfirmIntention = { _, _ -> },
            onDismissIntention = {}
        )
    }
}

@ThemePreviews
@Composable
fun ContentItemCardPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Box(modifier = Modifier.padding(16.dp)) {
                ContentItemCard(
                    item = PreviewData.sampleContentItems.first(),
                    onOpenClick = {},
                    onToggleSaveClick = {}
                )
            }
        }
    }
}

@ThemePreviews
@Composable
fun IntentionModalContentPreview() {
    DoomscrollerTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Box(modifier = Modifier.padding(16.dp)) {
                IntentionModalContent(
                    item = PreviewData.sampleContentItems.first(),
                    selectedMinutes = 10,
                    onSelectMinutes = {},
                    onConfirm = {},
                    onDismiss = {}
                )
            }
        }
    }
}
