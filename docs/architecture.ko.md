# 아키텍처 및 Compose 컴포넌트 개요

**한국어** · [English](architecture.en.md)

이 문서는 앱의 구조 — 소스셋과 플레이버, 패키지 배치, Jetpack Compose 컴포넌트, 그리고 현재의 XML 레이아웃 ↔ Compose 혼용 상태 — 의 정본(SSOT)입니다.

- **기준:** `origin/develop`의 [`42020b0ec98066339f5504f1a77deea4f93bbd16`](https://github.com/hanjoongcho/aaf-easydiary/commit/42020b0ec98066339f5504f1a77deea4f93bbd16) (2027-01-01, PR #616–#625 문서 동기화 커밋).
- **작성 방법:** 해당 커밋의 `app/src/{main,foss,gms,gmsProd,gmsDev,lab,dummy}/java` 전체 패키지 디렉터리와 `@Composable` 선언을 직접 스캔했고, 플레이버 구성은 `app/build.gradle.kts`와 매니페스트에서 확인했습니다. 수치는 클래스가 아니라 파일(`.kt`) 기준입니다.
- **관련 문서:** [ADR-0002 — Room 및 Repository 계층](adr/0002-use-room-and-repository-pattern.ko.md), [모델 ERD](diagrams/models/erd.md), [데이터 계층 흐름](diagrams/helper/EasyDiaryDbHelper.ko.md), [빌드 가이드](build-guide.ko.md).

## 목차

- [1. 소스셋과 플레이버](#1-소스셋과-플레이버)
- [2. 패키지 구조](#2-패키지-구조)
- [3. Jetpack Compose 컴포넌트](#3-jetpack-compose-컴포넌트)
  - [3.1 테마와 공통 UI](#31-테마와-공통-ui)
  - [3.2 메인 화면](#32-메인-화면)
  - [3.3 D-Day와 작성 잔디 카드](#33-d-day와-작성-잔디-카드)
  - [3.4 설정](#34-설정)
  - [3.5 개발자 모드](#35-개발자-모드)
  - [3.6 기타 Compose 화면과 차트](#36-기타-compose-화면과-차트)
- [4. XML과 Compose 혼용 현황](#4-xml과-compose-혼용-현황)
- [5. 스캔 수치와 검증](#5-스캔-수치와-검증)

## 1. 소스셋과 플레이버

`settings.gradle.kts`는 `:app` 모듈 하나만 포함합니다. 제품 플레이버 차원은 `mode` 하나이고 `gmsProd`, `gmsDev`, `foss`, `lab` 네 가지 플레이버와 `debug`, `release` 두 빌드 타입이 있습니다. 각 플레이버는 `app/build.gradle.kts`의 `android { sourceSets { ... } }` 선언대로 자기 소스셋에 `src/main`과, 플레이버에 따라 `src/gms` / `src/dummy`를 합칩니다. `foss`와 `gmsDev`는 거기에 더해 `src/weatherCommon/res` 소스셋의 공유 2D 플랫 벡터 날씨 심벌 15종을 합칩니다.

```mermaid
flowchart TB
    subgraph FLAVORS["제품 플레이버 (flavorDimensions = mode)"]
        gmsProd["gmsProd<br/>Google Play · GitHub Releases"]
        gmsDev["gmsDev<br/>Google 기능 개발용"]
        foss["foss<br/>F-Droid"]
        lab["lab<br/>로컬 실험용 · 미배포"]
    end

    subgraph SETS["app/src 아래 소스셋"]
        main["main<br/>358 .kt — 공통 코드와 리소스"]
        gms["gms<br/>12 .kt — Google Drive, 캘린더 동기화, 백업 서비스"]
        gmsProdSS["gmsProd<br/>2 .kt + res — 전체 심벌 범위"]
        gmsDevSS["gmsDev<br/>1 .kt + res — 날씨와 할 일 심벌"]
        fossSS["foss<br/>6 .kt + res — FOSS 구현"]
        commonSS["weatherCommon<br/>0 .kt + res — 공유 2D 플랫 벡터 날씨 15종"]
        labSS["lab<br/>4 .kt — GitHub 동기화 API (Retrofit)"]
        dummy["dummy<br/>1 .kt — 마크다운 동기화 무동작 스텁"]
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

| 플레이버 | Google 라이브러리 | BuildConfig | 매니페스트 | 소스셋 | 목적 |
| --- | --- | --- | --- | --- | --- |
| `gmsProd` | 예 | `IS_FOSS=false`, `IS_LAB=false` | `src/gms/AndroidManifest.xml` | `main` + `gms` + `gmsProd` + `dummy` | Google Play와 GitHub Releases 배포용. 아홉 개 심벌 카테고리 전체(심벌 그림은 비공개로 공급). `-PciBuild=true` 빌드는 패키지가 `.ci.gms`가 되어 릴리스 빌드와 나란히 설치 가능 |
| `gmsDev` | 예 | `IS_FOSS=false`, `IS_LAB=false` | `src/gms/AndroidManifest.xml` | `main` + `gms` + `gmsDev` + `weatherCommon` + `dummy` | Google 기능을 개발·확인하기 위한 빌드. 날씨(공유 2D 플랫 벡터 15종)와 할 일 심벌 19개 |
| `foss` | 아니오 | `IS_FOSS=true`, `IS_LAB=false` | `src/foss/AndroidManifest.xml` | `main` + `foss` + `weatherCommon` + `dummy` | F-Droid 빌드. Google Drive와 캘린더 동기화 없음. 날씨(공유 2D 플랫 벡터 15종)와 할 일 심벌 19개. `-PciBuild=true` 빌드는 패키지가 `.ci.foss` |
| `lab` | 예 | `IS_FOSS=false`, `IS_LAB=true` | `src/gms/AndroidManifest.xml` | `main` + `gms` + `gmsProd` + `lab` + `gmsProd` res | 미배포 로컬 실험용 플레이버. `gmsProd`의 코드와 리소스를 재사용하고 개발자 화면의 GitHub 동기화 API를 더함 |

| 소스셋 | .kt 파일 | 내용 |
| --- | --- | --- |
| `main` | 358 | 공통 코드와 리소스: `activities`, `fragments`, `presentation/**`, `data/**`, `domain/**`, `helper`, `utils`, `extensions`, `views`, `adapters`, `dialogs`, `widgets`, `services`, `receivers`, `workers`, `enums`, `interfaces`, `chart`, `di`. `res/`에는 `res/layout`에 레이아웃 XML 80개(`res/layout-land`에 12개, XML 파일 전체 221개) |
| `foss` | 6 | `commons/utils/FlavorUtils.kt`, `activities/SettingsActivity.kt`(설정 6페이지), `extensions/ActivityFoss.kt`(무동작 리뷰 흐름), `helper/AlarmWorkExecutor.kt`, `presentation/dev/DevActivity.kt`, `services/NotificationService.kt`. `res/`에는 저장소에 커밋된 `keys.xml`; 날씨 벡터는 `weatherCommon`에서 공유 |
| `gms` | 12 | `activities/SettingsActivity.kt`(Google Drive 포함 7페이지), `extensions/ActivityGms.kt`, `fragments/SettingsGMSBackupFragment.kt`, `helper/AlarmWorkExecutor.kt`, `helper/DriveServiceHelper.kt`, `helper/GoogleAuthManager.kt`, `presentation/dev/DevActivity.kt`, `services/BackupPhotoService.kt`, `services/CalendarSyncService.kt`, `services/FullBackupService.kt`, `services/RecoverPhotoService.kt`, `services/NotificationService.kt`. 매니페스트에 서비스 4개를 추가 |
| `gmsProd` | 2 | `commons/utils/FlavorUtils.kt`(전체 심벌 매핑), `helper/GmsProdSymbolItems.kt`(감정·일상·음식·여가·풍경·기호·국기 심벌 항목). `res/`에는 9갈래 심벌 297개(빈 레이블 11개 포함)와 빈 심벌 `0|선택안함`의 라벨을 담은 13개 로케일 `strings.xml`, `color_picker_circle.xml`, 대시보드 백업 페이지 레이아웃 2개. 플레이버별 `arrays_symbol.xml`은 저장소에서 완전히 제거됐습니다 |
| `gmsDev` | 1 | `commons/utils/FlavorUtils.kt`(날씨와 할 일 심벌만). `res/`에는 저장소에 커밋된 `keys.xml`; 날씨 벡터는 `weatherCommon`에서 공유 |
| `weatherCommon` | 0 | res 전용 소스셋: 라이선스 제약 없는 2D 플랫 벡터 날씨 심벌 XML 15개(`res/drawable/`). `foss`와 `gmsDev`만 이 소스셋을 합치고, `gmsProd`·`lab`은 기존 Flaticon 날씨 아이콘 10개를 그대로 씁니다 |
| `lab` | 4 | `api/models/CommitRequest.kt`, `api/models/Contents.kt`, `api/services/GitHubRepos.kt`, `extensions/ActivityLab.kt`(GitHub로 마크다운 동기화) |
| `dummy` | 1 | `extensions/ActivityDummy.kt` — `lab` 외 플레이버용 무동작 `pushMarkDown` / `syncMarkDown` |

release 빌드는 R8(`isMinifyEnabled`)와 리소스 축소를 켜고, `local.properties`의 `config` 서명 설정으로 서명합니다(`-PciBuild=true` 빌드에 키스토어가 없으면 debug 서명). 코드는 다음 계층으로 나뉩니다. 의존 방향은 Presentation → Domain → Data이고, 플랫폼 패키지(`services`, `receivers`, `workers`, `widgets`)와 공용 지원 패키지가 나란히 있습니다.

```mermaid
flowchart TB
    subgraph PRES["Presentation"]
        HOST["activities/ · fragments/<br/>XML Activity와 Fragment"]
        COMPOSE["presentation/**<br/>Compose 화면 · 컴포넌트 · 테마"]
        VM["presentation/**/*ViewModel<br/>@HiltViewModel + ViewModel"]
    end

    subgraph DOMAIN["Domain — 순수 Kotlin, UseCase 계층 없음"]
        MODEL["domain/model<br/>21개 파일 — Diary, Tag, Alarm, DDay, CustomSymbol"]
        REPO_IF["domain/repository<br/>인터페이스 6개 — DiaryRepository, TagRepository, ..."]
    end

    subgraph DATA["Data"]
        REPO_IMPL["data/repository<br/>*RepositoryImpl 6개"]
        DS["data/datasource · data/local/datasource · data/remote/datasource"]
        ROOM["data/local — Room AppDatabase v11<br/>dao · entity · mapper · relations · Migrations"]
    end

    subgraph SUPPORT["플랫폼과 지원"]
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

## 2. 패키지 구조

소스 루트는 `me.blog.korn123.easydiary` 하나(`main`에 패키지 디렉터리 72개)이고, 플레이버 소스셋에만 있는 `me.blog.korn123.commons.utils`(`gmsProd`, `gmsDev`, `foss`에 `FlavorUtils.kt` 1개씩)와 `lab`의 `me.blog.korn123.easydiary.api`(`api.models` 2개, `api.services` 1개)가 더해집니다. 앱 소스셋 전체로는 패키지 디렉터리 75개, `.kt` 파일 384개(`main` 358개 + 플레이버 26개)입니다.

| 패키지 | .kt 파일 | 역할 | 대표 클래스 / 엔트리포인트 |
| --- | --- | --- | --- |
| `me.blog.korn123.commons.utils` | 3 (플레이버 전용) | 플레이버별 심벌 매핑과 날씨 뷰 렌더링 | `FlavorUtils` (`gmsProd`, `gmsDev`, `foss`에 하나씩) |
| `me.blog.korn123.easydiary.activities` | 20 | XML 기반·하이브리드 Activity, 런처 프리셋 하위 클래스, 설정 베이스 | `DiaryMainActivity` (`DiaryMainActivityEasyDiary` / `Dark` / `Green` / `Brown` / `Debug`), `DiaryReadingActivity`, `DiaryEditingActivity`, `DiaryWritingActivity`, `DashboardActivity`, `GalleryActivity`, `StatisticsActivity`, `CustomizationActivity`, `PostcardActivity`, `PostcardViewerActivity`, `BaseSettingsActivity`, `BaseSimpleActivity`, `EasyDiaryActivity`, `ToolbarControlBaseActivity`, `BaseDiaryEditingActivity` |
| `me.blog.korn123.easydiary.adapters` | 15 | RecyclerView·ViewPager2 어댑터(일부 행은 `ComposeView` 호스팅) | `DiaryMainItemAdapter`, `DiaryDashboardItemAdapter`, `DashboardBackupPagerAdapter`, `DashboardChartPagerAdapter`, `DashboardRankPagerAdapter`, `DotIndicatorPager2Adapter` |
| `me.blog.korn123.easydiary.chart` | 1 | 통계 화면 호스트의 베이스 클래스 | `ChartBase` |
| `me.blog.korn123.easydiary.data` | 42 | 데이터 계층(아래 하위 패키지 표 참고) | `data/repository`, `data/local`, `data/remote`, `data/datasource` |
| `me.blog.korn123.easydiary.di` | 2 | Repository와 디스패처용 Hilt 모듈 | `RepositoryModule`, `CoroutineModule` |
| `me.blog.korn123.easydiary.dialogs` | 4 | XML `AlertDialog` 스타일 다이얼로그 | `ColorPickerDialog`, `LineColorPickerDialog`, `WhatsNewDialog`, `Release` |
| `me.blog.korn123.easydiary.domain` | 29 | 도메인 계층(모델과 Repository 인터페이스) | `domain/model`, `domain/repository` |
| `me.blog.korn123.easydiary.enums` | 9 | 앱 전반에서 쓰는 열거형 | `DialogMode`, `DiaryMode`, `ExportOption`, `DateTimeFormat`, `Launcher`, `GridSpanMode` |
| `me.blog.korn123.easydiary.extensions` | 26 | Android 타입용 Kotlin 확장 함수·프로퍼티 | `Context.kt`(Repository 접근자, `config`), `Activity.kt`, `Fragment.kt`, `Diary.kt`, `DiaryPdfExport.kt`, `TextView.kt`, `View.kt` |
| `me.blog.korn123.easydiary.fragments` | 17 | 대시보드·설정 Fragment. 대부분 `ComposeView`를 품은 XML 껍데기 | `SettingsBasicFragment`, `SettingsFontFragment`, `SettingsLockFragment`, `SettingsLocalBackupFragment`, `SettingsScheduleFragment`, `SettingsAppInfoFragment`, `DDayFragment`, `DailySymbolFragment`, `PhotoHighlightFragment`, `DiaryFragment`, `WritingStreakFragment`, `SymbolBarChartFragment`, `TagHorizontalBarChartFragment`, `WeightLineChartFragment`, `WritingBarChartFragment` |
| `me.blog.korn123.easydiary.helper` | 20 | 앱 전역 헬퍼, 설정, 상수, 압축 유틸 | `EasyDiaryApplication` (`@HiltAndroidApp`), `Config`, `Constants`, `ZipHelper`, `ZipCentralDirectory`, `PhotoHighlightManager`, `TransitionHelper`, `ShakeDetector`, `CommonSymbolItems`, `TtfFontFiles`, `FontSizeSpMath` |
| `me.blog.korn123.easydiary.interfaces` | 1 | 콜백 인터페이스 | `LineColorPickerListener` |
| `me.blog.korn123.easydiary.presentation` | 124 | 프레젠테이션 계층: Compose 화면·컴포넌트·테마·ViewModel(아래 참고) | `presentation/main`, `presentation/components`, `presentation/settings`, `presentation/statistics`, ... |
| `me.blog.korn123.easydiary.receivers` | 3 | 브로드캐스트 리시버 | `AlarmReceiver`, `BootCompletedReceiver`, `ExactAlarmPermissionReceiver` |
| `me.blog.korn123.easydiary.services` | 2 | 알림 베이스와 홈 위젯 서비스 | `BaseNotificationService`, `DiaryMainWidgetService` |
| `me.blog.korn123.easydiary.utils` | 21 | 날짜, PDF, 암호화, 사진, 작성 잔디 유틸 | `DateUtils`, `DiaryPdfExporter`, `JasyptUtils`, `BiometricUtils`, `PhotoHighlightUtils`, `StreakUtils`, `ExternalBackupFolder` |
| `me.blog.korn123.easydiary.views` | 17 | 레거시 커스텀 XML 뷰 | `FastScrollRecyclerView`, `SketchpadView`, `ColorPickerSquare`, `FixedCardView`, `SymbolTabStrip`, `MyTextView` |
| `me.blog.korn123.easydiary.widgets` | 2 | `RemoteViews` 기반 홈 화면 위젯(Compose 아님) | `DiaryMainWidget`, `DiaryMainWidgetFactory` |
| `me.blog.korn123.easydiary.workers` | 3 | 전체 백업·복구용 WorkManager 워커 | `FullBackupWorker`, `FullRecoveryWorker`, `BackupOperations` |

**데이터 계층 (`me.blog.korn123.easydiary.data.*`)**

| 패키지 | .kt 파일 | 역할 | 대표 클래스 |
| --- | --- | --- | --- |
| `data.datasource` | 4 | 데이터 소스 인터페이스와 `@LocalDataSource` / `@RemoteDataSource` 한정자 | `DiaryDataSource`, `AlarmDataSource`, `DDayDataSource`, `ActionLogDataSource` |
| `data.local` | 3 | Room 데이터베이스 정의, 타입 컨버터, 마이그레이션 | `AppDatabase`(버전 11, 엔티티 8), `Converters`, `Migrations` (`MIGRATION_1_2` … `MIGRATION_10_11`) |
| `data.local.dao` | 7 | Room DAO | `DiaryDao`, `AlarmDao`, `DDayDao`, `ActionLogDao`, `TagDao`, `CustomSymbolDao`, `TagNameOutcome` |
| `data.local.datasource` | 4 | 로컬 데이터 소스 구현 | `DiaryLocalDataSourceImpl`, `AlarmLocalDataSourceImpl`, `DDayLocalDataSourceImpl`, `ActionLogLocalDataSourceImpl` |
| `data.local.di` | 1 | `AppDatabase`와 DAO를 제공하는 Hilt 모듈 | `DatabaseModule` |
| `data.local.entity` | 8 | Room 엔티티 | `DiaryEntity`, `PhotoUriEntity`, `AlarmEntity`, `ActionLogEntity`, `DDayEntity`, `TagEntity`, `DiaryTagCrossRefEntity`, `CustomSymbolEntity` |
| `data.local.mapper` | 1 | 엔티티 ↔ 도메인 모델 매핑 | `RoomMapper` |
| `data.local.relations` | 3 | Room 관계 조회 결과 | `DiaryWithPhotos`, `TagWithCountRow`, `DiaryCalendarRow` |
| `data.remote.datasource` | 4 | 원격 데이터 소스 스텁(빈 결과 반환) | `DiaryRemoteDataSourceImpl`, `AlarmRemoteDataSourceImpl`, `DDayRemoteDataSourceImpl`, `ActionLogRemoteDataSourceImpl` |
| `data.remote.di` | 1 | 원격 스텁용 Hilt 바인딩 | `RemoteModule` |
| `data.repository` | 6 | Repository 구현체 | `DiaryRepositoryImpl`, `AlarmRepositoryImpl`, `DDayRepositoryImpl`, `ActionLogRepositoryImpl`, `TagRepositoryImpl`, `CustomSymbolRepositoryImpl` |

**도메인 계층 (`me.blog.korn123.easydiary.domain.*`)**

| 패키지 | .kt 파일 | 역할 | 대표 클래스 |
| --- | --- | --- | --- |
| `domain.model` | 23 | 순수 Kotlin 도메인 모델 | `Diary`, `DiarySymbol`, `Tag`, `Alarm`, `DDay`, `CustomSymbol`, `ActionLog`, `PhotoUri`, `AttachedPhotoCrop`, `CustomSymbolPhotoCrop`, `WeightStatistics`, `WritingTimeStatistics`, `SymbolStatistics`, `TagStatistics`, `SketchStroke`, `SketchHistory`, `DiaryPdfSnapshot` |
| `domain.repository` | 6 | ViewModel에 주입되는 Repository 인터페이스 | `DiaryRepository`, `AlarmRepository`, `DDayRepository`, `ActionLogRepository`, `TagRepository`, `CustomSymbolRepository` |

**프레젠테이션 계층 (`me.blog.korn123.easydiary.presentation.*`)**

| 패키지 | .kt 파일 | 역할 | 대표 클래스 |
| --- | --- | --- | --- |
| `presentation.alarm` | 1 | 설정 화면이 함께 쓰는 일정 ViewModel | `AlarmViewModel` |
| `presentation.base` | 1 | Compose 전용 화면의 베이스 클래스 | `EasyDiaryComposeBaseActivity` |
| `presentation.calendar` | 4 | Compose 캘린더와 선택한 날짜 일기 목록 | `CalendarActivity`, `CalendarContent`, `CalendarViewModel`, `SelectedDateEventsActivity` |
| `presentation.components` | 13 | 공용 Compose 컴포넌트(3.1 참고) | `EasyDiaryAlertDialog`, `EasyDiaryActionBar`, `EasyDiaryOutlinedTextField`, `EasyDiaryTextField`, `FloatingSearchBar`, `TagChip`, `ZoomableImage`, `LoadingScreen` |
| `presentation.dday` | 2 | D-Day ViewModel과 Compose 편집 다이얼로그 | `DDayViewModel`, `DDayDialog` (`@Composable DDayDialog`) |
| `presentation.dday.components` | 4 | 대시보드 D-Day 카드 | `DDayCard`, `DDayCardFlow`, `DDayCardItem`, `DDaySection` |
| `presentation.dev` | 4 | 개발자 화면 베이스와 Compose 샘플 | `BaseDevActivity`, `BaseDevViewModel`, `Demo1Activity`, `SelfDevelopmentRepoActivity` |
| `presentation.dev.components` | 4 | 개발자 화면 카드·검색·빌드 정보·액션 로그 다이얼로그 | `DevComponents.kt`, `DevSearchComponents.kt`, `DevBuildInfoComponents.kt`, `ActionLogDialog.kt` |
| `presentation.dev.sample` | 3 | 샘플 일기 카탈로그, 시더, 샘플 사진 선택기 | `SampleDiaryCatalog`, `SampleDiarySeeder`, `SamplePhotoPicker` |
| `presentation.diary` | 3 | XML 화면이 함께 쓰는 일기 ViewModel | `DiaryViewModel`, `DiaryReadViewModel`, `LinkedDiaryViewModel` |
| `presentation.fingerprintlock` | 2 | 지문 잠금 화면 호스트와 ViewModel | `FingerprintLockActivity`, `FingerprintLockViewModel` |
| `presentation.fingerprintlock.components` | 1 | 지문 잠금 Compose 화면 | `FingerprintLockScreen.kt` |
| `presentation.gallery` | 2 | 갤러리 뷰어 호스트와 ViewModel | `GalleryViewPagerActivity`, `GalleryViewPagerViewModel` |
| `presentation.gallery.components` | 1 | 갤러리 뷰어 Compose 화면 | `GalleryViewPagerScreen.kt` |
| `presentation.main` | 2 | Compose로 이전한 메인 화면과 ViewModel | `DiaryMainActivity`, `DiaryMainViewModel` |
| `presentation.main.components` | 8 | 메인 화면 Compose 컴포넌트(3.2 참고) | `MainBottomSheet`, `CompactLayout`, `MediumLayout`, `LegacyItemCard` |
| `presentation.markdown` | 4 | 마크다운 뷰어 호스트, ViewModel, 링크·앵커 해석 | `MarkDownViewerActivity`, `MarkDownViewModel`, `MarkdownAnchor`, `MarkdownLinkResolver` |
| `presentation.markdown.components` | 1 | 마크다운 뷰어 Compose 화면 | `MarkDownViewerScreen.kt` |
| `presentation.photoviewer` | 3 | 사진 페이저 호스트, ViewModel, extras | `PhotoViewPagerActivity`, `PhotoViewPagerViewModel`, `PhotoViewerExtras` |
| `presentation.photoviewer.components` | 2 | 사진 페이저 Compose 화면과 사진 자르기 다이얼로그 | `PhotoViewPagerScreen.kt`, `AttachedPhotoCropDialog.kt` |
| `presentation.pinlock` | 2 | PIN 잠금 화면 호스트와 ViewModel | `PinLockActivity`, `PinLockViewModel` |
| `presentation.pinlock.components` | 1 | PIN 잠금 Compose 화면 | `PinLockScreen.kt` |
| `presentation.postcard` | 2 | 엽서 페이저 호스트와 ViewModel | `PostcardViewPagerActivity`, `PostcardViewPagerViewModel` |
| `presentation.postcard.components` | 1 | 엽서 페이저 Compose 화면 | `PostcardViewPagerScreen.kt` |
| `presentation.settings` | 2 | 빠른 설정 화면과 설정 ViewModel | `QuickSettingsActivity`, `SettingsViewModel` |
| `presentation.settings.components` | 13 | 설정 카드 컴포넌트와 Compose로 이전한 설정 다이얼로그(3.4 참고) | `SimpleSettingCard.kt`, `SwitchSettingCard.kt`, `AlarmSettingCard.kt`, `BackupPasswordDialogs.kt`, `OptionItemDialog.kt` |
| `presentation.sketchpad` | 2 | 스케치패드 호스트와 ViewModel | `SketchpadActivity`, `SketchpadViewModel` |
| `presentation.sketchpad.components` | 1 | 스케치패드 Compose 화면 | `SketchpadScreen.kt` |
| `presentation.statistics` | 5 | 차트 껍데기와 차트 ViewModel | `ChartCardShell`, `SymbolChartViewModel`, `TagTopTenChartViewModel`, `WeightChartViewModel`, `WritingChartViewModel` |
| `presentation.statistics.components` | 5 | 차트 Composable과 체중 차트 계산 | `WritingTimeChart.kt`, `SymbolUsageChart.kt`, `TagTopTenChart.kt`, `WeightLineChart.kt`, `WeightChartMath.kt` |
| `presentation.streak` | 1 | 작성 잔디 ViewModel | `WritingStreakViewModel` |
| `presentation.streak.components` | 1 | 작성 잔디 카드 | `WritingStreakCard.kt` |
| `presentation.symbol` | 5 | 심벌 선택기·커스텀 심벌 편집기 호스트와 ViewModel | `SymbolFilterPickerActivity`, `SymbolFilterPickerViewModel`, `CustomSymbolEditorActivity`, `CustomSymbolEditorViewModel`, `SymbolCategories` |
| `presentation.symbol.components` | 3 | 심벌 선택기, 커스텀 심벌 편집기 화면과 자르기 다이얼로그 | `SymbolFilterPickerScreen.kt`, `CustomSymbolEditorScreen.kt`, `CustomSymbolCropDialog.kt` |
| `presentation.tag` | 2 | 태그 선택기 호스트와 ViewModel | `TagPickerActivity`, `TagPickerViewModel` |
| `presentation.tag.components` | 1 | 태그 선택기 Compose 화면 | `TagPickerScreen.kt` |
| `presentation.tagmanagement` | 2 | 태그 관리자 호스트와 ViewModel | `TagManagementActivity`, `TagManagementViewModel` |
| `presentation.tagmanagement.components` | 1 | 태그 관리자 Compose 화면 | `TagManagementScreen.kt` |
| `presentation.theme` | 1 | Compose 테마 | `EasyDiaryTheme.kt` (`AppTheme`) |
| `presentation.timeline` | 2 | 타임라인 호스트와 ViewModel | `TimelineActivity`, `TimelineViewModel` |
| `presentation.timeline.components` | 3 | 타임라인 화면, 필터 패널, 아이템 카드 | `TimelineScreen.kt`, `TimelineFilterPanel.kt`, `TimelineItemCard.kt` |
| `presentation.tree` | 3 | 트리 타임라인 호스트, 유틸, ViewModel | `TreeTimelineActivity`, `TreeUtils`, `TreeViewModel` |
| `presentation.tree.components` | 1 | 트리 컴포넌트 | `TreeComponent.kt` |

**화면과 데이터 흐름.** Activity나 Fragment가 Compose 화면을 호스팅하고(`setContent`로 직접 또는 XML 레이아웃의 `ComposeView`를 통해), 화면은 ViewModel(`@HiltViewModel` 또는 일반 `ViewModel`)을 관찰합니다. ViewModel은 도메인 Repository 인터페이스에 의존하고, Hilt가 그 인터페이스를 `data/repository` 구현체에 바인딩하며(`di/RepositoryModule`), 구현체는 데이터 소스를 거쳐 Room DAO와 `AppDatabase`에 닿습니다. 설정은 Repository를 거치지 않고 `Config`(`SharedPreferences`)를 읽고 씁니다.

```mermaid
flowchart LR
    subgraph HOSTS["호스트 — Activity 또는 Fragment"]
        H1["activities.DiaryMainActivity<br/>XML 목록 + ComposeView"]
        H2["presentation.timeline.TimelineActivity<br/>setContent"]
        H3["fragments.SettingsBasicFragment<br/>XML 껍데기 + ComposeView"]
    end

    subgraph UI["Compose UI"]
        C1["MainBottomSheet<br/>MainSearchInput · TagFilterBar · MainOptionDialog"]
        C2["TimelineScreen<br/>TimelineFilterPanel · TimelineItemCard"]
        C3["SwitchCard · SimpleCard · RadioGroupCard"]
    end

    subgraph VMS["ViewModel"]
        V1["DiaryMainViewModel · DiaryViewModel"]
        V2["TimelineViewModel"]
        V3["SettingsViewModel"]
    end

    subgraph DOM["Domain"]
        R1["DiaryRepository · TagRepository<br/>인터페이스"]
    end

    subgraph DAT["Data"]
        RI["DiaryRepositoryImpl · TagRepositoryImpl"]
        LDS["*LocalDataSourceImpl"]
        DAO["DiaryDao · TagDao · AlarmDao · ..."]
        DB[("Room AppDatabase v11")]
    end

    subgraph SUP["지원"]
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

## 3. Jetpack Compose 컴포넌트

`@Composable` 함수를 선언한 파일은 71개(`main` 70개 + `gms` 1개: GMS `DevActivity.kt`의 `GoogleMobileService`)이고, `@Composable` 함수는 모두 217개입니다. `foss` `DevActivity.kt`는 `setContent` 블록에서 공용 컴포넌트를 쓰지만 자체 Composable은 선언하지 않습니다. 아래 표는 각 파일이 선언한 Composable을 `@Preview` 함수까지 포함해 모두 적었습니다.

| 카테고리 | 파일 | @Composable 함수 | 패키지 |
| --- | --- | --- | --- |
| 3.1 테마와 공통 UI | 14 | 25 | `presentation/theme`, `presentation/components` |
| 3.2 메인 화면 | 8 | 12 | `presentation/main/components` |
| 3.3 D-Day와 작성 잔디 카드 | 5 | 17 | `presentation/dday`, `presentation/dday/components`, `presentation/streak/components` |
| 3.4 설정 | 14 | 27 | `presentation/settings`, `presentation/settings/components` |
| 3.5 개발자 모드 | 6 | 25 | `presentation/dev`, `presentation/dev/components`, GMS `presentation/dev` |
| 3.6 기타 Compose 화면과 차트 | 24 | 111 | `presentation/{calendar,fingerprintlock,gallery,markdown,photoviewer,pinlock,postcard,sketchpad,statistics,symbol,tag,tagmanagement,timeline,tree}` |
| **합계** | **71** | **217** | `main` 70개, `gms` 1개 |

### 3.1 테마와 공통 UI

| 파일 | 패키지 | Composable과 역할 | 사용처 / 비고 |
| --- | --- | --- | --- |
| `EasyDiaryTheme.kt` | `presentation.theme` | `AppTheme` — 사용자가 저장한 `Config.primaryColor`, `backgroundColor`, `textColor`로 Material 3 색 구성을 만들어 XML 화면과 Compose 화면이 한 가지 테마를 쓰게 함 | 모든 Compose 화면이 내용을 `AppTheme`으로 감쌈. 다만 몇몇 XML 호스팅 `ComposeView` 버튼(GalleryActivity, PostcardViewerActivity, BaseSettingsActivity)은 버튼 Composable을 직접 호출 |
| `TopAppBar.kt` | `presentation.components` | `EasyDiaryActionBar`, `EasyDiaryLargeActionBar` — 뒤로가기 또는 닫기 아이콘이 있는 앱 스타일 상단 앱 바 | Compose 화면(`MarkDownViewerScreen`, 갤러리·사진·엽서 뷰어, 타임라인 등) |
| `Button.kt` | `presentation.components` | `CustomElevatedButton`, `CustomElevatedSquareButton`, `CustomCircleIconButton`, `SymbolIconButton`, `SymbolIcon` — 테마를 따르는 텍스트·정사각·원형·심벌 아이콘 버튼 | `BaseSettingsActivity`, `MainBottomSheet`, `TimelineScreen`, `TreeComponent`, `GalleryActivity`, `PostcardViewerActivity`, `SymbolUsageChart` |
| `BottomToolBarContainer.kt` | `presentation.components` | `BottomToolBarContainer` — 내비게이션 바와 IME 패딩을 더하는 우측 정렬 행 | `MainBottomSheet` |
| `EasyDiaryAlertDialog.kt` | `presentation.components` | `EasyDiaryAlertDialog`, `RowScope.EasyDiaryDialogButton` — 레거시 XML 알림 다이얼로그 모양으로 그린 Compose 다이얼로그 | `TagFilterAllDialog`, `MainOptionDialog`, `TagManagementScreen`, `TreeComponent`, `CustomSymbolEditorScreen`, `SymbolFilterPickerScreen`, `SketchpadScreen`, `WritingStreakCard`, `DashboardDayChoiceDialog`와 설정·D-Day·크롭 Compose 다이얼로그 |
| `EasyDiaryOutlinedTextField.kt` | `presentation.components` | `EasyDiaryOutlinedTextField` — 모든 Compose 화면이 공유하는 한 줄 외곽선 입력란. 최소 48dp(플로팅 라벨이 있으면 56dp)이고 입력 글자와 플레이스홀더가 `SimpleText`처럼 전역 글자 크기(sp)·글꼴·줄간격 설정을 따름(PR #611) | `TagPickerScreen`, `TagManagementScreen`, `CustomSymbolEditorScreen`, `TimelineFilterPanel`, `TagFilterAllDialog`, `DevComponents` |
| `EasyDiaryTextField.kt` | `presentation.components` | `EasyDiaryTextField` — Compose로 이전한 다이얼로그(이슈 #599 Phase 2)가 쓰는 밑줄 입력란. XML 다이얼로그의 `MyEditText`를 대신하며 글자·힌트·캐럿이 같은 설정을 따름 | `DDayDialog`, `BackupPasswordDialogs` |
| `FastScroll.kt` | `presentation.components` | `FastScroll` — 레이지 리스트용 드래그 가능한 스크롤 막대 | `CompactLayout`, `MediumLayout`, `TreeComponent`, `DevComponents`, `Demo1Activity` |
| `FloatingSearchBar.kt` | `presentation.components` | `FloatingSearchBar` — 트리 뷰와 개발자 콘솔이 함께 쓰는 플로팅 검색 바. 기본은 카드 배경색·전역 글자색이고 키보드가 보이거나 검색어가 비어 있지 않으면 `primaryColor`·흰색으로 반전됨. 검색어가 있을 때만 지우기(X) 버튼을 보이고, 키보드가 닫히면 포커스를 해제(처음 붙을 때가 아니라 보임→숨김으로 바뀔 때만)하며, 키보드가 닫힌 채 지우기 버튼을 누를 때도 포커스를 해제(PR #625). 측정한 높이를 `onHeightChanged`로 알려 호스트가 스크롤 콘텐츠의 상단 content padding으로 삼아 첫 항목이 검색 바 아래에서 시작하고 스크롤 시 바 뒤로 지나가게 함 | `TreeComponent`, 두 플레이버의 `DevActivity` |
| `LoadingScreen.kt` | `presentation.components` | `LoadingScreen` — 표시 중에는 Activity 방향을 고정하는 차단형 로딩 오버레이 | XML 오버레이 `partial_compose_loading_screen.xml`(`DiaryMainActivity`, `DiaryReadingActivity`, `DashboardActivity`), `DevActivity`, `SelfDevelopmentRepoActivity`, `TimelineScreen`, `TreeTimelineActivity` |
| `SimpleText.kt` | `presentation.components` | `SimpleText`(텍스트·`AnnotatedString` 두 오버로드) — 저장된 글자 크기(sp), 줄 간격, 글꼴을 따르는 텍스트 | 대부분의 Compose 컴포넌트 |
| `TagChip.kt` | `presentation.components` | `TagChip`, `TagFilterBar`, `TagFilterAllChip`, `TagChipPreview` — 태그 칩과 가로 스크롤 태그 필터 줄 | `MainBottomSheet`, `DiaryMainItemAdapter`, `DiaryDashboardItemAdapter`, `DiaryReadingActivity`, `LegacyItemCard`, `TagManagementScreen`, `TagFilterAllDialog` |
| `TagFilterAllDialog.kt` | `presentation.components` | `TagFilterAllDialog`, `TagFilterAllDialogPreview` — 필터 줄의 모든 태그를 한 번에 보여 주는 다이얼로그 | `MainBottomSheet` |
| `ZoomableImage.kt` | `presentation.components` | `ZoomableImage` — 핀치 줌, 이동, 더블 탭 줌을 지원하는 비트맵 뷰어 | `GalleryViewPagerScreen`, `PhotoViewPagerScreen`, `PostcardViewPagerScreen` |

### 3.2 메인 화면

| 파일 | 패키지 | Composable과 역할 | 사용처 / 비고 |
| --- | --- | --- | --- |
| `MainBottomSheet.kt` | `presentation.main.components` | `MainBottomSheet` — 메인 화면의 바텀시트: 태그 필터 줄, 심벌 버튼, 맨 위/맨 아래/마이크/접기 버튼, 검색 입력, 옵션 다이얼로그, 하단 툴바 | `activities.DiaryMainActivity`(직접)와 `presentation.main.DiaryMainActivity`의 `CompactLayout` / `MediumLayout` |
| `MainSearchInput.kt` | `presentation.main.components` | `MainSearchInput` — 시트 안의 검색 입력. 심벌 제목과 지우기 동작 포함 | `MainBottomSheet` |
| `MainOptionDialog.kt` | `presentation.main.components` | `MainOptionDialog` — 시트 메뉴(엽서, 갤러리, 대시보드, 설정) | `MainBottomSheet` |
| `CollapsedBottomSheetButton.kt` | `presentation.main.components` | `CollapsedBottomSheetButton`, `CollapsedBottomSheetButtonPreview` — 접힌 시트를 다시 여는 플로팅 버튼 | `activities.DiaryMainActivity` |
| `CompactLayout.kt` | `presentation.main.components` | `CompactLayout`, `CompactLayout2` — `WindowWidthSizeClass.Compact`용 일기 목록: LazyColumn 카드, `FastScroll`, `PhotoHighlightCard`, `LegacyDiaryItemCard` | `presentation.main.DiaryMainActivity` |
| `MediumLayout.kt` | `presentation.main.components` | `MediumLayout` — `WindowWidthSizeClass.Medium`용으로 행 배치를 쓰는 더 넓은 일기 목록 | `presentation.main.DiaryMainActivity` |
| `LegacyItemCard.kt` | `presentation.main.components` | `LegacyDiaryItemCard`, `LegacyDiarySubItemCard`, `PhotoHighlightCard` — 레거시 XML 일기 아이템을 `AndroidView`로 감싸고 Compose 태그 칩을 붙인 래퍼 | `CompactLayout`, `MediumLayout`, `DiaryReadingActivity`, `Demo1Activity`, `DevComponents` |
| `PhotoHighlightScrollBehavior.kt` | `presentation.main.components` | `rememberPhotoHighlightScrollBehavior` — 포토 하이라이트 헤더의 접힘 스크롤 동작 | `CompactLayout` |

### 3.3 D-Day와 작성 잔디 카드

| 파일 | 패키지 | Composable과 역할 | 사용처 / 비고 |
| --- | --- | --- | --- |
| `DDayDialog.kt` | `presentation.dday` | `DDayDialog` — D-Day 카드가 여는 추가·편집 다이얼로그. 이름·대상 날짜·남은 일수와 저장된 D-Day의 삭제 버튼을 담고 날짜·시간은 플랫폼 선택기를 연다(이슈 #599 Phase 2, `dialog_dday.xml` 대체) | `DDayFragment` |
| `DDaySection.kt` | `presentation.dday.components` | `DDaySection`, `DdayHorizontalList` — 대시보드의 D-Day 카드를 줄바꿈형 또는 가로형으로 표시 | `DDayFragment` |
| `DDayCardFlow.kt` | `presentation.dday.components` | `DdayCardFlow`, `DdayExpandToggle` — D-Day 카드를 최대 4줄로 묶고 전체 보기/접기를 제공하는 줄바꿈 레이아웃 | `DDaySection`, `DDayCard` |
| `DDayCard.kt` | `presentation.dday.components` | `DdayCard`, `DdayAddLabel`, `DdayContent`, `DdayStatusBadge` — D-Day 카드 하나, 새 D-Day 카드, 상태 배지 | `DDaySection` |
| `WritingStreakCard.kt` | `presentation.streak.components` | `WritingStreakCard`, `StreakRuleChips`, `StreakRuleChip`, `StreakStatusBadge`, `StreakHeatmap`, `StreakMonthLabels`, `StreakDayDiaryDialog`, `WritingStreakCardPreview` — 히트맵과 날짜별 일기 다이얼로그가 있는 작성 잔디 카드 | `WritingStreakFragment`(대시보드와 통계) |

### 3.4 설정

| 파일 | 패키지 | Composable과 역할 | 사용처 / 비고 |
| --- | --- | --- | --- |
| `QuickSettingsActivity.kt` | `presentation.settings` | `QuickSettings`, `QuickSettingsPreview` — `SwitchCard`와 `SimpleCard`를 격자로 보여 주는 빠른 설정 화면 | `QuickSettingsActivity`(디버그 하단 툴바에서 진입) |
| `SimpleSettingCard.kt` | `presentation.settings.components` | `CardContainer`, `CategoryTitleCard`, `SimpleCard`, `SimpleCardWithImage` — 카드 컨테이너, 카테고리 제목, 누르는 단순 카드 | 설정 Fragment, `DevActivity`, `DevComponents`, `DiaryReadingActivity`, `CalendarContent`, `Demo1Activity`, `QuickSettingsActivity` |
| `SwitchSettingCard.kt` | `presentation.settings.components` | `SwitchCard`, `SwitchCardWithImage`, `SwitchCardTodo` — 스위치 설정 카드 | `SettingsBasicFragment`, `SettingsFontFragment`, `SettingsLockFragment`, `QuickSettingsActivity`, `DevComponents` |
| `RadioSettingCard.kt` | `presentation.settings.components` | `RadioGroupCard` — 라디오 그룹 설정 카드 | `SettingsBasicFragment` |
| `FontSettingCard.kt` | `presentation.settings.components` | `ScrollableCard`, `LineSpacing`, `FontSize` — 글꼴·표시 슬라이더 | `SettingsFontFragment`, `DevComponents`(`ScrollableCard`) |
| `AlarmSettingCard.kt` | `presentation.settings.components` | `AlarmCard` — 일정 카드 하나 | `SettingsScheduleFragment`, `DevComponents` |
| `AlarmPermissionWarningCard.kt` | `presentation.settings.components` | `AlarmPermissionWarningCard` — 알림 또는 정확한 알람 권한이 없을 때의 경고 카드 | `SettingsScheduleFragment` |
| `SymbolSettingCard.kt` | `presentation.settings.components` | `SymbolCard` — 심벌 미리보기 카드 | `DevComponents` |
| `SettingsBottomSpacer.kt` | `presentation.settings.components` | `SettingsBottomSpacer` — 설정 스크롤용 하단 여백 | 설정 Fragment, `SettingsGMSBackupFragment`, `CustomSymbolEditorScreen`, `TagManagementScreen` |
| `BackupPasswordDialogs.kt` | `presentation.settings.components` | `BackupPasswordDialog`, `RecoveryPasswordDialog`, `PasswordFieldRow` — 선택적 ZIP 비밀번호를 두 번 입력받는 백업 다이얼로그와 복구 다이얼로그의 비밀번호 입력(이슈 #599 Phase 2, `dialog_backup_password.xml`·`dialog_recovery_password.xml` 대체) | `SettingsLocalBackupFragment`, `SettingsGMSBackupFragment` |
| `DeleteRealmFilesDialog.kt` | `presentation.settings.components` | `DeleteRealmFilesDialog` — 체크박스로 데이터베이스 백업 파일을 골라 지우는 다이얼로그와 재확인 경고(이슈 #599 Phase 2, `dialog_delete_realm_files.xml`·`item_simple_checkbox.xml` 대체) | `SettingsLocalBackupFragment` |
| `FontSettingDialog.kt` | `presentation.settings.components` | `FontSettingDialog`, `FontSettingRow` — 앱 글꼴과 사용자가 추가한 TTF 목록에서 글꼴을 고르는 다이얼로그(이슈 #599 Phase 2, `dialog_fonts.xml` 대체) | `SettingsFontFragment` |
| `OptionItemDialog.kt` | `presentation.settings.components` | `OptionItemDialog`, `OptionItemRow` — 목록에서 값 하나를 고르는 단일 선택 다이얼로그(이슈 #599 Phase 2, `dialog_option_item.xml`·`item_check_label.xml` 모양의 Compose 구현) | `SettingsBasicFragment`, `FontSettingDialog` |
| `RealmFilesDialog.kt` | `presentation.settings.components` | `RealmFilesDialog`, `RealmFileRow` — 복원할 데이터베이스 백업 파일을 고르는 다이얼로그(이슈 #599 Phase 2, `dialog_realm_files.xml`·`item_realm_file.xml` 대체) | `SettingsLocalBackupFragment`, `SettingsGMSBackupFragment` |

### 3.5 개발자 모드

| 파일 | 패키지 | Composable과 역할 | 사용처 / 비고 |
| --- | --- | --- | --- |
| `DevComponents.kt` | `presentation.dev.components` | `RefactoringBacklog`, `SampleDiaryData`, `Etc`, `ExportRealmToJson`, `DevModeSettings`, `ComposeDemo`, `Notification`, `LocationManager`, `AlertDialog`, `DebugToast`, `CustomLauncher`, `Coroutine`, `FingerPrint` — 개발자 화면의 카드 섹션 13개. 각 섹션이 `LocalDevSearchQuery`로 걸러짐 | 두 플레이버의 `DevActivity` |
| `DevSearchComponents.kt` | `presentation.dev.components` | `LocalDevSearchQuery`, `DevSectionSearch` — 개발 카드를 거르고 빈 섹션을 숨기는 검색어 로컬과 섹션 필터(Composable은 선언하지 않으며, 검색 필드는 PR #622의 `primaryColor` 고정 헤더를 대체한 공용 `FloatingSearchBar`) | `DevComponents`, 두 플레이버의 `DevActivity` |
| `DevBuildInfoComponents.kt` | `presentation.dev.components` | `DevBuildInfoCard`, `BuildInfoEntryColumn` — 버전·버전 코드·flavor·빌드 타입·커밋·Android·제조사·모델·커밋 제목을 2컬럼으로 보여 주는 상단 빌드 정보 요약 카드. PR #622에서 상단 툴바와 `Check Build Info` 카드를 대체 | 두 플레이버의 `DevActivity` |
| `ActionLogDialog.kt` | `presentation.dev.components` | `ActionLogDialog` — `Etc` 섹션의 `Action Log` 카드가 여는 기록 목록 다이얼로그(이슈 #599 Phase 2) | 두 플레이버의 `DevActivity` |
| `DevActivity.kt` | `presentation.dev` (gms 소스셋) | `GoogleMobileService` — Google 로그인·동기화 확인용 GMS 전용 카드 | GMS `DevActivity`. foss `DevActivity`는 이 Composable 없이 같은 공용 카드를 호스팅 |
| `Demo1Activity.kt` | `presentation.dev` | `NestedScrollConnection`, `FullScreenWithEdgeToEdge`, `FastScrollLazyColumnSample1`, `FastScrollLazyColumnSample2`, `FastScrollLazyColumnSample3`, `LargeTopAppBarSample` — Compose 샘플 | `Demo1Activity`(매니페스트 등록) |
| `SelfDevelopmentRepoActivity.kt` | `presentation.dev` | `SelfDevelopmentRepo`, `SelfDevelopmentRepoContent` — `TreeContent`로 만든 저장소 탐색 화면 | `SelfDevelopmentRepoActivity`(매니페스트 등록) |

### 3.6 기타 Compose 화면과 차트

| 파일 | 패키지 | Composable과 역할 | 사용처 / 비고 |
| --- | --- | --- | --- |
| `CalendarContent.kt` | `presentation.calendar` | `navigationBottomPadding`, `CalendarScreen`, `CalendarContent`, `DashboardDayChoiceDialog`, `SelectedDateEventsSection`, `DaysOfWeekTitle`, `MonthHeader`, `DayContent` — 월 캘린더, 재사용 가능한 캘린더 본문, 선택한 날짜의 일기 목록 | `CalendarActivity`(`CalendarScreen`), `DailySymbolFragment`(`CalendarContent`), `SelectedDateEventsActivity`(`SelectedDateEventsSection`) |
| `SelectedDateEventsActivity.kt` | `presentation.calendar` | `SelectedDateEventsScreen` — 선택한 캘린더 날짜의 일기 목록 | `SelectedDateEventsActivity` |
| `FingerprintLockScreen.kt` | `presentation.fingerprintlock.components` | `FingerprintLockScreen`, `FingerprintLockScreenUnlockPreview`, `FingerprintLockScreenSettingPreview` — 지문 잠금·설정 화면 | `FingerprintLockActivity` |
| `PinLockScreen.kt` | `presentation.pinlock.components` | `PinLockScreen`, `LauncherInfoMessage`, `PinBoxesRow`, `KeypadGrid`, `KeypadRow`, `KeypadBottomRow`, `KeypadButton`, `PinLockScreenPortraitPreview`, `PinLockScreenLandscapePreview` — 6자리 PIN 화면과 키패드 | `PinLockActivity` |
| `GalleryViewPagerScreen.kt` | `presentation.gallery.components` | `GalleryViewPagerScreen`, `GalleryViewPagerLoading`, `GalleryViewPagerContent`, `GalleryViewPagerScreenPreview` — `ZoomableImage`를 쓰는 페이징 갤러리 뷰어 | `GalleryViewPagerActivity` |
| `PhotoViewPagerScreen.kt` | `presentation.photoviewer.components` | `PhotoViewPagerScreen`, `PhotoViewPagerScreenPreview` — `ZoomableImage`를 쓰는 전체 화면 사진 페이저 | `PhotoViewPagerActivity` |
| `AttachedPhotoCropDialog.kt` | `presentation.photoviewer.components` | `AttachedPhotoCropDialog`, `CropCanvas` — 첨부 사진의 전체 화면 자르기 편집기. `자유`·`1:1`·`4:3`·`16:9`과 90° 회전을 제공하고, 화면의 자르기 상자는 저장할 때 쓰는 `AttachedPhotoCrop` 규칙과 같은 값을 계산함 | `PhotoViewPagerScreen` |
| `PostcardViewPagerScreen.kt` | `presentation.postcard.components` | `PostcardViewPagerScreen`, `PostcardViewPagerScreenPreview` — `ZoomableImage`를 쓰는 엽서 페이지 뷰어 | `PostcardViewPagerActivity` |
| `MarkDownViewerScreen.kt` | `presentation.markdown.components` | `MarkDownViewerScreen`, `MarkDownViewerScreenPreview` — FAQ, 라이선스, 릴리스 노트에 쓰는 Markdown(Markwon) 뷰어 | `MarkDownViewerActivity` |
| `SketchpadScreen.kt` | `presentation.sketchpad.components` | `SketchpadScreen`, `SketchpadToolbar`, `SketchColorPalette`, `SketchStrokeWidthSelector`, `SketchEraserToggle`, `SketchHistoryActions`, `SketchpadToolbarPreview` — 내장 스케치패드(이슈 #260) | `SketchpadActivity` |
| `CustomSymbolEditorScreen.kt` | `presentation.symbol.components` | `CustomSymbolEditorScreen`, `DeleteConfirmDialog`, `CustomSymbolEditorScreenPreview` — 커스텀 심벌 추가·편집(이슈 #352) | `CustomSymbolEditorActivity` |
| `CustomSymbolCropDialog.kt` | `presentation.symbol.components` | `CustomSymbolCropDialog`, `CustomSymbolCropViewport` — 커스텀 심벌로 저장할 사진의 1:1 정사각형을 고르는 다이얼로그. 한 손가락 끌기와 1x–4x 핀치 확대를 지원함(이슈 #352) | `CustomSymbolEditorScreen` |
| `SymbolFilterPickerScreen.kt` | `presentation.symbol.components` | `SymbolFilterPickerScreen`, `SelectedSymbolItem` — 심벌 선택기 | `SymbolFilterPickerActivity` |
| `TagPickerScreen.kt` | `presentation.tag.components` | `TagPickerScreen`, `TagRow`, `CreateTagRow`, `TagPickerScreenPreview` — 일기의 태그 선택·생성(이슈 #270) | `TagPickerActivity` |
| `TagManagementScreen.kt` | `presentation.tagmanagement.components` | `TagManagementScreen`, `AddTagRow`, `TagRow`, `EditTagRow`, `TagManagementScreenPreview` — 태그 관리자(이슈 #270) | `TagManagementActivity`(`SettingsBasicFragment`에서 진입) |
| `TimelineScreen.kt` | `presentation.timeline.components` | `TimelineScreen` — 필터 패널과 아이템 카드를 배치하는 타임라인 화면 | `TimelineActivity` |
| `TimelineFilterPanel.kt` | `presentation.timeline.components` | `TimelineFilterPanel`, `StartDateInput`, `EndDateInput`, `SearchQueryInput`, `DiarySymbolInput`, `ActionButtons`, `TimelineFilterPanelPreview` — 날짜·검색어·심벌 필터 패널 | `TimelineScreen` |
| `TimelineItemCard.kt` | `presentation.timeline.components` | `TimelineItemCard` — 타임라인의 일기 카드 하나 | `TimelineScreen` |
| `TreeTimelineActivity.kt` | `presentation.tree` | `TreeTimeline`, `TreeTimelineContent` — 일기 연결 트리 타임라인 화면 | `TreeTimelineActivity` |
| `TreeComponent.kt` | `presentation.tree.components` | `TreeContent`, `TreeCard`, `NodeHeaderRow`, `OptionDialog`, `OptionSwitchRow`, `BottomToolBar`, `MarkDownSyncResultDialog` — 트리 뷰, 옵션 다이얼로그와 `lab` 폴더 동기화 결과 요약 다이얼로그(상단 검색 바는 공용 `FloatingSearchBar`) | `TreeTimelineActivity`, `SelfDevelopmentRepoActivity` |
| `WritingTimeChart.kt` | `presentation.statistics.components` | `WritingTimeChart`, `WritingTimeChartBody`, `WritingTimeTallChart`, `WritingSegmentSummary`, `WritingSegmentCell`, `WritingTimeSummaryBar`, `WritingTimeSeries`, `segmentLabel`, `WritingTimeChartDashboardPreview`, `WritingTimeChartPreview`, `WritingTimeChartLandscapePreview` — 대시보드와 통계 화면이 함께 쓰는 24시간 작성시간 차트 | `WritingBarChartFragment`, `DashboardChartPagerAdapter` |
| `SymbolUsageChart.kt` | `presentation.statistics.components` | `SymbolUsageChart`, `SymbolRanking`, `SymbolSummary`, `SymbolUsageRow`, `SymbolUsageBar`, `SymbolUsageChartDashboardPreview`, `SymbolUsageChartPreview` — 심벌 전체 통계 행 | `SymbolBarChartFragment`, `DashboardChartPagerAdapter` |
| `TagTopTenChart.kt` | `presentation.statistics.components` | `TagTopTenChart`, `TagChartBody`, `BalancedVerticalChart`, `TagRing`, `TagRingCenter`, `TagLegend`, `TagLegendRow`, `CompactTagLegend`, `ChartLegendTagChip`, `TagTopTenChartDashboardPreview`, `TagTopTenChartPreview`, `TagTopTenChartWidePreview` — 태그 TOP 10 링과 범례 | `TagHorizontalBarChartFragment`, `DashboardChartPagerAdapter` |
| `WeightLineChart.kt` | `presentation.statistics.components` | `WeightLineChart`, `WeightChartContent`, `WeightSeriesLegend`, `WeightPlot`, `WeightLineChartDashboardPreview`, `WeightLineChartPreview`, `WeightLineChartMonthlyPreview` — 체중 심벌 일기의 제목에서 읽은 체중 꺾은선 차트 | `WeightLineChartFragment`, `DashboardChartPagerAdapter` |

### Compose 화면 구성

아래 다이어그램은 주요 호스트가 어떤 카드와 컴포넌트를 조합하는지 보여 줍니다. 설정 페이지는 `ComposeView` 하나를 품은 XML Fragment에 있고, `BaseDevActivity` 역시 `activity_base_dev.xml` 안에 개발자 화면을 담습니다.

```mermaid
flowchart TB
    subgraph MAIN["메인 — activities.DiaryMainActivity (하이브리드)"]
        DMA["activities.DiaryMainActivity<br/>XML 목록 + ComposeView"]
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

    subgraph DASH["대시보드와 통계 — ComposeView를 품은 Fragment"]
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

    subgraph SET["설정 — activities.SettingsActivity"]
        SA["SettingsActivity<br/>ViewPager2 + Fragment"]
        SA --> SBF2["SettingsBasicFragment<br/>SwitchCard · SwitchCardTodo · SimpleCard · RadioGroupCard"]
        SA --> SFF["SettingsFontFragment<br/>FontSize · LineSpacing · SimpleCard · SwitchCard"]
        SA --> SLF["SettingsLockFragment<br/>SwitchCard"]
        SA --> SLB["SettingsLocalBackupFragment<br/>SimpleCard"]
        SA --> SSF["SettingsScheduleFragment<br/>AlarmCard · AlarmPermissionWarningCard"]
        SA --> SAI["SettingsAppInfoFragment<br/>SimpleCard"]
        SA --> GMS["SettingsGMSBackupFragment (gms)<br/>SimpleCard · SimpleCardWithImage"]
        SA --> ADD["BaseSettingsActivity<br/>CustomElevatedButton"]
    end

    subgraph DEV["개발자 모드 — presentation.dev.DevActivity"]
        DA["DevActivity (foss / gms)"]
        DA --> FSB["FloatingSearchBar (트리 뷰와 공용)"]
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

## 4. XML과 Compose 혼용 현황

`GEMINI.md`는 새 UI를 모두 Compose로 쓰도록 하고 기존 XML 레이아웃은 이전하기 전까지 유지하도록 하므로 앱은 두 방식을 섞어 씁니다. `res/layout`과 `res/layout-land` 아래 레이아웃 XML 28개가 `ComposeView`를 품고 있으며, 아래 표는 매니페스트에 등록된 Activity별 현황입니다.

| Activity | 매니페스트 이름 | 방식 | Compose 내용 / 비고 |
| --- | --- | --- | --- |
| `activities.DiaryMainActivity` (+ `DiaryMainActivityEasyDiary`, `Dark`, `Green`, `Brown`, `Debug`) | `.activities.DiaryMainActivity`. 런처 별칭은 프리셋 하위 클래스를 가리킴 | 하이브리드 | XML `FastScrollRecyclerView` 일기 목록(`DiaryMainItemAdapter`) + Compose `MainBottomSheet`, `CollapsedBottomSheetButton`, `LoadingScreen`. 행마다 태그 칩을 `ComposeView`로 표시 |
| `presentation.main.DiaryMainActivity` | `.presentation.main.DiaryMainActivity` | Compose | Compose로 이전한 메인 화면(Compact / Medium 레이아웃). 개발자 화면 `Mig DiaryMain` 카드로 진입. `Expanded` 분기는 빈 자리표시자 |
| `activities.DiaryReadingActivity` | `.activities.DiaryReadingActivity` | 하이브리드 | XML 읽기 화면 + `ComposeView`에 `TagChip`, `CategoryTitleCard`, `LegacyDiarySubItemCard`. `LoadingScreen` 오버레이 |
| `activities.DiaryEditingActivity`, `activities.DiaryWritingActivity` | `.activities.DiaryEditingActivity`, `.activities.DiaryWritingActivity` | XML | `BaseDiaryEditingActivity`가 `activity_base_diary_editing.xml`을 인플레이트 |
| `foss` / `gms` `SettingsActivity` | `.activities.SettingsActivity` | 하이브리드 | `BaseSettingsActivity` XML + ViewPager2. 모든 설정 페이지가 `ComposeView`를 품은 Fragment. 툴바 `buttonAddSchedule`은 `CustomElevatedButton`을 담은 ComposeView. `gms` 플레이버는 Google Drive 페이지를 더함(7페이지 대 6페이지) |
| `activities.StatisticsActivity` | `.activities.StatisticsActivity` | 하이브리드 | XML 호스트 + 차트 Fragment(`ChartCardShell` + `ComposeView`): WritingTimeChart, SymbolUsageChart, TagTopTenChart |
| `activities.DashboardActivity` | `.activities.DashboardActivity` | 하이브리드 | XML 페이저 호스트 + Fragment: D-Day(`DDaySection`), 작성 잔디(`WritingStreakCard`), 날짜별 심벌 캘린더(`CalendarContent`), `DashboardChartPagerAdapter`를 통한 차트, `LoadingScreen` |
| `activities.CustomizationActivity` | `.activities.CustomizationActivity` | XML | 테마·색상 설정 |
| `activities.GalleryActivity` | `.activities.GalleryActivity` | 하이브리드 | XML 격자 + `ComposeView` 버튼(`Manage Links`, 연결 없는 사진 삭제). 바텀시트 다이얼로그에도 `ComposeView` |
| `activities.PostcardViewerActivity` | `.activities.PostcardViewerActivity` | 하이브리드 | XML 엽서 목록 + `ComposeView` 삭제 버튼 |
| `activities.PostcardActivity` | `.activities.PostcardActivity` | XML | 사진으로 엽서 만들기 |
| `presentation.settings.QuickSettingsActivity` | `.presentation.settings.QuickSettingsActivity` | Compose | 빠른 설정 격자 |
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
| `presentation.dev.DevActivity` | `.presentation.dev.DevActivity` | Compose | `BaseDevActivity`(`activity_base_dev.xml`에 `ComposeView` 하나)가 호스팅. `foss`와 `gms` 구현이 따로 있음 |
| `presentation.dev.SelfDevelopmentRepoActivity` | `.presentation.dev.SelfDevelopmentRepoActivity` | Compose | `SelfDevelopmentRepo` |
| `presentation.dev.Demo1Activity` | `.presentation.dev.Demo1Activity` | Compose | Compose 샘플 |

**XML 레이아웃 안의 다른 Compose 접점**

| 레이아웃 / 위치 | Compose 내용 | 호스트 |
| --- | --- | --- |
| `item_diary_main.xml` | 일기 카드마다 `TagChip` 줄 | `DiaryMainItemAdapter` |
| `item_diary_main_mig.xml` | 일기 카드마다 `TagChip` 줄 | `LegacyItemCard`(`presentation.main.DiaryMainActivity`) |
| `item_diary_dashboard.xml` | 일기 카드마다 `TagChip` 줄 | `DiaryDashboardItemAdapter` |
| `partial_compose_loading_screen.xml` | `LoadingScreen` | `activity_diary_main.xml`, `activity_diary_reading.xml`, `activity_dashboard.xml`에서 include |
| `activity_diary_main.xml` / `layout-land/activity_diary_main.xml` | `MainBottomSheet` 또는 `CollapsedBottomSheetButton` | `activities.DiaryMainActivity` |
| `activity_base_settings.xml` | `CustomElevatedButton`(`buttonAddSchedule`) | `BaseSettingsActivity` |
| `activity_gallery.xml`, `dialog_setting_gallery.xml` | `CustomElevatedButton` | `GalleryActivity` |
| `activity_postcard_viewer.xml` | `CustomElevatedButton` | `PostcardViewerActivity` |
| `fragment_settings_*.xml`, `fragment_settings_backup_gms.xml` | 설정 카드 | `Settings*Fragment` |
| `fragment_dday.xml`, `fragment_daily_symbol.xml`, `fragment_diary_read.xml`, `fragment_writing_streak.xml`, `fragment_*chart.xml`, `activity_base_dev.xml` | 위 화면들의 내용 | 대시보드·통계·개발자 Fragment |

**Compose가 아닌 곳:** `widgets/`(`DiaryMainWidget`, `DiaryMainWidgetFactory`)는 `RemoteViews` 홈 화면 위젯이고, `dialogs/`(`ColorPickerDialog`, `LineColorPickerDialog`, `WhatsNewDialog`, `Release`)는 XML `AlertDialog` / `BottomSheetDialog` 래퍼이며, `views/`(17개 파일)는 레거시 커스텀 XML 뷰이고, `adapters/`는 XML RecyclerView / ViewPager2 어댑터입니다(위에서 적은 일부 행만 `ComposeView`를 호스팅).

## 5. 스캔 수치와 검증

이 문서의 수치는 기준 커밋을 정적으로 스캔한 결과입니다. 문서 변경이라 빌드나 테스트 실행은 필요하지 않았습니다.

| 항목 | 수치 |
| --- | --- |
| 스캔한 앱 소스셋 | 8개(`main`, `foss`, `gms`, `gmsProd`, `gmsDev`, `lab`, `dummy`, `weatherCommon` — res 전용으로 `.kt` 없음) |
| 앱 소스셋 전체 패키지 디렉터리 / `.kt` 파일 | 75 / 384 |
| 공유 날씨 벡터(`weatherCommon`) | 15 |
| `main` 패키지 디렉터리 / `.kt` 파일 | 72 / 358 |
| 플레이버 `.kt` 파일 | 26 (`foss` 6, `gms` 12, `gmsProd` 2, `gmsDev` 1, `lab` 4, `dummy` 1) |
| 단위 테스트 / 계측 테스트 파일(위 표에는 미포함) | 49 (`test`) / 10 (`androidTest`) |
| `@Composable` 파일 | 71 (`main` 70 + `gms` 1) |
| `@Composable` 함수 | 219 |
| `ComposeView`를 품은 레이아웃 XML | 28 (`layout-land` 변형 포함) |
| Room 스키마 버전 / 엔티티 | 11 / 8 |

이 문서를 위해 한 정적 검토: 모든 표의 행을 기준 커밋의 파일과 대조했고, 모든 `@Composable` 이름은 소스 선언에서 추출했으며, Mermaid 블록은 괄호 균형과 따옴표 라벨을 점검했고, 영문판과 한국어판의 섹션·표·다이어그램 구조가 같은지 확인했습니다.
