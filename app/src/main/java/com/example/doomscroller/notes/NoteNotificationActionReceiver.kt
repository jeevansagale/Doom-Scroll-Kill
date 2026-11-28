package com.example.doomscroller.notes

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

/**
 * Only internal PendingIntents created by the app can reach this receiver.
 * Input is reduced to a validated note UUID and a closed action enum.
 */
class NoteNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == NoteNotificationCenter.ACTION_NOTE_DISMISSED) {
            val refreshRequest = OneTimeWorkRequestBuilder<NoteNotificationGroupRefreshWorker>()
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                "note-notification-group-refresh",
                ExistingWorkPolicy.REPLACE,
                refreshRequest
            )
            return
        }
        val action = NoteNotificationActionPolicy.parse(intent.action) ?: return
        val noteId = intent.getStringExtra(NoteReminderWorker.KEY_NOTE_ID)
            ?: return
        if (!NoteNotificationActionPolicy.isValidNoteId(noteId)) return

        val request = OneTimeWorkRequestBuilder<NoteNotificationActionWorker>()
            .setInputData(
                workDataOf(
                    NoteNotificationWorker.KEY_NOTE_ID to noteId,
                    NoteNotificationActionWorker.KEY_ACTION to action.name
                )
            )
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "note-action-$noteId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
