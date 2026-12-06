package com.example.doomscroller.notes

import java.util.UUID

enum class NoteNotificationAction(val action: String) {
    MARK_REVIEWED("com.example.doomscroller.ACTION_MARK_NOTE_REVIEWED"),
    SNOOZE_1H("com.example.doomscroller.ACTION_SNOOZE_NOTE_1H")
}

object NoteNotificationGroupPolicy {
    fun shouldShowSummary(activeNotifications: Int): Boolean = activeNotifications >= 2
}

object NoteNotificationActionPolicy {
    const val SNOOZE_DURATION_MILLIS = 60 * 60 * 1000L

    fun parse(value: String?): NoteNotificationAction? =
        NoteNotificationAction.values().firstOrNull { it.action == value }

    fun isValidNoteId(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        return runCatching {
            UUID.fromString(value).toString() == value.lowercase()
        }.getOrDefault(false)
    }

    fun isActionableNote(noteExists: Boolean, isReviewed: Boolean): Boolean =
        noteExists && !isReviewed

    fun nextReminderTime(action: NoteNotificationAction, now: Long): Long? =
        when (action) {
            NoteNotificationAction.MARK_REVIEWED -> null
            NoteNotificationAction.SNOOZE_1H -> now + SNOOZE_DURATION_MILLIS
        }
}
