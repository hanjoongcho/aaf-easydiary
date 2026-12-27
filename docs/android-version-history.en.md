# Android Version History and Easy Diary Compatibility

**English** · [한국어](android-version-history.ko.md)

This document is the source of truth (SSOT) for two things: the public Android platform version (API level) history, and how Easy Diary behaves on each Android version. The API levels the app branches on and the code locations are verified from the `origin/develop` source.

- **Baseline:** `origin/develop` at [`5799ef29645f52ceac7338b1b4590644f3baeb88`](https://github.com/hanjoongcho/aaf-easydiary/commit/5799ef29645f52ceac7338b1b4590644f3baeb88) (2026-12-25, merge of PR #551 `fix/deprecated-window-bar-color-apis`).
- **How it was checked:** `minSdk`, `targetSdk`, `Build.VERSION.SDK_INT`, `Build.VERSION_CODES`, `@RequiresApi`, resource qualifiers (`-v26`, `-v29`, `-v31`) and manifest permissions were scanned in `app/build.gradle.kts`, `app/src/{main,gms,foss}/AndroidManifest.xml`, `app/src/**/*.kt` and `app/src/main/res`; SDK level changes come from the git history of `app/build.gradle(.kts)`. Private metrics that are not in the public repository (user counts, analytics) are not covered.
- **Related documents:** [Build guide](build-guide.en.md), [FAQ](faq/faq_en.md), [Architecture overview](architecture.en.md).

## Contents

- [1. Easy Diary SDK Summary](#1-easy-diary-sdk-summary)
  - [1.1 Current SDK Values](#11-current-sdk-values)
  - [1.2 SDK Level Change History](#12-sdk-level-change-history)
  - [1.3 Why the Support Floor Moved Up](#13-why-the-support-floor-moved-up)
- [2. Android Version History](#2-android-version-history)
- [3. Easy Diary by API Level](#3-easy-diary-by-api-level)
  - [3.1 API 26\~28 (Android 8.0\~9)](#31-api-2628-android-809)
  - [3.2 API 29 (Android 10)](#32-api-29-android-10)
  - [3.3 API 30 (Android 11)](#33-api-30-android-11)
  - [3.4 API 31 (Android 12)](#34-api-31-android-12)
  - [3.5 API 32 (Android 12L)](#35-api-32-android-12l)
  - [3.6 API 33 (Android 13)](#36-api-33-android-13)
  - [3.7 API 34 (Android 14)](#37-api-34-android-14)
  - [3.8 API 35 (Android 15)](#38-api-35-android-15)
  - [3.9 API 36 (Android 16)](#39-api-36-android-16)
  - [3.10 API 37 (Android 17)](#310-api-37-android-17)
- [4. Quick Reference](#4-quick-reference)

## 1. Easy Diary SDK Summary

### 1.1 Current SDK Values

- **`minSdk`:** **26** (Android 8.0 Oreo) — `app/build.gradle.kts` `defaultConfig`
- **`compileSdk`:** **37** (Android 17) — `app/build.gradle.kts` `appCompileSdk = 37`
- **`targetSdk`:** **37** (Android 17) — `app/build.gradle.kts` `defaultConfig` (`targetSdk = appCompileSdk`)
- **AGP / Kotlin / JDK:** 9.4.1 / 2.4.21 / 21 — `gradle/libs.versions.toml`, `app/build.gradle.kts`
- **Supported range:** **Android 8.0 (API 26) ~ Android 17 (API 37)** — the values above

- **Install:** devices below API 26 cannot install the app. Google Play, F-Droid and the GitHub Releases APK all follow the same `minSdk`. The app runs on API 26~37 devices, and on API 37 devices the `targetSdk 37` behavior changes apply as-is. When an Android newer than API 37 arrives, the platform runs the app in `targetSdk 37` compatibility mode on that device.
- **Why 8.0:** many of the APIs the app wants to use have API 26 as their minimum recommended version or higher (confirmed by the developer). The commit that raised `minSdk` from 23 to 26 (`a7d4d45b4`, 2026-07-25, `versionName` 1.4.347 at the time) does not state a reason in its message. The value first shipped in release v1.4.351; what the code shows as a result is summarized in [1.3](#13-why-the-support-floor-moved-up).
- The rest of the build requirements are in the [Build guide](build-guide.en.md).

### 1.2 SDK Level Change History

Values verified from the git history of `app/build.gradle(.kts)`. The app version in each item is the `versionName` (or `publishVersion`) at that commit — a development name that can differ from the release tag (for example, the `1.4.347` commit that raised minSdk to 26 first shipped in release v1.4.351).

- **2017-03-21** — `70f9b2d87` · 0.10.0 · minSdk 15 · compileSdk 25 · targetSdk 25 — values when the repository was split out
- **2017-12-18** — `417fd448c`, `325190405` · 1.3.12 · minSdk 16 · compileSdk 26 · targetSdk 25 — minSdk 16, compileSdk 26
- **2018-01-09** — `7e2d31196` · 1.4.6 · minSdk 16 · compileSdk 27 · targetSdk 25 — compileSdk 27
- **2018-01-13** — `7aae62eee` · 1.4.7 · minSdk 16 · compileSdk 27 · targetSdk 26 — targetSdk 26
- **2018-08-27** — `5c0bbca90` · 1.4.42-beta · minSdk 16 · compileSdk 27 · targetSdk 27 — `TARGET_SDK_VERSION = 27` in `gradle.properties`
- **2018-09-01** — `f9a0cafb7` · 1.4.42-beta · minSdk 16 · compileSdk 28 · targetSdk 28 — `targetSdkVersion` unified to `versions.compileSdk`
- **2019-07-21** — `82ee3e376` · 1.4.88 · minSdk 16 · compileSdk 29 · targetSdk 29 — compileSdk 29 (Android 10)
- **2019-10-03** — `2822c8b09` · 1.4.100-beta · minSdk 16 · compileSdk 28 · targetSdk 28 — temporarily lowered 29 → 28 for Android 10 scoped storage
- **2019-12-25** — `6034e77f5` · 1.4.111 · minSdk 16 · compileSdk 29 · targetSdk 29 — back to 29 with `requestLegacyExternalStorage="true"`
- **2020-06-17** — `4195a9314` · 1.4.134 · minSdk 17 · compileSdk 29 · targetSdk 29 — minSdk 17
- **2020-07-11** — `05e1fc0aa` · 1.4.139 · minSdk 19 · compileSdk 29 · targetSdk 29 — minSdk 19
- **2020-11-12** — `a314965c4` · 1.4.154 · minSdk 19 · compileSdk 30 · targetSdk 30 — compileSdk 30
- **2021-12-28** — `f299a0eb6` · 1.4.172.19 · minSdk 19 · compileSdk 31 · targetSdk 31 — compileSdk 31
- **2022-09-23** — `3c7633d5f` · 1.4.281 · minSdk 19 · compileSdk 33 · targetSdk 33 — compileSdk 33 (32 skipped)
- **2024-04-13** — `39e2028c4` · 1.4.307 · minSdk 21 · compileSdk 34 · targetSdk 34 — minSdk 21, compileSdk 34
- **2024-12-22** — `bb66ac737` · 1.4.318 · minSdk 21 · compileSdk 35 · targetSdk 35 — compileSdk 35
- **2025-09-21** — `5224d4f05` · 1.4.335 · minSdk 21 · compileSdk 36 · targetSdk 36 — compileSdk 36
- **2026-01-21** — `7406f86bc` · 1.4.341 · minSdk 23 · compileSdk 36 · targetSdk 36 — `build.gradle` → `build.gradle.kts`, minSdk 23
- **2026-07-25** — `a7d4d45b4` · 1.4.347 · minSdk **26** · compileSdk 36 · targetSdk 36 — current minSdk 26 (first release v1.4.351)
- **2026-10-03** — `1d51447ed` · 1.4.353 · minSdk 26 · compileSdk **37** · targetSdk **37** — current compileSdk·targetSdk 37 (first release v1.4.353)

### 1.3 Why the Support Floor Moved Up

The current build installs only on **Android 8.0 (API 26) and later**. The support floor has moved as follows.

- **2017-03-21** — `70f9b2d87` · 0.10.0 · minSdk 15 · dropped: — (API 15+ supported)
- **2017-12-18** — `417fd448c` · 1.3.12 · minSdk 16 · dropped: Android 4.0.3 (API 15)
- **2020-06-17** — `4195a9314` · 1.4.134 · minSdk 17 · dropped: Android 4.1 (API 16)
- **2020-07-11** — `05e1fc0aa` · 1.4.139 · minSdk 19 · dropped: Android 4.2\~4.3 (API 17\~18)
- **2024-04-13** — `39e2028c4` · 1.4.307 · minSdk 21 · dropped: Android 4.4\~4.4W (API 19\~20)
- **2026-01-21** — `7406f86bc` · 1.4.341 · minSdk 23 · dropped: Android 5.0\~5.1 (API 21\~22)
- **2026-07-25** — `a7d4d45b4` · 1.4.347 · minSdk **26** · dropped: Android 6.0\~7.1 (API 23\~25)

The app version in each item is the commit's `versionName`. minSdk 26 first shipped in release **v1.4.351** (2026-09-30); the release before it still supported minSdk 23.

According to the developer, `minSdk` was raised to 26 because many of the APIs the app wants to use have API 26 as their minimum recommended version or higher (the commit `a7d4d45b4` message states no reason). What `minSdk 26` means in the code follows: the branches that were actually removed and the APIs used without a guard.

- **API 26 features used without a guard:** there is no fallback path for notification channels (`NotificationChannel`, `createNotificationChannel`), adaptive launcher icons (`mipmap-anydpi-v26`), `java.time` (`LocalDate`, `YearMonth`, `ZoneId`) or `java.nio.file` (the `@RequiresApi(Build.VERSION_CODES.O)` on `ZipHelperWithVisitor`).
- **Branches left:** `Build.VERSION_CODES.O` is only the one `@RequiresApi` on `ZipHelperWithVisitor`. The 12 `LOLLIPOP`/`M`/`N` branches for API 26 and below were removed in commit `6f52aee60` (`chore: drop the Build.VERSION guards minSdk 26 makes dead`, 2026-12-09, included in v1.4.359).
- **Remaining `Build.VERSION_CODES` count in the source:** `O` 1, `Q` 6, `R` 4, `S` 2, `TIRAMISU` 8, `UPSIDE_DOWN_CAKE` 3, `VANILLA_ICE_CREAM` 3. No `BAKLAVA` (API 36) or API 37 constant is used.

## 2. Android Version History

Public Android releases from Android 1.0 to Android 17 (API 37). Release dates, API levels and codenames were cross-checked against these secondary sources.

- [Android version history (Wikipedia)](https://en.wikipedia.org/wiki/Android_version_history) — version, API level, release date and internal codename table
- [Android Developers Blog — Android 17 is here (2026-06)](https://android-developers.googleblog.com/2026/06/Android-17.html), [Android 16 is here (2025-06)](https://android-developers.googleblog.com/2025/06/android-16-is-here.html), [Android 15 is released to AOSP (2024-09)](https://android-developers.googleblog.com/2024/09/android-15-is-released-to-aosp.html)
- [AOSP — Codenames, tags, and build numbers](https://source.android.google.cn/docs/setup/reference/build-numbers) — Android 16 QPR2 (API 36.1) and Android 17 QPR2 (API 37.2) minor SDK levels

From Android 10 on, Google uses only the number publicly, without a marketing dessert codename. The codename column is the dessert name used internally.

| Version | Codename (internal) | API | Released | Key platform changes | Easy Diary |
| --- | --- | --- | --- | --- | --- |
| Android 1.0 | — (none) | 1 | 2008-09 | first commercial release (HTC Dream). Android Market, camera, status bar notifications, core Google apps | Not supported |
| Android 1.1 | Petit Four (internal) | 2 | 2009-02 | bug fixes, Maps business details, in-call screen improvements | Not supported |
| Android 1.5 | Cupcake | 3 | 2009-04 | on-screen keyboard, widgets, video recording and playback, copy and paste | Not supported |
| Android 1.6 | Donut | 4 | 2009-09 | WVGA resolution, CDMA/EVDO, text-to-speech | Not supported |
| Android 2.0 | Eclair | 5 | 2009-10 | multi-account sync, HTML5 browser, live wallpapers | Not supported |
| Android 2.0.1 | Eclair | 6 | 2009-12 | bug fixes | Not supported |
| Android 2.1 | Eclair | 7 | 2010-01 | live wallpapers, camera and Maps improvements | Not supported |
| Android 2.2 | Froyo | 8 | 2010-05 | JIT compiler, tethering, Adobe Flash support | Not supported |
| Android 2.3 | Gingerbread | 9 | 2010-12 | NFC, SIP/VoIP, gyroscope and barometer sensors | Not supported |
| Android 2.3.3 | Gingerbread | 10 | 2011-02 | minor API additions and bug fixes | Not supported |
| Android 3.0 | Honeycomb | 11 | 2011-02 | tablet UI, Action Bar, Fragment API | Not supported |
| Android 3.1 | Honeycomb | 12 | 2011-05 | USB host, gamepad and joystick support | Not supported |
| Android 3.2 | Honeycomb | 13 | 2011-07 | tablet app zoom and compatibility mode | Not supported |
| Android 4.0 | Ice Cream Sandwich | 14 | 2011-10 | unified phone and tablet UI, Roboto, Face Unlock | Not supported |
| Android 4.0.3 | Ice Cream Sandwich | 15 | 2011-12 | minor API additions and bug fixes | Not supported |
| Android 4.1 | Jelly Bean | 16 | 2012-07 | Project Butter, Google Now, expandable notifications | Not supported |
| Android 4.2 | Jelly Bean | 17 | 2012-11 | multi-user, lock-screen widgets, wireless display | Not supported |
| Android 4.3 | Jelly Bean | 18 | 2013-07 | restricted profiles, Bluetooth LE, OpenGL ES 3.0 | Not supported |
| Android 4.4 | KitKat | 19 | 2013-10 | ART runtime, immersive mode, NFC HCE, printing | Not supported |
| Android 4.4W | KitKat (wearable) | 20 | 2014-06 | Android Wear (wearable only) | Not supported (wearable only) |
| Android 5.0 | Lollipop | 21 | 2014-11 | Material Design, ART as default, 64-bit support | Not supported |
| Android 5.1 | Lollipop | 22 | 2015-03 | multi-SIM, HD voice | Not supported |
| Android 6.0 | Marshmallow | 23 | 2015-09 | runtime permissions, Doze, fingerprint API | Not supported |
| Android 7.0 | Nougat | 24 | 2016-08 | multi-window, direct reply, Java 8 language support, Vulkan | Not supported |
| Android 7.1 | Nougat | 25 | 2016-10 | app shortcuts, Daydream, circular icons | Not supported |
| Android 8.0 | Oreo (Oatmeal Cookie) | 26 | 2017-08 | notification channels, background execution limits, adaptive icons, PIP | **Supported** (current minSdk) |
| Android 8.1 | Oreo (Oatmeal Cookie) | 27 | 2017-12 | neural networks API, shared memory | **Supported** |
| Android 9 | Pie (Pistachio Ice Cream) | 28 | 2018-08 | gesture navigation, Adaptive Battery, Wi-Fi RTT | **Supported** |
| Android 10 | Quince Tart | 29 | 2019-09 | system dark theme, scoped storage (opt-in), gesture navigation | **Supported** |
| Android 11 | Red Velvet Cake | 30 | 2020-09 | chat bubbles, one-time permissions, scoped storage enforced | **Supported** |
| Android 12 | Snow Cone | 31 | 2021-10 | SplashScreen API, approximate location, exact alarm permission | **Supported** |
| Android 12L | Snow Cone v2 | 32 | 2022-03 | tablet, foldable and large-screen multi-window improvements | **Supported** |
| Android 13 | Tiramisu | 33 | 2022-08 | notification permission, system photo picker, themed icons, granular media permissions | **Supported** |
| Android 14 | Upside Down Cake | 34 | 2023-10 | foreground service types, partial photo access, exact alarm denied by default | **Supported** |
| Android 15 | Vanilla Ice Cream | 35 | 2024-09 (AOSP) / 2024-10 (Pixel) | edge-to-edge enforced, 16 KB page size support, status and navigation bar color APIs deprecated | **Supported** |
| Android 16 | Baklava | 36 | 2025-06 | edge-to-edge opt-out removed, predictive back by default, large-screen orientation and resize limits ignored | **Supported** |
| Android 16 QPR2 | Baklava | 36.1 | 2025-12 | minor SDK release | **Supported** |
| Android 17 | Cinnamon Bun | 37 | 2026-06 | large-screen orientation and resize opt-out removed, contacts picker, per-app password protection | **Supported · target** (targetSdk) |
| Android 17 QPR2 | Cinnamon Bun | 37.2 | 2026-11 | minor SDK release | **Supported · target** (targetSdk) |

> **Reading the support column:** `Not supported` is against the current build (`minSdk 26`, from v1.4.351). Older builds supported lower versions — the dates the floor moved are in the list in [1.3](#13-why-the-support-floor-moved-up). `Supported · target` means the app's `targetSdk` (37) is that API level, so Android 17's behavior changes apply by default.

## 3. Easy Diary by API Level

API-level branches and handling verified in the `origin/develop` source (baseline commit `5799ef296`). Code paths in each item are relative to the repository root.

### 3.1 API 26\~28 (Android 8.0\~9)

The current minimum support generation. With `minSdk 26`, no version branch for API 26 and below remains.

- **Notification channels** — `NotificationChannel` and `createNotificationChannel` are called without a version check: `getAlarmNotification()` and `openOverDueNotification()` in `app/src/main/java/me/blog/korn123/easydiary/extensions/Context.kt`, `app/src/main/java/me/blog/korn123/easydiary/helper/ZipHelper.kt`, `app/src/main/java/me/blog/korn123/easydiary/presentation/dev/BaseDevActivity.kt` (Note: notification channels arrived in API 26, so minSdk 26 needs no branch)
- **Adaptive launcher icons** — `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml` (default, round, dark, green, brown, debug). `<monochrome>` is for Android 13 (API 33) themed icons (Note: API 26+ adaptive icons)
- **`java.time`** — `LocalDate`, `YearMonth`, `ZoneId` used without desugaring in `app/src/main/java/me/blog/korn123/easydiary/presentation/calendar/CalendarViewModel.kt`, `presentation/streak/WritingStreakViewModel.kt`, `domain/model/WritingTimeStatistics.kt` and others (Note: native in API 26+)
- **`java.nio.file`** — `app/src/main/java/me/blog/korn123/easydiary/helper/ZipHelperWithVisitor.kt` — class annotated `@RequiresApi(Build.VERSION_CODES.O)` (Note: API 26+)
- **Biometric permission** — `USE_BIOMETRIC` (API 28+) declared. `app/src/main/java/me/blog/korn123/easydiary/presentation/fingerprintlock/FingerprintLockActivity.kt` uses `androidx.biometric`'s `BiometricPrompt` and `BiometricManager.Authenticators.BIOMETRIC_STRONG`. The old `USE_FINGERPRINT` was removed in commit `e9225fbca` (2026-04-26, included in v1.4.351) (Note: the dev-console demo in `utils/BiometricUtils.kt` runs only on API 29+ (`isBiometricManagerEnabled`))
- **Branches below API 26 left** — None. `Build.VERSION_CODES.O` is only the one `@RequiresApi` on `ZipHelperWithVisitor`, and the 12 `LOLLIPOP`/`M`/`N` branches were removed in commit `6f52aee60` (2026-12-09, included in v1.4.359) (Note: remaining `Build.VERSION_CODES` are O 1, Q 6, R 4, S 2, TIRAMISU 8, UPSIDE_DOWN_CAKE 3, VANILLA_ICE_CREAM 3)

### 3.2 API 29 (Android 10)

- **Editor cursor color** — `app/src/main/java/me/blog/korn123/easydiary/extensions/EditText.kt` `applyTextCursorColor()`: below API 29 it returns and leaves it to the layout's `android:textCursorDrawable="@null"`. On API 29+ it sets `textCursorDrawable` directly or recolors the existing `GradientDrawable` (Note: `setTextCursorDrawable` became public in API 29)
- **Color filter** — `extensions/Context.kt` `changeDrawableIconColor()`, `changeBitmapColor()`: `BlendModeColorFilter` on API 29+, `PorterDuff.Mode.SRC_IN` below
- **Widget card** — `app/src/main/res/layout-v29/widget_diary_main.xml` and `app/src/main/res/drawable-v29/bg_card_widget.xml` (rounded card). Below API 29, `performUpdate()` in `app/src/main/java/me/blog/korn123/easydiary/widgets/DiaryMainWidget.kt` sets the `widgetRoot` background color directly
- **Biometric demo** — `app/src/main/java/me/blog/korn123/easydiary/utils/BiometricUtils.kt` `isBiometricManagerEnabled()` = API 29+ (Note: dev-console demo)
- **Scoped storage history** — For Android 10 scoped storage, commit `2822c8b09` (2019-10-03, v1.4.100-beta) temporarily lowered compileSdk·targetSdk 29 → 28, and commit `6034e77f5` (2019-12-25, v1.4.111) returned to 29 with `requestLegacyExternalStorage="true"`. Commit `034894c8c` (2020-04-06, v1.4.127-beta) removed that option (Note: no `requestLegacyExternalStorage` in the manifest or code now. Only the app-private folder, SAF and the photo picker are used ([FAQ](faq/faq_en.md), "Why does it not ask for storage permission?"))

### 3.3 API 30 (Android 11)

- **IME insets** — Compose `Modifier.imePadding()` is added only on `Build.VERSION_CODES.R` and above: `app/src/main/java/me/blog/korn123/easydiary/presentation/main/components/MainBottomSheet.kt` (`applyImePadding`), `presentation/components/BottomToolBarContainer.kt`, `presentation/main/components/CollapsedBottomSheetButton.kt` (Note: below API 30 the window itself resizes above the keyboard (`android:windowSoftInputMode="adjustResize"`, manifest comment), so adding the IME inset pushes the sheet away)
- **File picking (SAF)** — The external backup folder uses `Intent.ACTION_OPEN_DOCUMENT_TREE` (`app/src/main/java/me/blog/korn123/easydiary/fragments/SettingsScheduleFragment.kt`, `utils/ExternalBackupFolder.kt`); local backup file picking uses `ACTION_CREATE_DOCUMENT`/`ACTION_OPEN_DOCUMENT` (`fragments/SettingsLocalBackupFragment.kt`, `utils/EasyDiaryUtils.kt`) (Note: scoped storage is enforced for apps targeting 30+ from API 30)
- **Remaining R branches** — Only the three IME inset checks above and the unused `isRedVelvetCakePlus()` helper (`extensions/Context.kt`)

### 3.4 API 31 (Android 12)

- **Splash screen** — API 31+ native splash: `windowSplashScreenBackground` and `windowSplashScreenAnimatedIcon` in `app/src/main/res/values-v31/styles.xml` (per launcher preset `SplashScreenTheme.EasyDiary`, `.Dark`, `.Green`, `.Brown`, issue #441). Landscape disables the splash through `app/src/main/res/values-land-v31/styles.xml`. Below API 31, `androidx.core.splashscreen`: `SplashScreenTheme.Base` (parent `Theme.SplashScreen`) in `app/src/main/res/values/styles.xml` plus `installSplashScreen()` in `onCreate()` of `app/src/main/java/me/blog/korn123/easydiary/activities/DiaryMainActivity.kt` (Note: `AppTheme.NoActionBar` overrides `android:windowSplashScreenAnimatedIcon` as transparent in v31)
- **Exact alarms** — `SCHEDULE_EXACT_ALARM` declared. `extensions/Context.kt` `canScheduleExactAlarms()` returns `true` below API 31 and calls `AlarmManager.canScheduleExactAlarms()` on API 31+. Registration goes `scheduleNextAlarm()` → `setupAlarmClock()` → `AlarmManagerCompat.setAlarmClock()`. `openExactAlarmPermissionSettings()` in `fragments/SettingsScheduleFragment.kt` opens `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` (with the package URI) on API 31+, and `app/src/main/java/me/blog/korn123/easydiary/receivers/ExactAlarmPermissionReceiver.kt` receives `android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` and re-registers enabled alarms. When the permission is missing, a warning dialog·card and `Context.openExactAlarmPermissionRequiredNotification()` appear (Note: `USE_EXACT_ALARM` is not declared. The revocation and re-registration flow is `Context.rescheduleEnabledAlarmsNow()`)
- **Approximate location** — `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` are declared and requested together (`activities/BaseDiaryEditingActivity.kt`, `Context.hasGPSPermissions()`). Address lookup is `Context.getFromLocation()` (Note: from API 31 the user can choose approximate location)
- **Backup rules** — Manifest `android:dataExtractionRules="@xml/data_extraction_rules"` + `android:fullBackupContent="false"`. `cloud-backup` and `device-transfer` in `app/src/main/res/xml/data_extraction_rules.xml` exclude `aaf_lock_prefs.xml` (PIN and fingerprint lock are not restored) (Note: `dataExtractionRules` added in commit `e9225fbca` (2026-04-26, included in v1.4.351))
- **High sampling rate sensors** — `HIGH_SAMPLING_RATE_SENSORS` declared — `app/src/main/java/me/blog/korn123/easydiary/helper/ShakeDetector.kt` detects shakes with `SensorManager.SENSOR_DELAY_FASTEST` (Note: added in commit `8faeb322c` (2024-04-16))
- **PendingIntent and exported** — `pendingIntentFlag()` and `pendingIntentFlagMutable()` always include `FLAG_IMMUTABLE` (`extensions/Context.kt`). Components with intent filters declare `android:exported` explicitly in the manifest (Note: requirement for targeting 31+)

### 3.5 API 32 (Android 12L)

There is no separate branch. The source has no `SDK_INT == 32` check; Android 12L follows the API 31+ path.

### 3.6 API 33 (Android 13)

- **Notification permission** — `POST_NOTIFICATIONS` declared. `Context.canPostNotifications()` returns `true` below API 33 and checks the permission from API 33. `confirmPrePermissions()` in `activities/DiaryMainActivity.kt` asks once on the first API 33+ launch (`PREF_POST_NOTIFICATIONS_REQUESTED`, `helper/Config.kt`·`helper/Constants.kt`); `runWithNotificationPermission()` in `extensions/Fragment.kt` checks before backup and recovery; `Context.openOverDueNotification()` checks the permission too; `Context.openAppNotificationSettings()` opens the app's notification settings screen (Note: since commit `49330f74b` (2026-12-18, included in v1.4.361) it is requested once at launch regardless of schedule settings)
- **Photo picker** — `callImagePicker()` in `activities/BaseDiaryEditingActivity.kt`: below API 33 `pickSingleMedia` (one image, `PickVisualMedia`), API 33+ `pickMultipleMedia` (`PickMultipleVisualMedia(10)`, up to 10 images). `presentation/symbol/CustomSymbolEditorActivity.kt` also uses `PickVisualMedia` (Note: `READ_MEDIA_IMAGES` was declared only from v1.4.288 (`f921a9538`, 2023-02-03) to v1.4.351 (`e9225fbca`, commit 2026-04-26) and is gone now)
- **Async Geocoder** — `Context.getFromLocation()`: API 33+ uses the `Geocoder.getFromLocation` listener overload (`@RequiresApi(TIRAMISU)` `getFromLocationAsync`); below it checks `Geocoder.isPresent()` and makes the blocking call on `Dispatchers.IO` with a 5-second timeout
- **Serializable bundle** — `checkBundle()` in `activities/DiaryMainActivity.kt`: API 33+ uses the typed `getSerializable(key, DiaryMode::class.java)`; below, the deprecated cast
- **TaskDescription** — `updateActionbarColor()` in `activities/BaseSimpleActivity.kt`: API 33+ uses `ActivityManager.TaskDescription.Builder`; below, the old constructor
- **Themed icons** — `<monochrome>` in `app/src/main/res/mipmap-anydpi-v26/*.xml` (Note: Android 13 themed icons)

### 3.7 API 34 (Android 14)

- **Activity transition animations** — `startActivityWithAnimation()` in `app/src/main/java/me/blog/korn123/easydiary/helper/TransitionHelper.kt` passes `ActivityOptions.makeCustomAnimation(...).toBundle()` to `startActivity` on API 34+, and `finishWithAnimation()` uses `overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, ...)`; below, the deprecated `overridePendingTransition`. `openPhotoDetailView()` in `activities/BaseDiaryEditingActivity.kt` also launches the photo viewer with `ActivityOptionsCompat.makeCustomAnimation` on API 34+ (Note: replaced in commit `443ff99c1` (2026-12-09, included in v1.4.359))
- **Foreground service type** — Manifest declares `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_DATA_SYNC`. `android:foregroundServiceType="dataSync"` is set on `services.NotificationService` and WorkManager `SystemForegroundService` (`app/src/main/AndroidManifest.xml`), and on `BackupPhotoService`, `RecoverPhotoService`, `FullBackupService`, `CalendarSyncService` (`app/src/gms/AndroidManifest.xml`). `workers/FullBackupWorker.kt` and `workers/FullRecoveryWorker.kt` run with `ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC` (Note: `FOREGROUND_SERVICE_DATA_SYNC` added in v1.4.309 (`54d7a6d9f`, 2024-06-10))
- **Exact alarm denied by default** — From Android 14, a fresh install of an app targeting 33+ is denied `SCHEDULE_EXACT_ALARM` by default. `Context.canScheduleExactAlarms()`, `SettingsScheduleFragment`, `ExactAlarmPermissionReceiver` and `openExactAlarmPermissionRequiredNotification()` handle this state (Note: handling began in v1.4.306 (`87c4168f8`, 2024-02-25); missing and revoked permission handling refined in commit `2c8d6e70b` (2026-12-01, included in v1.4.358))
- **Predictive back** — There is no `onBackPressed()` override in the source; 11 files use `onBackPressedDispatcher.addCallback` (`presentation/base/EasyDiaryComposeBaseActivity.kt`, `presentation/fingerprintlock/FingerprintLockActivity.kt`, `presentation/pinlock/PinLockActivity.kt` and others). The manifest has no `android:enableOnBackInvokedCallback="false"` opt-out (Note: opt-in on API 34, on by default when targeting API 36+)
- **Partial photo access** — `READ_MEDIA_VISUAL_USER_SELECTED` is not used (the photo picker is used instead)

### 3.8 API 35 (Android 15)

- **Edge-to-edge enforced** — Because `targetSdk` is 35 or higher (currently 37), Android 15+ draws every screen edge-to-edge and ignores `window.statusBarColor` and `window.navigationBarColor` (Note: status and navigation bar color APIs are deprecated in API 35)
- **Bar color API guards (PR #551)** — `updateNavigationBarAppearance()` and `updateStatusBarColor()` in `app/src/main/java/me/blog/korn123/easydiary/extensions/Activity.kt` set `window.navigationBarColor`/`window.statusBarColor` only when `isBelowVanillaIceCream()` (API < 35). On API 35+, `updateStatusBarColor()` paints the `R.id.dummyStatusBar` view background, and icon brightness is set with `WindowCompat.getInsetsController(...).isAppearanceLightStatusBars` and `isAppearanceLightNavigationBars` (`applyFullScreenStatusBarTheme()`, `updateStatusBarAppearance()`, `updateNavigationBarAppearance()`). `onCreate()` in `presentation/base/EasyDiaryComposeBaseActivity.kt` also guards `window.statusBarColor` below API 35 (Note: PR #551 (`fix/deprecated-window-bar-color-apis`, commit `cf8d10017`) is merged on `develop`)
- **Inset helpers** — In `extensions/Activity.kt`: `applyHorizontalInsets()` (landscape), `applyBottomNavigationInsets(view)` (adds navigation bar insets without a version check, avoiding double accumulation through the `R.id.base_bottom_margin` tag), `applyBottomImeInsets(view)` (portrait), `hideSystemBarsVanillaIceCreamPlusIsLandScape()`, `hideSystemBars()` (Note: every API 35+ branch uses `isVanillaIceCreamPlus()`)
- **Per-screen API 35 branches** — 17 `isVanillaIceCreamPlus()` call sites: `activities/DiaryMainActivity.kt` (toolbar top inset, landscape list width), `activities/DashboardActivity.kt`, `activities/CustomizationActivity.kt`, `presentation/settings/QuickSettingsActivity.kt`, `presentation/settings/components/SettingsBottomSpacer.kt`, `presentation/calendar/CalendarContent.kt` (`navigationBottomPadding()`), `presentation/tree/components/TreeComponent.kt`, `presentation/dev/Demo1Activity.kt` and others (Note: below API 35 these branches assume the window is not edge-to-edge)
- **Edge-to-edge always on** — Screens calling `enableEdgeToEdge()` regardless of version: `presentation/main/DiaryMainActivity.kt` (inside `AppTheme`), `presentation/calendar/CalendarActivity.kt`, `presentation/dev/Demo1Activity.kt`, `presentation/dev/DevActivity.kt` (foss and gms) (Note: manifest comment: `adjustResize` is the API 29 bottom sheet keyboard fix; on API 35+ edge-to-edge ignores it and the IME inset handles the sheet (PR #481))
- **PR #552 (not merged)** — `feat/edge-to-edge-window-insets` (PR #552, `feat: adopt edge-to-edge on Android 15+ and handle window insets across activities (#547)`) is an **open PR** at the baseline; its seven commits starting at `d048e876c` are not on `origin/develop`. This document describes the `develop` state only (Note: update this section if the PR is merged)
- **16 KB page size** — The app has no `jniLibs` or native `.so` (none under `app/src`). AGP 9.4.1 aligns uncompressed native libraries to 16 KB (default since AGP 8.5.1), and the release build uses `ndk { debugSymbolLevel = "SYMBOL_TABLE" }` in `app/build.gradle.kts` (Note: Google Play requires 16 KB support from 2025-11-01 for apps targeting Android 15+ that use native code)
- **dataSync time limit** — `dataSync` foreground services are subject to Android 15's 6-hour limit when targeting 35+ (`BackupPhotoService`, `RecoverPhotoService`, `FullBackupService`, `CalendarSyncService`, WorkManager work) (Note: platform rule)

### 3.9 API 36 (Android 16)

- **API 36 branch** — The source has no `Build.VERSION_CODES.BAKLAVA` or `SDK_INT` 36 check. The highest constant used is `VANILLA_ICE_CREAM` (API 35) (Note: on Android 16 the app runs on the API 35 branches and the default Compose and AndroidX behavior)
- **Edge-to-edge opt-out removed** — No `windowOptOutEdgeToEdgeEnforcement` in the manifest or themes (Note: targeting 36+ disables the opt-out itself)
- **Predictive back by default** — No `onBackPressed()` override; 11 files use `onBackPressedDispatcher.addCallback`; no manifest opt-out (Note: targeting 36+, `onBackPressed()` is not called and predictive back animations are on by default)
- **Large-screen orientation and resize limits ignored** — The manifest declares no `screenOrientation` or `resizeableActivity` (Note: targeting 36+, orientation and resize limits are ignored on devices with `smallestWidth >= 600dp`)
- **16 KB page size** — See [3.8](#38-api-35-android-15) (Note: Play requirement (2025-11-01))
- **Android 16 QPR2** — minor SDK release API 36.1 (2025-12-02) (Note: no separate branch)

### 3.10 API 37 (Android 17)

- **Current targetSdk** — `appCompileSdk = 37` in `app/build.gradle.kts` (commit `1d51447ed`, 2026-10-03; first release v1.4.353). Both `compileSdk` and `targetSdk` are 37 (Note: API 37 = Android 17)
- **API 37 branch** — The source has no API 37 constant or `SDK_INT` 37 check (Note: Android 17 behavior changes are handled by the platform and AndroidX defaults)
- **Large-screen orientation and resize opt-out removed** — The manifest declares no `screenOrientation` or `resizeableActivity` (Note: targeting 37 removes the large-screen (`smallestWidth >= 600dp`) orientation and resize opt-out)
- **Android 17 QPR2** — minor SDK release API 37.2 (2026-11-10) (Note: no separate branch)

> **Note:** the `isQPlus()` and `isRedVelvetCakePlus()` helpers in `extensions/Context.kt` are defined but have no call sites.

## 4. Quick Reference

- **Notification channels, adaptive icons, `java.time`** (introduced in API 26) — no branch (minSdk 26), `mipmap-anydpi-v26`
- **Scoped storage** (introduced in API 29~30) — app-private folder + SAF + photo picker, no storage permission (since commit `9953d84bf`, 2026-12-02, included in v1.4.358)
- **IME insets** (introduced in API 30) — `MainBottomSheet`, `BottomToolBarContainer`, `CollapsedBottomSheetButton`
- **Splash screen, exact alarms, approximate location, backup rules, high sampling rate sensors** (introduced in API 31) — `values-v31/styles.xml`, `Context.canScheduleExactAlarms()`, `ACCESS_FINE_LOCATION`+`ACCESS_COARSE_LOCATION`, `data_extraction_rules.xml`, `HIGH_SAMPLING_RATE_SENSORS`
- **Notification permission, photo picker, async Geocoder** (introduced in API 33) — `DiaryMainActivity.confirmPrePermissions()`, `BaseDiaryEditingActivity.callImagePicker()`, `Context.getFromLocation()`
- **Transition animations, foreground service types, exact alarm denied by default** (introduced in API 34) — `TransitionHelper`, manifest `foregroundServiceType="dataSync"`, `ExactAlarmPermissionReceiver`
- **Edge-to-edge, bar color API deprecation, 16 KB pages** (introduced in API 35) — `Activity.kt` (PR #551), 17 `isVanillaIceCreamPlus()` branches — PR #552 not merged
- **Predictive back by default, edge-to-edge opt-out removed, large-screen limits ignored** (introduced in API 36) — uses `OnBackPressedDispatcher`, no manifest opt-out
- **Current compileSdk·targetSdk** (introduced in API 37) — `appCompileSdk = 37`
