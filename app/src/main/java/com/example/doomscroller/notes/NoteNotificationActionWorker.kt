package com.example.doomscroller.notes

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class NoteNotificationActionWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        val noteId = inputData.getString(NoteReminderWorker.KEY_NOTE_ID)
            ?: return Result.failure()
        val actionName = inputData.getString(KEY_ACTION)
            ?: return Result.failure()
        if (!NoteNotificationActionPolicy.isValidNoteId(noteId)) return Result.failure()
        val action = runCatching { NoteNotificationAction.valueOf(actionName) }.getOrNull()
            ?: return Result.failure()

        return runCatching {
            val repository = NotesRepository(applicationContext)
            val note = repository.getNote(noteId) ?: return Result.success()
            if (note.isReviewed) return Result.success()

            val scheduler = NoteReminderScheduler(applicationContext)
            when (action) {
                NoteNotificationAction.MARK_REVIEWED -> {
                    repository.markReviewed(noteId)
                    scheduler.cancel(noteId)
                }
                NoteNotificationAction.SNOOZE_1H -> {
                    val reminderAt = NoteNotificationActionPolicy.nextReminderTime(
                        action,
                        System.currentTimeMillis()
                    ) ?: return Result.success()
                    val updated = repository.snoozeNote(noteId, reminderAt) ?: return Result.success()
                    scheduler.schedule(updated)
                }
            }
            NoteNotificationCenter.cancel(applicationContext, noteId)
            NoteNotificationCenter.refreshGroupSummary(applicationContext)
            Result.success()
        }.getOrElse { Result.retry() }
    }

    companion object {
        const val KEY_ACTION = "note_action"
    }
}
