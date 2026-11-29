package com.example.doomscroller.domain

import com.example.doomscroller.data.EnforcementState
import com.example.doomscroller.data.PendingIntervention
import com.example.doomscroller.data.PreferencesManager
import com.example.doomscroller.data.ReminderSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestrictionEnforcementTest {
    private val evaluator = ReminderEscalationEvaluator()
    private val testPackage = "com.instagram.android"

    @Test
    fun `acknowledgment before deadline prevents an ignored reminder`() {
        val start = 100_000L
        val pending = PendingIntervention(
            eventId = "ack-before-deadline",
            packageName = testPackage,
            startTimeMillis = start,
            deadlineMillis = start + 60_000L
        )
        assertFalse(pending.isExpired(start + 59_000L))

        val session = ReminderSession(
            packageName = testPackage,
            reminderCount = 1,
            ignoredCount = 1,
            currentState = EnforcementState.REMINDER_SENT
        )
        val acknowledged = evaluator.acknowledge(session, now = start + 59_000L)
        assertEquals(0, acknowledged.ignoredCount)
        assertTrue(acknowledged.isAcknowledged)
        assertFalse(acknowledged.isEnforcementActive)
    }

    @Test
    fun `timeout is evaluated while app is backgrounded but respects ignored threshold`() {
        val start = 100_000L
        val session = ReminderSession(
            packageName = testPackage,
            reminderCount = 2,
            ignoredCount = 1,
            currentState = EnforcementState.REMINDER_SENT
        )
        val pending = PendingIntervention(
            eventId = "background-timeout",
            packageName = testPackage,
            startTimeMillis = start,
            deadlineMillis = start + 60_000L
        )

        val result = evaluator.evaluate(
            session = session,
            isForeground = false,
            currentUsageMillis = 6 * 60_000L,
            intervalMinutes = 5,
            ignoredLimit = 3,
            now = start + 60_000L,
            restrictionDurationMinutes = 10,
            pendingIntervention = pending
        )
        assertTrue(result.second is EscalationDecision.NoAction)
        assertEquals(2, result.first.ignoredCount)
        assertFalse(result.first.isEnforcementActive)
    }

    @Test
    fun `configured ignored threshold activates restriction exactly at threshold`() {
        val start = 500_000L
        val session = ReminderSession(
            packageName = testPackage,
            ignoredCount = 2,
            reminderCount = 3,
            currentState = EnforcementState.REMINDER_SENT
        )
        val (enforced, decision) = evaluator.transitionToNoAck(
            session = session,
            eventId = "third-miss",
            now = start,
            restrictionDurationMinutes = 15,
            ignoredLimit = 3
        )
        assertTrue(decision is EscalationDecision.TriggerEnforcement)
        val trigger = decision as EscalationDecision.TriggerEnforcement
        assertEquals(3, trigger.ignoredCount)
        assertEquals(start + 15 * 60_000L, trigger.penaltyEndTimeMillis)
        assertEquals(EnforcementState.NO_ACK, enforced.currentState)
        assertTrue(enforced.isEnforcementActive)
        assertEquals(2, enforced.learningQuestions.size)
    }

    @Test
    fun `restriction duration values are calculated accurately`() {
        val presets = PreferencesManager.RESTRICTION_PRESETS
        assertEquals(listOf(1, 5, 10, 15, 30, 60), presets)
        val now = 900_000L

        for (preset in presets) {
            val (session, decision) = evaluator.transitionToNoAck(
                session = ReminderSession(packageName = testPackage, ignoredCount = 2),
                eventId = "preset-$preset",
                now = now,
                restrictionDurationMinutes = preset,
                ignoredLimit = 3
            )
            assertTrue(decision is EscalationDecision.TriggerEnforcement)
            val expectedEnd = now + preset * 60_000L
            assertEquals(expectedEnd, (decision as EscalationDecision.TriggerEnforcement).penaltyEndTimeMillis)
            assertEquals(expectedEnd, session.enforcementEndTimeMillis)
        }
    }

    @Test
    fun `legacy five minute cooldown remains the default`() {
        assertEquals(5, PreferencesManager.DEFAULT_RESTRICTION_DURATION_MINUTES)
        assertEquals(5 * 60_000L, ReminderEscalationEvaluator.DEFAULT_PENALTY_COOLDOWN_MILLIS)
    }

    @Test
    fun `duplicate timeout cannot be processed after pending record is resolved`() {
        val pending = PendingIntervention(
            eventId = "resolved",
            packageName = testPackage,
            startTimeMillis = 1_000L,
            deadlineMillis = 61_000L
        )
        val resolved = pending.copy(isTimedOut = true)
        assertTrue(resolved.isTimedOut)
        assertFalse(!resolved.isAcknowledged && !resolved.isTimedOut)
    }
}
