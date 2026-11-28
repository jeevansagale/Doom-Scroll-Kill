package com.example.doomscroller.notes

/**
 * Small, deterministic previews for the Android notification shade.
 *
 * The original note body is never modified and no content leaves the device.
 */
data class NoteNotificationContent(
    val typeLabel: String,
    val collapsedText: String,
    val expandedText: String,
    val readingTimeLabel: String,
    val isImageAttachment: Boolean,
    val isPdfAttachment: Boolean
)

object NoteNotificationContentBuilder {
    const val COLLAPSED_LIMIT = 180
    const val EXPANDED_LIMIT = 1_000
    const val WORDS_PER_MINUTE = 220

    fun build(note: FocusNote): NoteNotificationContent {
        val isImage = note.type == FocusNoteType.IMAGE ||
            note.attachmentMimeType.orEmpty().startsWith("image/")
        val isPdf = note.type == FocusNoteType.PDF ||
            note.attachmentMimeType.equals("application/pdf", ignoreCase = true)

        if (isImage || isPdf) {
            val fallback = if (isImage) {
                "Handwritten page saved. Open it to read the page."
            } else {
                "PDF saved. Open it to continue reading."
            }
            return NoteNotificationContent(
                typeLabel = if (isImage) "HANDWRITTEN / IMAGE" else "PDF DOCUMENT",
                collapsedText = fallback,
                expandedText = fallback,
                readingTimeLabel = "OPEN TO VIEW",
                isImageAttachment = isImage,
                isPdfAttachment = isPdf
            )
        }

        val cleaned = cleanMarkdown(note.body).ifBlank {
            "Your saved note is ready for a quick review."
        }
        val wordCount = cleaned.split(Regex("\\s+")).count { it.isNotBlank() }.coerceAtLeast(1)
        val minutes = ((wordCount + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE).coerceAtLeast(1)

        return NoteNotificationContent(
            typeLabel = when (note.type) {
                FocusNoteType.TEXT -> "QUICK NOTE"
                FocusNoteType.MARKDOWN -> "MARKDOWN NOTE"
                FocusNoteType.AGENT_CONVERSATION -> "AGENT CONVERSATION"
                FocusNoteType.PDF -> "PDF DOCUMENT"
                FocusNoteType.IMAGE -> "HANDWRITTEN / IMAGE"
            },
            collapsedText = truncateAtWord(cleaned, COLLAPSED_LIMIT),
            expandedText = truncateAtWord(cleaned, EXPANDED_LIMIT),
            readingTimeLabel = "$minutes MIN READ",
            isImageAttachment = false,
            isPdfAttachment = false
        )
    }

    internal fun cleanMarkdown(raw: String): String {
        return raw
            .replace(Regex("(?s)\\x60{3}[a-zA-Z0-9_+.-]*\\s*(.*?)\\x60{3}")) { it.groupValues[1] }
            .replace(Regex("(?m)^\\s{0,3}#{1,6}\\s+"), "")
            .replace(Regex("!\\[([^]]*)]\\([^)]*\\)"), "$1")
            .replace(Regex("\\[([^]]+)]\\(([^)]+)\\)"), "$1")
            .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
            .replace(Regex("__(.+?)__"), "$1")
            .replace(Regex("~~(.+?)~~"), "$1")
            .replace(Regex("(?<!\\*)\\*([^*]+)\\*(?!\\*)"), "$1")
            .replace(Regex("(?<!_)_([^_]+)_(?!_)"), "$1")
            .replace('`', ' ')
            .replace(Regex("(?m)^\\s*[-*+]\\s+"), "• ")
            .replace(Regex("(?m)^\\s*\\d+[.)]\\s+"), "• ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun truncateAtWord(value: String, maxLength: Int): String {
        if (value.length <= maxLength) return value
        val contentLimit = maxLength - 1
        val safeEnd = value.lastIndexOf(' ', contentLimit - 1)
        val end = if (safeEnd > contentLimit / 2) safeEnd else contentLimit
        return value.substring(0, end).trimEnd() + "…"
    }
}
