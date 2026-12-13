package com.example.doomscroller.domain

import com.example.doomscroller.data.EnforcementState
import com.example.doomscroller.data.PendingIntervention
import com.example.doomscroller.data.ReminderSession
import com.example.doomscroller.domain.learning.QuestionBank
import com.example.doomscroller.domain.learning.QuestionCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderEscalationEvaluatorTest {
    private val evaluator = ReminderEscalationEvaluator()
    private val packageName = "com.instagram.android"

    @Test
    fun `daily quota triggers the first reminder independently of reminder cadence`() {
        val session = ReminderSession(packageName = packageName)
        val beforeQuota = evaluator.evaluate(
            session = session,
            isForeground = true,
            currentUsageMillis = 9 * MINUTE,
            ignoredLimit = 3,
            dailyLimitMinutes = 10,
            reminderIntervalMinutes = 3,
            now = 100_000L
        )
        assertTrue(beforeQuota.second is EscalationDecision.NoAction)

        val atQuota = evaluator.evaluate(
            session = session,
            isForeground = true,
            currentUsageMillis = 10 * MINUTE,
            ignoredLimit = 3,
            dailyLimitMinutes = 10,
            reminderIntervalMinutes = 3,
            now = 100_000L
        )
        assertTrue(atQuota.second is EscalationDecision.SendReminder)
        val reminder = atQuota.second as EscalationDecision.SendReminder
        assertEquals(1, reminder.reminderNumber)
        assertEquals(3, reminder.intervalMinutes)
        assertEquals(100_000L, atQuota.first.lastReminderTimeMillis)
        assertEquals(10 * MINUTE, atQuota.first.qualifyingUsageMillis)
        assertEquals(EnforcementState.REMINDER_DUE, atQuota.first.currentState)
    }

    @Test
    fun `repeat reminders require foreground usage delta and never trigger from wall-clock time in another app`() {
        val (firstSession, firstDecision) = evaluator.evaluate(
            session = ReminderSession(packageName = packageName),
            isForeground = true,
            currentUsageMillis = 10 * MINUTE,
            dailyLimitMinutes = 10,
            reminderIntervalMinutes = 3,
            ignoredLimit = 3,
            now = 100_000L
        )
        assertTrue(firstDecision is EscalationDecision.SendReminder)
        assertEquals(10 * MINUTE, firstSession.qualifyingUsageMillis)
        val sentSession = evaluator.markReminderSent(firstSession)

        // User spends 10 minutes of wall-clock time in another app; monitored usage stays 10m.
        // Returning to monitored app must NOT trigger an immediate repeat reminder.
        val wallClockOnly = evaluator.evaluate(
            session = sentSession,
            isForeground = true,
            currentUsageMillis = 10 * MINUTE,
            dailyLimitMinutes = 10,
            reminderIntervalMinutes = 3,
            ignoredLimit = 3,
            now = 100_000L + 10 * MINUTE
        )
        assertTrue(wallClockOnly.second is EscalationDecision.NoAction)

        // User adds 2 more minutes of monitored foreground usage (total 12m < 10m + 3m): still NoAction
        val beforeDelta = evaluator.evaluate(
            session = sentSession,
            isForeground = true,
            currentUsageMillis = 12 * MINUTE,
            dailyLimitMinutes = 10,
            reminderIntervalMinutes = 3,
            ignoredLimit = 3,
            now = 100_000L + 12 * MINUTE
        )
        assertTrue(beforeDelta.second is EscalationDecision.NoAction)

        // User reaches 3 minutes of new foreground usage (13m): triggers reminder #2 and advances baseline
        val afterDelta = evaluator.evaluate(
            session = sentSession,
            isForeground = true,
            currentUsageMillis = 13 * MINUTE,
            dailyLimitMinutes = 10,
            reminderIntervalMinutes = 3,
            ignoredLimit = 3,
            now = 100_000L + 13 * MINUTE
        )
        assertTrue(afterDelta.second is EscalationDecision.SendReminder)
        assertEquals(2, (afterDelta.second as EscalationDecision.SendReminder).reminderNumber)
        assertEquals(13 * MINUTE, afterDelta.first.qualifyingUsageMillis)
        assertEquals(0, afterDelta.first.ignoredCount)
    }

    @Test
    fun `missed acknowledgments increment the configured ignored threshold`() {
        var session = ReminderSession(
            packageName = packageName,
            qualifyingUsageMillis = 5 * MINUTE,
            reminderCount = 1,
            currentState = EnforcementState.REMINDER_SENT
        )

        repeat(2) { index ->
            val deadline = 200_000L + index * 100_000L
            val pending = PendingIntervention(
                eventId = "event-$index",
                packageName = packageName,
                startTimeMillis = deadline - 60_000L,
                deadlineMillis = deadline
            )
            val result = evaluator.evaluate(
                session = session,
                isForeground = false,
                currentUsageMillis = 5 * MINUTE,
                dailyLimitMinutes = 5,
                reminderIntervalMinutes = 5,
                ignoredLimit = 3,
                pendingIntervention = pending,
                now = deadline,
                restrictionDurationMinutes = 10
            )
            assertTrue(result.second is EscalationDecision.NoAction)
            assertEquals(index + 1, result.first.ignoredCount)
            assertFalse(result.first.isEnforcementActive)
            session = result.first
        }

        val finalPending = PendingIntervention(
            eventId = "event-final",
            packageName = packageName,
            startTimeMillis = 340_000L,
            deadlineMillis = 400_000L
        )
        val finalResult = evaluator.evaluate(
            session = session,
            isForeground = false,
            currentUsageMillis = 5 * MINUTE,
            dailyLimitMinutes = 5,
            reminderIntervalMinutes = 5,
            ignoredLimit = 3,
            pendingIntervention = finalPending,
            now = 400_000L,
            restrictionDurationMinutes = 10
        )
        assertTrue(finalResult.second is EscalationDecision.TriggerEnforcement)
        val enforcement = finalResult.second as EscalationDecision.TriggerEnforcement
        assertEquals(3, enforcement.ignoredCount)
        assertEquals(1_000_000L, enforcement.penaltyEndTimeMillis)
        assertTrue(finalResult.first.isEnforcementActive)
        assertEquals(EnforcementState.NO_ACK, finalResult.first.currentState)
    }

    @Test
    fun `failed or absent reminder acknowledgment state cannot create a restriction`() {
        val session = ReminderSession(packageName = packageName)
        val result = evaluator.evaluate(
            session = session,
            isForeground = true,
            currentUsageMillis = 2 * MINUTE,
            ignoredLimit = 1,
            dailyLimitMinutes = 5,
            reminderIntervalMinutes = 5,
            pendingIntervention = null,
            now = 50_000L
        )
        assertTrue(result.second is EscalationDecision.NoAction)
        assertFalse(result.first.isEnforcementActive)
    }

    @Test
    fun `acknowledgment resets consecutive ignores and anchors usage baseline`() {
        val session = ReminderSession(
            packageName = packageName,
            qualifyingUsageMillis = 10 * MINUTE,
            reminderCount = 3,
            ignoredCount = 2,
            lastReminderTimeMillis = 10_000L,
            currentState = EnforcementState.REMINDER_SENT
        )
        val acknowledged = evaluator.acknowledge(
            session = session,
            now = 20_000L,
            currentUsageMillis = 11 * MINUTE
        )
        assertEquals(0, acknowledged.ignoredCount)
        assertEquals(3, acknowledged.reminderCount)
        assertEquals(20_000L, acknowledged.lastReminderTimeMillis)
        assertEquals(11 * MINUTE, acknowledged.qualifyingUsageMillis)
        assertTrue(acknowledged.isAcknowledged)
    }

    @Test
    fun `restriction release requires both cooldown and learning gate`() {
        val now = 1_000_000L
        val (enforced, decision) = evaluator.transitionToNoAck(
            session = ReminderSession(packageName = packageName, ignoredCount = 2),
            eventId = "final",
            now = now,
            restrictionDurationMinutes = 5,
            ignoredLimit = 3
        )
        assertTrue(decision is EscalationDecision.TriggerEnforcement)

        val beforeCooldown = enforced.copy(
            isLearningGateCompleted = true,
            answeredQuestions = listOf("q-a", "q-b")
        )
        val tooEarly = evaluator.evaluate(
            session = beforeCooldown,
            isForeground = true,
            currentUsageMillis = 15 * MINUTE,
            dailyLimitMinutes = 5,
            reminderIntervalMinutes = 5,
            ignoredLimit = 3,
            now = now + 4 * MINUTE
        )
        assertTrue(tooEarly.second is EscalationDecision.NoAction)
        assertTrue(tooEarly.first.isEnforcementActive)

        val ready = evaluator.evaluate(
            session = beforeCooldown,
            isForeground = true,
            currentUsageMillis = 15 * MINUTE,
            dailyLimitMinutes = 5,
            reminderIntervalMinutes = 5,
            ignoredLimit = 3,
            now = now + 5 * MINUTE
        )
        assertTrue(ready.second is EscalationDecision.PenaltyExpired)
        assertFalse(ready.first.isEnforcementActive)
        assertEquals(15 * MINUTE, ready.first.qualifyingUsageMillis)
    }

    @Test
    fun `midnight rollover resets non-enforcing session counters and baseline`() {
        val day1 = LocalDate.of(2026, 10, 18)
        val day2 = LocalDate.of(2026, 10, 19)
        val day1Session = ReminderSession(
            packageName = packageName,
            qualifyingUsageMillis = 25 * MINUTE,
            reminderCount = 2,
            ignoredCount = 2,
            currentState = EnforcementState.MONITORING,
            sessionDate = day1.toString()
        )

        val (reset, decision) = evaluator.evaluate(
            session = day1Session,
            isForeground = true,
            currentUsageMillis = 2 * MINUTE,
            dailyLimitMinutes = 10,
            reminderIntervalMinutes = 5,
            ignoredLimit = 3,
            now = 2_000_000L,
            currentDate = day2
        )

        assertTrue(decision is EscalationDecision.NoAction)
        assertEquals(0L, reset.qualifyingUsageMillis)
        assertEquals(0, reset.reminderCount)
        assertEquals(0, reset.ignoredCount)
        assertEquals(day2.toString(), reset.sessionDate)
    }

    @Test
    fun `submitAnswer rejects wrong answers and completes only after 2 distinct correct answers`() {
        val q1 = QuestionBank.selectDistinctQuestions(2)[0]
        val q2 = QuestionBank.selectDistinctQuestions(2, excludeIds = setOf(q1.id))[0]
        val wrongOption = q1.options.first { it != q1.correctAnswer }

        val initial = ReminderSession(
            packageName = packageName,
            isEnforcementActive = true,
            learningQuestions = listOf(q1.id, q2.id),
            currentState = EnforcementState.LEARNING_GATE_REQUIRED
        )

        val (afterWrong, wrongResult) = evaluator.submitAnswer(initial, q1.id, wrongOption)
        assertFalse(wrongResult.isCorrect)
        assertFalse(wrongResult.isCompleted)
        assertEquals(0, wrongResult.correctCount)
        assertEquals(q1.explanation, wrongResult.explanation)

        val (afterFirst, firstResult) = evaluator.submitAnswer(afterWrong, q1.id, q1.correctAnswer)
        assertTrue(firstResult.isCorrect)
        assertFalse(firstResult.isCompleted)
        assertEquals(1, firstResult.correctCount)

        // Duplicate submission of q1 must not advance counter to 2
        val (afterDuplicate, dupResult) = evaluator.submitAnswer(afterFirst, q1.id, q1.correctAnswer)
        assertFalse(dupResult.isCompleted)
        assertEquals(1, dupResult.correctCount)

        val (afterSecond, secondResult) = evaluator.submitAnswer(afterDuplicate, q2.id, q2.correctAnswer)
        assertTrue(secondResult.isCorrect)
        assertTrue(secondResult.isCompleted)
        assertEquals(2, secondResult.correctCount)
        assertTrue(afterSecond.isLearningGateCompleted)
        assertEquals(EnforcementState.LEARNING_GATE_COMPLETED, afterSecond.currentState)
    }

    @Test
    fun `selectDistinctQuestions serves only digital wellbeing questions`() {
        val sampled = QuestionBank.selectDistinctQuestions(40)
        assertTrue(sampled.none { it.category == QuestionCategory.DSA })
    }

    companion object {
        private const val MINUTE = 60_000L
    }
}
