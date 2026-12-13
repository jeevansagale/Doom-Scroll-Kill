package com.example.doomscroller

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.doomscroller.domain.learning.QuestionBank
import com.example.doomscroller.domain.quotes.MotivationalQuoteEngine
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveFilterChip
import com.example.doomscroller.ui.components.ExpressiveSelectableCard
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.screens.InterruptionContent
import com.example.doomscroller.ui.screens.LearningGateContent
import com.example.doomscroller.ui.screens.OnboardingScreen
import com.example.doomscroller.ui.screens.PermissionSetupScreen
import com.example.doomscroller.ui.theme.DoomscrollerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun onboarding_displays_expressive_copy_and_triggers_setup_callback() {
        var continued = false
        composeTestRule.setContent {
            DoomscrollerTheme(dynamicColor = false) {
                OnboardingScreen(onContinueClick = { continued = true })
            }
        }

        composeTestRule.onNodeWithText("Mindful limits").assertExists()
        composeTestRule.onNodeWithText("Doomscroller").assertExists()
        composeTestRule.onNodeWithText("Focus with intention").assertExists()
        composeTestRule.onNodeWithText("Begin setup")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(continued)
    }

    @Test
    fun permission_setup_blocks_continue_until_usage_access_is_granted() {
        var continued = false
        composeTestRule.setContent {
            DoomscrollerTheme(dynamicColor = false) {
                PermissionSetupScreen(
                    hasUsageAccess = false,
                    hasNotificationPermission = false,
                    onContinueClick = { continued = true }
                )
            }
        }

        composeTestRule.onNodeWithText("System permissions").assertExists()
        composeTestRule.onNodeWithText("1. Usage stats access").assertExists()
        composeTestRule.onNodeWithText("Required").assertExists()
        composeTestRule.onNodeWithText("2. Notifications").assertExists()
        composeTestRule.onNodeWithText("Optional").assertExists()
        composeTestRule.onNodeWithText("Usage access required")
            .performScrollTo()
            .assertIsNotEnabled()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertFalse(continued)
    }

    @Test
    fun permission_setup_allows_continue_when_usage_access_is_granted() {
        var continued = false
        composeTestRule.setContent {
            DoomscrollerTheme(dynamicColor = false) {
                PermissionSetupScreen(
                    hasUsageAccess = true,
                    hasNotificationPermission = true,
                    onContinueClick = { continued = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Usage access authorized").assertExists()
        assertEquals(2, composeTestRule.onAllNodesWithText("Granted").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithText("Continue to dashboard")
            .performScrollTo()
            .assertIsEnabled()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(continued)
    }

    @Test
    fun expressive_buttons_respect_touch_targets_and_enabled_state() {
        var primaryClicks = 0
        var tonalClicks = 0
        var disabledClicks = 0

        composeTestRule.setContent {
            DoomscrollerTheme(dynamicColor = false) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpressiveButton(
                        onClick = { primaryClicks++ },
                        variant = ExpressiveButtonVariant.Primary
                    ) {
                        ExpressiveText(text = "Primary action")
                    }
                    ExpressiveButton(
                        onClick = { tonalClicks++ },
                        variant = ExpressiveButtonVariant.Tonal
                    ) {
                        ExpressiveText(text = "Tonal action")
                    }
                    ExpressiveButton(
                        onClick = { disabledClicks++ },
                        variant = ExpressiveButtonVariant.Outlined,
                        enabled = false
                    ) {
                        ExpressiveText(text = "Disabled action")
                    }
                }
            }
        }

        composeTestRule.onNodeWithText("Primary action")
            .assertIsEnabled()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeTestRule.onNodeWithText("Tonal action")
            .assertIsEnabled()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeTestRule.onNodeWithText("Disabled action")
            .assertIsNotEnabled()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, primaryClicks)
        assertEquals(1, tonalClicks)
        assertEquals(0, disabledClicks)
    }

    @Test
    fun expressive_selectable_card_and_filter_chip_expose_selection_semantics() {
        composeTestRule.setContent {
            DoomscrollerTheme(dynamicColor = false) {
                var selectedCard by remember { mutableStateOf(false) }
                var selectedChip by remember { mutableStateOf(false) }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExpressiveSelectableCard(
                        selected = selectedCard,
                        onClick = { selectedCard = !selectedCard }
                    ) {
                        ExpressiveText(text = "Option Alpha")
                    }
                    Row {
                        ExpressiveFilterChip(
                            selected = selectedChip,
                            onClick = { selectedChip = !selectedChip },
                            label = "Focus filter"
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithText("Option Alpha")
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotSelected()
            .performClick()
            .assertIsSelected()

        composeTestRule.onNodeWithText("Focus filter")
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotSelected()
            .performClick()
            .assertIsSelected()
    }

    @Test
    fun interruption_content_renders_pending_and_cooldown_states_calmly() {
        var leftApp = false
        var acknowledged = false
        var pendingState by mutableStateOf(true)

        composeTestRule.setContent {
            DoomscrollerTheme(dynamicColor = false) {
                InterruptionContent(
                    appName = "Short Video",
                    isPendingIntervention = pendingState,
                    isPenaltyActive = !pendingState,
                    ackRemainingSeconds = 42,
                    countdownFormatted = "04:30",
                    timerProgress = 0.7f,
                    ignoredCount = 2,
                    ignoredLimit = 3,
                    reminderIntervalMinutes = 15,
                    qualifyingUsageMinutes = 20,
                    restrictionDurationMinutes = 5,
                    onLeaveAppClick = { leftApp = true },
                    onAcknowledgeClick = { acknowledged = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Enforcement notice").assertExists()
        composeTestRule.onNodeWithText("Short Video").assertExists()
        composeTestRule.onNodeWithText("Pause and check in").assertExists()
        composeTestRule.onNodeWithText("Automatic restriction in").assertExists()
        composeTestRule.onNodeWithText("42s").assertExists()
        composeTestRule.onNodeWithText("Acknowledge & continue")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(acknowledged)

        pendingState = false
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Penalty cooldown active").assertExists()
        composeTestRule.onNodeWithText("Time remaining in cooldown").assertExists()
        composeTestRule.onNodeWithText("04:30").assertExists()
        composeTestRule.onNodeWithText("Exit to home screen")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(leftApp)
    }

    @Test
    fun learning_gate_content_supports_option_selection_feedback_and_release() {
        val question = QuestionBank.allQuestions.first()
        val quote = MotivationalQuoteEngine.allQuotes.first()
        var gateFinished by mutableStateOf(false)
        var penaltyActive by mutableStateOf(true)
        var submitted = false
        var released = false

        composeTestRule.setContent {
            DoomscrollerTheme(dynamicColor = false) {
                var selectedOption by remember { mutableStateOf<String?>(null) }
                var incorrect by remember { mutableStateOf(false) }
                var feedback by remember { mutableStateOf<String?>(null) }

                LearningGateContent(
                    appName = "Social Feed",
                    quote = quote,
                    isPenaltyActive = penaltyActive,
                    cooldownFormatted = "02:15",
                    isGateFinished = gateFinished,
                    answeredCount = 0,
                    totalQuestions = 2,
                    activeQuestion = question,
                    shuffledOptions = question.options,
                    selectedOption = selectedOption,
                    feedbackMessage = feedback,
                    isIncorrectAnswer = incorrect,
                    isSubmitting = false,
                    onOptionSelect = { option ->
                        selectedOption = option
                        incorrect = false
                        feedback = null
                    },
                    onSubmitAnswer = {
                        submitted = true
                        if (selectedOption != question.correctAnswer) {
                            incorrect = true
                            feedback = question.explanation
                        }
                    },
                    onReleaseRestriction = { released = true },
                    onLeaveAppClick = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Learning gate").assertExists()
        composeTestRule.onNodeWithText("Step 1 of 2").assertExists()
        composeTestRule.onNodeWithText(question.questionText).assertExists()

        val wrongOption = question.options.first { it != question.correctAnswer }
        composeTestRule.onNodeWithText(wrongOption)
            .performScrollTo()
            .assertIsNotSelected()
            .performClick()
            .assertIsSelected()

        composeTestRule.onNodeWithText("Submit answer")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        assertTrue(submitted)

        composeTestRule.onNodeWithText("Not quite — try another option").assertExists()

        gateFinished = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Reflection ready").assertExists()
        composeTestRule.onNodeWithText("Cooldown still active").assertExists()

        penaltyActive = false
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Both conditions met: restriction ready to release")
            .assertExists()
        composeTestRule.onNodeWithText("Release restriction & resume")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(released)
    }
}
