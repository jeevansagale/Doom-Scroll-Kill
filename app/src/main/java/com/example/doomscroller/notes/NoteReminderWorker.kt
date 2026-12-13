package com.example.doomscroller.notes

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters

class NoteReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        val noteId = inputData.getString(KEY_NOTE_ID) ?: return Result.failure()
        if (!NoteNotificationActionPolicy.isValidNoteId(noteId)) return Result.failure()

        val note = NotesRepository(applicationContext).getNote(noteId) ?: return Result.success()
        if (note.isReviewed) return Result.success()

        if (!NotificationManagerCompat.from(applicationContext).areNotificationsEnabled()) {
            return if (runAttemptCount >= MAX_RETRY_ATTEMPTS) Result.failure() else Result.retry()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return if (runAttemptCount >= MAX_RETRY_ATTEMPTS) Result.failure() else Result.retry()
        }

        return if (NoteNotificationCenter.show(applicationContext, note)) {
            Result.success()
        } else {
            // Respect a disabled channel / permission without infinite unbounded retries.
            if (runAttemptCount >= MAX_RETRY_ATTEMPTS) Result.failure() else Result.retry()
        }
    }

    companion object {
        const val MAX_RETRY_ATTEMPTS = 5
        const val KEY_NOTE_ID = "note_id"
        const val EXTRA_NOTE_ID = "note_id"
        const val ACTION_OPEN_NOTES = "com.example.doomscroller.ACTION_OPEN_NOTES"
        const val CHANNEL_ID = "doomscroller_knowledge_reminders"
    }
}
