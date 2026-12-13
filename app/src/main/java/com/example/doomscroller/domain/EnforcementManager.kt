package com.example.doomscroller.domain

import android.content.Context
import com.example.doomscroller.data.AppRule
import com.example.doomscroller.data.EnforcementState
import com.example.doomscroller.data.PenaltyInfo
import com.example.doomscroller.data.PendingIntervention
import com.example.doomscroller.data.PreferencesManager
import com.example.doomscroller.data.ReminderSession
import com.example.doomscroller.domain.learning.QuestionBank
import com.example.doomscroller.domain.quotes.MotivationalQuoteEngine
import com.example.doomscroller.platform.AndroidDomainLogger
import com.example.doomscroller.platform.AndroidEnforcementGateway
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

sealed class EnforcementEvent {
    data class WarningTriggered(val packageName: String, val appName: String, val warningCount: Int, val isPenalty: Boolean) : EnforcementEvent()
    data class PenaltyExpired(val packageName: String) : EnforcementEvent()
}

class EnforcementManager internal constructor(
    private val prefs: EnforcementPreferences,
    private val gateway: EnforcementPlatformGateway,
    private val logger: DomainLogger = NoOpDomainLogger,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val usageFallbackProvider: (String) -> Long? = { null },
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    runStartupRecoveryAsync: Boolean = true
) {
    companion object {
        private const val TAG = "EnforcementManager"

        @Volatile
        private var INSTANCE: EnforcementManager? = null

        fun getInstance(context: Context): EnforcementManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: createDefault(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun createDefault(appContext: Context): EnforcementManager {
            val prefs = PreferencesManager(appContext)
            val gateway = AndroidEnforcementGateway(appContext)
            return EnforcementManager(
                prefs = prefs,
                gateway = gateway,
                logger = AndroidDomainLogger,
                usageFallbackProvider = { pkg -> gateway.getUsageFallback(pkg) },
                runStartupRecoveryAsync = true
            )
        }
    }

    private val stateLock = Any()
    private val reminderEscalationEvaluator = ReminderEscalationEvaluator(logger)
    val rateLimiter = NotificationRateLimiter(prefs, logger)

    private val managerScope = CoroutineScope(SupervisorJob() + dispatcher)
    private val timeoutJobs = ConcurrentHashMap<String, Job>()

    @Volatile
    private var latestUsageMap: Map<String, Long> = emptyMap()

    @Volatile
    private var latestUsageDate: LocalDate? = null

    private val _activePenalties = MutableStateFlow<Map<String, PenaltyInfo>>(emptyMap())
    val activePenalties: StateFlow<Map<String, PenaltyInfo>> = _activePenalties.asStateFlow()

    private val _activePenalty = MutableStateFlow<PenaltyInfo?>(null)
    val activePenalty: StateFlow<PenaltyInfo?> = _activePenalty.asStateFlow()

    private val _pendingInterventions = MutableStateFlow<Map<String, PendingIntervention>>(emptyMap())
    val pendingInterventions: StateFlow<Map<String, PendingIntervention>> = _pendingInterventions.asStateFlow()

    private val _enforcementEvents = MutableSharedFlow<EnforcementEvent>(extraBufferCapacity = 64)
    val enforcementEvents: SharedFlow<EnforcementEvent> = _enforcementEvents.asSharedFlow()

    init {
        if (runStartupRecoveryAsync) {
            // Fast in-memory snapshot restoration without blocking main-thread startup with Activity/Notification IPC.
            restoreInitialSnapshots(processOverdueTimeouts = false)
            managerScope.launch {
                recoverOverduePendingInterventions()
            }
        } else {
            restoreInitialSnapshots(processOverdueTimeouts = true)
        }
    }

    private fun restoreInitialSnapshots(processOverdueTimeouts: Boolean) {
        synchronized(stateLock) {
            val now = clock()
            val savedPenalties = prefs.getAllActivePenalties()
            val validPenalties = mutableMapOf<String, PenaltyInfo>()
            for ((pkg, penalty) in savedPenalties) {
                val session = prefs.getReminderSession(pkg)
                if (penalty.isExpired(now) && session.isLearningGateCompleted) {
                    logger.i(TAG, "Restored penalty for $pkg has elapsed and learning gate is done. Clearing.")
                    prefs.clearActivePenalty(pkg)
                } else {
                    logger.i(TAG, "Restored active penalty for $pkg: ${penalty.remainingMillis(now) / 1000}s remaining.")
                    validPenalties[pkg] = penalty
                }
            }
            _activePenalties.value = validPenalties
            _activePenalty.value = validPenalties.values.firstOrNull()

            val savedPending = prefs.getAllPendingInterventions()
            val activePendingMap = mutableMapOf<String, PendingIntervention>()
            for ((pkg, pending) in savedPending) {
                if (pending.isAcknowledged || pending.isTimedOut) {
                    prefs.clearPendingIntervention(pkg)
                } else if (now >= pending.deadlineMillis) {
                    if (processOverdueTimeouts) {
                        logger.i(TAG, "Restored pending intervention for $pkg is overdue. Triggering NO_ACK.")
                        triggerNoAckTimeoutLocked(pkg, pending.eventId, now)
                    } else {
                        activePendingMap[pkg] = pending
                    }
                } else {
                    logger.i(TAG, "Restored pending intervention for $pkg with ${(pending.deadlineMillis - now) / 1000}s remaining.")
                    activePendingMap[pkg] = pending
                    scheduleTimeoutJob(pkg, pending.eventId, pending.deadlineMillis - now)
                }
            }
            _pendingInterventions.value = activePendingMap
        }
    }

    private fun recoverOverduePendingInterventions() {
        synchronized(stateLock) {
            val now = clock()
            val savedPending = prefs.getAllPendingInterventions()
            for ((pkg, pending) in savedPending) {
                if (pending.isAcknowledged || pending.isTimedOut) {
                    prefs.clearPendingIntervention(pkg)
                    val updated = _pendingInterventions.value.toMutableMap()
                    updated.remove(pkg)
                    _pendingInterventions.value = updated
                } else if (now >= pending.deadlineMillis) {
                    logger.i(TAG, "Background recovery: pending intervention for $pkg is overdue. Triggering NO_ACK.")
                    triggerNoAckTimeoutLocked(pkg, pending.eventId, now)
                }
            }
        }
    }

    fun hasActivePenaltiesOrInterventions(): Boolean = synchronized(stateLock) {
        _activePenalties.value.isNotEmpty() || _pendingInterventions.value.isNotEmpty()
    }

    fun getActivePenalty(packageName: String): PenaltyInfo? = synchronized(stateLock) {
        _activePenalties.value[packageName]
    }

    fun isPackageLaunchable(packageName: String?): Boolean {
        return gateway.isPackageLaunchable(packageName)
    }

    fun evaluateRules(
        usageMap: Map<String, Long>,
        rules: List<AppRule>,
        foregroundPackage: String? = null,
        currentDate: LocalDate = LocalDate.now()
    ) {
        synchronized(stateLock) {
            val now = clock()
            latestUsageMap = usageMap.toMap()
            latestUsageDate = currentDate
            val monitoredRules = rules.filter { it.isEnabled }
            val monitoredPackageSet = monitoredRules.map { it.packageName }.toSet()
            val dateStr = currentDate.toString()

            // 0. Check existing pending interventions expiration, midnight rollover, and unmonitored cleanup
            val pendingMap = prefs.getAllPendingInterventions()
            for ((pkg, pending) in pendingMap) {
                if (pkg !in monitoredPackageSet || pending.isAcknowledged || pending.isTimedOut) {
                    prefs.clearPendingIntervention(pkg)
                    timeoutJobs.remove(pkg)?.cancel()
                    val updated = _pendingInterventions.value.toMutableMap()
                    updated.remove(pkg)
                    _pendingInterventions.value = updated
                } else if (now >= pending.deadlineMillis) {
                    logger.w(TAG, "evaluateRules: pending intervention for $pkg reached deadline. Triggering NO_ACK.")
                    triggerNoAckTimeoutLocked(pkg, pending.eventId, now)
                } else {
                    val session = prefs.getReminderSession(pkg)
                    if (session.sessionDate.isNotEmpty() && session.sessionDate != dateStr &&
                        !reminderEscalationEvaluator.isRestrictionPhase(session)
                    ) {
                        prefs.clearPendingIntervention(pkg)
                        timeoutJobs.remove(pkg)?.cancel()
                        val updated = _pendingInterventions.value.toMutableMap()
                        updated.remove(pkg)
                        _pendingInterventions.value = updated
                        prefs.saveReminderSession(ReminderSession(packageName = pkg, sessionDate = dateStr))
                    }
                }
            }

            // 1. Check existing active penalties expiration and unmonitored cleanup
            val currentPenalties = _activePenalties.value.toMutableMap()
            val expiredPackages = mutableListOf<String>()

            for ((pkg, penalty) in currentPenalties) {
                if (pkg !in monitoredPackageSet) {
                    expiredPackages.add(pkg)
                    prefs.clearActivePenalty(pkg)
                    prefs.clearReminderSession(pkg)
                    gateway.cancelWarningNotification(pkg)
                    rateLimiter.resetAll(pkg)
                    continue
                }

                val session = prefs.getReminderSession(pkg)
                val isCooldownElapsed = now >= penalty.endTimeMillis
                val isLearningCompleted = session.isLearningGateCompleted
                val rule = monitoredRules.find { it.packageName == pkg }
                val dailyLimitMinutes = rule?.limitMinutes ?: 5

                if (isCooldownElapsed && isLearningCompleted) {
                    expiredPackages.add(pkg)
                    prefs.clearActivePenalty(pkg)
                    gateway.cancelWarningNotification(pkg)
                    rateLimiter.onConditionEnded(pkg)

                    val usedMillis = usageMap[pkg] ?: 0L
                    val (resetSession, _) = reminderEscalationEvaluator.evaluate(
                        session = session,
                        isForeground = (pkg == foregroundPackage),
                        currentUsageMillis = usedMillis,
                        dailyLimitMinutes = dailyLimitMinutes,
                        reminderIntervalMinutes = prefs.getReminderIntervalMinutes(),
                        ignoredLimit = prefs.getIgnoredReminderLimit(),
                        restrictionDurationMinutes = prefs.getRestrictionDurationMinutes(),
                        now = now,
                        currentDate = currentDate
                    )
                    prefs.saveReminderSession(resetSession)

                    _enforcementEvents.tryEmit(EnforcementEvent.PenaltyExpired(pkg))
                    logger.i(TAG, "Both conditions met for $pkg: cooldown elapsed and learning gate completed. Cleared active penalty.")
                } else if (foregroundPackage == pkg) {
                    if (gateway.hasOverlayPermission()) {
                        gateway.launchLearningGateOverlay(pkg)
                    }

                    val appName = gateway.getAppName(pkg)
                    val usedMinutes = ((usageMap[pkg] ?: 0L) / 60000L).toInt()
                    val remainingSeconds = ((penalty.endTimeMillis - now).coerceAtLeast(0L) / 1000).toInt()

                    val rateLimit = rateLimiter.evaluateNotification(
                        packageName = pkg,
                        now = now,
                        isNewEpisode = false,
                        recordIfAllowed = true
                    )
                    if (rateLimit.allowed) {
                        val destPkg = prefs.getDestinationPackage()
                        val isDestValid = gateway.isPackageLaunchable(destPkg)
                        val destAppName = if (destPkg != null && isDestValid) gateway.getAppName(destPkg) else null

                        gateway.showWarningNotification(
                            packageName = pkg,
                            appName = appName,
                            usedMinutes = usedMinutes,
                            limitMinutes = dailyLimitMinutes,
                            warningCount = penalty.warningCount,
                            isPenaltyActive = true,
                            remainingSeconds = remainingSeconds,
                            ignoredRemindersCount = penalty.warningCount,
                            destinationPackage = if (isDestValid) destPkg else null,
                            destinationAppName = destAppName
                        )
                    } else {
                        logger.d(TAG, "Polling check: repeat notification for $pkg suppressed (${rateLimit.reason})")
                    }
                }
            }

            for (pkg in expiredPackages) {
                currentPenalties.remove(pkg)
            }
            _activePenalties.value = currentPenalties
            _activePenalty.value = currentPenalties.values.firstOrNull()

            // 2. Clean up reminder sessions for unmonitored packages
            val allSessions = prefs.getAllReminderSessions()
            for ((pkg, _) in allSessions) {
                if (pkg !in monitoredPackageSet) {
                    prefs.clearReminderSession(pkg)
                    gateway.cancelWarningNotification(pkg)
                }
            }

            // 3. Normalize midnight rollover and background states for monitored packages not in foreground
            val reminderIntervalMinutes = prefs.getReminderIntervalMinutes()
            val ignoredLimit = prefs.getIgnoredReminderLimit()
            val restrictionDuration = prefs.getRestrictionDurationMinutes()

            for (rule in monitoredRules) {
                if (rule.packageName != foregroundPackage) {
                    val session = prefs.getReminderSession(rule.packageName)
                    val needsMidnightReset = session.sessionDate.isNotEmpty() &&
                        session.sessionDate != dateStr &&
                        !reminderEscalationEvaluator.isRestrictionPhase(session)
                    if (needsMidnightReset || session.reminderCount > 0 || session.qualifyingUsageMillis > 0L) {
                        val usedMillis = usageMap[rule.packageName] ?: 0L
                        val (pausedSession, _) = reminderEscalationEvaluator.evaluate(
                            session = session,
                            isForeground = false,
                            currentUsageMillis = usedMillis,
                            dailyLimitMinutes = rule.limitMinutes,
                            reminderIntervalMinutes = reminderIntervalMinutes,
                            ignoredLimit = ignoredLimit,
                            restrictionDurationMinutes = restrictionDuration,
                            now = now,
                            currentDate = currentDate
                        )
                        prefs.saveReminderSession(pausedSession)
                    }
                }
            }

            // 4. Safe check: only evaluate active foreground monitored packages
            if (monitoredPackageSet.isEmpty() || foregroundPackage == null || foregroundPackage !in monitoredPackageSet) {
                return
            }

            // 5. If an active penalty is already in effect for foregroundPackage, do not send reminders
            if (_activePenalties.value.containsKey(foregroundPackage)) {
                return
            }

            val activeRule = monitoredRules.find { it.packageName == foregroundPackage } ?: return
            val usedMillis = usageMap[activeRule.packageName] ?: 0L
            val session = prefs.getReminderSession(foregroundPackage)
            val pendingIntervention = prefs.getPendingIntervention(foregroundPackage)

            val (updatedSession, decision) = reminderEscalationEvaluator.evaluate(
                session = session,
                isForeground = true,
                currentUsageMillis = usedMillis,
                dailyLimitMinutes = activeRule.limitMinutes,
                reminderIntervalMinutes = reminderIntervalMinutes,
                ignoredLimit = ignoredLimit,
                restrictionDurationMinutes = restrictionDuration,
                pendingIntervention = pendingIntervention,
                now = now,
                currentDate = currentDate
            )

            val appName = gateway.getAppName(foregroundPackage)

            when (decision) {
                is EscalationDecision.SendReminder -> {
                    val rateLimit = rateLimiter.evaluateNotification(
                        packageName = foregroundPackage,
                        now = now,
                        isNewEpisode = (decision.reminderNumber == 1),
                        recordIfAllowed = false
                    )

                    if (!rateLimit.allowed) {
                        logger.w(TAG, "Reminder suppressed for $foregroundPackage: ${rateLimit.reason}")
                        // Preserve pre-reminder session (with date stamped if newly initialized)
                        val preserved = if (session.sessionDate.isEmpty()) session.copy(sessionDate = dateStr) else session
                        prefs.saveReminderSession(preserved)
                    } else {
                        val usedMinutes = (usedMillis / 60000L).toInt()
                        val delivered = gateway.showReminderNotification(
                            packageName = foregroundPackage,
                            appName = appName,
                            reminderNumber = decision.reminderNumber,
                            ignoredCount = decision.ignoredCount,
                            limitCount = decision.limitCount,
                            intervalMinutes = decision.intervalMinutes,
                            usedMinutes = usedMinutes,
                            eventId = decision.eventId
                        )

                        if (delivered) {
                            if (decision.eventId != null && decision.deadlineMillis != null) {
                                val pending = PendingIntervention(
                                    eventId = decision.eventId,
                                    packageName = foregroundPackage,
                                    startTimeMillis = now,
                                    deadlineMillis = decision.deadlineMillis,
                                    isAcknowledged = false,
                                    isTimedOut = false
                                )
                                prefs.savePendingIntervention(pending)
                                val updatedMap = _pendingInterventions.value.toMutableMap()
                                updatedMap[foregroundPackage] = pending
                                _pendingInterventions.value = updatedMap
                                scheduleTimeoutJob(
                                    foregroundPackage,
                                    decision.eventId,
                                    (decision.deadlineMillis - now).coerceAtLeast(0L)
                                )
                            }

                            rateLimiter.evaluateNotification(
                                packageName = foregroundPackage,
                                now = now,
                                isNewEpisode = (decision.reminderNumber == 1),
                                recordIfAllowed = true
                            )
                            prefs.saveReminderSession(reminderEscalationEvaluator.markReminderSent(updatedSession))
                        } else {
                            logger.w(TAG, "Reminder was not delivered for $foregroundPackage; no acknowledgment deadline created")
                            val preserved = if (session.sessionDate.isEmpty()) session.copy(sessionDate = dateStr) else session
                            prefs.saveReminderSession(preserved)
                        }
                    }
                }
                is EscalationDecision.TriggerEnforcement -> {
                    logger.w(TAG, "ESCALATION ENFORCEMENT triggered for $foregroundPackage: ${decision.ignoredCount} reminders ignored.")
                    val cooldownSession = reminderEscalationEvaluator.markEnforced(updatedSession)
                    prefs.saveReminderSession(cooldownSession)

                    executeEnforcementActionLocked(
                        packageName = foregroundPackage,
                        endTimeMillis = decision.penaltyEndTimeMillis,
                        warningCount = decision.ignoredCount,
                        now = now
                    )
                }
                is EscalationDecision.PenaltyExpired -> {
                    logger.i(TAG, "Evaluator detected penalty expired for $foregroundPackage. Resuming monitoring.")
                    prefs.clearActivePenalty(foregroundPackage)
                    val updated = _activePenalties.value.toMutableMap()
                    updated.remove(foregroundPackage)
                    _activePenalties.value = updated
                    _activePenalty.value = updated.values.firstOrNull()
                    gateway.cancelWarningNotification(foregroundPackage)
                    rateLimiter.onConditionEnded(foregroundPackage)
                    prefs.saveReminderSession(updatedSession)
                    _enforcementEvents.tryEmit(EnforcementEvent.PenaltyExpired(foregroundPackage))
                }
                is EscalationDecision.NoAction -> {
                    prefs.saveReminderSession(updatedSession)
                }
            }
        }
    }

    private fun scheduleTimeoutJob(packageName: String, eventId: String, delayMillis: Long) {
        timeoutJobs[packageName]?.cancel()
        val job = managerScope.launch {
            if (delayMillis > 0) {
                delay(delayMillis)
            }
            triggerNoAckTimeout(packageName, eventId, clock())
        }
        timeoutJobs[packageName] = job
    }

    fun acknowledgeIntervention(
        packageName: String,
        eventId: String? = null,
        now: Long = clock()
    ): Boolean = synchronized(stateLock) {
        val pending = prefs.getPendingIntervention(packageName)
        if (pending == null) {
            val session = prefs.getReminderSession(packageName)
            // Never let a stale/expired notification ack wipe ignoredCount or clear active enforcement
            if (eventId != null ||
                session.isEnforcementActive ||
                _activePenalties.value.containsKey(packageName)
            ) {
                logger.w(
                    TAG,
                    "Rejected stale acknowledge for $packageName (pending=null, eventId=$eventId, enforcing=${session.isEnforcementActive})"
                )
                return false
            }
            if (session.currentState != EnforcementState.REMINDER_DUE &&
                session.currentState != EnforcementState.REMINDER_SENT &&
                session.currentState != EnforcementState.INTERVENTION_ACTIVE
            ) {
                return false
            }
            val currentUsage = latestUsageMap[packageName] ?: usageFallbackProvider(packageName) ?: session.qualifyingUsageMillis
            val updated = reminderEscalationEvaluator.acknowledge(session, now = now, currentUsageMillis = currentUsage)
            prefs.saveReminderSession(updated)
            gateway.cancelWarningNotification(packageName)
            rateLimiter.onConditionEnded(packageName)
            logger.i(TAG, "Direct reminder acknowledge for $packageName without pending intervention record.")
            return true
        }

        if (eventId != null && pending.eventId != eventId) {
            logger.w(TAG, "Stale acknowledge attempt for $packageName: eventId mismatch ($eventId vs ${pending.eventId})")
            return false
        }

        if (pending.isAcknowledged || pending.isTimedOut) {
            logger.i(TAG, "Intervention already resolved for $packageName (ack=${pending.isAcknowledged}, timedOut=${pending.isTimedOut})")
            return false
        }

        timeoutJobs.remove(packageName)?.cancel()

        prefs.clearPendingIntervention(packageName)

        val currentPendingMap = _pendingInterventions.value.toMutableMap()
        currentPendingMap.remove(packageName)
        _pendingInterventions.value = currentPendingMap

        val session = prefs.getReminderSession(packageName)
        val currentUsage = latestUsageMap[packageName] ?: usageFallbackProvider(packageName) ?: session.qualifyingUsageMillis
        val updatedSession = reminderEscalationEvaluator.acknowledge(
            session = session,
            now = now,
            currentUsageMillis = currentUsage
        )
        prefs.saveReminderSession(updatedSession)

        gateway.cancelWarningNotification(packageName)
        rateLimiter.onConditionEnded(packageName)
        logger.i(TAG, "User successfully acknowledged intervention for $packageName (eventId=${pending.eventId})")
        return true
    }

    fun triggerNoAckTimeout(
        packageName: String,
        eventId: String? = null,
        now: Long = clock()
    ): Boolean = synchronized(stateLock) {
        triggerNoAckTimeoutLocked(packageName, eventId, now)
    }

    private fun triggerNoAckTimeoutLocked(
        packageName: String,
        eventId: String? = null,
        now: Long = clock()
    ): Boolean {
        val pending = prefs.getPendingIntervention(packageName) ?: return false

        if (eventId != null && pending.eventId != eventId) {
            logger.w(TAG, "Stale timeout trigger for $packageName: eventId mismatch ($eventId vs ${pending.eventId})")
            return false
        }

        if (pending.isAcknowledged || pending.isTimedOut) {
            logger.i(TAG, "Intervention already resolved for $packageName (ack=${pending.isAcknowledged}, timedOut=${pending.isTimedOut})")
            return false
        }

        timeoutJobs.remove(packageName)?.cancel()

        prefs.clearPendingIntervention(packageName)

        val currentPendingMap = _pendingInterventions.value.toMutableMap()
        currentPendingMap.remove(packageName)
        _pendingInterventions.value = currentPendingMap

        val durationMinutes = prefs.getRestrictionDurationMinutes()
        val ignoredLimit = prefs.getIgnoredReminderLimit()
        val session = prefs.getReminderSession(packageName)
        val (updatedSession, decision) = reminderEscalationEvaluator.transitionToNoAck(
            session = session,
            eventId = pending.eventId,
            now = now,
            restrictionDurationMinutes = durationMinutes,
            ignoredLimit = ignoredLimit
        )

        if (decision is EscalationDecision.TriggerEnforcement) {
            logger.w(TAG, "NO_ACK threshold reached for $packageName (${decision.ignoredCount}/$ignoredLimit); activating restriction.")
            val enforcedSession = reminderEscalationEvaluator.markEnforced(updatedSession)
            prefs.saveReminderSession(enforcedSession)
            executeEnforcementActionLocked(
                packageName = packageName,
                endTimeMillis = decision.penaltyEndTimeMillis,
                warningCount = decision.ignoredCount,
                now = now
            )
        } else {
            prefs.saveReminderSession(updatedSession)
            logger.i(TAG, "NO_ACK recorded for $packageName; restriction threshold not reached.")
        }
        return true
    }

    private fun executeEnforcementActionLocked(
        packageName: String,
        endTimeMillis: Long,
        warningCount: Int,
        now: Long
    ) {
        gateway.cancelWarningNotification(packageName)

        val penalty = PenaltyInfo(
            packageName = packageName,
            startTimeMillis = now,
            endTimeMillis = endTimeMillis,
            warningCount = warningCount,
            isAcknowledged = false
        )
        prefs.saveActivePenalty(penalty)
        val updated = _activePenalties.value.toMutableMap()
        updated[penalty.packageName] = penalty
        _activePenalties.value = updated
        _activePenalty.value = penalty

        rateLimiter.evaluateNotification(
            packageName = packageName,
            now = now,
            isNewEpisode = true,
            recordIfAllowed = true
        )

        val destPkg = prefs.getDestinationPackage()
        val isDestValid = gateway.isPackageLaunchable(destPkg)
        val destAppName = if (destPkg != null && isDestValid) gateway.getAppName(destPkg) else null
        val appName = gateway.getAppName(packageName)

        logger.i(TAG, "Executing enforcement action: destPkg=$destPkg, valid=$isDestValid, destAppName=$destAppName")

        if (destPkg != null && isDestValid && destPkg != gateway.selfPackageName) {
            if (gateway.hasOverlayPermission()) {
                val launched = gateway.launchDestinationApp(destPkg)
                if (launched) {
                    logger.i(TAG, "Direct launch SUCCESS for destination app $destPkg ($destAppName)")
                } else {
                    logger.w(TAG, "Direct launch FAILED for $destPkg")
                }
            } else {
                logger.w(TAG, "Direct background launch blocked: overlay permission not granted.")
            }
        } else if (destPkg != null && !isDestValid) {
            logger.w(TAG, "Configured destination app $destPkg is uninstalled or disabled. Showing warning fallback.")
        } else if (gateway.hasOverlayPermission()) {
            if (gateway.launchLearningGateOverlay(packageName)) {
                logger.i(TAG, "Overlay permission granted: launched Learning Gate screen directly over $packageName")
            }
        }

        val rule = prefs.getRule(packageName)
        val dailyLimitMinutes = rule?.limitMinutes ?: 5
        val session = prefs.getReminderSession(packageName)
        val actualUsageMillis = latestUsageMap[packageName] ?: usageFallbackProvider(packageName) ?: session.qualifyingUsageMillis

        gateway.showWarningNotification(
            packageName = packageName,
            appName = appName,
            usedMinutes = (actualUsageMillis / 60000L).toInt(),
            limitMinutes = dailyLimitMinutes,
            warningCount = warningCount,
            isPenaltyActive = true,
            remainingSeconds = ((endTimeMillis - now).coerceAtLeast(0L) / 1000).toInt(),
            ignoredRemindersCount = warningCount,
            destinationPackage = if (isDestValid) destPkg else null,
            destinationAppName = destAppName
        )

        _enforcementEvents.tryEmit(
            EnforcementEvent.WarningTriggered(
                packageName = packageName,
                appName = appName,
                warningCount = warningCount,
                isPenalty = true
            )
        )
    }

    fun acknowledgeReminder(packageName: String) {
        acknowledgeIntervention(packageName)
    }

    fun acknowledgePenalty(packageName: String) = synchronized(stateLock) {
        val current = _activePenalties.value[packageName] ?: _activePenalty.value
        if (current != null && (current.packageName == packageName || packageName.isEmpty())) {
            val targetPkg = current.packageName
            val updated = current.copy(isAcknowledged = true)
            prefs.saveActivePenalty(updated)
            val updatedMap = _activePenalties.value.toMutableMap()
            updatedMap[targetPkg] = updated
            _activePenalties.value = updatedMap
            _activePenalty.value = updatedMap.values.firstOrNull()
            rateLimiter.onConditionEnded(targetPkg)
            logger.i(TAG, "User explicitly acknowledged warning for $targetPkg")
        }
    }

    fun expirePenaltyImmediately(packageName: String) = synchronized(stateLock) {
        val current = _activePenalties.value[packageName] ?: _activePenalty.value
        if (current != null && (current.packageName == packageName || packageName.isEmpty())) {
            val targetPkg = current.packageName
            timeoutJobs.remove(targetPkg)?.cancel()
            prefs.clearPendingIntervention(targetPkg)
            val pendingMap = _pendingInterventions.value.toMutableMap()
            pendingMap.remove(targetPkg)
            _pendingInterventions.value = pendingMap

            prefs.clearActivePenalty(targetPkg)
            prefs.clearReminderSession(targetPkg)
            val updatedMap = _activePenalties.value.toMutableMap()
            updatedMap.remove(targetPkg)
            _activePenalties.value = updatedMap
            _activePenalty.value = updatedMap.values.firstOrNull()
            gateway.cancelWarningNotification(targetPkg)
            rateLimiter.onConditionEnded(targetPkg)
            _enforcementEvents.tryEmit(EnforcementEvent.PenaltyExpired(targetPkg))
            logger.i(TAG, "Manually expired penalty and cleared reminder session for $targetPkg")
        }
    }

    fun getAppName(packageName: String): String = gateway.getAppName(packageName)

    fun getReminderSession(packageName: String): ReminderSession = synchronized(stateLock) {
        prefs.getReminderSession(packageName)
    }

    fun getPendingIntervention(packageName: String): PendingIntervention? = synchronized(stateLock) {
        prefs.getPendingIntervention(packageName)
    }

    fun getReminderIntervalMinutes(): Int = synchronized(stateLock) {
        prefs.getReminderIntervalMinutes()
    }

    fun getIgnoredReminderLimit(): Int = synchronized(stateLock) {
        prefs.getIgnoredReminderLimit()
    }

    fun getRestrictionDurationMinutes(): Int = synchronized(stateLock) {
        prefs.getRestrictionDurationMinutes()
    }

    fun getRule(packageName: String): AppRule? = synchronized(stateLock) {
        prefs.getRule(packageName)
    }

    fun getOrInitLearningSession(packageName: String): ReminderSession = synchronized(stateLock) {
        var session = prefs.getReminderSession(packageName)
        var modified = false
        if (session.learningQuestions.isEmpty()) {
            val qList = QuestionBank.selectDistinctQuestions(2).map { it.id }
            session = session.copy(learningQuestions = qList)
            modified = true
        }
        if (session.activeQuoteId == null) {
            val lastId = prefs.getLastDisplayedQuoteId()
            val quote = MotivationalQuoteEngine.getQuoteForPackage(packageName, excludeId = lastId)
            prefs.saveLastDisplayedQuoteId(quote.id)
            session = session.copy(activeQuoteId = quote.id)
            modified = true
        }
        if (modified) {
            prefs.saveReminderSession(session)
        }
        session
    }

    fun submitLearningAnswer(
        packageName: String,
        questionId: String,
        selectedOption: String
    ): AnswerResult = synchronized(stateLock) {
        val session = getOrInitLearningSession(packageName)
        val (updatedSession, result) = reminderEscalationEvaluator.submitAnswer(
            session = session,
            questionId = questionId,
            selectedOption = selectedOption
        )
        prefs.saveReminderSession(updatedSession)
        logger.i(TAG, "Answer submitted for $packageName: correct=${result.isCorrect}, completed=${result.isCompleted}")
        result
    }

    fun checkAndReleaseRestriction(
        packageName: String,
        currentUsageMillis: Long? = null,
        currentDate: LocalDate = LocalDate.now()
    ): Boolean = synchronized(stateLock) {
        val session = prefs.getReminderSession(packageName)
        val now = clock()

        // If background polling already released this restriction cleanly, acknowledge release so UI can exit.
        if (!session.isEnforcementActive &&
            !_activePenalties.value.containsKey(packageName) &&
            session.currentState == EnforcementState.MONITORING
        ) {
            return true
        }

        if (session.isRestrictionSatisfied(now)) {
            val rule = prefs.getRule(packageName)
            val dailyLimitMinutes = rule?.limitMinutes ?: 5
            val sameDayCachedUsage = if (latestUsageDate == currentDate) {
                latestUsageMap[packageName] ?: 0L
            } else {
                null
            }
            val rolloverDefaultUsage = if (session.sessionDate.isNotEmpty() && session.sessionDate != currentDate.toString()) {
                0L
            } else {
                session.qualifyingUsageMillis
            }
            val actualUsageMillis = currentUsageMillis
                ?: sameDayCachedUsage
                ?: usageFallbackProvider(packageName)
                ?: rolloverDefaultUsage

            val (resetSession, _) = reminderEscalationEvaluator.evaluate(
                session = session,
                isForeground = false,
                currentUsageMillis = actualUsageMillis,
                dailyLimitMinutes = dailyLimitMinutes,
                reminderIntervalMinutes = prefs.getReminderIntervalMinutes(),
                ignoredLimit = prefs.getIgnoredReminderLimit(),
                restrictionDurationMinutes = prefs.getRestrictionDurationMinutes(),
                now = now,
                currentDate = currentDate
            )
            prefs.saveReminderSession(resetSession)
            prefs.clearActivePenalty(packageName)
            val updatedMap = _activePenalties.value.toMutableMap()
            updatedMap.remove(packageName)
            _activePenalties.value = updatedMap
            _activePenalty.value = updatedMap.values.firstOrNull()
            gateway.cancelWarningNotification(packageName)
            rateLimiter.onConditionEnded(packageName)
            _enforcementEvents.tryEmit(EnforcementEvent.PenaltyExpired(packageName))
            logger.i(TAG, "Dual condition satisfied: Released restriction for $packageName and resumed monitoring.")
            return true
        }
        logger.i(
            TAG,
            "Cannot release restriction for $packageName yet (learningGateCompleted=${session.isLearningGateCompleted}, penaltyExpired=${session.isPenaltyExpired(now)})"
        )
        return false
    }

    internal fun shutdownForTesting() {
        managerScope.cancel()
    }
}
