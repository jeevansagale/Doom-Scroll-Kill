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
            val note = repository.getNote(noteId)
            val scheduler = NoteReminderScheduler(applicationContext)

            // Notification actions can be replayed after a partial execution or after
            // the note was deleted elsewhere. Remove stale work and UI in either case.
            if (!NoteNotificationActionPolicy.isActionableNote(
                    noteExists = note != null,
                    isReviewed = note?.isReviewed ?: false
                )
            ) {
                scheduler.cancel(noteId)
                NoteNotificationCenter.cancel(applicationContext, noteId)
                return@runCatching Result.success()
            }

            val activeNote = requireNotNull(note)
            when (action) {
                NoteNotificationAction.MARK_REVIEWED -> {
                    repository.markReviewed(noteId)
                    scheduler.cancel(noteId)
                }
                NoteNotificationAction.SNOOZE_1H -> {
                    val reminderAt = NoteNotificationActionPolicy.nextReminderTime(
                        action,
                        System.currentTimeMillis()
                    ) ?: return@runCatching Result.success()
                    val updated = repository.snoozeNote(noteId, reminderAt)
                        ?: return@runCatching Result.success()
                    scheduler.schedule(updated)
                }
            }
            NoteNotificationCenter.cancel(applicationContext, activeNote.id)
            NoteNotificationCenter.refreshGroupSummary(applicationContext)
            Result.success()
        }.getOrElse { Result.retry() }
    }

    companion object {
        const val KEY_ACTION = "note_action"
    }
}
