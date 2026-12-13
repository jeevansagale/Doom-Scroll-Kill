package com.example.doomscroller

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ComposeFoundationFlags
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.example.doomscroller.data.PreferencesManager
import com.example.doomscroller.domain.EnforcementEvent
import com.example.doomscroller.domain.EnforcementManager
import com.example.doomscroller.domain.LaunchIntentPolicy
import com.example.doomscroller.notes.FocusNoteType
import com.example.doomscroller.notes.NoteNotificationActionPolicy
import com.example.doomscroller.notes.NoteNotificationCenter
import com.example.doomscroller.notes.NoteReminderScheduler
import com.example.doomscroller.notes.NoteReminderWorker
import com.example.doomscroller.notes.NotesRepository
import com.example.doomscroller.platform.PermissionManager
import com.example.doomscroller.platform.UsageMonitoringService
import com.example.doomscroller.ui.navigation.DoomscrollerNavGraph
import com.example.doomscroller.ui.navigation.Screen
import com.example.doomscroller.ui.theme.DoomscrollerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class MainActivity : ComponentActivity() {
    companion object {
        private const val TAG = "MainActivity"
    }

    private val pendingDestination = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ComposeFoundationFlags.isInheritedTextStyleEnabled = true
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        if (savedInstanceState == null) {
            handleIntent(intent)
        }

        val prefs = PreferencesManager(this)
        val permissionManager = PermissionManager(this)

        val initialStartRoute = when {
            !prefs.isOnboardingCompleted() -> Screen.Onboarding.route
            !permissionManager.hasUsageAccess() -> Screen.PermissionSetup.route
            else -> Screen.Dashboard.route
        }

        Log.i(TAG, "MainActivity onCreate: initialRoute=$initialStartRoute (onboardingCompleted=${prefs.isOnboardingCompleted()}, hasUsageAccess=${permissionManager.hasUsageAccess()})")

        setContent {
            DoomscrollerTheme {
                val navController = rememberNavController()
                val destination by pendingDestination
                val enforcementManager = remember { EnforcementManager.getInstance(applicationContext) }

                LaunchedEffect(destination) {
                    destination?.let { dest ->
                        val currentRoute = navController.currentBackStackEntry?.destination?.route
                        if (currentRoute != dest) {
                            Log.i(TAG, "Navigating to target destination: $dest (current=$currentRoute)")
                            navController.navigate(dest) {
                                launchSingleTop = true
                            }
                        }
                        pendingDestination.value = null
                    }
                }

                LaunchedEffect(Unit) {
                    enforcementManager.enforcementEvents.collect { event ->
                        if (event is EnforcementEvent.WarningTriggered) {
                            val targetRoute = Screen.LearningGate.createRoute(event.packageName)
                            val currentRoute = navController.currentBackStackEntry?.destination?.route
                            if (currentRoute != targetRoute) {
                                Log.i(TAG, "In-app WarningTriggered received for ${event.packageName}. Navigating to $targetRoute")
                                navController.navigate(targetRoute) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                }

                DoomscrollerNavGraph(
                    navController = navController,
                    startDestination = initialStartRoute,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch(Dispatchers.IO) {
            val permissionManager = PermissionManager(applicationContext)
            val prefs = PreferencesManager(applicationContext)
            val enforcementManager = EnforcementManager.getInstance(applicationContext)
            val hasWork = prefs.getRules().any { it.isEnabled } ||
                enforcementManager.hasActivePenaltiesOrInterventions()
            if (permissionManager.hasUsageAccess() && hasWork) {
                UsageMonitoringService.start(applicationContext)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun clearConsumedIntent(sourceIntent: Intent) {
        sourceIntent.action = null
        sourceIntent.removeExtra("destination")
        sourceIntent.removeExtra("packageName")
        sourceIntent.removeExtra(Intent.EXTRA_TEXT)
        sourceIntent.removeExtra(Intent.EXTRA_SUBJECT)
        sourceIntent.removeExtra(NoteNotificationCenter.EXTRA_NOTE_ID)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val dest = intent.getStringExtra("destination")
        Log.i(TAG, "handleIntent: action=$action, dest=$dest")

        // Accept shared text exports from agent/chat apps as local notes.
        if (action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val sharedText = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()
            val sharedTitle = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: "Shared agent conversation"
            clearConsumedIntent(intent)

            if (sharedText.isNullOrBlank()) {
                Toast.makeText(this, "Could not save empty shared text.", Toast.LENGTH_SHORT).show()
                return
            }

            lifecycleScope.launch {
                try {
                    val note = withContext(Dispatchers.IO) {
                        val reminderAt = Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, 1)
                            set(Calendar.HOUR_OF_DAY, 9)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        NotesRepository(applicationContext).createTextNote(
                            title = sharedTitle,
                            body = sharedText,
                            reminderAtMillis = reminderAt,
                            noteType = FocusNoteType.AGENT_CONVERSATION
                        )
                    }
                    withContext(Dispatchers.IO) {
                        NoteReminderScheduler(applicationContext).schedule(note)
                    }
                    pendingDestination.value = Screen.Notes.route
                } catch (e: Exception) {
                    Log.e(TAG, "Could not save shared conversation as a note", e)
                    Toast.makeText(
                        this@MainActivity,
                        e.message ?: "Could not save shared conversation as a note.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            return
        }

        if (action == NoteNotificationCenter.ACTION_OPEN_NOTE) {
            val noteId = intent.getStringExtra(NoteNotificationCenter.EXTRA_NOTE_ID)
            clearConsumedIntent(intent)
            if (!NoteNotificationActionPolicy.isValidNoteId(noteId)) {
                pendingDestination.value = Screen.Notes.route
                return
            }
            lifecycleScope.launch {
                val exists = withContext(Dispatchers.IO) {
                    NoteNotificationCenter.refreshGroupSummary(applicationContext)
                    NotesRepository(applicationContext).getNote(noteId!!) != null
                }
                pendingDestination.value = if (exists) {
                    Screen.NoteDetail.createRoute(noteId!!)
                } else {
                    Screen.Notes.route
                }
            }
            return
        }

        if (action == NoteReminderWorker.ACTION_OPEN_NOTES || dest == "notes") {
            clearConsumedIntent(intent)
            pendingDestination.value = Screen.Notes.route
            return
        }

        val rawPackage = intent.getStringExtra("packageName")
        val sanitizedPackage = LaunchIntentPolicy.sanitizePackageName(rawPackage)

        if (action == "com.example.doomscroller.ACTION_LEARNING_GATE" || dest == "learning_gate") {
            clearConsumedIntent(intent)
            val prefs = PreferencesManager(this)
            val session = prefs.getReminderSession(sanitizedPackage)
            val rule = prefs.getRule(sanitizedPackage)
            val activePenalty = prefs.getActivePenalty(sanitizedPackage)
            if (LaunchIntentPolicy.canOpenLearningGate(sanitizedPackage, rule, activePenalty, session)) {
                pendingDestination.value = Screen.LearningGate.createRoute(sanitizedPackage)
            } else {
                Log.w(TAG, "Ignored Learning Gate navigation for unmonitored or inactive package: $sanitizedPackage")
            }
        } else if (action == "com.example.doomscroller.ACTION_INTERRUPTION" || dest == "interruption") {
            clearConsumedIntent(intent)
            val prefs = PreferencesManager(this)
            val rule = prefs.getRule(sanitizedPackage)
            val session = prefs.getReminderSession(sanitizedPackage)
            val pending = prefs.getPendingIntervention(sanitizedPackage)
            val activePenalty = prefs.getActivePenalty(sanitizedPackage)
            if (LaunchIntentPolicy.canOpenInterruption(sanitizedPackage, rule, pending, activePenalty, session)) {
                pendingDestination.value = Screen.Interruption.createRoute(sanitizedPackage)
            } else {
                Log.w(TAG, "Ignored Interruption navigation without an active intervention: $sanitizedPackage")
            }
        }
    }
}
