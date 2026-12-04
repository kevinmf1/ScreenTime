<img src="docs/assets/auto-lock-device-logo.png" alt="Auto Lock Device logo" width="76" />

# Auto Lock Device

An Android app for taking planned breaks from your phone. Lock the screen for a set time, schedule recurring breaks, or set a daily screen-time limit. Available in English and Indonesian.

[Download the APK](https://github.com/kevinmf1/ScreenTime/releases/latest) · [Privacy policy](docs/PRIVACY_POLICY.md) · [Changelog](CHANGELOG.md)

<p>
  <img src="docs/media/home.png" alt="Home screen with duration controls and focus mode" width="235" />
  <img src="docs/media/schedule.png" alt="Weekly lock schedule and daily screen-time limit" width="235" />
  <img src="docs/media/statistics.png" alt="Screen-time statistics and daily goal in dark mode" width="235" />
</p>

The screenshots and [screen recording (MP4)](https://github.com/kevinmf1/ScreenTime/releases/download/v1.0.0/AutoLockDevice-demo.mp4) use sample data.

<details>
<summary>Watch the short walkthrough</summary>

![Choosing a lock duration, opening the schedule editor, switching statistics periods, and changing themes](docs/media/demo.gif)

</details>

## What you can do

- **Lock now** for 1 minute to 8 hours, with a countdown on the lock screen.
- **Schedule breaks** by day and time, including schedules that run overnight.
- **Set a daily limit** and review per-app usage by week, month, or year.
- **Start a focus session** with timed breaks, or open a quick lock from a widget or Quick Settings tile.
- **Pick a theme** with light, dark, and follow-system options. Export or import your usage archive as CSV.

Making an active schedule or daily limit less restrictive takes effect after 24 hours.

## Install

1. Download the signed APK from [GitHub Releases](https://github.com/kevinmf1/ScreenTime/releases/latest) on Android 7.0 or newer.
2. Open the APK and follow Android's installation prompt.
3. Open Auto Lock Device from the launcher, tap **Settings** in the bottom navigation, then scroll down to **Permissions**. Enable Device Admin and Notifications for screen locking and the countdown. Grant Usage Access if you want statistics or daily limits.

The in-app checklist also links to Unrestricted battery, Exact alarms (Android 12 and later), and Full-screen notifications (Android 14 and later). Brand-specific setup steps appear below the checklist on supported phones.

**Auto Lock Device (Debug)** can be installed alongside **Auto Lock Device**. Older debug builds that used the release application ID must be removed before installing the GitHub APK. Export any usage data you want to keep and turn off Device Admin before uninstalling an older debug build.

## Build and test

Use Android Studio with Android SDK Platform 37. The Gradle wrapper is configured to use JDK 25 for its daemon.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

The debug task writes `app/build/outputs/apk/debug/app-debug.apk`. With release signing configured, `./gradlew :app:assembleRelease` writes `app/build/outputs/apk/release/app-release.apk`.

Open `App.kt` in Android Studio and select **Mode coba** in the Compose Preview pane to try the interface with sample data. Its Settings screen simulates Device Admin and Usage Access. Open the installed app from the launcher to see and change the device's actual permissions.

See [Contributing](CONTRIBUTING.md) for test coverage and device checks, and [Releasing](docs/RELEASING.md) for signing and publishing.

## Privacy and license

Auto Lock Device processes screen-time data on the phone. CSV exports and Android Auto Backup are described in the [privacy policy](docs/PRIVACY_POLICY.md).

Auto Lock Device is [source-available under Apache License 2.0 with Commons Clause 1.0](LICENSE). You can use it internally, modify the code, and share it for free under those terms. The Commons Clause restricts selling products or services whose value derives entirely or substantially from the app.

Third-party components retain their own licenses. Copies distributed under MIT before the license update retain those terms.
