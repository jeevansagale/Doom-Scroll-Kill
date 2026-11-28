package com.example.doomscroller.domain

import android.util.Log
import com.example.doomscroller.data.EnforcementState
import com.example.doomscroller.data.PendingIntervention
import com.example.doomscroller.data.ReminderSession
import com.example.doomscroller.domain.learning.QuestionBank
import com.example.doomscroller.domain.quotes.MotivationalQuoteEngine

sealed class EscalationDecision {
    object NoAction : EscalationDecision()
    data class SendReminder(
        val packageName: String,
        val reminderNumber: Int,
        val ignoredCount: Int,
        val limitCount: Int,
        val intervalMinutes: Int,
        val eventId: String? = null,
        val deadlineMillis: Long? = null
    ) : EscalationDecision()
    data class TriggerEnforcement(
        val packageName: String,
        val ignoredCount: Int,
        val penaltyEndTimeMillis: Long,
        val reason: String = "ESCALATION_LIMIT_REACHED"
    ) : EscalationDecision()
    data class PenaltyExpired(
        val packageName: String
    ) : EscalationDecision()
}

data class AnswerResult(
    val isCorrect: Boolean,
    val explanation: String,
    val isCompleted: Boolean,
    val correctCount: Int,
    val totalRequired: Int = 2
)

class ReminderEscalationEvaluator {
    companion object {
        private const val TAG = "EnforcementStateMachine"
        const val DEFAULT_PENALTY_COOLDOWN_MILLIS = 5 * 60 * 1000L
        const val PENALTY_COOLDOWN_MILLIS = DEFAULT_PENALTY_COOLDOWN_MILLIS // Preserved for backwards compatibility
        const val ACKNOWLEDGMENT_TIMEOUT_MILLIS = 60 * 1000L // Exact 60-second acknowledgment deadline
    }

    private fun logTransition(
        packageName: String,
        fromState: EnforcementState,
        toState: EnforcementState,
        reason: String
    ) {
        Log.i(TAG, "[$packageName] TRANSITION: $fromState -> $toState | Reason: $reason")
    }

    /**
     * Evaluates the reminder and escalation state machine for a monitored package.
     *
     * State Machine Lifecycle:
     * MONITORING -> REMINDER_DUE -> REMINDER_SENT -> ESCALATION_DUE -> ENFORCING ->
     * LEARNING_GATE_REQUIRED -> LEARNING_GATE_IN_PROGRESS -> LEARNING_GATE_COMPLETED ->
     * RESTRICTION_RELEASED -> RECOVERED -> MONITORING
     *
     * @param session Current persisted session state for the package.
     * @param isForeground Whether the package is currently in the foreground.
     * @param currentUsageMillis Total daily or qualifying foreground usage in milliseconds.
     * @param intervalMinutes X — Configured reminder interval in minutes.
     * @param ignoredLimit Z — Configured consecutive ignored reminder limit before escalation.
     * @param restrictionDurationMinutes Configured restriction cooldown duration in minutes (default: 5).
     * @param pendingIntervention Active 60-second intervention deadline state if present.
     * @param now Current timestamp in milliseconds.
     */
    fun evaluate(
        session: ReminderSession,
        isForeground: Boolean,
        currentUsageMillis: Long,
        intervalMinutes: Int,
        ignoredLimit: Int,
        restrictionDurationMinutes: Int = 5,
        pendingIntervention: PendingIntervention? = null,
        now: Long = System.currentTimeMillis(),
        dailyLimitMinutes: Int = intervalMinutes,
        reminderIntervalMinutes: Int = intervalMinutes
    ): Pair<ReminderSession, EscalationDecision> {
        val dailyLimitMillis = dailyLimitMinutes.coerceIn(1, 300) * 60 * 1000L
        val reminderIntervalMillis = reminderIntervalMinutes.coerceIn(1, 60) * 60 * 1000L
        val penaltyCooldownMillis =
            (if (restrictionDurationMinutes in 1..1440) restrictionDurationMinutes else 5) * 60 * 1000L
        val safeIgnoredLimit = ignoredLimit.coerceIn(1, 10)

        // An active restriction is released only after BOTH conditions are satisfied.
        if (session.isEnforcementActive ||
            session.currentState == EnforcementState.COOLDOWN ||
            session.currentState == EnforcementState.NO_ACK ||
            session.currentState == EnforcementState.LEARNING_GATE_REQUIRED ||
            session.currentState == EnforcementState.LEARNING_GATE_IN_PROGRESS ||
            session.currentState == EnforcementState.LEARNING_GATE_COMPLETED
        ) {
            val cooldownElapsed = now >= session.enforcementEndTimeMillis
            if (cooldownElapsed && session.isLearningGateCompleted) {
                logTransition(
                    session.packageName,
                    session.currentState,
                    EnforcementState.RESTRICTION_RELEASED,
                    "Cooldown elapsed and learning gate completed"
                )
                val resetSession = ReminderSession(
                    packageName = session.packageName,
                    qualifyingUsageMillis = currentUsageMillis,
                    lastReminderUsageMillis = currentUsageMillis,
                    currentState = EnforcementState.MONITORING
                )
                return resetSession to EscalationDecision.PenaltyExpired(session.packageName)
            }

            val targetState = when {
                session.isLearningGateCompleted -> EnforcementState.LEARNING_GATE_COMPLETED
                session.answeredQuestions.isNotEmpty() -> EnforcementState.LEARNING_GATE_IN_PROGRESS
                session.hasEnforcedThisEpisode -> EnforcementState.LEARNING_GATE_REQUIRED
                else -> session.currentState
            }
            return session.copy(currentState = targetState) to EscalationDecision.NoAction
        }

        // A reminder is ignored only when its delivered notification's acknowledgment
        // deadline expires. A failed or rate-limited notification must never create a penalty.
        if (pendingIntervention != null &&
            !pendingIntervention.isAcknowledged &&
            !pendingIntervention.isTimedOut
        ) {
            return if (now >= pendingIntervention.deadlineMillis) {
                transitionToNoAck(
                    session = session,
                    eventId = pendingIntervention.eventId,
                    now = now,
                    restrictionDurationMinutes = restrictionDurationMinutes,
                    ignoredLimit = safeIgnoredLimit
                )
            } else {
                session to EscalationDecision.NoAction
            }
        }

        if (!isForeground) return session to EscalationDecision.NoAction

        // The per-app limit is the daily quota. The global reminder interval controls
        // how much additional foreground usage must pass before another reminder.
        if (currentUsageMillis < dailyLimitMillis) {
            return session to EscalationDecision.NoAction
        }

        val usageSinceBaseline = (currentUsageMillis - session.qualifyingUsageMillis).coerceAtLeast(0L)
        val usageSinceLastReminder =
            (currentUsageMillis - session.lastReminderUsageMillis).coerceAtLeast(0L)

        val reminderDue = when {
            session.reminderCount == 0 -> {
                // On a fresh install, the first reminder fires as soon as the daily
                // quota is reached. After a completed restriction, require new use.
                session.qualifyingUsageMillis == 0L ||
                    usageSinceBaseline >= reminderIntervalMillis
            }
            else -> usageSinceLastReminder >= reminderIntervalMillis
        }

        if (!reminderDue) return session to EscalationDecision.NoAction

        val reminderNumber = session.reminderCount + 1
        val eventId = java.util.UUID.randomUUID().toString()
        val deadlineMillis = now + ACKNOWLEDGMENT_TIMEOUT_MILLIS
        val updatedSession = session.copy(
            reminderCount = reminderNumber,
            lastReminderTimeMillis = now,
            lastReminderUsageMillis = currentUsageMillis,
            isAcknowledged = false,
            currentState = EnforcementState.REMINDER_DUE
        )

        logTransition(
            session.packageName,
            session.currentState,
            EnforcementState.REMINDER_DUE,
            "Daily quota reached; sending reminder #$reminderNumber with a 60-second acknowledgment window"
        )

        return updatedSession to EscalationDecision.SendReminder(
            packageName = session.packageName,
            reminderNumber = reminderNumber,
            ignoredCount = session.ignoredCount,
            limitCount = safeIgnoredLimit,
            intervalMinutes = reminderIntervalMinutes,
            eventId = eventId,
            deadlineMillis = deadlineMillis
        )
    }

    /**
     * Called when a reminder notification was successfully submitted to Android's notification system.
     * Transitions: REMINDER_DUE -> REMINDER_SENT
     */
    fun markReminderSent(session: ReminderSession): ReminderSession {
        logTransition(
            session.packageName,
            session.currentState,
            EnforcementState.REMINDER_SENT,
            "Reminder #${session.reminderCount} successfully submitted to notification system"
        )
        return session.copy(currentState = EnforcementState.REMINDER_SENT)
    }

    /**
     * Called when the configured enforcement action has been executed.
     * Transitions: ENFORCING -> LEARNING_GATE_REQUIRED
     */
    fun markEnforced(session: ReminderSession): ReminderSession {
        logTransition(
            session.packageName,
            session.currentState,
            EnforcementState.LEARNING_GATE_REQUIRED,
            "Enforcement action dispatched; learning gate required until 2 questions completed and cooldown elapses (${session.enforcementEndTimeMillis})"
        )
        return session.copy(
            currentState = EnforcementState.LEARNING_GATE_REQUIRED,
            hasEnforcedThisEpisode = true
        )
    }

    /**
     * Validates and submits an answer to a learning gate question.
     * Exactly 2 distinct questions must be answered correctly.
     * Incorrect answers do NOT advance the counter and return the concise explanation.
     */
    fun submitAnswer(
        session: ReminderSession,
        questionId: String,
        selectedOption: String
    ): Pair<ReminderSession, AnswerResult> {
        val question = QuestionBank.getQuestionById(questionId)
        if (question == null) {
            return session to AnswerResult(
                isCorrect = false,
                explanation = "Invalid question reference.",
                isCompleted = session.isLearningGateCompleted,
                correctCount = session.answeredQuestions.size
            )
        }

        val isCorrect = question.validateAnswer(selectedOption)
        if (!isCorrect) {
            // Incorrect answer: do not advance count, show explanation
            val updated = session.copy(currentState = EnforcementState.LEARNING_GATE_IN_PROGRESS)
            return updated to AnswerResult(
                isCorrect = false,
                explanation = question.explanation,
                isCompleted = false,
                correctCount = session.answeredQuestions.size
            )
        }

        // Correct answer
        val updatedAnswered = if (session.answeredQuestions.contains(questionId)) {
            session.answeredQuestions
        } else {
            session.answeredQuestions + questionId
        }

        val isCompleted = updatedAnswered.size >= 2
        val newState = if (isCompleted) {
            EnforcementState.LEARNING_GATE_COMPLETED
        } else {
            EnforcementState.LEARNING_GATE_IN_PROGRESS
        }

        logTransition(
            session.packageName,
            session.currentState,
            newState,
            "Answered question $questionId correctly (${updatedAnswered.size}/2 completed)"
        )

        val updatedSession = session.copy(
            answeredQuestions = updatedAnswered,
            isLearningGateCompleted = isCompleted,
            currentState = newState
        )

        return updatedSession to AnswerResult(
            isCorrect = true,
            explanation = question.explanation,
            isCompleted = isCompleted,
            correctCount = updatedAnswered.size
        )
    }

    /**
     * Transitions session to INTERVENTION_ACTIVE upon displaying an intervention.
     */
    fun transitionToIntervention(
        session: ReminderSession,
        eventId: String,
        now: Long = System.currentTimeMillis()
    ): ReminderSession {
        logTransition(
            session.packageName,
            session.currentState,
            EnforcementState.INTERVENTION_ACTIVE,
            "Intervention displayed (eventId=$eventId). 60s acknowledgment deadline started."
        )
        return session.copy(
            currentState = EnforcementState.INTERVENTION_ACTIVE,
            lastReminderTimeMillis = now,
            isAcknowledged = false
        )
    }

    /**
     * Automatic transition to NO_ACK state upon 60-second deadline expiration without acknowledgment.
     * Immediately activates the configured restriction and prepares learning questions.
     */
    fun transitionToNoAck(
        session: ReminderSession,
        eventId: String,
        now: Long = System.currentTimeMillis(),
        restrictionDurationMinutes: Int = 5,
        ignoredLimit: Int = 3
    ): Pair<ReminderSession, EscalationDecision> {
        val newIgnoredCount = session.ignoredCount + 1
        val safeIgnoredLimit = ignoredLimit.coerceIn(1, 10)

        if (newIgnoredCount < safeIgnoredLimit) {
            logTransition(
                session.packageName,
                session.currentState,
                EnforcementState.MONITORING,
                "Reminder acknowledgment expired (eventId=$eventId); ignored $newIgnoredCount/$safeIgnoredLimit"
            )
            return session.copy(
                ignoredCount = newIgnoredCount,
                isAcknowledged = false,
                currentState = EnforcementState.MONITORING
            ) to EscalationDecision.NoAction
        }

        val safeDuration = if (restrictionDurationMinutes in 1..1440) restrictionDurationMinutes else 5
        val penaltyEnd = now + safeDuration * 60 * 1000L
        val selectedQuote = MotivationalQuoteEngine.getQuoteForPackage(
            session.packageName,
            excludeId = session.activeQuoteId
        ).id
        val selectedQuestions = QuestionBank.selectDistinctQuestions(2).map { it.id }

        logTransition(
            session.packageName,
            session.currentState,
            EnforcementState.NO_ACK,
            "Ignored reminder threshold reached ($newIgnoredCount/$safeIgnoredLimit); activating $safeDuration-minute restriction"
        )

        val enforcedSession = session.copy(
            ignoredCount = newIgnoredCount,
            isEnforcementActive = true,
            enforcementStartTimeMillis = now,
            enforcementEndTimeMillis = penaltyEnd,
            currentState = EnforcementState.NO_ACK,
            hasEnforcedThisEpisode = false,
            activeQuoteId = selectedQuote,
            learningQuestions = selectedQuestions,
            answeredQuestions = emptyList(),
            isLearningGateCompleted = false
        )

        return enforcedSession to EscalationDecision.TriggerEnforcement(
            packageName = session.packageName,
            ignoredCount = newIgnoredCount,
            penaltyEndTimeMillis = penaltyEnd,
            reason = "NO_ACK_THRESHOLD_REACHED"
        )
    }

    /**
     * User explicitly acknowledges a reminder or intervention before the 60-second deadline.
     * Resets the consecutive ignored count to 0 and resets the interval timer.
     * Transitions: INTERVENTION_ACTIVE / REMINDER_DUE / REMINDER_SENT -> MONITORING
     */
    fun acknowledge(session: ReminderSession, now: Long = System.currentTimeMillis()): ReminderSession {
        logTransition(
            session.packageName,
            session.currentState,
            EnforcementState.MONITORING,
            "User acknowledged reminder/intervention before deadline. Resetting ignored count to 0."
        )
        return session.copy(
            ignoredCount = 0,
            isAcknowledged = true,
            lastReminderTimeMillis = now,
            currentState = EnforcementState.MONITORING
        )
    }

    /**
     * Resets active session when rule disabled or app removed.
     */
    fun reset(packageName: String): ReminderSession {
        return ReminderSession(packageName = packageName, currentState = EnforcementState.MONITORING)
    }
}
