# Build Guide

**English** · [한국어](build-guide.ko.md)

This is the repository's source of truth for building the app: it takes you from a fresh clone to an installable APK. The FOSS build and the `gmsDev` build for developing and checking the Google features need nothing but Android Studio — `foss` and `gmsDev` share fifteen license-free 2D flat vector weather symbols from `app/src/weatherCommon/res`. Only `gmsProd`, the build published on Google Play, and the local `lab` flavor also need the Flaticon weather icons and symbol pictures that are not in the repository.

Contribution rules, the pull-request target and the version-bump rule are in [CONTRIBUTING.md](../CONTRIBUTING.md); the coding rules an AI agent follows are in [GEMINI.md](../GEMINI.md).

## Requirements

| | |
| --- | --- |
| Android Studio | Current stable, with the Android SDK for **API 37** |
| JDK | **21** (`sourceCompatibility`/`targetCompatibility` and `jvmTarget` are 21) |
| Gradle | The wrapper in the repository (Gradle 9.6.0) |
| Android Gradle Plugin | 9.4.1 (declared in `gradle/libs.versions.toml`) |
| Kotlin / KSP / Hilt | Kotlin 2.4.21, KSP 2.3.6, Hilt 2.60.1 |
| `minSdk` / `targetSdk` | 26 (Android 8.0) / 37 |

Open the project root (`aaf-easydiary/`) in Android Studio and let it sync. `compileSdk` and `targetSdk` both come from `appCompileSdk = 37` in `app/build.gradle.kts`.

## Build variants

Four product flavors are defined in `app/build.gradle.kts`; the flavor dimension is `mode`:

| Flavor | Google libraries | Purpose |
| --- | --- | --- |
| `gmsProd` | Yes | What is published to Google Play and GitHub Releases; all nine symbol categories |
| `gmsDev` | Yes | For developing and checking the Google features; weather 15 and tasks 4 — 19 symbols |
| `foss` | No | What F-Droid builds; no Google Drive, no calendar sync; weather 15 and tasks 4 — 19 symbols |
| `lab` | Yes | A scratch flavor that reuses `gmsProd`'s code and resources; not published |

Each flavor has `debug` and `release` build types, so the variants are `gmsProdRelease`, `fossRelease`, and so on. Release builds enable R8 (`isMinifyEnabled`) and resource shrinking, and are named `app-<variant>-<versionName>.apk`. The version lives in `versionCode` and `versionName` in `defaultConfig` of `app/build.gradle.kts`. Both are kept as literals there because F-Droid's `checkupdates` bot reads them, and they are set with the release rather than in a feature pull request — see [CONTRIBUTING.md](../CONTRIBUTING.md). The per-version "What's New" F-Droid shows is written in the same release as `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt` (500 characters at most per file); [CONTRIBUTING.md](../CONTRIBUTING.md) describes the format and the locale list under the F-Droid "What's New" changelogs heading.

### Symbol and icon scope

The symbol artwork differs by flavor, because the two files involved live in each flavor's source set: `FlavorUtils.sequenceToSymbolResourceId()`, which turns a symbol number into a drawable, and `res/values/arrays_symbol.xml`, which builds the categories of the symbol picker. The labels of the Weather and Task symbols are shared by every flavor and come from the `symbol_*` strings in `app/src/main/res/values*/strings.xml` through `CommonSymbolItems`, while the Emotion, Daily, Food, Leisure and Landscape labels of `gmsProd` and `lab` come from the `symbol_emotion_*`, `symbol_daily_*`, `symbol_food_*`, `symbol_leisure_*` and `symbol_landscape_*` strings in `app/src/gmsProd/res/values*/strings.xml` through `GmsProdSymbolItems`. Only the `symbol` and `flag` categories remain in the `gmsProd` and `lab` `arrays_symbol.xml`. `foss` and `gmsDev` have no `arrays_symbol.xml` of their own. `foss` and `gmsDev` share their fifteen weather vectors from the `app/src/weatherCommon/res` source set, while `gmsProd` and `lab` keep the existing Flaticon weather icons.

| | `gmsProd`, `lab` | `gmsDev` | `foss` |
| --- | --- | --- | --- |
| Symbol categories | All nine | Weather and tasks | Weather and tasks |
| Symbol pictures | 297 | 19 | 19 |
| Pictures in the repository | 5 (the four task icons, `logo_google_calendar`) | 19 (weather 15, tasks 4) | 19 (weather 15, tasks 4) |
| Pictures you must supply | 292 | None | None |

The 297 pictures of `gmsProd` break down as weather 15 (including three temperature and two dust icons), emotion 53, daily 43, food 32, leisure 37, landscape 15, symbol 24, flag 74 and tasks 4. 292 of them have to sit in `app/src/gmsProd/res/drawable/`, a folder that the `app/src/gmsProd/res/drawable/ic_*` line of `.gitignore` excludes, so a fresh clone cannot compile `gmsProd` or `lab`.

`gmsDev` uses weather 15 and tasks 4 of that list — 19 in all. The fifteen weather symbols are license-free 2D flat vector XML in `app/src/weatherCommon/res/drawable/` and the four task symbols are committed under `app/src/main/res/drawable-*dpi/`, so everything is in the repository and there is nothing to supply. `app/src/gmsDev/res/values/keys.xml` is committed too, so the flavor builds from a fresh clone. Its symbol picker shows the weather and tasks categories only; the Google code behind it is the same as `gmsProd`'s. Delete any icon files left over in `app/src/gmsDev/res/drawable/` from before — they collide with the same-named vectors in `weatherCommon` and fail the build with a duplicate resource error.

`foss` uses weather 15 and tasks 4 as well. Its fifteen weather symbols are the same 2D flat vector XML in `app/src/weatherCommon/res/drawable/` as `gmsDev`'s (they replace the fifteen weather PNGs that used to sit under `app/src/foss/res/drawable-*dpi`), and the four task symbols live in `app/src/main`, so there is nothing to supply.

## Signing

Both build types use one signing config that reads two properties from `local.properties` in the project root (the file is git-ignored, so create it):

```properties
storeFile=/absolute/path/to/your-signing-key.jks
storePassword=your-keystore-password
```

The key alias is fixed to `android` and the key password is read from the same `storePassword` value, so a keystore made with the Android Studio wizard's defaults works as is. If you do not have a key, generate one per [the Android documentation](https://developer.android.com/studio/publish/app-signing#generate-key).

Without `local.properties` the config falls back to a keystore file named `dummy.jks`, which the repository does not contain, so sign with your own key: a release APK signed with a different key than the published app will not install over it. The one build that needs no keystore is the [FOSS Release CI](#continuous-integration), which passes `-PciBuild=true` and is signed with the debug key instead.

## Building the FOSS flavor

Nothing else is needed:

```bash
./gradlew assembleFossRelease
```

The APK lands in `app/build/outputs/apk/foss/release/`. On Windows use `gradlew.bat`.

Things to expect in this flavor:

* Google Drive backup and the Google Calendar schedule are absent, and a schedule of either type arriving from a restored backup is switched off with a notification.
* The symbol picker has only the weather and tasks categories (weather 15 and tasks 4 symbols), because the emoji symbol arrays live in the `gmsProd` resources.
* The scheduled-work notification strings and screens that depend on Google libraries are the same; only the Google-backed paths are missing.

## Building the GMS flavor

There are two GMS flavors. `gmsDev` builds from the repository as it is; `gmsProd` needs the preparation below; and `lab` reuses `gmsProd`'s code and resources, so it needs what `gmsProd` needs.

### 1. An OAuth client ID

`gmsProd` needs `app/src/gmsProd/res/values/keys.xml`, which is git-ignored.

```xml
<!-- app/src/gmsProd/res/values/keys.xml -->
<resources>
    <string name="oauth_request_id_token">YOUR_CLIENT_ID.apps.googleusercontent.com</string>
</resources>
```

Create the OAuth 2.0 client in the [Google Cloud console](https://console.cloud.google.com/), enable the **Google Drive API**, and register the package name and your signing certificate's SHA-1 as an Android client.

`gmsDev` already has a file of that name in the repository (`app/src/gmsDev/res/values/keys.xml`, the developer's own client ID). To check sign-in with your own certificate, replace the value with your client ID and leave the changed file out of your commits.

### 2. Ten weather icons for `gmsProd`

`gmsProd` and `lab` draw weather from ten vector icons that come from the Flaticon pack ["weather-set-2"](https://www.flaticon.com/packs/weather-set-2). (`foss` and `gmsDev` do not use this pack; they use the fifteen 2D flat vectors in `weatherCommon`.) Download the pack, then in Android Studio choose **File → New → Vector Asset** for each SVG, set the resource directory to `gmsProd`, and name them as follows:

| SVG | Resource |
| --- | --- |
| `clouds-and-sun.svg` | `ic_clouds_and_sun.xml` |
| `umbrella-1.svg` | `ic_umbrella_1.xml` |
| `sunny.svg` | `ic_sunny.xml` |
| `stars-2.svg` | `ic_stars_2.xml` |
| `snowing.svg` | `ic_snowing.xml` |
| `raindrops.svg` | `ic_raindrops.xml` |
| `rainbow.svg` | `ic_rainbow.xml` |
| `night-rain.svg` | `ic_night_rain.xml` |
| `moon-9.svg` | `ic_moon_9.xml` |
| `bolt.svg` | `ic_bolt.xml` |

These drawables are git-ignored (`app/src/gmsProd/res/drawable/ic_*`). `gmsDev` does not take them: its weather vectors are already committed under `app/src/weatherCommon/res`. Remove any same-named files left in `app/src/gmsDev/res/drawable/` — they collide with the shared vectors and fail the build with a duplicate resource error.

### 3. The rest of the `gmsProd` icons

`gmsProd` and `lab` need more than the ten above, all in `app/src/gmsProd/res/drawable/`:

* Three temperature icons (`ic_temperature`, `ic_temperature_1`, `ic_temperature_2`) and two dust icons (`ic_dust`, `ic_dust_storm`) — all five sit in the weather array of `gmsProd` and `lab`, and `foss` and `gmsDev` draw the same five from the `weatherCommon` vectors.
* 277 emoji, symbol and flag files such as `ic_001_happy` and `ic_243_canada`, named after the symbol's sequence number. Their artwork comes from the Flaticon packs credited in `THIRDPARTY.md` (emoji-17, linear-color-emoticons, food-and-drink-9, landscapes-collection, daily-routine-objects-actions-3, international-flags).
* `ic_drive` and `ic_server`, which the dashboard's backup cards (`app/src/gmsProd/res/layout/page_dashboard_backup_drive.xml` and `page_dashboard_backup_local.xml`) use. Only `gmsProd` and `lab` draw them; `gmsDev` and `foss` state the same backups without an icon.

Every file name is listed in `sequenceToSymbolResourceId()` of `app/src/gmsProd/java/me/blog/korn123/commons/utils/FlavorUtils.kt`; the Emotion, Daily, Food, Leisure and Landscape label lists in `GmsProdSymbolItems.kt` with their `gmsProd` `strings.xml`, and the `symbol` and `flag` array names and order in `app/src/gmsProd/res/values/arrays_symbol.xml`, say which symbol each file belongs to.

Unless you need a build identical to the published app, you can develop against `gmsDev` without filling these in; the Google code is the same in both flavors.

### 4. Build it

```bash
./gradlew assembleGmsDevDebug
```

The `gmsProd` release is built with:

```bash
./gradlew assembleGmsProdRelease
```

The APKs land in `app/build/outputs/apk/gmsDev/debug/` and `app/build/outputs/apk/gmsProd/release/`. In Android Studio, pick the variant in **Build → Select Build Variant** and run.

## Tests

Unit tests live in `app/src/test`:

```bash
./gradlew test
```

They cover the logic that is worth pinning down without a device: tag name rules and tag share arithmetic, streak calculation, the writing-time, symbol and tag statistics, the time-zone handling of all-day entries, clickable links, the draft auto-save, the diary encryption helpers (AES-GCM and the read-only jasypt compatibility path), PDF export and postcard photos, the ZIP helpers (archive classification and the Keystore envelope for scheduled backup passwords), and a check that no string is missing from any locale. Instrumented tests in `app/src/androidTest` need a device or emulator.

## Continuous integration

`.github/workflows/foss-release-ci.yml` builds `./gradlew assembleFossRelease -PciBuild=true` on JDK 21 for pull requests against `develop` that change a file the build reads, and uploads the APK as a build artifact, so a pull request can be checked without installing the SDK. A pull request whose changed files all fall under the workflow's `paths-ignore` list — documentation, agent skills, store metadata and images — starts no run; use *FOSS Release CI* → *Run workflow* from Actions when one is wanted anyway. `-PciBuild=true` signs with the debug key when no keystore is present and adds `.ci.foss` to the application ID and `-ci.foss` to the version name for `fossRelease` (`.ci.gms` and `-ci.gms` for `gmsProdRelease`), so the artifact installs beside a Google Play build of the app.

## The Room schema

Room exports its schema to `app/schemas/me.blog.korn123.easydiary.data.local.AppDatabase/` (`ksp { arg("room.schemaLocation", …) }`). `1.json` … `11.json` are committed; the database is at version 11.

When you change an entity:

1. edit the entity,
2. build, so KSP writes the new `N.json`,
3. write the migration in `data/local/Migrations.kt`,
4. register it with `addMigrations(...)` in `data/local/di/DatabaseModule.kt`,
5. commit the entity, the new schema JSON and the migration together.

The committed schema files are what a reviewer compares between versions, so a missing JSON is a missing record of the change.

## Troubleshooting

| Symptom | Cause |
| --- | --- |
| `keys.xml` unresolved in a GMS build | The git-ignored `app/src/gmsProd/res/values/keys.xml` is missing — see above |
| `ic_sunny.xml` unresolved in a `gmsProd` build | The ten weather icons are missing from `app/src/gmsProd/res/drawable/` (`foss` and `gmsDev` carry theirs in `weatherCommon`) |
| `Duplicate resources` (`ic_sunny`) in a `gmsDev` build | Icon files left in `app/src/gmsDev/res/drawable/` collide with the shared `weatherCommon` vectors — delete them |
| Symbol pictures such as `ic_001_happy` unresolved in a `gmsProd` build | The emoji, flag and temperature pictures are missing; `gmsProd` needs 292 — see above |
| `ic_drive` / `ic_server` unresolved in a `gmsProd` build | The two icons that the dashboard layout uses are missing |
| Release APK will not install over the published app | Different signing key (yours), or a FOSS build over a Play build |
| `Unsupported class file major version` | Wrong JDK; the project needs 21 |
| Google sign-in fails at runtime | The OAuth client's package name or SHA-1 does not match the certificate you built with |
| Room schema error after an entity change | The migration or the exported schema is missing for the new version |

---

**[한국어로 보기 →](build-guide.ko.md)**
