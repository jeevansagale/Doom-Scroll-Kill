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
            return Result.retry()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.retry()
        }

        return if (NoteNotificationCenter.show(applicationContext, note)) {
            Result.success()
        } else {
            // Respect a disabled channel / permission instead of falsely counting delivery.
            Result.retry()
        }
    }

    companion object {
        const val KEY_NOTE_ID = "note_id"
        const val EXTRA_NOTE_ID = "note_id"
        const val ACTION_OPEN_NOTES = "com.example.doomscroller.ACTION_OPEN_NOTES"
        const val CHANNEL_ID = "doomscroller_knowledge_reminders"
    }
}
