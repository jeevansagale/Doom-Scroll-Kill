package com.example.doomscroller.notes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import kotlin.math.min

/**
 * Produces bounded local thumbnails for image and PDF notes.
 * Files outside the app-private notes directory are never opened.
 */
class NoteAttachmentPreviewLoader(context: Context) {
    private val appContext = context.applicationContext

    fun load(note: FocusNote, maxDimension: Int = DEFAULT_MAX_DIMENSION): Bitmap? {
        if (maxDimension <= 0) return null
        val path = note.attachmentPath ?: return null
        val file = resolvePrivateAttachment(path) ?: return null
        if (!file.isFile || file.length() <= 0L || file.length() > MAX_ATTACHMENT_BYTES) return null

        return runCatching {
            when {
                note.type == FocusNoteType.PDF ||
                    note.attachmentMimeType.equals("application/pdf", ignoreCase = true) ->
                    renderPdfFirstPage(file, maxDimension)
                note.type == FocusNoteType.IMAGE ||
                    note.attachmentMimeType.orEmpty().startsWith("image/") ->
                    decodeImage(file, maxDimension)
                else -> null
            }
        }.getOrNull()
    }

    private fun resolvePrivateAttachment(path: String): File? = runCatching {
        val directory = File(appContext.filesDir, "notes").canonicalFile
        val candidate = File(path).canonicalFile
        if (candidate.parentFile == directory) candidate else null
    }.getOrNull()

    private fun decodeImage(file: File, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > maxDimension * 2 ||
            bounds.outHeight / sample > maxDimension * 2
        ) {
            sample *= 2
        }

        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
        )?.scaleToFit(maxDimension)
    }

    private fun renderPdfFirstPage(file: File, maxDimension: Int): Bitmap? {
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (renderer.pageCount <= 0) {
                    null
                } else {
                    renderer.openPage(0).use { page ->
                        val scale = min(
                            maxDimension.toFloat() / page.width,
                            maxDimension.toFloat() / page.height
                        ).coerceAtMost(1f)
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        Canvas(bitmap).drawColor(Color.WHITE)
                        page.render(bitmap, Rect(0, 0, width, height), null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }
    }

    private fun Bitmap.scaleToFit(maxDimension: Int): Bitmap {
        val scale = min(
            maxDimension.toFloat() / width,
            maxDimension.toFloat() / height
        ).coerceAtMost(1f)
        if (scale >= 1f) return this

        val resized = Bitmap.createScaledBitmap(
            this,
            (width * scale).toInt().coerceAtLeast(1),
            (height * scale).toInt().coerceAtLeast(1),
            true
        )
        if (resized !== this) recycle()
        return resized
    }

    companion object {
        const val DEFAULT_MAX_DIMENSION = 640
        private const val MAX_ATTACHMENT_BYTES = 15L * 1024L * 1024L
    }
}
