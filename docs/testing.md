# Testing Strategy & Verification

## Automated unit tests

The repository currently contains **86 JUnit unit tests** across 12 test files.

| Subsystem | Coverage |
|---|---|
| Usage tracking | Event-based duration calculation, self-package exclusion, midnight boundaries, screen-off/lock transitions, DST and permission-denied states |
| Enforcement | Daily quota vs global reminder cadence, foreground checks, acknowledgment deadlines, ignored-reminder threshold, cooldown and learning-gate release |
| Notification policy | Rolling 15-minute cap, minimum interval, per-package history isolation |
| Learning content | Question and quote validation, distinct question selection, rotation without immediate repeats |
| Discovery | Curated content repositories, cache behaviour and ViewModel state |
| Security and edge cases | Intent validation, stale event IDs, self-lockout protection, input boundaries and state transitions |
| Recall Library | Notification action validation, snooze timing, grouping policy, and inactive-note action handling |

Run the suite:

```bash
./gradlew testDebugUnitTest
```

Build the debug APK:

```bash
./gradlew assembleDebug
```

## Enforcement regression requirements

The following conditions are product invariants and must remain covered:

1. The per-app daily quota is not reused as the global reminder interval.
2. A notification blocked by permission, rate limiting, or an Android posting failure does not create an acknowledgment deadline.
3. A notification that was not delivered does not increment ignored reminders or trigger a restriction.
4. One missed acknowledgment increments the ignored count once; enforcement activates only at the configured threshold.
5. Reminder cadence is evaluated only while the monitored app is foregrounded.
6. A restriction is released only after the cooldown has elapsed and the learning gate is complete.

## Recall Library manual verification

The current CI workflow runs unit tests and builds the debug APK. It does not yet execute Android instrumentation tests for the document picker, FileProvider, SQLite persistence, WorkManager scheduling, or notification display. Verify these on an emulator and at least one physical Android device before treating the feature as device-validated.

### Import and persistence

1. Save a pasted note and restart the application. Confirm that the note remains in the Recall Library.
2. Import a `.txt`, `.md`, or `.json` file. Confirm its text is stored and displayed.
3. Import a PDF and a handwritten-page image. Confirm each attachment is copied into app-private storage and opens in an external viewer.
4. Simulate an attachment write failure (for example, with a test filesystem or injected failing output stream). Confirm the import fails and no partial file remains in the app-private `notes` directory.
4. Share text from a chat/agent application using Android Share. Confirm that a local note is created and the Notes screen opens.
5. Mark a note as revisited and confirm that its scheduled reminder is cancelled. Delete a note and confirm its reminder is cancelled as well.

### Reminder delivery

1. Grant notification permission and schedule a reminder for a few minutes in the future.
2. Close the app and wait for WorkManager to execute the job.
3. Confirm the notification contains the note title but does not expose note body text on the lock screen.
4. Tap the notification and confirm that the Recall Library opens.
5. Disable notification permission before a scheduled reminder. Confirm the job retries rather than silently dropping the reminder; re-enable permission and verify eventual delivery.
6. Confirm Android battery restrictions may delay delivery beyond the chosen time.

### Quick Recall notifications

0. Schedule exactly one due note. Confirm its notification is presented as a standalone notification (not a grouped child without a summary). Then schedule a second note and confirm the summary appears; dismiss or review one child and confirm the remaining note returns to standalone presentation.

1. Create a text note with a future reminder and confirm its collapsed notification shows the title, short excerpt, source type, and estimated reading time.
2. Expand the notification. Confirm the longer preview is readable and respects the 1,000-character cap.
3. Tap the notification body. Confirm Quick Read opens the exact note rather than the general note list.
4. Tap **Mark reviewed**. Confirm the note is marked reviewed, its unique WorkManager job is cancelled, and the notification is removed.
5. Schedule a second note, tap **Snooze 1H**, and verify the reminder timestamp changes to approximately one hour later and the old notification is cancelled.
6. Import a handwritten-page image. Confirm a bounded image preview is shown when supported and the external viewer can open the original attachment.
7. Import a PDF. Confirm the first page is rendered as a notification preview when supported; confirm the detail screen can open the original PDF.
8. Trigger at least two note reminders close together. Confirm child notifications are grouped under one summary and tapping a child still opens that exact note.
9. Dismiss one child notification and confirm the summary no longer lists it.
10. With a secure lock screen enabled, verify that only generic public-version notification text is visible. Note titles, excerpts, and images must remain private.
11. Disable notifications or the Knowledge reminders channel. Confirm the note itself can still be saved, while reminder work retries rather than silently claiming delivery.
12. Replay an action after a note is reviewed or deleted. Confirm it is a harmless no-op and stale notification/work entries are cleaned up.
13. With exactly one note notification remaining, delete or mark its note reviewed elsewhere. Confirm the standalone notification is removed and no orphan remains after group-summary refresh.

The CI workflow does not run an emulator or Android instrumentation suite for these cases. Validate them on an emulator and a physical device before release.

## Android Digital Wellbeing comparison

To compare usage tracking with Android's system metrics:

1. Grant Usage Access through **Settings → Apps → Special App Access → Usage Access → Doomscroller**.
2. Use one monitored app for a known interval.
3. Compare per-app foreground time with Android **Digital Wellbeing & Parental Controls**.
4. Repeat across midnight and with the screen locked/off.
5. Confirm a denied Usage Access permission is represented as unavailable, not as verified zero.

## CI

The **Android Build and Tests** GitHub Actions workflow runs on:

- Every push to `main`.
- Every pull request targeting `main`.
- A weekly scheduled health check (Monday, 09:30 IST).
- Manual dispatch.

It runs:

- `./gradlew testDebugUnitTest`
- `./gradlew assembleDebug`
- Uploads the debug APK as the `doom-scroll-kill-debug-apk` workflow artifact.

A successful workflow therefore produces a downloadable debug APK for each successful run. The debug APK is not a signed production release. Artifacts are stored by GitHub Actions and are not committed into the source tree.

CI success verifies compilation and the configured JVM unit tests. It does not prove behaviour on all Android versions or OEM battery-management implementations.

## Weekly engineering cycle

The **Weekly Engineering Cycle** workflow opens or refreshes a GitHub issue every Monday at 09:00 IST. It queues a structured review of product UX, visual design, architecture, reliability, privacy, tests, and documentation. It does not run an AI coding agent or change application source by itself. See [maintenance-cycle.md](maintenance-cycle.md).
