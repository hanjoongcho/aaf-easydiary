---
name: release-process
description: Easy Diary 릴리스(release) 절차 — develop에 쌓인 사용자 체감 변경을 13개 로케일 릴리즈 노트·버전 리터럴·새 소식 다이얼로그·assets 릴리즈 노트로 묶어 develop 대상 릴리스 PR을 만들고, develop→master 병합·태그·GitHub Release·F-Droid 배포 확인까지 마치는 단계별 체크리스트. 릴리스 준비, 버전 상향, 배포를 요청받았을 때 읽는다.
---

# Easy Diary 릴리스 절차

`develop`에 쌓인 변경을 정식 배포(`v{versionName}`)로 만드는 전 과정이다. 저장소의 마크다운이 SSOT이므로(`AGENTS.md` 1·2절) 이 문서는 그 규칙을 릴리스 순서로 엮은 실행서이고, 값이 어긋나면 `CONTRIBUTING.md`·`app/build.gradle.kts`·`docs/build-guide.en.md`가 우선한다.

이 문서의 예시 값은 2026-12-19 시점 저장소 상태다 — 마지막 배포 `v1.4.361.202612180`(versionCode `361`), `develop`의 다음 버전 `362`. 릴리스할 때는 그 시점의 `app/build.gradle.kts`와 `[Notice]` 이슈를 읽고 숫자를 확인한다.

## 0. 한눈에

| 단계 | 하는 일 | 결과물 |
| --- | --- | --- |
| 1. 사전 준비 | 평소 개발 중 `[Notice] Upcoming changes in v{version}` 이슈에 PR마다 변경을 적는다 | 공지 이슈 본문 |
| 2. 릴리스 브랜치 | 최신 `develop`에서 `release/google-play/v{versionName}` 생성 | 브랜치 |
| 3. 릴리즈 노트 | 13개 `strings.xml`에 `release_{versionCode}`, `Release(...)`, `assets/RELEASE_{en,ko,ja}.txt`, 11개 로케일 `fastlane/metadata/android/<locale>/changelogs/{versionCode}.txt` | 노트 4종 |
| 4. 버전 상향 | `versionName` 날짜 확정, README 미리보기 머리글 | 릴리스 커밋 |
| 5. 검증·PR | 정적 검증 → `develop` 대상 PR → `FOSS Release CI` 초록불 | 머지된 릴리스 PR |
| 6. 배포 | `develop`→`master` PR, 태그, GitHub Release, F-Droid 확인, 공지 이슈 교체, 다음 버전 상향 | 배포 완료 |

## 1. 사전 준비 — 평소 개발 중

릴리스는 하루에 끝나지만 변경 목록은 그 전에 모은다.

1. `[Notice] Upcoming changes in v{version}` 이슈를 연다. 릴리스마다 새 이슈로 갈아타므로 번호가 아니라 제목으로 찾는다(`gh issue list --search "Upcoming changes in:title" --state all`). 현재 열린 공지는 `#460`(v1.4.362)이고 릴리스마다 GitHub에서 핀 고정한다.
2. `develop`에 머지된 PR마다 그 이슈 본문에 행을 추가한다. 규칙:
   - **머지된 뒤에만** 적는다(열린 PR은 예고만, 실제로 들어가지 않을 수 있다).
   - **사용자 체감 변경만** 적는다. 내부 리팩터링(`#359` 교체 작업 등), CI·문서·dev 콘솔 샘플은 뺀다.
   - 핵심 1~2문장과 관련 PR 링크만 남긴다. 이슈 전체 이력이 아니라 읽는 사람이 새 버전에서 무엇이 달라졌는지 아는 데 필요한 만큼이다.
3. 릴리스 노트에 담을 항목은 이 이슈에서 고른다. 이슈에 없는 변경(회귀 수정처럼 사용자에게 새 동작이 아닌 것)은 노트에서도 뺀다.

## 2. 릴리스 브랜치 만들기

```bash
git fetch origin develop
git checkout -b release/google-play/v{versionName} origin/develop
```

- 브랜치 이름은 `release/google-play/v{versionName}`이다(예: `release/google-play/v1.4.359.202612110`). 이 브랜치 이름을 그대로 PR 머지 때 남긴다.
- 과거에 쓴 `chore/release-1.4.357`, `docs/release-notes-356` 같은 이름은 더 쓰지 않는다.
- 커밋 작성자는 `Bulbasaur <hanjoongcho@gmail.com>`로 맞춘다. 릴리스 PR은 보통 문서·리소스만 바꾸므로 커밋 하나(`docs: add the 1.4.359 release notes and bump the app version`)로 묶는다.
- `versionCode`·`versionName` 상향을 기능 PR에 섞지 않는다(`CONTRIBUTING.md` "Branches and releases"). 릴리스 PR에서만 만진다.

## 3. 13개 로케일 릴리즈 노트

한 릴리스의 노트는 다음 다섯 곳에 **같은 내용**으로 들어간다. 하나라도 빠지면 릴리즈 노트 화면·새 소식 다이얼로그·GitHub Release·F-Droid 클라이언트 중 한 곳에서만 보인다.

### 3.1 `release_{versionCode}` 문자열 (13개 `strings.xml`)

| 로케일 디렉터리 | 언어 |
| --- | --- |
| `values` | 영어(기본) |
| `values-en` | 영어 |
| `values-sat` | 영어 유지(기존 릴리즈 노트와 같은 관례) |
| `values-ko` | 한국어 |
| `values-ja` `values-de` `values-es` `values-fr` `values-hi` `values-it` `values-ru` `values-zh-rCN` `values-zh-rTW` | 각 언어 |

키는 `release_{versionCode}`이고 이름의 숫자는 `versionCode`와 같다(예: `versionCode = 359` → `release_359`).

- 위치: 각 `strings.xml`의 마지막 `release_*` 블록 바로 다음, `Resources added since version 1.4.47 here` 주석 **위**. `values/strings.xml` 기준 2026-12-19에는 `release_361`이 843~852행이다.
- 형식(값이 `release_359`인 실물과 같게):

```xml
    <string name="release_359">
        v1.4.359.202612110 / 2026.12.11\n
        Custom symbols in any tab: add, name, move, delete, back up\n
        ...
        Backup schedules can keep the latest 3, 5 or 10
    </string>
```

  - 첫 줄은 헤더 `v{versionName} / yyyy.MM.dd`, 그다음 줄부터 항목.
  - **8칸 들여쓰기**, 각 줄 끝에 `\n`, **마지막 항목 줄에는 `\n` 없이** `</string>`을 다음 줄에 4칸 들여쓰기로 닫는다. `PrepareRelease`가 이 모양으로 줄을 잘라 쓰므로 형식을 바꾸면 동기화가 깨진다.
  - 작은따옴표는 `\'`로 이스케이프한다(`fr`·`it`에서 자주 걸린다). 인자 없는 문자열의 `%`도 이스케이프 대상이다.
- 항목 수: **최대 7개**. 사용자 체감 기준으로 고르고, 간단한 수정·내부 변경·회귀 수정은 뺀다(직전 `#343`·`#383` 모두 7개).
- 글자수: 헤더 포함 **500자 이내**는 하드 리밋(Google Play "새로운 기능" 입력란과 같은 한도, 릴리즈 노트 화면이 한 화면에 들어오는 크기)이고, 작성 목표는 **헤더 포함 420자 이하**다. Google Play 콘솔의 불릿·줄바꿈·언어 태그 여유와 F-Droid 안전 마진을 남기기 위한 목표이며, 490자대에 걸쳐 턱걸이하지 않는다(정본은 `CONTRIBUTING.md`의 F-Droid "What's New" changelogs 절). v1.4.361은 en 495 / fr 497 / es 494자로 한도에 바짝 붙어 콘솔에서 마지막 줄을 수동으로 빼야 했다. (`#383` 실측: ko 286 / en 410 / ja 281 / de 451 / zh-rCN 201자)
- 번역: 각 로케일의 직전 `release_*`에서 쓰던 용어를 그대로 이어 쓴다(예: 커스텀 심볼, 미완료 작업, Easter Egg → 彩蛋). 확인할 수 없는 언어에 기계 번역을 밀어 넣지 않는다.

초안 동기화를 도울 Gradle 태스크가 있다(`app/build.gradle.kts`의 `release` 그룹, `me.blog.korn123.easydiary.utils.PrepareRelease`):

| 태스크 | 하는 일 |
| --- | --- |
| `./gradlew :app:syncReleaseString` | `values`의 최신 릴리즈 블록을 다른 로케일 파일로 복사·교체 |
| `./gradlew :app:syncNewString` | 새 키를 다른 로케일 파일로 복사 |
| `./gradlew :app:syncReleaseNote` | `strings.xml`의 릴리즈 문자열로 `assets/RELEASE_*.txt` 작성 |
| `./gradlew :app:prepareRelease` | 위 셋을 순서대로 실행 |

이 태스크들은 `compileFossDebugKotlin`에 의존해서 Android SDK와 JDK가 필요하다. 번역문은 어차피 로케일별로 손봐야 하므로, 손편집이 빠를 때는 태스크를 건너뛰고 형식만 위 규칙에 맞춘다.

### 3.2 새 소식 다이얼로그 등록

`app/src/main/java/me/blog/korn123/easydiary/activities/EasyDiaryActivity.kt`의 `checkWhatsNewDialog()` 목록 **맨 위**에 한 줄 추가한다.

```kotlin
add(Release(361, R.string.release_361))
```

- `Release(id: Int, textId: Int)`(`dialogs/Release.kt`)의 `id`는 `versionCode`다. `checkWhatsNew()`(`extensions/Activity.kt`)가 `it.id > Config.lastVersion`으로 걸러 새 버전 첫 실행 때 띄우므로, **id가 versionCode와 다르면 다이얼로그가 뜨지 않거나 매번 뜬다.**
- 같은 목록이 설정 → 애플리케이션 정보 → 릴리즈 노트와 "새 소식" 다이얼로그 양쪽을 채운다(`SettingsAppInfoFragment`가 `checkWhatsNewDialog(false)` 호출).

### 3.3 `app/src/main/assets/RELEASE_{en,ko,ja}.txt`

세 파일 모두 7행 헤더 뒤에 새 섹션을 **맨 위**로 끼운다(파일 6행 다음, 기존 `# Changes in ...` 앞).

```
---------------------------------------------------

             Easy Diary

---------------------------------------------------

# Changes in 1.4.359.202612110 (date: 2026.12.11)
  * Custom symbols in any tab: add, name, move, delete, back up
  * ...
```

- 섹션 머리글은 `# Changes in {versionName} (date: yyyy.MM.dd)`, 항목은 `  * ` 접두(별표 앞 공백 2칸).
- 세 파일의 항목은 각 로케일 `strings.xml` 값과 **글자 단위로 일치**해야 한다(`en`은 `values`/`values-en`/`values-sat`과, `ko`는 `values-ko`와, `ja`는 `values-ja`와). `PrepareRelease`의 `sync_release_note`가 이 일치를 전제로 파일을 만든다.

### 3.4 README 미리보기 머리글

미리보기 영상을 새 버전에서 찍었다면 두 README의 머리글을 새 `versionName`으로 옮긴다.

```
## Previews (v1.4.361.202612180 ~ Present)   ← README.md
## 미리보기 (v1.4.361.202612180 ~ 현재)      ← README_ko.md
```

`README.md`와 `README_ko.md`는 1:1이므로 같은 PR에서 함께 고친다(`AGENTS.md` 3절).

### 3.5 F-Droid 체인지로그 (`fastlane/metadata/android/<locale>/changelogs/<versionCode>.txt`)

F-Droid는 앱 소스에 릴리즈 노트가 있어야만 버전별 "새 소식"을 보여준다(그래서 v1.4.360까지 F-Droid 사용자는 빈 칸만 봤다, `#428`). 규칙의 정본은 `CONTRIBUTING.md`의 F-Droid "What's New" changelogs 절이고, 여기에는 릴리스할 때 할 일만 적는다.

- 로케일마다 파일 하나씩, 모두 **11개**: `en-US`(F-Droid의 대체 언어) `ko-KR` `ja-JP` `de-DE` `es-ES` `fr-FR` `hi-IN` `it-IT` `ru-RU` `zh-CN` `zh-TW`. `values`·`values-en`·`values-sat`은 모두 영어라 `en-US` 하나로 간다. `sat`(산탈리) 디렉터리는 만들지 않는다 — 내용이 `en-US`와 같은 데다 없어도 대체 언어로 같은 글이 나온다.
- 파일 이름은 `versionCode` 그대로 쓴다(예: `360.txt`). `1.4.360.txt`나 0을 채운 이름은 fdroidserver가 어떤 `Builds` 항목에도 붙이지 못해 조용히 버려진다.
- 내용은 그 로케일 `release_{versionCode}`의 **헤더 줄을 뺀 7줄**이다. 클라이언트가 버전명과 날짜를 이미 표시하므로 `v{versionName} / yyyy.MM.dd` 줄은 넣지 않는다. 항목 문구는 3.1과 글자 단위로 같게 둔다.
- `strings.xml` 값을 그대로 복사하면 안 된다. 그 파일의 줄바꿈은 역슬래시+n 이스케이프이고 작은따옴표도 역슬래시로 이스케이프돼 있어서, 복사하면 줄 끝마다 역슬래시와 n이, 프랑스어·이탈리아어에는 단어 안에 역슬래시가 남는다. 이스케이프를 풀어 실제 줄바꿈과 `'`로 쓴다.
- **500자 제한**(fdroidserver `char_limits.whatsNew`)은 바이트가 아니라 글자 수인 하드 리밋이다. 넘치면 fdroidserver가 뒤를 잘라내므로 `wc -m`으로 확인하되, 작성 목표는 헤더를 포함한 `release_{versionCode}`과 함께 **420자 이하**다(500자 턱걸이 금지, 정본 `CONTRIBUTING.md`). v1.4.360 실측(`wc -m`, 끝 줄바꿈 포함): en 407 / de 401 / es 406 / fr 409 / it 414 / ru 399 / hi 312 / ko 258 / ja 251 / zh-CN 172 / zh-TW 169.
- 파일은 **릴리스 PR에** 넣는다. F-Droid는 자기가 아는 최신 릴리스(태그)의 소스만 스캔하므로(UpdateCheckMode: Tags) 태그 뒤 커밋으로 넣으면 그 버전의 새 소식은 다음 릴리스가 빌드될 때에야 붙는다. 과거 버전을 뒤늦게 채우는 파일도 다음 릴리스 때 함께 실려 가 그때 채워진다.
- 도착지는 `metadata/<locale>/`(Triplet)도 된다 — fdroidserver가 두 구조를 다 스캔한다. 이 저장소는 `metadata/en-US/`에 목록 문구를 이미 두고 있지만, 체인지로그는 표준 구조인 `fastlane/metadata/android/`에만 쓴다.

### 3.6 손대지 않는 곳

- `metadata/en-US/`의 `title.txt`·`short_description.txt`·`full_description.txt`·`images/`는 릴리스마다 건드리지 않는다(앱 설명이 바뀔 때만 고친다). `fdroiddata`의 `me.blog.korn123.easydiary.yml`에는 `Summary`·`Description` 키가 없어서 이 파일들이 실제로 F-Droid 목록에 쓰인다. 체인지로그는 3.5의 `fastlane/` 쪽에만 쓴다.
- Google Play의 "새로운 기능"은 fastlane 메타데이터로 올리지 않고 콘솔에 직접 입력한다(3.1의 글자수 규칙을 지키는 이유이기도 하다 — 상한 500자, 목표 420자).
- 앱 안에 원격 업데이트 체크·버전 비교 로직은 **없다**(2026-12-15 확인: 런타임 코드에서 버전을 비교하는 곳은 없고 `BuildConfig.VERSION_CODE`는 `checkWhatsNew`와 설정 화면 표시에만 쓰인다). `utils/PrepareRelease.kt`는 빌드 타임 동기화 도구이지 앱 기능이 아니다. 릴리스마다 만질 "앱 내 업데이트 체크 로직"은 존재하지 않으니, 없다고 해서 새로 만들지 않는다.
- `GEMINI.md`는 브랜치·버전 규칙만 말하고 스킬 목록을 따로 나열하지 않으므로, 릴리스 절차를 바꿔도 여기는 고칠 것이 없다.

## 4. 버전 정보 상향 (`app/build.gradle.kts`)

```kotlin
defaultConfig {
    applicationId = "me.blog.korn123.easydiary"
    minSdk = 26
    targetSdk = appCompileSdk
    // F-Droid 의 checkupdates 봇은 이 파일에 적힌 versionCode/versionName 리터럴을 읽는다.
    // 변수로 빼면 버전을 파싱하지 못해 MR 이 생성되지 않으므로 이 두 줄은 리터럴로 유지한다.
    versionCode = 362
    versionName = "1.4.362.202612xx0"
    ...
}
```

- `versionName`은 `{major}.{minor}.{versionCode}.{yyyyMMdd}{n}` — 현재 `1.4.{versionCode}.{yyyyMMdd}{n}`이다(정본은 `CONTRIBUTING.md`의 "Branches and releases"). 각 자리 기준:

| 자리 | 언제 올리나 |
| --- | --- |
| `{major}` (`1` → `2`) | 세대 단위 개편(아키텍처·UI 전면 개편, 클라우드/계정 중심 전환) 또는 기존 사용자 데이터·백업을 앞으로 마이그레이션할 수 없는 호환성 깨짐 |
| `{minor}` (`4` → `5`) | 사용자가 체감하는 큰 이정표 — `minSdk` 상향(구 OS 지원 종료), 저장·백업 엔진 교체(Realm → Room 전환 등), 핵심 화면·에디터의 대규모 UX 개편. 일반 기능·버그 수정·리팩터링·CI·문서 변경은 올리지 않는다 |
| `{versionCode}` | 릴리스마다 `+1`, `major`·`minor`가 올라가도 **초기화하지 않는다**(Google Play, `Release(id)`, F-Droid `changelogs/<versionCode>.txt`) |
| `{yyyyMMdd}{n}` | 릴리스 날짜(`yyyyMMdd`)와 그날의 0부터 시작하는 릴리스 순번(`n`, 아래 설명) |

- `n`은 같은 날짜(`yyyyMMdd`)에 낸 릴리스의 **0부터 시작하는 순번**이다 — 그날 첫 릴리스는 `0`, 두 번째 릴리스는 `1`, …. 예를 들어 같은 날 두 번 냈다면 `1.4.365.202612290` → `1.4.366.202612291`이 된다. 릴리스 PR은 `develop`의 자리표시자 `202612xx0`을 그날 날짜로 바꾼다(예: 2026-12-15 첫 릴리스 → `1.4.360.202612150`).
- `1.4`는 2018-01-09 `1.4.6`부터 관례대로 유지 중이며, 위 기준에 맞는 이정표가 올 때까지 그대로 둔다.
- **두 값을 변수로 감싸지 않는다.** F-Droid `checkupdates`가 `defaultConfig` 안의 리터럴만 정규식으로 파싱하고, `val appVersionCode`/`val appVersionName`으로 빼 두었던 `v1.4.356`~`359`는 봇 MR이 한 건도 열리지 않았다(2026-12-11 PR `#385`에서 리터럴로 되돌림).
- 릴리스 PR에서 `versionCode`는 이미 올라가 있으면 그대로 둔다. `versionCode`를 더 올리면 `Release({versionCode}, ...)`와 `1.4.{x}` 이름이 어긋난다.
- `versionName`은 태그 이름·APK 파일 이름(`app-<variant>-<versionName>.apk`)·릴리스 제목에 그대로 쓰이므로 한 글자도 다르면 안 된다.

## 5. 검증과 릴리스 PR (`develop` 대상)

### 5.1 로컬 빌드는 돌리지 않는다

리소스·문서만 바뀌는 릴리스 PR은 로컬 Gradle 빌드·테스트를 돌리지 않고 정적 검증만 한다. `develop` 대상 PR이면 `FOSS Release CI`(`.github/workflows/foss-release-ci.yml`)가 `./gradlew assembleFossRelease -PciBuild=true`를 자동으로 돌려 APK까지 올리므로, 컴파일 확인은 그 초록불로 한다. 실기기 확인(새 소식 다이얼로그·릴리즈 노트 화면이 한 화면에 들어오는지)은 maintainer 몫으로 남긴다.

### 5.2 정적 검증 체크리스트

```bash
# 13개 파일이 모두 XML로 파싱되는지
python3 - <<'PY'
import glob, xml.etree.ElementTree as ET
for p in sorted(glob.glob("app/src/main/res/values*/strings.xml")):
    ET.parse(p); print("ok", p)
PY

# 로케일별 키 개수(파리티) — 전부 같은 수여야 한다
grep -c '<string name=' app/src/main/res/values*/strings.xml

# 새 릴리즈 블록의 줄 수·이스케이프
grep -A 9 'name="release_361"' app/src/main/res/values/strings.xml

# assets 노트와 strings.xml 항목이 같은지, 420자 이하(목표)·500자 이내(상한)인지
awk '/# Changes in 1.4.361/{f=1; next} /^# Changes in/{f=0} f && /^  \*/' app/src/main/assets/RELEASE_ko.txt | wc -l
wc -m app/src/main/assets/RELEASE_en.txt app/src/main/assets/RELEASE_ko.txt app/src/main/assets/RELEASE_ja.txt

# F-Droid 체인지로그: 파일 이름·개수·글자수
ls fastlane/metadata/android/ | sort
ls fastlane/metadata/android/*/changelogs/*.txt | wc -l        # 11
grep -c '' fastlane/metadata/android/*/changelogs/*.txt        # 로케일마다 7줄
wc -m fastlane/metadata/android/*/changelogs/*.txt             # 모두 420 이하 목표, 500 이하

git diff --check
```

확인 항목:

- [ ] 13개 `strings.xml` 전부 XML 파싱 통과, `release_{versionCode}` 키가 13개 모두에 있다(키 개수 동일, `StringTranslationTest`와 같은 기준).
- [ ] 각 로케일 블록이 헤더 1줄 + 항목 ≤7줄, 마지막 줄에 `\n` 없음, 작은따옴표 이스케이프 처리.
- [ ] 헤더의 `versionName`·날짜가 `app/build.gradle.kts`의 `versionName`과 일치.
- [ ] `Release({versionCode}, R.string.release_{versionCode})`가 목록 맨 위에 있고 참조가 1곳.
- [ ] `assets/RELEASE_{en,ko,ja}.txt` 세 파일의 새 섹션 항목이 각 로케일 `strings.xml`과 글자 단위로 일치.
- [ ] `fastlane/metadata/android/<locale>/changelogs/{versionCode}.txt`가 11개 로케일에 있고, 파일 이름이 `versionCode`와 같고, 로케일마다 헤더 없이 7줄이며, 항목이 각 로케일 `release_{versionCode}`와 같고, 파일마다 420자 이하를 목표로 하고 500자를 넘지 않는다. 이스케이프(`\n`, `\'`)가 풀려 있고 `\`가 남아 있지 않다.
- [ ] 헤더 포함 글자수 420자 이하(하드 리밋 500자, 490자대 턱걸이 금지). 로케일별 글자수 표를 PR 본문에 남긴다(`#383` 방식).
- [ ] README 두 벌의 미리보기 머리글이 같은 `versionName`(영상 교체가 없으면 그대로).
- [ ] `git diff --check` 통과, 변경 파일 수가 예상과 같다(예: `#383`은 20개 파일, +174/−3).

### 5.3 PR

- 제목: `docs: add the {x.y.z} release notes and bump the app version`
- 라벨: `handled-by-danmuji`
- 본문에 반드시: 릴리즈 노트 원문(한국어·영어), 노트에 담은 이슈 번호, **노트에서 뺀 항목과 그 이유**, 13개 로케일 목록, 검증 결과(글자수 표 포함), 실기기에서 확인해 줄 것.
- base는 `develop`. `master`로 바로 올리지 않는다.

## 6. `develop` → `master` 병합과 배포

릴리스 PR이 `develop`에 머지된 뒤에 한다. 순서를 바꾸면 태그가 릴리스 소스를 가리키지 않는다.

### 6.1 `develop` → `master` PR

```bash
gh pr create --base master --head develop \
  --title "chore(release): merge develop into master for v{versionName}" --body-file pr-body.md
```

- 본문에 `develop`·`master`의 앞선/뒤진 커밋 수, 포함된 PR 표(릴리스 PR이 맨 위), 이번 릴리스 사용자 체감 변경(노트와 같은 목록), CI 초록불 근거 커밋 SHA를 적는다.
- `master`는 보호 규칙이 걸려 있어 머지는 maintainer가 웹에서 한다. 이 PR은 `master` 대상이라 `FOSS Release CI`가 자동 실행되지 않는다 — 코드는 이미 `develop`에서 검증된 커밋 그대로임을 본문에 밝힌다.
- 앱이 `master`의 raw 문서(`PRIVACY.md`, `docs/faq/faq_*.md`, `faq_url`)를 읽으므로, 문서 변경은 이 머지에 함께 실려야 한다.

### 6.2 태그

```bash
git fetch origin master
git tag v{versionName} origin/master
git push origin v{versionName}
```

- 태그는 경량 태그(annotated 아님)로 `master`의 릴리스 커밋에 단다.
- F-Droid 메타데이터는 `UpdateCheckMode: Tags`, `AutoUpdateMode: Version`이라 **태그가 곧 F-Droid 빌드 트리거**다(`fdroiddata`의 `me.blog.korn123.easydiary.yml`).
- 태그를 단 뒤 버전 관련 커밋이 `master`에 더 들어오면(예: 버전 리터럴 수정) 태그를 새 `master` HEAD로 옮긴다 — 봇은 태그 시점 소스를 빌드하므로, 옮기지 않으면 고친 소스가 아니라 옛 소스가 배포된다.
- 태그 생성·이동은 대행할 수 있지만, GitHub Release와 서명 APK는 maintainer가 한다.

### 6.3 GitHub Release

```bash
./gradlew assembleGmsProdRelease     # local.properties의 릴리스 키스토어로 서명
gh release create v{versionName} \
  app/build/outputs/apk/gmsProd/release/app-gmsProdRelease-{versionName}.apk \
  --title "Changes in {versionName} (date: yyyy.MM.dd)" \
  --notes-file notes-en.md \
  --latest
```

- APK는 `gmsProdRelease` 하나만 올린다(`app-gmsProdRelease-{versionName}.apk`). `foss`는 F-Droid가 빌드한다.
- 제목은 `Changes in 1.4.361.202612180 (date: 2026.12.18)` 형식, 본문은 `* ` 항목 목록(영어, `assets/RELEASE_en.txt`의 항목과 같게).
- **`Latest`로 표시**해야 Obtainium 기본 설정에서 잡힌다(`--latest`, 초안·프리릴리스 금지). APK를 Play에만 올리고 끝내면 안 된다.

#### 6.3.1 왜 배포본은 로컬 빌드인가 — Actions 자동화·CI APK를 쓰지 않는 이유

배포본 리소스가 저장소에 없으므로 릴리스 APK는 maintainer 기기에서 만든다. 무엇이 없는지·어떻게 준비하는지는 정본 [`docs/build-guide.ko.md`](../../../docs/build-guide.ko.md)의 "심벌과 아이콘 범위"·"GMS 빌드"·"서명" 절에 있으니 거기서 확인하고, 여기에는 릴리스 작업자가 지켜야 할 결론만 적는다.

- **Google Play·GitHub Release 배포를 GitHub Actions로 자동화하지 않는다.** `gmsProdRelease`를 빌드하려면 저장소에 없는 것이 셋 필요하다: `app/src/gmsProd/res/drawable/`의 심벌 그림 292개(297개 중 저장소에 커밋된 것은 5개)와 대시보드 백업 카드 아이콘 `ic_drive`·`ic_server`, Google OAuth/Drive API 클라이언트 ID인 `app/src/gmsProd/res/values/keys.xml`, 릴리스 서명 키스토어(`local.properties`의 `storeFile`·`storePassword`). 셋 다 `.gitignore`로 제외돼 있고, 심벌 그림은 `THIRDPARTY.md`에 적힌 Flaticon 라이선스가 저장소 배포를 허용하지 않아 커밋할 수도 없다. Actions 러너에는 이 셋이 없으므로 `assembleGmsProdRelease`는 리소스 단계에서 실패한다 — 자동화 워크플로를 새로 만들지 말고 이 절의 로컬 빌드를 따른다.
- **`FOSS Release CI`가 만든 APK를 GitHub Release 자산이나 Play 업로드본으로 쓰지 않는다.** 그 APK는 `-PciBuild=true` 빌드라 앱 ID가 `me.blog.korn123.easydiary.ci.foss`, `versionName`이 `{versionName}-ci.foss`이고 AGP 기본 디버그 키로 서명된 검증용이다. 게다가 `foss` 플레이버는 구글드라이브 백업·구글 캘린더 연동이 빠지고 심벌이 19개(날씨 15·할일 4)뿐이라 `gmsProdRelease`를 대체할 수 없다. `foss` 정식 배포는 F-Droid가 태그를 보고 직접 빌드·서명한다(6.2·6.4).

### 6.4 F-Droid 배포 확인

배포는 GitHub Release보다 느리다. 세 곳에서 확인한다.

1. GitLab `fdroiddata`의 MR 검색(`me.blog.korn123.easydiary`)
2. `fdroiddata`의 `metadata/me.blog.korn123.easydiary.yml`(`CurrentVersion`/`CurrentVersionCode`가 올라갔는지)
3. `https://f-droid.org/en/packages/me.blog.korn123.easydiary/` 패키지 페이지

봇 MR이 며칠 안 열리면 `versionCode`·`versionName`이 `defaultConfig`에 리터럴로 있는지부터 확인한다(4절). 위키 `F-Droid-배포-확인`·`F-Droid-Release-Tracking` 페이지에 같은 경로가 정리되어 있다.

### 6.5 공지 이슈 교체와 다음 버전 상향

1. **GitHub Release를 발행한 뒤** `[Notice] Upcoming changes in v{version}` 이슈를 닫고, 다음 버전 공지를 새로 열어 핀 고정한다. 태그만 찍은 단계에서는 닫지 않는다 — F-Droid가 아직 배포 전이라 사용자가 받을 수 없는 변경을 "지난 릴리스"로 정리하게 된다.
2. 다음 버전 자리표시자를 올린다(`chore: update versionCode and versionName to {n+1}`).

```kotlin
versionCode = 362
versionName = "1.4.362.2026MMxx0"
```

`versionName`의 `MM`은 다음 달, `xx`는 날짜 자리를 그대로 남기는 자리표시자다. 실제 날짜는 다음 릴리스 PR이 채운다.
3. 위키 미러 — `기여-및-릴리스-규칙`(영문 `Contributing-and-Release`)의 릴리스 절차 절과 `F-Droid-배포-확인` 페이지가 이번 릴리스에서 달라진 점을 반영하는지 확인한다. 저장소가 SSOT이므로 저장소를 먼저 고치고 위키를 따라오게 한다(`AGENTS.md` 2절).

## 7. 자주 틀리는 곳

| 증상 | 원인 | 고치는 법 |
| --- | --- | --- |
| 릴리즈 노트에 새 버전이 안 보인다 | `release_{versionCode}` 키 없음/철자 불일치, `Release(...)` 미등록, id ≠ versionCode | 3.1·3.2 확인 |
| 새 소식 다이얼로그가 안 뜨거나 매번 뜬다 | `Release(id)`가 versionCode와 다름, 목록 맨 위가 아님 | `add(Release({versionCode}, ...))`를 맨 위에 |
| 일부 언어에서 라벨이 비어 나온다 | 13개 중 일부 파일 누락 | `StringTranslationTest` 기준 키 파리티 확인 |
| 릴리즈 노트 화면에서 문장이 붙어 나온다 | 줄 끝 `\n` 누락, 마지막 줄에 `\n`이 남음 | 3.1 형식대로 |
| 빌드가 리소스 오류로 깨진다 | 작은따옴표·`%` 미이스케이프 | `\'`·`%%` |
| F-Droid 봇 MR이 안 열린다 | 버전이 변수로 빠짐, 태그 없음, 태그가 릴리스 소스가 아닌 커밋을 가리킴 | 4·6.2 확인 |
| F-Droid의 "새 소식"이 비어 있다 | `changelogs/{versionCode}.txt`가 없는 커밋에서 태그를 달았거나, 파일 이름이 `versionCode`와 다름 | 3.5 — 파일을 릴리스 PR에 넣고 그 태그가 그 커밋을 가리키게 |
| 일부 언어에서 "새 소식"이 없거나 영어로만 보인다 | 로케일 디렉터리 누락(`sat`은 의도적 제외), 파일 안에 역슬래시 이스케이프가 남음 | 3.5의 11개 목록과 이스케이프 확인 |
| Obtainium이 새 버전을 못 잡는다 | GitHub Release가 `Latest`가 아님 | `--latest`로 다시 게시 |
| APK가 기존 앱 위에 설치되지 않는다 | 다른 키로 서명(FOSS·CI 빌드) | `gmsProdRelease`를 릴리스 키로 서명 |
| 릴리스 자산으로 `FOSS Release CI` APK(`-ci.foss`)를 올리거나, 같은 배포를 Actions로 자동화하려 한다 | 배포본 리소스가 저장소에 없음 | 6.3.1 — 로컬 `gmsProdRelease`가 정해진 경로 |
