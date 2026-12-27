# 안드로이드 버전 히스토리와 Easy Diary 호환성

**한국어** · [English](android-version-history.en.md)

이 문서는 두 가지를 정리한 정본(SSOT)입니다 — 공개된 안드로이드 플랫폼 버전(API 레벨) 히스토리와, Easy Diary가 각 안드로이드 버전에서 어떻게 동작하는지. 앱이 실제로 분기하는 API 레벨과 코드 위치는 `origin/develop` 소스에서 확인했습니다.

- **기준:** `origin/develop`의 [`5799ef29645f52ceac7338b1b4590644f3baeb88`](https://github.com/hanjoongcho/aaf-easydiary/commit/5799ef29645f52ceac7338b1b4590644f3baeb88) (2026-12-25, PR #551 `fix/deprecated-window-bar-color-apis` 머지).
- **확인 방법:** `app/build.gradle.kts`, `app/src/{main,gms,foss}/AndroidManifest.xml`, `app/src/**/*.kt`, `app/src/main/res`에서 `minSdk`·`targetSdk`·`Build.VERSION.SDK_INT`·`Build.VERSION_CODES`·`@RequiresApi`·리소스 한정자(`-v26`, `-v29`, `-v31`)·매니페스트 권한을 직접 스캔했고, SDK 레벨 변경 이력은 `app/build.gradle(.kts)`의 git 이력에서 확인했습니다. 공개 저장소에 없는 비공개 지표(사용자 수·분석 등)는 다루지 않습니다.
- **관련 문서:** [빌드 가이드](build-guide.ko.md), [자주 묻는 질문](faq/faq_ko.md), [아키텍처 개요](architecture.ko.md).

## 목차

- [1. Easy Diary SDK 요약](#1-easy-diary-sdk-요약)
  - [1.1 현재 SDK 값](#11-현재-sdk-값)
  - [1.2 SDK 레벨 변경 이력](#12-sdk-레벨-변경-이력)
  - [1.3 지원 하한이 올라간 이유와 의미](#13-지원-하한이-올라간-이유와-의미)
- [2. 안드로이드 버전 히스토리](#2-안드로이드-버전-히스토리)
- [3. API 레벨별 Easy Diary 대응](#3-api-레벨별-easy-diary-대응)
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
- [4. 빠른 참고](#4-빠른-참고)

## 1. Easy Diary SDK 요약

### 1.1 현재 SDK 값

- **`minSdk`:** **26** (Android 8.0 Oreo) — `app/build.gradle.kts` `defaultConfig`
- **`compileSdk`:** **37** (Android 17) — `app/build.gradle.kts` `appCompileSdk = 37`
- **`targetSdk`:** **37** (Android 17) — `app/build.gradle.kts` `defaultConfig` (`targetSdk = appCompileSdk`)
- **AGP / Kotlin / JDK:** 9.4.1 / 2.4.21 / 21 — `gradle/libs.versions.toml`, `app/build.gradle.kts`
- **지원 범위:** **Android 8.0(API 26) ~ Android 17(API 37)** — 위 값

- **설치:** API 26 미만 기기에는 설치되지 않습니다. Play 스토어·F-Droid·GitHub Releases APK 모두 같은 `minSdk`를 따릅니다. API 26~37 기기에서 실행할 수 있고, API 37 기기에서는 `targetSdk 37`의 동작 변경이 그대로 적용됩니다. API 37보다 더 새로운 안드로이드가 나오면 그 기기에서는 플랫폼이 `targetSdk 37` 호환 동작으로 앱을 실행합니다.
- **왜 8.0부터인가:** 사용하려는 API들의 최소 권장 버전이 API 26부터인 경우가 많아서입니다(개발자 확인). `minSdk`를 23에서 26으로 올린 커밋(`a7d4d45b4`, 2026-07-25, 당시 `versionName` 1.4.347)의 본문에는 사유가 따로 적혀 있지 않습니다. 이 값은 v1.4.351 릴리스부터 배포되었고, 코드에서 확인되는 결과는 [1.3](#13-지원-하한이-올라간-이유와-의미)에 정리했습니다.
- 빌드 요구사항의 나머지 값은 [빌드 가이드](build-guide.ko.md)에 있습니다.

### 1.2 SDK 레벨 변경 이력

`app/build.gradle(.kts)`의 git 이력에서 확인한 값입니다. 목록의 앱 버전은 해당 커밋의 `versionName`(또는 `publishVersion`)으로, 개발 중 이름이라 실제 릴리스 태그와 다를 수 있습니다(예: minSdk 26을 올린 `1.4.347` 커밋은 첫 릴리스 v1.4.351에 포함).

- **2017-03-21** — `70f9b2d87` · 0.10.0 · minSdk 15 · compileSdk 25 · targetSdk 25 — 저장소 분리 시점의 값
- **2017-12-18** — `417fd448c`, `325190405` · 1.3.12 · minSdk 16 · compileSdk 26 · targetSdk 25 — minSdk 16, compileSdk 26
- **2018-01-09** — `7e2d31196` · 1.4.6 · minSdk 16 · compileSdk 27 · targetSdk 25 — compileSdk 27
- **2018-01-13** — `7aae62eee` · 1.4.7 · minSdk 16 · compileSdk 27 · targetSdk 26 — targetSdk 26
- **2018-08-27** — `5c0bbca90` · 1.4.42-beta · minSdk 16 · compileSdk 27 · targetSdk 27 — `gradle.properties`의 `TARGET_SDK_VERSION = 27`
- **2018-09-01** — `f9a0cafb7` · 1.4.42-beta · minSdk 16 · compileSdk 28 · targetSdk 28 — `targetSdkVersion`을 `versions.compileSdk`로 통일
- **2019-07-21** — `82ee3e376` · 1.4.88 · minSdk 16 · compileSdk 29 · targetSdk 29 — compileSdk 29 (Android 10)
- **2019-10-03** — `2822c8b09` · 1.4.100-beta · minSdk 16 · compileSdk 28 · targetSdk 28 — Android 10 스코프 스토리지 대응으로 29 → 28 일시 하향
- **2019-12-25** — `6034e77f5` · 1.4.111 · minSdk 16 · compileSdk 29 · targetSdk 29 — 29 복귀, `requestLegacyExternalStorage="true"` 적용
- **2020-06-17** — `4195a9314` · 1.4.134 · minSdk 17 · compileSdk 29 · targetSdk 29 — minSdk 17
- **2020-07-11** — `05e1fc0aa` · 1.4.139 · minSdk 19 · compileSdk 29 · targetSdk 29 — minSdk 19
- **2020-11-12** — `a314965c4` · 1.4.154 · minSdk 19 · compileSdk 30 · targetSdk 30 — compileSdk 30
- **2021-12-28** — `f299a0eb6` · 1.4.172.19 · minSdk 19 · compileSdk 31 · targetSdk 31 — compileSdk 31
- **2022-09-23** — `3c7633d5f` · 1.4.281 · minSdk 19 · compileSdk 33 · targetSdk 33 — compileSdk 33 (32는 건너뜀)
- **2024-04-13** — `39e2028c4` · 1.4.307 · minSdk 21 · compileSdk 34 · targetSdk 34 — minSdk 21, compileSdk 34
- **2024-12-22** — `bb66ac737` · 1.4.318 · minSdk 21 · compileSdk 35 · targetSdk 35 — compileSdk 35
- **2025-09-21** — `5224d4f05` · 1.4.335 · minSdk 21 · compileSdk 36 · targetSdk 36 — compileSdk 36
- **2026-01-21** — `7406f86bc` · 1.4.341 · minSdk 23 · compileSdk 36 · targetSdk 36 — `build.gradle` → `build.gradle.kts`, minSdk 23
- **2026-07-25** — `a7d4d45b4` · 1.4.347 · minSdk **26** · compileSdk 36 · targetSdk 36 — 현재의 minSdk 26 (첫 릴리스 v1.4.351)
- **2026-10-03** — `1d51447ed` · 1.4.353 · minSdk 26 · compileSdk **37** · targetSdk **37** — 현재의 compileSdk·targetSdk 37 (첫 릴리스 v1.4.353)

### 1.3 지원 하한이 올라간 이유와 의미

현재 빌드는 **Android 8.0(API 26) 이상**만 설치됩니다. 지원 하한은 아래처럼 올라왔습니다.

- **2017-03-21** — `70f9b2d87` · 0.10.0 · minSdk 15 · 끊긴 버전: — (API 15+ 지원)
- **2017-12-18** — `417fd448c` · 1.3.12 · minSdk 16 · 끊긴 버전: Android 4.0.3 (API 15)
- **2020-06-17** — `4195a9314` · 1.4.134 · minSdk 17 · 끊긴 버전: Android 4.1 (API 16)
- **2020-07-11** — `05e1fc0aa` · 1.4.139 · minSdk 19 · 끊긴 버전: Android 4.2\~4.3 (API 17\~18)
- **2024-04-13** — `39e2028c4` · 1.4.307 · minSdk 21 · 끊긴 버전: Android 4.4\~4.4W (API 19\~20)
- **2026-01-21** — `7406f86bc` · 1.4.341 · minSdk 23 · 끊긴 버전: Android 5.0\~5.1 (API 21\~22)
- **2026-07-25** — `a7d4d45b4` · 1.4.347 · minSdk **26** · 끊긴 버전: Android 6.0\~7.1 (API 23\~25)

목록의 앱 버전은 커밋의 `versionName`입니다. minSdk 26은 첫 릴리스 **v1.4.351**(2026-09-30)부터 배포되었고 그 전 릴리스는 minSdk 23까지 지원했습니다.

`minSdk`를 26으로 올린 이유는 개발자 확인에 따르면 **사용하려는 API들의 최소 권장 버전이 API 26부터인 경우가 많았기 때문**입니다(커밋 `a7d4d45b4`의 본문에는 사유가 적혀 있지 않습니다). 코드에서 확인되는 `minSdk 26`의 의미는 다음과 같습니다. 아래는 소스에서 실제로 없어진 분기와 분기 없이 쓰이는 API로 정리한 것입니다.

- **분기 없이 쓰는 API 26 기능:** 알림 채널(`NotificationChannel`·`createNotificationChannel`), 적응형 런처 아이콘(`mipmap-anydpi-v26`), `java.time`(`LocalDate`·`YearMonth`·`ZoneId`), `java.nio.file`(=`ZipHelperWithVisitor`의 `@RequiresApi(Build.VERSION_CODES.O)`)에 대한 하위 버전 대체 경로가 없습니다.
- **남은 분기:** `Build.VERSION_CODES.O`는 `ZipHelperWithVisitor`의 `@RequiresApi` 1곳뿐입니다. API 26 미만을 위한 `LOLLIPOP`·`M`·`N` 분기 12개는 v1.4.359에 포함된 2026-12-09 커밋 `6f52aee60`(`chore: drop the Build.VERSION guards minSdk 26 makes dead`)에서 제거했습니다.
- **현재 소스의 `Build.VERSION_CODES` 개수:** `O` 1곳, `Q` 6곳, `R` 4곳, `S` 2곳, `TIRAMISU` 8곳, `UPSIDE_DOWN_CAKE` 3곳, `VANILLA_ICE_CREAM` 3곳입니다. `BAKLAVA`(API 36)나 API 37 상수는 쓰지 않습니다.

## 2. 안드로이드 버전 히스토리

Android 1.0부터 Android 17(API 37)까지의 공개 버전입니다. 출시일·API 레벨·코드네임은 아래 2차 자료에서 교차 확인했습니다.

- [Android version history (Wikipedia)](https://en.wikipedia.org/wiki/Android_version_history) — 버전·API 레벨·출시일·내부 코드네임 표
- [Android Developers Blog — Android 17 is here (2026-06)](https://android-developers.googleblog.com/2026/06/Android-17.html), [Android 16 is here (2025-06)](https://android-developers.googleblog.com/2025/06/android-16-is-here.html), [Android 15 is released to AOSP (2024-09)](https://android-developers.googleblog.com/2024/09/android-15-is-released-to-aosp.html)
- [AOSP — Codenames, tags, and build numbers](https://source.android.google.cn/docs/setup/reference/build-numbers) — Android 16 QPR2(API 36.1), Android 17 QPR2(API 37.2) 마이너 SDK 레벨

Android 10부터는 공개 마케팅 코드네임을 쓰지 않고 번호만 씁니다. 표의 코드네임은 내부적으로 쓰던 디저트 이름입니다.

| 버전 | 코드네임(내부) | API | 출시 | 주요 플랫폼 변화 | Easy Diary |
| --- | --- | --- | --- | --- | --- |
| Android 1.0 | — (없음) | 1 | 2008-09 | 첫 상용 버전(HTC Dream). Android Market, 카메라, 상태바 알림, 기본 Google 앱 | 미지원 |
| Android 1.1 | Petit Four (내부) | 2 | 2009-02 | 버그 수정, 지도 상세 정보, 통화 화면 개선 | 미지원 |
| Android 1.5 | Cupcake | 3 | 2009-04 | 화면 키보드, 위젯, 동영상 녹화·재생, 복사·붙여넣기 | 미지원 |
| Android 1.6 | Donut | 4 | 2009-09 | WVGA 해상도, CDMA/EVDO, 음성 합성(TTS) | 미지원 |
| Android 2.0 | Eclair | 5 | 2009-10 | 다중 계정 동기화, HTML5 브라우저, 라이브 월페이퍼 | 미지원 |
| Android 2.0.1 | Eclair | 6 | 2009-12 | 버그 수정 | 미지원 |
| Android 2.1 | Eclair | 7 | 2010-01 | 라이브 월페이퍼, 카메라·지도 기능 보강 | 미지원 |
| Android 2.2 | Froyo | 8 | 2010-05 | JIT 컴파일러, 테더링, Adobe Flash 지원 | 미지원 |
| Android 2.3 | Gingerbread | 9 | 2010-12 | NFC, SIP/VoIP, 자이로스코프·기압계 센서 | 미지원 |
| Android 2.3.3 | Gingerbread | 10 | 2011-02 | 마이너 API 추가와 버그 수정 | 미지원 |
| Android 3.0 | Honeycomb | 11 | 2011-02 | 태블릿 UI, Action Bar, Fragment API | 미지원 |
| Android 3.1 | Honeycomb | 12 | 2011-05 | USB 호스트, 게임패드·조이스틱 | 미지원 |
| Android 3.2 | Honeycomb | 13 | 2011-07 | 태블릿 앱 확대·호환 모드 | 미지원 |
| Android 4.0 | Ice Cream Sandwich | 14 | 2011-10 | 폰·태블릿 통합 UI, Roboto, 안면 인식 잠금 | 미지원 |
| Android 4.0.3 | Ice Cream Sandwich | 15 | 2011-12 | 마이너 API 추가와 버그 수정 | 미지원 |
| Android 4.1 | Jelly Bean | 16 | 2012-07 | Project Butter, Google Now, 펼침 알림 | 미지원 |
| Android 4.2 | Jelly Bean | 17 | 2012-11 | 멀티유저, 잠금 화면 위젯, 무선 디스플레이 | 미지원 |
| Android 4.3 | Jelly Bean | 18 | 2013-07 | 제한 프로필, Bluetooth LE, OpenGL ES 3.0 | 미지원 |
| Android 4.4 | KitKat | 19 | 2013-10 | ART 런타임, 몰입 모드, NFC HCE, 인쇄 | 미지원 |
| Android 4.4W | KitKat (웨어러블) | 20 | 2014-06 | Android Wear(웨어러블 전용) | 미지원 (웨어러블 전용) |
| Android 5.0 | Lollipop | 21 | 2014-11 | Material Design, ART 기본, 64비트 지원 | 미지원 |
| Android 5.1 | Lollipop | 22 | 2015-03 | 멀티 SIM, HD 보이스 | 미지원 |
| Android 6.0 | Marshmallow | 23 | 2015-09 | 런타임 권한, Doze, 지문 API | 미지원 |
| Android 7.0 | Nougat | 24 | 2016-08 | 멀티 윈도우, 직접 답장, Java 8 언어 지원, Vulkan | 미지원 |
| Android 7.1 | Nougat | 25 | 2016-10 | 앱 바로가기, Daydream, 원형 아이콘 | 미지원 |
| Android 8.0 | Oreo (Oatmeal Cookie) | 26 | 2017-08 | 알림 채널, 배경 실행 제한, 적응형 아이콘, PIP | **지원** (현재 minSdk) |
| Android 8.1 | Oreo (Oatmeal Cookie) | 27 | 2017-12 | 신경망 API, 공유 메모리 | **지원** |
| Android 9 | Pie (Pistachio Ice Cream) | 28 | 2018-08 | 제스처 내비게이션, Adaptive Battery, Wi-Fi RTT | **지원** |
| Android 10 | Quince Tart | 29 | 2019-09 | 시스템 다크 테마, 스코프 스토리지(선택), 제스처 내비게이션 | **지원** |
| Android 11 | Red Velvet Cake | 30 | 2020-09 | 채팅 버블, 일회성 권한, 스코프 스토리지 적용 | **지원** |
| Android 12 | Snow Cone | 31 | 2021-10 | 스플래시 스크린 API, 대략적 위치, 정확한 알람 권한 | **지원** |
| Android 12L | Snow Cone v2 | 32 | 2022-03 | 태블릿·폴더블·대화면 멀티윈도 개선 | **지원** |
| Android 13 | Tiramisu | 33 | 2022-08 | 알림 권한, 시스템 사진 선택기, 테마 아이콘, 세분화된 미디어 권한 | **지원** |
| Android 14 | Upside Down Cake | 34 | 2023-10 | 포그라운드 서비스 타입, 부분 사진 접근, 정확한 알람 기본 거부 | **지원** |
| Android 15 | Vanilla Ice Cream | 35 | 2024-09 (AOSP) / 2024-10 (Pixel) | Edge-to-Edge 강제, 16 KB 페이지 크기 지원, 상태바·내비바 색 API 폐기 | **지원** |
| Android 16 | Baklava | 36 | 2025-06 | Edge-to-Edge 옵트아웃 제거, 예측 뒤로가기 기본, 대화면 방향·크기 제한 무시 | **지원** |
| Android 16 QPR2 | Baklava | 36.1 | 2025-12 | 마이너 SDK 릴리스 | **지원** |
| Android 17 | Cinnamon Bun | 37 | 2026-06 | 대화면 방향·크기 제한 옵트아웃 제거, 연락처 선택기, 앱별 비밀번호 보호 | **지원 · 타깃** (targetSdk) |
| Android 17 QPR2 | Cinnamon Bun | 37.2 | 2026-11 | 마이너 SDK 릴리스 | **지원 · 타깃** (targetSdk) |

> **지원 열 읽기:** `미지원`은 현재 빌드(v1.4.351부터의 `minSdk 26`) 기준입니다. 과거 빌드는 그보다 낮은 버전을 지원했습니다 — 하한이 올라간 날짜는 [1.3](#13-지원-하한이-올라간-이유와-의미)의 목록에 있습니다. `지원 · 타깃`은 앱의 `targetSdk`(37)가 그 API 레벨이어서 Android 17의 동작 변경이 기본 적용된다는 뜻입니다.

## 3. API 레벨별 Easy Diary 대응

`origin/develop`(기준 커밋 `5799ef296`) 소스에서 확인한 API 레벨별 분기와 대응입니다. 각 항목의 코드 경로는 저장소 루트 기준입니다.

### 3.1 API 26\~28 (Android 8.0\~9)

현재의 최소 지원 세대입니다. `minSdk 26`이라 API 26 이하를 위한 버전 분기는 남아 있지 않습니다.

- **알림 채널** — `NotificationChannel`과 `createNotificationChannel`을 버전 검사 없이 호출: `app/src/main/java/me/blog/korn123/easydiary/extensions/Context.kt`의 `getAlarmNotification()`·`openOverDueNotification()`, `app/src/main/java/me/blog/korn123/easydiary/helper/ZipHelper.kt`, `app/src/main/java/me/blog/korn123/easydiary/presentation/dev/BaseDevActivity.kt` (비고: API 26에서 알림 채널이 생겨 minSdk 26이면 분기가 필요 없음)
- **적응형 런처 아이콘** — `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`(기본·round·dark·green·brown·debug). `<monochrome>`은 Android 13(API 33) 테마 아이콘용 (비고: API 26+ 적응형 아이콘)
- **`java.time`** — `app/src/main/java/me/blog/korn123/easydiary/presentation/calendar/CalendarViewModel.kt`, `presentation/streak/WritingStreakViewModel.kt`, `domain/model/WritingTimeStatistics.kt` 등에서 `LocalDate`·`YearMonth`·`ZoneId`를 desugaring 없이 사용 (비고: API 26+ 기본 제공)
- **`java.nio.file`** — `app/src/main/java/me/blog/korn123/easydiary/helper/ZipHelperWithVisitor.kt` — 클래스에 `@RequiresApi(Build.VERSION_CODES.O)` (비고: API 26+)
- **생체 인증 권한** — `USE_BIOMETRIC`(API 28+) 선언. `app/src/main/java/me/blog/korn123/easydiary/presentation/fingerprintlock/FingerprintLockActivity.kt`가 `androidx.biometric`의 `BiometricPrompt`·`BiometricManager.Authenticators.BIOMETRIC_STRONG`을 사용. 예전 `USE_FINGERPRINT`는 v1.4.351에 포함된 2026-04-26 커밋 `e9225fbca`에서 제거 (비고: dev 콘솔 데모인 `utils/BiometricUtils.kt`는 API 29+에서만 동작(`isBiometricManagerEnabled`))
- **API 26 미만 잔여 분기** — 없음. `Build.VERSION_CODES.O`는 `ZipHelperWithVisitor`의 `@RequiresApi` 1곳뿐이고, `LOLLIPOP`·`M`·`N` 분기 12개는 v1.4.359에 포함된 2026-12-09 커밋 `6f52aee60`에서 제거 (비고: 남은 `Build.VERSION_CODES`는 O 1, Q 6, R 4, S 2, TIRAMISU 8, UPSIDE_DOWN_CAKE 3, VANILLA_ICE_CREAM 3)

### 3.2 API 29 (Android 10)

- **편집 커서 색** — `app/src/main/java/me/blog/korn123/easydiary/extensions/EditText.kt` `applyTextCursorColor()`: API 29 미만은 반환하고 레이아웃의 `android:textCursorDrawable="@null"`에 맡김. API 29+는 `textCursorDrawable`을 직접 지정하거나 기존 `GradientDrawable`을 다시 칠함 (비고: API 29에서 `setTextCursorDrawable` 공개)
- **색 필터** — `extensions/Context.kt` `changeDrawableIconColor()`, `changeBitmapColor()`: API 29+는 `BlendModeColorFilter`, 미만은 `PorterDuff.Mode.SRC_IN`
- **위젯 카드** — `app/src/main/res/layout-v29/widget_diary_main.xml`과 `app/src/main/res/drawable-v29/bg_card_widget.xml`(둥근 카드). API 29 미만은 `app/src/main/java/me/blog/korn123/easydiary/widgets/DiaryMainWidget.kt` `performUpdate()`에서 `widgetRoot` 배경색을 직접 지정
- **생체 인증 데모** — `app/src/main/java/me/blog/korn123/easydiary/utils/BiometricUtils.kt` `isBiometricManagerEnabled()` = API 29+ (비고: dev 콘솔 데모)
- **스코프 스토리지 이력** — Android 10 스코프 스토리지 대응으로 2019-10-03 `2822c8b09`(v1.4.100-beta)에서 compileSdk·targetSdk를 29 → 28로 일시 하향, 2019-12-25 `6034e77f5`(v1.4.111)에서 29 복귀와 `requestLegacyExternalStorage="true"` 적용. 2020-04-06 `034894c8c`(v1.4.127-beta)에서 이 옵션 제거 (비고: 현재 매니페스트·코드에 `requestLegacyExternalStorage` 없음. 앱 전용 폴더 + SAF + 사진 선택기만 사용([FAQ](faq/faq_ko.md) 「저장소 권한은 왜 요구하지 않나요?」))

### 3.3 API 30 (Android 11)

- **IME 인셋** — Compose `Modifier.imePadding()`을 `Build.VERSION_CODES.R` 이상에서만 추가: `app/src/main/java/me/blog/korn123/easydiary/presentation/main/components/MainBottomSheet.kt`(`applyImePadding`), `presentation/components/BottomToolBarContainer.kt`, `presentation/main/components/CollapsedBottomSheetButton.kt` (비고: API 30 미만은 창이 키보드 위로 리사이즈(`android:windowSoftInputMode="adjustResize"`, 매니페스트 주석)되어 IME 인셋을 더하면 시트가 밀림)
- **파일 선택(SAF)** — 외부 백업 폴더는 `Intent.ACTION_OPEN_DOCUMENT_TREE`(`app/src/main/java/me/blog/korn123/easydiary/fragments/SettingsScheduleFragment.kt`, `utils/ExternalBackupFolder.kt`), 로컬 백업 파일 선택은 `ACTION_CREATE_DOCUMENT`/`ACTION_OPEN_DOCUMENT`(`fragments/SettingsLocalBackupFragment.kt`, `utils/EasyDiaryUtils.kt`) (비고: API 30부터 스코프 스토리지가 강제(대상 30+))
- **남은 R 분기** — 위 3곳의 IME 인셋 검사와 호출처가 없는 `isRedVelvetCakePlus()` 헬퍼(`extensions/Context.kt`)뿐

### 3.4 API 31 (Android 12)

- **스플래시 스크린** — API 31+ 네이티브 스플래시: `app/src/main/res/values-v31/styles.xml`의 `windowSplashScreenBackground`·`windowSplashScreenAnimatedIcon`(런처 프리셋별 `SplashScreenTheme.EasyDiary`·`.Dark`·`.Green`·`.Brown`, 이슈 #441). 가로 모드는 `app/src/main/res/values-land-v31/styles.xml`로 스플래시 없음. API 31 미만은 `androidx.core.splashscreen`: `app/src/main/res/values/styles.xml`의 `SplashScreenTheme.Base`(부모 `Theme.SplashScreen`) + `app/src/main/java/me/blog/korn123/easydiary/activities/DiaryMainActivity.kt` `onCreate()`의 `installSplashScreen()` (비고: `AppTheme.NoActionBar`는 v31에서 `android:windowSplashScreenAnimatedIcon`을 투명으로 덮음)
- **정확한 알람** — `SCHEDULE_EXACT_ALARM` 선언. `extensions/Context.kt` `canScheduleExactAlarms()`는 API 31 미만이면 `true`, API 31+는 `AlarmManager.canScheduleExactAlarms()`. 등록은 `scheduleNextAlarm()` → `setupAlarmClock()` → `AlarmManagerCompat.setAlarmClock()`. `fragments/SettingsScheduleFragment.kt` `openExactAlarmPermissionSettings()`가 API 31+에서 `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM`(패키지 URI 포함)을 열고, `app/src/main/java/me/blog/korn123/easydiary/receivers/ExactAlarmPermissionReceiver.kt`가 `android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`를 받아 켜진 알람을 다시 등록. 권한이 없으면 경고 다이얼로그·카드와 `Context.openExactAlarmPermissionRequiredNotification()` (비고: `USE_EXACT_ALARM`은 선언하지 않음. 회수·재등록 흐름은 `Context.rescheduleEnabledAlarmsNow()`)
- **대략적 위치** — `ACCESS_FINE_LOCATION`과 `ACCESS_COARSE_LOCATION`을 함께 선언·요청(`activities/BaseDiaryEditingActivity.kt`, `Context.hasGPSPermissions()`). 주소 조회는 `Context.getFromLocation()` (비고: API 31부터 사용자가 대략적 위치를 고를 수 있음)
- **백업 규칙** — 매니페스트 `android:dataExtractionRules="@xml/data_extraction_rules"` + `android:fullBackupContent="false"`. `app/src/main/res/xml/data_extraction_rules.xml`의 `cloud-backup`·`device-transfer`에서 `aaf_lock_prefs.xml` 제외(PIN·지문 잠금은 복원하지 않음) (비고: `dataExtractionRules`는 v1.4.351에 포함된 2026-04-26 커밋 `e9225fbca`에서 추가)
- **고표본률 센서** — `HIGH_SAMPLING_RATE_SENSORS` 선언 — `app/src/main/java/me/blog/korn123/easydiary/helper/ShakeDetector.kt`가 `SensorManager.SENSOR_DELAY_FASTEST`로 흔들기 감지 (비고: 2024-04-16 `8faeb322c`에서 추가)
- **PendingIntent·exported** — `pendingIntentFlag()`·`pendingIntentFlagMutable()`가 항상 `FLAG_IMMUTABLE`을 포함(`extensions/Context.kt`). 인텐트 필터가 있는 컴포넌트는 매니페스트에 `android:exported` 명시 (비고: 대상 31+ 요구사항)

### 3.5 API 32 (Android 12L)

별도 분기가 없습니다. 소스에 `SDK_INT == 32` 검사가 없고, API 31+ 경로를 그대로 탑니다.

### 3.6 API 33 (Android 13)

- **알림 권한** — `POST_NOTIFICATIONS` 선언. `Context.canPostNotifications()`는 API 33 미만이면 `true`, 이상이면 권한 확인. `activities/DiaryMainActivity.kt` `confirmPrePermissions()`가 API 33+ 첫 실행에서 한 번 요청(`PREF_POST_NOTIFICATIONS_REQUESTED`, `helper/Config.kt`·`helper/Constants.kt`); `extensions/Fragment.kt` `runWithNotificationPermission()`이 백업·복구 전에 확인; `Context.openOverDueNotification()`도 권한 확인; `Context.openAppNotificationSettings()`는 앱 알림 설정 화면을 엶 (비고: v1.4.361에 포함된 2026-12-18 커밋 `49330f74b`부터 스케줄 설정과 무관하게 첫 실행에 한 번 요청)
- **사진 선택기** — `activities/BaseDiaryEditingActivity.kt` `callImagePicker()`: API 33 미만은 `pickSingleMedia`(한 장, `PickVisualMedia`), API 33+는 `pickMultipleMedia`(`PickMultipleVisualMedia(10)`, 최대 10장). `presentation/symbol/CustomSymbolEditorActivity.kt`도 `PickVisualMedia` 사용 (비고: 예전 `READ_MEDIA_IMAGES`는 v1.4.288(`f921a9538`, 2023-02-03)~v1.4.351(`e9225fbca`, 2026-04-26 커밋)에만 선언했고 지금은 없음)
- **비동기 Geocoder** — `Context.getFromLocation()`: API 33+는 `Geocoder.getFromLocation` 리스너 오버로드(`@RequiresApi(TIRAMISU)` `getFromLocationAsync`), 미만은 `Geocoder.isPresent()` 확인 후 `Dispatchers.IO`에서 블로킹 호출 + 5초 타임아웃
- **Serializable 번들** — `activities/DiaryMainActivity.kt` `checkBundle()`: API 33+는 타입 있는 `getSerializable(key, DiaryMode::class.java)`, 미만은 deprecated 캐스트
- **TaskDescription** — `activities/BaseSimpleActivity.kt` `updateActionbarColor()`: API 33+는 `ActivityManager.TaskDescription.Builder`, 미만은 예전 생성자
- **테마 아이콘** — `app/src/main/res/mipmap-anydpi-v26/*.xml`의 `<monochrome>` (비고: Android 13 테마 아이콘)

### 3.7 API 34 (Android 14)

- **화면 전환 애니메이션** — `app/src/main/java/me/blog/korn123/easydiary/helper/TransitionHelper.kt` `startActivityWithAnimation()`은 API 34+에서 `ActivityOptions.makeCustomAnimation(...).toBundle()`을 `startActivity`에 넘기고, `finishWithAnimation()`은 `overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, ...)` 사용. 미만은 deprecated `overridePendingTransition`. `activities/BaseDiaryEditingActivity.kt` `openPhotoDetailView()`도 API 34+에서 `ActivityOptionsCompat.makeCustomAnimation`으로 사진 뷰어를 엶 (비고: v1.4.359에 포함된 2026-12-09 커밋 `443ff99c1`에서 교체)
- **포그라운드 서비스 타입** — 매니페스트에 `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` 선언. `android:foregroundServiceType="dataSync"`를 `services.NotificationService`와 WorkManager `SystemForegroundService`(`app/src/main/AndroidManifest.xml`), `BackupPhotoService`·`RecoverPhotoService`·`FullBackupService`·`CalendarSyncService`(`app/src/gms/AndroidManifest.xml`)에 지정. `workers/FullBackupWorker.kt`·`workers/FullRecoveryWorker.kt`는 `ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC`로 실행 (비고: `FOREGROUND_SERVICE_DATA_SYNC`는 v1.4.309(`54d7a6d9f`, 2024-06-10)에서 추가)
- **정확한 알람 기본 거부** — Android 14부터 대상 33+ 앱은 새 설치 시 `SCHEDULE_EXACT_ALARM`이 기본 거부. `Context.canScheduleExactAlarms()`, `SettingsScheduleFragment`, `ExactAlarmPermissionReceiver`, `openExactAlarmPermissionRequiredNotification()`이 이 상태를 다룸 (비고: v1.4.306(`87c4168f8`, 2024-02-25)에서 대응 시작, v1.4.358에 포함된 2026-12-01 커밋 `2c8d6e70b`에서 누락·회수 처리 보강)
- **예측 뒤로가기** — `onBackPressed()` 오버라이드는 소스에 없고, 11개 파일이 `onBackPressedDispatcher.addCallback`을 사용(`presentation/base/EasyDiaryComposeBaseActivity.kt`, `presentation/fingerprintlock/FingerprintLockActivity.kt`, `presentation/pinlock/PinLockActivity.kt` 등). 매니페스트에 `android:enableOnBackInvokedCallback="false"` 옵트아웃은 없음 (비고: API 34는 옵트인, API 36 대상부터 기본 활성)
- **부분 사진 접근** — `READ_MEDIA_VISUAL_USER_SELECTED`를 쓰지 않음(사진 선택기 사용)

### 3.8 API 35 (Android 15)

- **Edge-to-Edge 강제** — `targetSdk`가 35 이상(현재 37)이라 Android 15+에서 시스템이 모든 화면을 edge-to-edge로 그리고 `window.statusBarColor`·`window.navigationBarColor`를 무시 (비고: 상태바·내비바 색 API는 API 35에서 폐기)
- **바 색 API 가드 (PR #551)** — `app/src/main/java/me/blog/korn123/easydiary/extensions/Activity.kt` `updateNavigationBarAppearance()`·`updateStatusBarColor()`가 `isBelowVanillaIceCream()`(API < 35)일 때만 `window.navigationBarColor`·`window.statusBarColor`를 설정. API 35+의 `updateStatusBarColor()`는 `R.id.dummyStatusBar` 뷰 배경을 칠하고, 아이콘 밝기는 `WindowCompat.getInsetsController(...).isAppearanceLightStatusBars`·`isAppearanceLightNavigationBars`로 조정(`applyFullScreenStatusBarTheme()`, `updateStatusBarAppearance()`, `updateNavigationBarAppearance()`). `presentation/base/EasyDiaryComposeBaseActivity.kt` `onCreate()`도 `window.statusBarColor`를 API < 35로 가드 (비고: PR #551(`fix/deprecated-window-bar-color-apis`, 커밋 `cf8d10017`)이 `develop`에 머지됨)
- **인셋 도우미** — `extensions/Activity.kt`의 `applyHorizontalInsets()`(가로 모드), `applyBottomNavigationInsets(view)`(버전 검사 없이 내비바 인셋 합산, `R.id.base_bottom_margin` 태그로 중복 누적 방지), `applyBottomImeInsets(view)`(세로 모드), `hideSystemBarsVanillaIceCreamPlusIsLandScape()`, `hideSystemBars()` (비고: API 35+ 분기는 모두 `isVanillaIceCreamPlus()`)
- **화면별 API 35 분기** — `isVanillaIceCreamPlus()` 호출 17곳: `activities/DiaryMainActivity.kt`(툴바 상단 인셋, 가로 목록 너비), `activities/DashboardActivity.kt`, `activities/CustomizationActivity.kt`, `presentation/settings/QuickSettingsActivity.kt`, `presentation/settings/components/SettingsBottomSpacer.kt`, `presentation/calendar/CalendarContent.kt`(`navigationBottomPadding()`), `presentation/tree/components/TreeComponent.kt`, `presentation/dev/Demo1Activity.kt` 등 (비고: API 35 미만은 창이 edge-to-edge가 아닌 것을 전제로 하는 분기)
- **항상 켜는 edge-to-edge** — `enableEdgeToEdge()`를 버전 조건 없이 호출하는 화면: `presentation/main/DiaryMainActivity.kt`(`AppTheme` 안), `presentation/calendar/CalendarActivity.kt`, `presentation/dev/Demo1Activity.kt`, `presentation/dev/DevActivity.kt`(foss·gms) (비고: 매니페스트 주석: `adjustResize`는 API 29 바텀시트 키보드 수정이며 API 35+에서는 edge-to-edge가 무시하고 IME 인셋이 처리(PR #481))
- **PR #552 (미머지)** — `feat/edge-to-edge-window-insets`(PR #552, `feat: adopt edge-to-edge on Android 15+ and handle window insets across activities (#547)`)는 기준 시점에 **열린 PR**이며, `d048e876c`를 시작으로 한 7개 커밋이 `origin/develop`에 없습니다. 이 문서는 `develop` 상태만 설명합니다 (비고: 머지되면 이 절을 갱신해야 함)
- **16 KB 페이지 크기** — 앱에 `jniLibs`·네이티브 `.so`가 없음(`app/src`에 없음). AGP 9.4.1이 비압축 네이티브 라이브러리를 16 KB 정렬(AGP 8.5.1+ 기본), 릴리스 빌드는 `app/build.gradle.kts`에서 `ndk { debugSymbolLevel = "SYMBOL_TABLE" }` 사용 (비고: Google Play는 Android 15+ 대상·네이티브 코드 사용 앱에 2025-11-01부터 16 KB 지원을 요구)
- **dataSync 시간 제한** — `dataSync` 타입 포그라운드 서비스는 대상 35+에서 Android 15의 6시간 제한 적용(`BackupPhotoService`, `RecoverPhotoService`, `FullBackupService`, `CalendarSyncService`, WorkManager 작업) (비고: 플랫폼 규칙)

### 3.9 API 36 (Android 16)

- **API 36 분기** — 소스에 `Build.VERSION_CODES.BAKLAVA`나 `SDK_INT` 36 검사가 없음. 쓰는 가장 높은 상수는 `VANILLA_ICE_CREAM`(API 35) (비고: Android 16에서도 API 35 분기와 Compose·AndroidX 기본 처리로 동작)
- **Edge-to-Edge 옵트아웃 제거** — 매니페스트·테마에 `windowOptOutEdgeToEdgeEnforcement`가 없음 (비고: 대상 36+에서 옵트아웃 자체가 비활성)
- **예측 뒤로가기 기본** — `onBackPressed()` 오버라이드 없음, 11개 파일이 `onBackPressedDispatcher.addCallback` 사용, 매니페스트 옵트아웃 없음 (비고: 대상 36+에서 `onBackPressed()`는 호출되지 않고 예측 뒤로가기 애니메이션이 기본 활성)
- **대화면 방향·크기 제한 무시** — 매니페스트에 `screenOrientation`·`resizeableActivity` 선언이 없음 (비고: 대상 36+에서 `smallestWidth >= 600dp` 기기의 방향·크기 제한 무시)
- **16 KB 페이지 크기** — [3.8](#38-api-35-android-15) 참고 (비고: Play 요구사항(2025-11-01))
- **Android 16 QPR2** — 마이너 SDK 릴리스 API 36.1(2025-12-02) (비고: 별도 분기 없음)

### 3.10 API 37 (Android 17)

- **현재 targetSdk** — `app/build.gradle.kts`의 `appCompileSdk = 37`(2026-10-03 커밋 `1d51447ed`, 첫 릴리스 v1.4.353). `compileSdk`와 `targetSdk` 모두 37 (비고: API 37 = Android 17)
- **API 37 분기** — 소스에 API 37 상수나 `SDK_INT` 37 검사가 없음 (비고: Android 17의 동작 변경은 플랫폼·AndroidX 기본 동작으로 처리)
- **대화면 방향·크기 제한 옵트아웃 제거** — 매니페스트에 `screenOrientation`·`resizeableActivity` 선언이 없음 (비고: 대상 37에서 대화면(smallestWidth >= 600dp)의 방향·크기 제한 옵트아웃이 제거)
- **Android 17 QPR2** — 마이너 SDK 릴리스 API 37.2(2026-11-10) (비고: 별도 분기 없음)

> **정리:** `extensions/Context.kt`의 `isQPlus()`·`isRedVelvetCakePlus()` 헬퍼는 정의만 있고 호출처가 없습니다.

## 4. 빠른 참고

- **알림 채널, 적응형 아이콘, `java.time`** (도입 API 26) — 분기 없음(minSdk 26), `mipmap-anydpi-v26`
- **스코프 스토리지** (도입 API 29~30) — 앱 전용 폴더 + SAF + 사진 선택기, 저장소 권한 없음(v1.4.358에 포함된 2026-12-02 커밋 `9953d84bf`부터)
- **IME 인셋** (도입 API 30) — `MainBottomSheet`, `BottomToolBarContainer`, `CollapsedBottomSheetButton`
- **스플래시·정확한 알람·대략적 위치·백업 규칙·고표본률 센서** (도입 API 31) — `values-v31/styles.xml`, `Context.canScheduleExactAlarms()`, `ACCESS_FINE_LOCATION`+`ACCESS_COARSE_LOCATION`, `data_extraction_rules.xml`, `HIGH_SAMPLING_RATE_SENSORS`
- **알림 권한·사진 선택기·비동기 Geocoder** (도입 API 33) — `DiaryMainActivity.confirmPrePermissions()`, `BaseDiaryEditingActivity.callImagePicker()`, `Context.getFromLocation()`
- **전환 애니메이션·포그라운드 서비스 타입·정확한 알람 기본 거부** (도입 API 34) — `TransitionHelper`, 매니페스트 `foregroundServiceType="dataSync"`, `ExactAlarmPermissionReceiver`
- **Edge-to-Edge·바 색 API 폐기·16 KB 페이지** (도입 API 35) — `Activity.kt`(PR #551), `isVanillaIceCreamPlus()` 분기 17곳 — PR #552는 미머지
- **예측 뒤로가기 기본·edge-to-edge 옵트아웃 제거·대화면 제한 무시** (도입 API 36) — `OnBackPressedDispatcher` 사용, 매니페스트 옵트아웃 없음
- **현재 compileSdk·targetSdk** (도입 API 37) — `appCompileSdk = 37`
