package com.example.doomscroller.notes

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.doomscroller.MainActivity
import com.example.doomscroller.R

/**
 * Builds, groups, and cancels private local note notifications.
 * This class never reads note content from outside the app's SQLite database.
 */
object NoteNotificationCenter {
    const val ACTION_OPEN_NOTE = "com.example.doomscroller.ACTION_OPEN_NOTE"
    const val EXTRA_NOTE_ID = "note_id"
    const val ACTION_NOTE_DISMISSED = "com.example.doomscroller.ACTION_NOTE_NOTIFICATION_DISMISSED"

    private const val CHANNEL_ID = NoteReminderWorker.CHANNEL_ID
    private const val GROUP_KEY = "com.example.doomscroller.NOTE_RECALL_GROUP"
    private const val GROUP_SUMMARY_TAG = "note-recall-summary"
    private const val GROUP_SUMMARY_ID = 0x3F000000
    private const val NOTE_TAG_PREFIX = "note:"

    @Synchronized
    fun show(context: Context, note: FocusNote): Boolean {
        val appContext = context.applicationContext
        val manager = NotificationManagerCompat.from(appContext)
        val latestNote = NotesRepository(appContext).getNote(note.id)
        if (latestNote == null || latestNote.isReviewed) {
            manager.cancel(noteTag(note.id), notificationId(note.id))
            refreshGroupSummary(appContext)
            return true
        }
        if (!canPost(appContext, manager)) return false

        createChannel(appContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val systemManager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (systemManager.getNotificationChannel(CHANNEL_ID)?.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }

        val id = notificationId(note.id)
        val tag = noteTag(note.id)
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            id,
            Intent(appContext, MainActivity::class.java).apply {
                action = ACTION_OPEN_NOTE
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_NOTE_ID, note.id)
                data = Uri.parse("doomscroller://note/${note.id}")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val content = NoteNotificationContentBuilder.build(latestNote)
        val previewBitmap = if (latestNote.hasAttachment) {
            NoteAttachmentPreviewLoader(appContext).load(latestNote)
        } else null

        val notification = buildChildNotification(
            context = appContext,
            note = latestNote,
            content = content,
            contentIntent = pendingIntent,
            previewBitmap = previewBitmap,
            grouped = true,
            onlyAlertOnce = false
        )
        return runCatching {
            manager.notify(tag, id, notification)
            refreshGroupSummary(appContext)
            true
        }.getOrDefault(false)
    }

    @Synchronized
    fun cancel(context: Context, noteId: String) {
        val manager = NotificationManagerCompat.from(context.applicationContext)
        manager.cancel(noteTag(noteId), notificationId(noteId))
        refreshGroupSummary(context)
    }

    @Synchronized
    fun refreshGroupSummary(context: Context) {
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val activeIds = manager.activeNotifications
            .mapNotNull { status ->
                val tag = status.tag ?: return@mapNotNull null
                if (tag.startsWith(NOTE_TAG_PREFIX)) tag.removePrefix(NOTE_TAG_PREFIX) else null
            }
            .distinct()

        if (!NoteNotificationGroupPolicy.shouldShowSummary(activeIds.size)) {
            NotificationManagerCompat.from(appContext).cancel(GROUP_SUMMARY_TAG, GROUP_SUMMARY_ID)
            activeIds.firstOrNull()?.let { noteId ->
                val note = NotesRepository(appContext).getNote(noteId)
                if (NoteNotificationActionPolicy.isActionableNote(
                        noteExists = note != null,
                        isReviewed = note?.isReviewed ?: false
                    )
                ) {
                    val activeNote = requireNotNull(note)
                    val content = NoteNotificationContentBuilder.build(activeNote)
                    val pending = openPendingIntent(appContext, noteId, notificationId(noteId))
                    val bitmap = if (activeNote.hasAttachment) NoteAttachmentPreviewLoader(appContext).load(activeNote) else null
                    NotificationManagerCompat.from(appContext).notify(
                        noteTag(noteId),
                        notificationId(noteId),
                        buildChildNotification(
                            appContext, activeNote, content, pending, bitmap,
                            grouped = false, onlyAlertOnce = true
                        )
                    )
                } else {
                    // A single surviving system notification can outlive its note.
                    // Remove it rather than leaving an orphan after the group summary is dismissed.
                    NotificationManagerCompat.from(appContext).cancel(noteTag(noteId), notificationId(noteId))
                }
            }
            return
        }

        val notes = activeIds.mapNotNull { id ->
            NotesRepository(appContext).getNote(id)?.takeUnless { it.isReviewed }
        }
        val liveIds = notes.map { it.id }.toSet()
        activeIds.filterNot { it in liveIds }.forEach { staleId ->
            NotificationManagerCompat.from(appContext).cancel(noteTag(staleId), notificationId(staleId))
        }
        if (!NoteNotificationGroupPolicy.shouldShowSummary(notes.size)) {
            NotificationManagerCompat.from(appContext).cancel(GROUP_SUMMARY_TAG, GROUP_SUMMARY_ID)
            notes.singleOrNull()?.let { remaining ->
                val content = NoteNotificationContentBuilder.build(remaining)
                val pending = openPendingIntent(appContext, remaining.id, notificationId(remaining.id))
                val bitmap = if (remaining.hasAttachment) {
                    NoteAttachmentPreviewLoader(appContext).load(remaining)
                } else null
                NotificationManagerCompat.from(appContext).notify(
                    noteTag(remaining.id),
                    notificationId(remaining.id),
                    buildChildNotification(
                        appContext, remaining, content, pending, bitmap,
                        grouped = false, onlyAlertOnce = true
                    )
                )
            }
            return
        }

        val summaryIntent = PendingIntent.getActivity(
            appContext,
            GROUP_SUMMARY_ID,
            Intent(appContext, MainActivity::class.java).apply {
                action = NoteReminderWorker.ACTION_OPEN_NOTES
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle("${notes.size} notes ready to revisit")
            .setSummaryText("Your Recall Library")
        notes.forEach { note ->
            val preview = NoteNotificationContentBuilder.build(note)
            inbox.addLine("${note.title}: ${preview.collapsedText}")
            val childIntent = openPendingIntent(appContext, note.id, notificationId(note.id))
            NotificationManagerCompat.from(appContext).notify(
                noteTag(note.id),
                notificationId(note.id),
                buildChildNotification(
                    appContext, note, preview, childIntent,
                    if (note.hasAttachment) NoteAttachmentPreviewLoader(appContext).load(note) else null,
                    grouped = true,
                    onlyAlertOnce = true
                )
            )
        }

        val summary = privateBuilder(appContext)
            .setContentTitle("A little knowledge to bring back")
            .setContentText("${notes.size} saved notes are ready for a quick read.")
            .setStyle(inbox)
            .setGroup(GROUP_KEY)
            .setGroupSummary(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(summaryIntent)
            .setDeleteIntent(dismissSummaryPendingIntent(appContext))
            .build()
        NotificationManagerCompat.from(appContext).notify(GROUP_SUMMARY_TAG, GROUP_SUMMARY_ID, summary)
    }

    private fun buildChildNotification(
        context: Context,
        note: FocusNote,
        content: NoteNotificationContent,
        contentIntent: PendingIntent,
        previewBitmap: Bitmap?,
        grouped: Boolean,
        onlyAlertOnce: Boolean
    ): Notification {
        val builder = privateBuilder(context)
            .setContentTitle("Time to revisit: ${note.title}")
            .setContentText(content.collapsedText)
            .setSubText("${content.typeLabel} • ${content.readingTimeLabel}")
            .setContentIntent(contentIntent)
            .setDeleteIntent(dismissPendingIntent(context, note.id))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(note.title)
                    .bigText(content.expandedText)
                    .setSummaryText("${content.typeLabel} • ${content.readingTimeLabel}")
            )
            .addAction(
                0,
                "MARK REVIEWED",
                actionPendingIntent(context, note.id, NoteNotificationAction.MARK_REVIEWED)
            )
            .addAction(
                0,
                "SNOOZE 1H",
                actionPendingIntent(context, note.id, NoteNotificationAction.SNOOZE_1H)
            )
        if (grouped) {
            builder.setGroup(GROUP_KEY)
                .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
        }
        if (previewBitmap != null) {
            builder.setLargeIcon(previewBitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(previewBitmap)
                    .setBigContentTitle(note.title)
                    .setSummaryText("${content.typeLabel} • Open to review")
            )
        }
        return builder.build()
    }

    private fun privateBuilder(context: Context): NotificationCompat.Builder {
        val publicVersion = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_eye)
            .setContentTitle("A saved note is ready")
            .setContentText("Open Doomscroller to revisit something useful.")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_eye)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
    }

    private fun actionPendingIntent(
        context: Context,
        noteId: String,
        action: NoteNotificationAction
    ): PendingIntent {
        val requestCode = notificationId(noteId) xor action.ordinal
        val intent = Intent(context, NoteNotificationActionReceiver::class.java).apply {
            this.action = action.action
            data = Uri.parse("doomscroller://note-action/${noteId}/${action.name}")
            putExtra(NoteReminderWorker.KEY_NOTE_ID, noteId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun openPendingIntent(context: Context, noteId: String, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java).apply {
                action = ACTION_OPEN_NOTE
                data = Uri.parse("doomscroller://note/${noteId}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_NOTE_ID, noteId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun canPost(context: Context, manager: NotificationManagerCompat): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Knowledge reminders",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Private reminders to revisit saved notes and conversations"
                    }
                )
            }
        }
    }

    private fun dismissPendingIntent(context: Context, noteId: String): PendingIntent {
        val intent = Intent(context, NoteNotificationActionReceiver::class.java).apply {
            action = ACTION_NOTE_DISMISSED
            data = Uri.parse("doomscroller://note-dismissed/${noteId}")
            putExtra(EXTRA_NOTE_ID, noteId)
        }
        return PendingIntent.getBroadcast(
            context,
            notificationId(noteId) xor 0x40000000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun dismissSummaryPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, NoteNotificationActionReceiver::class.java).apply {
            action = ACTION_NOTE_DISMISSED
            data = Uri.parse("doomscroller://note-dismissed/group")
        }
        return PendingIntent.getBroadcast(
            context,
            GROUP_SUMMARY_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun noteTag(noteId: String) = NOTE_TAG_PREFIX + noteId

    private fun notificationId(noteId: String): Int {
        val id = noteId.hashCode() and 0x3FFFFFFF
        return if (id == GROUP_SUMMARY_ID || id == 0) 1 else id
    }
}
