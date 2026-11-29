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
4. A local notification displays a short, note-aware preview, source label, and reading-time estimate for text notes.
5. Expanding a text/Markdown/agent note reveals up to 1,000 characters. Image notes and PDFs use locally rendered previews when available.
6. Tapping the notification opens the exact note in Quick Read.
7. The notification offers **Mark reviewed** and **Snooze 1 hour** actions.
8. Multiple active note reminders are grouped under one Recall Library summary. A single due note remains a standalone notification.
9. Dismissing a child notification refreshes the group summary; reviewed/deleted notes do not retain scheduled work.

WorkManager is intended for reliable deferrable work, not exact alarms. Android may delay execution because of battery optimisation, device idle, or background scheduling. Notification delivery also requires the user's notification permission and enabled notification channel.

## Storage and privacy

- Metadata and text are stored in a local SQLite database.
- Attachments are copied into the app's private `files/notes` directory.
- FileProvider shares temporary read access only when opening an attachment in another app.
- Android automatic backup is disabled for this app.
- No server upload, cloud account, sync, or external API is used by the Recall Library.

## Known product gaps

- No in-app PDF/image viewer; attachments open externally from Quick Read.
- No OCR or handwriting transcription.
- No note editing or recurring reminder rules yet.
- Notification quick actions are Mark reviewed and Snooze 1 hour only; custom snooze durations are not implemented.
- No export/backup flow yet.
- Notifications are scheduled as one-time jobs and are not exact.
