package com.example.doomscroller.data.monitor

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.util.Log
import com.example.doomscroller.platform.PermissionManager
import java.time.LocalDate
import java.time.ZoneId

sealed class UsageDataState {
    object PermissionRequired : UsageDataState()
    data class QueryFailed(val errorMessage: String) : UsageDataState()
    data class Success(
        val date: LocalDate,
        val dayStartMillis: Long,
        val totalExternalUsageMillis: Long,
        val isEventsBased: Boolean
    ) : UsageDataState()
}

data class UsageSnapshot(
    val usageMap: Map<String, Long>,
    val foregroundPackage: String?,
    val totalExternalUsageMillis: Long = 0L,
    val state: UsageDataState = UsageDataState.Success(
        date = LocalDate.now(),
        dayStartMillis = 0L,
        totalExternalUsageMillis = totalExternalUsageMillis,
        isEventsBased = true
    ),
    val isAvailable: Boolean = true
)

internal data class DailyUsageStatEntry(
    val packageName: String?,
    val totalTimeInForeground: Long,
    val lastTimeStamp: Long
)

class UsageRepository(private val context: Context) {
    companion object {
        private const val TAG = "UsageRepository"
        private const val CACHE_TTL_MS = 2500L
        private const val LOOKBACK_WINDOW_MS = 15 * 60 * 1000L

        internal fun buildSnapshotFromInputs(
            rawEvents: List<RawUsageEvent>,
            latestForeground: String?,
            dailyStatsFallback: List<DailyUsageStatEntry>,
            today: LocalDate,
            startOfDay: Long,
            now: Long,
            selfPackageName: String
        ): UsageSnapshot {
            val usageMap = mutableMapOf<String, Long>()
            val calculatedMap = UsageCalculator.computeUsageFromEvents(
                events = rawEvents,
                startOfDayMillis = startOfDay,
                nowMillis = now,
                selfPackageName = selfPackageName
            )
            usageMap.putAll(calculatedMap)

            var isEventsBased = rawEvents.isNotEmpty()

            // Trigger INTERVAL_DAILY fallback ONLY when rawEvents is genuinely empty
            // (e.g., system pruned events after reboot). If rawEvents had only self-app or
            // yesterday sessions, do not fall back to coarse INTERVAL_DAILY buckets.
            if (rawEvents.isEmpty() && dailyStatsFallback.isNotEmpty()) {
                for (stat in dailyStatsFallback) {
                    val pkg = stat.packageName
                    if (pkg != null &&
                        pkg != selfPackageName &&
                        stat.totalTimeInForeground > 0L &&
                        stat.lastTimeStamp >= startOfDay
                    ) {
                        val current = usageMap[pkg] ?: 0L
                        usageMap[pkg] = maxOf(current, stat.totalTimeInForeground)
                    }
                }
                isEventsBased = false
            }

            val totalExternalUsage = usageMap.values.sum()
            return UsageSnapshot(
                usageMap = usageMap,
                foregroundPackage = latestForeground,
                totalExternalUsageMillis = totalExternalUsage,
                state = UsageDataState.Success(
                    date = today,
                    dayStartMillis = startOfDay,
                    totalExternalUsageMillis = totalExternalUsage,
                    isEventsBased = isEventsBased
                ),
                isAvailable = true
            )
        }
    }

    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    private val permissionManager = PermissionManager(context)
    private val selfPackageName = context.packageName
    private val cacheLock = Any()

    private var lastQueryTime = 0L
    private var cachedLocalDate: LocalDate? = null
    private var cachedSnapshot: UsageSnapshot = UsageSnapshot(
        usageMap = emptyMap(),
        foregroundPackage = null,
        totalExternalUsageMillis = 0L,
        state = UsageDataState.PermissionRequired,
        isAvailable = false
    )

    fun getTodayUsage(forceRefresh: Boolean = false): Map<String, Long> {
        return getUsageSnapshot(forceRefresh).usageMap
    }

    fun getUsageSnapshot(forceRefresh: Boolean = false): UsageSnapshot {
        synchronized(cacheLock) {
            if (!permissionManager.hasUsageAccess() || usageStatsManager == null) {
                val unavailSnapshot = UsageSnapshot(
                    usageMap = emptyMap(),
                    foregroundPackage = null,
                    totalExternalUsageMillis = 0L,
                    state = UsageDataState.PermissionRequired,
                    isAvailable = false
                )
                cachedSnapshot = unavailSnapshot
                return unavailSnapshot
            }

            val now = System.currentTimeMillis()
            val zoneId = ZoneId.systemDefault()
            val today = LocalDate.now(zoneId)
            val startOfDay = UsageCalculator.getLocalDayStartMillis(today, zoneId)

            if (!forceRefresh &&
                (now - lastQueryTime < CACHE_TTL_MS) &&
                (cachedLocalDate == today) &&
                cachedSnapshot.isAvailable
            ) {
                return cachedSnapshot
            }

            return try {
                val queryStart = (startOfDay - LOOKBACK_WINDOW_MS).coerceAtLeast(0L)
                val events = usageStatsManager.queryEvents(queryStart, now)
                val rawEvents = mutableListOf<RawUsageEvent>()
                var latestForeground: String? = null

                if (events != null) {
                    val event = UsageEvents.Event()
                    while (events.hasNextEvent()) {
                        events.getNextEvent(event)
                        val pkg = event.packageName ?: continue
                        rawEvents.add(
                            RawUsageEvent(
                                packageName = pkg,
                                timeStamp = event.timeStamp,
                                eventType = event.eventType
                            )
                        )
                        when (event.eventType) {
                            UsageEvents.Event.ACTIVITY_RESUMED -> latestForeground = pkg
                            UsageEvents.Event.ACTIVITY_PAUSED -> {
                                if (latestForeground == pkg) latestForeground = null
                            }
                            UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.KEYGUARD_SHOWN -> {
                                latestForeground = null
                            }
                        }
                    }
                }

                val fallbackEntries = if (rawEvents.isEmpty()) {
                    usageStatsManager.queryUsageStats(
                        UsageStatsManager.INTERVAL_DAILY,
                        startOfDay,
                        now
                    ).orEmpty().map {
                        DailyUsageStatEntry(
                            packageName = it.packageName,
                            totalTimeInForeground = it.totalTimeInForeground,
                            lastTimeStamp = it.lastTimeStamp
                        )
                    }
                } else {
                    emptyList()
                }

                val snapshot = buildSnapshotFromInputs(
                    rawEvents = rawEvents,
                    latestForeground = latestForeground,
                    dailyStatsFallback = fallbackEntries,
                    today = today,
                    startOfDay = startOfDay,
                    now = now,
                    selfPackageName = selfPackageName
                )
                lastQueryTime = now
                cachedLocalDate = today
                cachedSnapshot = snapshot
                snapshot
            } catch (e: Exception) {
                Log.e(TAG, "Error calculating device usage stats", e)
                val failedSnapshot = UsageSnapshot(
                    usageMap = emptyMap(),
                    foregroundPackage = null,
                    totalExternalUsageMillis = 0L,
                    state = UsageDataState.QueryFailed(e.message ?: "Unknown query failure"),
                    isAvailable = false
                )
                cachedSnapshot = failedSnapshot
                failedSnapshot
            }
        }
    }
}
