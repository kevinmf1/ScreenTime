# Contributing

Open an issue for a reproducible bug or a feature proposal. Include the app version, Android version, and the steps to reproduce it. Use sample data in screenshots and logs. Keep account details, device identifiers, and usage exports out of public reports.

## Development

Open the repository in Android Studio with Android SDK Platform 37 installed. The Gradle wrapper uses JDK 25 for its daemon. Use the debug build on an emulator or test phone for development.

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

## Test coverage

The JVM suite covers overnight schedules, daylight-saving transitions, focus blocks, commitment rules, usage aggregation, CSV archives, and usage goals.

The current instrumented test checks the application package name. Before changing lock behavior, check the following on a test device with a short session.

1. Grant Device Admin, start a one-minute lock, and check the countdown and unlock at expiry.
2. Check a scheduled lock and a daily limit with and without the optional alarm and usage permissions.
3. Cancel the quick-lock confirmation from the widget and tile, then verify no lock starts.
4. Reopen the app and check that the selected theme and language persist.

Run the instrumented suite with `./gradlew :app:connectedDebugAndroidTest` when your test device or emulator is connected. Pair behavior changes with the smallest test that catches the regression.
