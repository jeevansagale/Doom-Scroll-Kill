# Doom-Scroll-Kill

<p align="center">
  <img src="app_logo.png" alt="Doomscroller logo" width="150" />
</p>

<p align="center">
  <strong>Take back your attention. Bring your best ideas back.</strong>
</p>

<p align="center">
  An Android digital-wellbeing app that combines per-app usage limits, firm interruption rules, and scheduled reminders to revisit the things you actually want to learn.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat-square&logo=kotlin" alt="Kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Storage-Local--first-1A1A1A?style=flat-square" alt="Local first" />
</p>

<p align="center">
  <strong><a href="https://github.com/jeevansagale/Doom-Scroll-Kill/releases/tag/v2.0">Get the v2.0 GitHub developer build</a></strong>
  <br />
  <sub>Early-testing debug APK — not a signed production release or Google Play listing.</sub>
</p>

---

## Why it exists

A screen-time counter tells you where your attention went. Doom-Scroll-Kill is designed to help you decide what happens next.

Set boundaries for distracting apps, get a clear interruption when you cross them, and turn recovered time into intentional learning. Save a useful agent conversation, a study note, a PDF, or a photo of a handwritten page; schedule a reminder to return to it.

## What it does

### Set boundaries

- **Per-app daily quotas** for the applications you choose to monitor.
- **Foreground usage tracking** based on Android usage events, with explicit permission and unavailable states.
- **Configurable reminder policy**, including the reminder interval, rolling notification cap, and number of ignored reminders before a restriction activates.
- **Two-part restriction release:** the cooldown must finish and the user must complete the short learning gate.
- **User-controlled escape paths:** leave the distracting app or open a destination app you configured.

### Build a recall habit

The **Recall Library** gives useful material a reason to come back.

- Paste text or share a conversation from an agent/chat app into Doomscroller.
- Import `.txt`, Markdown, JSON, PDF, and image files.
- Keep a photo of a handwritten page as an attachment.
- Schedule a reminder to review the item tomorrow, in a few days, next week, or at a chosen date and time.
- Read note-aware previews directly in expanded notifications, with approximate reading time for text.
- Open the exact saved note in Quick Read instead of searching the library.
- Mark a note as revisited or snooze it for one hour from its notification.
- See rendered image or PDF first-page previews where Android can decode the attachment.
- Group multiple due-note notifications and keep private content hidden on secure lock screens by default.
- Mark an item as revisited or remove it when it is no longer useful.

Text and attachments are stored locally in the app's private storage. Scheduled reminders use WorkManager and may be delivered shortly after the selected time depending on Android background and battery policies. Handwritten pages are stored as images; the app does not perform handwriting OCR. PDF previews render the first page locally; PDF text is not extracted.

### Discover with intention

- Browse a small curated catalogue of educational resources.
- Instagram links open the selected topic or creator directly.
- Discovery is offline-first; it does not run live YouTube search or send usage data to a server.

## How the focus loop works

```text
Choose apps
    |
Set per-app daily quotas
    |
Track foreground usage
    |
Quota reached?
    |
Send reminder
    |
Acknowledged? ---- Yes ----> Reset ignored count
    |
    No
    |
Count ignored reminder
    |
Threshold reached?
    |                 |
   No                Yes
    |                 |
Wait for more         Start restriction
foreground use        + learning gate
                      |
              Cooldown + 2 answers
                      |
                Resume monitoring
```

## Privacy and permissions

Doomscroller is local-first.

- Usage records, rules, note text, and note attachments are stored on the device.
- Notes are stored in a local SQLite database; attachments are copied to the app-private files directory.
- The app does not request the Android `INTERNET` permission.
- Notes and usage data are excluded from Android automatic backup.
- Imported files are selected through Android's system document picker.
- Sharing a text conversation creates a local note; it is not uploaded.

The app needs **Usage Access** to read app-usage events. Notification permission is needed for reminders. Overlay permission is optional and affects direct interruption presentation on supported devices.

Doomscroller does not silently terminate other applications or bypass Android permission controls. Interruption behaviour varies by Android version and device manufacturer.

## Build and test

The repository uses Gradle 9.5 and a Java 25 Gradle daemon toolchain.

```bash
git clone https://github.com/jeevansagale/Doom-Scroll-Kill.git
cd Doom-Scroll-Kill

# Unit tests
./gradlew testDebugUnitTest

# Debug APK
./gradlew assembleDebug

# Release APK
./gradlew assembleRelease
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Continuous improvement and APK artifacts

The **Android Build and Tests** GitHub Actions workflow runs on every push to `main`, every pull request targeting `main`, a weekly scheduled health check, and manual dispatch. It runs the unit-test suite, builds the debug APK, and uploads the APK as the `doom-scroll-kill-debug-apk` workflow artifact when the run succeeds.

The **Weekly Engineering Cycle** workflow queues a structured engineering review every Monday at 09:00 IST. Its checklist covers product UX, visual design, architecture, reliability, privacy, tests, and documentation.

The weekly workflow creates or refreshes a GitHub issue; it does **not** autonomously run a coding agent or commit source changes. An agent or maintainer must pick up the task and execute the cycle. See [docs/maintenance-cycle.md](docs/maintenance-cycle.md) and [docs/testing.md](docs/testing.md).

## Architecture

```text
app/src/main/java/com/example/doomscroller/
├── data/          # Preferences, app catalogue, usage data
├── domain/        # Rules, reminder policy, escalation state machine
├── feature/       # Curated topic discovery
├── notes/         # Local notes database, file imports, reminder worker
├── platform/      # Android services, permissions, notifications
└── ui/            # Compose screens, navigation, app state
```

Key implementation details:

| Concern | Implementation |
|---|---|
| App usage | `UsageStatsManager` and `UsageEvents` |
| Rule and session state | Kotlin domain models + SharedPreferences |
| Note storage | SQLite + app-private attachment files |
| Note reminders | AndroidX WorkManager |
| UI | Jetpack Compose + Material 3 |
| Build | Gradle 9.5, Android Gradle Plugin 9.3.3, Kotlin 2.2.10 |

## Current limitations

- Usage data is only available when Android Usage Access is granted.
- OEM battery policies may delay background polling and note reminders.
- Handwritten notes are stored as images; there is no OCR or handwriting transcription yet.
- PDF and image attachments open in an external viewer.
- There is no cloud sync, account system, or cross-device backup.
- The educational discovery catalogue is curated and offline; live YouTube API search is not enabled.
- Overlay presentation depends on user permission and Android restrictions.

## Contributing

Run the unit tests and debug build before submitting changes. Keep reminders honest: a notification that was not successfully posted must never be counted as ignored or trigger a restriction.

See [AGENTS.md](AGENTS.md), [docs/testing.md](docs/testing.md), and [docs/maintenance-cycle.md](docs/maintenance-cycle.md) for development rules and the recurring engineering process.

## License

No license file is currently included. Until a license is added, this repository is source-available for viewing; it does not grant general permission to reuse or redistribute the code.

## Release signing

Release builds are not signed with the Android debug key. To produce a signed release APK, provide these environment variables to Gradle:

```bash
export ANDROID_KEYSTORE_PATH="/absolute/path/to/release-keystore.jks"
export ANDROID_KEYSTORE_PASSWORD="<keystore-password>"
export ANDROID_KEY_ALIAS="<key-alias>"
export ANDROID_KEY_PASSWORD="<key-password>"

./gradlew assembleRelease
```

Without all four values, Gradle produces an unsigned release artifact. Keep keystores and passwords outside the repository.
