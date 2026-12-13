# Doomscroller Developer & Agent Guidelines

## Product and design principles

- Build a **strict but respectful** digital-wellbeing tool. Use clear limits, calm explanations, and visible user-controlled exits. Do not shame the user.
- Follow the Material 3 Expressive visual system (see `docs/design-system-m3-expressive.md`): dynamic color on Android 12+ with calm expressive light/dark fallback palettes, rounded geometry across the shape scale (zero `0.dp` square corners), physics-based spring motion via `MotionScheme.expressive()`, Jetpack Compose Styles API (`ComponentStyles` + `Modifier.styleable`), high-contrast tonal pairings, and accessible touch targets (at least 48 dp for primary controls).
- Make the alternative to scrolling easy: users can save useful material and schedule a deliberate revisit.

## Enforcement invariants

- A per-app daily quota and the global reminder interval are different settings. Never use one value for both.
- A reminder only starts an acknowledgment deadline after Android accepts the notification.
- A notification blocked by permission, rate limiting, or a posting error is **not** an ignored reminder.
- Each missed acknowledgment increments the consecutive ignored count once. Enforcement activates only when the configured threshold is reached.
- Releasing a restriction requires both cooldown completion and learning-gate completion.
- Use foreground usage deltas for reminder cadence; wall-clock time spent in another app must not count as additional monitored-app usage.
- Validate external intents against an active pending intervention or active penalty. Do not let an arbitrary external intent manufacture an enforcement state.

## Notes and privacy invariants

- Notes, shared text, and attachments stay on-device. Do not add network transmission, telemetry, or cloud sync without an explicit product decision.
- Imported files are copied into app-private storage; use FileProvider for read-only external viewing.
- Supported imports: text, Markdown, JSON, PDF, and images. Handwritten pages are attachments; do not claim OCR or transcription.
- Note reminders use unique WorkManager jobs. Reviewed or deleted notes must cancel their reminder work.
- Scheduled notifications are inexact; account for Android background execution and notification permission.

## Architecture and testing

- `data/`: preferences and usage repositories.
- `domain/`: deterministic rule and enforcement state machines.
- `notes/`: local SQLite persistence, attachment import, scheduler, and reminder worker.
- `platform/`: Android services, permissions, and notification delivery.
- `ui/`: Compose screens and navigation.
- Put domain policy in testable functions; keep Android API calls at the platform boundary.

## Commands

- Unit tests: `./gradlew testDebugUnitTest`
- Debug APK: `./gradlew assembleDebug`
- Release APK: `./gradlew assembleRelease`

Do not state that device-level behaviour is verified solely because unit tests or CI pass.
