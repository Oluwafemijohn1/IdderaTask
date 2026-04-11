# Iddera Mobile Take-Home

## Build tools & versions used

- Kotlin Multiplatform with Kotlin `2.3.20`
- Compose Multiplatform / Jetpack Compose `1.10.3`
- Android Gradle Plugin `8.11.2`
- Gradle wrapper `8.14.3`
- iOS app built with SwiftUI in Xcode
- Min SDK `24`, target SDK `36`, compile SDK `36`

## Steps to run the app

- Implemented platforms: `Android` and `iOS`

Android:

```bash
./gradlew :composeApp:assembleDebug
```

- Open the project in Android Studio and run the `composeApp` target on an emulator or device.

Shared + Android tests:

```bash
./gradlew test --no-daemon
```

iOS:

- Open [iosApp.xcodeproj](/IdderaTask/iosApp/iosApp.xcodeproj/project.pbxproj) in Xcode.
- Run the `iosApp` app target on a simulator or device.
- Run the `iosAppTests` XCTest target from Xcode for the iOS unit tests.

## Kotlin Multiplatform: what is shared

I used KMP for the shared data and domain layer in [`shared/src/commonMain`](/AndroidStudioProjects/IdderaTask/shared/src/commonMain).

Shared code includes:

- domain models for entries, settings, summaries, and measurement units
- decimal-safe water volume and daily-goal validation
- home snapshot calculations for today total, remaining goal, and progress
- history ordering and weekly summary aggregation
- shared persistence/repository logic
- unit conversion logic for `milliliters` and `fluid ounces`

Platform-specific code:

- Android UI, navigation, share sheet integration, and Android date/time pickers live in [`composeApp/src/androidMain`](/AndroidStudioProjects/IdderaTask/composeApp/src/androidMain)
- iOS UI and interaction flows live in [`iosApp/iosApp`](/IdderaTask/iosApp/iosApp)

This split keeps core business rules and persistence consistent across both platforms while allowing native UI on each platform.

## What areas of the app I focused on

- Full required flow coverage on Android and iOS
- Shared business logic so totals, summaries, validation, and conversions behave the same on both platforms
- Offline-first local persistence
- Clear screen/component separation for maintainability
- Decimal-accurate unit conversion with `1 fl oz = 29.5735 mL` and `2` decimal place display formatting

## Why I focused there

The brief emphasizes maintainability, product thinking, and correctness over novelty. The main problems I tried to solve were:

- keeping calculations trustworthy across both platforms
- avoiding duplicated business rules in Android and iOS UI layers
- making unit switching update persisted values consistently instead of only changing labels
- keeping the codebase reviewable by splitting screens and reusable components into separate files

## Roughly how long I spent

Roughly `9-12 hours` including implementation, refactors, Android/iOS parity work, testing, and README updates.

## Features implemented

Required:

- home screen with today total and progress toward daily goal
- log intake flow with editable date/time
- history screen with previous entries
- detail view for a selected entry
- delete entry flow
- settings for daily goal and preferred unit
- validation and empty states
- fully offline storage

Additional:

- edit existing entry
- weekly summary metrics and chart
- CSV export/share from Android
- larger text accessibility setting
- iOS test target and XCTest coverage
- screen/component folder refactor on Android and iOS

## Unit conversion behavior

- Supported units: `Milliliters` and `Fluid ounces`
- Exact conversion rule used in code: `1 fl oz = 29.5735 mL`
- Values are stored and processed as decimal values
- Display values are formatted to `2` decimal places on Android and iOS
- When the user changes units in settings, saved entry values and daily goal values are converted to the newly selected unit

## Trade-offs / what I would do with more time

- Add migration coverage around SQLDelight schema changes and decimal persistence upgrades
- Add iOS UI tests for the detail-sheet and edit flows
- Add Android instrumentation tests for dialogs, navigation, and export intents
- Improve the iOS and Android charting polish and accessibility narration
- Add a stronger repository test suite with fake drivers instead of focusing mostly on domain/unit tests

## Weakest part of the project

The weakest part is still the platform-level test depth. The shared logic is covered reasonably well, but UI/integration coverage on both platforms is lighter than I would want in production.

## Tests: what is covered

Shared tests in [`shared/src/commonTest`](/Users/oluwafemi/AndroidStudioProjects/IdderaTask/shared/src/commonTest):

- exact unit conversion behavior
- decimal validation rules
- today-total and progress calculations
- weekly summary generation
- average daily intake and best-day selection

Android unit tests in [`composeApp/src/androidUnitTest`](/Users/oluwafemi/AndroidStudioProjects/IdderaTask/composeApp/src/androidUnitTest):

- formatting helpers for `2` decimal display
- Android-side conversion expectations such as `1 fl oz -> 29.57 mL`

iOS unit tests in [`iosApp/iosAppTests`](/IdderaTask/iosApp/iosAppTests):

- formatting helpers for `2` decimal display
- conversion expectations for `milliliters` and `fluid ounces`

Intentionally not covered yet:

- Android instrumentation/UI tests
- iOS UI tests
- persistence corruption/recovery scenarios

## Dependencies & attribution

Dependencies used:

- Jetpack Compose / Compose Multiplatform
- AndroidX Lifecycle
- AndroidX Navigation Compose
- Koin
- SQLDelight
- `kotlinx-datetime`
- `kotlinx-serialization-json`
- `kotlinx-coroutines`
- SwiftUI
- XCTest

Attribution:

- No third-party source files were copied into the repo.
- The implementation uses standard platform APIs and the libraries listed above.

## Anything else to know

- The app is fully offline. There are no backend calls, authentication flows, or sync dependencies.
- Android and iOS now share the same core business rules through the KMP shared module.
- The iOS project now includes an `iosAppTests` target in Xcode.
