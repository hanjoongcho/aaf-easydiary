# 빌드 가이드

[English](build-guide.en.md) · **한국어**

빌드에 관한 저장소 정본 문서로, 새로 클론한 소스에서 설치 가능한 APK까지 가는 과정을 정리했습니다. FOSS 빌드와 구글 기능을 개발·확인할 때 쓰는 `gmsDev` 빌드는 Android Studio만 있으면 됩니다 — `foss`와 `gmsDev`는 라이선스 문제 없는 2D 플랫 벡터 날씨 심벌 15종을 `app/src/weatherCommon/res`에서 함께 씁니다. Google Play에 배포되는 `gmsProd`와 로컬 실험용 `lab`만 저장소에 없는 Flaticon 날씨 아이콘과 심벌 그림까지 모두 넣어야 합니다.

기여 규칙과 풀 리퀘스트 대상, 버전 상향 규칙은 [CONTRIBUTING.md](../CONTRIBUTING.md)에, AI 에이전트가 따르는 코딩 규칙은 [GEMINI.md](../GEMINI.md)에 있습니다.

## 준비물

| | |
| --- | --- |
| Android Studio | 최신 안정판과 **API 37** 안드로이드 SDK |
| JDK | **21** (`sourceCompatibility`/`targetCompatibility`, `jvmTarget` 모두 21) |
| Gradle | 저장소의 래퍼(Gradle 9.6.0) |
| Android Gradle Plugin | 9.4.1 (`gradle/libs.versions.toml`에 선언) |
| Kotlin / KSP / Hilt | Kotlin 2.4.21, KSP 2.3.6, Hilt 2.60.1 |
| `minSdk` / `targetSdk` | 26(안드로이드 8.0) / 37 |

프로젝트 루트(`aaf-easydiary/`)를 Android Studio에서 열고 동기화를 기다리면 됩니다. `compileSdk`와 `targetSdk`는 모두 `app/build.gradle.kts`의 `appCompileSdk = 37`에서 옵니다.

## 빌드 변형

`app/build.gradle.kts`에 네 가지 프로덕트 플레이버가 있고, 플레이버 차원은 `mode`입니다.

| 플레이버 | 구글 라이브러리 | 용도 |
| --- | --- | --- |
| `gmsProd` | 포함 | Google Play와 GitHub Releases에 배포되는 빌드. 심벌 9갈래 전부 |
| `gmsDev` | 포함 | 구글 기능을 붙여 개발·확인할 때 쓰는 빌드. 날씨 15·할일 4, 모두 19개 심벌 |
| `foss` | 미포함 | F-Droid가 빌드하는 대상. 구글드라이브·캘린더 연동 없음, 날씨 15·할일 4, 모두 19개 심벌 |
| `lab` | 포함 | 실험용. `gmsProd`의 코드와 리소스를 그대로 쓰고 배포하지 않음 |

각 플레이버에 `debug`·`release` 빌드 타입이 있어 변형 이름은 `gmsProdRelease`, `fossRelease`처럼 됩니다. 릴리스 빌드는 R8(`isMinifyEnabled`)과 리소스 축소를 켜고, 결과 파일 이름은 `app-<variant>-<versionName>.apk`입니다. 버전은 `app/build.gradle.kts`의 `defaultConfig`에 있는 `versionCode`와 `versionName`에 있습니다. 두 값은 F-Droid의 `checkupdates` 봇이 읽어 가기 때문에 리터럴로 두고, 기능 풀 리퀘스트가 아니라 릴리스 때 올립니다 — [CONTRIBUTING.md](../CONTRIBUTING.md)를 보세요. F-Droid가 보여주는 버전별 "새 소식"도 같은 릴리스에서 `fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt`(파일마다 500자 이내)로 함께 씁니다. 형식과 로케일 목록은 [CONTRIBUTING.md](../CONTRIBUTING.md)의 F-Droid "What's New" changelogs 절에 있습니다.

### 심벌과 아이콘 범위

심벌 그림의 범위는 플레이버마다 다릅니다. 심벌 번호를 드로어블로 바꾸는 `FlavorUtils.sequenceToSymbolResourceId()`와, 심벌 선택기의 나머지 갈래를 만드는 `res/values/arrays_symbol.xml`이 플레이버별 소스 세트에 따로 있기 때문입니다. 날씨·할 일 심벌의 라벨은 모든 플레이버가 `app/src/main/res/values*/strings.xml`의 `symbol_*` 문자열에서 `CommonSymbolItems`를 거쳐 함께 읽고, `gmsProd`·`lab`의 감정·일상·음식·여가·풍경 심벌 라벨은 `app/src/gmsProd/res/values*/strings.xml`의 `symbol_emotion_*`·`symbol_daily_*`·`symbol_food_*`·`symbol_leisure_*`·`symbol_landscape_*` 문자열에서 `GmsProdSymbolItems`를 거쳐 읽습니다. `gmsProd`·`lab`의 `arrays_symbol.xml`에는 `symbol`·`flag` 두 갈래만 남습니다. `foss`와 `gmsDev`에는 `arrays_symbol.xml`이 없습니다. `foss`와 `gmsDev`는 날씨 벡터 15종을 `app/src/weatherCommon/res` 소스셋에서 함께 쓰고, `gmsProd`·`lab`은 기존 Flaticon 날씨 아이콘을 그대로 씁니다.

| | `gmsProd`·`lab` | `gmsDev` | `foss` |
| --- | --- | --- | --- |
| 심벌 갈래 | 9갈래 전부 | 날씨·할일 | 날씨·할일 |
| 심벌 그림 | 297개 | 19개 | 19개 |
| 저장소에 들어 있는 그림 | 5개(할일 4, `logo_google_calendar`) | 19개(날씨 15, 할일 4) | 19개(날씨 15, 할일 4) |
| 직접 넣어야 하는 그림 | 292개 | 없음 | 없음 |

`gmsProd`의 297개는 날씨 15(온도 3, 미세먼지 2 포함), 감정 53, 일상 43, 음식 32, 여가 37, 풍경 15, 기호 24, 국기 74, 할일 4입니다. 이 가운데 292개가 `app/src/gmsProd/res/drawable/`에 있어야 하는데, 그 폴더는 `.gitignore`의 `app/src/gmsProd/res/drawable/ic_*` 줄로 제외되어 저장소에 없습니다. 그래서 새로 클론한 소스만으로는 `gmsProd`와 `lab`을 컴파일할 수 없습니다.

`gmsDev`는 같은 목록 가운데 날씨 15개와 할일 4개, 모두 19개를 씁니다. 날씨 15개는 `app/src/weatherCommon/res/drawable/`의 라이선스 제약 없는 2D 플랫 벡터 XML이고 할일 4개는 `app/src/main/res/drawable-*dpi/`의 그림이라 저장소에 모두 들어 있으므로 직접 넣을 것은 없습니다. `app/src/gmsDev/res/values/keys.xml`도 저장소에 있어 새 클론에서 바로 빌드됩니다. 심벌 선택기에는 날씨와 할일 갈래만 나오고, 그 뒤의 구글 코드는 `gmsProd`와 같습니다. 예전에 `gmsDev`용으로 `app/src/gmsDev/res/drawable/`에 넣어 둔 아이콘 파일이 남아 있으면 지우세요 — `weatherCommon`의 같은 이름 벡터와 겹쳐 중복 리소스 오류가 납니다.

`foss`는 날씨 15개와 할일 4개를 씁니다. 날씨 15개는 `gmsDev`와 같은 `app/src/weatherCommon/res/drawable/`의 2D 플랫 벡터 XML이고(예전 `app/src/foss/res/drawable-*dpi`에 있던 날씨 PNG 15개는 없앴습니다), 할일 4개는 `app/src/main`에 있어 준비할 것이 없습니다.

## 서명

두 빌드 타입 모두 프로젝트 루트의 `local.properties`에서 두 값을 읽는 서명 설정 하나를 씁니다(git에서 제외되는 파일이라 직접 만들어야 합니다).

```properties
storeFile=/absolute/path/to/your-signing-key.jks
storePassword=your-keystore-password
```

키 별칭은 `android`로 고정되어 있고 키 비밀번호도 같은 `storePassword` 값을 씁니다. Android Studio 마법사로 만든 기본 키스토어라면 그대로 맞습니다. 키가 없다면 [안드로이드 문서](https://developer.android.com/studio/publish/app-signing#generate-key)를 따라 만드세요.

`local.properties`가 없으면 `dummy.jks`라는 키스토어 파일을 가리키는데 그 파일은 저장소에 없으므로, 자기 키로 서명하세요. 배포본과 다른 키로 서명한 릴리스 APK는 배포본 위에 설치되지 않습니다. 키스토어 없이 빌드하는 곳은 [FOSS Release CI](#지속적-통합) 하나로, `-PciBuild=true`를 넘겨 디버그 키로 서명합니다.

## FOSS 빌드

추가 준비 없이 바로 됩니다.

```bash
./gradlew assembleFossRelease
```

APK는 `app/build/outputs/apk/foss/release/`에 생깁니다. 윈도우에서는 `gradlew.bat`을 쓰세요.

이 빌드에서 예상할 것:

* 구글드라이브 백업과 구글 캘린더 스케줄이 없고, 복원한 백업에서 그런 스케줄이 들어오면 꺼지고 알림이 뜹니다.
* 이모지 심벌 배열이 `gmsProd` 리소스에 있어서, 심벌 선택기에는 날씨와 할일 갈래만 나옵니다(날씨 15개·할일 4개).
* 스케줄 알림 문구와 화면은 같고, 구글을 타는 경로만 빠집니다.

## GMS 빌드

GMS 플레이버는 `gmsDev`와 `gmsProd` 두 가지입니다. `gmsDev`는 저장소만으로 바로 빌드되고, `gmsProd`는 아래 준비가 필요하며, `lab`은 `gmsProd`의 코드와 리소스를 그대로 쓰므로 `gmsProd`와 같은 준비가 필요합니다.

### 1. OAuth 클라이언트 ID

`gmsProd`는 `app/src/gmsProd/res/values/keys.xml`이 필요하고, 이 파일은 git에서 제외됩니다.

```xml
<!-- app/src/gmsProd/res/values/keys.xml -->
<resources>
    <string name="oauth_request_id_token">YOUR_CLIENT_ID.apps.googleusercontent.com</string>
</resources>
```

[Google Cloud 콘솔](https://console.cloud.google.com/)에서 OAuth 2.0 클라이언트를 만들고 **Google Drive API**를 사용 설정한 뒤, 패키지 이름과 서명 인증서의 SHA-1을 안드로이드 클라이언트로 등록하세요.

`gmsDev`에는 같은 이름의 파일이 저장소에 이미 있습니다(`app/src/gmsDev/res/values/keys.xml`, 개발자가 쓰는 클라이언트 ID). 자기 인증서로 로그인까지 확인하려면 값을 자기 것으로 바꿔 쓰고, 바꾼 파일은 커밋하지 마세요.

### 2. `gmsProd`용 날씨 아이콘 10개

`gmsProd`와 `lab`은 Flaticon의 ["weather-set-2"](https://www.flaticon.com/packs/weather-set-2) 팩에서 온 벡터 아이콘 10개로 날씨를 그립니다. (`foss`와 `gmsDev`는 이 팩을 쓰지 않고 `weatherCommon`의 2D 플랫 벡터 15종을 씁니다.) 팩을 내려받고 Android Studio에서 **File → New → Vector Asset**으로 SVG를 하나씩 가져오면서 리소스 디렉터리를 `gmsProd`로 두고 다음 이름을 붙이세요.

| SVG | 리소스 |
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

이 드로어블은 git에서 제외됩니다(`app/src/gmsProd/res/drawable/ic_*`). `gmsDev`에는 이 파일들을 넣지 않습니다 — 같은 이름의 벡터가 저장소의 `app/src/weatherCommon/res`에 이미 들어 있습니다. 예전에 `gmsDev`용으로 `app/src/gmsDev/res/drawable/`에 넣어 둔 파일이 남아 있으면 지우세요. `weatherCommon`의 벡터와 겹쳐 중복 리소스 오류가 납니다.

### 3. `gmsProd`의 나머지 아이콘

`gmsProd`와 `lab`은 위 10개 말고도 다음이 더 필요합니다. 모두 `app/src/gmsProd/res/drawable/`에 넣습니다.

* 온도 3개(`ic_temperature`, `ic_temperature_1`, `ic_temperature_2`)와 미세먼지 2개(`ic_dust`, `ic_dust_storm`) — 다섯 항목 모두 `gmsProd`·`lab`의 날씨 배열에 있고, `foss`와 `gmsDev`는 같은 다섯 항목을 `weatherCommon`의 벡터로 그립니다.
* 이모지·기호·국기 277개 — `ic_001_happy`, `ic_243_canada`처럼 심벌 시퀀스 번호를 붙인 파일입니다. 원본은 `THIRDPARTY.md`에 적힌 Flaticon 팩(emoji-17, linear-color-emoticons, food-and-drink-9, landscapes-collection, daily-routine-objects-actions-3, international-flags)에서 왔습니다.
* 대시보드 백업 카드(`app/src/gmsProd/res/layout/page_dashboard_backup_drive.xml`·`page_dashboard_backup_local.xml`)가 쓰는 `ic_drive`와 `ic_server`. 이 두 아이콘을 그리는 것은 `gmsProd`와 `lab`뿐이고, `gmsDev`·`foss`는 같은 백업 정보를 아이콘 없이 표시합니다.

필요한 파일 이름은 모두 `app/src/gmsProd/java/me/blog/korn123/commons/utils/FlavorUtils.kt`의 `sequenceToSymbolResourceId()`에 있고, 어느 심벌이 어느 파일인지는 `GmsProdSymbolItems.kt`의 감정·일상·음식·여가·풍경 라벨 목록과 그 `gmsProd` `strings.xml`, 그리고 `app/src/gmsProd/res/values/arrays_symbol.xml`에 남은 `symbol`·`flag` 배열의 이름과 순서로 맞춥니다.

배포본과 똑같은 앱을 만들 것이 아니라면 여기까지 채우지 않고 `gmsDev`로 개발해도 됩니다. 구글 코드는 두 플레이버가 같습니다.

### 4. 빌드

```bash
./gradlew assembleGmsDevDebug
```

`gmsProd` 릴리스는 이렇게 만듭니다.

```bash
./gradlew assembleGmsProdRelease
```

APK는 `app/build/outputs/apk/gmsDev/debug/`와 `app/build/outputs/apk/gmsProd/release/`에 생깁니다. Android Studio에서는 **Build → Select Build Variant**에서 변형을 고르고 실행하면 됩니다.

## 테스트

단위 테스트는 `app/src/test`에 있습니다.

```bash
./gradlew test
```

기기 없이 확인할 가치가 있는 로직을 덮습니다. 태그 이름 규칙과 태그 비중 계산, 연속 기록 계산, 작성 시간·심벌·태그 통계, 종일 일기의 타임존 처리, 링크 인식, 임시저장 자동 저장, 일기 암복호화(AES-GCM과 이전 jasypt 암호문 호환 복호화), PDF 내보내기와 포스트카드 사진, ZIP 도우미(압축 파일 판별과 스케줄 백업 비밀번호의 Keystore 봉인), 그리고 어느 로케일에도 빠진 문자열이 없는지 확인하는 테스트가 있습니다. `app/src/androidTest`의 계측 테스트는 기기나 에뮬레이터가 필요합니다.

## 지속적 통합

`.github/workflows/foss-release-ci.yml`은 `develop` 대상 풀 리퀘스트 가운데 빌드가 읽는 파일을 바꾼 경우에 JDK 21에서 `./gradlew assembleFossRelease -PciBuild=true`를 빌드하고 APK를 빌드 산출물로 올립니다. SDK를 설치하지 않고도 풀 리퀘스트의 FOSS 빌드를 확인할 수 있습니다. 바꾼 파일이 모두 워크플로의 `paths-ignore` 목록 — 문서, 에이전트 스킬, 스토어 메타데이터와 이미지 — 에 해당하는 풀 리퀘스트는 실행되지 않으며, 그래도 빌드가 필요하면 Actions에서 *FOSS Release CI* → *Run workflow*로 직접 실행합니다. `-PciBuild=true`는 키스토어가 없을 때 디버그 키로 서명하고, `fossRelease`는 애플리케이션 ID에 `.ci.foss`를, 버전 이름에 `-ci.foss`를 붙이며(`gmsProdRelease`는 `.ci.gms`와 `-ci.gms`), 산출물이 Google Play판 앱과 나란히 설치되게 합니다.

## Room 스키마

Room은 스키마를 `app/schemas/me.blog.korn123.easydiary.data.local.AppDatabase/`에 내보냅니다(`ksp { arg("room.schemaLocation", …) }`). `1.json` … `11.json`이 커밋되어 있고, 데이터베이스는 버전 11입니다.

엔티티를 바꿀 때 순서:

1. 엔티티를 고칩니다.
2. 빌드해서 KSP가 새 `N.json`을 쓰게 합니다.
3. `data/local/Migrations.kt`에 마이그레이션을 씁니다.
4. `data/local/di/DatabaseModule.kt`의 `addMigrations(...)`에 등록합니다.
5. 엔티티, 새 스키마 JSON, 마이그레이션을 함께 커밋합니다.

커밋된 스키마 파일이 리뷰에서 버전 간 차이를 비교하는 기준이므로, JSON이 빠지면 변경 기록이 빠지는 것과 같습니다.

## 문제 해결

| 증상 | 원인 |
| --- | --- |
| GMS 빌드에서 `keys.xml`을 찾을 수 없음 | git에서 제외된 `app/src/gmsProd/res/values/keys.xml`이 없음 — 위 항목 참고 |
| `gmsProd` 빌드에서 `ic_sunny.xml`을 찾을 수 없음 | `app/src/gmsProd/res/drawable/`에 날씨 아이콘 10개가 없음(`foss`·`gmsDev`는 `weatherCommon`에 포함) |
| `gmsDev` 빌드에서 `Duplicate resources`(`ic_sunny`) | 예전에 로컬 `app/src/gmsDev/res/drawable/`에 남긴 `ic_*` 파일이 `weatherCommon`의 벡터와 겹침 — 남은 파일 삭제 |
| `gmsProd` 빌드에서 `ic_001_happy` 같은 심벌 그림을 찾을 수 없음 | 이모지·국기·온도 그림이 없음. `gmsProd`는 292개가 필요 — 위 항목 참고 |
| `gmsProd` 빌드에서 `ic_drive`·`ic_server`를 찾을 수 없음 | 대시보드 레이아웃이 쓰는 아이콘 두 개가 없음 |
| 릴리스 APK가 배포본 위에 설치되지 않음 | 서명 키가 다름(내 키), 또는 Play 빌드 위에 FOSS 빌드 |
| `Unsupported class file major version` | JDK 버전이 다름. 이 프로젝트는 21 |
| 실행 중 구글 로그인이 실패 | OAuth 클라이언트의 패키지 이름이나 SHA-1이 빌드한 인증서와 다름 |
| 엔티티 변경 후 Room 스키마 오류 | 새 버전의 마이그레이션이나 내보낸 스키마가 없음 |

---

**[View this page in English →](build-guide.en.md)**
