# Iddera Mobile Take-Home

## Build tools & versions used

- Kotlin Multiplatform with Kotlin `2.3.20`
- Compose Multiplatform / Jetpack Compose `1.10.3`
- Android Gradle Plugin `8.11.2`
- Gradle wrapper `8.14.3`
- Min SDK `24`, target SDK `36`, compile SDK `36`

## Steps to run the app (state which platform(s) you implemented Android, iOS, or both)

- Implemented platform: `Android`
- Open the project in Android Studio and run the `composeApp` Android target on an emulator or device.
- Terminal build:

```bash
./gradlew :composeApp:assembleDebug
```

- Terminal tests:

```bash
./gradlew test --no-daemon
```

## Kotlin Multiplatform: what did you share and if you did not use KMP, why not?

I used KMP for the business/domain layer in `shared/commonMain`.

Shared code includes:

- domain models for entries, settings, and units
- validation rules for intake volume and daily goal
- home calculations for today total, remaining goal, and progress
- history ordering
- weekly summary aggregation and simple insight helpers

Android-specific code in `composeApp/androidMain` handles:

- Compose UI and navigation
- local file persistence
- CSV export and Android share sheet integration
- Android date/time pickers

This split keeps the logic that benefits from reuse and tests in KMP while keeping the shipped UI native on Android, which matches the brief.

## What areas of the app did you focus on?

- Clear, calm Android UI with strong empty, validation, and destructive-action states
- Stable shared business rules instead of ad-hoc math in composables
- Fully offline persistence with restart-safe local storage
- Complete required flow coverage plus all optional items from the brief

## What was the reason for your focus? What problems were you trying to solve?

The brief emphasized maintainability, trustworthy on-device behavior, and product sense over raw feature count. I optimized for:

- predictable totals and progress derived from one shared logic layer
- small, reviewable architecture with minimal hidden magic
- humane first-run and no-data states so the app never feels unfinished
- optional features that still support the core job instead of distracting from it

## Roughly how long did you spend on this project?

Roughly `7-9 hours` for implementation, UI polish, domain tests, and README completion.

## Trade-offs: what would you have done differently with more time?

- Replace the local JSON file store with Room or DataStore for stronger schema evolution and safer concurrent writes.
- Add screenshot/UI tests for the key empty, detail, and settings flows.
- Improve the chart with accessibility narration and richer weekly comparisons.
- Ship a dedicated Android theme resource and launcher branding pass.
- Finish an iOS client that reuses the same shared logic layer.

## What do you think is the weakest part of the project?

The weakest part is the persistence layer. It is intentionally simple and fully offline, but a production Android app would benefit from a more structured persistence solution and migration strategy than a single JSON file.

## Tests: what did you cover, and what did you skip intentionally?

Covered:

- shared-domain unit tests for today totals
- progress and remaining-goal calculations
- weekly summary generation
- validation behavior

Skipped intentionally:

- screenshot/UI tests
- instrumentation tests around Android dialogs and share intents
- persistence corruption/recovery tests

Those would be my next additions after locking the feature set.

## Dependencies & attribution (including copied code or snippets)

Dependencies used:

- Jetpack Compose / Compose Multiplatform
- AndroidX Lifecycle
- AndroidX Navigation Compose
- `kotlinx-datetime`
- `kotlinx-serialization-json`
- `kotlinx-coroutines`

Attribution:

- No copied third-party source files were vendored into the repo.
- The app uses standard platform and library APIs only.

## Anything else we should know?

- The app is fully offline. There are no network calls, remote APIs, auth, sync, or backend dependencies.
- Required features implemented:
  - Home with today total and goal progress
  - Log intake with timestamp editing
  - History list
  - Detail view with delete
  - Settings for goal, unit, and larger text
  - empty and validation states
- Optional features implemented:
  - edit existing entry
  - restrained weekly summary/chart
  - offline CSV export via Android share sheet
  - purposeful motion through animated total/progress updates
- History is shown newest-first and grouped by day.
