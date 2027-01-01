# Device Test Cases and Automation Roadmap

**English** · [한국어](test-cases.ko.md)

This document is the source of truth (SSOT) for Easy Diary's device (phone, tablet and emulator) test cases and the phase 2 `androidTest` automation roadmap. It lists the core smoke cases to run in about ten minutes right before a release or an R8 rule change, and the full regression cases by feature area, under one identifier scheme. The test case IDs (`TC-SMOKE-01`, `TC-MAIN-01`, …) are cited as written in issues, pull requests and test reports.

- **Baseline:** [`42020b0ec`](https://github.com/hanjoongcho/aaf-easydiary/commit/42020b0ec98066339f5504f1a77deea4f93bbd16) on `origin/develop` (2027-01-01, the documentation sync commit after PR #616–#625 merged). The `androidTest` inventory and section 4.1 include PR #569 (`test/device-core-smoke-android-test`, `8e1473b14`) and the font size sp migration tests of PR #588 (`ceae2aa6a`).
- **Read together with:** [Build Guide](build-guide.en.md), [Architecture and Compose component overview](architecture.en.md), [Image Processing Rules](image-processing.en.md), [Settings manual](manual/settings/README.en.md), [Contributing rules](../CONTRIBUTING.md).
- **Test case total:** 97 — `AUTO` 5 · `PARTIAL` 51 · `MANUAL` 41.

## Contents

- [1. Purpose and how to run](#1-purpose-and-how-to-run)
- [2. Core smoke test cases](#2-core-smoke-test-cases)
- [3. Full regression test cases](#3-full-regression-test-cases)
- [4. Phase 2 automation priority roadmap](#4-phase-2-automation-priority-roadmap)

## 1. Purpose and how to run

### 1.1 What this document is for

- **Core smoke test cases (section 2)** — thirteen items that catch fatal regressions on a real device in about ten minutes after a release build or an R8/ProGuard rule change. They centre on the areas touched by the recent merged pull requests #551, #552, #556, #558, #561, #562, #563, #564 and #565.
- **Full regression test cases (section 3)** — eighty-four items numbered by feature area (`TC-<AREA>-<number>`). Each item carries its mode, preconditions, steps and expected result, and points to existing automated tests that cover part of it under "Related tests".
- **Automation roadmap (section 4)** — separates the next automation candidates from the checks that stay in human hands.
- This document owns the test cases. Build preparation and test commands follow the [Build Guide](build-guide.en.md).

### 1.2 How to run

Prepare the device:

- Connect the device through `adb` from the Android SDK and allow USB debugging with the screen unlocked.
- `adb devices` must list the target device in the `device` state. When it reads `unauthorized` or `offline`, the instrumentation tests do not start.
- The instrumentation tests under `app/src/androidTest` are installed on a debug build. Most items need no account or other app, but `StoragePermissionRemovalTest` assumes it runs on both an API 26 device and an API 33+ device.
- The `gmsDev` flavor builds from the repository alone, so a GMS-side instrumentation run can use the `gmsDevDebug` variant. `gmsProd` and `lab` build only in an environment that supplies the 292 symbol pictures that are not in the repository.

Run all instrumentation tests:

```bash
adb devices
./gradlew :app:connectedFossDebugAndroidTest
```

Run one class:

```bash
CLASS=me.blog.korn123.easydiary.activities.DiaryMainActivityTest
./gradlew :app:connectedFossDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=$CLASS
```

- This example runs a single class. To narrow it to one method, append `#mainScreen_startsAndStaysOpen` after the class name (`$CLASS#methodName`).
- Run `FontUtilsTest`, `DiaryMainActivityTest`, `ZipHelperDecompressTest`, `StoragePermissionRemovalTest`, `BackupRestoreRoundTripTest`, `SettingEnumRestoreTest`, `MarkdownImageLoaderTest`, `DiaryCrudTest` and `FontSizePreferenceMigrationTest` one at a time the same way — nine classes in all.
- To run the same tests on a variant that includes the GMS sources, use `:app:connectedGmsDevDebugAndroidTest`.
- The instrumentation tests run on the installed app with the device's own user data. `DiaryCrudTest` gives every diary and draft it creates a unique title `ANDROIDTEST-DIARY-<uuid>` and deletes them in `@After`, and `testutil/PrefGuard.kt` puts every SharedPreferences key a test changed back to its original value (including a key that was not stored). While the user still has an unsaved draft for a new diary, the five `DiaryCrudTest` tests that open the new diary writer are skipped with `assumeTrue` (they all run again after the draft is restored or discarded). `BackupRestoreRoundTripTest` only reads with `generateRoomDataMap()` and changes no data.
- If the process dies during a test, a diary or draft titled `ANDROIDTEST-DIARY-…` can be left behind; delete it from the diary list.

Run the JVM unit tests (no device):

```bash
./gradlew :app:testFossDebugUnitTest
```

### 1.3 Existing automated tests

Counted from the actual files on `origin/develop` (`42020b0ec`). A test count is the number of `@Test` methods.

**`app/src/androidTest` — 10 files (9 test classes and 1 helper), 46 tests**

- `app/src/androidTest/java/me/blog/korn123/commons/utils/FontUtilsTest.kt` — `FontUtilsTest` (2): the localized display name of `NanumPen.ttf` and the name handling of an unknown font (`consola.ttf`).
- `app/src/androidTest/java/me/blog/korn123/easydiary/activities/DiaryCrudTest.kt` — `DiaryCrudTest` (6): the leave confirmation message, the `Save`/`Cancel`/`Don't save` labels and their order when drawn in one LTR row; `Cancel` stays in the editor; `Save` stores the diary and clears the draft; `Don't save` finishes and `onPause` writes the draft; an empty body is blocked on `Save`; the restore popup on re-entry and `Cancel` discarding the draft; editing and saving through `DiaryEditingActivity`. Runs on the device's user data.
- `app/src/androidTest/java/me/blog/korn123/easydiary/activities/DiaryMainActivityTest.kt` — `DiaryMainActivityTest` (1): the smoke test that `DiaryMainActivity` opens in the `RESUMED` state and stays open while it is showing.
- `app/src/androidTest/java/me/blog/korn123/easydiary/extensions/MarkdownImageLoaderTest.kt` — `MarkdownImageLoaderTest` (4): plain text with Markdown off; bold, a link and a local 1×1 PNG image rendered; failed image requests throw nothing; closing `PostcardActivity` while an image request is in flight does not crash.
- `app/src/androidTest/java/me/blog/korn123/easydiary/helper/ZipHelperDecompressTest.kt` — `ZipHelperDecompressTest` (4): a normal nested relative entry is extracted under the working directory; a `../` traversal entry is rejected; an absolute-path entry is rejected; an entry whose existing parent symbolic link points outside the working root is rejected.
- `app/src/androidTest/java/me/blog/korn123/easydiary/settings/FontSizePreferenceMigrationTest.kt` — `FontSizePreferenceMigrationTest` (10): the lazy px → sp migration of the global font size and its backup compatibility (issue #587, PR 1). A legacy px value migrates once and leaves the px key untouched; a stored sp value wins over the px key; out-of-range values clamp to the 0.5 sp grid; the setter clamps and stores; writing the px key drops the stored sp so the next read migrates again; backup export carries both keys and restore applies the new sp key, including a legacy-only backup. Both SharedPreferences keys are put back by `PrefGuard`.
- `app/src/androidTest/java/me/blog/korn123/easydiary/settings/SettingEnumRestoreTest.kt` — `SettingEnumRestoreTest` (6): the stored names and defaults of `ActionLogKey`, `DateTimeFormat`, `TimeFormatMode`, `DiaryMode` and `WeightChartMode`; settings restore, `Bundle` serialization and saved-state string lookup; the settings backup JSON round trip.
- `app/src/androidTest/java/me/blog/korn123/easydiary/storage/BackupRestoreRoundTripTest.kt` — `BackupRestoreRoundTripTest` (5): the nine sections `generateRoomDataMap()` exports and its read-only behaviour; reading the device export back through the JSON steps of `importRoomData()`; a fixed legacy fixture read by field name for the nine models; the export-to-import JSON round trip of the nine models; the Room mappers. It never calls `importRoomData()`, which would replace the device's data.
- `app/src/androidTest/java/me/blog/korn123/easydiary/storage/StoragePermissionRemovalTest.kt` — `StoragePermissionRemovalTest` (8): the manifest requests no storage permission; FileProvider serves postcard, attached photo and sketchpad files under the app data directory; no shared-storage root exists; app data directories are created, read, written and deleted without the storage permission; the location and notification permission helpers agree with the platform; `PostcardActivity` starts without the permission.
- `app/src/androidTest/java/me/blog/korn123/easydiary/testutil/PrefGuard.kt` — `PrefGuard` (0): a helper that puts one SharedPreferences key a test changed back to its original value, including a missing key. Not a test class.

**`app/src/test` — 49 files, 486 tests**

- `commons/utils` (2 files): `EasyDiaryUtilsTest.kt` (`EasyDiaryUtilsTest2` — search word index calculation), `JasyptUtilsTest.kt` (AES-GCM encryption, compatibility decryption of legacy jasypt ciphertext, rejection of a wrong PIN).
- `data/local/mapper` (1): `TagWithCountMapperTest.kt` — mapping a tag row with its usage count.
- `data/repository` (1): `DiaryDeleteBatchesTest.kt` — how `DiaryRepositoryImpl.deleteDiariesByIds` splits the batches it sends to the data source under the SQLite limit of 999 bound variables per statement (dropping repeated ids and keeping the order of the rest; PR #624).
- `domain/model` (12): `AttachedPhotoCropTest.kt`, `CustomSymbolCacheTest.kt`, `CustomSymbolPhotoCropTest.kt`, `CustomSymbolTest.kt`, `DiaryEncryptionPolicyTest.kt`, `PhotoUriTest.kt`, `SketchHistoryTest.kt`, `SymbolStatisticsTest.kt`, `TagRulesTest.kt`, `TagStatisticsTest.kt`, `WeightStatisticsTest.kt`, `WritingTimeStatisticsTest.kt`.
- `helper` (8): `AlarmBackupPasswordCipherTest.kt`, `FontSizeSpMathTest.kt`, `GridItemDecorationDiaryMainTest.kt`, `KeyboardIncognitoHelperTest.kt`, `PhotoHighlightManagerTest.kt`, `ShakeDetectorTest.kt`, `TtfFontFilesTest.kt`, `ZipCentralDirectoryTest.kt`.
- `presentation/dev/sample` (2): `SampleDiaryCatalogTest.kt`, `SamplePhotoPickerTest.kt` — `lab` sample diary catalogs and sample photo selection rules.
- `presentation/statistics/components` (1): `WeightChartMathTest.kt` — weight chart axis and tick calculation.
- `utils` (21): `ClickableLinkUtilsTest.kt`, `CustomSymbolBackupTest.kt`, `CustomSymbolImageFileTest.kt`, `DateUtilsTest.kt`, `DiaryAllDayTest.kt`, `DiaryAllDayTimeZoneTest.kt`, `DiaryBackupTagTest.kt`, `DiaryDDayBadgeTest.kt`, `DiaryDraftAutoSaveTest.kt`, `DiaryDraftEncryptionTest.kt`, `DiaryEditorDecryptionTest.kt`, `DiaryLinkUtilsTest.kt`, `EditCursorUtilsTest.kt`, `ExternalBackupFolderTest.kt`, `GoogleCalendarUtilsTest.kt`, `OnThisDayUtilsTest.kt`, `PdfExportUtilsTest.kt`, `PhotoHighlightUtilsTest.kt`, `PostcardPhotoUtilsTest.kt`, `StreakUtilsTest.kt`, `StringTranslationTest.kt`.
- `views` (1): `FastScrollMathTest.kt` — fast scroll progress, thumb and section position calculation.

### 1.4 Mode criteria (`AUTO` · `PARTIAL` · `MANUAL`)

- **`AUTO`** — an existing automated test (`androidTest` or a JVM unit test) verifies the whole item without a human hand. In this document five items qualify: `TC-SMOKE-01`, `TC-SET-02`, `TC-BAK-09` and `TC-APP-03` (`androidTest`) and `TC-FLAVOR-06` (JVM).
- **`PARTIAL`** — existing unit tests cover the logic (calculation, policy, serialization, formatting), but a person still checks the screen, system UI or real-device behaviour. When an `androidTest` covers only part of an item, the text states how far it goes and what stays manual.
- **`MANUAL`** — automation is hard or human judgment remains: external OAuth (Google sign-in), biometric authentication such as fingerprints, the system photo picker, the system file picker (SAF), the camera, placing a widget on the home screen, the notification shade and system settings (exact alarm and notification permissions), visual confirmation of Android 15+ edge-to-edge, and the R8 release build smoke test.

## 2. Core smoke test cases

Thirteen items for about ten minutes of checking right before a release or an R8/ProGuard rule change. Each item states its `AUTO` / `PARTIAL` / `MANUAL` mode, preconditions, steps and expected result.

### 2.1 First entry, permissions and updates

- **TC-SMOKE-01 · App cold start and main screen stays open** — `AUTO`
  - Preconditions: a `fossDebug` build installed on the device.
  - Steps: run `DiaryMainActivityTest`.
  - Expected: `DiaryMainActivity` comes up in the `RESUMED` state and `isFinishing` and `isDestroyed` are `false` while it is showing.
  - Related tests: `DiaryMainActivityTest.mainScreen_startsAndStaysOpen`.

- **TC-SMOKE-02 · First run, notification permission and the update release notes popup** — `MANUAL`
  - Preconditions: an Android 13 (API 33) or later device. Prepare both a fresh install and an update over a previous version (`lastVersion` < the new release id).
  - Steps: launch after a fresh install and check the main screen and the notification permission dialog. Then install an update, launch, turn off `Show Release Notes After Update` in Settings → Application info, and update again. Finally tap the `Release notes` card on the same page.
  - Expected: a fresh install (`lastVersion == 0`) shows no automatic release notes popup. The notification permission (`POST_NOTIFICATIONS`) is requested once at app start and is not asked again after a refusal. After an update the changelog popup appears when there are new releases, and the switch turns off only that automatic popup. The `Release notes` card opens the full notes regardless of the switch. (PR #556; the switch reuses the existing `avoidWhatsNew` value.)

### 2.2 Diary writing, leaving and draft saving

- **TC-SMOKE-03 · Diary create, read, edit and delete round trip** — `PARTIAL`
  - Preconditions: at least one diary, including one with photos.
  - Steps: write and save a new diary, open it from the main list, change its title and contents and save, reopen to confirm, then delete it.
  - Expected: the saved diary is at the top of the list and its reading screen shows the title, contents, symbol and date. The edit is stored, and after deletion the diary disappears from the list and from the home screen widget. No step crashes.
  - Related tests: `DiaryCrudTest` (`leaveDialog_save_storesDiaryAndClearsDraft`, `editingActivity_editAndSave_storesTheEditedEntry` — store and edit confirmed in the database only; list and reading screen display, deletion and widget refresh stay manual).

- **TC-SMOKE-04 · Three-button leave confirmation and `onPause` draft save** — `PARTIAL`
  - Preconditions: `fossDebug` build, diary writing screen.
  - Steps: type a title and contents, then trigger the confirmation popup with the back button and with the toolbar `X`. Check `Save`, `Cancel` and `Don't save` one by one. Then type more, leave with the Home button (`onPause`) and open diary writing again.
  - Expected: the message reads `You have unsaved changes. Would you like to save before leaving?` and the buttons from the left are `Save` / `Cancel` / `Don't save` (Korean: `저장` / `취소` / `저장 안 함`). `Save` runs the same `saveContents()` flow as the toolbar save (empty-content check, photo removals, draft cleanup, finishing); `Cancel` stays in the editor; `Don't save` leaves without saving. `onPause` writes a draft only when the editor state changed, so the next visit offers to restore it. (PR #561)
  - Related tests: `DiaryCrudTest` (`leaveDialog_showsMessageAndThreeButtons_cancelStaysInEditor`, `leaveDialog_dontSave_finishesWithoutDiaryAndOffersDraftNextTime`, `leaveDialog_save_storesDiaryAndClearsDraft`, `leaveDialog_saveWithEmptyContents_staysInEditor`), `DiaryDraftAutoSaveTest` (dirty check and autosave policy). The test opens the popup only through the back callback (the toolbar `X` stays manual), and photo removal and the Home button `onPause` path stay manual.

### 2.3 Markdown images

- **TC-SMOKE-05 · Markdown image loading, 404 and leaving while loading without a crash** — `PARTIAL`
  - Preconditions: `Markdown` turned on in Settings → Basic settings, network connection.
  - Steps: put remote image URLs in a diary body as Markdown (a small JPG, a large PNG, a repeated URL and a non-existent 404 URL), save, and check the reading screen and list card. Leave with the back button while an image is loading.
  - Expected: the small JPG and large PNG show up, and the large PNG is downsampled to the screen width while keeping its aspect ratio. A repeated URL shows again quickly from cache. The 404 URL ends safely with an empty result and no crash. Leaving while loading raises no crash such as `You cannot start a load for a destroyed activity`. (PR #563, Markwon `image-glide` with Glide `RequestManager`)
  - Related tests: `MarkdownImageLoaderTest` (4: plain text with Markdown off, bold/link/local 1×1 PNG rendered, failed image requests throw nothing, no crash when `PostcardActivity` closes with a request in flight). Real HTTPS 404, large PNG downsampling and cache reuse stay manual.

### 2.4 Backup and restore round trips and R8

- **TC-SMOKE-06 · Old-version backup → new-version restore round trip (plain and encrypted)** — `PARTIAL`
  - Preconditions: a v1.4.364 or earlier build holding diaries (with photos, location, symbol, tags and diary links), schedules, D-Day, custom symbols, action logs and settings. Prepare database backup ZIPs made from that data, both plain and password-encrypted.
  - Steps: install the latest release build, restore the old-version backup through `Restore diary`, once plain and once encrypted, then open diaries, tags, diary links, custom symbols, schedules, D-Day, action logs and settings.
  - Expected: all items are restored and survive an app restart. The fields of the Gson-serialized models (`Diary`, `PhotoUri`, `Location`, `Tag`, `DiaryTagLink`, `Alarm`, `DDay`, `ActionLog`, `CustomSymbol`) keep their names, so no field disappears or falls back to a default. (The R8 keep scope of PR #562)
  - Related tests: `BackupRestoreRoundTripTest` (5: nine sections, nine model field names, JSON round trip), `ZipCentralDirectoryTest`, `ZipHelperDecompressTest`, `DiaryBackupTagTest`, `CustomSymbolBackupTest`, `AlarmBackupPasswordCipherTest`. The plain and encrypted ZIP restore round trip stays manual.

- **TC-SMOKE-07 · New-version backup → new-version restore round trip and JSON state** — `PARTIAL`
  - Preconditions: the latest release build, with a theme, date/time formats, custom symbols, tags and diaries.
  - Steps: take a database backup both plain and password-encrypted and restore each. With a custom symbol registered, back up and restore settings, then restart the app. Also inspect the developer console's JSON exports (`DIARY`, `ACTION_LOG`, `ALARM`, `D_DAY`).
  - Expected: the data matches after the round trip, and the custom symbol's `sequence`, `category`, `description`, `imagePath` and `createdAt` are preserved. The `customSymbolPaths` SharedPreferences JSON is restored so custom symbol icons show on the reading screen after a restart. JSON keys keep their previous case and field names.
  - Related tests: `BackupRestoreRoundTripTest`, `SettingEnumRestoreTest.preferenceBackupJson_roundTripsTheStoredEnumSettings` (settings JSON round trip), `ZipCentralDirectoryTest`, `ZipHelperDecompressTest`, `DiaryBackupTagTest`, `CustomSymbolBackupTest`, `AlarmBackupPasswordCipherTest`. The actual replace restore and persistence across a restart stay manual.

- **TC-SMOKE-08 · String-stored enum settings and screen state restore** — `PARTIAL`
  - Preconditions: the latest build; for the weight chart mode, the developer console option that shows the weight chart (`setting_debug_option_visible_chart_weight`) is on.
  - Steps: change `Date display format` and `Time display format` in Settings. Switch the dashboard weight chart between `ENTRY` and `MONTHLY`, then rotate the screen or background and return. Long-press an item on the main screen to enter delete selection mode (`DiaryMode.DELETE`) and rotate or background/return the same way. After restoring a backup, also check that the action log (`ActionLogKey`) survives.
  - Expected: the date and time formats apply to the list and reading screen and survive a restart. The weight chart mode and delete selection mode do not reset to defaults after rotation or return. Action log `key` values restore by string name and do not turn into `UNDEFINED`. (R8 keeps `DateTimeFormat`, `TimeFormatMode`, `WeightChartMode`, `DiaryMode` and `ActionLogKey`.)
  - Related tests: `SettingEnumRestoreTest` (6: stored enum names, preferences restore, backup JSON round trip), `WeightStatisticsTest`, `DateUtilsTest`, `WeightChartMathTest`. Keeping the mode across rotation and return stays manual.

### 2.5 Android 15+ edge-to-edge insets

- **TC-SMOKE-09 · Android 15+ edge-to-edge with the status and navigation bars** — `MANUAL`
  - Preconditions: an Android 15 (API 35) or later device or emulator. Check both gesture navigation and 3-button navigation, and an Android 14 or earlier device if available.
  - Steps: open the main screen, reading screen, settings, customization, statistics, postcard, calendar and timeline in turn. Look at the status bar, navigation bar and cutout in portrait and landscape. Open the same screens on the Android 14 or earlier device.
  - Expected: on API 35+ the app bar background runs behind the status bar while content sits inside the status bar, navigation bar and cutout. In landscape 3-button navigation the side bar does not cover content. On API 34 and below the status and navigation bar colours and icon brightness are unchanged. (PR #551's deprecated bar colour API guard and PR #552's `enableEdgeToEdgeCompat()` and inset helpers)

- **TC-SMOKE-10 · Android 15+ editor portrait IME and bottom inset** — `MANUAL`
  - Preconditions: an API 35+ device, the portrait editor, gesture navigation and 3-button navigation.
  - Steps: in a new diary, move between the closed keyboard and the open keyboard and watch the bottom. Check the same screen with 3-button navigation.
  - Expected: the cream editing card background runs behind the gesture bar and navigation bar with no white strip at the bottom. The body and the location and character count pills stop above the bar (and above the keyboard when it opens). In portrait the editing card takes both horizontal insets. (PR #558's `applyBottomImePadding()` and `BaseDiaryEditingActivity`)

- **TC-SMOKE-11 · Landscape cutout, side bar and dashboard pane insets** — `MANUAL`
  - Preconditions: an API 35+ device (preferably with a cutout), landscape, 3-button navigation or a side bar.
  - Steps: open the main, editor, reading, settings, statistics and dashboard screens in landscape. On the dashboard, toggle the photo highlight banner on and off and watch the gap at the boundary between the two panes.
  - Expected: screen content sits inside the cutout and side navigation bar. With the photo highlight banner showing, the banner and the dashboard card each take only the inset of the edge they touch, with no extra inner gap; with the banner off, the dashboard takes both left and right insets. (PR #552 and #558)

### 2.6 Dialog and notification icons

- **TC-SMOKE-12 · The cat `ic_easydiary` icon on dialogs and notifications** — `MANUAL`
  - Preconditions: the latest build, checked in both the light and dark themes.
  - Steps: look at the title icon of default dialogs using `DialogMode.DEFAULT` (ordinary confirmation dialogs, the tree sync result dialog, developer screen dialogs). Look at the status bar small icon of the diary writing schedule notification, the overdue task notification, and the backup and recovery progress and completion notifications (database ZIP and full backup alike, and on GMS also the Drive attached photo backup and recovery).
  - Expected: dialog titles and notification small icons show the white cat silhouette instead of the tilted book, without breaking or clipping in light or dark themes. The small icon uses the alpha mask, so the eyes, whiskers and mouth show the background colour through them. (PR #565, `drawable-{hdpi,xhdpi,xxhdpi}/ic_easydiary`)

### 2.7 Release build smoke test

- **TC-SMOKE-13 · R8 release build runtime smoke (`gmsProd` and `lab`)** — `MANUAL`
  - Preconditions: a local environment with the private symbol resources and a signing key. `gmsProdRelease` and `labRelease` builds.
  - Steps: install both release APKs and open cold start → main list → reading → settings → dashboard → developer console. In `app/build/outputs/mapping/`'s `mapping.txt`, check that Gson models, string-stored enums and `lab` Retrofit DTO names remain unchanged. In `lab`, check that a GitHub sync response parses into the `Contents`, `CommitRequest` and `CommitResponse` DTOs.
  - Expected: there are no crashes after R8 shrinking, optimization and obfuscation, and Gson model fields, enum names and `lab` DTO fields survive. There is no build error such as `Missing classes detected while running R8`. (PR #562's narrower app-wide keep scope and the user commit `9bc1c43b8`'s pin-point rules for the Google API client)

## 3. Full regression test cases

Full regression test cases by feature area. `AUTO`, `PARTIAL` and `MANUAL` follow the criteria in 1.4, and "Related tests" lists only existing automated tests that cover the item. When a test covers only part of an item, the entry states how far it goes and what stays manual.

### 3.1 Main list, search, filter, sorting and multiple selection

- **TC-MAIN-01 · Main list display, sorting and grid** — `PARTIAL`
  - Preconditions: at least five diaries, including one with a photo and one with a task symbol.
  - Steps: open the main screen and look at the order. Toggle `Sort task symbols first` and `Card view design optimization` in Settings. Change the number of columns through the grid item of the popup menu, then rotate.
  - Expected: the default order is `currentTimeMillis` descending (then `diaryId` descending). With the task-symbol-first option on, task-symbol diaries move to the top. Grid columns and card style follow the settings, and item decoration and spacing stay intact.
  - Related tests: `GridItemDecorationDiaryMainTest`, `DiaryMainActivityTest.mainScreen_startsAndStaysOpen`.

- **TC-MAIN-02 · Search, keyword highlighting and case sensitivity** — `PARTIAL`
  - Preconditions: several diaries where the same word appears in titles and bodies.
  - Steps: type a query in the bottom sheet search field. Turn `Case sensitive English search` on and off and re-enter the same query. Open a result and check highlighting on the reading screen. Clear the query with the clear button.
  - Expected: only diaries matching the query in title or body remain, matches are highlighted on list cards and the reading screen, the case-sensitivity setting applies, and clearing restores the full list.
  - Related tests: `EasyDiaryUtilsTest2.test_01` (`searchWordIndexes` index calculation).

- **TC-MAIN-03 · Symbol filter** — `MANUAL`
  - Preconditions: several diaries with different symbols.
  - Steps: choose one symbol with the bottom sheet symbol button. Open the resulting list and a reading screen. Clear the filter with `All`.
  - Expected: only diaries with the chosen symbol are shown and the filter survives returning from the reading screen. Clearing brings back the full list.

- **TC-MAIN-04 · Tag filter and tag management** — `PARTIAL`
  - Preconditions: several diaries with tags, some carrying two or more tags.
  - Steps: tap one tag chip in the bottom sheet, then pick two or more tags in the `All tags` dialog. In Settings → Basic settings → `Tag management`, add, rename and delete tags.
  - Expected: the tag filter takes the union (OR) of the selected tags, and no selected tags shows everything. Tag chips show on cards and the reading screen, and tag management changes appear in the list and statistics, following the same name rules (whitespace collapsing, duplicates). (PR #464's multi-tag OR filter, #270 tags)
  - Related tests: `TagRulesTest`, `TagWithCountMapperTest`, `TagStatisticsTest`.

- **TC-MAIN-05 · Hide future diary toggle** — `MANUAL`
  - Preconditions: one diary dated after today and one past diary.
  - Steps: toggle the future diary button in the bottom sheet. Change the same option in Settings or Quick settings, then check the main screen and the home widget.
  - Expected: when on, future-dated diaries are hidden from the list and widget and return when turned off. The setting persists across launches.

- **TC-MAIN-06 · Fast scroll** — `PARTIAL`
  - Preconditions: a long list that scrolls and a short list that fits on screen.
  - Steps: scroll the long list quickly. Drag the thumb for a while and read the section name shown during the drag. Check whether a thumb appears on the short list. Check that it does not collide with the bottom sheet or navigation bar.
  - Expected: the thumb shows only while scrolling and hides shortly after release. Dragging the thumb moves to that position and names the section (date). With content that fits on screen there is no thumb. The end of the list stops above the bottom sheet and navigation bar.
  - Related tests: `FastScrollMathTest`.

- **TC-MAIN-07 · Bottom sheet collapse, move, voice input and option menu** — `MANUAL`
  - Preconditions: the latest build.
  - Steps: tap the bottom sheet's collapse button, leave the app and come back, then reopen with the floating button. Use the `Move to top` and `Move to bottom` buttons, the microphone (voice input) and the option menu (postcard, gallery, dashboard, statistics, settings, grid). Also check with the keyboard open (API 30+).
  - Expected: the collapsed state is saved and kept on return and the sheet can be reopened. Top/bottom moves work. Voice input puts the result into the search field and shows a notice when no recognizer exists. Each option menu item opens its screen. With the keyboard open the sheet rises above it and unnecessary rows shrink. (Issues #414, #480)

- **TC-MAIN-08 · Multiple selection, select all and delete** — `PARTIAL`
  - Preconditions: at least three diaries.
  - Steps: long-press a diary to enter selection mode. Select a few, tap `Check all`, then deselect some. Tap delete in the toolbar to see the confirmation dialog, cancel, then confirm delete. Rotate in selection mode.
  - Expected: selection checkboxes and the delete toolbar appear, and `Check all` toggles everything. Deleting with nothing selected shows `There are no selected items.` Confirming deletes the selected diaries and updates the widget once. Selection mode (`DiaryMode.DELETE`) survives rotation.
  - Related tests: `SettingEnumRestoreTest.diaryMode_keepsPersistedNamesAndSurvivesBundleSerialization` (`DiaryMode` names and `Bundle` serialization only; selection mode UI, deletion and rotation stay manual).

- **TC-MAIN-09 · Multiple selection duplicate** — `MANUAL`
  - Preconditions: at least two diaries.
  - Steps: long-press to select two diaries, tap duplicate and confirm.
  - Expected: a new copy of each selected diary appears and the list scrolls to the top. Selection clears after duplication and the widget updates. With nothing selected a notice appears.

- **TC-MAIN-10 · Multiple selection PDF export** — `PARTIAL`
  - Preconditions: at least three diaries including one with photos and one encrypted diary.
  - Steps: select diaries in selection mode and tap PDF export. Choose whether to include photos and pick a save location. Also try selecting more than the export limit (`PdfExportUtils.MAX_EXPORT_COUNT`).
  - Expected: the options dialog appears, the encrypted diary is noted without its contents, and exceeding the limit shows a notice. A PDF with the selected diaries on pages is created following the file name rule.
  - Related tests: `PdfExportUtilsTest`.

### 3.2 Diary editor

- **TC-EDIT-01 · New diary save (date, time, all-day)** — `PARTIAL`
  - Preconditions: Settings → Basic settings, with `All day by default`, `Count characters` and `Elapsed days` turned on and off as needed.
  - Steps: open diary writing and type a title and contents. Change the time with the date picker, time picker and seconds picker. Toggle `All day` on and off and save. After saving, check the main screen and the new diary.
  - Expected: the title, contents, symbol, date and time are saved; turning all-day on sets 00:00:00 and hides the time and seconds pickers. `All day by default` applies only to new diaries. After saving the main list scrolls to the new diary, and character count and elapsed days follow their settings. Date and time display follow the settings.
  - Related tests: `DiaryCrudTest.leaveDialog_save_storesDiaryAndClearsDraft` (title and contents saved), `DiaryAllDayTest`, `DiaryAllDayTimeZoneTest`, `DateUtilsTest`. The date, time and all-day pickers stay manual.

- **TC-EDIT-02 · Edit and save a diary** — `PARTIAL`
  - Preconditions: one diary with photos.
  - Steps: open edit from the reading screen, change title, contents, symbol, date and time, remove one photo and save. Check the reading screen and main list again.
  - Expected: the edits apply and photo removal respects view indexes. The editor closes after saving and the widget updates. An encrypted diary is encrypted again on save (TC-EDIT-15).
  - Related tests: `DiaryCrudTest.editingActivity_editAndSave_storesTheEditedEntry` (title and contents edit confirmed in the database only; photo removal, symbol, date and time, re-encryption and widget refresh stay manual).

- **TC-EDIT-03 · Empty body save is blocked** — `PARTIAL`
  - Preconditions: the diary writing screen.
  - Steps: enter only a title, leave the body empty, and tap the toolbar save and the `Save` button of the leave confirmation popup.
  - Expected: focus moves to the body, a `request_content_message` snackbar appears, and nothing is saved while the editor stays open.
  - Related tests: `DiaryCrudTest.leaveDialog_saveWithEmptyContents_staysInEditor` (empty body blocked on the popup `Save`; toolbar save, snackbar and focus move stay manual).

- **TC-EDIT-04 · Three-button leave confirmation popup** — `PARTIAL`
  - Preconditions: a changed diary writing or editing screen.
  - Steps: bring up the confirmation popup with the back button and the toolbar `X`, and tap `Save`, `Cancel` and `Don't save` one by one. Also check `Don't save` when the editor was reached from outside the app, such as the widget's write button.
  - Expected: button order and labels are `Save` / `Cancel` / `Don't save` (Korean: `저장` / `취소` / `저장 안 함`). `Save` runs the save flow (staying open on an empty body as in TC-EDIT-03), `Cancel` stays in the editor, and `Don't save` leaves without saving. When entered from outside the app, leaving opens the main screen in a new task. The popup title icon follows TC-SMOKE-12. (PR #561)
  - Related tests: `DiaryCrudTest` (`leaveDialog_showsMessageAndThreeButtons_cancelStaysInEditor`, `leaveDialog_save_storesDiaryAndClearsDraft`, `leaveDialog_dontSave_finishesWithoutDiaryAndOffersDraftNextTime`, `leaveDialog_saveWithEmptyContents_staysInEditor`, `editingActivity_editAndSave_storesTheEditedEntry` — popup message, three labels and order through the back popup, and the state after each button; toolbar `X`, entry from outside the app and the title icon stay manual).

- **TC-EDIT-05 · Markdown preview, viewer, links and anchors** — `MANUAL`
  - Preconditions: `Markdown` turned on (the switch is in Basic settings and Quick settings).
  - Steps: write Markdown with headings, bold, italics, a code block, a task list (`- [x]`), an external URL and a diary link (`easydiary://diary/N`). Check rendering in preview, the reading screen and the list card. In the Markdown viewer for FAQ, the settings manual and licences, follow a link and an in-page anchor. Turn Markdown off and view the same diary.
  - Expected: Markdown renders on the reading screen and in the viewer, and task lists draw as checkboxes. Links go to the URL, diary or document anchor, and turning Markdown off shows the raw text.

- **TC-EDIT-06 · Markdown image cache, downsampling and list cards** — `PARTIAL`
  - Preconditions: the same Markdown diary as TC-SMOKE-05, with network.
  - Steps: open a diary with the same image URL repeated several times from the list and the reading screen repeatedly, and scroll. Scroll quickly past a diary with a large image and watch memory behaviour.
  - Expected: the same URL shows again quickly from Glide's memory and disk cache. Images wider than the screen are downsampled to the screen width and smaller images are not upscaled. Remote images on list cards still show, with no stutter or memory spike while scrolling. (PR #563)
  - Related tests: `MarkdownImageLoaderTest` (4: markdown image parsing, failed requests throwing nothing, no crash when closing while loading; Glide cache, downsampling and list cards stay manual).

- **TC-EDIT-07 · Symbol picker and per-flavor symbol scope** — `MANUAL`
  - Preconditions: builds of each flavor (`gmsProd`/`lab` and `foss`/`gmsDev`).
  - Steps: open the symbol picker in the diary editor and browse categories. Choose a built-in symbol and the empty symbol (`0|선택안함`). Check the display on the reading screen, list and widget.
  - Expected: the picker matches the flavor scope — `gmsProd` and `lab` have 9 categories and 297 symbols; `foss` and `gmsDev` have 15 weather and 4 task symbols, 19 in all. The chosen symbol shows on the list, reading screen and widget, and the empty symbol shows as nothing selected.

- **TC-EDIT-08 · Add, edit and delete custom symbols** — `PARTIAL`
  - Preconditions: the symbol picker.
  - Steps: add a custom symbol. With a non-GIF photo, do the 1:1 crop (drag, 1x–4x two-finger zoom), enter a name, position, category and description, and save. Add a GIF without cropping. Edit the name or position and delete it in the editor. Check the icon on the main list, reading screen and picker.
  - Expected: a photo is saved as a 512×512 PNG (EXIF orientation applied) and a GIF is saved byte-for-byte without cropping. A new symbol's sequence starts above the reserved easter egg symbol and never takes an existing built-in number. The list, reading screen and picker show the new icon immediately from cache, and deletion reaches the screens that use it.
  - Related tests: `CustomSymbolTest`, `CustomSymbolPhotoCropTest`, `CustomSymbolCacheTest`, `CustomSymbolImageFileTest`, `CustomSymbolBackupTest`.

- **TC-EDIT-09 · Photo attachments and camera capture** — `MANUAL`
  - Preconditions: the device photo app, the camera and storage space.
  - Steps: attach one photo with the photo picker, then pick several (up to 10). Capture with the camera and attach it. Mix in a GIF, a large camera photo (with EXIF rotation) and a transparent PNG. Also cancel the picker.
  - Expected: all picked photos attach and never exceed 10. GIFs stay as they are; ordinary photos follow the downsampling, EXIF and JPEG (PNG only with transparent pixels) rules. Cancelling the photo picker shows `No selected photos.` without a crash.

- **TC-EDIT-10 · Photo viewer, crop and 90° rotation** — `PARTIAL`
  - Preconditions: a diary editing screen with a photo attached.
  - Steps: tap the photo in the editor to open the full-screen viewer (`PhotoViewPagerActivity`). Use the crop icon to crop in `Free`, `1:1`, `4:3` and `16:9` modes, rotate 90° at a time with the rotate icon, and tap `Apply`. Also check `Reset` and `Cancel`. Check a GIF and the read-only viewer on the reading screen.
  - Expected: the crop is saved at full resolution in the same framing as the preview and replaces the photo. On each rotation the crop box resets to fit the rotated aspect. `Reset` returns to the centred maximum box at 0° and `Cancel` leaves the photo unchanged. Cropping is blocked for GIFs, and the read-only viewer has no crop icon.
  - Related tests: `AttachedPhotoCropTest`.

- **TC-EDIT-11 · Built-in sketchpad** — `PARTIAL`
  - Preconditions: the diary editor.
  - Steps: open the sketchpad and draw with a colour, width and eraser. Repeat undo and redo, then save to attach it to the diary. Check the reading screen, full-screen viewer, PDF and backup.
  - Expected: undo and redo work per stroke, and the saved drawing joins the photo attach pipeline as a PNG so it appears in the reading screen, PDF and backup.
  - Related tests: `SketchHistoryTest`.

- **TC-EDIT-12 · Location display** — `MANUAL`
  - Preconditions: location permission and location services, `Show location` setting.
  - Steps: turn on `Show location` in Basic settings and grant location permission. Check the location pill in a new diary. Try a geocoder failure (network off, etc.), save, and check the location on the reading and editing screens.
  - Expected: the current address shows in the location pill and is saved. A diary saved with a location keeps it even when the setting is off. When the address cannot be resolved, a location error notice appears with no crash.

- **TC-EDIT-13 · Tag settings (reading screen ⋮)** — `PARTIAL`
  - Preconditions: the reading screen.
  - Steps: open the tag setting from the reading screen ⋮ menu, right below `Link Entry`. Create a new tag and pick it together with an existing tag. Save the entry, then check the list, reading screen and tag filter.
  - Expected: tags are saved on the diary and shown as chips. Leading, trailing and repeated whitespace in tag names is collapsed under the same tag rules. The editor has no tag UI. (Tag settings live in the reading screen ⋮ menu.)
  - Related tests: `TagRulesTest`, `TagWithCountMapperTest`.

- **TC-EDIT-14 · Diary linking and diary links** — `PARTIAL`
  - Preconditions: at least two diaries.
  - Steps: use reading screen ⋮ → `Link Entry` to open the tree picker and link another diary. View related diaries in the main bottom sheet's `Tree View`. Use reading screen ⋮ → `Copy link` to copy `easydiary://diary/N`, put a diary link in a body and tap it. Unlink the diary.
  - Expected: the link is saved and the tree timeline shows the relationship. Tapping a diary link opens that diary, while ordinary URLs and phone numbers take their respective actions. Opening an encrypted diary through a link shows the reading screen's encryption notice rather than ciphertext.
  - Related tests: `DiaryLinkUtilsTest`, `ClickableLinkUtilsTest`.

- **TC-EDIT-15 · Diary encryption and decryption (6-digit PIN)** — `PARTIAL`
  - Preconditions: a diary with photos, the reading screen.
  - Steps: use reading screen ⋮ → `Encrypt diary` and enter a 6-digit PIN twice. Check how the list, reading screen, widget and the diary's photos look. Reopen it and try the correct and a wrong PIN on the keypad. Decrypt it, then edit and save. Also open a diary encrypted with the older jasypt format.
  - Expected: an encrypted diary shows an encryption notice instead of title and contents (`ENC2:` ciphertext is never exposed), and attached photo file paths are not exposed on screen either. The correct PIN decrypts with AES-GCM and a wrong PIN is rejected. Legacy jasypt ciphertext still decrypts. Editing and saving an encrypted diary encrypts it again.
  - Related tests: `JasyptUtilsTest`, `DiaryEncryptionPolicyTest`.

- **TC-EDIT-16 · Keyboard incognito mode** — `PARTIAL`
  - Preconditions: a keyboard that supports `IME_FLAG_NO_PERSONALIZED_LEARNING`.
  - Steps: turn on `Keyboard incognito mode` in Basic settings and focus the editor title and body. Repeat with a keyboard that does not support it.
  - Expected: with a supporting keyboard the no-personalized-learning flag is set in `imeOptions`; an unsupported keyboard behaves as before with no crash.
  - Related tests: `KeyboardIncognitoHelperTest`.

### 3.3 Draft and recovery

- **TC-DRAFT-01 · Autosave (debounce, interval, `onPause`)** — `PARTIAL`
  - Preconditions: diary writing or an existing diary's editing screen.
  - Steps: type a title and contents, wait a moment, then leave with the Home button (`onPause`). Close the app and reopen it. Also open the editor without changing anything, leave, and open it again.
  - Expected: only when the editor state changed is a draft written at the debounce (`DiaryAutoSavePolicy.DEBOUNCE_MILLIS`), the periodic interval (`INTERVAL_MILLIS`) and `onPause`. Merely opening and leaving writes no draft. A failed draft write never interrupts the editor.
  - Related tests: `DiaryDraftAutoSaveTest`.

- **TC-DRAFT-02 · Draft restore popup** — `PARTIAL`
  - Preconditions: a draft left by TC-DRAFT-01.
  - Steps: open diary writing (or editing of the same diary) again. Tap `Restore` in the popup once; then make another draft and tap `Cancel` once. Open the editor again after cancelling.
  - Expected: when a draft exists the restore popup (`load_auto_save_diary_title`) appears. Restoring puts the draft's title, contents, symbol, date, photos and location on the editor and makes that state the new baseline. Cancelling deletes that draft so the popup does not return on the next visit. (Issue #261)
  - Related tests: `DiaryCrudTest.draftRecoveryDialog_afterDontSave_offersDraftAndCancelDiscardsIt` (the re-entry popup after `Don't save` and `Cancel` discarding the draft; restoring the draft onto the editor stays manual).

- **TC-DRAFT-03 · Draft cleanup after save and leaving** — `PARTIAL`
  - Preconditions: an editor screen with a draft.
  - Steps: restore the draft and save. Make another draft, leave with `Don't save`, then open the editor again.
  - Expected: saving deletes the draft and no restore popup appears afterwards. Leaving with `Don't save` lets `onPause` keep the draft, so the next visit offers to restore it, and only cancelling in that popup deletes it.
  - Related tests: `DiaryCrudTest` (`leaveDialog_save_storesDiaryAndClearsDraft`, `draftRecoveryDialog_afterDontSave_offersDraftAndCancelDiscardsIt`; saving a restored draft stays manual).

### 3.4 Calendar, timeline, dashboard and statistics

#### Calendar

- **TC-CAL-01 · Month calendar, date selection and that day's diary list** — `MANUAL`
  - Preconditions: several diaries on several dates.
  - Steps: open the month calendar from the bottom sheet calendar button. Move to the previous and next month, tap a date with a diary and one without. Open a diary from the selected date's list.
  - Expected: that date's diaries are listed and open when tapped. Date markers or symbols match the data, and an empty date shows an empty state.

- **TC-CAL-02 · Calendar start day and sorting settings** — `MANUAL`
  - Preconditions: Settings → Basic settings.
  - Steps: switch `Calendar start day` between Saturday, Sunday and Monday and open the calendar. Switch `Calendar sorting` between ascending and descending and view the same date's list.
  - Expected: weekday headings and date layout follow the chosen start day, and the same date's diary list sorts by time in the chosen direction.

#### Timeline

- **TC-TML-01 · Timeline list, filter and open** — `MANUAL`
  - Preconditions: several diaries on different dates.
  - Steps: open `TimelineActivity` from the bottom sheet timeline button. Enter a start date, end date, query and symbol filter and apply them. Tap a card to open the diary and reset the filter.
  - Expected: only matching diaries show in date order, tapping a card opens that diary, and resetting brings back the full list.

#### Dashboard

- **TC-DASH-01 · Dashboard overview, card pager, rankings and calendar** — `PARTIAL`
  - Preconditions: diaries, tags and symbols with data.
  - Steps: open the dashboard from the main toolbar. Swipe through the ranking card (lifetime, last 30 days, last 7 days), the chart card, the backup history card, the dashboard calendar, and the D-Day, writing streak and On This Day cards. Check both portrait and landscape.
  - Expected: every card reflects real data, pages swipe left and right, and corners, spacing and insets stay intact.
  - Related tests: `SymbolStatisticsTest`, `TagStatisticsTest`.

- **TC-DASH-02 · D-Day card add, edit, delete and collapse** — `MANUAL`
  - Preconditions: the dashboard.
  - Steps: add a D-Day (title and date). Create five or more so the cards take several lines, and tap `View all`/`Collapse`. Tap a card to edit it and also delete one. Toggle the `Flexbox` setting.
  - Expected: cards collapse to at most four lines and `View all`/`Collapse` work. D-Day status badges (days left or passed) match the date, and edits and deletes are saved. The layout setting switches between wrapped and horizontal arrangement.

- **TC-DASH-03 · Writing streak** — `PARTIAL`
  - Preconditions: diaries across several days including empty days.
  - Steps: read the streak state on the dashboard writing streak card and switch the rule (default, Two Day Rule). Tap a heatmap square to see that day's diaries.
  - Expected: the day a streak breaks and the state badge differ by rule, with month boundaries and midnight handled correctly. Tapping a square opens that day's diary dialog, and an empty history still renders the card.
  - Related tests: `StreakUtilsTest`.

- **TC-DASH-04 · On This Day** — `PARTIAL`
  - Preconditions: a diary written on the same month and day in a past year.
  - Steps: check the dashboard On This Day card on a date with past diaries and one without.
  - Expected: it lists past-year diaries from the same month and day and opens them when tapped. With no past diaries it shows an empty state.
  - Related tests: `OnThisDayUtilsTest`.

- **TC-DASH-05 · Diary tree** — `MANUAL`
  - Preconditions: diaries with diary links.
  - Steps: open `TreeTimelineActivity` from the bottom sheet `Tree View`. Expand and collapse nodes and change items in the option dialog. Also check the state with no links at all.
  - Expected: linked diaries show as a parent-child tree and tapping a node opens that diary. Option changes apply to the screen, and with no links an empty state shows safely.

- **TC-DASH-06 · Photo highlight** — `PARTIAL`
  - Preconditions: diaries with photos, `Attached photo highlight (main)` and `(dashboard)` in Settings → Basic settings.
  - Steps: turn both options on and reopen the main screen and dashboard. Watch the banner's autoplay and collapse behaviour, and toggle the dashboard banner on and off. Check the states with no photos and with only old photos.
  - Expected: the banner appears on each screen per its option, picking photos by the highlight period rule. The toggle turns the banner on and off, and an empty scan result is never cached in a way that prevents retry.
  - Related tests: `PhotoHighlightUtilsTest`, `PhotoHighlightManagerTest`.

- **TC-DASH-07 · Dashboard chart cards** — `PARTIAL`
  - Preconditions: the dashboard, with diary, symbol and tag data.
  - Steps: swipe through the writing time, symbol and tag chart cards on the dashboard. Turn on the weight chart option in the developer console, reopen the dashboard and check that the weight card is added. Rotate and return.
  - Expected: the writing time, symbol and tag cards show the same numbers as the statistics screen charts, and the weight card appears only with the debug option on. Card state survives rotation.
  - Related tests: `WritingTimeStatisticsTest`, `SymbolStatisticsTest`, `TagStatisticsTest`, `WeightChartMathTest`.

#### Statistics

- **TC-STAT-01 · Statistics by creation time chart** — `PARTIAL`
  - Preconditions: several diaries written at different times of day.
  - Steps: open Statistics (charts) from the main menu and read the default `Statistics by creation time` chart. Read the distribution over the 24 hours in half-hour segments and the segment summary, and check landscape.
  - Expected: each diary falls in the half-hour segment of the time it was written, and the summary numbers match the actual counts.
  - Related tests: `WritingTimeStatisticsTest`.

- **TC-STAT-02 · All-symbol chart** — `PARTIAL`
  - Preconditions: diaries with several symbols.
  - Steps: pick `All statistics by symbol` from the statistics popup menu. Scroll the rows and check custom symbol icons. Check the state with no symbols.
  - Expected: symbols are listed by count in descending order including custom symbols, and the empty state does not crash.
  - Related tests: `SymbolStatisticsTest`.

- **TC-STAT-03 · Top 10 statistics by tag chart** — `PARTIAL`
  - Preconditions: diaries with tags.
  - Steps: pick `Top 10 statistics by tag` from the statistics popup menu. Read the ring and legend, and check the state with no tags.
  - Expected: the top tags by usage and their shares draw in the ring and legend and match the data. An empty state notice appears otherwise.
  - Related tests: `TagStatisticsTest`.

- **TC-STAT-04 · Weight chart and mode (ENTRY · MONTHLY)** — `PARTIAL`
  - Preconditions: the weight chart option turned on in the developer console. The title of a weight-symbol diary must contain a number (`70.5`, `체중 70.5kg`, and so on).
  - Steps: switch the dashboard weight card between `ENTRY` and `MONTHLY`. Change the fill option, then rotate or background and return. Also mix in titles without numbers and diaries that are not weight symbols.
  - Expected: the number in the title is read as the weight and drawn as points or monthly points, while entries without a number or without the weight symbol are left out. Mode and fill survive rotation and return. Axis and ticks are calculated for the font size and portrait/landscape width.
  - Related tests: `WeightStatisticsTest`, `WeightChartMathTest`, `SettingEnumRestoreTest.weightChartMode_keepsPersistedNamesAndRestoresFromSavedStateString` (mode names and saved-state string only; rotation and chart behaviour stay manual).

- **TC-STAT-05 · Chart switching menu and single-chart entry** — `MANUAL`
  - Preconditions: the statistics screen.
  - Steps: open the statistics popup menu and pick `Statistics by creation time`, `All statistics by symbol` and `Top 10 statistics by tag` in turn. Check that the menu does not scroll. Also check single-chart entry from a dashboard chart card.
  - Expected: the chosen chart replaces the current one and the menu shows all three items. Single-chart entry shows only the requested chart with a working toolbar and back navigation.

### 3.5 Settings, theme, font, language, lock and alarm/schedule

#### Settings, theme, font and language

- **TC-SET-01 · Every Basic settings card** — `PARTIAL`
  - Preconditions: Settings → Basic settings, on both a GMS build and a FOSS build.
  - Steps: work through the theme, Markdown, keyboard incognito mode, Quick settings, attached photo highlight (main and dashboard), sort task symbols first, overdue task notification, tag management, show location, language, thumbnail size (40–200 dp in 10 dp steps), date display format (6 kinds), all-day default, time display format (system default, 12-hour, 24-hour), content summary and maximum lines (1–20), card view design optimization, case sensitive English search, calendar start day, calendar sorting, count characters, elapsed days, scroll position setting and Google Play in-app review (GMS only) cards in turn.
  - Expected: most cards save as soon as they change, and the date and time cards preview the current format. `Maximum lines` shows only with content summary on. The `Google Play in-app review` switch is hidden in FOSS. Date and time display changes reach the list, reading screen and widget.
  - Related tests: `DateUtilsTest`.

- **TC-SET-02 · Font name mapping display** — `AUTO`
  - Preconditions: `fossDebug` build, device or emulator.
  - Steps: run `FontUtilsTest` (in both the English and Korean locales).
  - Expected: `NanumPen.ttf` shows as its localized font list title (`NanumPen` / `나눔손글씨 펜`), and `consola.ttf`, absent from the list, shows as `consola` without its extension.
  - Related tests: `FontUtilsTest` (2).

- **TC-SET-03 · Font settings UI (font, size, line spacing, TTF, bold)** — `MANUAL`
  - Preconditions: Settings → Font settings.
  - Steps: change the font, move the font size and line spacing sliders, and turn the `Bold` switch on and off. Add a user TTF font through the system file picker. Check the main, reading, editor, settings and Compose screens.
  - Expected: the chosen font, size, line spacing and bold apply to every screen and Compose text and persist across restarts. The user TTF font joins the list and can be selected. A broken font file still falls back without a crash.

- **TC-SET-04 · Theme, colours and launcher preset** — `MANUAL`
  - Preconditions: Settings → Basic settings → theme (`CustomizationActivity`).
  - Steps: change the primary colour, card view background, screen background and text colour one by one. Pick the EasyDiary, Dark, Green and Brown presets. Tap the save button when it appears. Reopen the app and check the home screen icon and splash. Try pressing back without saving.
  - Expected: changing a colour shows save on the toolbar and saving reopens the main screen with the new theme. The theme applies to every XML, Compose and dialog screen. Saving a preset switches the launcher icon and splash theme to its `activity-alias` preset. While there are unsaved changes, pressing back stays on the screen instead of leaving without saving.

- **TC-SET-05 · Language setting and the 13 locale string files** — `PARTIAL`
  - Preconditions: Settings → Basic settings → language.
  - Steps: switch between `System default` and the 12 languages (Deutsch, English, Español, Français, हिन्दी, Italiano, 日本語, 한국어, Русский, Santali, 简体中文, 繁體中文). Check date and time formats, settings screens and notification wording.
  - Expected: the language applies immediately and survives a restart. All 13 `strings.xml` files have exactly the same key set, with no missing translation.
  - Related tests: `StringTranslationTest.checkMissingTranslations`.

- **TC-SET-06 · Quick settings and shake** — `PARTIAL`
  - Preconditions: a device with an accelerometer.
  - Steps: turn on `Quick settings` in Basic settings and shake the device to open `QuickSettingsActivity`. Toggle a few cards (Markdown, content summary, photo highlight, future diary, and so on). Turn Quick settings off and shake again.
  - Expected: shaking opens the screen only while Quick settings is on, and card toggles save immediately and reach the main screen and widget. With Quick settings off, shaking does nothing.
  - Related tests: `ShakeDetectorTest`.

- **TC-SET-07 · Application info** — `MANUAL`
  - Preconditions: Settings → Application info.
  - Steps: open the rate the app (only functional in GMS), share with friends, FAQ, privacy policy, release notes and open source licences cards in turn. Turn the `Show Release Notes After Update` switch off and on, then tap the `Release notes` card.
  - Expected: each card opens its screen (FAQ, policy and licences in the Markdown viewer). The automatic release notes switch controls only the automatic popup after an update, and the `Release notes` card opens the full notes regardless of the switch. (PR #556)

- **TC-SET-08 · Developer console** — `MANUAL`
  - Preconditions: the latest build.
  - Steps: long-press the `Open source licenses` card in Application info to turn on the debug console. Open the developer screen (`DevActivity`) and use its cards and search. Check JSON export, the notification test, sample data (`lab`) and build info (git commit hash and title). Long-press the card again to turn the console off.
  - Expected: long-pressing shows `Debug console is enabled.` and switches the launcher to the DEBUG preset; long-pressing again disables it and restores the EasyDiary preset. Developer screen cards and the search filter work, and JSON export fields keep their previous names. (Including the commit hash and title from PR #553)

#### Lock

- **TC-LOCK-01 · App PIN lock (4-digit) set, release and unlock** — `MANUAL`
  - Preconditions: Settings → Lock settings.
  - Steps: turn on the `PIN lock setting` switch and enter a 4-digit PIN twice, confirming the dialog (`Set PIN lock number to "1234"?`). Background and return to the app and try the correct and a wrong PIN on `PinLockActivity`. Turn the switch off to release it. Check the home widget while locked.
  - Expected: after setting the PIN, the app asks for it every time it comes to the front; the correct PIN passes and a wrong PIN is rejected. With fingerprint lock on, PIN release is blocked with a notice, and after turning fingerprint off the PIN can be released. While locked the widget shows no diary list, and it redraws right after release. (Issue #440)

- **TC-LOCK-02 · Fingerprint lock** — `MANUAL`
  - Preconditions: a device with an enrolled fingerprint; test with and without a PIN lock.
  - Steps: try turning on `Fingerprint lock` without a PIN. Set a PIN, turn it on again and pass the system fingerprint prompt. Reopen the app and unlock with a fingerprint. Add or remove all fingerprints and open the app. Turn the switch off.
  - Expected: without a PIN only the notice `To use fingerprint lock, you need to set a PIN first.` appears. With a PIN, the fingerprint screen and system prompt set it up. When enrolled fingerprints change, the stored key cannot be used and the app suggests switching to PIN mode. Turning it off removes the fingerprint lock screen and keeps PIN lock.

- **TC-LOCK-03 · Lock settings excluded from backups** — `MANUAL`
  - Preconditions: a device with PIN and fingerprint lock set, and another device to restore the backup on.
  - Steps: check that the JSON inside the app's own database backup ZIP has no PIN or fingerprint values. Restore that backup on another device and open the app. On Android 12+, check that OS cloud backup and device transfer exclude the lock settings file (`aaf_lock_prefs.xml`).
  - Expected: the app's own backup carries no lock values (PIN in use, PIN, pause time, fingerprint in use, key, IV, failure count). A restored device starts without app lock. Only an OS backup made before v1.4.358 can retain a PIN, and its fingerprint lock stays off. (Issue #322)

#### Alarm and schedule

- **TC-SCH-01 · Schedule cards, add, edit and delete** — `PARTIAL`
  - Preconditions: Settings → Schedule settings, on a GMS build and a FOSS build.
  - Steps: create one schedule of each type with `New schedule` (diary writing, diary backup to internal storage, full backup to an external folder, and on GMS: diary backup to Google Drive and Google Calendar sync). Change days, time, description, folder, password, file handling and retention. Confirm with days or description empty. Tap a card to edit it, toggle its switch, and delete it with the trash icon.
  - Expected: the fields for each type appear, and missing days, description or backup folder show their respective notices. `Full backup (external folder)` offers overwrite with a fixed name or create a new file every run, and with new files offers keep all or the newest 3, 5 or 10. The backup password is stored sealed by the Keystore as `ks1:<iv>:<ciphertext>`, never in plain text. New schedules start off. FOSS hides the Google schedule types in the dialog.
  - Related tests: `AlarmBackupPasswordCipherTest`, `ExternalBackupFolderTest`.

- **TC-SCH-02 · Warning cards and notification/exact alarm permissions** — `MANUAL`
  - Preconditions: the Android notification permission or exact alarm permission turned off.
  - Steps: with a schedule on, look at the warning cards on the Schedule settings page. Open the system screen with each card's `Settings` button, grant the permission and return to the app. Try turning a schedule switch on without exact alarm, and also open the new schedule dialog.
  - Expected: a warning card appears for each missing permission (`Exact alarms permission required`, `Notification permission required`). On return the page re-reads the state, re-registers enabled schedules without an app restart and clears the cards. Without exact alarm the switch stays off and a notice with `Settings` and `Cancel` appears.

- **TC-SCH-03 · Schedule run (diary notification, DB backup, external folder full backup)** — `PARTIAL`
  - Preconditions: three enabled schedules, notification and exact alarm permissions, external folder access.
  - Steps: register each of the three schedules for an upcoming time and wait. Check the result notifications and files. Also check that the next alarm is registered again.
  - Expected: the diary writing schedule posts a notification at the set time, and the internal DB backup builds a ZIP and reports the result. Full backup to an external folder overwrites `easy_diary.zip` or writes a new `easy_diary_yyyyMMdd_HHmmss.zip` per the chosen handling, deleting only old files beyond the retention count and never touching other files in the folder. The notification small icon follows TC-SMOKE-12.
  - Related tests: `AlarmBackupPasswordCipherTest`, `ExternalBackupFolderTest`.

- **TC-SCH-04 · Schedule turns off when the backup password cannot be opened** — `PARTIAL`
  - Preconditions: a backup schedule with a password, on a different device that restored the backup or a phone whose Keystore was reset.
  - Steps: let the schedule reach its run time. Check the Schedule settings page, the notification and the backup folder.
  - Expected: it never builds an unencrypted archive from the unreadable `ks1:` password. The run is skipped, the schedule turns itself off and a notification asks for the password again.
  - Related tests: `AlarmBackupPasswordCipherTest`.

- **TC-SCH-05 · Re-register schedules after reboot and restore** — `MANUAL`
  - Preconditions: enabled schedules (internal backup, external folder, and GMS types too).
  - Steps: reboot the device. Restore a database backup. Also restore a backup containing GMS schedule types on a FOSS build.
  - Expected: enabled schedules re-register after reboot and restore and run at their next time. Google schedule types restored into FOSS turn off and notify the user.

### 3.6 Backup, restore and export

- **TC-BAK-01 · Database backup (internal storage, plain and encrypted)** — `PARTIAL`
  - Preconditions: Settings → Backup and restore (device storage).
  - Steps: tap `Back up diary` and try the password dialog (1) with both fields empty and `Continue`, (2) with the same password entered twice, (3) with two different passwords. Choose `Back up to internal storage`. Also cancel.
  - Expected: empty produces a plain ZIP and matching passwords an AES-256 ZIP in the app's `AAFactory/EasyDiary/Backup/Database/` named `easy_diary.db_<yyyyMMdd_HHmmss>.zip`, with an `Operation completed.` notice. Two different values show `Passwords do not match.` and write nothing; cancelling writes nothing.
  - Related tests: `ZipCentralDirectoryTest`, `BackupRestoreRoundTripTest.generateRoomDataMap_exportsEveryBackupSectionWithoutChangingStoredData` (the nine exported sections; ZIP creation and encryption stay manual).

- **TC-BAK-02 · Database backup (external storage, SAF)** — `MANUAL`
  - Preconditions: the system file picker (SAF).
  - Steps: in `Back up diary`, set a password, choose `Back up to external storage` and pick a location in the file picker. Check the file in a file app and whether restore can pick it. Cancel the location picker.
  - Expected: the ZIP is saved at the chosen location with an `Operation completed.` notice. Cancelling writes nothing and discards the entered password.

- **TC-BAK-03 · Database restore (internal and external, plain and encrypted)** — `PARTIAL`
  - Preconditions: backups from TC-BAK-01 and TC-BAK-02, and a new diary not in the backup.
  - Steps: in `Restore diary`, open the `Restore from internal storage` list and check it is newest first. Choose restore from external storage and pick a file. For encrypted files try an empty password, a wrong password and the right one; for invalid files try an arbitrary ZIP.
  - Expected: an encrypted ZIP asks for a password; a wrong one shows `The password is incorrect. Please try again.`, an empty one `Please enter the password for this backup file.`, and a non-backup file is rejected with `This is not a valid backup file.` Restore replaces rather than merges current data, re-registers schedules, applies the language and refreshes the app.
  - Related tests: `ZipCentralDirectoryTest`, `ZipHelperDecompressTest`, `BackupRestoreRoundTripTest.onDeviceExport_readsBackThroughTheImportRoomDataJsonSteps` (reading back through the import JSON steps; the actual replace restore and password checks stay manual).

- **TC-BAK-04 · Full data backup** — `MANUAL`
  - Preconditions: a working directory with photos, custom symbols, postcards and font files.
  - Steps: tap `Full data backup`, set a password and save a `yyyyMMddHHmmss.zip` through the system file picker. Watch the progress and completion notifications, and check the file size and the full backup time on the dashboard. Cancel the location picker once.
  - Expected: a foreground background job packs the database snapshot and `Photos/`, `CustomSymbols/`, `Postcards/`, `Fonts/` and `Markdown/` into one ZIP. The completion notification shows `Export complete` and the file size, and the dashboard record updates. The file can be inspected and restored by `Full data recovery`.

- **TC-BAK-05 · Full data recovery and ZIP safety** — `PARTIAL`
  - Preconditions: full backups from TC-BAK-04 (plain and encrypted), a database-only ZIP and a damaged ZIP.
  - Steps: choose each file in `Full data recovery`. After the completion notification, pick the database snapshot inside with `Restore diary`. Also check hostile ZIP entries (`../`, absolute paths, symbolic links outside the working root).
  - Expected: an invalid ZIP is rejected with `This is not a valid backup file.` An encrypted ZIP asks for a password; a valid full backup extracts into the working directory and notifies `Import complete — you can now choose a restore point in Restore diary.` Path traversal, absolute and outside-root link entries never create files outside the working root.
  - Related tests: `ZipHelperDecompressTest`, `ZipCentralDirectoryTest`, `BackupRestoreRoundTripTest` (export JSON round trip; restoring a full backup ZIP stays manual).

- **TC-BAK-06 · Backup file list and deletion** — `MANUAL`
  - Preconditions: two or more database backups in internal storage.
  - Steps: open `Delete diary backup files` and check the newest-first list and the title (`Delete diary backup files (Total: N)`). Check one, delete it, confirm, then reopen to see it gone.
  - Expected: only internal-storage database backups appear, and confirming deletes only the checked files. Backups saved externally and full backups do not appear in this list.

- **TC-BAK-07 · External folder automatic full backup schedule** — `PARTIAL`
  - Preconditions: a `Full backup (external folder)` schedule with folder access.
  - Steps: run once in fixed file name mode, then several times in new file mode with retention 3. Also put one unrelated file in the folder.
  - Expected: fixed mode overwrites `easy_diary.zip`, and new file mode writes `easy_diary_yyyyMMdd_HHmmss.zip`, keeps the retention count and deletes only older timestamped files. `easy_diary.zip` and other names are neither counted nor deleted. When the password cannot be opened, the schedule turns off and asks for the password again as in TC-SCH-04.
  - Related tests: `ExternalBackupFolderTest`.

- **TC-BAK-08 · Data replacement scope and boundaries on restore** — `PARTIAL`
  - Preconditions: a new diary and changed settings since the backup.
  - Steps: restore the database backup. Check diaries written after the backup, new tags, D-Day, schedules, action logs and settings. With a custom symbol registered, back up and restore settings, then restart the app.
  - Expected: restore replaces rather than merges: it clears and rewrites `DIARY`, `TAGS`, `DIARY_TAG_CROSS_REF`, `CUSTOM_SYMBOL`, `ALARM`, `D_DAY`, `ACTION_LOG` and `PREFERENCE` from the backup, so diaries written after the backup disappear. Lock settings are not restored (TC-LOCK-03), and the custom symbol path JSON is restored so icons still show after a restart.
  - Related tests: `BackupRestoreRoundTripTest` (`onDeviceExport_readsBackThroughTheImportRoomDataJsonSteps`, `modelObjects_roundTripThroughTheExportAndImportJsonFormat`, `modelMappers_preserveFieldsThroughRoomEntities` — the JSON steps and field preservation; actually running the `importRoomData()` replacement stays manual), `DiaryBackupTagTest`, `CustomSymbolBackupTest`, `AlarmBackupPasswordCipherTest`.

- **TC-BAK-09 · ZIP extraction path traversal blocked** — `AUTO`
  - Preconditions: `fossDebug` build, device or emulator.
  - Steps: run `ZipHelperDecompressTest`.
  - Expected: a normal relative entry extracts below the working directory, while `../` traversal, absolute path and outside-root parent symbolic link entries are rejected without creating files outside the root.
  - Related tests: `ZipHelperDecompressTest` (4).

- **TC-EXP-01 · PDF export (single diary from the reading screen)** — `PARTIAL`
  - Preconditions: a diary with photos, an encrypted diary and the reading screen.
  - Steps: use reading screen ⋮ → PDF export, pick whether to include photos in the options dialog and pick a save location. Open the saved PDF.
  - Expected: the date, title, contents, symbol and (when selected) photos are on the page, and an encrypted diary is noted without its contents. The file name follows the export rule and the PDF opens.
  - Related tests: `PdfExportUtilsTest`.

- **TC-EXP-02 · Postcard create, viewer and share** — `PARTIAL`
  - Preconditions: a diary with photos.
  - Steps: use reading screen ⋮ → create postcard (`PostcardActivity`) to lay out photos and text, change text and background colours and save. Page through the postcard viewer (`PostcardViewerActivity`) from the main option menu, zoom and share. Also check an encrypted diary's postcard.
  - Expected: the postcard is created, shown in the viewer and supports pinch zoom and share. Attached photos of an encrypted diary stay hidden under the same policy as the reading screen.
  - Related tests: `PostcardPhotoUtilsTest`.

### 3.7 Widget, notifications, shortcuts and deep links

- **TC-WGT-01 · Home widget display rules** — `MANUAL`
  - Preconditions: an Easy Diary widget placed on the home screen.
  - Steps: check that the widget shows the diary list. Toggle `Markdown`, `Hide future diary` and the date/time display format. Check a state with an encrypted diary mixed in, and one with PIN or fingerprint lock on.
  - Expected: Markdown on shows formatting and task checkboxes while off shows raw text. Hide future diary and date/time format reach the widget. An encrypted diary shows a notice instead of ciphertext, and while locked the widget shows no diary list. (Issues #430, #431, #432, #438, #440)

- **TC-WGT-02 · Widget refresh, tap to open and write** — `MANUAL`
  - Preconditions: the home screen widget.
  - Steps: create, edit, delete, duplicate and encrypt a diary, and change the lock switch and widget-related settings. Tap a diary item on the widget to open it. Write a diary with the widget's write button.
  - Expected: the widget redraws right after each of those actions. Tapping a diary item opens that diary (the `Long` value in `DIARY_SEQUENCE`), not a different one. The write button opens diary writing, and saving shows the new diary on the widget. (Issues #436, #440)

- **TC-NOTI-01 · Diary writing schedule notification** — `MANUAL`
  - Preconditions: notification permission and a `Diary writing` schedule due soon.
  - Steps: look at the notification when the time arrives. Tap it to enter the app and try the notification action button. Turn the schedule off and wait for the same time.
  - Expected: the notification appears only on the chosen days and time and its title and description match the schedule description. The small icon is the cat icon of TC-SMOKE-12. Tapping enters the relevant screen, and a schedule turned off posts nothing.

- **TC-NOTI-02 · Overdue task notification and the task chip** — `MANUAL`
  - Preconditions: `Overdue task notification` on with notification permission. Diaries with task symbols (`80`, `81`) and done symbols (`82`, `83`) dated yesterday, today and in the future.
  - Steps: open the main screen and check the unfinished task chip and subtitle in the toolbar and the notification. Tap the chip to enter the task list and check the filters (all, doing, done, cancelled). Toggle `Sort task symbols first` too.
  - Expected: only unfinished tasks dated yesterday are eligible for the overdue notification. The toolbar chip shows the unfinished count and opens the matching diary list when tapped. Done and cancelled symbols filter as selected, and with sort task symbols first on they rise in the list and widget.

- **TC-APP-01 · Deep links, diary links and clickable links** — `PARTIAL`
  - Preconditions: several diaries and a way to open links from another app.
  - Steps: open the `easydiary://diary/{sequence}` copied with reading screen ⋮ → Copy link through `adb shell am start -a android.intent.action.VIEW -d ...` or a browser. Put a diary link, an ordinary URL and a phone number in a body and tap them on the reading screen.
  - Expected: the app opens that diary. A diary link in the body moves to that diary inside the app, while URLs and phone numbers open or dial. A link to an encrypted diary shows a notice rather than ciphertext.
  - Related tests: `DiaryLinkUtilsTest`, `ClickableLinkUtilsTest`.

- **TC-APP-02 · Launcher icon presets and pinned shortcut** — `MANUAL`
  - Preconditions: an Easy Diary shortcut pinned on the home screen.
  - Steps: save the EasyDiary, Dark, Green and Brown presets in the theme screen and check the launcher icon and splash. Check that the pinned shortcut survives before and after an update. Turn the debug console on and off and check the DEBUG preset icon too.
  - Expected: the existing alias names (`.activities.DiaryMainActivity.EasyDiary` and its siblings) stay, so the pinned shortcut remains after an update and opens the app with that preset's splash theme. (Issue #441)

- **TC-APP-03 · Storage permission removal regression** — `AUTO`
  - Preconditions: `fossDebug` build, an API 26 or API 33+ device or emulator.
  - Steps: run `StoragePermissionRemovalTest`.
  - Expected: the manifest has no `READ_EXTERNAL_STORAGE` or `WRITE_EXTERNAL_STORAGE`; FileProvider serves postcard, attached photo and sketchpad files under the app data directory with no shared-storage root; app data directories can be written, read and deleted without the storage permission; the location and notification permission helpers match the platform; and `PostcardActivity` starts without the permission.
  - Related tests: `StoragePermissionRemovalTest` (8).

### 3.8 Per-flavor verification

- **TC-FLAVOR-01 · `foss` build smoke and absence of Google features** — `MANUAL`
  - Preconditions: `fossDebug` and `fossRelease` builds, and a backup containing Google features.
  - Steps: check the settings page count (6, no Google Drive page), the schedule dialog types (no Google types) and the Basic settings Google Play in-app review switch (absent). Open the main, reading, statistics and schedule screens. Restore a backup containing Google Drive and Google Calendar schedules.
  - Expected: in the FOSS build without Google libraries, Google screens, schedule types and switches do not appear at all. Restoring a backup with Google schedule types turns those schedules off and notifies the user. The app runs with no crash.

- **TC-FLAVOR-02 · `gmsProd` Google account connect and reset** — `MANUAL`
  - Preconditions: `gmsProdRelease` build and a Google account.
  - Steps: tap `Connect Google account` in Settings → Backup and restore (Google Drive & Calendar) and sign in. Check the account info card after connecting, then tap `Reset Google account`. Also cancel the sign-in.
  - Expected: signing in shows the Google Drive account info and enables Drive backup and Calendar sync. Resetting clears the tokens the app holds and returns to the signed-out state. Cancelling or failing sign-in does not crash.

- **TC-FLAVOR-03 · `gmsProd` Google Drive backup and restore** — `MANUAL`
  - Preconditions: a connected Google account and Drive.
  - Steps: run `Back up diary` (Drive) plain and with a password, and restore with `Restore diary`. Run `Back up diary attached photos` and `Restore diary attached photos` too. Also try with the network off and with the account disconnected.
  - Expected: the database and the attached photos and custom symbol pictures back up and restore as separate jobs with progress and completion notifications. Progress icons follow TC-SMOKE-12. Network and authentication errors show a notice with no crash.

- **TC-FLAVOR-04 · `gmsProd` Google Calendar sync** — `PARTIAL`
  - Preconditions: a connected Google account and Google Calendar events within three months before and after today.
  - Steps: run `Sync Google Calendar` manually from its settings card, and also run it as a `Google Calendar sync` schedule. Sync the same events again. Check an account mixing holiday calendars and ordinary calendars.
  - Expected: diaries are created from events within three months before and after today, and already synced events are not duplicated. The holiday calendar recognition rule works. The FOSS dialog does not show this schedule type.
  - Related tests: `GoogleCalendarUtilsTest`.

- **TC-FLAVOR-05 · `lab` tree folder long-press Markdown sync and result summary** — `MANUAL`
  - Preconditions: `labRelease` (or `labDebug`) build with a GitHub token configured, and a Markdown folder in the tree to sync.
  - Steps: in the tree screen (`TreeTimelineActivity`), long-press a folder node to start syncing and check the summary dialog when it finishes. Check the missing-token state, long-pressing a file node, and long-pressing on `foss` and `gmsProd` builds. Close the dialog with OK and by tapping outside.
  - Expected: long-press sync runs only on folder nodes in the `lab` build and does not run again while loading. The result dialog summarises `Created`, `Updated`, `Unchanged`, `Skipped`, `Failed` and `Errors`. A missing token is reported as an error and the loading indicator does not stay behind. File nodes and other flavors have no long-press action. (PR #564)

- **TC-FLAVOR-06 · `lab` sample diary catalogs and sample photo rules** — `AUTO`
  - Preconditions: JVM unit tests.
  - Steps: run `SampleDiaryCatalogTest` and `SamplePhotoPickerTest`.
  - Expected: the per-locale sample catalogs under `app/src/lab/assets` parse into the documented number of entries, and sample photo selection lets only supported extensions through.
  - Related tests: `SampleDiaryCatalogTest` (23), `SamplePhotoPickerTest` (12).

## 4. Phase 2 automation priority roadmap

Today's `androidTest` is 9 classes and 46 tests (10 files including the `PrefGuard` helper): the app launch smoke test, font names, ZIP path safety and storage permission removal, plus the four priority 1 items (diary CRUD and the leave dialog, Room/Gson backup and restore round trips, string-stored enum restore, and the Markdown image loader) implemented as instrumentation tests in PR #569 (`test/device-core-smoke-android-test`, `8e1473b14`). The font size sp migration test (`FontSizePreferenceMigrationTest`, 10 tests) was added in PR #588. This section records what is implemented and what stays manual; section 4.2 lists the next candidates.

### 4.1 Priority 1 `androidTest` suites implemented (PR #569)

- **Diary CRUD and the leave confirmation popup** — items: TC-SMOKE-03, TC-SMOKE-04, TC-EDIT-01, TC-EDIT-02, TC-EDIT-03, TC-EDIT-04, TC-DRAFT-02, TC-DRAFT-03. `DiaryCrudTest` (6 `@Test` methods)
  - Opens the leave popup from `DiaryWritingActivity` with the back callback and checks the message (`back_pressed_confirm`), the `Save`/`Cancel`/`Don't save` labels and their left-to-right order in a single LTR row; `Cancel` keeps the editor, `Save` stores the diary and clears the draft, `Don't save` finishes and `onPause` writes the draft, an empty body is blocked on `Save`, re-entry offers the restore popup (`load_auto_save_diary_title`) and `Cancel` discards the draft, and `DiaryEditingActivity` saves an edit.
  - Manual remainder: the toolbar `X` path (it shares `confirmFinish()`, but the test opens the popup only through the back callback), the editor entered from outside the app (the widget), photo removal and symbol, date and time editing, and the reading screen, main list, reopening, deletion and widget refresh.
  - Data safety: runs on the user data of the app installed on the device. Every row uses the unique title `ANDROIDTEST-DIARY-<uuid>` and is deleted in `@After` by title lookup, waiting 300 ms and cleaning twice so a draft the closing editor writes late on `applicationScope` is removed too; the changed settings (`setting_location_info`, `previous_activity`, `aaf_pin_lock_pause_millis` in `aaf_lock_prefs`) are put back by `PrefGuard`. While the user still has a new-diary draft (`originDiaryId = -1`), the five tests that open the new diary writer are skipped with `assumeTrue`. If the process dies mid-test, a diary or draft titled `ANDROIDTEST-DIARY-…` can remain.

- **Room and Gson backup/restore round trip** — items: TC-SMOKE-06, TC-SMOKE-07, TC-BAK-01, TC-BAK-03, TC-BAK-05, TC-BAK-08. `BackupRestoreRoundTripTest` (5 `@Test` methods)
  - Checks the nine sections `generateRoomDataMap()` exports (`PREFERENCE`, `META`, `ACTION_LOG`, `ALARM`, `D_DAY`, `DIARY`, `TAGS`, `DIARY_TAG_CROSS_REF`, `CUSTOM_SYMBOL`) and that reading leaves stored diaries unchanged; reads the device export back through the same JSON steps `importRoomData()` runs (map TypeToken → `gson.toJson` per section → model TypeToken) and compares seven lists and the `Replace` decision of `CustomSymbolBackup.plan`; reads a fixed JSON fixture by field name for the nine models (`Diary`, `PhotoUri`, `Location`, `Tag`, `DiaryTagLink`, `Alarm`, `DDay`, `ActionLog`, `CustomSymbol`); round-trips the nine models through the export/import JSON format; and checks the `toEntity()`/`toDomain()` Room mappers and the stored `key.name` of the six `ActionLogKey` values.
  - Data safety: `importRoomData()` replaces the whole database and cancels and reschedules alarms, so it is never called; the test only reads with `generateRoomDataMap()` and reproduces the JSON steps of the import. Plain and AES-256 ZIP round trips, the actual replace restore and the APK's R8 `mapping.txt` check stay manual (TC-BAK-03, TC-SMOKE-13).

- **String-stored enum settings and screen state restore** — items: TC-SMOKE-08, TC-STAT-04, TC-MAIN-08. `SettingEnumRestoreTest` (6 `@Test` methods)
  - Pins the stored names of `ActionLogKey` (6), `DateTimeFormat` (6), `TimeFormatMode` (3), `DiaryMode` (`READ`, `DELETE`) and `WeightChartMode` (`ENTRY`, `MONTHLY`) and round-trips them by name; checks the fallback for unknown values (`UNDEFINED`, `SYSTEM_DEFAULT`); stores and restores `setting_datetime_format` and `setting_time_format`; checks the `Bundle` serialization round trip of `DiaryMode`, the saved-state string lookup of `WeightChartMode`, and the settings JSON round trip through `preferenceToJsonString()` and `jsonStringToPreference`.
  - Data safety: the two SharedPreferences keys the tests change (`setting_datetime_format`, `setting_time_format`) are put back to their original values by `PrefGuard`. Checking the actual screen restore of `DiaryMode.DELETE` and the weight chart mode with `ActivityScenario.recreate()` needs the whole main and dashboard screens to come up again, so it stays manual. Seeing the names disappear in an R8 release stays manual too (TC-SMOKE-13).

- **Markdown image loader no-crash** — items: TC-SMOKE-05, TC-EDIT-06. `MarkdownImageLoaderTest` (4 `@Test` methods)
  - Through the public entry point `applyMarkDownPolicy` (Markwon with the Glide image plugin) it checks plain text with Markdown off, bold, a link and a local 1×1 PNG image rendered, failed requests to a closed loopback port (`https://127.0.0.1:1`) and an unsupported scheme (`ftp://`) throwing nothing, and closing `PostcardActivity` while a local TCP server (`ServerSocket`) holds the TLS handshake of an in-flight image request raising no main-thread exception (issue #532, PR #563).
  - Manual remainder: the app blocks cleartext HTTP (no `usesCleartextTraffic` in the manifest), so the failure path uses a closed port and an unsupported scheme instead of a local 404 server; a real HTTPS 404, large PNG downsampling, Glide cache reuse and remote images on list cards stay manual. The tests use only loopback and local files with no external network, and `setting_enable_markdown` is put back by `PrefGuard`.

### 4.2 Candidates to extend next (priority 2)

- **Restore consistency test** — extend TC-BAK-08 to instrumentation: restore replaces existing data, and schedule, language and lock-exclusion rules hold.
- **Tag and symbol calculation plus filter integration tests** — on top of the JVM unit tests (`TagRulesTest`, `TagWithCountMapperTest`, `SymbolStatisticsTest`, and so on), add instrumentation tests at the Room DAO level for the OR tag filter (TC-MAIN-04) and saving multiple tags.
- **`ZipHelper` compression boundary tests** — beyond the extraction checks in `ZipHelperDecompressTest`, check the central directory detection (`ZipCentralDirectoryTest`) and encrypted ZIP password verification on a device.
- **More variants for `StoragePermissionRemovalTest`** — beyond the current `fossDebug` variant, run it on `gmsDevDebug` to verify the GMS build's merged manifest.

### 4.3 Manual keep list (not automated)

- Flows needing external OAuth — Google account connect and reset, Google Drive backup and restore, Google Calendar sync (TC-FLAVOR-02 to 04).
- Biometric authentication such as fingerprints — TC-LOCK-02. Device lock hardware behaviour for PIN lock stays manual in TC-LOCK-01.
- The system photo picker, the system file picker (SAF) and the camera — TC-EDIT-09, TC-BAK-02, TC-BAK-04.
- Placing and refreshing the home screen widget — TC-WGT-01 and 02.
- The notification shade and system settings — notification permission prompt, exact alarm permission screen and jumping to system settings (TC-SMOKE-02, TC-SCH-02, TC-NOTI-01 and 02).
- Visual checks on Android 15+ edge-to-edge and landscape/cutout devices (TC-SMOKE-09 to 11).
- The R8 release build and `mapping.txt` check (TC-SMOKE-13), and builds needing the private `gmsProd`/`lab` resources (TC-FLAVOR-01).
- Flows depending on tokens or a local experiment environment, such as `lab`-only GitHub sync (TC-FLAVOR-05) and the developer console (TC-SET-08).

### 4.4 Operating rules

- When a new `androidTest` is added, update the matching TC's mode and "Related tests" to match real coverage: `AUTO` when the test verifies every expected result of the item, `PARTIAL` with the remaining manual scope stated when it covers only part, and list the class and method.
- System UI that makes automation flaky (permission dialogs, fingerprint prompts, file pickers) is deliberately kept `MANUAL`, and automated tests only include what runs reliably within `AUTO` and `PARTIAL`.
- When changing a release build or an R8 rule, run the smoke cases in section 2 first and record the result in the pull request body by TC ID.

---

**[한국어로 보기 →](test-cases.ko.md)**
