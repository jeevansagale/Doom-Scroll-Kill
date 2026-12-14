package com.example.doomscroller.notes

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.UUID

class NotesRepository(context: Context) {
    private val appContext = context.applicationContext
    private val database = NotesDatabase.getInstance(appContext)

    fun getAllNotes(): List<FocusNote> {
        val notes = mutableListOf<FocusNote>()
        val cursor = database.readableDatabase.query(
            "notes",
            null,
            null,
            null,
            null,
            null,
            "CASE WHEN reviewed_at IS NULL THEN 0 ELSE 1 END, reminder_at ASC"
        )
        cursor.use {
            while (it.moveToNext()) notes += it.toFocusNote()
        }
        return notes
    }

    fun getNote(id: String): FocusNote? {
        database.readableDatabase.query(
            "notes",
            null,
            "id = ?",
            arrayOf(id),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toFocusNote() else null
        }
    }

    fun createTextNote(
        title: String,
        body: String,
        reminderAtMillis: Long,
        noteType: FocusNoteType = FocusNoteType.TEXT
    ): FocusNote {
        require(reminderAtMillis > System.currentTimeMillis()) { "Choose a reminder time in the future." }
        val cleanBody = body.trim()
        require(cleanBody.isNotEmpty()) { "Add some text before saving this note." }
        require(cleanBody.length <= MAX_TEXT_CHARS) { "This note is too large. Keep text notes under 250,000 characters." }

        val now = System.currentTimeMillis()
        val note = FocusNote(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifBlank { "Untitled note" }.take(120),
            body = cleanBody,
            attachmentPath = null,
            attachmentMimeType = null,
            createdAtMillis = now,
            reminderAtMillis = reminderAtMillis,
            reviewedAtMillis = null,
            type = noteType
        )
        insert(note)
        return note
    }

    fun importDocument(uri: Uri, reminderAtMillis: Long): FocusNote {
        require(reminderAtMillis > System.currentTimeMillis()) { "Choose a reminder time in the future." }
        val resolver = appContext.contentResolver
        val displayName = queryDisplayName(uri).ifBlank { "Imported note" }
        val mimeType = resolver.getType(uri)?.lowercase() ?: guessMimeType(displayName)
        val bytes = resolver.openInputStream(uri)?.use { readLimited(it, MAX_IMPORT_BYTES) }
            ?: throw IllegalArgumentException("The selected file could not be opened.")

        val extension = displayName.substringAfterLast('.', "").lowercase()
        val isTextDocument = mimeType.startsWith("text/") ||
            mimeType == "application/json" ||
            extension in setOf("txt", "md", "markdown", "json", "csv", "log")

        if (isTextDocument) {
            val text = String(bytes, StandardCharsets.UTF_8).trim()
            require(text.isNotEmpty()) { "The selected text file is empty." }
            require(text.length <= MAX_TEXT_CHARS) { "This text file is too large. Keep imported text under 250,000 characters." }
            return createTextNote(
                title = displayName.substringBeforeLast('.', displayName).ifBlank { "Imported note" },
                body = text,
                reminderAtMillis = reminderAtMillis,
                noteType = if (extension in setOf("md", "markdown")) FocusNoteType.MARKDOWN else FocusNoteType.TEXT
            )
        }

        val isImage = mimeType.startsWith("image/")
        val isPdf = mimeType == "application/pdf" || extension == "pdf"
        require(isImage || isPdf) {
            "Unsupported file type. Import TXT, Markdown, JSON, PDF, or an image."
        }

        val notesDirectory = File(appContext.filesDir, "notes").apply { mkdirs() }
        val safeExtension = extension.takeIf { it.matches(Regex("[a-z0-9]{1,8}")) }
            ?: if (isPdf) "pdf" else "img"
        val attachment = File(notesDirectory, "${UUID.randomUUID()}.$safeExtension")
        try {
            attachment.writeBytes(bytes)
        } catch (error: Exception) {
            // FileOutputStream may leave a partial file when storage runs out or I/O fails.
            // Do not leave an unreferenced attachment in app-private storage.
            attachment.delete()
            throw error
        }

        val now = System.currentTimeMillis()
        val note = FocusNote(
            id = UUID.randomUUID().toString(),
            title = displayName.substringBeforeLast('.', displayName).ifBlank { "Imported attachment" }.take(120),
            body = if (isImage) {
                "Handwritten or visual note saved locally. Open the image when this reminder appears."
            } else {
                "PDF saved locally. Open the document when this reminder appears."
            },
            attachmentPath = attachment.absolutePath,
            attachmentMimeType = if (isImage) mimeType else "application/pdf",
            createdAtMillis = now,
            reminderAtMillis = reminderAtMillis,
            reviewedAtMillis = null,
            type = if (isImage) FocusNoteType.IMAGE else FocusNoteType.PDF
        )

        try {
            insert(note)
        } catch (error: Exception) {
            attachment.delete()
            throw error
        }
        return note
    }

    fun markReviewed(id: String) {
        val values = ContentValues().apply {
            put("reviewed_at", System.currentTimeMillis())
        }
        database.writableDatabase.update("notes", values, "id = ?", arrayOf(id))
    }

    fun snoozeNote(id: String, reminderAtMillis: Long): FocusNote? {
        require(reminderAtMillis > System.currentTimeMillis()) { "Choose a reminder time in the future." }
        val values = ContentValues().apply {
            put("reminder_at", reminderAtMillis)
        }
        val updatedRows = database.writableDatabase.update(
            "notes",
            values,
            "id = ? AND reviewed_at IS NULL",
            arrayOf(id)
        )
        return if (updatedRows == 1) getNote(id) else null
    }

    fun deleteNote(id: String) {
        val note = getNote(id)
        database.writableDatabase.delete("notes", "id = ?", arrayOf(id))
        note?.attachmentPath?.let { File(it).delete() }
    }

    fun openAttachment(note: FocusNote): Boolean {
        val path = note.attachmentPath ?: return false
        val notesDirectory = File(appContext.filesDir, "notes").canonicalFile
        val file = runCatching { File(path).canonicalFile }.getOrNull() ?: return false
        if (file.parentFile != notesDirectory || !file.exists()) return false

        return try {
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.files",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, note.attachmentMimeType ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun insert(note: FocusNote) {
        val values = ContentValues().apply {
            put("id", note.id)
            put("title", note.title)
            put("body", note.body)
            put("attachment_path", note.attachmentPath)
            put("attachment_mime", note.attachmentMimeType)
            put("created_at", note.createdAtMillis)
            put("reminder_at", note.reminderAtMillis)
            putNull("reviewed_at")
            put("note_type", note.type.name)
        }
        database.writableDatabase.insertOrThrow("notes", null, values)
    }

    private fun queryDisplayName(uri: Uri): String {
        return try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0).orEmpty() else ""
                }.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun readLimited(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            require(total <= maxBytes) { "The selected file is larger than 15 MB." }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun guessMimeType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "txt", "md", "markdown", "csv", "log" -> "text/plain"
        "json" -> "application/json"
        "pdf" -> "application/pdf"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        else -> "application/octet-stream"
    }

    private fun Cursor.toFocusNote(): FocusNote = FocusNote(
        id = getString(getColumnIndexOrThrow("id")),
        title = getString(getColumnIndexOrThrow("title")),
        body = getString(getColumnIndexOrThrow("body")),
        attachmentPath = getString(getColumnIndexOrThrow("attachment_path")),
        attachmentMimeType = getString(getColumnIndexOrThrow("attachment_mime")),
        createdAtMillis = getLong(getColumnIndexOrThrow("created_at")),
        reminderAtMillis = getLong(getColumnIndexOrThrow("reminder_at")),
        reviewedAtMillis = getColumnIndex("reviewed_at").let { index ->
            if (index >= 0 && !isNull(index)) getLong(index) else null
        },
        type = getColumnIndex("note_type").let { index ->
            if (index >= 0) runCatching { FocusNoteType.valueOf(getString(index)) }.getOrDefault(FocusNoteType.TEXT)
            else FocusNoteType.TEXT
        }
    )

    companion object {
        private const val MAX_IMPORT_BYTES = 15 * 1024 * 1024
        private const val MAX_TEXT_CHARS = 250_000
    }
}
