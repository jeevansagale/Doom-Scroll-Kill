package com.example.doomscroller.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteNotificationContentBuilderTest {

    @Test
    fun `markdown formatting is removed from notification previews but original note stays intact`() {
        val raw = """
            # CUDA Tiling

            **Shared memory** lets threads reuse `tiles`.
            Read [the guide](https://example.invalid/guide).
        """.trimIndent()
        val note = note(body = raw, type = FocusNoteType.MARKDOWN)

        val preview = NoteNotificationContentBuilder.build(note)

        assertEquals(raw, note.body)
        assertEquals("MARKDOWN NOTE", preview.typeLabel)
        assertTrue(preview.expandedText.contains("CUDA Tiling"))
        assertTrue(preview.expandedText.contains("Shared memory lets threads reuse tiles."))
        assertTrue(preview.expandedText.contains("Read the guide."))
        assertFalse(preview.expandedText.contains("**"))
        assertFalse(preview.expandedText.contains("https://"))
        assertFalse(preview.expandedText.contains("`"))
    }

    @Test
    fun `collapsed and expanded text stay within the documented preview limits`() {
        val longBody = (1..500).joinToString(" ") { "concept$it" }
        val preview = NoteNotificationContentBuilder.build(note(body = longBody))

        assertTrue(preview.collapsedText.length <= 180)
        assertTrue(preview.expandedText.length <= 1_000)
        assertTrue(preview.collapsedText.isNotBlank())
        assertTrue(preview.expandedText.isNotBlank())
    }

    @Test
    fun `reading time is rounded up at 220 words per minute`() {
        val oneMinute = NoteNotificationContentBuilder.build(
            note(body = (1..220).joinToString(" ") { "word$it" })
        )
        val twoMinutes = NoteNotificationContentBuilder.build(
            note(body = (1..221).joinToString(" ") { "word$it" })
        )

        assertEquals("1 MIN READ", oneMinute.readingTimeLabel)
        assertEquals("2 MIN READ", twoMinutes.readingTimeLabel)
    }

    @Test
    fun `agent conversation is identified distinctly`() {
        val preview = NoteNotificationContentBuilder.build(
            note(body = "Assistant: Here is the explanation.", type = FocusNoteType.AGENT_CONVERSATION)
        )

        assertEquals("AGENT CONVERSATION", preview.typeLabel)
        assertTrue(preview.collapsedText.contains("Assistant"))
    }

    @Test
    fun `image attachment gets a visual preview label instead of pretending OCR exists`() {
        val preview = NoteNotificationContentBuilder.build(
            note(
                body = "Handwritten or visual note saved locally.",
                type = FocusNoteType.IMAGE,
                mimeType = "image/jpeg",
                path = "/private/notes/page.jpg"
            )
        )

        assertEquals("HANDWRITTEN / IMAGE", preview.typeLabel)
        assertEquals("OPEN TO VIEW", preview.readingTimeLabel)
        assertTrue(preview.isImageAttachment)
        assertFalse(preview.isPdfAttachment)
        assertTrue(preview.collapsedText.contains("Open"))
    }

    @Test
    fun `pdf attachment gets a document label and a safe fallback preview`() {
        val preview = NoteNotificationContentBuilder.build(
            note(
                body = "PDF saved locally.",
                type = FocusNoteType.PDF,
                mimeType = "application/pdf",
                path = "/private/notes/lecture.pdf"
            )
        )

        assertEquals("PDF DOCUMENT", preview.typeLabel)
        assertEquals("OPEN TO VIEW", preview.readingTimeLabel)
        assertFalse(preview.isImageAttachment)
        assertTrue(preview.isPdfAttachment)
        assertTrue(preview.collapsedText.contains("Open"))
    }

    @Test
    fun `blank text has a useful fallback instead of an empty notification`() {
        val preview = NoteNotificationContentBuilder.build(note(body = "   "))

        assertTrue(preview.collapsedText.isNotBlank())
        assertTrue(preview.expandedText.isNotBlank())
        assertEquals("1 MIN READ", preview.readingTimeLabel)
    }

    private fun note(
        body: String,
        type: FocusNoteType = FocusNoteType.TEXT,
        mimeType: String? = null,
        path: String? = null
    ) = FocusNote(
        id = "b2f60bc0-97ef-4a21-8a08-21c88fa318c6",
        title = "Preview test",
        body = body,
        attachmentPath = path,
        attachmentMimeType = mimeType,
        createdAtMillis = 1_000L,
        reminderAtMillis = 10_000L,
        reviewedAtMillis = null,
        type = type
    )
}
