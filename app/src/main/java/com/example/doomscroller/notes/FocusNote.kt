package com.example.doomscroller.notes

data class FocusNote(
    val id: String,
    val title: String,
    val body: String,
    val attachmentPath: String?,
    val attachmentMimeType: String?,
    val createdAtMillis: Long,
    val reminderAtMillis: Long,
    val reviewedAtMillis: Long?,
    val type: FocusNoteType = FocusNoteType.TEXT
) {
    val hasAttachment: Boolean
        get() = !attachmentPath.isNullOrBlank()

    val isReviewed: Boolean
        get() = reviewedAtMillis != null
}
