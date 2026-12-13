package com.example.doomscroller.domain

import com.example.doomscroller.data.AppRule
import com.example.doomscroller.data.EnforcementState
import com.example.doomscroller.data.PenaltyInfo
import com.example.doomscroller.data.PendingIntervention
import com.example.doomscroller.data.ReminderSession
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class FakeEnforcementPreferences : EnforcementPreferences {
    var rules: MutableMap<String, AppRule> = mutableMapOf()
    var sessions: MutableMap<String, ReminderSession> = mutableMapOf()
    var pending: MutableMap<String, PendingIntervention> = mutableMapOf()
    var penalties: MutableMap<String, PenaltyInfo> = mutableMapOf()
    var history: MutableMap<String, List<Long>> = mutableMapOf()
    var lastActive: MutableMap<String, Long> = mutableMapOf()
    var reminderInterval: Int = 5
    var capPer15Min: Int = 3
    var ignoredLimit: Int = 3
    var restrictionDuration: Int = 5
    var destinationPkg: String? = null
    var lastQuoteId: String? = null

    override fun getRule(packageName: String): AppRule? = rules[packageName]
    override fun getReminderSession(packageName: String): ReminderSession =
        sessions[packageName] ?: ReminderSession(packageName = packageName)

    override fun saveReminderSession(session: ReminderSession) {
        sessions[session.packageName] = session
    }

    override fun clearReminderSession(packageName: String) {
        sessions.remove(packageName)
    }

    override fun getAllReminderSessions(): Map<String, ReminderSession> = sessions.toMap()
    override fun getPendingIntervention(packageName: String): PendingIntervention? = pending[packageName]
    override fun savePendingIntervention(intervention: PendingIntervention) {
        pending[intervention.packageName] = intervention
    }

    override fun clearPendingIntervention(packageName: String) {
        pending.remove(packageName)
    }

    override fun getAllPendingInterventions(): Map<String, PendingIntervention> = pending.toMap()
    override fun getActivePenalty(packageName: String): PenaltyInfo? = penalties[packageName]
    override fun getAllActivePenalties(): Map<String, PenaltyInfo> = penalties.toMap()
    override fun saveActivePenalty(penalty: PenaltyInfo) {
        penalties[penalty.packageName] = penalty
    }

    override fun clearActivePenalty(packageName: String) {
        penalties.remove(packageName)
    }

    override fun getIgnoredReminderLimit(): Int = ignoredLimit
    override fun getRestrictionDurationMinutes(): Int = restrictionDuration
    override fun getDestinationPackage(): String? = destinationPkg
    override fun getLastDisplayedQuoteId(): String? = lastQuoteId
    override fun saveLastDisplayedQuoteId(quoteId: String) {
        lastQuoteId = quoteId
    }

    override fun getReminderIntervalMinutes(): Int = reminderInterval
    override fun setReminderIntervalMinutes(minutes: Int) {
        reminderInterval = minutes.coerceIn(1, 60)
    }

    override fun getReminderCapPer15Min(): Int = capPer15Min
    override fun setReminderCapPer15Min(cap: Int) {
        capPer15Min = cap.coerceIn(1, 6)
    }

    override fun getNotificationHistory(packageName: String): List<Long> = history[packageName] ?: emptyList()
    override fun saveNotificationHistory(packageName: String, timestamps: List<Long>) {
        history[packageName] = timestamps
    }

    override fun clearNotificationHistory(packageName: String) {
        history.remove(packageName)
    }

    override fun getLastActiveNotificationTime(packageName: String): Long = lastActive[packageName] ?: 0L
    override fun setLastActiveNotificationTime(packageName: String, time: Long) {
        lastActive[packageName] = time
    }

    override fun clearActiveReminderState(packageName: String) {
        lastActive.remove(packageName)
    }
}

class FakeEnforcementPlatformGateway : EnforcementPlatformGateway {
    override val selfPackageName: String = "com.example.doomscroller"
    var allowReminderNotification: Boolean = true
    var overlayGranted: Boolean = false
    val reminderCalls = mutableListOf<Int>()
    val reminderUsedMinutesCalls = mutableListOf<Int>()
    val warningCalls = mutableListOf<Int>()
    val cancelledWarnings = mutableListOf<String>()

    override fun isPackageLaunchable(packageName: String?): Boolean = !packageName.isNullOrBlank()
    override fun getAppName(packageName: String): String = packageName
    override fun hasOverlayPermission(): Boolean = overlayGranted
    override fun launchLearningGateOverlay(packageName: String): Boolean = overlayGranted
    override fun launchDestinationApp(packageName: String): Boolean = overlayGranted

    override fun showReminderNotification(
        packageName: String,
        appName: String,
        reminderNumber: Int,
        ignoredCount: Int,
        limitCount: Int,
        intervalMinutes: Int,
        usedMinutes: Int,
        eventId: String?
    ): Boolean {
        if (!allowReminderNotification) return false
        reminderCalls.add(reminderNumber)
        reminderUsedMinutesCalls.add(usedMinutes)
        return true
    }

    override fun showWarningNotification(
        packageName: String,
        appName: String,
        usedMinutes: Int,
        limitMinutes: Int,
        warningCount: Int,
        isPenaltyActive: Boolean,
        remainingSeconds: Int,
        ignoredRemindersCount: Int,
        destinationPackage: String?,
        destinationAppName: String?
    ): Boolean {
        warningCalls.add(usedMinutes)
        return true
    }

    override fun cancelWarningNotification(packageName: String) {
        cancelledWarnings.add(packageName)
    }
}

class EnforcementTest {
    private lateinit var prefs: FakeEnforcementPreferences
    private lateinit var gateway: FakeEnforcementPlatformGateway
    private var currentTime = 1_000_000L
    private lateinit var manager: EnforcementManager

    private val igPkg = "com.instagram.android"
    private val ytPkg = "com.google.android.youtube"
    private val testDate = LocalDate.of(2026, 10, 18)

    @Before
    fun setUp() {
        prefs = FakeEnforcementPreferences()
        gateway = FakeEnforcementPlatformGateway()
        currentTime = 1_000_000L
        manager = EnforcementManager(
            prefs = prefs,
            gateway = gateway,
            clock = { currentTime },
            dispatcher = Dispatchers.Unconfined,
            runStartupRecoveryAsync = false
        )
    }

    @After
    fun tearDown() {
        manager.shutdownForTesting()
    }

    @Test
    fun `unmonitored foreground app produces zero reminders and zero penalties`() {
        val rules = listOf(AppRule(igPkg, limitMinutes = 5, isEnabled = true))
        rules.forEach { prefs.rules[it.packageName] = it }

        manager.evaluateRules(
            usageMap = mapOf("com.android.settings" to 30 * MINUTE, igPkg to 10 * MINUTE),
            rules = rules,
            foregroundPackage = "com.android.settings",
            currentDate = testDate
        )

        assertTrue(gateway.reminderCalls.isEmpty())
        assertNull(prefs.getPendingIntervention(igPkg))
        assertNull(manager.getActivePenalty(igPkg))
    }

    @Test
    fun `blocked notification does not create pending intervention or increment ignoredCount`() {
        val rule = AppRule(igPkg, limitMinutes = 10, isEnabled = true)
        prefs.rules[igPkg] = rule
        gateway.allowReminderNotification = false

        manager.evaluateRules(
            usageMap = mapOf(igPkg to 10 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = igPkg,
            currentDate = testDate
        )

        assertNull(prefs.getPendingIntervention(igPkg))
        val session = manager.getReminderSession(igPkg)
        assertEquals(0, session.reminderCount)
        assertEquals(0, session.ignoredCount)
        assertFalse(session.isEnforcementActive)
    }

    @Test
    fun `reminder reports actual daily usage minutes and triggers enforcement only at ignored threshold`() {
        val rule = AppRule(igPkg, limitMinutes = 15, isEnabled = true)
        prefs.rules[igPkg] = rule
        prefs.reminderInterval = 5
        prefs.ignoredLimit = 2
        prefs.restrictionDuration = 10

        // 1. Quota reached at 15m -> Reminder #1 delivered with actual usedMinutes=15
        manager.evaluateRules(
            usageMap = mapOf(igPkg to 15 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = igPkg,
            currentDate = testDate
        )
        assertEquals(listOf(1), gateway.reminderCalls)
        assertEquals(listOf(15), gateway.reminderUsedMinutesCalls)
        val pending1 = prefs.getPendingIntervention(igPkg)
        assertNotNull(pending1)

        // 2. Miss ack 1 -> ignoredCount = 1 (< 2), no penalty yet
        currentTime += 60_000L
        assertTrue(manager.triggerNoAckTimeout(igPkg, pending1!!.eventId, currentTime))
        assertEquals(1, manager.getReminderSession(igPkg).ignoredCount)
        assertNull(manager.getActivePenalty(igPkg))

        // 3. Re-evaluating immediately with NO new foreground usage does not send reminder #2
        manager.evaluateRules(
            usageMap = mapOf(igPkg to 15 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = igPkg,
            currentDate = testDate
        )
        assertEquals(listOf(1), gateway.reminderCalls)

        // 4. Advance foreground usage by 5m (20m total) -> Reminder #2
        currentTime += 5 * MINUTE
        manager.evaluateRules(
            usageMap = mapOf(igPkg to 20 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = igPkg,
            currentDate = testDate
        )
        assertEquals(listOf(1, 2), gateway.reminderCalls)
        assertEquals(listOf(15, 20), gateway.reminderUsedMinutesCalls)
        val pending2 = prefs.getPendingIntervention(igPkg)!!

        // 5. Miss ack 2 -> ignoredCount = 2 == threshold -> Penalty activates for 10m
        currentTime += 60_000L
        assertTrue(manager.triggerNoAckTimeout(igPkg, pending2.eventId, currentTime))
        val penalty = manager.getActivePenalty(igPkg)
        assertNotNull(penalty)
        assertEquals(currentTime + 10 * MINUTE, penalty!!.endTimeMillis)
        assertEquals(listOf(20), gateway.warningCalls)
    }

    @Test
    fun `stale notification acknowledge after timeout cannot reset ignoredCount or clear active enforcement`() {
        val rule = AppRule(igPkg, limitMinutes = 5, isEnabled = true)
        prefs.rules[igPkg] = rule
        prefs.ignoredLimit = 1

        manager.evaluateRules(
            usageMap = mapOf(igPkg to 5 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = igPkg,
            currentDate = testDate
        )
        val eventId = prefs.getPendingIntervention(igPkg)!!.eventId

        // Timeout fires first -> activates enforcement
        currentTime += 60_000L
        assertTrue(manager.triggerNoAckTimeout(igPkg, eventId, currentTime))
        assertNotNull(manager.getActivePenalty(igPkg))
        assertEquals(1, manager.getReminderSession(igPkg).ignoredCount)

        // User taps stale "Acknowledge" button on old notification
        val staleResult = manager.acknowledgeIntervention(igPkg, eventId, currentTime + 5_000L)
        assertFalse("Stale acknowledge after timeout must be rejected", staleResult)
        assertNotNull("Active penalty must remain intact", manager.getActivePenalty(igPkg))
        assertEquals(1, manager.getReminderSession(igPkg).ignoredCount)
        assertTrue(manager.getReminderSession(igPkg).isEnforcementActive)
    }

    @Test
    fun `releasing restriction anchors qualifyingUsageMillis to current usage so reopening app does not re-remind immediately`() {
        val rule = AppRule(igPkg, limitMinutes = 5, isEnabled = true)
        prefs.rules[igPkg] = rule
        prefs.ignoredLimit = 1
        prefs.reminderInterval = 5
        prefs.restrictionDuration = 5

        // Trigger enforcement at 12m usage
        manager.evaluateRules(
            usageMap = mapOf(igPkg to 12 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = igPkg,
            currentDate = testDate
        )
        val eventId = prefs.getPendingIntervention(igPkg)!!.eventId
        currentTime += 60_000L
        manager.triggerNoAckTimeout(igPkg, eventId, currentTime)

        // Complete learning gate
        val session = manager.getOrInitLearningSession(igPkg)
        for (qId in session.learningQuestions) {
            val q = com.example.doomscroller.domain.learning.QuestionBank.getQuestionById(qId)!!
            manager.submitLearningAnswer(igPkg, qId, q.correctAnswer)
        }

        // Cooldown elapses -> release restriction via checkAndReleaseRestriction
        currentTime += 5 * MINUTE
        assertTrue(manager.checkAndReleaseRestriction(igPkg, currentDate = testDate))
        assertNull(manager.getActivePenalty(igPkg))
        assertEquals(12 * MINUTE, manager.getReminderSession(igPkg).qualifyingUsageMillis)

        // Reopening app at 12m (or 14m, < 5m new usage) must NOT re-remind immediately
        manager.evaluateRules(
            usageMap = mapOf(igPkg to 14 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = igPkg,
            currentDate = testDate
        )
        assertEquals(1, gateway.reminderCalls.size)

        // Once 5m of new foreground usage accrues (17m), reminder triggers again
        currentTime += 5 * MINUTE
        manager.evaluateRules(
            usageMap = mapOf(igPkg to 17 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = igPkg,
            currentDate = testDate
        )
        assertEquals(2, gateway.reminderCalls.size)
    }

    @Test
    fun `midnight rollover in evaluateRules clears prior-day ignoredCount and baseline`() {
        val rule = AppRule(ytPkg, limitMinutes = 10, isEnabled = true)
        prefs.rules[ytPkg] = rule
        prefs.ignoredLimit = 3
        prefs.sessions[ytPkg] = ReminderSession(
            packageName = ytPkg,
            qualifyingUsageMillis = 15 * MINUTE,
            reminderCount = 2,
            ignoredCount = 2,
            currentState = EnforcementState.MONITORING,
            sessionDate = testDate.toString()
        )

        val nextDay = testDate.plusDays(1)
        // Day 2: user reaches 10m daily quota. Should trigger Reminder #1 with ignoredCount = 0!
        manager.evaluateRules(
            usageMap = mapOf(ytPkg to 10 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = ytPkg,
            currentDate = nextDay
        )

        assertEquals(1, gateway.reminderCalls.size)
        val session = manager.getReminderSession(ytPkg)
        assertEquals(0, session.ignoredCount)
        assertEquals(1, session.reminderCount)
        assertEquals(nextDay.toString(), session.sessionDate)
    }

    @Test
    fun `launch intent policy rejects fabricated, expired, and malicious intents`() {
        val activeRule = AppRule(igPkg, limitMinutes = 10, isEnabled = true)
        val disabledRule = AppRule(igPkg, limitMinutes = 10, isEnabled = false)
        val activePenalty = PenaltyInfo(igPkg, 1_000L, 100_000L, 3)
        val expiredPenalty = PenaltyInfo(igPkg, 1_000L, 50_000L, 3)
        val activePending = PendingIntervention("ev-1", igPkg, 1_000L, 61_000L)
        val timedOutPending = activePending.copy(isTimedOut = true)
        val activeSession = ReminderSession(igPkg, isEnforcementActive = true)
        val inactiveSession = ReminderSession(igPkg, isEnforcementActive = false)

        assertEquals("unknown", LaunchIntentPolicy.sanitizePackageName("com.app;rm -rf /"))
        assertEquals("unknown", LaunchIntentPolicy.sanitizePackageName("../etc/passwd"))
        assertEquals(igPkg, LaunchIntentPolicy.sanitizePackageName(igPkg))

        // Learning Gate validation
        assertTrue(LaunchIntentPolicy.canOpenLearningGate(igPkg, activeRule, activePenalty, activeSession, now = 50_000L))
        assertFalse(LaunchIntentPolicy.canOpenLearningGate(igPkg, disabledRule, activePenalty, activeSession, now = 50_000L))
        assertFalse(LaunchIntentPolicy.canOpenLearningGate(igPkg, activeRule, expiredPenalty, activeSession, now = 50_000L))
        assertFalse(LaunchIntentPolicy.canOpenLearningGate(igPkg, activeRule, activePenalty, inactiveSession, now = 50_000L))
        assertFalse(LaunchIntentPolicy.canOpenLearningGate("unknown", activeRule, activePenalty, activeSession, now = 50_000L))

        // Interruption validation
        assertTrue(LaunchIntentPolicy.canOpenInterruption(igPkg, activeRule, activePending, null, inactiveSession, now = 30_000L))
        assertFalse(LaunchIntentPolicy.canOpenInterruption(igPkg, activeRule, timedOutPending, null, inactiveSession, now = 30_000L))
        assertFalse(LaunchIntentPolicy.canOpenInterruption(igPkg, activeRule, activePending, null, inactiveSession, now = 61_000L))
        assertTrue(LaunchIntentPolicy.canOpenInterruption(igPkg, activeRule, null, activePenalty, activeSession, now = 30_000L))
    }

    @Test
    fun `checkAndReleaseRestriction across midnight ignores stale Day 1 latestUsageMap and anchors to Day 2 usage`() {
        val rule = AppRule(igPkg, limitMinutes = 10, isEnabled = true)
        prefs.rules[igPkg] = rule
        prefs.ignoredLimit = 1
        prefs.reminderInterval = 5
        prefs.restrictionDuration = 5

        // Day 1: trigger enforcement at 20m usage -> populates latestUsageMap[igPkg] = 20m on testDate
        manager.evaluateRules(
            usageMap = mapOf(igPkg to 20 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = igPkg,
            currentDate = testDate
        )
        val eventId = prefs.getPendingIntervention(igPkg)!!.eventId
        currentTime += 60_000L
        manager.triggerNoAckTimeout(igPkg, eventId, currentTime)

        val session = manager.getOrInitLearningSession(igPkg)
        for (qId in session.learningQuestions) {
            val q = com.example.doomscroller.domain.learning.QuestionBank.getQuestionById(qId)!!
            manager.submitLearningAnswer(igPkg, qId, q.correctAnswer)
        }

        // Day 2 arrives before evaluateRules runs on Day 2; cooldown elapses and user taps release.
        // usageFallbackProvider returns 0L (Day 2 has 0 usage). Must NOT leak Day 1's 20m!
        currentTime += 5 * MINUTE
        val day2 = testDate.plusDays(1)
        assertTrue(manager.checkAndReleaseRestriction(igPkg, currentUsageMillis = null, currentDate = day2))
        val releasedSession = manager.getReminderSession(igPkg)
        assertEquals(0L, releasedSession.qualifyingUsageMillis)
        assertEquals(day2.toString(), releasedSession.sessionDate)

        // Day 2: reaching 10m daily quota must trigger Reminder #1 normally
        manager.evaluateRules(
            usageMap = mapOf(igPkg to 10 * MINUTE),
            rules = listOf(rule),
            foregroundPackage = igPkg,
            currentDate = day2
        )
        assertEquals(2, gateway.reminderCalls.size)
    }

    @Test
    fun `startup recovery purges already-timed-out and acknowledged pending interventions`() {
        val stalePrefs = FakeEnforcementPreferences()
        stalePrefs.rules[igPkg] = AppRule(igPkg, limitMinutes = 5, isEnabled = true)
        stalePrefs.pending[igPkg] = PendingIntervention(
            eventId = "stale-timed-out",
            packageName = igPkg,
            startTimeMillis = 100_000L,
            deadlineMillis = 160_000L,
            isAcknowledged = false,
            isTimedOut = true
        )
        stalePrefs.pending[ytPkg] = PendingIntervention(
            eventId = "stale-acked",
            packageName = ytPkg,
            startTimeMillis = 100_000L,
            deadlineMillis = 160_000L,
            isAcknowledged = true,
            isTimedOut = false
        )

        val recoveredManager = EnforcementManager(
            prefs = stalePrefs,
            gateway = FakeEnforcementPlatformGateway(),
            clock = { 200_000L },
            dispatcher = Dispatchers.Unconfined,
            runStartupRecoveryAsync = true
        )
        try {
            assertFalse(recoveredManager.hasActivePenaltiesOrInterventions())
            assertNull(stalePrefs.getPendingIntervention(igPkg))
            assertNull(stalePrefs.getPendingIntervention(ytPkg))
            assertNull(recoveredManager.getActivePenalty(igPkg))
        } finally {
            recoveredManager.shutdownForTesting()
        }
    }

    companion object {
        private const val MINUTE = 60_000L
    }
}
