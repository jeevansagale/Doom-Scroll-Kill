# Recall Library

## Purpose

The Recall Library turns Doomscroller from a restriction-only tool into a practical place to capture useful knowledge and revisit it intentionally.

## Supported intake

| Source | Handling |
|---|---|
| Pasted text | Stored as a text note |
| Shared agent/chat conversation | `ACTION_SEND` text is saved as a local note |
| `.txt`, `.md`, `.markdown`, `.json`, `.csv`, `.log` | Imported as text |
| PDF | Copied into app-private storage and opened by an external PDF viewer |
| Image, including a handwritten page photo | Copied into app-private storage and opened by an external image viewer |

Handwritten pages are not OCR'd. PDF text is not extracted. The original attachment is preserved for review.

## Reminder behaviour

1. The user chooses a reminder time.
2. A unique WorkManager one-time job is scheduled for that note.
3. When the job runs, it loads the note from SQLite and checks that it has not been reviewed or deleted.
4. A local notification shows the note title and a short preview.
5. Tapping the notification opens the Recall Library.
6. Marking a note as revisited or deleting it cancels the scheduled work.

WorkManager is intended for reliable deferrable work, not exact alarms. Android may delay execution because of battery optimisation, device idle, or background scheduling. Notification delivery also requires the user's notification permission and enabled notification channel.

## Storage and privacy

- Metadata and text are stored in a local SQLite database.
- Attachments are copied into the app's private `files/notes` directory.
- FileProvider shares temporary read access only when opening an attachment in another app.
- Android automatic backup is disabled for this app.
- No server upload, cloud account, sync, or external API is used by the Recall Library.

## Known product gaps

- No in-app PDF/image viewer.
- No OCR or handwriting transcription.
- No note editing or recurring reminder rules yet.
- No export/backup flow yet.
- Notifications are scheduled as one-time jobs and are not exact.
