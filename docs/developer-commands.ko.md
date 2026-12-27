# 자주 쓰는 개발자 명령어

[English](developer-commands.en.md) · **한국어**

이 문서는 Easy Diary 저장소에서 자주 쓰는 개발자 명령어를 한곳에 모은 정본(SSOT)입니다. 빌드와 플레이버, 단위 테스트, 실기기 계측 테스트(`androidTest`), R8 설정 분석, ADB와 무선 디버깅, 릴리스 문자열 동기화 같은 유틸리티 명령을 다룹니다. GitHub Wiki의 `자주 쓰는 명령어`(한국어)·`Developer Commands`(영어) 페이지는 이 문서를 미러링한 열람용 사본입니다.

- **기준:** `origin/develop`의 [`1767d5ab934c6f698c76e0ec4c0327e79cc07bd3`](https://github.com/hanjoongcho/aaf-easydiary/commit/1767d5ab934c6f698c76e0ec4c0327e79cc07bd3) (2026-12-27, PR #569 머지).
- **확인한 파일:** `app/build.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradlew`·`gradlew.bat`, `app/src/main/AndroidManifest.xml`, `app/proguard-rules.pro`, `.github/workflows/foss-release-ci.yml`, `.editorconfig`, `docs/build-guide.{ko,en}.md`, `docs/test-cases.{ko,en}.md`, `.agents/skills/release-process/SKILL.md`.
- **같이 보는 문서:** [빌드 가이드](build-guide.ko.md), [실기기 테스트 케이스와 자동화 로드맵](test-cases.ko.md), [기여 규칙](../CONTRIBUTING.md), [AGENTS.md](../AGENTS.md).

## 목차

- [1. 빌드 & flavor](#1-빌드--flavor)
- [2. 단위 테스트 (Unit Test)](#2-단위-테스트-unit-test)
- [3. 실기기 계측 테스트 (Instrumented Test / androidTest)](#3-실기기-계측-테스트-instrumented-test--androidtest)
- [4. R8 / ProGuard 설정 분석](#4-r8--proguard-설정-분석)
- [5. ADB · 실기기 무선 디버깅](#5-adb--실기기-무선-디버깅)
- [6. 기타 유용한 명령어](#6-기타-유용한-명령어)
- [7. 관련 문서](#7-관련-문서)

## 1. 빌드 & flavor

- 저장소의 Gradle 래퍼를 씁니다(Gradle 9.6.0, AGP 9.4.1, Kotlin 2.4.21, JDK 21).
- **macOS·Linux(Git Bash 포함):** `./gradlew <태스크>`
- **Windows PowerShell:** `.\gradlew.bat <태스크>`
- `compileSdk`·`targetSdk`는 37, `minSdk`는 26입니다(`app/build.gradle.kts`).

플레이버는 `mode` 차원 하나에 네 가지가 있고, 빌드 타입은 `debug`·`release` 두 가지입니다. 변형 이름은 플레이버와 빌드 타입을 붙여 `fossDebug`, `gmsProdRelease`처럼 씁니다. `release` 빌드 타입만 R8(`isMinifyEnabled = true`)과 리소스 축소(`isShrinkResources = true`)를 켭니다.

- `foss` — 구글 라이브러리 없음. F-Droid가 빌드하는 대상이고, 새 클론에서 추가 준비 없이 빌드됩니다. 날씨 15·할일 4, 모두 19개 심벌.
- `gmsDev` — 구글 라이브러리 포함. 구글 기능을 개발·확인할 때 쓰며 새 클론에서 바로 빌드됩니다. 날씨 15·할일 4, 모두 19개 심벌.
- `gmsProd` — 구글 라이브러리 포함. Google Play와 GitHub Releases에 배포되는 빌드. 저장소에 없는 `app/src/gmsProd/res/values/keys.xml`과 심벌 그림 292개가 필요합니다.
- `lab` — 구글 라이브러리 포함. 실험용이고 배포하지 않습니다. 코드와 리소스는 `gmsProd`를 그대로 쓰므로 `gmsProd`와 같은 비공개 리소스가 필요합니다.

빌드(`assemble*`):

```bash
./gradlew :app:assembleFossDebug
./gradlew :app:assembleFossRelease
./gradlew :app:assembleGmsDevDebug
./gradlew :app:assembleGmsProdRelease
./gradlew :app:assembleLabRelease
```

Windows PowerShell에서는 `./gradlew`를 `.\gradlew.bat`으로 바꿉니다. 예:

```powershell
.\gradlew.bat :app:assembleLabRelease
```

설치(`install*`, 연결된 기기에 설치):

```bash
./gradlew :app:installFossDebug
./gradlew :app:installGmsDevDebug
./gradlew :app:installLabRelease
```

- `install*` 태스크는 연결된 모든 기기에 설치합니다. 기기가 여러 대면 5절의 `adb -s`로 APK를 골라 설치합니다.
- 산출 APK는 `app/build/outputs/apk/<flavor>/<buildType>/app-<variant>-<versionName>.apk` 이름으로 생깁니다. 예: `app/build/outputs/apk/lab/release/app-labRelease-<versionName>.apk`, `app/build/outputs/apk/foss/release/app-fossRelease-<versionName>.apk`.
- Android Studio에서는 **Build → Select Build Variant**로 변형을 고릅니다.
- 루트 `clean` 태스크: `./gradlew clean`.

CI 빌드(`-PciBuild=true`):

```bash
./gradlew :app:assembleFossRelease -PciBuild=true
```

- 키스토어가 없으면(`local.properties`의 `storeFile` 파일이 없으면) 디버그 키로 서명하고, 플레이버에 CI 접미사를 붙입니다 — 애플리케이션 ID는 `.ci.foss`·`.ci.gms`·`.ci.lab`, 버전 이름은 `-ci.foss`·`-ci.gms`·`-ci.lab`, 앱 이름도 로케일별 `app_name_ci*` 문자열을 씁니다. 배포본과 나란히 설치할 수 있습니다.
- `FOSS Release CI` 워크플로(`.github/workflows/foss-release-ci.yml`)는 `develop` 대상 PR 가운데 `paths-ignore`에 든 파일(`**.md`, `docs/**`, `.agents/**`, `data/**`, 메타데이터·스크린샷, `LICENSE`, `.editorconfig` 등)만 바뀐 PR은 건너뛰고, 그 외 파일이 바뀌면 아래를 실행합니다:

```bash
./gradlew assembleFossRelease -PciBuild=true --no-daemon --info
```

- 비공개 리소스가 없는 클론에서 `lab`을 `-PciBuild=true`로 빌드하면 `gmsDev` 공개 구성으로 컴파일합니다. `gmsProd`는 `-PciBuild=true`여도 `keys.xml`과 심벌 그림이 필요합니다.

## 2. 단위 테스트 (Unit Test)

`app/src/test`의 JVM 테스트는 기기 없이 돕니다. 기준 커밋에서 42개 파일, 438개 `@Test` 메서드입니다([실기기 테스트 케이스와 자동화 로드맵](test-cases.ko.md) 1.3절).

- **macOS·Linux:**

```bash
./gradlew :app:testFossDebugUnitTest
```

- **Windows PowerShell:**

```powershell
.\gradlew.bat :app:testFossDebugUnitTest
```

- `./gradlew test`는 모든 변형의 단위 테스트를 돌립니다. `gmsProd`·`lab` 변형은 비공개 리소스가 있어야 컴파일되므로, 새 클론에서는 `:app:testFossDebugUnitTest`나 `:app:testGmsDevDebugUnitTest`를 씁니다:

```bash
./gradlew :app:testGmsDevDebugUnitTest
```

- **클래스 하나만(macOS·Linux):**

```bash
./gradlew :app:testFossDebugUnitTest --tests "me.blog.korn123.easydiary.utils.StringTranslationTest"
```

- **클래스 하나만(Windows PowerShell):**

```powershell
.\gradlew.bat :app:testFossDebugUnitTest --tests "me.blog.korn123.easydiary.utils.StringTranslationTest"
```

- **메서드 하나만:**

```bash
./gradlew :app:testFossDebugUnitTest --tests "me.blog.korn123.easydiary.utils.StringTranslationTest.checkMissingTranslations"
```

- `--tests` 필터는 큰따옴표로 감쌉니다. 이름에 공백이 든 백틱 메서드도 그대로 쓸 수 있습니다(예: `--tests "me.blog.korn123.easydiary.utils.StreakUtilsTest.an entry of today counts today and the days before it"`).
- `StringTranslationTest`는 13개 로케일 `strings.xml`의 키를 서로 비교해 한쪽에만 있는 키가 있으면 실패합니다. 문자열 리소스를 바꾼 뒤 실행합니다.
- 결과 리포트: `app/build/reports/tests/testFossDebugUnitTest/index.html`, XML 결과는 `app/build/test-results/testFossDebugUnitTest/`.
- 이미 통과한 테스트를 다시 돌리려면 `--rerun-tasks`를 붙입니다.

## 3. 실기기 계측 테스트 (Instrumented Test / androidTest)

`app/src/androidTest`의 계측 테스트는 기기나 에뮬레이터가 필요하고 디버그 빌드에 설치됩니다. 기준 커밋에서 테스트 클래스 8개, `@Test` 36개입니다(헬퍼 `PrefGuard` 포함 9개 파일).

준비:

- 기기를 USB 디버깅으로 연결하거나 무선 디버깅으로 붙이고(5절), 잠금을 푼 뒤 USB 디버깅을 허용합니다.
- `adb devices`에서 대상 기기가 `device`로 보여야 합니다. `unauthorized`·`offline`이면 테스트가 시작되지 않습니다.

- **전체 실행(macOS·Linux):**

```bash
adb devices
./gradlew :app:connectedFossDebugAndroidTest
```

- **전체 실행(Windows PowerShell):**

```powershell
adb devices
.\gradlew.bat :app:connectedFossDebugAndroidTest
```

- GMS 소스셋이 합쳐지는 변형에서 돌리려면 `:app:connectedGmsDevDebugAndroidTest`를 씁니다(`gmsDevDebug`는 새 클론에서 빌드됩니다).
- **클래스 하나만(macOS·Linux):**

```bash
./gradlew :app:connectedFossDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=me.blog.korn123.easydiary.activities.DiaryMainActivityTest
```

- **클래스 하나만(Windows PowerShell, 한 줄):**

```powershell
.\gradlew.bat :app:connectedFossDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=me.blog.korn123.easydiary.activities.DiaryMainActivityTest
```

- **메서드 하나만:** 클래스 이름 뒤에 `#메서드`를 붙입니다. 예: `-Pandroid.testInstrumentationRunnerArguments.class=me.blog.korn123.easydiary.activities.DiaryMainActivityTest#mainScreen_startsAndStaysOpen`

테스트 클래스(기준 커밋 기준, PR #569의 4개 스위트 포함):

- `me.blog.korn123.commons.utils.FontUtilsTest` — 글꼴 표시 이름(2개)
- `me.blog.korn123.easydiary.activities.DiaryCrudTest` — 이탈 확인 팝업과 일기 CRUD(6개). 기기 사용자 데이터 위에서 돌며, 만든 일기는 고유 제목 `ANDROIDTEST-DIARY-<uuid>`로 찾아 지우고 바꾼 SharedPreferences는 `PrefGuard`로 되돌립니다. 새 일기 초안이 남아 있으면 새 일기 쓰기 테스트 5개는 `assumeTrue`로 건너뜁니다.
- `me.blog.korn123.easydiary.activities.DiaryMainActivityTest` — 메인 화면 기동 스모크(1개)
- `me.blog.korn123.easydiary.extensions.MarkdownImageLoaderTest` — 마크다운 이미지 로더 무크래시(4개)
- `me.blog.korn123.easydiary.helper.ZipHelperDecompressTest` — ZIP 경로 안전성(4개)
- `me.blog.korn123.easydiary.settings.SettingEnumRestoreTest` — 문자열 저장 enum 복원(6개)
- `me.blog.korn123.easydiary.storage.BackupRestoreRoundTripTest` — Room·Gson 백업/복원 JSON 왕복(5개, 읽기 전용이라 `importRoomData()`는 호출하지 않음)
- `me.blog.korn123.easydiary.storage.StoragePermissionRemovalTest` — 저장소 권한 제거 확인(8개, API 26과 API 33 이상 기기 모두에서 돈다는 전제)
- `me.blog.korn123.easydiary.testutil.PrefGuard` — 테스트 클래스가 아닌 헬퍼(0개)

자세한 테스트 내용·TC 매핑·데이터 안전 규칙은 [실기기 테스트 케이스와 자동화 로드맵](test-cases.ko.md) 1.2·1.3·4.1절에 있습니다.

## 4. R8 / ProGuard 설정 분석

`release` 빌드 타입은 R8 축소·난독화(`isMinifyEnabled = true`)와 리소스 축소(`isShrinkResources = true`)를 켜고, 규칙은 `app/proguard-rules.pro`에 있습니다.

- **R8 설정 분석(macOS·Linux):**

```bash
./gradlew :app:analyzeGmsProdReleaseR8Config
```

- **R8 설정 분석(Windows PowerShell):**

```powershell
.\gradlew.bat :app:analyzeGmsProdReleaseR8Config
```

- 태스크 이름은 AGP의 `analyze<Variant>R8Config` 규칙을 따릅니다. 새 클론처럼 비공개 리소스가 없는 환경에서는 `foss` 변형으로 돌립니다:

```bash
./gradlew :app:analyzeFossReleaseR8Config
```

  `gmsProd`·`lab` 비공개 리소스가 있으면 `:app:analyzeLabReleaseR8Config`도 같은 방식으로 돌릴 수 있습니다.
- **리포트 경로:** `app/build/reports/r8/r8-config-analyzer-gmsProdRelease.html` — 변형 이름이 파일명에 들어가 `r8-config-analyzer-<variant>.html`이 됩니다.
  - Windows PowerShell: `start app\build\reports\r8\r8-config-analyzer-gmsProdRelease.html`
  - macOS: `open app/build/reports/r8/r8-config-analyzer-gmsProdRelease.html`
  - Linux: `xdg-open app/build/reports/r8/r8-config-analyzer-gmsProdRelease.html`
  - 리포트에서 Shrinking·Optimization·Obfuscation 비율과 `keep` 규칙별 영향(어느 규칙이 클래스·멤버를 얼마나 붙잡고 있는지)을 볼 수 있습니다. `app/proguard-rules.pro`를 바꾸기 전후를 이 리포트로 비교합니다(이슈 #549 기준선 측정도 이 태스크로 했습니다).
- **`mapping.txt`:** `assembleGmsProdRelease`나 `assembleLabRelease`로 릴리스 빌드를 만든 뒤 `app/build/outputs/mapping/<variant>/mapping.txt`(예: `app/build/outputs/mapping/gmsProdRelease/mapping.txt`)에서 난독화 결과를 확인합니다. Gson 모델(`Diary`, `PhotoUri`, `Location`, `Tag`, `DiaryTagLink`, `Alarm`, `DDay`, `ActionLog`, `CustomSymbol`), 문자열로 저장하는 enum(`ActionLogKey`, `DateTimeFormat`, `TimeFormatMode`, `DiaryMode`, `WeightChartMode`), `lab` Retrofit DTO(`me.blog.korn123.easydiary.api.models.**`)의 이름과 필드가 규칙대로 유지되는지 봅니다(수동 TC-SMOKE-13).
- R8 규칙이나 릴리스 빌드를 바꾼 뒤에는 [실기기 테스트 케이스](test-cases.ko.md) 2절의 핵심 스모크 케이스를 실기기에서 확인합니다.
- 태스크가 `keys.xml`이나 `ic_*` 그림을 못 찾으며 실패하면 1절의 비공개 리소스 안내와 [빌드 가이드](build-guide.ko.md)의 문제 해결 절을 봅니다.

## 5. ADB · 실기기 무선 디버깅

ADB는 Android SDK의 `platform-tools`에 있습니다(Windows `<SDK>\platform-tools\adb.exe`, macOS·Linux `<SDK>/platform-tools/adb`). PATH에 없다면 전체 경로로 부릅니다. 아래 `<IP>:<포트>`, `<SDK>`는 자리표시자이며, 자기 기기의 IP·포트나 SDK 경로를 문서·커밋에 적지 않습니다.

- **기기 목록·상태:**

```bash
adb devices
```

  첫 열이 시리얼(무선이면 `<IP>:<포트>`)이고, 상태가 `device`여야 명령이 통합니다. `unauthorized`면 기기에서 USB 디버깅을 허용하고, `offline`이면 연결을 다시 겁니다.

- **무선 디버깅 페어링(Android 11 이상):** 기기의 개발자 옵션 → **무선 디버깅** → **페어링 코드로 기기 페어링**에 뜨는 주소·포트로 페어링한 뒤, 무선 디버깅 화면의 IP 주소·포트로 연결합니다. 페어링 포트와 연결 포트는 서로 다릅니다.

```bash
adb pair <IP>:<페어링포트>
adb connect <IP>:<연결포트>
```

  `adb pair`가 페어링 코드를 물으면 기기에 뜬 코드를 입력합니다.

- **연결 해제:**

```bash
adb disconnect
adb disconnect <IP>:<포트>
```

- **`-s`로 기기 지정(여러 대 연결 시):** `<시리얼 또는 IP:포트>`는 `adb devices` 첫 열의 값입니다.

```bash
adb -s <시리얼 또는 IP:포트> <명령>
```

  예: `adb -s <IP>:<포트> install -r <apk>`

- **데이터를 유지한 재설치(`-r`):**

```bash
adb install -r <apk>
adb -s <IP>:<포트> install -r app/build/outputs/apk/lab/release/app-labRelease-<versionName>.apk
```

- **빌드·설치 후 즉시 실행:**
  - Windows PowerShell:

```powershell
.\gradlew.bat :app:installLabRelease; if ($?) { <SDK>\platform-tools\adb.exe -s <IP>:<포트> shell am start -n me.blog.korn123.easydiary/me.blog.korn123.easydiary.activities.DiaryMainActivity.Brown }
```

  - macOS·Linux:

```bash
./gradlew :app:installLabRelease && adb -s <IP>:<포트> shell am start -n me.blog.korn123.easydiary/me.blog.korn123.easydiary.activities.DiaryMainActivity.Brown
```

  - 실행할 컴포넌트 `me.blog.korn123.easydiary/me.blog.korn123.easydiary.activities.DiaryMainActivity.Brown`은 `app/src/main/AndroidManifest.xml`의 `activity-alias` `.activities.DiaryMainActivity.Brown`(대상 `.activities.DiaryMainActivityBrown`)입니다.
  - 런처 alias는 다섯 개(`.activities.DiaryMainActivity.EasyDiary`·`.Dark`·`.Green`·`.Brown`·`.Debug`)이고, 매니페스트에서 기본으로 켜져 있는 것은 `.activities.DiaryMainActivity.EasyDiary`뿐입니다. 앱에서 런처 아이콘을 바꿀 때 `Context.toggleLauncher()`(`extensions/Context.kt`)가 선택한 alias 하나만 켭니다. 그래서 기기에 선택된 런처 아이콘에 맞는 alias를 적어야 합니다(아이콘을 바꾸지 않았다면 `.Brown` 대신 `.EasyDiary`). `DiaryMainActivity` 자체는 `exported="false"`이고 런처 intent-filter가 없어 alias를 통해서만 시작합니다.
  - `-PciBuild=true`로 만든 CI 빌드는 애플리케이션 ID가 `me.blog.korn123.easydiary.ci.lab` 등으로 바뀌므로 컴포넌트도 그 ID를 씁니다: `me.blog.korn123.easydiary.ci.lab/me.blog.korn123.easydiary.activities.DiaryMainActivity.Brown`.

- **앱 강제 종료(콜드 스타트 확인):**

```bash
adb -s <IP>:<포트> shell am force-stop me.blog.korn123.easydiary
```

- **앱 로그 보기:**

```bash
adb logcat -c
adb -s <IP>:<포트> logcat -s aaf-test aaf-t
adb -s <IP>:<포트> shell pidof -s me.blog.korn123.easydiary
adb -s <IP>:<포트> logcat --pid=<PID>
```

  - 앱 로그 태그는 `aaf-test`(`AAF_TEST`, `helper/Constants.kt`)이고 일부 로그는 `aaf-t`를 씁니다. `-s aaf-test aaf-t`는 그 태그들만 보여 줍니다.
  - 앱 프로세스의 로그를 전부 보려면 `pidof -s me.blog.korn123.easydiary`로 얻은 PID를 `logcat --pid=<PID>`에 넣습니다. 크래시 스택트레이스도 여기에서 나옵니다.
  - 재현 전에 `adb logcat -c`로 버퍼를 비웁니다.

## 6. 기타 유용한 명령어

- **릴리스 문자열 동기화**(`app/build.gradle.kts`의 `release` 그룹, `me.blog.korn123.easydiary.utils.PrepareRelease`; `compileFossDebugKotlin`에 의존하므로 Android SDK와 JDK 21이 필요합니다):

```bash
./gradlew :app:syncReleaseString
./gradlew :app:syncNewString
./gradlew :app:syncReleaseNote
./gradlew :app:prepareRelease
```

  - `syncReleaseString` — `values`의 최신 릴리스 블록을 다른 로케일 파일로 복사·교체
  - `syncNewString` — 새 키를 다른 로케일 파일로 복사
  - `syncReleaseNote` — `strings.xml`의 릴리스 문자열로 `app/src/main/assets/RELEASE_*.txt` 작성
  - `prepareRelease` — 위 셋을 순서대로 실행
  - 사용 시점과 릴리스 문자열 형식은 [release-process 스킬](../.agents/skills/release-process/SKILL.md)에 있습니다.

- **빌드 정리:** `./gradlew clean` (루트 `build.gradle.kts`의 `clean` 태스크)
- **Lint:** `app/build.gradle.kts`의 `lint { abortOnError = false; checkReleaseBuilds = false }` 설정이라 AGP 기본 lint 태스크(`./gradlew :app:lintFossDebug` 등)는 경고·오류를 리포트해도 빌드를 실패시키지 않습니다.
- **ktlint:** Gradle 태스크·CI 검사는 없습니다. `.editorconfig`의 ktlint 설정을 Android Studio의 `ktlint-intellij-plugin`(Ruleset 1.8.0)으로 IDE에서만 씁니다.
- **Git·PR:** 풀 리퀘스트는 `master`가 아니라 `develop`을 향합니다([CONTRIBUTING.md](../CONTRIBUTING.md)).

```bash
git fetch origin
git switch -c docs/<topic> origin/develop
git push -u origin docs/<topic>
gh pr create --base develop --title "<제목>" --body-file <본문 파일>
```

- **변형 바꾸기:** Android Studio의 **Build → Select Build Variant**

## 7. 관련 문서

- [빌드 가이드](build-guide.ko.md) — 준비물, 네 가지 플레이버와 아이콘 범위, 서명, 빌드·테스트, CI, Room 스키마 절차, 문제 해결
- [실기기 테스트 케이스와 자동화 로드맵](test-cases.ko.md) — TC 번호 체계, 핵심 스모크 13개, `androidTest` 현황과 로드맵
- [아키텍처 및 Compose 컴포넌트 개요](architecture.ko.md) — 소스셋·플레이버, 패키지 구조, Compose 컴포넌트
- [안드로이드 버전 히스토리와 Easy Diary 호환성](android-version-history.ko.md) — `minSdk`·`targetSdk` 이력과 API 레벨별 분기
- [이미지 처리 규칙](image-processing.ko.md) — 커스텀 심벌·첨부사진 해상도, 크롭, EXIF, 포맷
- [설정 매뉴얼](manual/settings/README.ko.md) — 설정 화면 탭별 설명
- [자주 묻는 질문](faq/faq_ko.md)
- [ADR 및 다이어그램 작성 가이드](adr/README.ko.md) · [모델 ERD](diagrams/models/erd.md)
- [AGENTS.md](../AGENTS.md) — 어느 규칙이 어느 문서에 있는지의 지도
- [CONTRIBUTING.md](../CONTRIBUTING.md) — 기여 규칙, `develop` 대상 PR, 13개 로케일, 테스트
- [GEMINI.md](../GEMINI.md) — AI 에이전트가 따르는 코딩 규칙
- [release-process 스킬](../.agents/skills/release-process/SKILL.md) (한국어) — 릴리스 체크리스트
- [flavor-build-verification 스킬](../.agents/skills/flavor-build-verification/SKILL.md) — 모든 플레이버 빌드 검증

---

**[View this page in English →](developer-commands.en.md)**
