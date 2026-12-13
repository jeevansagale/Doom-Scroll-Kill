package com.example.doomscroller.domain

import com.example.doomscroller.data.AppRule
import com.example.doomscroller.data.PenaltyInfo
import com.example.doomscroller.data.PendingIntervention
import com.example.doomscroller.data.ReminderSession

interface DomainLogger {
    fun d(tag: String, message: String) {}
    fun i(tag: String, message: String) {}
    fun w(tag: String, message: String) {}
    fun e(tag: String, message: String, throwable: Throwable? = null) {}
}

object NoOpDomainLogger : DomainLogger

interface EnforcementPreferences : NotificationPolicyPreferences {
    fun getRule(packageName: String): AppRule?
    fun getReminderSession(packageName: String): ReminderSession
    fun saveReminderSession(session: ReminderSession)
    fun clearReminderSession(packageName: String)
    fun getAllReminderSessions(): Map<String, ReminderSession>
    fun getPendingIntervention(packageName: String): PendingIntervention?
    fun savePendingIntervention(intervention: PendingIntervention)
    fun clearPendingIntervention(packageName: String)
    fun getAllPendingInterventions(): Map<String, PendingIntervention>
    fun getActivePenalty(packageName: String): PenaltyInfo?
    fun getAllActivePenalties(): Map<String, PenaltyInfo>
    fun saveActivePenalty(penalty: PenaltyInfo)
    fun clearActivePenalty(packageName: String)
    fun getIgnoredReminderLimit(): Int
    fun getRestrictionDurationMinutes(): Int
    fun getDestinationPackage(): String?
    fun getLastDisplayedQuoteId(): String?
    fun saveLastDisplayedQuoteId(quoteId: String)
}

interface EnforcementPlatformGateway {
    val selfPackageName: String
    fun isPackageLaunchable(packageName: String?): Boolean
    fun getAppName(packageName: String): String
    fun hasOverlayPermission(): Boolean
    fun launchLearningGateOverlay(packageName: String): Boolean
    fun launchDestinationApp(packageName: String): Boolean
    fun showReminderNotification(
        packageName: String,
        appName: String,
        reminderNumber: Int,
        ignoredCount: Int,
        limitCount: Int,
        intervalMinutes: Int,
        usedMinutes: Int,
        eventId: String?
    ): Boolean

    fun showWarningNotification(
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
    ): Boolean

    fun cancelWarningNotification(packageName: String)
}

object LaunchIntentPolicy {
    private val PACKAGE_REGEX = Regex("^[a-zA-Z0-9_.]+$")

    fun sanitizePackageName(raw: String?): String {
        val candidate = raw?.trim().orEmpty()
        return if (candidate.isNotEmpty() && candidate.matches(PACKAGE_REGEX)) candidate else "unknown"
    }

    fun canOpenLearningGate(
        packageName: String,
        rule: AppRule?,
        activePenalty: PenaltyInfo?,
        session: ReminderSession,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        if (packageName.isBlank() || packageName == "unknown") return false
        if (rule == null || !rule.isEnabled) return false
        if (activePenalty == null || activePenalty.packageName != packageName || activePenalty.isExpired(now)) {
            return false
        }
        return session.isEnforcementActive
    }

    fun canOpenInterruption(
        packageName: String,
        rule: AppRule?,
        pending: PendingIntervention?,
        activePenalty: PenaltyInfo?,
        session: ReminderSession,
        now: Long = System.currentTimeMillis()
    ): Boolean {
        if (packageName.isBlank() || packageName == "unknown") return false
        if (rule == null || !rule.isEnabled) return false
        val hasValidPending = pending != null &&
            pending.packageName == packageName &&
            !pending.isAcknowledged &&
            !pending.isTimedOut &&
            !pending.isExpired(now)
        val hasValidPenalty = activePenalty != null &&
            activePenalty.packageName == packageName &&
            !activePenalty.isExpired(now) &&
            session.isEnforcementActive
        return hasValidPending || hasValidPenalty
    }
}
