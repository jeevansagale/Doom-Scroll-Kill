package com.example.doomscroller.domain

import com.example.doomscroller.data.EnforcementState
import com.example.doomscroller.data.ReminderSession
import com.example.doomscroller.domain.learning.QuestionBank
import com.example.doomscroller.domain.quotes.MotivationalQuoteEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndEdgeCaseTest {

    private val reminderEvaluator = ReminderEscalationEvaluator()

    @Test
    fun `dual condition release - cooldown elapsed but learning gate incomplete keeps restriction active`() {
        val now = 2_000_000L
        val session = ReminderSession(
            packageName = "com.instagram.android",
            isEnforcementActive = true,
            enforcementStartTimeMillis = now - 300_000L,
            enforcementEndTimeMillis = now - 1_000L,
            currentState = EnforcementState.COOLDOWN,
            isLearningGateCompleted = false
        )

        assertTrue(now >= session.enforcementEndTimeMillis)
        assertFalse(session.isLearningGateCompleted)
        assertFalse(session.isRestrictionSatisfied(now))
    }

    @Test
    fun `dual condition release - learning gate completed but cooldown still active keeps restriction active`() {
        val now = 2_000_000L
        val session = ReminderSession(
            packageName = "com.instagram.android",
            isEnforcementActive = true,
            enforcementStartTimeMillis = now - 180_000L,
            enforcementEndTimeMillis = now + 120_000L,
            currentState = EnforcementState.LEARNING_GATE_COMPLETED,
            isLearningGateCompleted = true
        )

        assertFalse(now >= session.enforcementEndTimeMillis)
        assertTrue(session.isLearningGateCompleted)
        assertFalse(session.isRestrictionSatisfied(now))
    }

    @Test
    fun `dual condition release - both cooldown elapsed and learning gate completed satisfies restriction`() {
        val now = 2_000_000L
        val session = ReminderSession(
            packageName = "com.instagram.android",
            isEnforcementActive = true,
            enforcementStartTimeMillis = now - 300_000L,
            enforcementEndTimeMillis = now - 1_000L,
            currentState = EnforcementState.RESTRICTION_RELEASED,
            isLearningGateCompleted = true
        )

        assertTrue(session.isRestrictionSatisfied(now))
    }

    @Test
    fun `intent package name validation safely rejects malicious strings`() {
        val maliciousPackages = listOf(
            "com.instagram.android;rm -rf /",
            "../etc/passwd",
            "<script>alert(1)</script>",
            "com.example.app\ncom.evil",
            "com.example.app & echo hacked",
            "   ",
            ""
        )

        for (malicious in maliciousPackages) {
            assertEquals("unknown", LaunchIntentPolicy.sanitizePackageName(malicious))
        }

        val legitimatePackages = listOf(
            "com.instagram.android",
            "com.google.android.youtube",
            "com.zhiliaoapp.musically",
            "com.snapchat.android"
        )

        for (legit in legitimatePackages) {
            assertEquals(legit, LaunchIntentPolicy.sanitizePackageName(legit))
        }
    }

    @Test
    fun `parameter boundary clamping in evaluator enforces valid ranges`() {
        val session = ReminderSession(packageName = "com.instagram.android")
        val (_, decision) = reminderEvaluator.evaluate(
            session = session,
            isForeground = true,
            currentUsageMillis = 60_000L,
            dailyLimitMinutes = -10,
            reminderIntervalMinutes = 999,
            ignoredLimit = 50,
            now = 1_000_000L
        )
        assertTrue(decision is EscalationDecision.SendReminder)
        val reminder = decision as EscalationDecision.SendReminder
        assertEquals(60, reminder.intervalMinutes)
        assertEquals(10, reminder.limitCount)
    }

    @Test
    fun `background state transition - app in background does not accumulate qualifying usage`() {
        val session = ReminderSession(
            packageName = "com.instagram.android",
            qualifyingUsageMillis = 2 * 60 * 1000L
        )

        val (newSession, decision) = reminderEvaluator.evaluate(
            session = session,
            isForeground = false,
            currentUsageMillis = 12 * 60 * 1000L,
            dailyLimitMinutes = 5,
            reminderIntervalMinutes = 5,
            ignoredLimit = 3,
            now = 1_000_000L + 10 * 60 * 1000L
        )

        assertTrue(decision is EscalationDecision.NoAction)
        assertEquals(2 * 60 * 1000L, newSession.qualifyingUsageMillis)
        assertEquals(0, newSession.reminderCount)
    }

    @Test
    fun `rapid switching between monitored apps maintains independent session tracking`() {
        var sessionA = ReminderSession(packageName = "com.instagram.android")
        var sessionB = ReminderSession(packageName = "com.google.android.youtube")

        val startTime = 1_000_000L
        var currentTime = startTime

        for (i in 0 until 10) {
            currentTime += 30 * 1000L
            val (updatedA, _) = reminderEvaluator.evaluate(
                session = sessionA,
                isForeground = true,
                currentUsageMillis = (i + 1) * 30 * 1000L,
                dailyLimitMinutes = 5,
                reminderIntervalMinutes = 5,
                ignoredLimit = 3,
                now = currentTime
            )
            sessionA = updatedA

            currentTime += 30 * 1000L
            val (updatedB, _) = reminderEvaluator.evaluate(
                session = sessionB,
                isForeground = true,
                currentUsageMillis = (i + 1) * 30 * 1000L,
                dailyLimitMinutes = 5,
                reminderIntervalMinutes = 5,
                ignoredLimit = 3,
                now = currentTime
            )
            sessionB = updatedB
        }

        assertEquals(5 * 60 * 1000L, sessionA.qualifyingUsageMillis)
        assertEquals(5 * 60 * 1000L, sessionB.qualifyingUsageMillis)
        assertEquals(1, sessionA.reminderCount)
        assertEquals(1, sessionB.reminderCount)
    }

    @Test
    fun `question bank integrity - all questions satisfy strict educational standards`() {
        val questions = QuestionBank.allQuestions
        assertTrue(questions.isNotEmpty())

        val ids = mutableSetOf<String>()
        for (q in questions) {
            assertTrue(ids.add(q.id))
            assertTrue(q.questionText.isNotBlank())
            assertEquals(4, q.options.size)
            assertEquals(4, q.options.distinct().size)
            assertTrue(q.options.contains(q.correctAnswer))
            assertTrue(q.explanation.isNotBlank())
            assertTrue(q.validateAnswer(q.correctAnswer))
            assertFalse(q.validateAnswer("Definite Wrong Answer"))
        }
    }

    @Test
    fun `question bank sampling - selectDistinctQuestions returns requested count and excludes solved`() {
        val questions = QuestionBank.selectDistinctQuestions(2)
        assertEquals(2, questions.size)
        assertTrue(questions[0].id != questions[1].id)

        val solvedId = questions[0].id
        val nextQuestions = QuestionBank.selectDistinctQuestions(2, excludeIds = setOf(solvedId))
        assertEquals(2, nextQuestions.size)
        assertFalse(nextQuestions.any { it.id == solvedId })
    }

    @Test
    fun `quote engine integrity - provides valid quotes for specific and general contexts`() {
        val igQuote = MotivationalQuoteEngine.getQuoteForPackage("com.instagram.android")
        assertNotNull(igQuote)
        assertTrue(igQuote.text.isNotBlank())
        assertEquals("instagram", igQuote.targetContext)

        val ytQuote = MotivationalQuoteEngine.getQuoteForPackage("com.google.android.youtube")
        assertNotNull(ytQuote)
        assertTrue(ytQuote.text.isNotBlank())
        assertEquals("youtube", ytQuote.targetContext)

        val fallbackQuote = MotivationalQuoteEngine.getQuoteForPackage("com.uncommon.game")
        assertNotNull(fallbackQuote)
        assertTrue(fallbackQuote.text.isNotBlank())
    }

    @Test
    fun `clock skew - backward time jump does not trigger false reminders or crashes`() {
        val startTime = 5_000_000L
        val session = ReminderSession(
            packageName = "com.instagram.android",
            qualifyingUsageMillis = 4 * 60 * 1000L,
            lastReminderTimeMillis = startTime
        )

        val (_, decision) = reminderEvaluator.evaluate(
            session = session,
            isForeground = true,
            currentUsageMillis = 4 * 60 * 1000L,
            dailyLimitMinutes = 5,
            reminderIntervalMinutes = 5,
            ignoredLimit = 3,
            now = startTime - 3_600_000L
        )

        assertTrue(decision is EscalationDecision.NoAction)
    }
}
