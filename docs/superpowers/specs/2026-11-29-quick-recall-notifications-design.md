# Quick Recall Notifications — Design

**Date:** 2026-11-29  
**Status:** Approved by the user's instruction to continue the previously discussed design  
**Scope:** Extend the existing local Recall Library into a note-aware quick-reading and review experience.

## Intent

A scheduled note reminder should restore a useful piece of knowledge, not merely tell the user that a note exists. The user should be able to understand a short excerpt in the notification shade, open the exact note when they want more, or finish/snooze the reminder without navigating the whole library.

The existing implementation already stores notes in SQLite, keeps attachments in app-private storage, and schedules one-time WorkManager requests. This design builds on those interfaces rather than introducing a second scheduler or a server.

## Goals

- Show a useful local preview for text, Markdown, and saved agent conversations.
- Show a visual preview for handwritten/image notes and, where supported, a first-page thumbnail for PDFs.
- Open the exact note from the notification and from the Recall Library.
- Support two quick actions: **Mark reviewed** and **Snooze 1 hour**.
- Keep reviewed/deleted notes from producing stale notifications.
- Group multiple due-note notifications so they do not alert independently in a burst.
- Hide note content on secure lock screens by default.
- Keep note data and all preview generation on-device.
- Add a focused reading screen with the note content and its attachment action.

## Non-goals

- OCR, handwriting transcription, PDF text extraction, or AI-generated summaries.
- Cloud sync, accounts, telemetry, or network access.
- Exact-to-the-minute alarm scheduling.
- Recurring reminder rules or spaced-repetition algorithms in this slice.
- Posting public marketing content on the user's behalf.

## Product behaviour

### Notification content

- **Collapsed:** note title, concise preview, source type, and approximate reading time for text.
- **Expanded text:** up to 1,000 characters of cleaned source text using AndroidX `BigTextStyle`.
- **Image / handwritten page:** locally decoded, downsampled attachment using `BigPictureStyle`.
- **PDF:** a small first-page render using Android's `PdfRenderer`; fall back to a text-only preview if rendering fails.
- **Lock screen:** `VISIBILITY_PRIVATE` plus a generic `setPublicVersion()`; no note body, title, or image is exposed on a secure lock screen.
- **Grouping:** individual note notifications use one Recall group key; a private `InboxStyle` summary is shown when two or more notes are active. Only the summary should alert when a group exists.

### Content rules

- Preview generation is deterministic and local. Never send note content to an AI service.
- Markdown decoration is removed for the notification preview; the full original note remains unchanged in storage.
- Collapsed text is capped at 180 characters; expanded text is capped at 1,000 characters.
- Text reading time uses 220 words per minute, rounded up, with a one-minute minimum.
- Attachments are never treated as extracted text. Image and PDF previews are rendered from the stored file only.
- A missing/corrupt attachment falls back to an actionable text notification rather than crashing the worker.

### Actions

- `MARK_REVIEWED`: mark the note reviewed, cancel its unique reminder work, cancel its notification, and refresh the group summary.
- `SNOOZE_1H`: if the note still exists and is not reviewed, move its reminder one hour forward, replace the unique work request, cancel the current notification, and refresh the group summary.
- Replayed or stale action intents must be harmless. The receiver is not exported and action payloads contain a note ID, not file paths or arbitrary SQL.

### Navigation

- Notification content intent navigates to `note_detail/{noteId}`.
- The destination verifies that the ID is valid and that the note still exists before navigation.
- Recall Library note cards open the same detail screen.
- The detail screen includes **Mark reviewed**, **Snooze 1 hour**, and **Open attachment** when one exists.

## Data model

Add `FocusNoteType` with `TEXT`, `MARKDOWN`, `AGENT_CONVERSATION`, `PDF`, and `IMAGE`. Persist it as `note_type` in SQLite. Increment `NotesDatabase` to version 2 and migrate existing rows with the default `TEXT` type. Never destructively recreate the notes database.

Repository interfaces:
- `createTextNote(title, body, reminderAtMillis, noteType = TEXT)`
- `snoozeNote(id, reminderAtMillis): FocusNote?`
- Existing `markReviewed`, `getNote`, and `deleteNote` remain the source of truth.

## Technical approach

Use `NotificationCompat.BigTextStyle` and `BigPictureStyle`, explicit immutable PendingIntents, and a non-exported `BroadcastReceiver` that enqueues a short WorkManager action worker. Keep note scheduling on the existing unique-work-per-note mechanism. Use `PdfRenderer`/BitmapFactory with a strict preview dimension cap and always close native resources.

This approach uses platform-native notification affordances and the existing AndroidX WorkManager dependency. It avoids custom RemoteViews and avoids adding exact-alarm permissions for reminders whose timing can be approximate.

## Approaches considered

1. **Native AndroidX notification styles + detail Activity route + action receiver (chosen).** Uses the platform's expanded notification affordances, system grouping, explicit action intents, and existing WorkManager scheduling. Easier to maintain and accessible through the standard notification shade.
2. **Custom RemoteViews notification.** Rejected because it increases layout and compatibility maintenance, has tighter widget support, and duplicates the Compose quick-read screen.
3. **AlarmManager exact alarms.** Rejected because precise clock-time execution is not essential for note review and would add battery cost and special-permission complexity.

## Privacy and security

- Keep `VISIBILITY_PRIVATE` as the default, attach a generic public version, and never expose note excerpts or thumbnails in that public version.
- No new Android `INTERNET` permission.
- FileProvider remains non-exported and only grants temporary read access for attachment viewing.
- Notification action receiver is `android:exported="false"`.
- Notification action input is validated against the current SQLite note record.
- No attachment path is accepted from an Intent.

## Acceptance criteria

1. Unit tests cover Markdown cleaning, excerpt limits, reading-time calculation, note-kind labels, and missing attachment fallbacks.
2. Existing notes migrate to type `TEXT` without data loss.
3. Opening a notification reaches its exact note; invalid/deleted IDs do not crash or open an arbitrary destination.
4. Mark reviewed cancels both scheduled work and the active notification.
5. Snooze replaces the scheduled reminder and does not revive reviewed/deleted notes.
6. Secure lock-screen content is generic; unlocked expanded content shows the local preview.
7. Multiple due notes are grouped, and a single due note remains a normal notification.
8. `./gradlew testDebugUnitTest` and `./gradlew assembleDebug` pass in CI.
9. Device testing is documented for notification permissions, lock-screen redaction, WorkManager delay, image/PDF previews, grouping, and actions.

## Marketing boundary

Public copy may describe note-aware previews, one-tap review, snoozing, local-first storage, and attachment support only after the implementation is present. It must not claim OCR, AI summaries, exact reminders, cross-device sync, or guaranteed delivery.
