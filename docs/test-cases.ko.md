# 실기기 테스트 케이스와 자동화 로드맵

[English](test-cases.en.md) · **한국어**

이 문서는 Easy Diary의 실기기(디바이스·에뮬레이터) 테스트 케이스와 2단계 `androidTest` 자동화 로드맵의 정본(SSOT)입니다. 릴리스·R8 규칙 변경 직전에 약 10분 동안 돌리는 핵심 스모크 케이스와, 기능 영역별 전체 회귀 케이스를 같은 번호 체계로 정리합니다. 이 문서의 테스트 케이스 ID(`TC-SMOKE-01`, `TC-MAIN-01` 등)는 이슈·PR·테스트 보고에서 그대로 인용합니다.

- **기준:** `origin/develop`의 [`42020b0ec`](https://github.com/hanjoongcho/aaf-easydiary/commit/42020b0ec98066339f5504f1a77deea4f93bbd16) (2027-01-01, PR #616–#625 머지 뒤 문서 동기화 커밋). `androidTest` 현황과 4.1절은 PR #569(`test/device-core-smoke-android-test`, `8e1473b14`)와 PR #588의 글자 크기 sp 마이그레이션 테스트(`ceae2aa6a`)를 포함합니다.
- **같이 보는 문서:** [빌드 가이드](build-guide.ko.md), [아키텍처 및 Compose 컴포넌트 개요](architecture.ko.md), [이미지 처리 규칙](image-processing.ko.md), [설정 매뉴얼](manual/settings/README.ko.md), [기여 규칙](../CONTRIBUTING.md).
- **테스트 케이스 합계:** 97개 — `AUTO` 5 · `PARTIAL` 51 · `MANUAL` 41.

## 목차

- [1. 문서 목적과 실행 방법](#1-문서-목적과-실행-방법)
- [2. 핵심 스모크 TC](#2-핵심-스모크-tc)
- [3. 전체 회귀 TC](#3-전체-회귀-tc)
- [4. 2단계 자동화 우선순위 로드맵](#4-2단계-자동화-우선순위-로드맵)

## 1. 문서 목적과 실행 방법

### 1.1 이 문서의 쓰임

- **핵심 스모크 TC(2절)** — 릴리스 빌드나 R8·ProGuard 규칙을 바꾼 직후, 실기기에서 약 10분 안에 치명 회귀를 잡는 13개 항목입니다. 최근 머지된 PR #551·#552·#556·#558·#561·#562·#563·#564·#565가 다룬 영역을 중심으로 합니다.
- **전체 회귀 TC(3절)** — 기능 영역별로 번호(`TC-<영역>-<번호>`)를 붙인 84개 항목입니다. 항목마다 구분과 사전 조건·절차·기대 결과를 적고, 이미 있는 자동 테스트가 덮는 부분은 "관련 테스트"로 연결합니다.
- **자동화 로드맵(4절)** — 기존 자동 테스트 위에 다음에 자동화할 후보와, 계속 사람이 확인해야 하는 목록을 나눕니다.
- 이 문서는 테스트 케이스의 정본입니다. 테스트의 실행 명령과 빌드 준비는 [빌드 가이드](build-guide.ko.md)를 따릅니다.

### 1.2 실행 방법

기기 준비:

- Android SDK의 `adb`로 기기를 연결하고, 잠금을 푼 상태에서 USB 디버깅을 허용합니다.
- `adb devices` 결과에 대상 기기가 `device` 상태로 보여야 합니다. `unauthorized`나 `offline`이면 계측 테스트가 시작되지 않습니다.
- `app/src/androidTest`의 계측 테스트는 디버그 빌드에 설치됩니다. 대부분의 항목은 특별한 계정이나 외부 앱이 없어도 되지만, `StoragePermissionRemovalTest`는 API 26과 API 33 이상 기기 모두에서 돌리는 것을 전제로 합니다.
- `gmsDev` 플레이버는 저장소만으로 빌드되므로 GMS 쪽 계측 테스트가 필요하면 `gmsDevDebug` 변형을 쓸 수 있습니다. `gmsProd`·`lab`은 저장소에 없는 심벌 그림 292개를 준비한 환경에서만 빌드됩니다.

전체 계측 테스트 실행:

```bash
adb devices
./gradlew :app:connectedFossDebugAndroidTest
```

개별 클래스 실행:

```bash
CLASS=me.blog.korn123.easydiary.activities.DiaryMainActivityTest
./gradlew :app:connectedFossDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=$CLASS
```

- 클래스 하나만 실행하는 예시입니다. 메서드까지 지정하려면 `$CLASS#mainScreen_startsAndStaysOpen`처럼 `#` 뒤에 메서드 이름을 붙입니다.
- 같은 방법으로 `FontUtilsTest`, `DiaryMainActivityTest`, `ZipHelperDecompressTest`, `StoragePermissionRemovalTest`, `BackupRestoreRoundTripTest`, `SettingEnumRestoreTest`, `MarkdownImageLoaderTest`, `DiaryCrudTest`, `FontSizePreferenceMigrationTest` 9개 클래스를 하나씩 돌릴 수 있습니다.
- GMS 소스셋이 합쳐지는 변형에서 같은 테스트를 돌리려면 `:app:connectedGmsDevDebugAndroidTest`를 씁니다.
- 계측 테스트는 연결된 기기에 설치된 앱의 사용자 데이터 위에서 돕니다. `DiaryCrudTest`는 만든 일기·초안을 고유 제목 `ANDROIDTEST-DIARY-<uuid>`로 찾아 `@After`에서 지우고, 테스트가 바꾼 SharedPreferences 키는 `testutil/PrefGuard.kt`로 원래 값(키가 없던 상태 포함)으로 되돌립니다. 사용자가 새 일기 초안을 아직 갖고 있으면 새 일기 쓰기 화면을 여는 `DiaryCrudTest` 5개 테스트는 `assumeTrue`로 건너뜁니다(초안을 복원하거나 취소한 뒤 다시 실행하면 모두 실행됩니다). `BackupRestoreRoundTripTest`는 `generateRoomDataMap()`만 읽는 읽기 전용이라 데이터를 바꾸지 않습니다.
- 테스트 도중 프로세스가 죽으면 제목에 `ANDROIDTEST-DIARY-`가 붙은 일기·초안이 남을 수 있으니, 그때는 일기 목록에서 찾아 지웁니다.

JVM 단위 테스트 실행(기기 없음):

```bash
./gradlew :app:testFossDebugUnitTest
```

### 1.3 기존 자동 테스트 현황

`origin/develop`(`42020b0ec`)의 실제 파일을 기준으로 셉니다. 테스트 개수는 `@Test` 메서드 수입니다.

**`app/src/androidTest` — 10개 파일(테스트 클래스 9개 + 헬퍼 1개), 46개 테스트**

- `app/src/androidTest/java/me/blog/korn123/commons/utils/FontUtilsTest.kt` — `FontUtilsTest` (2개): `NanumPen.ttf`의 로케일별 표시 이름과 모르는 글꼴(`consola.ttf`)의 이름 처리.
- `app/src/androidTest/java/me/blog/korn123/easydiary/activities/DiaryCrudTest.kt` — `DiaryCrudTest` (6개): 이탈 확인 팝업 문구와 `저장`/`취소`/`저장 안 함` 3라벨·한 줄 LTR일 때 버튼 순서, `취소` 뒤 편집 유지, `저장` 뒤 일기 저장·초안 삭제, `저장 안 함` 뒤 종료와 `onPause` 초안 생성, 빈 본문 `저장` 차단, 재진입 복구 팝업과 `취소` 초안 삭제, `DiaryEditingActivity` 편집 저장. 기기 사용자 데이터 위에서 돕니다.
- `app/src/androidTest/java/me/blog/korn123/easydiary/activities/DiaryMainActivityTest.kt` — `DiaryMainActivityTest` (1개): `DiaryMainActivity`가 `RESUMED` 상태로 열리고 열려 있는 동안 종료되지 않는지 확인하는 스모크 테스트.
- `app/src/androidTest/java/me/blog/korn123/easydiary/extensions/MarkdownImageLoaderTest.kt` — `MarkdownImageLoaderTest` (4개): 마크다운 OFF의 평문 출력, 굵게·링크·로컬 1×1 PNG 이미지 렌더, 실패한 이미지 요청 무예외, 이미지 요청이 진행 중일 때 `PostcardActivity` 종료 무크래시.
- `app/src/androidTest/java/me/blog/korn123/easydiary/helper/ZipHelperDecompressTest.kt` — `ZipHelperDecompressTest` (4개): 작업 디렉터리 아래 정상 상대 경로 추출, `../` 경로 탈출 거부, 절대 경로 엔트리 거부, 작업 루트 밖을 가리키는 기존 부모 심벌릭 링크 거부.
- `app/src/androidTest/java/me/blog/korn123/easydiary/settings/FontSizePreferenceMigrationTest.kt` — `FontSizePreferenceMigrationTest` (10개): 전역 글자 크기의 지연 px→sp 마이그레이션과 백업 호환(이슈 #587, PR 1). 기존 px 키만 있을 때 한 번만 sp로 옮기고 px 키는 남기며, 저장된 sp 값이 px보다 우선하고 범위 밖 값은 0.5 sp 격자로 맞춰 제한합니다. 설정 저장 시 격자·범위 제한, px 키 쓰기 시 다음 읽기에서 다시 마이그레이션, 백업 내보내기에 두 키를 함께 싣고 복원 시 새 sp 키를 적용하는 규칙(px만 있는 구버전 백업 포함)을 확인합니다. 바꿔 둔 SharedPreferences 두 키는 `PrefGuard`로 되돌립니다.
- `app/src/androidTest/java/me/blog/korn123/easydiary/settings/SettingEnumRestoreTest.kt` — `SettingEnumRestoreTest` (6개): `ActionLogKey`·`DateTimeFormat`·`TimeFormatMode`·`DiaryMode`·`WeightChartMode`의 저장 이름과 기본값, 설정 복원·`Bundle` 직렬화·저장 상태 문자열 조회, 설정 백업 JSON 왕복.
- `app/src/androidTest/java/me/blog/korn123/easydiary/storage/BackupRestoreRoundTripTest.kt` — `BackupRestoreRoundTripTest` (5개): `generateRoomDataMap()`이 내보내는 9개 섹션과 읽기 전용 동작, 기기 export를 `importRoomData()`와 같은 JSON 단계로 되읽기, 구버전 고정 픽스처의 9개 모델 필드 이름, 9개 모델의 export→import JSON 왕복, Room 매퍼. `importRoomData()`는 기기 데이터를 바꾸므로 호출하지 않습니다.
- `app/src/androidTest/java/me/blog/korn123/easydiary/storage/StoragePermissionRemovalTest.kt` — `StoragePermissionRemovalTest` (8개): 매니페스트에 저장소 권한 없음, FileProvider가 앱 데이터 디렉터리의 포스트카드·첨부사진·스케치패드 파일을 서빙, 공유 저장소 루트 없음, 저장소 권한 없이 앱 데이터 디렉터리 생성·읽기·쓰기·삭제, 위치·알림 권한 헬퍼, `PostcardActivity` 무권한 시작.
- `app/src/androidTest/java/me/blog/korn123/easydiary/testutil/PrefGuard.kt` — `PrefGuard` (0개): 테스트가 바꾼 SharedPreferences 한 키를 원래 값(키가 없던 상태 포함)으로 되돌리는 헬퍼. 테스트 클래스가 아닙니다.

**`app/src/test` — 49개 파일, 486개 테스트**

- `commons/utils` (2개 파일): `EasyDiaryUtilsTest.kt`(`EasyDiaryUtilsTest2` — 검색어 색인 계산), `JasyptUtilsTest.kt`(AES-GCM 암호화와 이전 jasypt 암호문 호환, 잘못된 PIN 거부).
- `data/local/mapper` (1개): `TagWithCountMapperTest.kt` — 태그와 사용 횟수 행 매핑.
- `data/repository` (1개): `DiaryDeleteBatchesTest.kt` — SQLite가 한 문장에 묶을 수 있는 변수 999개 한도에 맞춰 `DiaryRepositoryImpl.deleteDiariesByIds`가 데이터 소스로 보내는 배치를 나누는 규칙(중복 ID 제거, 나머지 순서 유지; PR #624).
- `domain/model` (12개): `AttachedPhotoCropTest.kt`, `CustomSymbolCacheTest.kt`, `CustomSymbolPhotoCropTest.kt`, `CustomSymbolTest.kt`, `DiaryEncryptionPolicyTest.kt`, `PhotoUriTest.kt`, `SketchHistoryTest.kt`, `SymbolStatisticsTest.kt`, `TagRulesTest.kt`, `TagStatisticsTest.kt`, `WeightStatisticsTest.kt`, `WritingTimeStatisticsTest.kt`.
- `helper` (8개): `AlarmBackupPasswordCipherTest.kt`, `FontSizeSpMathTest.kt`, `GridItemDecorationDiaryMainTest.kt`, `KeyboardIncognitoHelperTest.kt`, `PhotoHighlightManagerTest.kt`, `ShakeDetectorTest.kt`, `TtfFontFilesTest.kt`, `ZipCentralDirectoryTest.kt`.
- `presentation/dev/sample` (2개): `SampleDiaryCatalogTest.kt`, `SamplePhotoPickerTest.kt` — `lab` 샘플 일기 카탈로그와 샘플 사진 선택 규칙.
- `presentation/statistics/components` (1개): `WeightChartMathTest.kt` — 체중 차트 축·눈금 계산.
- `utils` (21개): `ClickableLinkUtilsTest.kt`, `CustomSymbolBackupTest.kt`, `CustomSymbolImageFileTest.kt`, `DateUtilsTest.kt`, `DiaryAllDayTest.kt`, `DiaryAllDayTimeZoneTest.kt`, `DiaryBackupTagTest.kt`, `DiaryDDayBadgeTest.kt`, `DiaryDraftAutoSaveTest.kt`, `DiaryDraftEncryptionTest.kt`, `DiaryEditorDecryptionTest.kt`, `DiaryLinkUtilsTest.kt`, `EditCursorUtilsTest.kt`, `ExternalBackupFolderTest.kt`, `GoogleCalendarUtilsTest.kt`, `OnThisDayUtilsTest.kt`, `PdfExportUtilsTest.kt`, `PhotoHighlightUtilsTest.kt`, `PostcardPhotoUtilsTest.kt`, `StreakUtilsTest.kt`, `StringTranslationTest.kt`.
- `views` (1개): `FastScrollMathTest.kt` — 패스트스크롤 진행률·썸·섹션 위치 계산.

### 1.4 구분 기준 (`AUTO` · `PARTIAL` · `MANUAL`)

- **`AUTO`** — 기존 자동 테스트(`androidTest` 또는 JVM 단위 테스트)가 이 항목을 사람 손 없이 끝까지 확인합니다. 이 문서에서는 `TC-SMOKE-01`, `TC-SET-02`, `TC-BAK-09`, `TC-APP-03`(이상 `androidTest`)과 `TC-FLAVOR-06`(JVM) 5개 항목이 해당합니다.
- **`PARTIAL`** — 계산·정책·직렬화·포맷 같은 로직은 기존 단위 테스트가 덮지만, 화면·시스템 UI·실기기 동작은 사람이 확인해야 합니다. `androidTest`가 항목의 일부만 덮는 경우에는 어디까지 자동으로 확인하는지와 남은 수동 범위를 함께 적습니다.
- **`MANUAL`** — 자동화가 어렵거나 최종 판단이 사람에게 남는 항목입니다. 외부 OAuth(Google 로그인), 지문 등 생체 인증, 시스템 사진 선택기·파일 선택기(SAF)·카메라, 홈 화면 위젯 실배치, 알림 창과 시스템 설정(정확한 알람·알림 권한), Android 15+ edge-to-edge 시각 확인, R8 릴리스 빌드 스모크가 여기에 속합니다.

## 2. 핵심 스모크 TC

릴리스·R8·ProGuard 규칙 변경 직전에 약 10분 안에 확인하는 13개 항목입니다. 각 항목은 `AUTO` / `PARTIAL` / `MANUAL` 구분과 사전 조건·절차·기대 결과를 담습니다.

### 2.1 첫 진입·권한·업데이트

- **TC-SMOKE-01 · 앱 콜드 스타트와 메인 화면 유지** — `AUTO`
  - 사전 조건: `fossDebug` 빌드를 기기에 설치한 상태.
  - 절차: `DiaryMainActivityTest`를 실행합니다.
  - 기대: `DiaryMainActivity`가 `RESUMED` 상태로 올라오고, 열려 있는 동안 `isFinishing`·`isDestroyed`가 `false`입니다.
  - 관련 테스트: `DiaryMainActivityTest.mainScreen_startsAndStaysOpen`.

- **TC-SMOKE-02 · 첫 실행·알림 권한·업데이트 릴리즈 노트 팝업** — `MANUAL`
  - 사전 조건: Android 13(API 33) 이상 기기. 새로 설치한 상태와, 이전 버전(`lastVersion` < 새 릴리즈 id)에서 업데이트한 상태를 모두 준비합니다.
  - 절차: 새 설치로 처음 실행한 뒤 메인 화면과 알림 권한 요청 창을 확인합니다. 이어서 업데이트 설치 후 실행하고, 설정 → 애플리케이션 정보에서 `업데이트 후 릴리즈 노트 표시` 스위치를 끈 상태로 다시 업데이트해 봅니다. 마지막으로 같은 화면의 `릴리즈 노트` 카드를 누릅니다.
  - 기대: 새 설치(`lastVersion == 0`)에서는 릴리즈 노트 팝업이 자동으로 뜨지 않습니다. 알림 권한(`POST_NOTIFICATIONS`)은 앱 시작에서 한 번만 요청하고 거절 뒤 다시 묻지 않습니다. 업데이트 후에는 새 릴리즈가 있을 때 체인지로그 팝업이 뜨고, 스위치를 끄면 자동 팝업만 사라집니다. `릴리즈 노트` 카드는 스위치 값과 무관하게 전체 노트를 엽니다. (PR #556, 스위치는 기존 `avoidWhatsNew` 값을 씁니다.)

### 2.2 일기 작성·이탈·임시저장

- **TC-SMOKE-03 · 일기 작성·읽기·수정·삭제 왕복** — `PARTIAL`
  - 사전 조건: 일기가 1건 이상 있는 상태(사진이 있는 일기 포함).
  - 절차: 새 일기를 쓰고 저장한 뒤 메인 목록에서 엽니다. 제목·본문을 고쳐 저장하고, 다시 열어 확인한 뒤 삭제합니다.
  - 기대: 저장한 일기가 목록 맨 위에 보이고 읽기 화면에 제목·본문·심벌·날짜가 표시됩니다. 수정 저장이 반영되고, 삭제 후 목록과 홈 화면 위젯에서 사라집니다. 각 단계에서 크래시가 없습니다.
  - 관련 테스트: `DiaryCrudTest` (`leaveDialog_save_storesDiaryAndClearsDraft`, `editingActivity_editAndSave_storesTheEditedEntry` — 저장·수정을 DB에서 확인하는 데까지; 목록·읽기 화면 표시, 삭제, 위젯 갱신은 수동).

- **TC-SMOKE-04 · 편집 이탈 확인 3버튼과 `onPause` 임시저장** — `PARTIAL`
  - 사전 조건: `fossDebug` 빌드, 일기 쓰기 화면.
  - 절차: 제목·본문을 입력한 뒤 뒤로 가기와 툴바의 `X`를 각각 눌러 확인 팝업을 띄웁니다. `저장`·`취소`·`저장 안 함`을 하나씩 확인합니다. 이어서 내용을 더 입력하고 홈 버튼(`onPause`)으로 나갔다가 다시 일기 쓰기를 엽니다.
  - 기대: 팝업 문구는 `저장하지 않은 변경 사항이 있습니다. 저장하고 나갈까요?`이고 버튼은 왼쪽부터 `저장` / `취소` / `저장 안 함`입니다(영문: `Save` / `Cancel` / `Don't save`). `저장`은 툴바 저장과 같은 `saveContents()` 흐름(빈 내용 차단, 사진 제거 반영, 초안 정리, 종료)을 타고, `취소`는 편집 화면에 남으며, `저장 안 함`은 저장 없이 나갑니다. `onPause`에서는 편집 상태가 바뀐 경우에만 초안이 쓰여 다음 진입에 복구를 묻습니다. (PR #561)
  - 관련 테스트: `DiaryCrudTest` (`leaveDialog_showsMessageAndThreeButtons_cancelStaysInEditor`, `leaveDialog_dontSave_finishesWithoutDiaryAndOffersDraftNextTime`, `leaveDialog_save_storesDiaryAndClearsDraft`, `leaveDialog_saveWithEmptyContents_staysInEditor`), `DiaryDraftAutoSaveTest` (더티 체크·자동저장 정책). 팝업은 뒤로 가기 콜백으로만 열고(툴바 `X`는 수동), 사진 제거·홈 버튼 `onPause` 경로는 수동입니다.

### 2.3 마크다운 이미지

- **TC-SMOKE-05 · 마크다운 이미지 로딩·404·로딩 중 이탈 무크래시** — `PARTIAL`
  - 사전 조건: 설정 → 기본 설정에서 `마크다운 문법`을 켠 상태, 네트워크 연결.
  - 절차: 일기 본문에 원격 이미지 URL을 넣은 마크다운(작은 JPG, 큰 PNG, 같은 URL 반복, 존재하지 않는 404 URL)을 저장하고 읽기 화면과 목록 카드에서 확인합니다. 이미지가 로딩 중일 때 뒤로 가기로 화면을 나갑니다.
  - 기대: 작은 JPG·큰 PNG가 보이고 큰 PNG는 화면 폭에 맞춰 다운샘플링되며 비율이 유지됩니다. 같은 URL은 캐시로 빠르게 다시 표시됩니다. 404 URL은 빈 결과로 안전하게 끝나고 크래시가 없습니다. 로딩 중 화면을 나가도 `You cannot start a load for a destroyed activity` 같은 크래시가 없습니다. (PR #563, Markwon `image-glide` + Glide `RequestManager`)
  - 관련 테스트: `MarkdownImageLoaderTest` (4개: 마크다운 OFF 평문, 굵게·링크·로컬 1×1 PNG 렌더, 실패한 이미지 요청 무예외, 요청 진행 중 `PostcardActivity` 종료 무크래시). 실제 HTTPS 404·큰 PNG 다운샘플·캐시 재사용은 수동입니다.

### 2.4 백업·복원 왕복과 R8

- **TC-SMOKE-06 · 구버전 백업 → 신버전 복원 왕복(평문·암호화)** — `PARTIAL`
  - 사전 조건: v1.4.364 이하 빌드에 일기(사진·위치·심벌·태그·일기 연결 포함), 스케줄, D-Day, 커스텀 심벌, 행동 로그, 설정을 넣은 상태. 그 데이터로 만든 데이터베이스 백업 ZIP(평문과 비밀번호 암호화)을 준비합니다.
  - 절차: 최신 릴리스 빌드를 설치하고 `다이어리 복구하기`로 구버전 백업을 복원합니다. 평문과 암호화 파일을 각각 복원하고, 복원 뒤 일기·태그·일기 연결·커스텀 심벌·스케줄·D-Day·행동 로그·설정이 살아 있는지 엽니다.
  - 기대: 모든 항목이 복원되고 앱이 재시작된 뒤에도 유지됩니다. Gson으로 직렬화하는 모델(`Diary`, `PhotoUri`, `Location`, `Tag`, `DiaryTagLink`, `Alarm`, `DDay`, `ActionLog`, `CustomSymbol`)의 필드 이름이 유지되어 필드가 사라지거나 기본값으로 바뀌지 않습니다. (PR #562의 R8 keep 규칙 범위)
  - 관련 테스트: `BackupRestoreRoundTripTest` (5개: 9개 섹션·9개 모델 필드 이름·JSON 왕복), `ZipCentralDirectoryTest`, `ZipHelperDecompressTest`, `DiaryBackupTagTest`, `CustomSymbolBackupTest`, `AlarmBackupPasswordCipherTest`. 실제 백업 ZIP의 평문·암호화 복원 왕복은 수동입니다.

- **TC-SMOKE-07 · 신버전 백업 → 신버전 복원 왕복과 JSON 상태** — `PARTIAL`
  - 사전 조건: 최신 릴리스 빌드. 테마·날짜/시간 형식·커스텀 심벌·태그·일기가 들어 있는 상태.
  - 절차: 데이터베이스 백업을 평문과 비밀번호 암호화로 각각 만들고 복원합니다. 커스텀 심벌이 등록된 상태에서 설정 백업→복원을 하고 앱을 재시작합니다. 개발자 콘솔의 JSON 내보내기(`DIARY`·`ACTION_LOG`·`ALARM`·`D_DAY`) 파일도 확인합니다.
  - 기대: 왕복 뒤 데이터가 같고, 커스텀 심벌의 `sequence`·`category`·`description`·`imagePath`·`createdAt`이 유지됩니다. `customSymbolPaths` SharedPreferences JSON이 복원되어 재시작 뒤에도 커스텀 심벌 아이콘이 읽기 화면에 보입니다. JSON 키의 대소문자와 필드명이 이전 버전과 같습니다.
  - 관련 테스트: `BackupRestoreRoundTripTest`, `SettingEnumRestoreTest.preferenceBackupJson_roundTripsTheStoredEnumSettings` (설정 JSON 왕복), `ZipCentralDirectoryTest`, `ZipHelperDecompressTest`, `DiaryBackupTagTest`, `CustomSymbolBackupTest`, `AlarmBackupPasswordCipherTest`. 실제 복원 교체·재시작 뒤 유지 확인은 수동입니다.

- **TC-SMOKE-08 · 문자열 저장 enum 설정·화면 상태 복원** — `PARTIAL`
  - 사전 조건: 최신 빌드. `Weight 차트 모드`는 개발자 콘솔에서 가중치 차트 표시 옵션을 켠 상태(`setting_debug_option_visible_chart_weight`).
  - 절차: 설정에서 `날짜 표시형식`과 `시간 표시형식`을 바꿉니다. 대시보드의 가중치 차트에서 `ENTRY` ↔ `MONTHLY`를 바꾼 뒤 화면을 회전하거나 백그라운드로 보냈다 돌아옵니다. 메인 화면에서 항목을 길게 눌러 삭제 선택 모드(`DiaryMode.DELETE`)에 들어간 뒤 같은 방식으로 회전·복귀합니다. 백업을 복원한 뒤 행동 로그(`ActionLogKey`)가 유지되는지도 봅니다.
  - 기대: 날짜·시간 형식이 목록·읽기 화면에 반영되고 재시작 뒤에도 유지됩니다. 가중치 차트 모드와 삭제 선택 모드가 회전·복귀 뒤에도 초기값으로 돌아가지 않습니다. 행동 로그의 `key`는 문자열 이름으로 복원되어 `UNDEFINED`로 바뀌지 않습니다. (R8에서 `DateTimeFormat`·`TimeFormatMode`·`WeightChartMode`·`DiaryMode`·`ActionLogKey`를 keep)
  - 관련 테스트: `SettingEnumRestoreTest` (6개: enum 저장 이름·prefs 복원·백업 JSON 왕복), `WeightStatisticsTest`, `DateUtilsTest`, `WeightChartMathTest`. 화면 회전·복귀 뒤 모드 유지 확인은 수동입니다.

### 2.5 Android 15+ edge-to-edge 인셋

- **TC-SMOKE-09 · Android 15+ edge-to-edge와 상태바·내비바** — `MANUAL`
  - 사전 조건: Android 15(API 35) 이상 기기 또는 에뮬레이터. 제스처 내비게이션과 3버튼 내비게이션을 모두 확인하고, 가능하면 Android 14 이하 기기도 같이 봅니다.
  - 절차: 메인 화면, 읽기 화면, 설정, 꾸미기, 통계, 포스트카드, 캘린더, 타임라인을 차례로 엽니다. 세로·가로 방향에서 상태바·내비게이션 바·컷아웃을 봅니다. Android 14 이하 기기에서 같은 화면을 엽니다.
  - 기대: API 35 이상에서 앱 바 배경은 상태바 뒤까지 이어지고 콘텐츠는 상태바·내비게이션 바·컷아웃 안쪽에 있습니다. 가로 모드 3버튼 내비게이션의 측면 바도 콘텐츠를 가리지 않습니다. API 34 이하에서는 상태바·내비게이션 바 색과 아이콘 밝기가 이전과 같습니다. (PR #551의 deprecated bar color API 가드, PR #552의 `enableEdgeToEdgeCompat()`·인셋 헬퍼)

- **TC-SMOKE-10 · Android 15+ 편집 화면 세로 IME·하단 인셋** — `MANUAL`
  - 사전 조건: API 35 이상 기기, 세로 편집 화면, 제스처 내비게이션과 3버튼 내비게이션.
  - 절차: 새 일기에서 키보드를 닫은 상태와 키보드를 올린 상태를 오가며 하단을 봅니다. 3버튼 내비게이션에서도 같은 화면을 확인합니다.
  - 기대: 크림색 편집 카드 배경이 제스처 바·내비게이션 바 뒤까지 이어지고, 화면 아래에 흰 띠가 드러나지 않습니다. 본문과 위치·글자수 칩은 바 위(키보드가 올라오면 키보드 위)에서 멈춥니다. 세로 화면에서 편집 카드가 좌우 인셋을 모두 받습니다. (PR #558의 `applyBottomImePadding()`·`BaseDiaryEditingActivity`)

- **TC-SMOKE-11 · 가로 모드 컷아웃·측면 바와 대시보드 패널 인셋** — `MANUAL`
  - 사전 조건: API 35 이상 기기(가능하면 컷아웃이 있는 기기), 가로 방향, 3버튼 내비게이션 또는 측면 바.
  - 절차: 메인·편집·읽기·설정·통계·대시보드를 가로로 엽니다. 대시보드에서 포토 하이라이트 배너를 켠 상태와 끈 상태를 오가며 두 패널 경계의 여백을 봅니다.
  - 기대: 화면 콘텐츠가 컷아웃·측면 내비게이션 바 안쪽에 있습니다. 포토 하이라이트 배너가 보일 때 배너와 대시보드 카드가 각자 닿은 쪽 가장자리 인셋만 받아 불필요한 안쪽 여백이 없고, 배너를 끄면 대시보드가 좌우 인셋을 모두 받습니다. (PR #552·#558)

### 2.6 다이얼로그·알림 아이콘

- **TC-SMOKE-12 · 다이얼로그·알림의 고양이 `ic_easydiary` 아이콘** — `MANUAL`
  - 사전 조건: 최신 빌드. 라이트·다크 테마 테마 각각 확인합니다.
  - 절차: `DialogMode.DEFAULT`를 쓰는 기본 다이얼로그(일반 확인 대화상자, 트리 동기화 결과 다이얼로그, 개발자 화면 다이얼로그)의 타이틀 아이콘을 봅니다. 일기 쓰기 스케줄 알림, 기한 지난 태스크 알림, 백업·복구 진행/완료 알림(데이터베이스 ZIP과 전체 백업 모두, GMS에서는 Drive 첨부사진 백업·복구 포함)의 상태 표시줄 small icon을 봅니다.
  - 기대: 다이얼로그 타이틀과 알림 small icon이 기울어진 책이 아닌 흰 고양이 실루엣으로 보이고, 다크·라이트 테마 모두에서 깨지거나 잘리지 않습니다. small icon은 알파 마스크로 표시되어 눈·수염·입이 투명하게 배경색을 드러냅니다. (PR #565, `drawable-{hdpi,xhdpi,xxhdpi}/ic_easydiary`)

### 2.7 릴리스 빌드 스모크

- **TC-SMOKE-13 · R8 릴리스 빌드 실행 스모크(`gmsProd`·`lab`)** — `MANUAL`
  - 사전 조건: 비공개 심벌 리소스와 서명 키를 준비한 로컬 환경. `gmsProdRelease`·`labRelease` 빌드.
  - 절차: 두 릴리스 APK를 설치하고 콜드 스타트 → 메인 목록 → 읽기 → 설정 → 대시보드 → 개발자 콘솔까지 엽니다. `app/build/outputs/mapping/`의 `mapping.txt`에서 Gson 모델·문자열 저장 enum·`lab` Retrofit DTO 이름이 원래대로 남았는지 봅니다. `lab`에서는 GitHub 동기화 응답이 `Contents`·`CommitRequest`·`CommitResponse` DTO로 파싱되는지 확인합니다.
  - 기대: R8 축소·최적화·난독화 뒤에도 크래시가 없고, Gson 모델 필드·enum 이름·`lab` DTO 필드가 유지됩니다. `Missing classes detected while running R8` 같은 빌드 오류가 없습니다. (PR #562의 app-wide keep 축소와 사용자 커밋 `9bc1c43b8`의 Google API 클라이언트 핀셋 규칙)

## 3. 전체 회귀 TC

기능 영역별 전체 회귀 테스트 케이스입니다. `AUTO`·`PARTIAL`·`MANUAL` 구분은 1.4절 기준을 따르고, "관련 테스트"에는 이 항목을 덮는 기존 자동 테스트만 적습니다. 일부만 덮는 항목은 어디까지 자동으로 확인하는지와 남은 수동 범위를 괄호로 적습니다.

### 3.1 메인 목록·검색·필터·정렬·다중 선택

- **TC-MAIN-01 · 메인 목록 표시·정렬·그리드** — `PARTIAL`
  - 사전 조건: 일기 5건 이상(사진 있는 일기 1건, 할 일 심벌 일기 1건 포함).
  - 절차: 메인 화면을 열어 목록 순서를 봅니다. 설정에서 `태스크 심벌 최상단 정렬`과 `카드뷰 디자인 최적화`를 바꿔 봅니다. 팝업 메뉴의 그리드 항목으로 열 수를 바꾸고, 목록을 회전합니다.
  - 기대: 기본은 `currentTimeMillis` 내림차순(같으면 `diaryId` 내림차순)입니다. 태스크 심벌 최상단 정렬을 켜면 할 일 심벌 일기가 위로 옵니다. 그리드 열 수와 카드 스타일이 설정대로 바뀌고, 아이템 장식·여백이 깨지지 않습니다.
  - 관련 테스트: `GridItemDecorationDiaryMainTest`, `DiaryMainActivityTest.mainScreen_startsAndStaysOpen`.

- **TC-MAIN-02 · 검색·키워드 강조·대소문자 구분** — `PARTIAL`
  - 사전 조건: 제목과 본문에 같은 단어가 들어간 일기 여러 건.
  - 절차: 바텀시트 검색창에 검색어를 입력합니다. `영문 대소문자 구분`을 켜고 끄며 같은 검색어를 다시 입력합니다. 결과 일기를 열어 읽기 화면에서도 검색어를 강조하는지 봅니다. 지우기 버튼으로 검색을 해제합니다.
  - 기대: 제목·본문에서 검색어와 일치하는 일기만 남고, 목록 카드와 읽기 화면에 일치 부분이 강조됩니다. 대소문자 구분 설정이 반영되고, 해제하면 전체 목록이 돌아옵니다.
  - 관련 테스트: `EasyDiaryUtilsTest2.test_01`(`searchWordIndexes` 색인 계산).

- **TC-MAIN-03 · 심벌 필터** — `MANUAL`
  - 사전 조건: 서로 다른 심벌을 단 일기가 여러 건.
  - 절차: 바텀시트의 심벌 버튼으로 심벌 하나를 고릅니다. 결과 목록과 읽기 화면을 엽니다. `전체`로 필터를 해제합니다.
  - 기대: 고른 심벌의 일기만 표시되고, 읽기 화면에서 돌아와도 필터가 유지됩니다. 해제하면 전체 목록이 돌아옵니다.

- **TC-MAIN-04 · 태그 필터와 태그 관리** — `PARTIAL`
  - 사전 조건: 태그가 붙은 일기 여러 건(일부는 태그 2개 이상).
  - 절차: 바텀시트 태그 칩 하나를 누르고, `전체` 태그 다이얼로그에서 태그 2개 이상을 고릅니다. 설정 → 기본 설정 → `태그 관리`에서 태그를 추가·이름 변경·삭제합니다.
  - 기대: 태그 필터는 고른 태그의 합집합(OR)으로 동작합니다. 아무 태그도 고르지 않으면 전체가 보입니다. 태그 칩은 카드와 읽기 화면에 표시되고, 태그 관리의 변경이 목록·통계에 반영됩니다. 같은 이름 규칙(공백 정리, 중복 처리)을 따릅니다. (PR #464의 다중 태그 OR 필터, #270 태그)
  - 관련 테스트: `TagRulesTest`, `TagWithCountMapperTest`, `TagStatisticsTest`.

- **TC-MAIN-05 · 미래일정 숨김 토글** — `MANUAL`
  - 사전 조건: 오늘보다 미래 날짜의 일기 1건과 과거 일기 1건.
  - 절차: 바텀시트의 미래일정 버튼을 눌러 켜고 끕니다. 설정이나 빠른 설정에서 같은 옵션을 바꾼 뒤 메인 화면과 홈 화면 위젯을 봅니다.
  - 기대: 켜면 미래 날짜 일기가 목록과 위젯에서 숨겨지고, 끄면 다시 보입니다. 설정은 저장되어 다음 실행에도 유지됩니다.

- **TC-MAIN-06 · 패스트스크롤** — `PARTIAL`
  - 사전 조건: 스크롤할 일기가 많은 목록과, 화면에 다 들어가는 짧은 목록.
  - 절차: 긴 목록을 빠르게 스크롤합니다. 썸을 길게 끌어 이동하고, 이동 중 표시되는 섹션 이름을 봅니다. 짧은 목록에서도 썸이 나타나는지 봅니다. 하단 바텀시트·내비게이션 바와 겹치지 않는지 봅니다.
  - 기대: 스크롤 중에만 썸이 보이고 손을 떼면 잠시 뒤 숨습니다. 썸을 끌면 해당 위치로 이동하고 섹션(날짜) 이름을 알려 줍니다. 내용이 화면에 다 들어가면 썸이 없습니다. 목록 끝은 바텀시트와 내비게이션 바 위에서 멈춥니다.
  - 관련 테스트: `FastScrollMathTest`.

- **TC-MAIN-07 · 바텀시트 접기·이동·음성 입력·옵션 메뉴** — `MANUAL`
  - 사전 조건: 최신 빌드.
  - 절차: 바텀시트의 접기 버튼을 누르고 앱을 나갔다 돌아옵니다. 플로팅 버튼으로 다시 엽니다. `맨 위로`·`맨 아래로` 버튼, 마이크(음성 입력), 옵션 메뉴(엽서, 갤러리, 대시보드, 통계, 설정, 그리드)를 각각 사용합니다. 키보드를 올린 상태(API 30 이상)도 봅니다.
  - 기대: 접힌 상태가 저장되어 돌아왔을 때 유지되고, 다시 열 수 있습니다. 맨 위/맨 아래 이동이 동작합니다. 음성 입력 결과가 검색창에 들어가고 인식기가 없으면 안내가 뜹니다. 옵션 메뉴 항목이 각 화면을 엽니다. 키보드가 올라오면 시트가 키보드 위로 올라오고 불필요한 행이 줄어듭니다. (이슈 #414, #480)

- **TC-MAIN-08 · 다중 선택·전체 선택·삭제** — `PARTIAL`
  - 사전 조건: 일기 3건 이상.
  - 절차: 일기를 길게 눌러 선택 모드로 들어갑니다. 일부만 선택해 `전체 선택`을 누르고, 다시 일부를 해제합니다. 툴바의 삭제를 눌러 확인 대화상자를 보고, 취소한 뒤 다시 삭제를 확인합니다. 선택 모드에서 화면을 회전합니다.
  - 기대: 선택 모드에서 체크박스와 삭제 툴바가 나타나고, `전체 선택`이 전체를 토글합니다. 아무것도 선택하지 않고 삭제하면 `선택된 항목이 없습니다` 안내가 뜹니다. 확인하면 선택한 일기가 삭제되고 위젯이 한 번 갱신됩니다. 회전 뒤에도 선택 모드(`DiaryMode.DELETE`)가 유지됩니다.
  - 관련 테스트: `SettingEnumRestoreTest.diaryMode_keepsPersistedNamesAndSurvivesBundleSerialization` (`DiaryMode` 이름과 `Bundle` 직렬화만; 선택 모드 UI·삭제·회전은 수동).

- **TC-MAIN-09 · 다중 선택 복제** — `MANUAL`
  - 사전 조건: 일기 2건 이상.
  - 절차: 일기를 길게 눌러 2건을 선택하고 복제를 누른 뒤 확인합니다.
  - 기대: 같은 내용의 일기가 선택 개수만큼 새로 생기고 목록 맨 위로 스크롤됩니다. 복제 뒤 선택은 해제되고 위젯이 갱신됩니다. 선택이 없으면 안내가 뜹니다.

- **TC-MAIN-10 · 다중 선택 PDF 내보내기** — `PARTIAL`
  - 사전 조건: 일기 3건 이상(사진 있는 일기, 암호화 일기 포함).
  - 절차: 선택 모드에서 일기를 고르고 PDF 내보내기를 누릅니다. 사진 포함 여부를 고르고 저장 위치를 지정합니다. 내보낼 수 있는 최대 개수(`PdfExportUtils.MAX_EXPORT_COUNT`)를 넘겨서도 시도합니다.
  - 기대: 옵션 대화상자가 뜨고, 암호화 일기는 내용 없이 안내되며, 한도 초과 시 안내가 뜹니다. 선택한 일기가 페이지별로 담긴 PDF가 만들어지고 파일 이름 규칙이 지켜집니다.
  - 관련 테스트: `PdfExportUtilsTest`.

### 3.2 일기 편집기

- **TC-EDIT-01 · 새 일기 작성 저장(날짜·시간·종일)** — `PARTIAL`
  - 사전 조건: 설정 → 기본 설정에서 `종일(All day) 기본 설정`, `본문 글자수 세기`, `경과 일수`를 켜고 끄며 확인할 상태.
  - 절차: 일기 쓰기를 열고 제목·본문을 입력합니다. 날짜 선택기·시간 선택기·초 선택기로 시각을 바꿉니다. `종일`을 켰다 끄고, 저장합니다. 저장 뒤 메인 화면과 방금 쓴 일기를 봅니다.
  - 기대: 입력한 제목·본문·심벌·날짜·시간이 저장되고, 종일을 켜면 시간이 00:00:00으로 맞춰지며 시간·초 선택이 숨습니다. `종일(All day) 기본 설정`은 새 일기에만 적용됩니다. 저장 뒤 메인 목록이 새 일기로 스크롤되고, 글자수·경과 일수 표시가 설정대로 보입니다. 날짜·시간 표시 형식은 설정을 따릅니다.
  - 관련 테스트: `DiaryCrudTest.leaveDialog_save_storesDiaryAndClearsDraft` (제목·본문 저장까지), `DiaryAllDayTest`, `DiaryAllDayTimeZoneTest`, `DateUtilsTest`. 날짜·시간·종일 선택기 동작은 수동입니다.

- **TC-EDIT-02 · 일기 수정 저장** — `PARTIAL`
  - 사전 조건: 사진이 있는 일기 1건.
  - 절차: 읽기 화면에서 편집을 열어 제목·본문·심벌·날짜·시간을 고치고 사진 하나를 지운 뒤 저장합니다. 읽기 화면과 메인 목록에서 다시 확인합니다.
  - 기대: 수정 내용이 반영되고 사진 제거가 인덱스까지 맞게 적용됩니다. 저장 뒤 편집 화면이 닫히고 위젯이 갱신됩니다. 암호화 일기는 저장할 때 다시 암호화됩니다(TC-EDIT-15).
  - 관련 테스트: `DiaryCrudTest.editingActivity_editAndSave_storesTheEditedEntry` (제목·본문 수정 저장을 DB에서 확인하는 데까지; 사진 제거·심벌·날짜·시간·암호화 재암호화·위젯 갱신은 수동).

- **TC-EDIT-03 · 빈 본문 저장 차단** — `PARTIAL`
  - 사전 조건: 일기 쓰기 화면.
  - 절차: 제목만 넣고 본문을 비운 채 툴바 저장과 이탈 확인 팝업의 `저장`을 각각 누릅니다.
  - 기대: 본문으로 포커스가 이동하고 `request_content_message` 스낵바가 뜨며, 저장되지 않고 편집 화면에 남습니다.
  - 관련 테스트: `DiaryCrudTest.leaveDialog_saveWithEmptyContents_staysInEditor` (팝업 `저장`의 빈 본문 차단; 툴바 저장·스낵바·본문 포커스 이동은 수동).

- **TC-EDIT-04 · 이탈 확인 팝업 3버튼** — `PARTIAL`
  - 사전 조건: 일기 쓰기 또는 일기 편집 화면에서 내용을 바꾼 상태.
  - 절차: 뒤로 가기와 툴바 `X`로 확인 팝업을 띄우고 `저장`·`취소`·`저장 안 함`을 각각 누릅니다. 위젯의 글쓰기처럼 앱 밖에서 들어온 편집 화면에서도 `저장 안 함`을 확인합니다.
  - 기대: 버튼 순서와 라벨은 `저장` / `취소` / `저장 안 함`(영문 `Save` / `Cancel` / `Don't save`)입니다. `저장`은 저장 흐름을 타고(빈 내용이면 TC-EDIT-03처럼 머뭄), `취소`는 편집에 남고, `저장 안 함`은 저장 없이 나갑니다. 앱 밖에서 들어온 경우에는 메인을 새 태스크로 엽니다. 팝업 타이틀 아이콘은 TC-SMOKE-12를 따릅니다. (PR #561)
  - 관련 테스트: `DiaryCrudTest` (`leaveDialog_showsMessageAndThreeButtons_cancelStaysInEditor`, `leaveDialog_save_storesDiaryAndClearsDraft`, `leaveDialog_dontSave_finishesWithoutDiaryAndOffersDraftNextTime`, `leaveDialog_saveWithEmptyContents_staysInEditor`, `editingActivity_editAndSave_storesTheEditedEntry` — 뒤로 가기 팝업의 문구·3라벨·순서와 세 버튼 뒤 상태까지; 툴바 `X`·앱 밖 진입·타이틀 아이콘은 수동).

- **TC-EDIT-05 · 마크다운 미리보기·뷰어·링크·앵커** — `MANUAL`
  - 사전 조건: `마크다운 문법`을 켠 상태(스위치는 기본 설정과 빠른 설정에 있음).
  - 절차: 제목·굵게·기울임·코드 블록·할 일 목록(`- [x]`), 외부 URL, 일기 링크(`easydiary://diary/N`)를 마크다운으로 씁니다. 미리보기와 읽기 화면, 목록 카드에서 렌더링을 봅니다. FAQ·설정 매뉴얼·라이선스 화면의 마크다운 뷰어에서 문서 안의 링크와 같은 문서 안 앵커를 눌러 봅니다. 마크다운 문법을 끄고 같은 일기를 봅니다.
  - 기대: 마크다운이 읽기 화면·뷰어에 렌더링되고, 할 일 목록은 체크박스로 그려집니다. 링크는 해당 URL·일기·문서 앵커로 이동하고, 끄면 원문이 그대로 보입니다.

- **TC-EDIT-06 · 마크다운 이미지 캐시·다운샘플·목록 카드** — `PARTIAL`
  - 사전 조건: TC-SMOKE-05와 같은 마크다운 일기, 네트워크.
  - 절차: 같은 이미지 URL이 여러 번 들어간 일기를 목록과 읽기에서 여러 번 열고 스크롤합니다. 큰 이미지가 있는 일기를 빠르게 스크롤하며 메모리 현상을 봅니다.
  - 기대: 같은 URL은 Glide 메모리·디스크 캐시로 빠르게 다시 표시됩니다. 화면보다 넓은 이미지는 화면 폭에 맞춰 다운샘플링되고 작은 이미지는 확대되지 않습니다. 목록 카드의 원격 이미지는 기존처럼 표시되고, 스크롤 시 버벅임·메모리 급증이 없습니다. (PR #563)
  - 관련 테스트: `MarkdownImageLoaderTest` (4개: 마크다운 이미지 파싱·실패한 요청 무예외·로딩 중 종료 무크래시; Glide 캐시·다운샘플·목록 카드는 수동).

- **TC-EDIT-07 · 심벌 선택기와 플레이버별 심벌 범위** — `MANUAL`
  - 사전 조건: 플레이버별 빌드(`gmsProd`·`lab` / `foss`·`gmsDev`).
  - 절차: 일기 편집기에서 심벌 선택기를 열고 갈래를 둘러봅니다. 기본 심벌 하나와 빈 심벌(`0|선택안함`)을 고릅니다. 읽기 화면·목록·위젯에서 표시를 봅니다.
  - 기대: 심벌 선택기가 플레이버 범위대로 보입니다 — `gmsProd`·`lab`은 9갈래 297개, `foss`·`gmsDev`는 날씨 15·할 일 4, 모두 19개. 고른 심벌이 목록·읽기·위젯에 표시되고 빈 심벌은 선택 안 함으로 보입니다.

- **TC-EDIT-08 · 커스텀 심벌 추가·편집·삭제** — `PARTIAL`
  - 사전 조건: 심벌 선택기.
  - 절차: 커스텀 심벌을 추가합니다. GIF가 아닌 사진으로 1:1 자르기(끌기·1x~4x 두 손가락 확대)를 하고 이름·위치·카테고리·설명을 넣어 저장합니다. GIF 파일은 자르기 없이 추가합니다. 편집 화면에서 이름·위치를 바꾸거나 삭제합니다. 메인 목록·읽기·선택기에서 아이콘을 확인합니다.
  - 기대: 사진은 512×512 PNG로 저장되고(EXIF 방향 적용), GIF는 자르지 않고 원본 바이트 그대로 저장됩니다. 새 심벌 번호는 예약된 이스터 에그 번호 위에서 시작하고 기존 기본 심벌 번호를 침범하지 않습니다. 목록·읽기·선택기가 캐시로 즉시 새 아이콘을 표시합니다. 삭제하면 그 심벌을 쓰는 화면에서도 반영됩니다.
  - 관련 테스트: `CustomSymbolTest`, `CustomSymbolPhotoCropTest`, `CustomSymbolCacheTest`, `CustomSymbolImageFileTest`, `CustomSymbolBackupTest`.

- **TC-EDIT-09 · 사진 첨부와 카메라 촬영** — `MANUAL`
  - 사전 조건: 기기 사진 앱과 카메라, 저장 공간.
  - 절차: 편집기에서 사진 첨부로 사진 1장을 고르고, 다시 여러 장(최대 10장)을 고릅니다. 카메라로 촬영해 첨부합니다. GIF, 큰 카메라 사진(EXIF 회전 포함), 투명 PNG를 섞어 봅니다. 선택을 취소한 경우도 봅니다.
  - 기대: 고른 사진이 모두 첨부되고 최대 10장을 넘기지 않습니다. GIF는 원본 그대로, 일반 사진은 다운샘플·EXIF 보정·JPEG(투명 픽셀이 있을 때만 PNG) 규칙으로 저장됩니다. 사진 선택을 취소하면 `No selected photos.` 안내가 뜨고 크래시가 없습니다.

- **TC-EDIT-10 · 사진 보기·자르기·90° 회전** — `PARTIAL`
  - 사전 조건: 사진이 첨부된 일기 편집 화면.
  - 절차: 편집기에서 사진을 눌러 전체 화면 보기(`PhotoViewPagerActivity`)를 엽니다. 자르기 아이콘으로 `자유`·`1:1`·`4:3`·`16:9` 모드를 골라 자르고, 회전 아이콘으로 90°씩 돌린 뒤 `적용`합니다. `초기화`와 `취소`도 봅니다. GIF를 고른 경우와 읽기 화면의 읽기 전용 보기를 확인합니다.
  - 기대: 자른 결과가 미리보기와 같은 구도로 전체 해상도에서 저장되고 사진이 교체됩니다. 회전할 때마다 상자가 돌아간 사진의 비율에 맞게 초기화됩니다. `초기화`는 가운데 최대 상자·회전 0°로 되돌리고, `취소`는 사진을 바꾸지 않습니다. GIF는 자르기가 막히고, 읽기 전용 보기에는 자르기 아이콘이 없습니다.
  - 관련 테스트: `AttachedPhotoCropTest`.

- **TC-EDIT-11 · 내장 스케치패드** — `PARTIAL`
  - 사전 조건: 편집기.
  - 절차: 스케치패드를 열어 색·굵기·지우개로 그리고, 실행취소·재실행을 반복합니다. 저장해 일기에 첨부합니다. 읽기·전체 화면 보기·PDF·백업에서 확인합니다.
  - 기대: 실행취소·재실행이 획 단위로 동작하고, 저장한 그림이 PNG로 사진 첨부 흐름에 합류해 읽기·PDF·백업에 포함됩니다.
  - 관련 테스트: `SketchHistoryTest`.

- **TC-EDIT-12 · 위치 정보 표시** — `MANUAL`
  - 사전 조건: 위치 권한과 위치 서비스, `위치정보 표시` 설정.
  - 절차: 기본 설정에서 `위치정보 표시`를 켜고 위치 권한을 허용합니다. 새 일기에서 위치 라벨이 뜨는지 봅니다. 지오코더가 실패하는 상황(네트워크 끔 등)도 보고, 저장한 뒤 읽기·편집에서 위치를 확인합니다.
  - 기대: 현재 위치 주소가 위치 칩에 표시되고 저장됩니다. 위치 정보를 끈 상태에서도 저장된 일기의 위치는 유지됩니다. 주소를 찾지 못하면 위치 오류 안내가 뜨고 크래시가 없습니다.

- **TC-EDIT-13 · 태그 설정(상세보기 ⋮)** — `PARTIAL`
  - 사전 조건: 읽기 화면.
  - 절차: 읽기 화면 ⋮ 메뉴에서 `항목 연결` 바로 아래의 태그 설정을 엽니다. 새 태그를 만들고 기존 태그와 함께 고릅니다. 일기를 저장한 뒤 목록·읽기·태그 필터에서 봅니다.
  - 기대: 태그가 일기에 저장되고 칩으로 표시됩니다. 태그 이름의 앞뒤·중복 공백이 정리되고, 같은 태그 규칙을 따릅니다. 편집 화면에는 태그 UI가 없습니다. (태그 설정은 상세보기 ⋮ 메뉴)
  - 관련 테스트: `TagRulesTest`, `TagWithCountMapperTest`.

- **TC-EDIT-14 · 일기 연결과 일기 링크** — `PARTIAL`
  - 사전 조건: 일기 2건 이상.
  - 절차: 읽기 화면 ⋮ → `항목 연결`로 트리 선택 화면을 열어 다른 일기를 연결합니다. 메인 바텀시트의 `트리뷰`에서 관련 일기를 봅니다. 읽기 화면 ⋮ → `링크 복사`로 `easydiary://diary/N`을 복사하고, 본문에 일기 링크를 넣어 눌러 봅니다. 연결을 해제합니다.
  - 기대: 연결이 저장되고 트리 타임라인에 관계가 표시됩니다. 일기 링크를 누르면 해당 일기가 열리고, 링크가 아닌 URL·전화번호는 각각 해당 동작으로 처리됩니다. 암호화된 일기를 링크로 열면 암호문이 아니라 읽기 화면의 암호화 안내가 보입니다.
  - 관련 테스트: `DiaryLinkUtilsTest`, `ClickableLinkUtilsTest`.

- **TC-EDIT-15 · 일기 암호화·복호화(6자리 PIN)** — `PARTIAL`
  - 사전 조건: 사진이 있는 일기, 읽기 화면.
  - 절차: 읽기 화면 ⋮ → `다이어리 암호화`로 6자리 PIN을 두 번 입력해 암호화합니다. 목록·읽기·위젯·같은 일기의 사진이 어떻게 보이는지 봅니다. 다시 열어 PIN 키패드로 올바른 PIN과 틀린 PIN을 넣어 봅니다. 복호화한 뒤 편집·저장합니다. 이전 jasypt 방식으로 암호화된 일기도 열어 봅니다.
  - 기대: 암호화된 일기는 제목·본문 대신 암호화 안내를 보여 주고(`ENC2:` 암호문을 노출하지 않음), 첨부 사진의 파일 경로도 화면에 노출하지 않습니다. 올바른 PIN은 AES-GCM 복호화로 열리고 틀린 PIN은 거부됩니다. 이전 jasypt 암호문도 호환 복호화됩니다. 암호화 일기를 편집 저장하면 다시 암호화됩니다.
  - 관련 테스트: `JasyptUtilsTest`, `DiaryEncryptionPolicyTest`.

- **TC-EDIT-16 · 키보드 시크릿 모드** — `PARTIAL`
  - 사전 조건: `IME_FLAG_NO_PERSONALIZED_LEARNING`을 지원하는 키보드.
  - 절차: 기본 설정에서 `키보드 시크릿 모드`를 켜고 편집기의 제목·본문에 포커스를 줍니다. 지원하지 않는 키보드에서도 같은 동작을 봅니다.
  - 기대: 지원 키보드에서는 개인화 학습 차단 플래그가 `imeOptions`에 붙고, 지원하지 않는 키보드에서는 크래시 없이 기존처럼 동작합니다.
  - 관련 테스트: `KeyboardIncognitoHelperTest`.

### 3.3 임시저장(Draft)과 복구

- **TC-DRAFT-01 · 자동저장(디바운스·주기·`onPause`)** — `PARTIAL`
  - 사전 조건: 일기 쓰기 화면 또는 기존 일기 편집 화면.
  - 절차: 제목·본문을 입력한 뒤 잠시 기다렸다가 홈 버튼(`onPause`)으로 나갑니다. 앱을 종료했다가 다시 엽니다. 편집 화면을 열기만 하고 아무것도 바꾸지 않은 채 나갔다가 다시 엽니다.
  - 기대: 편집 상태가 바뀐 경우에만 디바운스(`DiaryAutoSavePolicy.DEBOUNCE_MILLIS`)·주기(`INTERVAL_MILLIS`)·`onPause` 시점에 초안이 저장됩니다. 열기만 하고 나가면 초안을 쓰지 않습니다. 초안 저장이 실패해도 편집기는 중단되지 않습니다.
  - 관련 테스트: `DiaryDraftAutoSaveTest`.

- **TC-DRAFT-02 · 초안 복구 팝업** — `PARTIAL`
  - 사전 조건: TC-DRAFT-01로 초안이 남은 상태.
  - 절차: 일기 쓰기(또는 같은 일기 편집)를 다시 엽니다. 팝업에서 `복원`을 한 번, 다시 초안을 만든 뒤 `취소`를 한 번 누릅니다. 취소 뒤 다시 편집 화면을 엽니다.
  - 기대: 초안이 있으면 복구 팝업(`load_auto_save_diary_title`)이 뜹니다. 복원하면 초안의 제목·본문·심벌·날짜·사진·위치가 편집 화면에 올라오고 그 상태가 새 기준선이 됩니다. 취소하면 그 초안이 삭제되어 다음 방문에는 팝업이 뜨지 않습니다. (이슈 #261)
  - 관련 테스트: `DiaryCrudTest.draftRecoveryDialog_afterDontSave_offersDraftAndCancelDiscardsIt` (`저장 안 함` 뒤 재진입 팝업과 `취소` 초안 삭제까지; `복원`으로 초안을 편집 화면에 올리는 동작은 수동).

- **TC-DRAFT-03 · 저장·이탈 뒤 초안 정리** — `PARTIAL`
  - 사전 조건: 초안이 남은 편집 화면.
  - 절차: 초안을 복원한 뒤 저장합니다. 다시 초안을 만든 상태에서 `저장 안 함`으로 나가고, 다시 편집 화면을 엽니다.
  - 기대: 저장하면 초안이 삭제되고 이후 복구 팝업이 뜨지 않습니다. `저장 안 함`으로 나가면 이탈 시 `onPause`가 초안을 남겨 다음 진입에 복구 팝업이 뜨고, 그 팝업에서 취소해야 초안이 사라집니다.
  - 관련 테스트: `DiaryCrudTest` (`leaveDialog_save_storesDiaryAndClearsDraft`, `draftRecoveryDialog_afterDontSave_offersDraftAndCancelDiscardsIt`; 복원한 초안을 저장하는 경로는 수동).

### 3.4 캘린더·타임라인·대시보드·통계

#### 캘린더

- **TC-CAL-01 · 월 캘린더·날짜 선택·선택 날짜 일기 목록** — `MANUAL`
  - 사전 조건: 여러 날짜에 일기 여러 건.
  - 절차: 바텀시트의 캘린더 버튼으로 월 캘린더를 엽니다. 이전·다음 달로 이동하고, 일기가 있는 날짜와 없는 날짜를 각각 누릅니다. 선택한 날짜의 일기 목록에서 일기를 엽니다.
  - 기대: 해당 날짜의 일기가 목록에 표시되고 일기가 열립니다. 일기가 있는 날짜 표시(마커·심벌)가 데이터와 맞고, 빈 날짜는 빈 상태를 보여 줍니다.

- **TC-CAL-02 · 캘린더 시작 요일·정렬 설정** — `MANUAL`
  - 사전 조건: 설정 → 기본 설정.
  - 절차: `캘린더 시작 요일`을 토요일·일요일·월요일로 바꿔 가며 캘린더를 열고, `캘린더 정렬 설정`을 오름차순·내림차순으로 바꿔 같은 날짜 목록을 봅니다.
  - 기대: 요일 제목과 날짜 배치가 선택한 시작 요일을 따르고, 같은 날짜의 일기 목록이 선택한 정렬 방향(시간순)으로 정렬됩니다.

#### 타임라인

- **TC-TML-01 · 타임라인 목록·필터·열기** — `MANUAL`
  - 사전 조건: 날짜가 다른 일기 여러 건.
  - 절차: 바텀시트의 타임라인 버튼으로 `TimelineActivity`를 엽니다. 시작·종료 날짜, 검색어, 심벌 필터를 각각 넣고 적용합니다. 카드를 눌러 일기를 열고, 필터를 초기화합니다.
  - 기대: 필터에 맞는 일기만 날짜순으로 표시되고 카드를 누르면 해당 일기가 열립니다. 초기화하면 전체 목록이 돌아옵니다.

#### 대시보드

- **TC-DASH-01 · 대시보드 개요·카드 페이저·순위·달력** — `PARTIAL`
  - 사전 조건: 일기·태그·심벌 데이터가 있는 상태.
  - 절차: 메인 툴바에서 대시보드를 엽니다. 순위 카드(전체·지난 30일·지난 7일), 차트 카드, 백업 이력 카드, 대시보드 달력, D-Day·작성 잔디·과거의 오늘 카드를 넘겨 봅니다. 세로·가로 방향을 모두 봅니다.
  - 기대: 각 카드가 실제 데이터를 반영하고, 페이지를 좌우로 넘길 수 있으며, 모서리·여백·인셋이 깨지지 않습니다.
  - 관련 테스트: `SymbolStatisticsTest`, `TagStatisticsTest`.

- **TC-DASH-02 · D-Day 카드 추가·편집·삭제·접기** — `MANUAL`
  - 사전 조건: 대시보드.
  - 절차: D-Day를 추가합니다(제목·날짜). 5개 이상 만들어 카드가 여러 줄이 되게 하고 `전체 보기`/`접기`를 누릅니다. 카드를 눌러 편집하고, 삭제도 합니다. `Flexbox` 설정을 바꿔 봅니다.
  - 기대: 카드가 최대 4줄로 접히고 `전체 보기`/`접기`가 동작합니다. D-Day 상태 배지(남은/지난 일)가 날짜와 맞고, 편집·삭제가 저장됩니다. 레이아웃 설정에 따라 줄바꿈·가로 배치가 바뀝니다.

- **TC-DASH-03 · 작성 잔디(연속 기록)** — `PARTIAL`
  - 사전 조건: 여러 날짜에 걸친 일기(빈 날 포함).
  - 절차: 대시보드의 작성 잔디 카드에서 연속 기록 상태를 보고 규칙(기본·Two Day Rule)을 바꿉니다. 히트맵 사각형을 눌러 그날의 일기를 봅니다.
  - 기대: 규칙에 따라 연속 기록이 끊기는 날과 상태 배지가 달라지고, 월 경계와 자정 기준이 맞습니다. 사각형을 누르면 그날 일기 다이얼로그가 열리고, 빈 이력에서도 카드가 깨지지 않습니다.
  - 관련 테스트: `StreakUtilsTest`.

- **TC-DASH-04 · 과거의 오늘(On This Day)** — `PARTIAL`
  - 사전 조건: 작년 같은 월·일에 쓴 일기.
  - 절차: 대시보드의 과거의 오늘 카드를 봅니다. 과거 일기가 있는 날짜와 없는 날짜를 각각 확인합니다.
  - 기대: 같은 월·일의 과거 연도 일기를 보여 주고, 누르면 해당 일기가 열립니다. 과거 일기가 없으면 빈 상태가 표시됩니다.
  - 관련 테스트: `OnThisDayUtilsTest`.

- **TC-DASH-05 · 일기 트리** — `MANUAL`
  - 사전 조건: 일기 연결이 있는 일기.
  - 절차: 바텀시트의 `트리뷰`로 `TreeTimelineActivity`를 엽니다. 노드를 펼치고 접고, 옵션 다이얼로그를 열어 항목을 바꿔 봅니다. 연결이 하나도 없는 상태도 봅니다.
  - 기대: 연결된 일기가 부모-자식 트리로 표시되고 노드를 눌러 해당 일기를 엽니다. 옵션 변경이 화면에 반영되고, 연결이 없을 때 빈 상태로 안전하게 뜹니다.

- **TC-DASH-06 · 사진 하이라이트** — `PARTIAL`
  - 사전 조건: 사진이 첨부된 일기, 설정 → 기본 설정의 `첨부사진 하이라이트 (메인화면)`·`(대시보드)`.
  - 절차: 두 옵션을 켜고 메인과 대시보드를 다시 엽니다. 배너의 자동 넘김과 접힘 동작을 보고, 대시보드에서 배너 표시/숨김을 토글합니다. 사진이 없는 상태·오래된 사진만 있는 상태도 봅니다.
  - 기대: 옵션에 따라 해당 화면에 배너가 나타나고 사진이 하이라이트 기간 규칙대로 고릅니다. 토글로 배너를 켜고 끌 수 있고, 빈 스캔 결과가 캐시되어 다시 찾지 못하는 일이 없습니다.
  - 관련 테스트: `PhotoHighlightUtilsTest`, `PhotoHighlightManagerTest`.

- **TC-DASH-07 · 대시보드 차트 카드** — `PARTIAL`
  - 사전 조건: 대시보드, 일기·심벌·태그 데이터.
  - 절차: 대시보드 차트 페이지에서 작성시간·심벌·태그 카드를 넘겨 봅니다. 개발자 콘솔에서 가중치 차트 표시 옵션을 켜고 대시보드를 다시 열어 가중치 카드가 추가되는지 봅니다. 회전과 복귀를 합니다.
  - 기대: 작성시간·심벌·태그 카드가 통계 화면 차트와 같은 수치를 보여 주고, 가중치 카드는 디버그 옵션을 켰을 때만 나타납니다. 회전 뒤에도 카드 상태가 유지됩니다.
  - 관련 테스트: `WritingTimeStatisticsTest`, `SymbolStatisticsTest`, `TagStatisticsTest`, `WeightChartMathTest`.

#### 통계

- **TC-STAT-01 · 작성 시간별 통계 차트** — `PARTIAL`
  - 사전 조건: 시간대가 다른 일기 여러 건.
  - 절차: 메인 메뉴 → 통계(차트)를 열어 기본 차트인 `작성 시간별 통계`를 봅니다. 하루 24시간을 반 시간 구간으로 나눈 분포와 구간 요약을 읽고, 가로 방향으로도 봅니다.
  - 기대: 각 일기가 쓴 시각의 반 시간 구간에 들어가고, 요약 수치가 실제 건수와 맞습니다.
  - 관련 테스트: `WritingTimeStatisticsTest`.

- **TC-STAT-02 · 심벌 전체 차트** — `PARTIAL`
  - 사전 조건: 여러 심벌의 일기.
  - 절차: 통계 팝업 메뉴에서 `심벌별 통계 전체`를 고릅니다. 행을 스크롤하고 커스텀 심벌 아이콘도 봅니다. 심벌이 없는 상태를 봅니다.
  - 기대: 심벌별 건수가 많은 순으로 표시되고 커스텀 심벌도 포함됩니다. 빈 상태에서 크래시가 없습니다.
  - 관련 테스트: `SymbolStatisticsTest`.

- **TC-STAT-03 · 태그별 통계 TOP10 차트** — `PARTIAL`
  - 사전 조건: 태그가 붙은 일기.
  - 절차: 통계 팝업 메뉴에서 `태그별 통계 TOP10`을 고릅니다. 링과 범례를 보고, 태그가 없는 상태도 봅니다.
  - 기대: 사용 횟수 상위 태그와 비중이 링·범례로 그려지고 수치가 실제 데이터와 맞습니다. 빈 상태 안내가 나옵니다.
  - 관련 테스트: `TagStatisticsTest`.

- **TC-STAT-04 · 가중치 차트와 모드(ENTRY·MONTHLY)** — `PARTIAL`
  - 사전 조건: 개발자 콘솔에서 가중치 차트 표시를 켠 상태. 체중 심벌 일기의 제목에 숫자가 들어가야 합니다(`70.5`, `체중 70.5kg` 등).
  - 절차: 대시보드 가중치 카드에서 `ENTRY`와 `MONTHLY`를 바꿔 봅니다. 채우기 표시를 바꾸고, 화면을 회전하거나 백그라운드로 보냈다 돌아옵니다. 숫자가 없는 제목·체중 심벌이 아닌 일기도 섞어 봅니다.
  - 기대: 제목의 숫자를 체중으로 읽어 점·월별 점으로 그리고, 숫자가 없거나 체중 심벌이 아닌 일기는 제외합니다. 모드와 채우기 옵션이 회전·복귀 뒤에도 유지됩니다. 차트 축·눈금이 글자 크기와 가로·세로 폭에 맞게 계산됩니다.
  - 관련 테스트: `WeightStatisticsTest`, `WeightChartMathTest`, `SettingEnumRestoreTest.weightChartMode_keepsPersistedNamesAndRestoresFromSavedStateString` (모드 이름·저장 상태 문자열만; 화면 회전·차트 동작은 수동).

- **TC-STAT-05 · 차트 전환 메뉴와 단일 차트 진입** — `MANUAL`
  - 사전 조건: 통계 화면.
  - 절차: 통계 팝업 메뉴를 열어 `작성 시간별 통계`·`심벌별 통계 전체`·`태그별 통계 TOP10`을 차례로 고릅니다. 메뉴 표시가 스크롤되지 않는지 봅니다. 대시보드 차트 카드에서 넘어오는 단일 차트 진입도 확인합니다.
  - 기대: 선택한 차트가 그 자리에 바뀌고 메뉴 항목이 세 개를 모두 보여 줍니다. 단일 차트 진입에서는 요청한 차트 하나만 표시되고 툴바·뒤로 가기가 정상 동작합니다.

### 3.5 설정·테마·폰트·다국어·잠금·알람/스케줄

#### 설정·테마·폰트·다국어

- **TC-SET-01 · 기본 설정 카드 전체** — `PARTIAL`
  - 사전 조건: 설정 → 기본 설정, GMS 빌드와 FOSS 빌드.
  - 절차: 테마변경, 마크다운 문법, 키보드 시크릿 모드, 빠른 설정, 첨부사진 하이라이트(메인·대시보드), 태스크 심벌 최상단 정렬, 기한 지난 태스크 알림, 태그 관리, 위치정보 표시, 다국어 설정, 섬네일 크기(40\~200dp, 10dp 단위), 날짜 표시형식(6종), 종일 기본 설정, 시간 표시형식(기본값/12시간제/24시간제), 다이어리 콘텐츠 요약과 최대 라인수(1\~20), 카드뷰 디자인 최적화, 영문 대소문자 구분, 캘린더 시작 요일, 캘린더 정렬, 본문 글자수 세기, 경과 일수, 스크롤 위치 설정, 구글플레이 인앱 리뷰(GMS 전용) 카드를 차례로 바꿉니다.
  - 기대: 대부분의 카드는 바꾸는 즉시 저장되고, 날짜·시간 카드는 지금 형식의 미리보기가 보입니다. `최대 라인수`는 콘텐츠 요약이 켜졌을 때만 보입니다. `구글플레이 인앱 리뷰` 스위치는 FOSS 빌드에서 숨겨집니다. 날짜·시간 표시 변경이 목록·읽기 화면·위젯에 반영됩니다.
  - 관련 테스트: `DateUtilsTest`.

- **TC-SET-02 · 글꼴 이름 매핑 표시** — `AUTO`
  - 사전 조건: `fossDebug` 빌드, 기기 또는 에뮬레이터.
  - 절차: `FontUtilsTest`를 실행합니다(영문·한국어 로케일 모두).
  - 기대: `NanumPen.ttf`는 로케일별 글꼴 목록 제목(`NanumPen` / `나눔손글씨 펜`)으로, 목록에 없는 `consola.ttf`는 확장자를 뺀 `consola`로 표시됩니다.
  - 관련 테스트: `FontUtilsTest` (2개).

- **TC-SET-03 · 폰트 설정 UI(글꼴·크기·줄간격·TTF·볼드)** — `MANUAL`
  - 사전 조건: 설정 → 폰트 설정.
  - 절차: 글꼴을 바꾸고, 글자 크기·줄간격 슬라이더를 움직이고, `볼드` 스위치를 켜고 끕니다. 시스템 파일 선택기로 사용자 TTF 글꼴을 추가합니다. 메인·읽기·편집·설정·Compose 화면을 확인합니다.
  - 기대: 변경한 글꼴·크기·줄간격·볼드가 모든 화면과 Compose 텍스트에 반영되고 재시작 뒤에도 유지됩니다. 사용자 TTF 글꼴이 목록에 추가되고 선택할 수 있습니다. 글꼴 파일이 잘못된 경우에도 크래시 없이 기본 글꼴로 동작합니다.

- **TC-SET-04 · 테마·색상·런처 프리셋** — `MANUAL`
  - 사전 조건: 설정 → 기본 설정 → 테마변경(`CustomizationActivity`).
  - 절차: 기본 색상·카드 뷰 배경·화면 배경·텍스트 색상을 하나씩 바꿉니다. EasyDiary·Dark·Green·Brown 프리셋을 고릅니다. 저장 버튼이 나타나면 누릅니다. 앱을 다시 열고 홈 화면 아이콘·스플래시를 봅니다.
  - 기대: 색 바꾸면 툴바에 저장이 나타나고, 저장하면 메인 화면이 새 테마로 다시 열립니다. 모든 XML·Compose·다이얼로그에 테마가 적용됩니다. 프리셋을 저장하면 해당 런처 아이콘·스플래시 테마(`activity-alias` 프리셋)가 바뀝니다. 저장하지 않은 변경이 있는 동안에는 뒤로 가기로 화면을 나갈 수 없습니다.

- **TC-SET-05 · 다국어 설정과 13개 로케일 문자열** — `PARTIAL`
  - 사전 조건: 설정 → 기본 설정 → 다국어 설정.
  - 절차: `시스템 기본값`과 12개 언어(Deutsch, English, Español, Français, हिन्दी, Italiano, 日本語, 한국어, Русский, Santali, 简体中文, 繁體中文)를 바꿔 봅니다. 날짜·시간 형식과 설정 화면, 알림 문구를 확인합니다.
  - 기대: 언어가 즉시 적용되고 앱 재시작 뒤에도 유지됩니다. 13개 `strings.xml`의 키 집합이 정확히 같아 누락된 번역이 없습니다.
  - 관련 테스트: `StringTranslationTest.checkMissingTranslations`.

- **TC-SET-06 · 빠른 설정과 흔들기** — `PARTIAL`
  - 사전 조건: 가속도 센서가 있는 기기.
  - 절차: 기본 설정에서 `빠른 설정`을 켜고 기기를 흔들어 빠른 설정 화면(`QuickSettingsActivity`)을 엽니다. 카드 몇 개(마크다운, 콘텐츠 요약, 사진 하이라이트, 미래일정 등)를 토글합니다. 빠른 설정을 끄고 다시 흔들어 봅니다.
  - 기대: 빠른 설정이 켜져 있을 때만 흔들기로 화면이 열리고, 카드 토글이 즉시 저장되어 메인·위젯에 반영됩니다. 빠른 설정을 끄면 흔들어도 열리지 않습니다.
  - 관련 테스트: `ShakeDetectorTest`.

- **TC-SET-07 · 애플리케이션 정보** — `MANUAL`
  - 사전 조건: 설정 → 애플리케이션 정보.
  - 절차: 앱 평가하기(GMS 빌드만 실제 동작), 친구에게 공유, 자주 묻는 질문, 개인정보 보호정책, 릴리즈 노트, 오픈소스 라이선스 카드를 차례로 엽니다. `업데이트 후 릴리즈 노트 표시` 스위치를 끄고 켠 뒤 `릴리즈 노트` 카드를 누릅니다.
  - 기대: 각 카드가 해당 화면(FAQ·정책·라이선스는 마크다운 뷰어)을 엽니다. 릴리즈 노트 자동 표시 스위치는 업데이트 후 자동 팝업만 제어하고, `릴리즈 노트` 카드는 스위치와 무관하게 전체 노트를 엽니다. (PR #556)

- **TC-SET-08 · 개발자 콘솔** — `MANUAL`
  - 사전 조건: 최신 빌드.
  - 절차: 애플리케이션 정보의 `오픈소스 라이선스` 카드를 길게 눌러 디버그 콘솔을 켭니다. 개발자 화면(`DevActivity`)에 들어가 카드와 검색을 써 봅니다. JSON 내보내기, 알림 테스트, 샘플 데이터(`lab`), 빌드 정보(git 커밋 해시·제목)를 확인합니다. 다시 길게 눌러 콘솔을 끕니다.
  - 기대: 길게 누르면 `Debug console is enabled.` 안내와 함께 런처가 DEBUG 프리셋으로 바뀌고, 다시 길게 누르면 꺼지며 EasyDiary 프리셋으로 돌아갑니다. 개발자 화면 카드와 검색 필터가 동작하고, JSON 내보내기 파일의 필드 이름이 이전 버전과 같습니다. (PR #553의 커밋 해시·제목 표시 포함)

#### 잠금

- **TC-LOCK-01 · 앱 PIN 잠금(4자리) 설정·해제·잠금 해제** — `MANUAL`
  - 사전 조건: 설정 → 잠금 설정.
  - 절차: `핀 잠금설정` 스위치를 켜고 4자리 PIN을 두 번 입력해 확인 대화상자(`핀 잠금번호를 「1234」로 설정하시겠습니까?`)를 확인합니다. 앱을 백그라운드로 보냈다 돌아와 PIN 화면(`PinLockActivity`)에서 올바른 PIN과 틀린 PIN을 넣어 봅니다. 스위치를 꺼 해제합니다. 잠금 중 홈 화면 위젯을 봅니다.
  - 기대: PIN 설정 후 앱 앞으로 나올 때마다 PIN을 묻습니다. 올바른 PIN은 통과, 틀린 PIN은 거부됩니다. 지문 잠금이 켜져 있으면 PIN을 끌 수 없다는 안내가 뜨고, 지문을 끈 뒤에는 PIN을 끌 수 있습니다. 잠금이 켜진 동안 위젯에는 일기 목록이 나오지 않고, 해제하면 바로 다시 그려집니다. (이슈 #440)

- **TC-LOCK-02 · 지문인식 잠금** — `MANUAL`
  - 사전 조건: 지문이 등록된 기기, PIN 잠금 설정 여부.
  - 절차: PIN 없이 `지문인식 잠금` 스위치를 켜 봅니다. PIN을 설정한 뒤 다시 켜서 시스템 지문 확인을 통과합니다. 앱을 다시 열어 지문으로 잠금을 풉니다. 지문을 추가하거나 모두 삭제한 뒤 앱을 엽니다. 스위치를 끕니다.
  - 기대: PIN 없이는 `지문인식 잠금을 이용하려면 PIN 설정을 먼저해야 합니다.` 안내만 나옵니다. PIN이 있으면 지문 화면과 시스템 지문 인증을 거쳐 설정됩니다. 지문 정보가 바뀌면 저장된 키를 쓸 수 없어 PIN 모드로 변경을 제안합니다. 해제하면 지문 잠금 화면이 사라지고 PIN 잠금은 남습니다.

- **TC-LOCK-03 · 잠금 설정의 백업 제외** — `MANUAL`
  - 사전 조건: PIN·지문 잠금을 설정한 기기와, 다른 기기에서 백업을 복원할 상태.
  - 절차: 앱 자체 데이터베이스 백업 ZIP의 JSON에 PIN·지문 값이 없는지 확인합니다. 다른 기기에서 그 백업을 복원하고 앱을 엽니다. Android 12 이상에서는 OS 클라우드 백업·기기 전송에서 잠금 설정 파일(`aaf_lock_prefs.xml`)이 빠지는지 확인합니다.
  - 기대: 앱 자체 백업은 PIN 사용 여부·PIN·일시정지 시각, 지문 사용 여부·키·IV·실패 횟수 등 잠금 값을 담지 않습니다. 복원한 기기는 앱 잠금 없이 시작합니다. v1.4.358 이전 OS 백업을 복원한 경우에만 PIN이 남을 수 있고 지문은 꺼집니다. (이슈 #322)

#### 알람·스케줄

- **TC-SCH-01 · 스케줄 카드·추가·편집·삭제** — `PARTIAL`
  - 사전 조건: 설정 → 스케줄 설정, GMS 빌드와 FOSS 빌드.
  - 절차: `새로운 스케줄`로 스케줄 유형마다 하나씩 만듭니다(다이어리 쓰기, 다이어리 백업(앱 내부 저장소), 전체 백업(외부 폴더), GMS: 다이어리 백업(구글드라이브)·구글캘린더 동기화). 요일·시각·설명·폴더·비밀번호·파일 처리 방식·보관 개수를 바꿔 봅니다. 설명/요일을 비우고 확인을 누릅니다. 카드를 눌러 편집하고 스위치를 토글하고, 휴지통으로 삭제합니다.
  - 기대: 유형별 입력란이 나타나고, 요일·설명·백업 폴더가 비면 각각 안내가 뜹니다. `전체 백업(외부 폴더)`은 `고정 파일명으로 덮어쓰기`/`실행할 때마다 새 파일 만들기`와, 새 파일 모드일 때 `모든 백업 보관`/최근 3·5·10개 보관을 고를 수 있습니다. 백업 비밀번호는 평문이 아니라 Keystore로 봉인된 `ks1:<iv>:<ciphertext>`로 저장됩니다. 새 스케줄은 꺼진 채로 시작합니다. FOSS 빌드의 대화상자에는 구글 스케줄 유형이 나타나지 않습니다.
  - 관련 테스트: `AlarmBackupPasswordCipherTest`, `ExternalBackupFolderTest`.

- **TC-SCH-02 · 경고 카드와 알림·정확한 알람 권한** — `MANUAL`
  - 사전 조건: Android의 알림 권한 또는 정확한 알람 권한이 꺼진 상태.
  - 절차: 켜져 있는 스케줄이 있을 때 스케줄 설정 페이지의 경고 카드를 봅니다. 각 카드의 `설정` 버튼으로 시스템 화면을 열고 권한을 허용한 뒤 앱으로 돌아옵니다. 정확한 알람 없이 스케줄 스위치를 켜고, 새 스케줄 대화상자도 열어 봅니다.
  - 기대: 빠진 권한마다 경고 카드(`정확한 알람 권한이 필요합니다`, `알림 권한이 필요합니다`)가 뜹니다. 돌아오면 상태를 다시 읽어 켜져 있는 스케줄을 앱 재시작 없이 다시 등록하고 카드가 사라집니다. 정확한 알람이 없으면 스위치가 켜지지 않고 안내 대화상자가 `설정`·`취소`와 함께 뜹니다.

- **TC-SCH-03 · 스케줄 실행(일기 알림·DB 백업·외부 폴더 전체 백업)** — `PARTIAL`
  - 사전 조건: 켜진 스케줄 3종, 알림·정확한 알람 권한, 외부 폴더 권한.
  - 절차: 곧 도래하는 시각으로 세 스케줄을 각각 등록하고 기다립니다. 결과 알림과 파일을 확인합니다. 다음 회차 알람이 다시 등록되는지도 봅니다.
  - 기대: 다이어리 쓰기 스케줄은 지정 시각에 알림을 띄우고, 내부 저장소 DB 백업은 ZIP을 만들어 결과를 알립니다. 전체 백업(외부 폴더)은 선택한 처리 방식대로 `easy_diary.zip`을 덮어쓰거나 `easy_diary_yyyyMMdd_HHmmss.zip`을 새로 만들고, 보관 개수를 넘은 이전 파일만 지웁니다. 폴더의 다른 파일은 건드리지 않습니다. 알림 small icon은 TC-SMOKE-12를 따릅니다.
  - 관련 테스트: `AlarmBackupPasswordCipherTest`, `ExternalBackupFolderTest`.

- **TC-SCH-04 · 백업 비밀번호를 열 수 없을 때 스케줄 OFF** — `PARTIAL`
  - 사전 조건: 비밀번호를 걸어 둔 백업 스케줄. 다른 기기에서 복원한 백업이거나 Keystore가 초기화된 폰.
  - 절차: 그 스케줄이 실행될 시각을 맞춥니다. 스케줄 설정 페이지와 알림, 백업 폴더를 확인합니다.
  - 기대: 복호화할 수 없는 `ks1:` 비밀번호로 암호화하지 않은 압축 파일을 만들지 않습니다. 실행을 건너뛰고, 스케줄이 스스로 꺼지며, 비밀번호를 다시 입력하라는 알림이 뜹니다.
  - 관련 테스트: `AlarmBackupPasswordCipherTest`.

- **TC-SCH-05 · 재부팅·복원 뒤 스케줄 재등록** — `MANUAL`
  - 사전 조건: 켜진 스케줄(내부 백업·외부 폴더·GMS 유형 포함).
  - 절차: 기기를 재부팅합니다. 데이터베이스 백업을 복원합니다. FOSS 빌드에서 GMS 유형 스케줄이 들어 있는 백업을 복원한 경우도 봅니다.
  - 기대: 재부팅·복원 뒤 켜져 있던 스케줄이 다시 등록되어 다음 시각에 실행됩니다. FOSS 빌드로 복원된 구글 스케줄 유형은 꺼지고 알림으로 알립니다.

### 3.6 백업·복원·내보내기

- **TC-BAK-01 · 데이터베이스 백업(내부 저장소, 평문·암호화)** — `PARTIAL`
  - 사전 조건: 설정 → 백업 및 복구(디바이스 저장소).
  - 절차: `다이어리 백업하기`를 눌러 비밀번호 대화상자에서 (1) 두 칸을 비우고 `계속`, (2) 같은 비밀번호를 두 번 입력, (3) 서로 다른 비밀번호를 입력해 봅니다. `내부 저장소에 백업`을 고릅니다. 취소도 해 봅니다.
  - 기대: 비운 경우 평범한 ZIP, 같은 비밀번호면 AES-256 ZIP이 앱 내부 `AAFactory/EasyDiary/Backup/Database/`에 `easy_diary.db_<yyyyMMdd_HHmmss>.zip`으로 만들어지고 `Operation completed.` 안내가 뜹니다. 두 값이 다르면 `비밀번호가 일치하지 않습니다.`가 뜨고 쓰지 않으며, 취소해도 쓰지 않습니다.
  - 관련 테스트: `ZipCentralDirectoryTest`, `BackupRestoreRoundTripTest.generateRoomDataMap_exportsEveryBackupSectionWithoutChangingStoredData` (내보내는 9개 섹션 확인; ZIP 생성·암호화는 수동).

- **TC-BAK-02 · 데이터베이스 백업(외부 저장소 SAF)** — `MANUAL`
  - 사전 조건: 시스템 파일 선택기(SAF).
  - 절차: `다이어리 백업하기`에서 비밀번호를 정하고 `외부 저장소에 백업`을 골라 파일 선택기로 위치를 지정합니다. 파일 앱에서 파일을 확인하고 복원에서도 고를 수 있는지 봅니다. 위치 선택을 취소해 봅니다.
  - 기대: 선택한 위치에 ZIP이 저장되고 `Operation completed.` 안내가 뜹니다. 취소하면 아무것도 쓰지 않고 입력한 비밀번호도 버립니다.

- **TC-BAK-03 · 데이터베이스 복원(내부·외부, 평문·암호화)** — `PARTIAL`
  - 사전 조건: TC-BAK-01·02로 만든 백업과, 백업에 없는 새 일기.
  - 절차: `다이어리 복구하기`에서 `내부 저장소에서 복원` 목록을 열고 최신순인지 봅니다. 외부 저장소에서 복원을 골라 파일을 고릅니다. 암호화 파일에는 빈 비밀번호·틀린 비밀번호·맞는 비밀번호를, 잘못된 파일에는 임의 ZIP을 넣어 봅니다.
  - 기대: 암호화 ZIP은 비밀번호를 묻고 틀이면 `비밀번호가 올바르지 않습니다. 다시 시도하세요.`, 비우면 `이 백업 파일의 비밀번호를 입력하세요.`가 나오며, 백업이 아닌 파일은 `올바른 백업 파일이 아닙니다.`로 거부됩니다. 복원은 현재 데이터를 합치지 않고 교체하며, 스케줄 재등록·언어 적용·앱 새로 고침을 수행합니다.
  - 관련 테스트: `ZipCentralDirectoryTest`, `ZipHelperDecompressTest`, `BackupRestoreRoundTripTest.onDeviceExport_readsBackThroughTheImportRoomDataJsonSteps` (import JSON 단계로 되읽기; 실제 교체 복원·비밀번호 검증은 수동).

- **TC-BAK-04 · 전체 데이터 백업** — `MANUAL`
  - 사전 조건: 사진·커스텀 심벌·포스트카드·폰트 파일이 있는 작업 디렉터리.
  - 절차: `전체 데이터 백업`을 누르고 비밀번호를 정한 뒤 시스템 파일 선택기로 `yyyyMMddHHmmss.zip`을 저장합니다. 압축 중 알림과 완료 알림을 보고, 파일 크기와 대시보드의 전체 데이터 백업 시각을 확인합니다. 위치 선택을 취소해 봅니다.
  - 기대: 백그라운드 포그라운드 작업으로 데이터베이스 스냅샷과 `Photos/`, `CustomSymbols/`, `Postcards/`, `Fonts/`, `Markdown/`이 한 ZIP에 담깁니다. 완료 알림에 `내보내기 완료`와 파일 크기가 나오고, 대시보드 기록이 갱신됩니다. 백업 파일은 `전체 데이터 복구`에서 검사·복원할 수 있습니다.

- **TC-BAK-05 · 전체 데이터 복구와 ZIP 안전성** — `PARTIAL`
  - 사전 조건: TC-BAK-04의 전체 백업(평문·암호화)과, 데이터베이스 전용 ZIP·손상된 ZIP.
  - 절차: `전체 데이터 복구`에서 각 파일을 고릅니다. 복구 완료 알림 뒤 `다이어리 복구하기`로 그 안의 데이터베이스 스냅샷을 선택합니다. 악의적인 ZIP 엔트리(`../`, 절대 경로, 작업 루트 밖 심벌릭 링크)도 함께 검증합니다.
  - 기대: 잘못된 ZIP은 `올바른 백업 파일이 아닙니다.`로 거부합니다. 암호화 ZIP은 비밀번호를 묻고, 올바른 전체 백업은 작업 디렉터리에 풀린 뒤 `가져오기 완료 — 이제 다이어리 복구하기 기능에서 복원 지점을 선택할 수 있습니다.` 알림이 뜹니다. 경로 탈출·절대 경로·루트 밖 링크 엔트리는 작업 루트 밖에 파일을 만들지 않습니다.
  - 관련 테스트: `ZipHelperDecompressTest`, `ZipCentralDirectoryTest`, `BackupRestoreRoundTripTest` (내보내기 JSON 왕복; 전체 백업 ZIP 복구는 수동).

- **TC-BAK-06 · 백업 파일 목록·삭제** — `MANUAL`
  - 사전 조건: 내부 저장소에 데이터베이스 백업 2개 이상.
  - 절차: `다이어리 백업파일 삭제`를 열어 최신순 목록과 제목(`다이어리 백업파일 삭제 (Total: N)`)을 확인합니다. 하나를 체크해 삭제하고 확인한 뒤, 다시 열어 지워졌는지 봅니다.
  - 기대: 앱 내부 저장소의 데이터베이스 백업만 나오고, 확인하면 체크한 파일만 삭제됩니다. 외부로 저장한 백업·전체 백업은 이 목록에 나타나지 않습니다.

- **TC-BAK-07 · 외부 폴더 자동 전체 백업 스케줄** — `PARTIAL`
  - 사전 조건: `전체 백업(외부 폴더)` 스케줄과 폴더 접근 권한.
  - 절차: 고정 파일명 모드로 실행하고, 새 파일 모드·보관 개수 3개로 여러 번 실행합니다. 폴더에 관계없는 파일도 하나 넣어 둡니다.
  - 기대: 고정 모드는 `easy_diary.zip`을 덮어쓰고, 새 파일 모드는 `easy_diary_yyyyMMdd_HHmmss.zip`을 만든 뒤 보관 개수만큼 남기고 오래된 타임스탬프 파일만 지웁니다. `easy_diary.zip`이나 다른 이름의 파일은 세지도 지우지도 않습니다. 비밀번호를 열 수 없는 경우에는 TC-SCH-04대로 꺼지고 비밀번호를 다시 묻습니다.
  - 관련 테스트: `ExternalBackupFolderTest`.

- **TC-BAK-08 · 복원 시 데이터 교체 범위와 경계** — `PARTIAL`
  - 사전 조건: 백업 직후 새 일기를 쓰고 설정을 바꾼 상태.
  - 절차: 데이터베이스 백업을 복원합니다. 백업 이후에 쓴 일기·새 태그·새 D-Day·스케줄·행동 로그·설정을 봅니다. 커스텀 심벌이 등록된 상태에서 설정 백업→복원 뒤 앱을 재시작합니다.
  - 기대: 복원은 병합이 아니라 교체입니다 — 백업에 있는 `DIARY`·`TAGS`·`DIARY_TAG_CROSS_REF`·`CUSTOM_SYMBOL`·`ALARM`·`D_DAY`·`ACTION_LOG`·`PREFERENCE`를 지우고 다시 씁니다. 백업 이후에 쓴 일기는 사라집니다. 잠금 설정은 복원되지 않고(TC-LOCK-03), 커스텀 심벌 경로 JSON은 복원되어 재시작 뒤에도 아이콘이 보입니다.
  - 관련 테스트: `BackupRestoreRoundTripTest` (`onDeviceExport_readsBackThroughTheImportRoomDataJsonSteps`, `modelObjects_roundTripThroughTheExportAndImportJsonFormat`, `modelMappers_preserveFieldsThroughRoomEntities` — JSON 단계·필드 보존까지; `importRoomData()` 교체 실행은 수동), `DiaryBackupTagTest`, `CustomSymbolBackupTest`, `AlarmBackupPasswordCipherTest`.

- **TC-BAK-09 · ZIP 추출 경로 탈출 차단** — `AUTO`
  - 사전 조건: `fossDebug` 빌드, 기기 또는 에뮬레이터.
  - 절차: `ZipHelperDecompressTest`를 실행합니다.
  - 기대: 정상 상대 경로 엔트리는 작업 디렉터리 아래에 풀리고, `../` 경로 탈출·절대 경로·작업 루트 밖을 가리키는 기존 부모 심벌릭 링크 엔트리는 거부되어 루트 밖에 파일을 만들지 않습니다.
  - 관련 테스트: `ZipHelperDecompressTest` (4개).

- **TC-EXP-01 · PDF 내보내기(읽기 화면 단일)** — `PARTIAL`
  - 사전 조건: 사진이 있는 일기와 암호화 일기, 읽기 화면.
  - 절차: 읽기 화면 ⋮ → PDF 내보내기로 옵션 대화상자를 열어 사진 포함 여부를 고르고 저장 위치를 지정합니다. 저장된 PDF를 엽니다.
  - 기대: 날짜·제목·본문·심벌과(선택 시) 사진이 페이지에 담기고, 암호화 일기는 내용 없이 안내됩니다. 파일 이름이 내보내기 규칙을 따르고 PDF가 열립니다.
  - 관련 테스트: `PdfExportUtilsTest`.

- **TC-EXP-02 · 포스트카드 생성·뷰어·공유** — `PARTIAL`
  - 사전 조건: 사진이 있는 일기.
  - 절차: 읽기 화면 ⋮ → 포스트카드 만들기(`PostcardActivity`)로 사진과 문구를 배치하고 텍스트·배경 색을 바꿔 저장합니다. 메인 옵션 메뉴의 포스트카드 뷰어(`PostcardViewerActivity`)에서 페이지를 넘기고 확대·공유합니다. 암호화 일기의 포스트카드도 확인합니다.
  - 기대: 포스트카드가 만들어져 뷰어에 표시되고 핀치 줌·공유가 동작합니다. 암호화 일기의 첨부 사진은 읽기 화면과 같은 정책으로 숨겨집니다.
  - 관련 테스트: `PostcardPhotoUtilsTest`.

### 3.7 위젯·알림·바로가기·딥링크

- **TC-WGT-01 · 홈 위젯 표시 규칙** — `MANUAL`
  - 사전 조건: 홈 화면에 Easy Diary 위젯 배치.
  - 절차: 위젯에 일기 목록이 보이는지 봅니다. `마크다운 문법`, `미래일정 숨김`, 날짜·시간 표시형식을 각각 바꿔 봅니다. 암호화 일기가 섞인 상태, PIN·지문 잠금을 켠 상태도 봅니다.
  - 기대: 마크다운 옵션을 켜면 마크다운과 할 일 체크박스가, 끄면 원문이 표시됩니다. 미래일정 숨김과 날짜·시간 형식이 위젯에 반영됩니다. 암호화 일기는 암호문 대신 안내 문구로 보이고, 잠금이 켜진 동안에는 일기 목록이 나오지 않습니다. (이슈 #430·#431·#432·#438·#440)

- **TC-WGT-02 · 위젯 갱신·탭 열기·글쓰기** — `MANUAL`
  - 사전 조건: 홈 화면 위젯.
  - 절차: 일기를 쓰기·수정·삭제·복제·암호화하고, 잠금 스위치와 위젯 관련 설정을 바꿉니다. 위젯의 일기 항목을 눌러 엽니다. 위젯의 쓰기 버튼으로 일기를 씁니다.
  - 기대: 위의 동작 직후 위젯이 다시 그려집니다. 일기 항목을 누르면 다른 일기가 아니라 그 일기가 열립니다(`DIARY_SEQUENCE`의 `Long` 값). 쓰기 버튼은 일기 쓰기 화면을 열고, 저장하면 위젯에 새 일기가 보입니다. (이슈 #436·#440)

- **TC-NOTI-01 · 일기 쓰기 스케줄 알림** — `MANUAL`
  - 사전 조건: 알림 권한, 곧 도래하는 `다이어리 쓰기` 스케줄.
  - 절차: 시각이 되면 알림을 봅니다. 알림을 눌러 앱에 들어가고, 알림의 동작 버튼을 눌러 봅니다. 스케줄을 끄고 같은 시각을 기다려 봅니다.
  - 기대: 지정한 요일·시각에만 알림이 뜨고 제목·설명 문구가 스케줄 설명과 맞습니다. small icon은 TC-SMOKE-12의 고양이 아이콘입니다. 눌렀을 때 관련 화면으로 들어가고, 꺼 둔 스케줄은 알림을 띄우지 않습니다.

- **TC-NOTI-02 · 기한 지난 태스크 알림과 태스크 칩** — `MANUAL`
  - 사전 조건: `기한 지난 태스크 알림`을 켜고 알림 권한을 허용. 할 일 심벌(`80`, `81`)과 완료 심벌(`82`, `83`)이 들어간 일기들(어제 날짜, 오늘 날짜, 미래 날짜).
  - 절차: 메인 화면을 열어 툴바의 미완료 태스크 칩·부제와 알림을 봅니다. 칩을 눌러 할 일 목록으로 들어가 필터(전체/하는 중/완료/취소)를 봅니다. `태스크 심벌 최상단 정렬`도 켜 봅니다.
  - 기대: 어제 날짜의 끝나지 않은 할 일만 기한 지난 태스크 알림 대상이 됩니다. 툴바 칩이 미완료 개수를 보여 주고 누르면 해당 일기 목록을 엽니다. 완료·취소 심벌이 필터대로 걸러지고, 태스크 심벌 최상단 정렬을 켜면 목록과 위젯에서 위로 올라옵니다.

- **TC-APP-01 · 딥링크·일기 링크·클릭 가능한 링크** — `PARTIAL`
  - 사전 조건: 일기 여러 건, 다른 앱에서 링크를 열 수 있는 상태.
  - 절차: 읽기 화면 ⋮ → 링크 복사로 복사한 `easydiary://diary/{sequence}`를 `adb shell am start -a android.intent.action.VIEW -d ...`나 브라우저로 엽니다. 본문에 일기 링크, 일반 URL, 전화번호를 넣고 읽기 화면에서 눌러 봅니다.
  - 기대: 앱이 해당 일기를 엽니다. 본문의 일기 링크는 앱 안에서 그 일기로 이동하고, URL·전화번호는 각각 열기·걸기 동작으로 이어집니다. 링크가 암호화 일기를 가리켜도 암호문이 아니라 안내가 나옵니다.
  - 관련 테스트: `DiaryLinkUtilsTest`, `ClickableLinkUtilsTest`.

- **TC-APP-02 · 런처 아이콘 프리셋과 고정 바로가기** — `MANUAL`
  - 사전 조건: 홈 화면에 고정한 Easy Diary 바로가기.
  - 절차: 테마변경에서 EasyDiary·Dark·Green·Brown 프리셋을 차례로 저장하고 런처 아이콘·스플래시를 봅니다. 업데이트 설치 전후로 고정한 바로가기가 남아 있는지 봅니다. 디버그 콘솔을 켜고 끄며 DEBUG 프리셋 아이콘도 봅니다.
  - 기대: 기존 alias 이름(`.activities.DiaryMainActivity.EasyDiary`와 형제)이 유지되어, 업데이트 뒤에도 고정된 바로가기가 그대로 있고 해당 프리셋 스플래시 테마로 앱을 엽니다. (이슈 #441)

- **TC-APP-03 · 저장소 권한 제거 회귀** — `AUTO`
  - 사전 조건: `fossDebug` 빌드, API 26 또는 API 33 이상 기기·에뮬레이터.
  - 절차: `StoragePermissionRemovalTest`를 실행합니다.
  - 기대: 매니페스트에 `READ_EXTERNAL_STORAGE`·`WRITE_EXTERNAL_STORAGE`가 없고, FileProvider가 앱 데이터 디렉터리의 포스트카드·첨부사진·스케치패드 파일을 서빙하며, 공유 저장소 루트는 없습니다. 저장소 권한 없이 앱 데이터 디렉터리에 쓰고 읽고 지울 수 있고, 위치·알림 권한 헬퍼가 플랫폼과 같은 결과를 냅니다. `PostcardActivity`가 권한 없이 열립니다.
  - 관련 테스트: `StoragePermissionRemovalTest` (8개).

### 3.8 플레이버별 검증

- **TC-FLAVOR-01 · `foss` 빌드 스모크와 구글 기능 부재** — `MANUAL`
  - 사전 조건: `fossDebug`·`fossRelease` 빌드. 구글 기능이 들어 있는 백업.
  - 절차: 설정 페이지 수(6개, 구글드라이브 페이지 없음), 스케줄 대화상자 유형(구글 두 유형 없음), 기본 설정의 구글플레이 인앱 리뷰 스위치(없음)를 확인합니다. 메인·읽기·통계·스케줄을 열어 봅니다. 구글드라이브·구글캘린더 스케줄이 들어 있는 백업을 복원합니다.
  - 기대: 구글 라이브러리가 없는 FOSS 빌드에서 구글 관련 화면·유형·스위치가 아예 보이지 않습니다. 구글 스케줄 유형이 들어 있는 백업을 복원하면 해당 스케줄이 꺼지고 알림으로 알립니다. 앱이 크래시 없이 동작합니다.

- **TC-FLAVOR-02 · `gmsProd` Google 계정 연결·초기화** — `MANUAL`
  - 사전 조건: `gmsProdRelease` 빌드, Google 계정.
  - 절차: 설정 → 백업 및 복구(Google Drive & Calendar)에서 `구글계정 연결`을 누르고 로그인합니다. 연결 뒤 계정 정보 카드를 보고, `구글 연동계정 초기화`를 누릅니다. 로그인을 취소한 경우도 봅니다.
  - 기대: 로그인하면 구글드라이브 연동 계정 정보가 표시되고 Drive 백업·캘린더 동기화가 사용 가능해집니다. 초기화하면 앱이 가진 토큰이 지워지고 로그인 전 상태로 돌아갑니다. 로그인 취소·실패에서 크래시가 없습니다.

- **TC-FLAVOR-03 · `gmsProd` Google Drive 백업·복원** — `MANUAL`
  - 사전 조건: Google 계정 연결, Drive.
  - 절차: `다이어리 백업하기`(드라이브)를 평문·비밀번호로 실행하고 `다이어리 복구하기`로 복원합니다. `다이어리 첨부사진 백업하기`/`복구하기`도 실행합니다. 네트워크를 끈 상태·계정 연결을 끊은 상태도 봅니다.
  - 기대: 데이터베이스와 첨부사진·커스텀 심벌 그림이 각각 진행·완료 알림과 함께 백업·복원됩니다. 진행 아이콘은 TC-SMOKE-12를 따릅니다. 네트워크·인증 오류에서 안내를 보여 주고 크래시가 없습니다.

- **TC-FLAVOR-04 · `gmsProd` Google Calendar 동기화** — `PARTIAL`
  - 사전 조건: Google 계정 연결, Google 캘린더 일정(오늘 기준 전후 3개월).
  - 절차: 설정의 `구글캘린더 동기화` 카드로 수동 동기화하고, `구글캘린더 동기화` 스케줄 유형으로도 실행합니다. 같은 일정을 다시 동기화해 봅니다. 공휴일 달력과 일반 달력이 섞인 계정도 봅니다.
  - 기대: 오늘 기준 전후 3개월 일정으로 일기가 만들어지고 이미 동기화한 일정은 중복 생성되지 않습니다. 공휴일 달력 판별 규칙이 동작합니다. FOSS 빌드의 대화상자에는 이 유형이 나타나지 않습니다.
  - 관련 테스트: `GoogleCalendarUtilsTest`.

- **TC-FLAVOR-05 · `lab` 트리 폴더 롱클릭 마크다운 동기화와 결과 요약** — `MANUAL`
  - 사전 조건: `labRelease` 빌드(또는 `labDebug`), GitHub 토큰 설정, 트리에 동기화할 마크다운 폴더.
  - 절차: 트리 화면(`TreeTimelineActivity`)에서 폴더 노드를 길게 눌러 동기화를 시작하고 끝날 때의 요약 다이얼로그를 봅니다. 토큰이 없는 상태, 파일 노드 롱클릭, `foss`·`gmsProd` 빌드에서의 롱클릭도 확인합니다. 다이얼로그를 OK와 바깥 터치로 닫아 봅니다.
  - 기대: `lab` 빌드의 폴더 노드에서만 롱클릭 동기화가 동작하고, 로딩 중에는 중복 실행되지 않습니다. 결과 다이얼로그에 새 일기(`Created`), 갱신(`Updated`), 변경 없음(`Unchanged`), 제목 중복 건너뜀(`Skipped`), 실패(`Failed`), 오류(`Errors`)가 집계되어 표시됩니다. 토큰이 없으면 오류로 안내하고 로딩 표시가 남지 않습니다. 파일 노드와 다른 플레이버에서는 롱클릭 동작이 없습니다. (PR #564)

- **TC-FLAVOR-06 · `lab` 샘플 일기 카탈로그와 샘플 사진 규칙** — `AUTO`
  - 사전 조건: JVM 단위 테스트.
  - 절차: `SampleDiaryCatalogTest`와 `SamplePhotoPickerTest`를 실행합니다.
  - 기대: `app/src/lab/assets`의 로케일별 샘플 카탈로그가 문서화된 개수대로 파싱되고, 샘플 사진 선택은 지원 확장자만 통과시킵니다.
  - 관련 테스트: `SampleDiaryCatalogTest` (23개), `SamplePhotoPickerTest` (12개).

## 4. 2단계 자동화 우선순위 로드맵

지금의 `androidTest`는 9개 클래스 46개 테스트(테스트용 헬퍼 `PrefGuard`를 포함해 10개 파일)로 앱 실행 스모크·글꼴 이름·ZIP 경로 안전성·저장소 권한 제거에 더해, 우선순위 1 네 항목(일기 CRUD와 이탈 확인 팝업, Room·Gson 백업/복원 왕복, 문자열 저장 enum 복원, 마크다운 이미지 로더 무크래시)을 PR #569(`test/device-core-smoke-android-test`, `8e1473b14`)에서 계측 테스트로 덮습니다. 글자 크기 sp 마이그레이션 테스트(`FontSizePreferenceMigrationTest`, 10개)는 PR #588에서 더해졌습니다. 이 절에는 구현한 테스트와 남은 수동 범위를, 4.2절에는 다음 확장 후보를 적습니다.

### 4.1 구현한 우선순위 1 `androidTest`(PR #569)

- **일기 CRUD와 이탈 확인 팝업** — 대상: TC-SMOKE-03, TC-SMOKE-04, TC-EDIT-01, TC-EDIT-02, TC-EDIT-03, TC-EDIT-04, TC-DRAFT-02, TC-DRAFT-03. `DiaryCrudTest` (6개 `@Test`)
  - `DiaryWritingActivity`에서 뒤로 가기로 여는 팝업의 문구(`back_pressed_confirm`)와 `저장`/`취소`/`저장 안 함` 3라벨, 한 줄 LTR일 때 왼쪽→오른쪽 버튼 순서를 확인하고, `취소` 뒤 편집 유지, `저장` 뒤 일기 저장과 초안 삭제, `저장 안 함` 뒤 종료와 `onPause` 초안 생성, 빈 본문 `저장` 차단, 재진입 복구 팝업(`load_auto_save_diary_title`)과 `취소` 초안 삭제, `DiaryEditingActivity` 편집 저장을 확인합니다.
  - 남은 수동 범위: 툴바 `X` 경로(`confirmFinish()`를 공유하지만 계측은 뒤로 가기 콜백으로만 팝업을 엶), 앱 밖(위젯)에서 들어온 편집 화면, 사진 제거·심벌·날짜·시간 편집, 읽기 화면·메인 목록 표시·다시 열기·삭제·위젯 갱신.
  - 데이터 안전: 기기에 설치된 앱의 사용자 데이터 위에서 돕니다. 모든 행은 고유 제목 `ANDROIDTEST-DIARY-<uuid>`로 만들고 `@After`에서 제목 조회로 일기·초안을 지우며(닫히는 편집기가 `applicationScope`로 늦게 쓰는 초안까지 300ms 기다린 뒤 두 번 정리), 바꾼 설정(`setting_location_info`, `previous_activity`, `aaf_lock_prefs`의 `aaf_pin_lock_pause_millis`)은 `PrefGuard`로 원래 값으로 되돌립니다. 사용자가 새 일기 초안(`originDiaryId = -1`)을 아직 갖고 있으면 새 일기 쓰기 화면을 여는 5개 테스트는 `assumeTrue`로 건너뜁니다. 프로세스가 도중에 죽으면 제목에 `ANDROIDTEST-DIARY-`가 붙은 일기·초안이 남을 수 있습니다.

- **Room·Gson 백업/복원 왕복** — 대상: TC-SMOKE-06, TC-SMOKE-07, TC-BAK-01, TC-BAK-03, TC-BAK-05, TC-BAK-08. `BackupRestoreRoundTripTest` (5개 `@Test`)
  - `generateRoomDataMap()`이 내보내는 9개 섹션(`PREFERENCE`·`META`·`ACTION_LOG`·`ALARM`·`D_DAY`·`DIARY`·`TAGS`·`DIARY_TAG_CROSS_REF`·`CUSTOM_SYMBOL`)과 읽기 전후 일기 동일성, 기기 export를 `importRoomData()`와 같은 JSON 단계(맵 TypeToken → 섹션별 `gson.toJson` → 모델 TypeToken)로 되읽어 7개 목록과 `CustomSymbolBackup.plan`의 `Replace` 판정, 고정 JSON 픽스처의 9개 모델(`Diary`·`PhotoUri`·`Location`·`Tag`·`DiaryTagLink`·`Alarm`·`DDay`·`ActionLog`·`CustomSymbol`) 필드 이름, 9개 모델의 export→import JSON 왕복, `toEntity()`/`toDomain()` Room 매퍼와 `ActionLogKey` 6개 값의 `key.name` 저장을 확인합니다.
  - 데이터 안전: `importRoomData()`는 기기를 데이터베이스째 바꾸고 알람 예약도 취소·재등록하므로 호출하지 않습니다. `generateRoomDataMap()`만 읽고 import의 JSON 단계를 재현합니다. 평문·AES-256 ZIP 왕복, 실제 복원 교체, APK의 R8 `mapping.txt` 확인은 수동으로 남습니다(TC-BAK-03, TC-SMOKE-13).

- **문자열 저장 enum 설정과 화면 상태 복원** — 대상: TC-SMOKE-08, TC-STAT-04, TC-MAIN-08. `SettingEnumRestoreTest` (6개 `@Test`)
  - `ActionLogKey`(6)·`DateTimeFormat`(6)·`TimeFormatMode`(3)·`DiaryMode`(`READ`·`DELETE`)·`WeightChartMode`(`ENTRY`·`MONTHLY`)의 저장 이름 고정과 이름 왕복, 알 수 없는 값의 기본값(`UNDEFINED`·`SYSTEM_DEFAULT`) 처리, `setting_datetime_format`·`setting_time_format` 저장→복원, `DiaryMode`의 `Bundle` 직렬화 왕복, `WeightChartMode`의 저장 상태 문자열 조회, `preferenceToJsonString()`/`jsonStringToPreference`의 설정 JSON 왕복을 확인합니다.
  - 데이터 안전: 바꾼 SharedPreferences 두 키(`setting_datetime_format`, `setting_time_format`)는 `PrefGuard`로 원래 값으로 되돌립니다. `ActivityScenario.recreate()`로 화면 회전을 흉내 내 `DiaryMode.DELETE`와 가중치 차트 모드 화면 복원을 확인하는 일은 메인·대시보드 화면 전체를 다시 띄워야 해서 수동으로 남습니다. R8 릴리스에서 이름이 사라지는지 보는 일도 여전히 수동(TC-SMOKE-13)입니다.

- **마크다운 이미지 로더 무크래시** — 대상: TC-SMOKE-05, TC-EDIT-06. `MarkdownImageLoaderTest` (4개 `@Test`)
  - 공개 진입점 `applyMarkDownPolicy`(Markwon + Glide 이미지 플러그인)로 마크다운 OFF의 평문 출력, 굵게·링크·로컬 1×1 PNG 이미지 렌더, 닫힌 루프백 포트(`https://127.0.0.1:1`)·미지원 스킴(`ftp://`)의 실패 요청 무예외, 로컬 TCP 서버(`ServerSocket`)가 TLS 핸드셰이크를 붙잡은 채 이미지 요청이 진행 중일 때 `PostcardActivity`를 닫아도 메인 스레드 예외가 없는지(이슈 #532·PR #563)를 확인합니다.
  - 남은 수동 범위: 앱은 평문 HTTP가 차단되어 있어(매니페스트에 `usesCleartextTraffic` 없음) 로컬 404 서버 대신 닫힌 포트·미지원 스킴으로 실패 경로를 확인하므로, 실제 HTTPS 404·큰 PNG 다운샘플·Glide 캐시 재사용·목록 카드의 원격 이미지는 수동입니다. 테스트는 루프백·로컬 파일만 쓰고 외부 네트워크가 필요 없으며, 바꿔 둔 `setting_enable_markdown`은 `PrefGuard`로 되돌립니다.

### 4.2 이어서 확장할 후보(우선순위 2)

- **복원 뒤 저장소 정합성 테스트** — 복원이 기존 데이터를 교체하는지, 스케줄·언어·잠금 제외 규칙이 지켜지는지 TC-BAK-08 항목을 계측으로 확장합니다.
- **태그·심벌 계산과 필터 통합 테스트** — 이미 있는 `TagRulesTest`·`TagWithCountMapperTest`·`SymbolStatisticsTest` 같은 JVM 단위 테스트 위에, Room DAO 수준에서 OR 태그 필터(TC-MAIN-04)와 다중 태그 저장을 확인하는 계측 테스트를 더합니다.
- **`ZipHelper` 압축 쪽 경계 테스트** — `ZipHelperDecompressTest`의 압축 해제 검증을 넘어, 중앙 디렉터리 판별(`ZipCentralDirectoryTest`)과 암호화 ZIP 비밀번호 검증의 기기 내 동작을 함께 확인합니다.
- **`StoragePermissionRemovalTest`의 빌드 변형 확장** — 현재 `fossDebug` 단일 변형 검증을 `gmsDevDebug`에서도 돌려 GMS 빌드의 매니페스트 병합 결과를 확인합니다.

### 4.3 수동 유지 목록(자동화하지 않음)

- 외부 OAuth가 필요한 흐름 — Google 계정 연결·초기화, Google Drive 백업/복원, Google Calendar 동기화(TC-FLAVOR-02~04).
- 지문 등 생체 인증 — TC-LOCK-02. PIN 잠금의 기기 잠금 하드웨어 동작도 TC-LOCK-01로 남깁니다.
- 시스템 사진 선택기·시스템 파일 선택기(SAF)·카메라 — TC-EDIT-09, TC-BAK-02, TC-BAK-04.
- 홈 화면 위젯 실배치·갱신 — TC-WGT-01·02.
- 알림 창과 시스템 설정 — 알림 권한 요청·정확한 알람 권한 화면·시스템 설정 이동(TC-SMOKE-02, TC-SCH-02, TC-NOTI-01·02).
- Android 15+ edge-to-edge 시각 확인과 가로·컷아웃 기기 검증(TC-SMOKE-09~11).
- R8 릴리스 빌드와 `mapping.txt` 확인(TC-SMOKE-13), `gmsProd`·`lab` 비공개 리소스가 필요한 빌드 검증(TC-FLAVOR-01).
- `lab` 전용 GitHub 동기화(TC-FLAVOR-05)와 개발자 콘솔(TC-SET-08)처럼 토큰·로컬 실험 환경에 기대는 흐름.

### 4.4 운영 규칙

- 새 `androidTest`를 추가하면 이 문서의 해당 TC 구분과 "관련 테스트"를 실제 커버리지에 맞춥니다 — 항목의 기대 결과를 모두 자동으로 확인하면 `AUTO`, 일부만 덮으면 남은 수동 범위를 적고 `PARTIAL`로 두며, 클래스·메서드를 적습니다.
- 자동화가 실패하기 쉬운 시스템 UI(권한 창, 지문 창, 파일 선택기)는 의도적으로 `MANUAL`로 남기고, 자동 테스트는 `AUTO`·`PARTIAL` 범위 안에서 안정적으로 돌아가는 것만 담습니다.
- 릴리스·R8 규칙을 바꿀 때는 2절의 스모크 TC를 먼저 돌리고, 결과를 PR 본문에 TC ID로 남깁니다.

---

**[View this page in English →](test-cases.en.md)**
