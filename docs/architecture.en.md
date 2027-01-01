# Architecture and Compose Component Overview

**English** · [한국어](architecture.ko.md)

This document is the source of truth (SSOT) for how the app is put together: its source sets and flavors, package layout, Jetpack Compose components and the present split between XML layouts and Compose.

- **Baseline:** `origin/develop` at [`42020b0ec98066339f5504f1a77deea4f93bbd16`](https://github.com/hanjoongcho/aaf-easydiary/commit/42020b0ec98066339f5504f1a77deea4f93bbd16) (2027-01-01, PR #616–#625 documentation sync commit).
- **How it was compiled:** every package directory and every `@Composable` declaration under `app/src/{main,foss,gms,gmsProd,gmsDev,lab,dummy}/java` was scanned from that commit; flavor wiring comes from `app/build.gradle.kts` and the manifests. Counts are of files (`.kt`), not classes.
- **Related documents:** [ADR-0002 — Room and Repository layer](adr/0002-use-room-and-repository-pattern.en.md), [Model ERD](diagrams/models/erd.md), [Data layer flow (Korean)](diagrams/helper/EasyDiaryDbHelper.ko.md), [Build guide](build-guide.en.md).

## Contents

- [1. Source Sets and Flavors](#1-source-sets-and-flavors)
- [2. Package Structure](#2-package-structure)
- [3. Jetpack Compose Components](#3-jetpack-compose-components)
  - [3.1 Theme and Common UI](#31-theme-and-common-ui)
  - [3.2 Main Screen](#32-main-screen)
  - [3.3 D-Day and Writing Streak Cards](#33-d-day-and-writing-streak-cards)
  - [3.4 Settings](#34-settings)
  - [3.5 Developer Mode](#35-developer-mode)
  - [3.6 Other Compose Screens and Charts](#36-other-compose-screens-and-charts)
- [4. XML and Compose Hybrid Status](#4-xml-and-compose-hybrid-status)
- [5. Scan Counts and Verification](#5-scan-counts-and-verification)

## 1. Source Sets and Flavors

`settings.gradle.kts` includes a single module, `:app`. The product flavor dimension is `mode` with four flavors (`gmsProd`, `gmsDev`, `foss`, `lab`) and two build types (`debug`, `release`). A flavor combines its own source set with `src/main` and, depending on the flavor, `src/gms` / `src/dummy` as declared in `android { sourceSets { ... } }` of `app/build.gradle.kts`. `foss` and `gmsDev` also add the `src/weatherCommon/res` source set, fifteen shared 2D flat vector weather symbols.

```mermaid
flowchart TB
    subgraph FLAVORS["Product flavors (flavorDimensions = mode)"]
        gmsProd["gmsProd<br/>Google Play · GitHub Releases"]
        gmsDev["gmsDev<br/>Google features development"]
        foss["foss<br/>F-Droid"]
        lab["lab<br/>local scratch · not published"]
    end

    subgraph SETS["Source sets under app/src"]
        main["main<br/>358 .kt — shared code and resources"]
        gms["gms<br/>12 .kt — Google Drive, calendar sync, backup services"]
        gmsProdSS["gmsProd<br/>2 .kt + res — full symbol scope"]
        gmsDevSS["gmsDev<br/>1 .kt + res — weather and task symbols"]
        fossSS["foss<br/>6 .kt + res — FOSS implementations"]
        commonSS["weatherCommon<br/>0 .kt + res — 15 shared 2D flat vector weather symbols"]
        labSS["lab<br/>4 .kt — GitHub sync API (Retrofit)"]
        dummy["dummy<br/>1 .kt — no-op markdown sync stubs"]
    end

    gmsProd --> main
    gmsProd --> gms
    gmsProd --> gmsProdSS
    gmsProd --> dummy

    gmsDev --> main
    gmsDev --> gms
    gmsDev --> gmsDevSS
    gmsDev --> commonSS
    gmsDev --> dummy

    foss --> main
    foss --> fossSS
    foss --> commonSS
    foss --> dummy

    lab --> main
    lab --> gms
    lab --> gmsProdSS
    lab --> labSS
```

| Flavor | Google libraries | BuildConfig | Manifest | Source sets | Purpose |
| --- | --- | --- | --- | --- | --- |
| `gmsProd` | Yes | `IS_FOSS=false`, `IS_LAB=false` | `src/gms/AndroidManifest.xml` | `main` + `gms` + `gmsProd` + `dummy` | Published on Google Play and GitHub Releases; all nine symbol categories (the artwork is supplied privately). With `-PciBuild=true` the package becomes `.ci.gms` so it can sit beside the release build |
| `gmsDev` | Yes | `IS_FOSS=false`, `IS_LAB=false` | `src/gms/AndroidManifest.xml` | `main` + `gms` + `gmsDev` + `weatherCommon` + `dummy` | For developing and checking the Google features; weather (15 shared 2D flat vectors) and task symbols, 19 in all |
| `foss` | No | `IS_FOSS=true`, `IS_LAB=false` | `src/foss/AndroidManifest.xml` | `main` + `foss` + `weatherCommon` + `dummy` | Built by F-Droid; no Google Drive and no calendar sync; weather (15 shared 2D flat vectors) and task symbols, 19 in all. With `-PciBuild=true` the package becomes `.ci.foss` |
| `lab` | Yes | `IS_FOSS=false`, `IS_LAB=true` | `src/gms/AndroidManifest.xml` | `main` + `gms` + `gmsProd` + `lab` + `gmsProd` res | Local scratch flavor, not published; reuses `gmsProd`'s code and resources and adds the GitHub sync API used by the dev console |

| Source set | .kt files | Contents |
| --- | --- | --- |
| `main` | 358 | Shared code and resources: `activities`, `fragments`, `presentation/**`, `data/**`, `domain/**`, `helper`, `utils`, `extensions`, `views`, `adapters`, `dialogs`, `widgets`, `services`, `receivers`, `workers`, `enums`, `interfaces`, `chart`, `di`; `res/` holds 80 layout XML files in `res/layout` (12 more in `res/layout-land`; 221 XML files in total) |
| `foss` | 6 | `commons/utils/FlavorUtils.kt`, `activities/SettingsActivity.kt` (6 settings pages), `extensions/ActivityFoss.kt` (no-op review flow), `helper/AlarmWorkExecutor.kt`, `presentation/dev/DevActivity.kt`, `services/NotificationService.kt`; `res/` has the committed `keys.xml`; its weather vectors are shared from `weatherCommon` |
| `gms` | 12 | `activities/SettingsActivity.kt` (7 pages, including Google Drive), `extensions/ActivityGms.kt`, `fragments/SettingsGMSBackupFragment.kt`, `helper/AlarmWorkExecutor.kt`, `helper/DriveServiceHelper.kt`, `helper/GoogleAuthManager.kt`, `presentation/dev/DevActivity.kt`, `services/BackupPhotoService.kt`, `services/CalendarSyncService.kt`, `services/FullBackupService.kt`, `services/RecoverPhotoService.kt`, `services/NotificationService.kt`; adds four services to the manifest |
| `gmsProd` | 2 | `commons/utils/FlavorUtils.kt` (full symbol mapping) and `helper/GmsProdSymbolItems.kt` (the Emotion, Daily, Food, Leisure, Landscape, Symbol and Flag symbol items); `res/` has `strings.xml` for 13 locales (the labels of all nine categories — 297 symbols, 11 of them with an empty label — plus the empty `0|Not selected` symbol), `color_picker_circle.xml` and two dashboard backup page layouts. The per-flavor `arrays_symbol.xml` files are gone from the repository |
| `gmsDev` | 1 | `commons/utils/FlavorUtils.kt` (weather and task symbols only); `res/` has the committed `keys.xml`; its weather vectors are shared from `weatherCommon` |
| `weatherCommon` | 0 | res-only source set: fifteen license-free 2D flat vector weather symbols (`res/drawable/`). Only `foss` and `gmsDev` add it; `gmsProd` and `lab` keep their existing ten Flaticon weather icons |
| `lab` | 4 | `api/models/CommitRequest.kt`, `api/models/Contents.kt`, `api/services/GitHubRepos.kt`, `extensions/ActivityLab.kt` (markdown sync to GitHub) |
| `dummy` | 1 | `extensions/ActivityDummy.kt` — no-op `pushMarkDown` / `syncMarkDown` for flavors other than `lab` |

Release builds enable R8 (`isMinifyEnabled`) and resource shrinking, and are signed with the `config` signing config from `local.properties` (or debug signing during a `-PciBuild=true` build without a keystore). The code is layered as follows — the dependency direction is Presentation → Domain → Data, with the platform packages (`services`, `receivers`, `workers`, `widgets`) and the shared support packages beside it:

```mermaid
flowchart TB
    subgraph PRES["Presentation"]
        HOST["activities/ · fragments/<br/>XML Activities and Fragments"]
        COMPOSE["presentation/**<br/>Compose screens · components · theme"]
        VM["presentation/**/*ViewModel<br/>@HiltViewModel + ViewModels"]
    end

    subgraph DOMAIN["Domain — pure Kotlin, no UseCase layer"]
        MODEL["domain/model<br/>21 files — Diary, Tag, Alarm, DDay, CustomSymbol"]
        REPO_IF["domain/repository<br/>6 interfaces — DiaryRepository, TagRepository, ..."]
    end

    subgraph DATA["Data"]
        REPO_IMPL["data/repository<br/>6 *RepositoryImpl"]
        DS["data/datasource · data/local/datasource · data/remote/datasource"]
        ROOM["data/local — Room AppDatabase v11<br/>dao · entity · mapper · relations · Migrations"]
    end

    subgraph SUPPORT["Platform and support"]
        SERVICES["services/ · receivers/ · workers/ · widgets/"]
        HELPER["helper/ · utils/ · extensions/<br/>Config · EasyDiaryApplication · ZipHelper · ..."]
        OTHER["views/ · adapters/ · dialogs/ · enums/ · interfaces/ · chart/"]
    end

    HOST --> COMPOSE
    HOST --> VM
    COMPOSE --> VM
    VM --> REPO_IF
    REPO_IF -. "@Binds RepositoryModule" .-> REPO_IMPL
    REPO_IMPL --> DS
    DS --> ROOM
    SERVICES --> REPO_IF
    SERVICES --> HELPER
    HOST --> HELPER
    COMPOSE --> HELPER
    HOST --> OTHER
```

## 2. Package Structure

The app has a single source root, `me.blog.korn123.easydiary` (72 package directories in `main`), plus `me.blog.korn123.commons.utils` that exists only in the flavor source sets (`gmsProd`, `gmsDev`, `foss` — one `FlavorUtils.kt` each) and `lab`'s `me.blog.korn123.easydiary.api` (`api.models` 2 files, `api.services` 1 file). Across all app source sets there are 75 package directories and 384 `.kt` files (358 in `main`, 26 in flavors).

| Package | .kt files | Role | Representative classes / entry points |
| --- | --- | --- | --- |
| `me.blog.korn123.commons.utils` | 3 (flavors only) | Flavor-specific symbol mapping and weather view rendering | `FlavorUtils` (one per `gmsProd`, `gmsDev`, `foss`) |
| `me.blog.korn123.easydiary.activities` | 20 | XML-based and hybrid Activities, launcher preset subclasses, settings base | `DiaryMainActivity` (`DiaryMainActivityEasyDiary` / `Dark` / `Green` / `Brown` / `Debug`), `DiaryReadingActivity`, `DiaryEditingActivity`, `DiaryWritingActivity`, `DashboardActivity`, `GalleryActivity`, `StatisticsActivity`, `CustomizationActivity`, `PostcardActivity`, `PostcardViewerActivity`, `BaseSettingsActivity`, `BaseSimpleActivity`, `EasyDiaryActivity`, `ToolbarControlBaseActivity`, `BaseDiaryEditingActivity` |
| `me.blog.korn123.easydiary.adapters` | 15 | RecyclerView and ViewPager2 adapters (some rows host a `ComposeView`) | `DiaryMainItemAdapter`, `DiaryDashboardItemAdapter`, `DashboardBackupPagerAdapter`, `DashboardChartPagerAdapter`, `DashboardRankPagerAdapter`, `DotIndicatorPager2Adapter` |
| `me.blog.korn123.easydiary.chart` | 1 | Base class for the statistics host | `ChartBase` |
| `me.blog.korn123.easydiary.data` | 42 | Data layer (see the sub-package table below) | `data/repository`, `data/local`, `data/remote`, `data/datasource` |
| `me.blog.korn123.easydiary.di` | 2 | Hilt modules for repositories and dispatchers | `RepositoryModule`, `CoroutineModule` |
| `me.blog.korn123.easydiary.dialogs` | 4 | XML `AlertDialog`-style dialogs | `ColorPickerDialog`, `LineColorPickerDialog`, `WhatsNewDialog`, `Release` |
| `me.blog.korn123.easydiary.domain` | 29 | Domain layer (models and repository interfaces) | `domain/model`, `domain/repository` |
| `me.blog.korn123.easydiary.enums` | 9 | Enumerations used across the app | `DialogMode`, `DiaryMode`, `ExportOption`, `DateTimeFormat`, `Launcher`, `GridSpanMode` |
| `me.blog.korn123.easydiary.extensions` | 26 | Kotlin extension functions and properties for Android types | `Context.kt` (repository accessors, `config`), `Activity.kt`, `Fragment.kt`, `Diary.kt`, `DiaryPdfExport.kt`, `TextView.kt`, `View.kt` |
| `me.blog.korn123.easydiary.fragments` | 17 | Dashboard and settings fragments, mostly XML shells with a `ComposeView` | `SettingsBasicFragment`, `SettingsFontFragment`, `SettingsLockFragment`, `SettingsLocalBackupFragment`, `SettingsScheduleFragment`, `SettingsAppInfoFragment`, `DDayFragment`, `DailySymbolFragment`, `PhotoHighlightFragment`, `DiaryFragment`, `WritingStreakFragment`, `SymbolBarChartFragment`, `TagHorizontalBarChartFragment`, `WeightLineChartFragment`, `WritingBarChartFragment` |
| `me.blog.korn123.easydiary.helper` | 20 | Application-wide helpers, configuration, constants, archive utilities | `EasyDiaryApplication` (`@HiltAndroidApp`), `Config`, `Constants`, `ZipHelper`, `ZipCentralDirectory`, `PhotoHighlightManager`, `TransitionHelper`, `ShakeDetector`, `CommonSymbolItems`, `TtfFontFiles`, `FontSizeSpMath` |
| `me.blog.korn123.easydiary.interfaces` | 1 | Callback interface | `LineColorPickerListener` |
| `me.blog.korn123.easydiary.presentation` | 124 | Presentation layer: Compose screens, components, theme and ViewModels (see below) | `presentation/main`, `presentation/components`, `presentation/settings`, `presentation/statistics`, ... |
| `me.blog.korn123.easydiary.receivers` | 3 | Broadcast receivers | `AlarmReceiver`, `BootCompletedReceiver`, `ExactAlarmPermissionReceiver` |
| `me.blog.korn123.easydiary.services` | 2 | Notification base and home-widget service | `BaseNotificationService`, `DiaryMainWidgetService` |
| `me.blog.korn123.easydiary.utils` | 21 | Utilities for dates, PDF, encryption, photos, streaks | `DateUtils`, `DiaryPdfExporter`, `JasyptUtils`, `BiometricUtils`, `PhotoHighlightUtils`, `StreakUtils`, `ExternalBackupFolder` |
| `me.blog.korn123.easydiary.views` | 17 | Custom XML views | `FastScrollRecyclerView`, `SketchpadView`, `ColorPickerSquare`, `FixedCardView`, `SymbolTabStrip`, `MyTextView` |
| `me.blog.korn123.easydiary.widgets` | 2 | Home-screen widget built with `RemoteViews` (not Compose) | `DiaryMainWidget`, `DiaryMainWidgetFactory` |
| `me.blog.korn123.easydiary.workers` | 3 | WorkManager workers for full backup and recovery | `FullBackupWorker`, `FullRecoveryWorker`, `BackupOperations` |

**Data layer (`me.blog.korn123.easydiary.data.*`)**

| Package | .kt files | Role | Representative classes |
| --- | --- | --- | --- |
| `data.datasource` | 4 | Data source interfaces and the `@LocalDataSource` / `@RemoteDataSource` qualifiers | `DiaryDataSource`, `AlarmDataSource`, `DDayDataSource`, `ActionLogDataSource` |
| `data.local` | 3 | Room database definition, type converters, migrations | `AppDatabase` (version 11, 8 entities), `Converters`, `Migrations` (`MIGRATION_1_2` … `MIGRATION_10_11`) |
| `data.local.dao` | 7 | Room DAOs | `DiaryDao`, `AlarmDao`, `DDayDao`, `ActionLogDao`, `TagDao`, `CustomSymbolDao`, `TagNameOutcome` |
| `data.local.datasource` | 4 | Local data source implementations | `DiaryLocalDataSourceImpl`, `AlarmLocalDataSourceImpl`, `DDayLocalDataSourceImpl`, `ActionLogLocalDataSourceImpl` |
| `data.local.di` | 1 | Hilt module providing `AppDatabase` and DAOs | `DatabaseModule` |
| `data.local.entity` | 8 | Room entities | `DiaryEntity`, `PhotoUriEntity`, `AlarmEntity`, `ActionLogEntity`, `DDayEntity`, `TagEntity`, `DiaryTagCrossRefEntity`, `CustomSymbolEntity` |
| `data.local.mapper` | 1 | Entity ↔ domain model mapping | `RoomMapper` |
| `data.local.relations` | 3 | Room relation query results | `DiaryWithPhotos`, `TagWithCountRow`, `DiaryCalendarRow` |
| `data.remote.datasource` | 4 | Remote data source stubs (return empty results) | `DiaryRemoteDataSourceImpl`, `AlarmRemoteDataSourceImpl`, `DDayRemoteDataSourceImpl`, `ActionLogRemoteDataSourceImpl` |
| `data.remote.di` | 1 | Hilt bindings for the remote stubs | `RemoteModule` |
| `data.repository` | 6 | Repository implementations | `DiaryRepositoryImpl`, `AlarmRepositoryImpl`, `DDayRepositoryImpl`, `ActionLogRepositoryImpl`, `TagRepositoryImpl`, `CustomSymbolRepositoryImpl` |

**Domain layer (`me.blog.korn123.easydiary.domain.*`)**

| Package | .kt files | Role | Representative classes |
| --- | --- | --- | --- |
| `domain.model` | 23 | Pure Kotlin domain models | `Diary`, `DiarySymbol`, `Tag`, `Alarm`, `DDay`, `CustomSymbol`, `ActionLog`, `PhotoUri`, `AttachedPhotoCrop`, `CustomSymbolPhotoCrop`, `WeightStatistics`, `WritingTimeStatistics`, `SymbolStatistics`, `TagStatistics`, `SketchStroke`, `SketchHistory`, `DiaryPdfSnapshot` |
| `domain.repository` | 6 | Repository interfaces injected into ViewModels | `DiaryRepository`, `AlarmRepository`, `DDayRepository`, `ActionLogRepository`, `TagRepository`, `CustomSymbolRepository` |

**Presentation layer (`me.blog.korn123.easydiary.presentation.*`)**

| Package | .kt files | Role | Representative classes |
| --- | --- | --- | --- |
| `presentation.alarm` | 1 | Schedule ViewModel shared by settings | `AlarmViewModel` |
| `presentation.base` | 1 | Base class for Compose-only screens | `EasyDiaryComposeBaseActivity` |
| `presentation.calendar` | 4 | Compose calendar and selected-date events | `CalendarActivity`, `CalendarContent`, `CalendarViewModel`, `SelectedDateEventsActivity` |
| `presentation.components` | 13 | Shared Compose components (see 3.1) | `EasyDiaryAlertDialog`, `EasyDiaryActionBar`, `EasyDiaryOutlinedTextField`, `EasyDiaryTextField`, `FloatingSearchBar`, `TagChip`, `ZoomableImage`, `LoadingScreen` |
| `presentation.dday` | 2 | D-Day ViewModel and Compose edit dialog | `DDayViewModel`, `DDayDialog` (`@Composable DDayDialog`) |
| `presentation.dday.components` | 4 | Dashboard D-Day cards | `DDayCard`, `DDayCardFlow`, `DDayCardItem`, `DDaySection` |
| `presentation.dev` | 4 | Developer console base and Compose samples | `BaseDevActivity`, `BaseDevViewModel`, `Demo1Activity`, `SelfDevelopmentRepoActivity` |
| `presentation.dev.components` | 4 | Developer console cards, search, build info and the action log dialog | `DevComponents.kt`, `DevSearchComponents.kt`, `DevBuildInfoComponents.kt`, `ActionLogDialog.kt` |
| `presentation.dev.sample` | 3 | Sample diary catalog, seeder and sample photo picker | `SampleDiaryCatalog`, `SampleDiarySeeder`, `SamplePhotoPicker` |
| `presentation.diary` | 3 | Diary ViewModels shared by the XML screens | `DiaryViewModel`, `DiaryReadViewModel`, `LinkedDiaryViewModel` |
| `presentation.fingerprintlock` | 2 | Fingerprint lock screen host and ViewModel | `FingerprintLockActivity`, `FingerprintLockViewModel` |
| `presentation.fingerprintlock.components` | 1 | Fingerprint lock Compose screen | `FingerprintLockScreen.kt` |
| `presentation.gallery` | 2 | Gallery viewer host and ViewModel | `GalleryViewPagerActivity`, `GalleryViewPagerViewModel` |
| `presentation.gallery.components` | 1 | Gallery viewer Compose screen | `GalleryViewPagerScreen.kt` |
| `presentation.main` | 2 | Compose-migrated main screen and ViewModel | `DiaryMainActivity`, `DiaryMainViewModel` |
| `presentation.main.components` | 8 | Main screen Compose components (see 3.2) | `MainBottomSheet`, `CompactLayout`, `MediumLayout`, `LegacyItemCard` |
| `presentation.markdown` | 4 | Markdown viewer host, ViewModel and link/anchor resolution | `MarkDownViewerActivity`, `MarkDownViewModel`, `MarkdownAnchor`, `MarkdownLinkResolver` |
| `presentation.markdown.components` | 1 | Markdown viewer Compose screen | `MarkDownViewerScreen.kt` |
| `presentation.photoviewer` | 3 | Photo pager host, ViewModel, extras | `PhotoViewPagerActivity`, `PhotoViewPagerViewModel`, `PhotoViewerExtras` |
| `presentation.photoviewer.components` | 2 | Photo pager Compose screen and photo crop dialog | `PhotoViewPagerScreen.kt`, `AttachedPhotoCropDialog.kt` |
| `presentation.pinlock` | 2 | PIN lock screen host and ViewModel | `PinLockActivity`, `PinLockViewModel` |
| `presentation.pinlock.components` | 1 | PIN lock Compose screen | `PinLockScreen.kt` |
| `presentation.postcard` | 2 | Postcard pager host and ViewModel | `PostcardViewPagerActivity`, `PostcardViewPagerViewModel` |
| `presentation.postcard.components` | 1 | Postcard pager Compose screen | `PostcardViewPagerScreen.kt` |
| `presentation.settings` | 2 | Quick settings screen and settings ViewModel | `QuickSettingsActivity`, `SettingsViewModel` |
| `presentation.settings.components` | 13 | Settings card components and the migrated Compose settings dialogs (see 3.4) | `SimpleSettingCard.kt`, `SwitchSettingCard.kt`, `AlarmSettingCard.kt`, `BackupPasswordDialogs.kt`, `OptionItemDialog.kt` |
| `presentation.sketchpad` | 2 | Sketchpad host and ViewModel | `SketchpadActivity`, `SketchpadViewModel` |
| `presentation.sketchpad.components` | 1 | Sketchpad Compose screen | `SketchpadScreen.kt` |
| `presentation.statistics` | 5 | Chart shell and chart ViewModels | `ChartCardShell`, `SymbolChartViewModel`, `TagTopTenChartViewModel`, `WeightChartViewModel`, `WritingChartViewModel` |
| `presentation.statistics.components` | 5 | Chart composables and weight chart math | `WritingTimeChart.kt`, `SymbolUsageChart.kt`, `TagTopTenChart.kt`, `WeightLineChart.kt`, `WeightChartMath.kt` |
| `presentation.streak` | 1 | Writing streak ViewModel | `WritingStreakViewModel` |
| `presentation.streak.components` | 1 | Writing streak card | `WritingStreakCard.kt` |
| `presentation.symbol` | 5 | Symbol picker and custom symbol editor hosts and ViewModels | `SymbolFilterPickerActivity`, `SymbolFilterPickerViewModel`, `CustomSymbolEditorActivity`, `CustomSymbolEditorViewModel`, `SymbolCategories` |
| `presentation.symbol.components` | 3 | Symbol picker, custom symbol editor screens and the crop dialog | `SymbolFilterPickerScreen.kt`, `CustomSymbolEditorScreen.kt`, `CustomSymbolCropDialog.kt` |
| `presentation.tag` | 2 | Tag picker host and ViewModel | `TagPickerActivity`, `TagPickerViewModel` |
| `presentation.tag.components` | 1 | Tag picker Compose screen | `TagPickerScreen.kt` |
| `presentation.tagmanagement` | 2 | Tag manager host and ViewModel | `TagManagementActivity`, `TagManagementViewModel` |
| `presentation.tagmanagement.components` | 1 | Tag manager Compose screen | `TagManagementScreen.kt` |
| `presentation.theme` | 1 | Compose theme | `EasyDiaryTheme.kt` (`AppTheme`) |
| `presentation.timeline` | 2 | Timeline host and ViewModel | `TimelineActivity`, `TimelineViewModel` |
| `presentation.timeline.components` | 3 | Timeline screen, filter panel, item card | `TimelineScreen.kt`, `TimelineFilterPanel.kt`, `TimelineItemCard.kt` |
| `presentation.tree` | 3 | Tree timeline host, utilities, ViewModel | `TreeTimelineActivity`, `TreeUtils`, `TreeViewModel` |
| `presentation.tree.components` | 1 | Tree components | `TreeComponent.kt` |

**Screen and data flow.** An Activity or Fragment hosts a Compose screen (directly with `setContent`, or through a `ComposeView` in its XML layout). The screen observes a ViewModel (`@HiltViewModel` or a plain `ViewModel`), the ViewModel depends on a domain repository interface, Hilt binds the interface to its `data/repository` implementation (`di/RepositoryModule`), and the implementation goes through a data source to a Room DAO and `AppDatabase`. Settings read and write `Config` (`SharedPreferences`) instead of going through a repository.

```mermaid
flowchart LR
    subgraph HOSTS["Hosts — Activity or Fragment"]
        H1["activities.DiaryMainActivity<br/>XML list + ComposeView"]
        H2["presentation.timeline.TimelineActivity<br/>setContent"]
        H3["fragments.SettingsBasicFragment<br/>XML host + ComposeView"]
    end

    subgraph UI["Compose UI"]
        C1["MainBottomSheet<br/>MainSearchInput · TagFilterBar · MainOptionDialog"]
        C2["TimelineScreen<br/>TimelineFilterPanel · TimelineItemCard"]
        C3["SwitchCard · SimpleCard · RadioGroupCard"]
    end

    subgraph VMS["ViewModels"]
        V1["DiaryMainViewModel · DiaryViewModel"]
        V2["TimelineViewModel"]
        V3["SettingsViewModel"]
    end

    subgraph DOM["Domain"]
        R1["DiaryRepository · TagRepository<br/>interfaces"]
    end

    subgraph DAT["Data"]
        RI["DiaryRepositoryImpl · TagRepositoryImpl"]
        LDS["*LocalDataSourceImpl"]
        DAO["DiaryDao · TagDao · AlarmDao · ..."]
        DB[("Room AppDatabase v11")]
    end

    subgraph SUP["Support"]
        CFG["Config (SharedPreferences)"]
        UTIL["DateUtils · FontUtils · ZipHelper"]
    end

    H1 --> C1
    H2 --> C2
    H3 --> C3
    C1 --> V1
    C2 --> V2
    C3 --> V3
    V1 --> R1
    V2 --> R1
    R1 -. "@Binds (RepositoryModule)" .-> RI
    RI --> LDS
    LDS --> DAO
    DAO --> DB
    V3 --> CFG
    C1 --> CFG
    C2 --> UTIL
```

## 3. Jetpack Compose Components

71 files declare a `@Composable` function (70 in `main`, 1 in `gms`: `GoogleMobileService` in the GMS `DevActivity.kt`), with 217 `@Composable` functions in total. The `foss` `DevActivity.kt` hosts the shared components inside its `setContent` block but declares no composable of its own. Every file below is listed with all composables it declares, including `@Preview` functions.

| Category | Files | @Composable functions | Packages |
| --- | --- | --- | --- |
| 3.1 Theme and common UI | 14 | 25 | `presentation/theme`, `presentation/components` |
| 3.2 Main screen | 8 | 12 | `presentation/main/components` |
| 3.3 D-Day and writing streak cards | 5 | 17 | `presentation/dday`, `presentation/dday/components`, `presentation/streak/components` |
| 3.4 Settings | 14 | 27 | `presentation/settings`, `presentation/settings/components` |
| 3.5 Developer mode | 6 | 25 | `presentation/dev`, `presentation/dev/components`, GMS `presentation/dev` |
| 3.6 Other Compose screens and charts | 24 | 111 | `presentation/{calendar,fingerprintlock,gallery,markdown,photoviewer,pinlock,postcard,sketchpad,statistics,symbol,tag,tagmanagement,timeline,tree}` |
| **Total** | **71** | **217** | 70 files in `main`, 1 in `gms` |

### 3.1 Theme and Common UI

| File | Package | Composables and role | Used by / notes |
| --- | --- | --- | --- |
| `EasyDiaryTheme.kt` | `presentation.theme` | `AppTheme` — Material 3 color scheme built from the writer's `Config.primaryColor`, `backgroundColor`, `textColor`, so XML and Compose screens share one theme | Every Compose screen wraps its content in `AppTheme`; a few XML-hosted `ComposeView` buttons (GalleryActivity, PostcardViewerActivity, BaseSettingsActivity) call the button composables directly |
| `TopAppBar.kt` | `presentation.components` | `EasyDiaryActionBar`, `EasyDiaryLargeActionBar` — app-styled top app bar with back or close icon | Compose screens (MarkDownViewerScreen, gallery/photo/postcard viewers, timeline, ...) |
| `Button.kt` | `presentation.components` | `CustomElevatedButton`, `CustomElevatedSquareButton`, `CustomCircleIconButton`, `SymbolIconButton`, `SymbolIcon` — themed text, square, circle and symbol-icon buttons | `BaseSettingsActivity`, `MainBottomSheet`, `TimelineScreen`, `TreeComponent`, `GalleryActivity`, `PostcardViewerActivity`, `SymbolUsageChart` |
| `BottomToolBarContainer.kt` | `presentation.components` | `BottomToolBarContainer` — right-aligned row that adds navigation-bar and IME padding | `MainBottomSheet` |
| `EasyDiaryAlertDialog.kt` | `presentation.components` | `EasyDiaryAlertDialog`, `RowScope.EasyDiaryDialogButton` — Compose dialog drawn in the legacy XML alert-dialog style | `TagFilterAllDialog`, `MainOptionDialog`, `TagManagementScreen`, `TreeComponent`, `CustomSymbolEditorScreen`, `SymbolFilterPickerScreen`, `SketchpadScreen`, `WritingStreakCard`, `DashboardDayChoiceDialog` and the settings, D-Day and crop Compose dialogs |
| `EasyDiaryOutlinedTextField.kt` | `presentation.components` | `EasyDiaryOutlinedTextField` — the single-line outlined field every Compose screen shares; at least 48dp tall (56dp with a floating label), with the typed text and placeholder following the global font size (sp), family and line spacing like `SimpleText` (PR #611) | `TagPickerScreen`, `TagManagementScreen`, `CustomSymbolEditorScreen`, `TimelineFilterPanel`, `TagFilterAllDialog`, `DevComponents` |
| `EasyDiaryTextField.kt` | `presentation.components` | `EasyDiaryTextField` — the underlined field the Compose dialogs (issue #599 Phase 2) use, replacing the `MyEditText` of the XML dialogs, with text, hint and caret following the same settings | `DDayDialog`, `BackupPasswordDialogs` |
| `FastScroll.kt` | `presentation.components` | `FastScroll` — draggable scrollbar thumb for lazy lists | `CompactLayout`, `MediumLayout`, `TreeComponent`, `DevComponents`, `Demo1Activity` |
| `FloatingSearchBar.kt` | `presentation.components` | `FloatingSearchBar` — the floating search bar shared by Tree View and Dev Console. Card background and global text color at rest; inverted to primary color and white while the keyboard is visible or the query is not empty. The clear (X) button shows while the query is not empty, closing the keyboard clears focus (only on a visible-to-hidden change, not on first mount), and when the clear button is tapped with the keyboard closed it also clears focus (PR #625). Reports its measured height through `onHeightChanged` so the host starts its scrolling content below it with top content padding and items pass behind it | `TreeComponent`, both flavors' `DevActivity` |
| `LoadingScreen.kt` | `presentation.components` | `LoadingScreen` — blocking loading overlay that locks the activity orientation while shown | XML overlay `partial_compose_loading_screen.xml` (`DiaryMainActivity`, `DiaryReadingActivity`, `DashboardActivity`), `DevActivity`, `SelfDevelopmentRepoActivity`, `TimelineScreen`, `TreeTimelineActivity` |
| `SimpleText.kt` | `presentation.components` | `SimpleText` (text and `AnnotatedString` overloads) — text that follows the saved font size (sp), line spacing and family | Across most Compose components |
| `TagChip.kt` | `presentation.components` | `TagChip`, `TagFilterBar`, `TagFilterAllChip`, `TagChipPreview` — tag chip and the horizontal tag filter row | `MainBottomSheet`, `DiaryMainItemAdapter`, `DiaryDashboardItemAdapter`, `DiaryReadingActivity`, `LegacyItemCard`, `TagManagementScreen`, `TagFilterAllDialog` |
| `TagFilterAllDialog.kt` | `presentation.components` | `TagFilterAllDialog`, `TagFilterAllDialogPreview` — dialog listing every tag of the filter row | `MainBottomSheet` |
| `ZoomableImage.kt` | `presentation.components` | `ZoomableImage` — bitmap viewer with pinch zoom, pan and double-tap zoom | `GalleryViewPagerScreen`, `PhotoViewPagerScreen`, `PostcardViewPagerScreen` |

### 3.2 Main Screen

| File | Package | Composables and role | Used by / notes |
| --- | --- | --- | --- |
| `MainBottomSheet.kt` | `presentation.main.components` | `MainBottomSheet` — bottom sheet of the main screen: tag filter row, symbol button, top/bottom/microphone/collapse buttons, search input, option dialog and bottom toolbar | `activities.DiaryMainActivity` (directly) and `CompactLayout` / `MediumLayout` in `presentation.main.DiaryMainActivity` |
| `MainSearchInput.kt` | `presentation.main.components` | `MainSearchInput` — search field inside the sheet with symbol title and clear action | `MainBottomSheet` |
| `MainOptionDialog.kt` | `presentation.main.components` | `MainOptionDialog` — sheet menu (postcard, gallery, dashboard, settings) | `MainBottomSheet` |
| `CollapsedBottomSheetButton.kt` | `presentation.main.components` | `CollapsedBottomSheetButton`, `CollapsedBottomSheetButtonPreview` — floating button that re-opens a collapsed sheet | `activities.DiaryMainActivity` |
| `CompactLayout.kt` | `presentation.main.components` | `CompactLayout`, `CompactLayout2` — diary list for `WindowWidthSizeClass.Compact`: LazyColumn cards, `FastScroll`, `PhotoHighlightCard`, `LegacyDiaryItemCard` | `presentation.main.DiaryMainActivity` |
| `MediumLayout.kt` | `presentation.main.components` | `MediumLayout` — wider diary list for `WindowWidthSizeClass.Medium` with a row layout | `presentation.main.DiaryMainActivity` |
| `LegacyItemCard.kt` | `presentation.main.components` | `LegacyDiaryItemCard`, `LegacyDiarySubItemCard`, `PhotoHighlightCard` — Compose wrappers around the legacy XML diary item (`AndroidView`) with Compose tag chips | `CompactLayout`, `MediumLayout`, `DiaryReadingActivity`, `Demo1Activity`, `DevComponents` |
| `PhotoHighlightScrollBehavior.kt` | `presentation.main.components` | `rememberPhotoHighlightScrollBehavior` — collapsing behavior of the photo highlight header | `CompactLayout` |

### 3.3 D-Day and Writing Streak Cards

| File | Package | Composables and role | Used by / notes |
| --- | --- | --- | --- |
| `DDayDialog.kt` | `presentation.dday` | `DDayDialog` — add/edit dialog opened by a D-Day card: name, target date, remaining days and the delete button of a stored D-Day; the date and time open the platform pickers (issue #599 Phase 2, replacing `dialog_dday.xml`) | `DDayFragment` |
| `DDaySection.kt` | `presentation.dday.components` | `DDaySection`, `DdayHorizontalList` — D-Day cards of the dashboard in wrapped or horizontal mode | `DDayFragment` |
| `DDayCardFlow.kt` | `presentation.dday.components` | `DdayCardFlow`, `DdayExpandToggle` — wrapped D-Day layout held to four lines with Show all / collapse | `DDaySection`, `DDayCard` |
| `DDayCard.kt` | `presentation.dday.components` | `DdayCard`, `DdayAddLabel`, `DdayContent`, `DdayStatusBadge` — one D-Day card, the New D-Day card and its status badge | `DDaySection` |
| `WritingStreakCard.kt` | `presentation.streak.components` | `WritingStreakCard`, `StreakRuleChips`, `StreakRuleChip`, `StreakStatusBadge`, `StreakHeatmap`, `StreakMonthLabels`, `StreakDayDiaryDialog`, `WritingStreakCardPreview` — writing streak card with heatmap and day dialog | `WritingStreakFragment` (dashboard and statistics) |

### 3.4 Settings

| File | Package | Composables and role | Used by / notes |
| --- | --- | --- | --- |
| `QuickSettingsActivity.kt` | `presentation.settings` | `QuickSettings`, `QuickSettingsPreview` — quick settings grid of `SwitchCard` and `SimpleCard` items | `QuickSettingsActivity` (opened from the debug bottom toolbar) |
| `SimpleSettingCard.kt` | `presentation.settings.components` | `CardContainer`, `CategoryTitleCard`, `SimpleCard`, `SimpleCardWithImage` — card containers, category title and tappable simple cards | Settings fragments, `DevActivity`, `DevComponents`, `DiaryReadingActivity`, `CalendarContent`, `Demo1Activity`, `QuickSettingsActivity` |
| `SwitchSettingCard.kt` | `presentation.settings.components` | `SwitchCard`, `SwitchCardWithImage`, `SwitchCardTodo` — switch setting cards | `SettingsBasicFragment`, `SettingsFontFragment`, `SettingsLockFragment`, `QuickSettingsActivity`, `DevComponents` |
| `RadioSettingCard.kt` | `presentation.settings.components` | `RadioGroupCard` — radio group setting card | `SettingsBasicFragment` |
| `FontSettingCard.kt` | `presentation.settings.components` | `ScrollableCard`, `LineSpacing`, `FontSize` — font and display sliders | `SettingsFontFragment`, `DevComponents` (`ScrollableCard`) |
| `AlarmSettingCard.kt` | `presentation.settings.components` | `AlarmCard` — one schedule card | `SettingsScheduleFragment`, `DevComponents` |
| `AlarmPermissionWarningCard.kt` | `presentation.settings.components` | `AlarmPermissionWarningCard` — warning card for a missing notification or exact-alarm permission | `SettingsScheduleFragment` |
| `SymbolSettingCard.kt` | `presentation.settings.components` | `SymbolCard` — symbol preview card | `DevComponents` |
| `SettingsBottomSpacer.kt` | `presentation.settings.components` | `SettingsBottomSpacer` — bottom spacer for settings scrolls | Settings fragments, `SettingsGMSBackupFragment`, `CustomSymbolEditorScreen`, `TagManagementScreen` |
| `BackupPasswordDialogs.kt` | `presentation.settings.components` | `BackupPasswordDialog`, `RecoveryPasswordDialog`, `PasswordFieldRow` — the optional ZIP password backup dialog (password entered twice) and the password prompt of recovery (issue #599 Phase 2, replacing `dialog_backup_password.xml` and `dialog_recovery_password.xml`) | `SettingsLocalBackupFragment`, `SettingsGMSBackupFragment` |
| `DeleteRealmFilesDialog.kt` | `presentation.settings.components` | `DeleteRealmFilesDialog` — dialog that checks and deletes database backup files, with a second confirmation warning (issue #599 Phase 2, replacing `dialog_delete_realm_files.xml` and `item_simple_checkbox.xml`) | `SettingsLocalBackupFragment` |
| `FontSettingDialog.kt` | `presentation.settings.components` | `FontSettingDialog`, `FontSettingRow` — dialog that picks the app font or a writer-added TTF from the list (issue #599 Phase 2, replacing `dialog_fonts.xml`) | `SettingsFontFragment` |
| `OptionItemDialog.kt` | `presentation.settings.components` | `OptionItemDialog`, `OptionItemRow` — single-choice option dialog for a list of values (issue #599 Phase 2, the Compose form of `dialog_option_item.xml` and `item_check_label.xml`) | `SettingsBasicFragment`, `FontSettingDialog` |
| `RealmFilesDialog.kt` | `presentation.settings.components` | `RealmFilesDialog`, `RealmFileRow` — dialog that picks the database backup file to restore (issue #599 Phase 2, replacing `dialog_realm_files.xml` and `item_realm_file.xml`) | `SettingsLocalBackupFragment`, `SettingsGMSBackupFragment` |

### 3.5 Developer Mode

| File | Package | Composables and role | Used by / notes |
| --- | --- | --- | --- |
| `DevComponents.kt` | `presentation.dev.components` | `RefactoringBacklog`, `SampleDiaryData`, `Etc`, `ExportRealmToJson`, `DevModeSettings`, `ComposeDemo`, `Notification`, `LocationManager`, `AlertDialog`, `DebugToast`, `CustomLauncher`, `Coroutine`, `FingerPrint` — the 13 card sections of the dev console, each filtered by `LocalDevSearchQuery` | Both flavors' `DevActivity` |
| `DevSearchComponents.kt` | `presentation.dev.components` | `LocalDevSearchQuery` and `DevSectionSearch` — the search query local and section filter that keep matching dev cards and hide empty sections (declares no composables; the field itself is the shared `FloatingSearchBar`, which replaced the fixed `primaryColor` header of PR #622) | `DevComponents`, both flavors' `DevActivity` |
| `DevBuildInfoComponents.kt` | `presentation.dev.components` | `DevBuildInfoCard`, `BuildInfoEntryColumn` — the build info summary card at the top, laying out version, version code, flavor, build type, commit, Android, manufacturer, model and commit title in two columns; PR #622 replaced the top bar and the `Check Build Info` card with it | Both flavors' `DevActivity` |
| `ActionLogDialog.kt` | `presentation.dev.components` | `ActionLogDialog` — the recorded action log list opened by the `Action Log` card of the `Etc` section (issue #599 Phase 2) | Both flavors' `DevActivity` |
| `DevActivity.kt` | `presentation.dev` (gms source set) | `GoogleMobileService` — GMS-only card for Google sign-in and sync checks | GMS `DevActivity`; the foss `DevActivity` hosts the same shared cards without this composable |
| `Demo1Activity.kt` | `presentation.dev` | `NestedScrollConnection`, `FullScreenWithEdgeToEdge`, `FastScrollLazyColumnSample1`, `FastScrollLazyColumnSample2`, `FastScrollLazyColumnSample3`, `LargeTopAppBarSample` — Compose samples | `Demo1Activity` (declared in the manifest) |
| `SelfDevelopmentRepoActivity.kt` | `presentation.dev` | `SelfDevelopmentRepo`, `SelfDevelopmentRepoContent` — repository browser screen built on `TreeContent` | `SelfDevelopmentRepoActivity` (declared in the manifest) |

### 3.6 Other Compose Screens and Charts

| File | Package | Composables and role | Used by / notes |
| --- | --- | --- | --- |
| `CalendarContent.kt` | `presentation.calendar` | `navigationBottomPadding`, `CalendarScreen`, `CalendarContent`, `DashboardDayChoiceDialog`, `SelectedDateEventsSection`, `DaysOfWeekTitle`, `MonthHeader`, `DayContent` — month calendar, its reusable content, and the selected-date event list | `CalendarActivity` (`CalendarScreen`), `DailySymbolFragment` (`CalendarContent`), `SelectedDateEventsActivity` (`SelectedDateEventsSection`) |
| `SelectedDateEventsActivity.kt` | `presentation.calendar` | `SelectedDateEventsScreen` — events of the selected calendar day | `SelectedDateEventsActivity` |
| `FingerprintLockScreen.kt` | `presentation.fingerprintlock.components` | `FingerprintLockScreen`, `FingerprintLockScreenUnlockPreview`, `FingerprintLockScreenSettingPreview` — fingerprint lock and setting screen | `FingerprintLockActivity` |
| `PinLockScreen.kt` | `presentation.pinlock.components` | `PinLockScreen`, `LauncherInfoMessage`, `PinBoxesRow`, `KeypadGrid`, `KeypadRow`, `KeypadBottomRow`, `KeypadButton`, `PinLockScreenPortraitPreview`, `PinLockScreenLandscapePreview` — 6-digit PIN screen and keypad | `PinLockActivity` |
| `GalleryViewPagerScreen.kt` | `presentation.gallery.components` | `GalleryViewPagerScreen`, `GalleryViewPagerLoading`, `GalleryViewPagerContent`, `GalleryViewPagerScreenPreview` — paged gallery viewer using `ZoomableImage` | `GalleryViewPagerActivity` |
| `PhotoViewPagerScreen.kt` | `presentation.photoviewer.components` | `PhotoViewPagerScreen`, `PhotoViewPagerScreenPreview` — full-screen photo pager using `ZoomableImage` | `PhotoViewPagerActivity` |
| `AttachedPhotoCropDialog.kt` | `presentation.photoviewer.components` | `AttachedPhotoCropDialog`, `CropCanvas` — full-screen crop editor of an attached photo with `Free`, `1:1`, `4:3`, `16:9` and 90° clockwise rotation; the crop box computes the same normalized values as `AttachedPhotoCrop`, the rules the saver uses | `PhotoViewPagerScreen` |
| `PostcardViewPagerScreen.kt` | `presentation.postcard.components` | `PostcardViewPagerScreen`, `PostcardViewPagerScreenPreview` — postcard page viewer using `ZoomableImage` | `PostcardViewPagerActivity` |
| `MarkDownViewerScreen.kt` | `presentation.markdown.components` | `MarkDownViewerScreen`, `MarkDownViewerScreenPreview` — Markdown viewer (Markwon) used for FAQ, license and release notes | `MarkDownViewerActivity` |
| `SketchpadScreen.kt` | `presentation.sketchpad.components` | `SketchpadScreen`, `SketchpadToolbar`, `SketchColorPalette`, `SketchStrokeWidthSelector`, `SketchEraserToggle`, `SketchHistoryActions`, `SketchpadToolbarPreview` — built-in sketchpad (issue #260) | `SketchpadActivity` |
| `CustomSymbolEditorScreen.kt` | `presentation.symbol.components` | `CustomSymbolEditorScreen`, `DeleteConfirmDialog`, `CustomSymbolEditorScreenPreview` — add or edit a custom symbol (issue #352) | `CustomSymbolEditorActivity` |
| `CustomSymbolCropDialog.kt` | `presentation.symbol.components` | `CustomSymbolCropDialog`, `CustomSymbolCropViewport` — dialog that picks the 1:1 square of a picture stored as a custom symbol, with one-finger drag and 1x–4x pinch zoom (issue #352) | `CustomSymbolEditorScreen` |
| `SymbolFilterPickerScreen.kt` | `presentation.symbol.components` | `SymbolFilterPickerScreen`, `SelectedSymbolItem` — symbol picker | `SymbolFilterPickerActivity` |
| `TagPickerScreen.kt` | `presentation.tag.components` | `TagPickerScreen`, `TagRow`, `CreateTagRow`, `TagPickerScreenPreview` — pick or create tags of an entry (issue #270) | `TagPickerActivity` |
| `TagManagementScreen.kt` | `presentation.tagmanagement.components` | `TagManagementScreen`, `AddTagRow`, `TagRow`, `EditTagRow`, `TagManagementScreenPreview` — tag manager (issue #270) | `TagManagementActivity` (opened from `SettingsBasicFragment`) |
| `TimelineScreen.kt` | `presentation.timeline.components` | `TimelineScreen` — timeline screen that lays out the filter panel and item cards | `TimelineActivity` |
| `TimelineFilterPanel.kt` | `presentation.timeline.components` | `TimelineFilterPanel`, `StartDateInput`, `EndDateInput`, `SearchQueryInput`, `DiarySymbolInput`, `ActionButtons`, `TimelineFilterPanelPreview` — date, query and symbol filter panel | `TimelineScreen` |
| `TimelineItemCard.kt` | `presentation.timeline.components` | `TimelineItemCard` — one diary card of the timeline | `TimelineScreen` |
| `TreeTimelineActivity.kt` | `presentation.tree` | `TreeTimeline`, `TreeTimelineContent` — diary-link tree timeline screen | `TreeTimelineActivity` |
| `TreeComponent.kt` | `presentation.tree.components` | `TreeContent`, `TreeCard`, `NodeHeaderRow`, `OptionDialog`, `OptionSwitchRow`, `BottomToolBar`, `MarkDownSyncResultDialog` — tree view, option dialog and the `lab` folder sync result summary dialog (the top search bar is the shared `FloatingSearchBar`) | `TreeTimelineActivity`, `SelfDevelopmentRepoActivity` |
| `WritingTimeChart.kt` | `presentation.statistics.components` | `WritingTimeChart`, `WritingTimeChartBody`, `WritingTimeTallChart`, `WritingSegmentSummary`, `WritingSegmentCell`, `WritingTimeSummaryBar`, `WritingTimeSeries`, `segmentLabel`, `WritingTimeChartDashboardPreview`, `WritingTimeChartPreview`, `WritingTimeChartLandscapePreview` — 24-hour writing-time chart shown on the dashboard and the statistics screen | `WritingBarChartFragment`, `DashboardChartPagerAdapter` |
| `SymbolUsageChart.kt` | `presentation.statistics.components` | `SymbolUsageChart`, `SymbolRanking`, `SymbolSummary`, `SymbolUsageRow`, `SymbolUsageBar`, `SymbolUsageChartDashboardPreview`, `SymbolUsageChartPreview` — all-symbol statistics rows | `SymbolBarChartFragment`, `DashboardChartPagerAdapter` |
| `TagTopTenChart.kt` | `presentation.statistics.components` | `TagTopTenChart`, `TagChartBody`, `BalancedVerticalChart`, `TagRing`, `TagRingCenter`, `TagLegend`, `TagLegendRow`, `CompactTagLegend`, `ChartLegendTagChip`, `TagTopTenChartDashboardPreview`, `TagTopTenChartPreview`, `TagTopTenChartWidePreview` — tag TOP 10 ring and legend | `TagHorizontalBarChartFragment`, `DashboardChartPagerAdapter` |
| `WeightLineChart.kt` | `presentation.statistics.components` | `WeightLineChart`, `WeightChartContent`, `WeightSeriesLegend`, `WeightPlot`, `WeightLineChartDashboardPreview`, `WeightLineChartPreview`, `WeightLineChartMonthlyPreview` — weight line chart read from the weight-symbol entries | `WeightLineChartFragment`, `DashboardChartPagerAdapter` |

### Compose screen composition

The diagram shows which cards and components each main host assembles. Settings pages live in XML fragments that hold one `ComposeView`; `BaseDevActivity` likewise holds the dev console in `activity_base_dev.xml`.

```mermaid
flowchart TB
    subgraph MAIN["Main — activities.DiaryMainActivity (hybrid)"]
        DMA["activities.DiaryMainActivity<br/>XML list + ComposeView"]
        DMA --> MBS["MainBottomSheet"]
        DMA --> CBSB["CollapsedBottomSheetButton"]
        DMA --> LOAD["LoadingScreen"]
        MBS --> TFI["TagFilterBar"]
        MBS --> TFAD["TagFilterAllDialog"]
        MBS --> MSI["MainSearchInput"]
        MBS --> MOD["MainOptionDialog"]
        MBS --> BTC["BottomToolBarContainer<br/>CustomElevatedSquareButton"]
    end

    subgraph MIG["Mig DiaryMain — presentation.main.DiaryMainActivity (Compose)"]
        PMA["presentation.main.DiaryMainActivity"]
        PMA --> CL["CompactLayout"]
        PMA --> ML["MediumLayout"]
        CL --> FS["FastScroll"]
        ML --> FS
        CL --> LIC["LegacyDiaryItemCard · PhotoHighlightCard"]
        ML --> LIC
        CL --> MBS
        ML --> MBS
    end

    subgraph DASH["Dashboard and statistics — fragments with ComposeView"]
        DSH["DashboardActivity"]
        DSH --> DDAY["DDayFragment → DDaySection"]
        DSH --> WSF["WritingStreakFragment → WritingStreakCard"]
        DSH --> DSF["DailySymbolFragment → CalendarContent"]
        DSH --> DCP["DashboardChartPagerAdapter"]
        DCP --> WTC["WritingTimeChart"]
        DCP --> SYM["SymbolUsageChart"]
        DCP --> TAG["TagTopTenChart"]
        DCP --> WGT["WeightLineChart"]
        STA["StatisticsActivity"] --> WBF["WritingBarChartFragment"]
        STA --> SBF["SymbolBarChartFragment"]
        STA --> THF["TagHorizontalBarChartFragment"]
        STA --> WLF["WeightLineChartFragment"]
        WBF --> WTC
        SBF --> SYM
        THF --> TAG
        WLF --> WGT
    end

    subgraph SET["Settings — activities.SettingsActivity"]
        SA["SettingsActivity<br/>ViewPager2 + fragments"]
        SA --> SBF2["SettingsBasicFragment<br/>SwitchCard · SwitchCardTodo · SimpleCard · RadioGroupCard"]
        SA --> SFF["SettingsFontFragment<br/>FontSize · LineSpacing · SimpleCard · SwitchCard"]
        SA --> SLF["SettingsLockFragment<br/>SwitchCard"]
        SA --> SLB["SettingsLocalBackupFragment<br/>SimpleCard"]
        SA --> SSF["SettingsScheduleFragment<br/>AlarmCard · AlarmPermissionWarningCard"]
        SA --> SAI["SettingsAppInfoFragment<br/>SimpleCard"]
        SA --> GMS["SettingsGMSBackupFragment (gms)<br/>SimpleCard · SimpleCardWithImage"]
        SA --> ADD["BaseSettingsActivity<br/>CustomElevatedButton"]
    end

    subgraph DEV["Developer mode — presentation.dev.DevActivity"]
        DA["DevActivity (foss / gms)"]
        DA --> FSB["FloatingSearchBar (shared with Tree View)"]
        DA --> CC["CardContainer"]
        CC --> BI["DevBuildInfoCard"]
        CC --> RB["RefactoringBacklog → SimpleCard"]
        CC --> SD["SampleDiaryData → SimpleCard"]
        CC --> ETC["Etc → SimpleCard"]
        CC --> EXP["ExportRealmToJson → SimpleCard"]
        CC --> DMS["DevModeSettings → SwitchCard"]
        CC --> CD["ComposeDemo<br/>AlarmCard · SwitchCardWithImage · SimpleCardWithImage · SymbolCard"]
        CC --> NOTI["Notification → SimpleCard"]
        CC --> LOC["LocationManager"]
        CC --> AD["AlertDialog"]
        CC --> DBG["DebugToast"]
        CC --> CLN["CustomLauncher"]
        CC --> COR["Coroutine"]
        CC --> FP["FingerPrint"]
        CC --> GMS2["GoogleMobileService (gms only)"]
    end
```

## 4. XML and Compose Hybrid Status

`GEMINI.md` makes Compose the default for all new UI and keeps existing XML layouts until they are migrated, so the app is a mix. 28 layout XML files under `res/layout` and `res/layout-land` hold a `ComposeView`; the table lists where each manifest Activity stands.

| Activity | Manifest name | Style | Compose content / notes |
| --- | --- | --- | --- |
| `activities.DiaryMainActivity` (+ `DiaryMainActivityEasyDiary`, `Dark`, `Green`, `Brown`, `Debug`) | `.activities.DiaryMainActivity`; launcher aliases target the preset subclasses | Hybrid | XML `FastScrollRecyclerView` diary list (`DiaryMainItemAdapter`) + Compose `MainBottomSheet`, `CollapsedBottomSheetButton`, `LoadingScreen`; tag chips per row through `ComposeView` |
| `presentation.main.DiaryMainActivity` | `.presentation.main.DiaryMainActivity` | Compose | Migrated main screen (Compact / Medium layouts); reachable from the Dev console `Mig DiaryMain` card; the `Expanded` branch is an empty placeholder |
| `activities.DiaryReadingActivity` | `.activities.DiaryReadingActivity` | Hybrid | XML reading screen + `ComposeView` with `TagChip`, `CategoryTitleCard`, `LegacyDiarySubItemCard`; `LoadingScreen` overlay |
| `activities.DiaryEditingActivity`, `activities.DiaryWritingActivity` | `.activities.DiaryEditingActivity`, `.activities.DiaryWritingActivity` | XML | `BaseDiaryEditingActivity` inflates `activity_base_diary_editing.xml` |
| `foss` / `gms` `SettingsActivity` | `.activities.SettingsActivity` | Hybrid | `BaseSettingsActivity` XML + ViewPager2; every settings page is a fragment with a `ComposeView`; toolbar `buttonAddSchedule` ComposeView with `CustomElevatedButton`; the `gms` flavor adds the Google Drive page (7 pages vs 6) |
| `activities.StatisticsActivity` | `.activities.StatisticsActivity` | Hybrid | XML host + chart fragments (`ChartCardShell` + `ComposeView`): WritingTimeChart, SymbolUsageChart, TagTopTenChart |
| `activities.DashboardActivity` | `.activities.DashboardActivity` | Hybrid | XML pager host + fragments: D-Day (`DDaySection`), writing streak (`WritingStreakCard`), daily symbol calendar (`CalendarContent`), charts through `DashboardChartPagerAdapter`, `LoadingScreen` |
| `activities.CustomizationActivity` | `.activities.CustomizationActivity` | XML | Theme / color customization |
| `activities.GalleryActivity` | `.activities.GalleryActivity` | Hybrid | XML grid + `ComposeView` buttons (`Manage Links`, delete unlinked photos); bottom-sheet dialog also has a `ComposeView` |
| `activities.PostcardViewerActivity` | `.activities.PostcardViewerActivity` | Hybrid | XML postcard list + `ComposeView` delete button |
| `activities.PostcardActivity` | `.activities.PostcardActivity` | XML | Creates a postcard from photos |
| `presentation.settings.QuickSettingsActivity` | `.presentation.settings.QuickSettingsActivity` | Compose | Quick settings grid |
| `presentation.calendar.CalendarActivity` | `.presentation.calendar.CalendarActivity` | Compose | `CalendarScreen` |
| `presentation.calendar.SelectedDateEventsActivity` | `.presentation.calendar.SelectedDateEventsActivity` | Compose | `SelectedDateEventsScreen` |
| `presentation.timeline.TimelineActivity` | `.presentation.timeline.TimelineActivity` | Compose | `TimelineScreen` |
| `presentation.tree.TreeTimelineActivity` | `.presentation.tree.TreeTimelineActivity` | Compose | `TreeTimeline` + `TreeComponent` |
| `presentation.sketchpad.SketchpadActivity` | `.presentation.sketchpad.SketchpadActivity` | Compose | `SketchpadScreen` |
| `presentation.pinlock.PinLockActivity` | `.presentation.pinlock.PinLockActivity` | Compose | `PinLockScreen` |
| `presentation.fingerprintlock.FingerprintLockActivity` | `.presentation.fingerprintlock.FingerprintLockActivity` | Compose | `FingerprintLockScreen` |
| `presentation.markdown.MarkDownViewerActivity` | `.presentation.markdown.MarkDownViewerActivity` | Compose | `MarkDownViewerScreen` |
| `presentation.photoviewer.PhotoViewPagerActivity` | `.presentation.photoviewer.PhotoViewPagerActivity` | Compose | `PhotoViewPagerScreen` |
| `presentation.gallery.GalleryViewPagerActivity` | `.presentation.gallery.GalleryViewPagerActivity` | Compose | `GalleryViewPagerScreen` |
| `presentation.postcard.PostcardViewPagerActivity` | `.presentation.postcard.PostcardViewPagerActivity` | Compose | `PostcardViewPagerScreen` |
| `presentation.symbol.CustomSymbolEditorActivity` | `.presentation.symbol.CustomSymbolEditorActivity` | Compose | `CustomSymbolEditorScreen` |
| `presentation.symbol.SymbolFilterPickerActivity` | `.presentation.symbol.SymbolFilterPickerActivity` | Compose | `SymbolFilterPickerScreen` |
| `presentation.tag.TagPickerActivity` | `.presentation.tag.TagPickerActivity` | Compose | `TagPickerScreen` |
| `presentation.tagmanagement.TagManagementActivity` | `.presentation.tagmanagement.TagManagementActivity` | Compose | `TagManagementScreen` |
| `presentation.dev.DevActivity` | `.presentation.dev.DevActivity` | Compose | Hosted by `BaseDevActivity` (`activity_base_dev.xml` with one `ComposeView`); `foss` and `gms` implementations |
| `presentation.dev.SelfDevelopmentRepoActivity` | `.presentation.dev.SelfDevelopmentRepoActivity` | Compose | `SelfDevelopmentRepo` |
| `presentation.dev.Demo1Activity` | `.presentation.dev.Demo1Activity` | Compose | Compose samples |

**Other Compose touch points in XML layouts**

| Layout / place | Compose content | Host |
| --- | --- | --- |
| `item_diary_main.xml` | `TagChip` row of each diary card | `DiaryMainItemAdapter` |
| `item_diary_main_mig.xml` | `TagChip` row of each diary card | `LegacyItemCard` (`presentation.main.DiaryMainActivity`) |
| `item_diary_dashboard.xml` | `TagChip` row of each diary card | `DiaryDashboardItemAdapter` |
| `partial_compose_loading_screen.xml` | `LoadingScreen` | Included in `activity_diary_main.xml`, `activity_diary_reading.xml` and `activity_dashboard.xml` |
| `activity_diary_main.xml` / `layout-land/activity_diary_main.xml` | `MainBottomSheet` or `CollapsedBottomSheetButton` | `activities.DiaryMainActivity` |
| `activity_base_settings.xml` | `CustomElevatedButton` (`buttonAddSchedule`) | `BaseSettingsActivity` |
| `activity_gallery.xml`, `dialog_setting_gallery.xml` | `CustomElevatedButton` | `GalleryActivity` |
| `activity_postcard_viewer.xml` | `CustomElevatedButton` | `PostcardViewerActivity` |
| `fragment_settings_*.xml`, `fragment_settings_backup_gms.xml` | Settings cards | `Settings*Fragment` |
| `fragment_dday.xml`, `fragment_daily_symbol.xml`, `fragment_diary_read.xml`, `fragment_writing_streak.xml`, `fragment_*chart.xml`, `activity_base_dev.xml` | Screen content of the sections above | Dashboard, statistics and dev fragments |

**Not Compose:** `widgets/` (`DiaryMainWidget`, `DiaryMainWidgetFactory`) is a `RemoteViews` home-screen widget; `dialogs/` (`ColorPickerDialog`, `LineColorPickerDialog`, `WhatsNewDialog`, `Release`) are XML `AlertDialog` / `BottomSheetDialog` wrappers; `views/` (17 files) are legacy custom XML views; `adapters/` are XML RecyclerView / ViewPager2 adapters, some of which host a `ComposeView` row as noted above.

## 5. Scan Counts and Verification

The numbers in this document come from a static scan of the baseline commit — no build or test run was needed for a documentation change.

| Item | Count |
| --- | --- |
| App source sets scanned | 8 (`main`, `foss`, `gms`, `gmsProd`, `gmsDev`, `lab`, `dummy`, `weatherCommon` — res only, no `.kt`) |
| Package directories / `.kt` files across app source sets | 75 / 384 |
| Shared weather vectors (`weatherCommon`) | 15 |
| `main` package directories / `.kt` files | 72 / 358 |
| Flavor `.kt` files | 26 (`foss` 6, `gms` 12, `gmsProd` 2, `gmsDev` 1, `lab` 4, `dummy` 1) |
| Unit test / instrumented test files (not in the table above) | 49 (`test`) / 10 (`androidTest`) |
| Files with `@Composable` | 71 (70 `main` + 1 `gms`) |
| `@Composable` functions | 219 |
| Layout XML files hosting `ComposeView` | 28 (including `layout-land` variants) |
| Room schema version / entities | 11 / 8 |

Static checks done for this document: every table row was compared with the files at the baseline commit; every `@Composable` name was extracted from the source declaration; Mermaid blocks were checked for balanced brackets and quoted labels; and the English and Korean documents keep the same section, table and diagram structure.
