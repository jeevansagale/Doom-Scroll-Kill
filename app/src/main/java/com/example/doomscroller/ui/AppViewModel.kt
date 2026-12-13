package com.example.doomscroller.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.doomscroller.data.AppCatalog
import com.example.doomscroller.data.AppRule
import com.example.doomscroller.data.InstalledApp
import com.example.doomscroller.data.PenaltyInfo
import com.example.doomscroller.data.PendingIntervention
import com.example.doomscroller.data.PreferencesManager
import com.example.doomscroller.data.ReminderSession
import com.example.doomscroller.data.monitor.UsageDataState
import com.example.doomscroller.data.monitor.UsageRepository
import com.example.doomscroller.domain.AnswerResult
import com.example.doomscroller.domain.EnforcementManager
import com.example.doomscroller.domain.quotes.MotivationalQuote
import com.example.doomscroller.domain.quotes.MotivationalQuoteEngine
import com.example.doomscroller.platform.PermissionManager
import com.example.doomscroller.platform.UsageMonitoringService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val appCatalog = AppCatalog(application)
    private val prefs = PreferencesManager(application)
    private val permissionManager = PermissionManager(application)
    private val usageRepository = UsageRepository(application)
    val enforcementManager = EnforcementManager.getInstance(application)

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps

    private val _isLoadingApps = MutableStateFlow(true)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps

    private val _rules = MutableStateFlow<List<AppRule>>(emptyList())
    val rules: StateFlow<List<AppRule>> = _rules

    private val _todayUsage = MutableStateFlow<Map<String, Long>>(emptyMap())
    val todayUsage: StateFlow<Map<String, Long>> = _todayUsage

    private val _totalExternalUsageMillis = MutableStateFlow(0L)
    val totalExternalUsageMillis: StateFlow<Long> = _totalExternalUsageMillis

    private val _usageDataState = MutableStateFlow<UsageDataState>(UsageDataState.PermissionRequired)
    val usageDataState: StateFlow<UsageDataState> = _usageDataState

    private val _hasUsageAccess = MutableStateFlow(false)
    val hasUsageAccess: StateFlow<Boolean> = _hasUsageAccess

    private val _hasNotificationPermission = MutableStateFlow(false)
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission

    private val _hasOverlayPermission = MutableStateFlow(false)
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission

    private val _reminderIntervalMinutes = MutableStateFlow(5)
    val reminderIntervalMinutes: StateFlow<Int> = _reminderIntervalMinutes

    private val _ignoredReminderLimit = MutableStateFlow(3)
    val ignoredReminderLimit: StateFlow<Int> = _ignoredReminderLimit

    private val _reminderCapPer15Min = MutableStateFlow(3)
    val reminderCapPer15Min: StateFlow<Int> = _reminderCapPer15Min

    private val _restrictionDurationMinutes = MutableStateFlow(PreferencesManager.DEFAULT_RESTRICTION_DURATION_MINUTES)
    val restrictionDurationMinutes: StateFlow<Int> = _restrictionDurationMinutes

    private val _destinationPackage = MutableStateFlow<String?>(null)
    val destinationPackage: StateFlow<String?> = _destinationPackage

    private val _destinationAppName = MutableStateFlow("NO DESTINATION SELECTED")
    val destinationAppName: StateFlow<String> = _destinationAppName

    private val _isDestinationValid = MutableStateFlow(false)
    val isDestinationValid: StateFlow<Boolean> = _isDestinationValid

    private val _appVersionName = MutableStateFlow("1.0")
    val appVersionName: StateFlow<String> = _appVersionName

    val activePenalty: StateFlow<PenaltyInfo?> = enforcementManager.activePenalty
    val activePenalties: StateFlow<Map<String, PenaltyInfo>> = enforcementManager.activePenalties
    val pendingInterventions: StateFlow<Map<String, PendingIntervention>> = enforcementManager.pendingInterventions

    private val _sessionQuote = MutableStateFlow(MotivationalQuoteEngine.allQuotes.first())
    val sessionQuote: StateFlow<MotivationalQuote> = _sessionQuote

    private var lastRecordedDate: LocalDate = LocalDate.now()

    init {
        loadInitialPreferences()
        loadRules()
        checkPermissions()
        loadApps()
    }

    private fun loadInitialPreferences() {
        viewModelScope.launch(Dispatchers.IO) {
            _reminderIntervalMinutes.value = prefs.getReminderIntervalMinutes()
            _ignoredReminderLimit.value = prefs.getIgnoredReminderLimit()
            _reminderCapPer15Min.value = prefs.getReminderCapPer15Min()
            _restrictionDurationMinutes.value = prefs.getRestrictionDurationMinutes()

            val destPkg = prefs.getDestinationPackage()
            _destinationPackage.value = destPkg
            updateDestinationMetadata(destPkg)

            val lastId = prefs.getLastDisplayedQuoteId()
            val quote = MotivationalQuoteEngine.getNextSessionQuote(lastId)
            prefs.saveLastDisplayedQuoteId(quote.id)
            _sessionQuote.value = quote

            val app = getApplication<Application>()
            val version = runCatching {
                app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "1.0"
            }.getOrDefault("1.0")
            _appVersionName.value = version
        }
    }

    private fun updateDestinationMetadata(packageName: String?) {
        if (packageName.isNullOrBlank()) {
            _isDestinationValid.value = false
            _destinationAppName.value = "NO DESTINATION SELECTED"
        } else {
            _isDestinationValid.value = enforcementManager.isPackageLaunchable(packageName)
            _destinationAppName.value = enforcementManager.getAppName(packageName)
        }
    }

    fun loadApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingApps.value = _installedApps.value.isEmpty()
            val apps = appCatalog.getLaunchableApps()
            _installedApps.value = apps
            _isLoadingApps.value = false
        }
    }

    fun loadRules() {
        viewModelScope.launch(Dispatchers.IO) {
            _rules.value = prefs.getRules()
        }
    }

    fun saveRule(rule: AppRule) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.saveRule(rule)
            val currentRules = prefs.getRules()
            _rules.value = currentRules
            if (permissionManager.hasUsageAccess() &&
                (currentRules.any { it.isEnabled } || enforcementManager.hasActivePenaltiesOrInterventions())
            ) {
                UsageMonitoringService.triggerImmediateCheck(getApplication())
            } else {
                UsageMonitoringService.stop(getApplication())
            }
            refreshUsage()
        }
    }

    fun removeRule(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            prefs.removeRule(packageName)
            enforcementManager.expirePenaltyImmediately(packageName)
            val currentRules = prefs.getRules()
            _rules.value = currentRules
            if (permissionManager.hasUsageAccess() &&
                (currentRules.any { it.isEnabled } || enforcementManager.hasActivePenaltiesOrInterventions())
            ) {
                UsageMonitoringService.triggerImmediateCheck(getApplication())
            } else {
                UsageMonitoringService.stop(getApplication())
            }
            refreshUsage()
        }
    }

    fun checkPermissions() {
        val usageAccess = permissionManager.hasUsageAccess()
        _hasUsageAccess.value = usageAccess
        _hasNotificationPermission.value = permissionManager.hasNotificationPermission()
        _hasOverlayPermission.value = permissionManager.hasOverlayPermission()

        viewModelScope.launch(Dispatchers.IO) {
            updateDestinationMetadata(_destinationPackage.value)
            val currentRules = prefs.getRules()
            _rules.value = currentRules
            if (usageAccess &&
                (currentRules.any { it.isEnabled } || enforcementManager.hasActivePenaltiesOrInterventions())
            ) {
                UsageMonitoringService.start(getApplication())
            } else if (!usageAccess) {
                UsageMonitoringService.stop(getApplication())
            }
        }

        if (usageAccess) {
            refreshUsage()
        } else {
            _usageDataState.value = UsageDataState.PermissionRequired
            _todayUsage.value = emptyMap()
            _totalExternalUsageMillis.value = 0L
        }
    }

    fun setRestrictionDurationMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 1440)
        _restrictionDurationMinutes.value = clamped
        viewModelScope.launch(Dispatchers.IO) {
            prefs.setRestrictionDurationMinutes(clamped)
        }
    }

    fun setReminderIntervalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 60)
        _reminderIntervalMinutes.value = clamped
        viewModelScope.launch(Dispatchers.IO) {
            prefs.setReminderIntervalMinutes(clamped)
        }
    }

    fun setIgnoredReminderLimit(limit: Int) {
        val clamped = limit.coerceIn(1, 10)
        _ignoredReminderLimit.value = clamped
        viewModelScope.launch(Dispatchers.IO) {
            prefs.setIgnoredReminderLimit(clamped)
        }
    }

    fun setReminderCapPer15Min(cap: Int) {
        val clamped = cap.coerceIn(1, 6)
        _reminderCapPer15Min.value = clamped
        viewModelScope.launch(Dispatchers.IO) {
            prefs.setReminderCapPer15Min(clamped)
        }
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.setOnboardingCompleted(completed)
    }

    fun setDestinationPackage(packageName: String?) {
        if (packageName == getApplication<Application>().packageName) {
            return
        }
        _destinationPackage.value = packageName
        viewModelScope.launch(Dispatchers.IO) {
            prefs.setDestinationPackage(packageName)
            updateDestinationMetadata(packageName)
        }
    }

    fun getAppName(packageName: String): String {
        return enforcementManager.getAppName(packageName)
    }

    fun getReminderSession(packageName: String): ReminderSession {
        return enforcementManager.getReminderSession(packageName)
    }

    fun getPendingIntervention(packageName: String): PendingIntervention? {
        return enforcementManager.getPendingIntervention(packageName)
    }

    fun acknowledgeIntervention(packageName: String, eventId: String? = null): Boolean {
        return enforcementManager.acknowledgeIntervention(packageName, eventId)
    }

    fun triggerNoAckTimeout(packageName: String, eventId: String? = null): Boolean {
        return enforcementManager.triggerNoAckTimeout(packageName, eventId)
    }

    fun triggerNoAckTimeoutAsync(packageName: String, eventId: String? = null) {
        viewModelScope.launch(Dispatchers.Default) {
            enforcementManager.triggerNoAckTimeout(packageName, eventId)
        }
    }

    fun acknowledgePenalty(packageName: String) {
        enforcementManager.acknowledgePenalty(packageName)
    }

    fun getOrInitLearningSession(packageName: String): ReminderSession {
        return enforcementManager.getOrInitLearningSession(packageName)
    }

    fun submitLearningAnswer(packageName: String, questionId: String, selectedOption: String): AnswerResult {
        return enforcementManager.submitLearningAnswer(packageName, questionId, selectedOption)
    }

    fun checkAndReleaseRestriction(packageName: String): Boolean {
        val usageMillis = if (_usageDataState.value is UsageDataState.Success) {
            _todayUsage.value[packageName] ?: 0L
        } else {
            null
        }
        return enforcementManager.checkAndReleaseRestriction(packageName, currentUsageMillis = usageMillis)
    }

    fun refreshUsage(forceRefresh: Boolean = false) {
        if (!_hasUsageAccess.value) {
            _usageDataState.value = UsageDataState.PermissionRequired
            _todayUsage.value = emptyMap()
            _totalExternalUsageMillis.value = 0L
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val today = LocalDate.now()
            val force = forceRefresh || (today != lastRecordedDate)
            lastRecordedDate = today

            val currentRules = prefs.getRules()
            _rules.value = currentRules

            val snapshot = usageRepository.getUsageSnapshot(forceRefresh = force)
            _todayUsage.value = snapshot.usageMap
            _totalExternalUsageMillis.value = snapshot.totalExternalUsageMillis
            _usageDataState.value = snapshot.state

            enforcementManager.evaluateRules(
                usageMap = snapshot.usageMap,
                rules = currentRules,
                foregroundPackage = snapshot.foregroundPackage,
                currentDate = today
            )
        }
    }
}
