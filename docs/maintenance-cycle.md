# Weekly Engineering Maintenance Cycle

## Cadence

A GitHub Actions workflow opens a maintenance issue every Monday at 09:00 India Standard Time. If a weekly-cycle issue is already open, it adds a dated check-in comment rather than creating another duplicate issue.

This is a recurring engineering queue, not an autonomous coding agent. A maintainer or an AI coding session must pick up the issue, inspect the current repository state, implement the selected work, and verify it.

## Objective

Continuously improve Doom-Scroll-Kill across product experience, visual design, architecture, reliability, privacy, and test quality. Prefer one complete, user-visible vertical slice over several superficial changes. Do not add features merely to create activity.

## Required cycle

1. Read `AGENTS.md`, `README.md`, and `docs/testing.md` before changing code.
2. Inspect the current `main` branch, open issues, recent commits, and latest Android Actions results. Do not rely on an old roadmap when the code has moved.
3. Identify the highest-value improvement using user impact, correctness, accessibility, maintainability, and implementation risk.
4. Review the affected UI for hierarchy, spacing, typography, contrast, touch targets, and loading/empty/error/permission states. Preserve the Material 3 Expressive visual system defined in `AGENTS.md` and `docs/design-system-m3-expressive.md`.
5. Keep domain policy deterministic and testable. Keep Android framework calls at platform boundaries. Avoid speculative abstractions and broad refactors without a concrete benefit.
6. Preserve enforcement, notification-delivery, Recall Library, and privacy invariants in `AGENTS.md`. Any new behaviour needs regression tests.
7. Update relevant documentation and release notes when behaviour, setup, or user-facing capabilities change.
8. Run `./gradlew testDebugUnitTest` and `./gradlew assembleDebug`. Confirm the GitHub Actions run succeeds and its `doom-scroll-kill-debug-apk` artifact exists.
9. Commit completed, validated changes to `main`, as requested by the repository owner. Never report a change or build as complete until its commit and CI result have been verified.

## Review areas

Review these areas each cycle; work only where the current code shows a real opportunity.

- **Product and UX:** focus setup, app selection, quota comprehension, intervention clarity, user-controlled exits, note capture, Quick Read, review and snooze flows.
- **Visual design and accessibility:** consistency with Material 3 Expressive (dynamic color + light/dark expressive fallback palettes, tonal surface hierarchy, rounded geometry, `MotionScheme.expressive()`, Jetpack Compose Styles API), high-contrast typography, minimum 48 dp primary touch targets, readable notification previews, and clear permission/error states.
- **Architecture:** separation of data/domain/platform/UI responsibilities, persistence boundaries, WorkManager uniqueness and cancellation, state restoration, navigation and intent validation.
- **Reliability and privacy:** usage-event accounting, midnight boundaries, notification acceptance/retry semantics, secure lock-screen previews, local-only storage, attachment handling, and Android background restrictions.
- **Engineering quality:** regression tests, maintainable Kotlin, dependency/toolchain health, build reproducibility, and accurate documentation.

## Candidate roadmap

Prioritize based on current source and open issues; this is a direction, not a promise to implement every item.

1. **Reliability first:** strengthen regression coverage around usage events, reminder delivery/retries, pending interventions, and note reminder lifecycle.
2. **Recall Library workflow:** improve capture, organization, search/discovery, Quick Read, and review completion where current architecture supports it.
3. **Design-system consistency:** audit every screen and system surface, then consolidate repeated UI patterns without weakening the established visual identity.
4. **Architecture quality:** improve repository boundaries, state handling, persistence/migrations, and test seams only when a specific maintenance or correctness problem is identified.
5. **Release readiness:** expand device/instrumentation coverage, document supported Android behaviour, and make release/versioning steps reproducible.

## Definition of done

- The selected change solves a documented user or engineering problem.
- Relevant unit/regression tests are added or updated and pass.
- UI changes account for accessibility and all relevant states.
- Privacy and enforcement invariants remain intact.
- Documentation reflects the shipped behaviour.
- Changes are committed to `main`.
- Android Build and Tests passes and uploads a fresh debug APK artifact.

If no safe, worthwhile change is supported by evidence, record the audit findings and the reason for not changing code. Avoid churn.
