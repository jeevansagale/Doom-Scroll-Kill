package com.example.doomscroller.domain

import com.example.doomscroller.data.EnforcementState
import com.example.doomscroller.data.PendingIntervention
import com.example.doomscroller.data.ReminderSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
            intervalMinutes = 5,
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
            intervalMinutes = 5,
            ignoredLimit = 3,
            dailyLimitMinutes = 10,
            reminderIntervalMinutes = 3,
            now = 100_000L
        )
        assertTrue(atQuota.second is EscalationDecision.SendReminder)
        val reminder = atQuota.second as EscalationDecision.SendReminder
        assertEquals(1, reminder.reminderNumber)
        assertEquals(3, reminder.intervalMinutes)
        assertEquals(10 * MINUTE, atQuota.first.lastReminderUsageMillis)
        assertEquals(EnforcementState.REMINDER_DUE, atQuota.first.currentState)
    }

    @Test
    fun `repeat reminders require additional monitored app usage not wall clock time`() {
        val firstSent = ReminderSession(
            packageName = packageName,
            qualifyingUsageMillis = 0L,
            reminderCount = 1,
            lastReminderTimeMillis = 100_000L,
            lastReminderUsageMillis = 10 * MINUTE,
            currentState = EnforcementState.REMINDER_SENT
        )

        val wallTimeOnly = evaluator.evaluate(
            session = firstSent,
            isForeground = true,
            currentUsageMillis = 10 * MINUTE,
            intervalMinutes = 5,
            ignoredLimit = 3,
            dailyLimitMinutes = 10,
            reminderIntervalMinutes = 3,
            now = 100_000L + 60 * MINUTE
        )
        assertTrue(wallTimeOnly.second is EscalationDecision.NoAction)

        val moreForegroundUse = evaluator.evaluate(
            session = firstSent,
            isForeground = true,
            currentUsageMillis = 13 * MINUTE,
            intervalMinutes = 5,
            ignoredLimit = 3,
            dailyLimitMinutes = 10,
            reminderIntervalMinutes = 3,
            now = 110_000L
        )
        assertTrue(moreForegroundUse.second is EscalationDecision.SendReminder)
        assertEquals(2, (moreForegroundUse.second as EscalationDecision.SendReminder).reminderNumber)
        assertEquals(0, moreForegroundUse.first.ignoredCount)
    }

    @Test
    fun `missed acknowledgments increment the configured ignored threshold`() {
        var session = ReminderSession(
            packageName = packageName,
            qualifyingUsageMillis = 5 * MINUTE,
            reminderCount = 1,
            lastReminderUsageMillis = 5 * MINUTE,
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
                intervalMinutes = 5,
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
            intervalMinutes = 5,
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
            intervalMinutes = 5,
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
    fun `acknowledgment resets consecutive ignores`() {
        val session = ReminderSession(
            packageName = packageName,
            reminderCount = 3,
            ignoredCount = 2,
            lastReminderTimeMillis = 10_000L,
            lastReminderUsageMillis = 12 * MINUTE,
            currentState = EnforcementState.REMINDER_SENT
        )
        val acknowledged = evaluator.acknowledge(session, now = 20_000L)
        assertEquals(0, acknowledged.ignoredCount)
        assertEquals(3, acknowledged.reminderCount)
        assertEquals(20_000L, acknowledged.lastReminderTimeMillis)
        assertTrue(acknowledged.isAcknowledged)
    }

    @Test
    fun `restriction release still requires both cooldown and learning gate`() {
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
            intervalMinutes = 5,
            ignoredLimit = 3,
            now = now + 4 * MINUTE
        )
        assertTrue(tooEarly.second is EscalationDecision.NoAction)
        assertTrue(tooEarly.first.isEnforcementActive)

        val ready = evaluator.evaluate(
            session = beforeCooldown,
            isForeground = true,
            currentUsageMillis = 15 * MINUTE,
            intervalMinutes = 5,
            ignoredLimit = 3,
            now = now + 5 * MINUTE
        )
        assertTrue(ready.second is EscalationDecision.PenaltyExpired)
        assertFalse(ready.first.isEnforcementActive)
        assertEquals(15 * MINUTE, ready.first.qualifyingUsageMillis)
    }

    companion object {
        private const val MINUTE = 60_000L
    }
}
