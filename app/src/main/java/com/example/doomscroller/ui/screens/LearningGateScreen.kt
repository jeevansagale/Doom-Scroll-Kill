package com.example.doomscroller.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.style.Style
import androidx.compose.foundation.style.contentPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.doomscroller.domain.EnforcementEvent
import com.example.doomscroller.domain.learning.EducationalQuestion
import com.example.doomscroller.domain.learning.QuestionBank
import com.example.doomscroller.domain.quotes.MotivationalQuote
import com.example.doomscroller.domain.quotes.MotivationalQuoteEngine
import com.example.doomscroller.ui.AppViewModel
import com.example.doomscroller.ui.components.ExpressiveBadgeTone
import com.example.doomscroller.ui.components.ExpressiveButton
import com.example.doomscroller.ui.components.ExpressiveButtonVariant
import com.example.doomscroller.ui.components.ExpressiveCard
import com.example.doomscroller.ui.components.ExpressiveCardVariant
import com.example.doomscroller.ui.components.ExpressiveProgressBar
import com.example.doomscroller.ui.components.ExpressiveSelectableCard
import com.example.doomscroller.ui.components.ExpressiveStatusBadge
import com.example.doomscroller.ui.components.ExpressiveText
import com.example.doomscroller.ui.theme.DoomscrollerTheme
import com.example.doomscroller.ui.theme.shapes
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun LearningGateScreen(
    packageName: String,
    viewModel: AppViewModel,
    onLeaveAppClick: () -> Unit,
    onGateCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Intercept back navigation so user cannot back-button into the blocked application
    BackHandler {
        onLeaveAppClick()
    }

    var session by remember(packageName) { mutableStateOf(viewModel.getOrInitLearningSession(packageName)) }
    val appName = remember(packageName) { viewModel.getAppName(packageName) }
    val activePenalties by viewModel.activePenalties.collectAsState()

    LaunchedEffect(packageName) {
        viewModel.enforcementManager.enforcementEvents.collect { event ->
            if (event is EnforcementEvent.PenaltyExpired && event.packageName == packageName) {
                onGateCompleted()
            }
        }
    }

    val quote = remember(session.activeQuoteId) {
        session.activeQuoteId?.let { MotivationalQuoteEngine.getQuoteById(it) }
            ?: MotivationalQuoteEngine.getQuoteForPackage(packageName)
    }

    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            currentTime = System.currentTimeMillis()
        }
    }

    val penaltyEndTime = session.enforcementEndTimeMillis
    val activePenalty = activePenalties[packageName]
    val isPenaltyActive = (session.isEnforcementActive || activePenalty != null) && currentTime < penaltyEndTime
    val remainingMillis = if (isPenaltyActive) (penaltyEndTime - currentTime).coerceAtLeast(0L) else 0L
    val remainingMinutes = (remainingMillis / 1000) / 60
    val remainingSeconds = (remainingMillis / 1000) % 60
    val cooldownFormatted = String.format(Locale.US, "%02d:%02d", remainingMinutes, remainingSeconds)

    val isGateFinished = session.isLearningGateCompleted || session.answeredQuestions.size >= 2

    val activeQuestion = remember(session.answeredQuestions.size, session.learningQuestions) {
        val qList = session.learningQuestions.mapNotNull { QuestionBank.getQuestionById(it) }
        val answeredCount = session.answeredQuestions.size
        if (answeredCount < qList.size) {
            qList[answeredCount]
        } else {
            qList.lastOrNull() ?: QuestionBank.allQuestions.first()
        }
    }

    val shuffledOptions = remember(activeQuestion.id) {
        activeQuestion.options.shuffled()
    }

    var selectedOption by remember(activeQuestion.id) { mutableStateOf<String?>(null) }
    var feedbackMessage by remember(activeQuestion.id) { mutableStateOf<String?>(null) }
    var isIncorrectAnswer by remember(activeQuestion.id) { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    LearningGateContent(
        appName = appName,
        quote = quote,
        isPenaltyActive = isPenaltyActive,
        cooldownFormatted = cooldownFormatted,
        isGateFinished = isGateFinished,
        answeredCount = session.answeredQuestions.size,
        totalQuestions = 2,
        activeQuestion = activeQuestion,
        shuffledOptions = shuffledOptions,
        selectedOption = selectedOption,
        feedbackMessage = feedbackMessage,
        isIncorrectAnswer = isIncorrectAnswer,
        isSubmitting = isSubmitting,
        onOptionSelect = { option ->
            selectedOption = option
            feedbackMessage = null
            isIncorrectAnswer = false
        },
        onSubmitAnswer = {
            val chosen = selectedOption ?: return@LearningGateContent
            if (isSubmitting) return@LearningGateContent
            isSubmitting = true

            val result = viewModel.submitLearningAnswer(
                packageName = packageName,
                questionId = activeQuestion.id,
                selectedOption = chosen
            )

            session = viewModel.getOrInitLearningSession(packageName)

            if (result.isCorrect) {
                feedbackMessage = null
                isIncorrectAnswer = false
                selectedOption = null
            } else {
                isIncorrectAnswer = true
                feedbackMessage = result.explanation
            }
            isSubmitting = false
        },
        onReleaseRestriction = {
            val released = viewModel.checkAndReleaseRestriction(packageName)
            if (released || (!session.isEnforcementActive && activePenalty == null)) {
                onGateCompleted()
            }
        },
        onLeaveAppClick = onLeaveAppClick,
        modifier = modifier
    )
}

@Composable
fun LearningGateContent(
    appName: String,
    quote: MotivationalQuote,
    isPenaltyActive: Boolean,
    cooldownFormatted: String,
    isGateFinished: Boolean,
    answeredCount: Int,
    totalQuestions: Int = 2,
    activeQuestion: EducationalQuestion?,
    shuffledOptions: List<String>,
    selectedOption: String?,
    feedbackMessage: String?,
    isIncorrectAnswer: Boolean,
    isSubmitting: Boolean,
    onOptionSelect: (String) -> Unit,
    onSubmitAnswer: () -> Unit,
    onReleaseRestriction: () -> Unit,
    onLeaveAppClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialIntSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val spatialOffsetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()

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
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Learning gate",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                ExpressiveStatusBadge(
                    text = if (isGateFinished) "Reflection ready" else "Step ${answeredCount + 1} of $totalQuestions",
                    tone = if (isGateFinished) ExpressiveBadgeTone.Positive else ExpressiveBadgeTone.Caution
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            ExpressiveCard(
                variant = ExpressiveCardVariant.Tonal,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Restricted application",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    ExpressiveStatusBadge(
                        text = if (isPenaltyActive) "Cooldown: $cooldownFormatted" else "Cooldown elapsed",
                        tone = if (isPenaltyActive) ExpressiveBadgeTone.Error else ExpressiveBadgeTone.Positive
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = quote,
                transitionSpec = {
                    fadeIn(animationSpec = effectsSpec) togetherWith fadeOut(animationSpec = effectsSpec)
                },
                label = "learning_quote_transition"
            ) { currentQuote ->
                ExpressiveCard(
                    variant = ExpressiveCardVariant.Standard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "“${currentQuote.text}”",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "— ${currentQuote.author} · ${currentQuote.category.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedContent(
                targetState = Pair(isGateFinished, activeQuestion?.id),
                transitionSpec = {
                    fadeIn(animationSpec = effectsSpec) togetherWith fadeOut(animationSpec = effectsSpec)
                },
                label = "learning_gate_stage"
            ) { (finished, _) ->
                if (finished) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ExpressiveCard(
                            variant = ExpressiveCardVariant.Hero,
                            style = Style {
                                shape(shapes.extraLarge)
                                contentPadding(24.dp)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ExpressiveStatusBadge(
                                    text = "$totalQuestions / $totalQuestions questions completed",
                                    tone = ExpressiveBadgeTone.Positive
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                Text(
                                    text = "Reflection",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "You could be learning something useful, building your skills, or working toward your goals. You chose to spend this time scrolling. Your next decision is still yours to make.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                if (isPenaltyActive) {
                                    ExpressiveCard(
                                        variant = ExpressiveCardVariant.Tonal,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "Cooldown still active",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "$cooldownFormatted remaining",
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Restriction will release once cooldown finishes.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    ExpressiveCard(
                                        variant = ExpressiveCardVariant.Tonal,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = DoomscrollerTheme.semanticColors.onPositiveContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Both conditions met: restriction ready to release",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        if (!isPenaltyActive) {
                            ExpressiveButton(
                                onClick = onReleaseRestriction,
                                variant = ExpressiveButtonVariant.Primary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ExpressiveText(text = "Release restriction & resume")
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        ExpressiveButton(
                            onClick = onLeaveAppClick,
                            variant = ExpressiveButtonVariant.Outlined,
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
                    }
                } else if (activeQuestion != null) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ExpressiveCard(
                            variant = ExpressiveCardVariant.Standard,
                            style = Style {
                                shape(shapes.large)
                                contentPadding(20.dp)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Question ${answeredCount + 1} of $totalQuestions",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                ExpressiveStatusBadge(
                                    text = "${activeQuestion.category.displayName} · ${activeQuestion.difficulty.name.lowercase().replaceFirstChar { it.uppercase() }}",
                                    tone = ExpressiveBadgeTone.Secondary
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            ExpressiveProgressBar(
                                progress = (answeredCount.toFloat() / totalQuestions.coerceAtLeast(1).toFloat())
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = activeQuestion.questionText,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                shuffledOptions.forEachIndexed { index, option ->
                                    val optionLetter = ('A' + index).toString()
                                    val isSelected = selectedOption == option

                                    ExpressiveSelectableCard(
                                        selected = isSelected,
                                        onClick = { onOptionSelect(option) },
                                        enabled = !isSubmitting,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = optionLetter,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        ExpressiveText(
                                            text = option,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = isIncorrectAnswer && !feedbackMessage.isNullOrBlank(),
                                enter = fadeIn(animationSpec = effectsSpec) + expandVertically(animationSpec = spatialIntSizeSpec),
                                exit = fadeOut(animationSpec = effectsSpec) + shrinkVertically(animationSpec = spatialIntSizeSpec)
                            ) {
                                Column {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    ExpressiveCard(
                                        variant = ExpressiveCardVariant.Alert,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Not quite — try another option",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = feedbackMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            ExpressiveButton(
                                onClick = onSubmitAnswer,
                                variant = ExpressiveButtonVariant.Primary,
                                enabled = selectedOption != null && !isSubmitting,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ExpressiveText(
                                    text = if (isSubmitting) "Validating…" else "Submit answer"
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        ExpressiveButton(
                            onClick = onLeaveAppClick,
                            variant = ExpressiveButtonVariant.Outlined,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            ExpressiveText(text = "Step away (exit to home)")
                        }
                    }
                }
            }
        }
    }
}
