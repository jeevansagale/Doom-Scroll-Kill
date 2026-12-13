package com.example.doomscroller.platform

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.doomscroller.MainActivity
import com.example.doomscroller.data.monitor.UsageRepository
import com.example.doomscroller.domain.DomainLogger
import com.example.doomscroller.domain.EnforcementPlatformGateway

object AndroidDomainLogger : DomainLogger {
    override fun d(tag: String, message: String) {
        Log.d(tag, message)
    }

    override fun i(tag: String, message: String) {
        Log.i(tag, message)
    }

    override fun w(tag: String, message: String) {
        Log.w(tag, message)
    }

    override fun e(tag: String, message: String, throwable: Throwable?) {
        if (throwable != null) Log.e(tag, message, throwable) else Log.e(tag, message)
    }
}

class AndroidEnforcementGateway(context: Context) : EnforcementPlatformGateway {
    private val appContext = context.applicationContext
    private val notificationCoordinator = NotificationCoordinator(appContext)
    private val permissionManager = PermissionManager(appContext)
    private val usageRepository = UsageRepository(appContext)

    override val selfPackageName: String = appContext.packageName

    override fun isPackageLaunchable(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        return try {
            appContext.packageManager.getLaunchIntentForPackage(packageName) != null
        } catch (_: Exception) {
            false
        }
    }

    override fun getAppName(packageName: String): String {
        return try {
            val pm = appContext.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName
        }
    }

    override fun hasOverlayPermission(): Boolean = permissionManager.hasOverlayPermission()

    override fun launchLearningGateOverlay(packageName: String): Boolean {
        return try {
            val gateIntent = Intent(appContext, MainActivity::class.java).apply {
                action = "com.example.doomscroller.ACTION_LEARNING_GATE"
                putExtra("destination", "learning_gate")
                putExtra("packageName", packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            appContext.startActivity(gateIntent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch Learning Gate overlay for $packageName", e)
            false
        }
    }

    override fun launchDestinationApp(packageName: String): Boolean {
        return try {
            val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            } ?: return false
            appContext.startActivity(launchIntent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Direct launch exception for destination app $packageName", e)
            false
        }
    }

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
        return notificationCoordinator.showReminderNotification(
            packageName = packageName,
            appName = appName,
            reminderNumber = reminderNumber,
            ignoredCount = ignoredCount,
            limitCount = limitCount,
            intervalMinutes = intervalMinutes,
            usedMinutes = usedMinutes,
            eventId = eventId
        )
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
        return notificationCoordinator.showWarningNotification(
            packageName = packageName,
            appName = appName,
            usedMinutes = usedMinutes,
            limitMinutes = limitMinutes,
            warningCount = warningCount,
            isPenaltyActive = isPenaltyActive,
            remainingSeconds = remainingSeconds,
            ignoredRemindersCount = ignoredRemindersCount,
            destinationPackage = destinationPackage,
            destinationAppName = destinationAppName
        )
    }

    override fun cancelWarningNotification(packageName: String) {
        notificationCoordinator.cancelWarningNotification(packageName)
    }

    fun getUsageFallback(packageName: String): Long? {
        val snapshot = usageRepository.getUsageSnapshot(forceRefresh = false)
        return if (snapshot.isAvailable) (snapshot.usageMap[packageName] ?: 0L) else null
    }

    companion object {
        private const val TAG = "AndroidEnforcementGw"
    }
}
