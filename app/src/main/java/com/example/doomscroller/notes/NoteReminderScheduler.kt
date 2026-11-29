package com.example.doomscroller.notes

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class NoteReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val workManager = WorkManager.getInstance(appContext)

    fun schedule(note: FocusNote) {
        if (note.isReviewed) {
            cancel(note.id)
            return
        }

        val delayMillis = (note.reminderAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<NoteReminderWorker>()
            .setInputData(workDataOf(NoteReminderWorker.KEY_NOTE_ID to note.id))
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniqueWork(
            workName(note.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(noteId: String) {
        workManager.cancelUniqueWork(workName(noteId))
    }

    private fun workName(noteId: String) = "focus-note-reminder-$noteId"
}
