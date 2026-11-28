# Quick Recall Notifications Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Turn scheduled note notifications into secure, actionable quick reads that open the exact saved note.

**Architecture:** Keep SQLite and WorkManager as the source of truth. Add a pure preview builder, persist note type with a non-destructive SQLite migration, route notification taps to a note-detail destination, and process quick actions through a non-exported receiver and one-time WorkManager worker. Render previews locally and group active notifications with Android's native notification group APIs.

**Tech Stack:** Kotlin, AndroidX Core NotificationCompat, AndroidX WorkManager, SQLiteOpenHelper, Jetpack Compose Navigation, PdfRenderer, BitmapFactory, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-11-29-quick-recall-notifications-design.md`

## Implementation checkpoint — 2026-11-29

Implemented on `feat/intentional-focus-notes`:

- Note types and non-destructive SQLite v1 → v2 migration.
- Deterministic Markdown/text previews and reading-time estimates.
- Agent-conversation source tagging.
- Image/PDF thumbnail rendering with private-path validation and bounded decoding.
- Private lock-screen notification version, expanded text/picture styles, grouping and summary refresh.
- Mark Reviewed and Snooze 1H actions via a non-exported receiver and WorkManager worker.
- Direct note-ID deep links into a Quick Read screen.
- Reminder dismissal/group refresh moved to background work.
- README, Recall Library guide, manual test plan, and launch kit.

Verification is still a release gate: the currently available Actions runs are attached to earlier intermediate commits. Run unit tests and `assembleDebug` against the latest PR head before declaring the build verified. Emulator and physical-device validation remain required for lock-screen redaction, notification actions, grouping, image/PDF preview rendering, WorkManager timing, and OEM battery restrictions.

## Global Constraints

- `minSdk 28`; preserve the existing Android/Kotlin/Compose toolchain.
- Do not add Android `INTERNET` permission or network transmission.
- Keep `VISIBILITY_PRIVATE` and a generic public notification version.
- Use WorkManager; do not add exact-alarm permissions.
- Preserve existing note data through SQLite migration.
- Keep attachments in app-private storage and expose them only through the existing non-exported FileProvider.
- Notification action receiver must be non-exported.
- Handwritten images remain images; do not claim OCR or transcription.
- No note content may be transmitted to an AI service.

## Review Focus

1. **Deleted/reviewed note while work is queued:** the worker/action must finish safely without a notification or resurrection.
2. **Stale/replayed PendingIntent:** action must be scoped to one valid note ID and current state.
3. **Corrupt/missing image or PDF:** preview generation must fall back without crashing or leaking a file path.
4. **Two reminders firing close together:** grouping and summary refresh must not leave phantom summaries or independently alerting children.
5. **Notification denied or channel disabled:** no permission workaround; note capture still works and reminder jobs retry according to policy without a tight retry loop.

---

### Task 1: Note type and deterministic preview builder

**Files:**
- Create: `app/src/main/java/com/example/doomscroller/notes/NoteNotificationContentBuilder.kt`
- Modify: `app/src/main/java/com/example/doomscroller/notes/FocusNote.kt`
- Test: `app/src/test/java/com/example/doomscroller/notes/NoteNotificationContentBuilderTest.kt`

**Interfaces:**
- Produces `FocusNoteType` enum values: `TEXT`, `MARKDOWN`, `AGENT_CONVERSATION`, `PDF`, `IMAGE`.
- Produces `NoteNotificationContentBuilder.build(note: FocusNote): NoteNotificationContent`.
- `NoteNotificationContent` fields: `typeLabel`, `collapsedText`, `expandedText`, `readingTimeLabel`, `isImageAttachment`, `isPdfAttachment`.

- [ ] **Step 1: Write failing unit tests** for Markdown cleanup, the 180-character collapsed cap, the 1,000-character expanded cap, 220-WPM reading-time calculation, source labels, and image/PDF fallbacks.
- [ ] **Step 2: Run only the new test class** and confirm it fails because the preview API does not exist.
- [ ] **Step 3: Implement the enum and pure builder**. Preserve raw note text; only transform display previews.
- [ ] **Step 4: Run the new test class**, confirm it passes, then run `./gradlew testDebugUnitTest`.
- [ ] **Step 5: Commit** as `feat(notes): add deterministic quick-recall previews`.

### Task 2: Persist note source type and add snooze repository operation

**Files:**
- Modify: `app/src/main/java/com/example/doomscroller/notes/NotesDatabase.kt`
- Modify: `app/src/main/java/com/example/doomscroller/notes/NotesRepository.kt`
- Modify: `app/src/main/java/com/example/doomscroller/MainActivity.kt`
- Test: extend `NoteNotificationContentBuilderTest.kt` or add a focused pure repository-policy test where applicable.

**Interfaces:**
- Consumes `FocusNoteType` from Task 1.
- Produces `NotesRepository.createTextNote(title, body, reminderAtMillis, noteType = FocusNoteType.TEXT)`.
- Produces `NotesRepository.snoozeNote(id, reminderAtMillis): FocusNote?`.
- SQLite `note_type` defaults to `TEXT`; schema version becomes 2.

- [ ] **Step 1: Add tests** for safe note-type fallbacks and snooze-time validation using a pure policy helper where Android SQLite context is unavailable in JVM tests.
- [ ] **Step 2: Run the focused tests** and verify the missing policy fails.
- [ ] **Step 3: Add schema v2 migration**, persist/read type, preserve existing v1 rows, tag Markdown imports and images/PDFs, and tag shared text as `AGENT_CONVERSATION`.
- [ ] **Step 4: Implement `snoozeNote`**; it must return null for absent/reviewed notes, reject non-future timestamps, update the database atomically, and return the updated note.
- [ ] **Step 5: Run all unit tests and debug compilation**.
- [ ] **Step 6: Commit** as `feat(notes): persist note types and snooze metadata`.

### Task 3: Implement notification quick actions

**Files:**
- Create: `app/src/main/java/com/example/doomscroller/notes/NoteNotificationActionReceiver.kt`
- Create: `app/src/main/java/com/example/doomscroller/notes/NoteNotificationActionWorker.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/java/com/example/doomscroller/notes/NotesViewModel.kt`
- Test: add pure action parsing/policy tests in `app/src/test/java/com/example/doomscroller/notes/NoteNotificationActionTest.kt`.

**Interfaces:**
- Actions: `MARK_REVIEWED`, `SNOOZE_1H`.
- Receiver reads only `note_id` and action; it enqueues unique immediate work.
- Worker re-loads the note from SQLite before mutating state.
- Mark reviewed calls repository, cancels unique reminder work, then cancels the current notification.
- Snooze updates the reminder to `now + 60 minutes`, replaces unique work, cancels current notification.

- [ ] **Step 1: Write action-policy tests** for supported actions, unknown actions, blank/malformed IDs, and the fixed 60-minute snooze duration.
- [ ] **Step 2: Run focused tests** and confirm they fail.
- [ ] **Step 3: Implement receiver and worker**, with receiver `android:exported="false"`; never accept a file path or raw timestamp from an Intent.
- [ ] **Step 4: Run focused and full JVM tests**.
- [ ] **Step 5: Commit** as `feat(notes): add reviewed and snooze notification actions`.

### Task 4: Add exact-note deep linking and Quick Read screen

**Files:**
- Modify: `app/src/main/java/com/example/doomscroller/ui/navigation/Screen.kt`
- Modify: `app/src/main/java/com/example/doomscroller/ui/navigation/DoomscrollerNavGraph.kt`
- Modify: `app/src/main/java/com/example/doomscroller/MainActivity.kt`
- Modify: `app/src/main/java/com/example/doomscroller/ui/screens/NotesScreen.kt`
- Modify: `app/src/main/java/com/example/doomscroller/notes/NotesViewModel.kt`
- Create: `app/src/main/java/com/example/doomscroller/ui/screens/NoteDetailScreen.kt`

**Interfaces:**
- Route `note_detail/{noteId}`; `Screen.NoteDetail.createRoute(noteId)` URL-encodes the validated UUID.
- MainActivity verifies the note exists on IO before setting the pending destination.
- ViewModel exposes `selectedNote: StateFlow<FocusNote?>` and `loadNote(noteId)`.
- Detail screen supports reading, opening an attachment, marking reviewed, and snoozing one hour.

- [ ] **Step 1: Add route/policy tests** for UUID validation and route argument encoding.
- [ ] **Step 2: Run focused tests** and confirm the missing route policy fails.
- [ ] **Step 3: Add the route, deep-link handler, ViewModel state, and Compose detail screen**.
- [ ] **Step 4: Make Recall Library cards open the same Quick Read screen**.
- [ ] **Step 5: Run all JVM tests and Android debug build**.
- [ ] **Step 6: Commit** as `feat(notes): open reminders in focused note reader`.

### Task 5: Deliver styled, grouped, privacy-safe notifications

**Files:**
- Create: `app/src/main/java/com/example/doomscroller/notes/NoteNotificationCenter.kt`
- Create: `app/src/main/java/com/example/doomscroller/notes/NoteAttachmentPreviewLoader.kt`
- Modify: `app/src/main/java/com/example/doomscroller/notes/NoteReminderWorker.kt`
- Modify: `app/src/main/java/com/example/doomscroller/MainActivity.kt`
- Test: extend preview/notification policy tests for stable notification IDs, image/PDF fallback behaviour, and group summary policy.

**Interfaces:**
- `NoteNotificationCenter.show(context, note)`, `cancel(context, noteId)`, and `refreshGroupSummary(context)`.
- `NoteAttachmentPreviewLoader.load(note, maxDimension = 640): Bitmap?`.
- Child notification uses `BigTextStyle` for text or `BigPictureStyle` for image/PDF previews.
- Group children use a shared key; an `InboxStyle` summary is posted only for at least two active note notifications.
- Secure lock-screen version contains generic text only.

- [ ] **Step 1: Write/extend pure policy tests** for notification ID mapping, child/summary thresholds, and preview fallback.
- [ ] **Step 2: Run focused tests** and confirm they fail before implementation.
- [ ] **Step 3: Implement downsampled image decoding and bounded PDF first-page rendering**; close all `PdfRenderer` resources.
- [ ] **Step 4: Implement note notifications**, two explicit action PendingIntents, private visibility, generic public version, and native grouping.
- [ ] **Step 5: Replace generic delivery in NoteReminderWorker** and refresh grouping when detail opens or an action cancels a notification.
- [ ] **Step 6: Run full unit tests and `./gradlew assembleDebug`**.
- [ ] **Step 7: Commit** as `feat(notes): deliver secure quick-read notifications`.

### Task 6: Marketing kit and manual validation guide

**Files:**
- Modify: `README.md`
- Modify: `docs/marketing.md`
- Modify: `docs/recall-library.md`
- Modify: `docs/testing.md`
- Create: `docs/marketing/launch-kit.md`

- [ ] **Step 1: Add a Play Store short/long description, LinkedIn launch post, X post, Reddit project showcase, screenshot storyboard, and two-week content calendar**. Keep all feature claims tied to shipped code.
- [ ] **Step 2: Document manual checks** for notification permission, channel disabled, lock-screen redaction, text/image/PDF preview, grouping, direct note deep link, action replay, snooze, and reviewed/deleted note races.
- [ ] **Step 3: Update README and Recall Library docs** with the actual implemented experience and known limitations.
- [ ] **Step 4: Run full unit tests and debug APK build**.
- [ ] **Step 5: Commit** as `docs(marketing): prepare Recall launch kit`.

---

## Whole-branch verification

- Run `./gradlew testDebugUnitTest`; expected: BUILD SUCCESSFUL and zero failing tests.
- Run `./gradlew assembleDebug`; expected: BUILD SUCCESSFUL and a debug APK artifact.
- Inspect the resulting GitHub Actions run for the latest branch SHA, not an earlier commit.
- Review the complete branch diff against the feature branch base.
- Device-only checks remain a release gate; CI alone does not prove runtime notification timing or OEM battery behaviour.
