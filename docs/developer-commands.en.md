# Developer Commands Reference

**English** · [한국어](developer-commands.ko.md)

This document is the single source of truth (SSOT) for the developer commands used most often in the Easy Diary repository. It gathers the build and flavor commands, unit tests, device instrumentation tests (`androidTest`), R8 configuration analysis, ADB and wireless debugging, and release-string helpers in one place. The GitHub Wiki pages `Developer Commands` (English) and `자주 쓰는 명령어` (Korean) are reader-facing mirrors of this document.

- **Baseline:** [`1767d5ab934c6f698c76e0ec4c0327e79cc07bd3`](https://github.com/hanjoongcho/aaf-easydiary/commit/1767d5ab934c6f698c76e0ec4c0327e79cc07bd3) on `origin/develop` (2026-12-27, PR #569 merged).
- **Checked against:** `app/build.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradlew` and `gradlew.bat`, `app/src/main/AndroidManifest.xml`, `app/proguard-rules.pro`, `.github/workflows/foss-release-ci.yml`, `.editorconfig`, `docs/build-guide.{en,ko}.md`, `docs/test-cases.{en,ko}.md`, `.agents/skills/release-process/SKILL.md`.
- **Read together with:** [Build Guide](build-guide.en.md), [Device Test Cases and Automation Roadmap](test-cases.en.md), [Contributing rules](../CONTRIBUTING.md), [AGENTS.md](../AGENTS.md).

## Contents

- [1. Build & flavors](#1-build--flavors)
- [2. Unit tests (Unit Test)](#2-unit-tests-unit-test)
- [3. Instrumented tests (Instrumented Test / androidTest)](#3-instrumented-tests-instrumented-test--androidtest)
- [4. R8 / ProGuard configuration analysis](#4-r8--proguard-configuration-analysis)
- [5. ADB and wireless device debugging](#5-adb-and-wireless-device-debugging)
- [6. Other useful commands](#6-other-useful-commands)
- [7. Related documents](#7-related-documents)

## 1. Build & flavors

- Use the repository's Gradle wrapper (Gradle 9.6.0, AGP 9.4.1, Kotlin 2.4.21, JDK 21).
- **macOS / Linux (including Git Bash):** `./gradlew <task>`
- **Windows PowerShell:** `.\gradlew.bat <task>`
- `compileSdk` and `targetSdk` are 37; `minSdk` is 26 (`app/build.gradle.kts`).

There are four product flavors on one dimension, `mode`, and two build types, `debug` and `release`. A variant name joins the flavor and build type, as in `fossDebug` and `gmsProdRelease`. Only the `release` build type turns on R8 (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`).

- `foss` — no Google libraries. The flavor F-Droid builds; it builds from a clean clone with no extra setup. 19 symbols: weather 15 and task 4.
- `gmsDev` — includes the Google libraries. For developing and checking Google features; builds from a clean clone. 19 symbols: weather 15 and task 4.
- `gmsProd` — includes the Google libraries. The build distributed on Google Play and GitHub Releases. It needs `app/src/gmsProd/res/values/keys.xml` and 292 symbol pictures that are not in the repository.
- `lab` — includes the Google libraries. Experimental and not distributed. It uses the `gmsProd` code and resources as they are, so it needs the same private resources as `gmsProd`.

Build (`assemble*`):

```bash
./gradlew :app:assembleFossDebug
./gradlew :app:assembleFossRelease
./gradlew :app:assembleGmsDevDebug
./gradlew :app:assembleGmsProdRelease
./gradlew :app:assembleLabRelease
```

On Windows PowerShell, replace `./gradlew` with `.\gradlew.bat`:

```powershell
.\gradlew.bat :app:assembleLabRelease
```

Install (`install*`, installs onto the connected device):

```bash
./gradlew :app:installFossDebug
./gradlew :app:installGmsDevDebug
./gradlew :app:installLabRelease
```

- `install*` installs on every connected device. With more than one device, pick the target and install the APK with `adb -s` as shown in section 5.
- The APK lands at `app/build/outputs/apk/<flavor>/<buildType>/app-<variant>-<versionName>.apk`. For example: `app/build/outputs/apk/lab/release/app-labRelease-<versionName>.apk`, `app/build/outputs/apk/foss/release/app-fossRelease-<versionName>.apk`.
- In Android Studio, pick the variant in **Build → Select Build Variant**.
- Root `clean` task: `./gradlew clean`.

CI build (`-PciBuild=true`):

```bash
./gradlew :app:assembleFossRelease -PciBuild=true
```

- When there is no keystore (the `storeFile` file named in `local.properties` does not exist), the build is signed with the debug key and the flavor gets CI suffixes — application ID `.ci.foss`, `.ci.gms` or `.ci.lab`, version name `-ci.foss`, `-ci.gms` or `-ci.lab`, and the locale `app_name_ci*` strings for the app label. It installs beside the distributed app.
- The `FOSS Release CI` workflow (`.github/workflows/foss-release-ci.yml`) skips a pull request into `develop` when every changed file is in its `paths-ignore` list (`**.md`, `docs/**`, `.agents/**`, `data/**`, metadata and screenshots, `LICENSE`, `.editorconfig` and so on), and runs when any other file changed:

```bash
./gradlew assembleFossRelease -PciBuild=true --no-daemon --info
```

- Building `lab` with `-PciBuild=true` on a clone without the private resources compiles it with the public `gmsDev` setup. `gmsProd` still needs `keys.xml` and the symbol pictures even with `-PciBuild=true`.

## 2. Unit tests (Unit Test)

The JVM tests under `app/src/test` run without a device. At the baseline there are 42 files and 438 `@Test` methods ([Device Test Cases and Automation Roadmap](test-cases.en.md), section 1.3).

- **macOS / Linux:**

```bash
./gradlew :app:testFossDebugUnitTest
```

- **Windows PowerShell:**

```powershell
.\gradlew.bat :app:testFossDebugUnitTest
```

- `./gradlew test` runs the unit tests of every variant. The `gmsProd` and `lab` variants compile only with the private resources, so on a clean clone use `:app:testFossDebugUnitTest` or `:app:testGmsDevDebugUnitTest`:

```bash
./gradlew :app:testGmsDevDebugUnitTest
```

- **A single class (macOS / Linux):**

```bash
./gradlew :app:testFossDebugUnitTest --tests "me.blog.korn123.easydiary.utils.StringTranslationTest"
```

- **A single class (Windows PowerShell):**

```powershell
.\gradlew.bat :app:testFossDebugUnitTest --tests "me.blog.korn123.easydiary.utils.StringTranslationTest"
```

- **A single method:**

```bash
./gradlew :app:testFossDebugUnitTest --tests "me.blog.korn123.easydiary.utils.StringTranslationTest.checkMissingTranslations"
```

- Wrap the `--tests` filter in double quotes. A backtick method name with spaces works the same way (for example `--tests "me.blog.korn123.easydiary.utils.StreakUtilsTest.an entry of today counts today and the days before it"`).
- `StringTranslationTest` compares the keys in the 13 locale `strings.xml` files and fails when a key is missing from one of them. Run it after changing string resources.
- Result report: `app/build/reports/tests/testFossDebugUnitTest/index.html`; the XML results are under `app/build/test-results/testFossDebugUnitTest/`.
- Add `--rerun-tasks` to run a test that already passed again.

## 3. Instrumented tests (Instrumented Test / androidTest)

The instrumentation tests under `app/src/androidTest` need a device or emulator and are installed on a debug build. At the baseline there are 8 test classes and 36 `@Test` methods (9 files including the `PrefGuard` helper).

Preparation:

- Connect the device over USB debugging or join it over wireless debugging (section 5), unlock it and allow USB debugging.
- `adb devices` must list the target in the `device` state. With `unauthorized` or `offline`, the tests do not start.

- **Whole suite (macOS / Linux):**

```bash
adb devices
./gradlew :app:connectedFossDebugAndroidTest
```

- **Whole suite (Windows PowerShell):**

```powershell
adb devices
.\gradlew.bat :app:connectedFossDebugAndroidTest
```

- To run on the variant that merges the GMS source set, use `:app:connectedGmsDevDebugAndroidTest` (`gmsDevDebug` builds from a clean clone).
- **A single class (macOS / Linux):**

```bash
./gradlew :app:connectedFossDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=me.blog.korn123.easydiary.activities.DiaryMainActivityTest
```

- **A single class (Windows PowerShell, one line):**

```powershell
.\gradlew.bat :app:connectedFossDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=me.blog.korn123.easydiary.activities.DiaryMainActivityTest
```

- **A single method:** append `#method` to the class name. For example: `-Pandroid.testInstrumentationRunnerArguments.class=me.blog.korn123.easydiary.activities.DiaryMainActivityTest#mainScreen_startsAndStaysOpen`

Test classes (at the baseline, including the four suites from PR #569):

- `me.blog.korn123.commons.utils.FontUtilsTest` — localized font display names (2)
- `me.blog.korn123.easydiary.activities.DiaryCrudTest` — leave confirmation popup and diary CRUD (6). Runs on the device's user data; every row it creates is found and deleted by the unique title `ANDROIDTEST-DIARY-<uuid>`, and the SharedPreferences it changes are put back by `PrefGuard`. While a new-diary draft is present, the five tests that open the new diary writer are skipped with `assumeTrue`.
- `me.blog.korn123.easydiary.activities.DiaryMainActivityTest` — main screen launch smoke test (1)
- `me.blog.korn123.easydiary.extensions.MarkdownImageLoaderTest` — Markdown image loader no-crash (4)
- `me.blog.korn123.easydiary.helper.ZipHelperDecompressTest` — ZIP path safety (4)
- `me.blog.korn123.easydiary.settings.SettingEnumRestoreTest` — string-stored enum restore (6)
- `me.blog.korn123.easydiary.storage.BackupRestoreRoundTripTest` — Room and Gson backup/restore JSON round trip (5; read-only, never calls `importRoomData()`)
- `me.blog.korn123.easydiary.storage.StoragePermissionRemovalTest` — storage permission removal (8; assumes it runs on both an API 26 and an API 33+ device)
- `me.blog.korn123.easydiary.testutil.PrefGuard` — a helper, not a test class (0)

Test contents, TC mapping and data-safety rules are in sections 1.2, 1.3 and 4.1 of the [Device Test Cases and Automation Roadmap](test-cases.en.md).

## 4. R8 / ProGuard configuration analysis

The `release` build type turns on R8 shrinking and obfuscation (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`); the rules are in `app/proguard-rules.pro`.

- **R8 configuration analysis (macOS / Linux):**

```bash
./gradlew :app:analyzeGmsProdReleaseR8Config
```

- **R8 configuration analysis (Windows PowerShell):**

```powershell
.\gradlew.bat :app:analyzeGmsProdReleaseR8Config
```

- Task names follow the AGP `analyze<Variant>R8Config` pattern. On an environment without the private resources, such as a clean clone, run the `foss` variant:

```bash
./gradlew :app:analyzeFossReleaseR8Config
```

  With the `gmsProd` and `lab` private resources in place, `:app:analyzeLabReleaseR8Config` runs the same way.
- **Report path:** `app/build/reports/r8/r8-config-analyzer-gmsProdRelease.html` — the variant name goes into the file name, so it is `r8-config-analyzer-<variant>.html`.
  - Windows PowerShell: `start app\build\reports\r8\r8-config-analyzer-gmsProdRelease.html`
  - macOS: `open app/build/reports/r8/r8-config-analyzer-gmsProdRelease.html`
  - Linux: `xdg-open app/build/reports/r8/r8-config-analyzer-gmsProdRelease.html`
  - The report shows the Shrinking, Optimization and Obfuscation percentages and the impact of each `keep` rule (which rule holds back how many classes and members). Compare it before and after changing `app/proguard-rules.pro` (the issue #549 baseline was measured with this task too).
- **`mapping.txt`:** after a release build with `assembleGmsProdRelease` or `assembleLabRelease`, check the obfuscation result in `app/build/outputs/mapping/<variant>/mapping.txt` (for example `app/build/outputs/mapping/gmsProdRelease/mapping.txt`). Confirm that the Gson models (`Diary`, `PhotoUri`, `Location`, `Tag`, `DiaryTagLink`, `Alarm`, `DDay`, `ActionLog`, `CustomSymbol`), the enums persisted as strings (`ActionLogKey`, `DateTimeFormat`, `TimeFormatMode`, `DiaryMode`, `WeightChartMode`) and the `lab` Retrofit DTOs (`me.blog.korn123.easydiary.api.models.**`) keep their names and fields as the rules intend (manual TC-SMOKE-13).
- After changing an R8 rule or the release build, check the core smoke cases in section 2 of the [Device Test Cases](test-cases.en.md) on a real device.
- When the task fails because it cannot find `keys.xml` or the `ic_*` pictures, see the private-resource notes in section 1 and the troubleshooting section of the [Build Guide](build-guide.en.md).

## 5. ADB and wireless device debugging

ADB lives in `platform-tools` of the Android SDK (Windows `<SDK>\platform-tools\adb.exe`, macOS / Linux `<SDK>/platform-tools/adb`). Call it with the full path when it is not on PATH. Below, `<IP>:<port>` and `<SDK>` are placeholders; do not write your own device IP, port or SDK path into documents or commits.

- **Device list and state:**

```bash
adb devices
```

  The first column is the serial (for wireless, `<IP>:<port>`) and commands work only when the state is `device`. On `unauthorized`, allow USB debugging on the device; on `offline`, connect again.

- **Wireless debugging pairing (Android 11+):** in the device's Developer options → **Wireless debugging** → **Pair device with pairing code**, pair with the address and port shown there, then connect to the IP address and port on the Wireless debugging screen. The pairing port and the connection port are different.

```bash
adb pair <IP>:<pairing-port>
adb connect <IP>:<connection-port>
```

  When `adb pair` asks for the pairing code, enter the code shown on the device.

- **Disconnect:**

```bash
adb disconnect
adb disconnect <IP>:<port>
```

- **Pick a device with `-s` (when several are connected):** `<serial or IP:port>` is the first column of `adb devices`.

```bash
adb -s <serial or IP:port> <command>
```

  For example: `adb -s <IP>:<port> install -r <apk>`

- **Reinstall keeping app data (`-r`):**

```bash
adb install -r <apk>
adb -s <IP>:<port> install -r app/build/outputs/apk/lab/release/app-labRelease-<versionName>.apk
```

- **Build, install and launch at once:**
  - Windows PowerShell:

```powershell
.\gradlew.bat :app:installLabRelease; if ($?) { <SDK>\platform-tools\adb.exe -s <IP>:<port> shell am start -n me.blog.korn123.easydiary/me.blog.korn123.easydiary.activities.DiaryMainActivity.Brown }
```

  - macOS / Linux:

```bash
./gradlew :app:installLabRelease && adb -s <IP>:<port> shell am start -n me.blog.korn123.easydiary/me.blog.korn123.easydiary.activities.DiaryMainActivity.Brown
```

  - The component to launch, `me.blog.korn123.easydiary/me.blog.korn123.easydiary.activities.DiaryMainActivity.Brown`, is the `activity-alias` `.activities.DiaryMainActivity.Brown` in `app/src/main/AndroidManifest.xml` (target `.activities.DiaryMainActivityBrown`).
  - There are five launcher aliases (`.activities.DiaryMainActivity.EasyDiary`, `.Dark`, `.Green`, `.Brown`, `.Debug`), and the only one enabled in the manifest by default is `.activities.DiaryMainActivity.EasyDiary`. When the launcher icon is changed in the app, `Context.toggleLauncher()` (`extensions/Context.kt`) enables only the chosen alias. So write the alias that matches the launcher icon selected on the device (use `.EasyDiary` instead of `.Brown` if the icon was not changed). `DiaryMainActivity` itself is `exported="false"` and has no launcher intent-filter, so the app starts only through an alias.
  - A CI build made with `-PciBuild=true` has the application ID `me.blog.korn123.easydiary.ci.lab` and so on, so the component uses that ID too: `me.blog.korn123.easydiary.ci.lab/me.blog.korn123.easydiary.activities.DiaryMainActivity.Brown`.

- **Force-stop the app (cold-start check):**

```bash
adb -s <IP>:<port> shell am force-stop me.blog.korn123.easydiary
```

- **Read the app logs:**

```bash
adb logcat -c
adb -s <IP>:<port> logcat -s aaf-test aaf-t
adb -s <IP>:<port> shell pidof -s me.blog.korn123.easydiary
adb -s <IP>:<port> logcat --pid=<PID>
```

  - The app log tag is `aaf-test` (`AAF_TEST`, `helper/Constants.kt`), and some logs use `aaf-t`. `-s aaf-test aaf-t` shows only those tags.
  - To see every log of the app process, put the PID from `pidof -s me.blog.korn123.easydiary` into `logcat --pid=<PID>`. Crash stack traces come from here too.
  - Clear the buffer with `adb logcat -c` before reproducing.

## 6. Other useful commands

- **Release string sync** (the `release` group in `app/build.gradle.kts`, `me.blog.korn123.easydiary.utils.PrepareRelease`; depends on `compileFossDebugKotlin`, so it needs the Android SDK and JDK 21):

```bash
./gradlew :app:syncReleaseString
./gradlew :app:syncNewString
./gradlew :app:syncReleaseNote
./gradlew :app:prepareRelease
```

  - `syncReleaseString` — copies and replaces the latest release block from `values` into the other locale files
  - `syncNewString` — copies new keys into the other locale files
  - `syncReleaseNote` — writes `app/src/main/assets/RELEASE_*.txt` from the release strings in `strings.xml`
  - `prepareRelease` — runs the three above in order
  - When to use them and the release string format are in the [release-process skill](../.agents/skills/release-process/SKILL.md).

- **Clean the build:** `./gradlew clean` (the root `clean` task in `build.gradle.kts`)
- **Lint:** `app/build.gradle.kts` sets `lint { abortOnError = false; checkReleaseBuilds = false }`, so AGP's default lint tasks (`./gradlew :app:lintFossDebug` and so on) report warnings and errors without failing the build.
- **ktlint:** there is no Gradle task or CI check. The ktlint settings in `.editorconfig` are used only in the IDE through Android Studio's `ktlint-intellij-plugin` (Ruleset 1.8.0).
- **Git and pull requests:** pull requests target `develop`, not `master` ([CONTRIBUTING.md](../CONTRIBUTING.md)).

```bash
git fetch origin
git switch -c docs/<topic> origin/develop
git push -u origin docs/<topic>
gh pr create --base develop --title "<title>" --body-file <body file>
```

- **Switch variant:** **Build → Select Build Variant** in Android Studio

## 7. Related documents

- [Build Guide](build-guide.en.md) — requirements, the four flavors and their icon scope, signing, builds and tests, CI, the Room schema workflow, troubleshooting
- [Device Test Cases and Automation Roadmap](test-cases.en.md) — TC numbering, the 13 core smoke cases, the `androidTest` inventory and roadmap
- [Architecture and Compose Component Overview](architecture.en.md) — source sets and flavors, package structure, Compose components
- [Android Version History and Easy Diary Compatibility](android-version-history.en.md) — `minSdk` / `targetSdk` history and API-level branches
- [Image Processing Rules](image-processing.en.md) — custom symbol and attached photo resolution, crop, EXIF, formats
- [Settings manual](manual/settings/README.en.md) — the Settings tabs
- [FAQ](faq/faq_en.md)
- [ADR and Diagram Guide](adr/README.en.md) · [Model ERD](diagrams/models/erd.md)
- [AGENTS.md](../AGENTS.md) — the map of where each rule lives
- [CONTRIBUTING.md](../CONTRIBUTING.md) — contribution rules, the `develop` pull-request target, the 13 locales, tests
- [GEMINI.md](../GEMINI.md) — coding rules for AI agents
- [release-process skill](../.agents/skills/release-process/SKILL.md) (Korean) — release checklist
- [flavor-build-verification skill](../.agents/skills/flavor-build-verification/SKILL.md) — build verification across all flavors

---

**[한국어로 보기 →](developer-commands.ko.md)**
