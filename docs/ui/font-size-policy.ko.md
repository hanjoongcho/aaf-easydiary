# 글꼴 크기 정책

[English](font-size-policy.en.md) · **한국어**

이 문서는 앱 화면의 글자 크기를 정하는 규칙의 정본(SSOT)입니다. 전역 글자 크기 설정(`config.settingFontSizeSp`)이 저장하는 값과 범위, XML 뷰(`Context.initTextSize`)와 Compose(`SimpleText`)가 그 설정을 적용하는 방식, 설정을 바꿨을 때 이미 열린 화면에 즉시 반영하는 경로, 설정에 상대 배율·오프셋을 주는 예외(칩 85% 등)와 고정 크기를 쓰는 자리, Markdown(Markwon)의 제목·코드 크기 규칙을 기록합니다. 출발점은 전역 글자 크기의 85%로 칩 글꼴을 통일하고 글꼴 스타일을 즉시 반영한 PR #575(커밋 `8a49aa672`), 설정에서 바꾼 글자 크기·글꼴 스타일을 이미 열린 메인 화면·바텀시트·일기 카드에 반영한 이슈 #480(PR #481), 그리고 전역 글자 크기를 px에서 **sp**로 옮기고 시스템 글자 크기(`fontScale`)를 따르게 한 이슈 #587(PR #588 — 커밋 `ceae2aa` · `8e42e8e` · `7f2a50a` · `6293a1c` · `832ccd4`), 그리고 전역 설정을 기준으로 한 **5단계 공용 글자 크기 비율**(`FONT_SIZE_RATIO_*`)로 Compose·XML의 고정 크기와 파일별 배율을 통일한 이슈 #615(PR #617 · #618 · #619 — 1·2·3단계 커밋 `ff193e991` · `7d23739bb` · `a310dd796` · `046fc4ab2`)입니다.

- **기준 커밋:** `develop` @ `cd99496dd` (PR #617 · #618 · #619 머지 이후 — 이슈 #615 1·2·3단계 반영)
- **정의 파일:** `app/src/main/java/me/blog/korn123/easydiary/helper/Constants.kt`(`SETTING_FONT_SIZE_SP = "font_size_sp"`, `FONT_SIZE_SP_MIN = 10.0F`, `FONT_SIZE_SP_MAX = 35.0F`, `FONT_SIZE_SP_STEP = 0.5F`, `FONT_SIZE_SP_DEFAULT = 15.0F`, 레거시 `SETTING_FONT_SIZE = "font_size"`, `FONT_SIZE_RATIO_XS = 0.75F`, `FONT_SIZE_RATIO_S = 0.85F`, `FONT_SIZE_RATIO_M = 1.00F`, `FONT_SIZE_RATIO_L = 1.15F`, `FONT_SIZE_RATIO_XL = 1.30F`), `app/src/main/java/me/blog/korn123/easydiary/helper/Config.kt`(`settingFontSizeSp`, 레거시 `settingFontSize`, `restoreFontSize(legacyPx, sp)`, `currentScaledDensity()`), `app/src/main/java/me/blog/korn123/easydiary/helper/FontSizeSpMath.kt`(`legacyPxToSp`, `normalizeSp`, `coerceSp`), `app/src/main/java/me/blog/korn123/easydiary/extensions/Context.kt`(`initTextSize`, `updateTextSize`, `applyMarkDownPolicy`, `preferenceToJsonString`, `jsonStringToPreference`), `app/src/main/java/me/blog/korn123/easydiary/presentation/components/SimpleText.kt`, `app/src/main/res/values/attrs.xml`(`fontSizeRatio`), `app/src/main/java/me/blog/korn123/easydiary/views/FixedTextView.kt`(`fontSizeRatio`), `app/src/main/java/me/blog/korn123/easydiary/presentation/settings/components/FontSettingCard.kt`(`FontSize`), `app/src/main/java/me/blog/korn123/easydiary/utils/FontUtils.kt`(`checkFontSetting`, `initDefaultFontSetting`), `app/src/main/java/me/blog/korn123/easydiary/presentation/components/TagChip.kt`(`TagChipFontState`), `app/src/main/java/me/blog/korn123/easydiary/activities/PostcardActivity.kt`
- **같이 보는 문서:** [이너카드 · 칩 UI 정책](inner-card-policy.ko.md), [아키텍처](../architecture.ko.md), [폰트 설정 매뉴얼](../manual/settings/font-settings.ko.md)

## 목차

- [1. 적용 범위](#1-적용-범위)
- [2. 전역 글자 크기 설정](#2-전역-글자-크기-설정)
  - [2.1 저장 값과 기본값](#21-저장-값과-기본값)
  - [2.2 설정 화면의 범위와 단위](#22-설정-화면의-범위와-단위)
  - [2.3 sp 기준과 시스템 글자 크기](#23-sp-기준과-시스템-글자-크기)
  - [2.4 레거시 px 키와 지연 마이그레이션](#24-레거시-px-키와-지연-마이그레이션)
  - [2.5 백업·복원 호환](#25-백업복원-호환)
- [3. XML 적용 규칙: initTextSize](#3-xml-적용-규칙-inittextsize)
  - [3.1 순회 규칙](#31-순회-규칙)
  - [3.2 오프셋 보조 함수](#32-오프셋-보조-함수)
- [4. Compose 적용 규칙: SimpleText](#4-compose-적용-규칙-simpletext)
- [5. 설정 변경의 즉시 반영](#5-설정-변경의-즉시-반영)
  - [5.1 Compose](#51-compose)
  - [5.2 XML](#52-xml)
- [6. 상대 배율 예외](#6-상대-배율-예외)
  - [6.1 정책 배율](#61-정책-배율)
  - [6.2 통계 차트 배율](#62-통계-차트-배율)
- [7. 고정 글자 크기](#7-고정-글자-크기)
  - [7.1 Compose 고정 크기](#71-compose-고정-크기)
  - [7.2 XML 고정 크기](#72-xml-고정-크기)
  - [7.3 위젯·페이지 표시·내보내기](#73-위젯페이지-표시내보내기)
- [8. Markdown(Markwon) 글자 크기](#8-markdownmarkwon-글자-크기)
  - [8.1 제목 배율](#81-제목-배율)
  - [8.2 코드 크기](#82-코드-크기)
  - [8.3 상속과 적용 순서](#83-상속과-적용-순서)
  - [8.4 그 밖의 Markwon 사용처](#84-그-밖의-markwon-사용처)
- [9. 새 UI 글자 크기 규칙](#9-새-ui-글자-크기-규칙)
- [10. 보류 목록](#10-보류-목록)

## 1. 적용 범위

앱이 그리는 글자 — 일기 목록·대시보드·읽기·편집·타임라인·캘린더·통계·설정·다이얼로그·잠금 화면의 XML 레이아웃과 Jetpack Compose 컴포넌트, 일기 본문의 Markdown 렌더링(Markwon) — 이 대상입니다. 홈 화면 위젯, 갤러리·포스트카드 날짜 스탬프, PDF 내보내기, 설정 매뉴얼 Markdown 뷰어는 각자 크기를 정하므로 [7.3](#73-위젯페이지-표시내보내기)과 [8.4](#84-그-밖의-markwon-사용처)에서 따로 적습니다. 글꼴 이름·굵기·줄간격 설정은 [폰트 설정 매뉴얼](../manual/settings/font-settings.ko.md)이 다루고, 이 문서는 그중 글자 크기와 함께 계산되는 Compose 줄 높이만 [4장](#4-compose-적용-규칙-simpletext)에서 적습니다.

## 2. 전역 글자 크기 설정

가변 글자의 크기는 모두 `config.settingFontSizeSp` 하나에서 나옵니다. 값의 단위는 **sp(Float)** 이고, 시스템 글자 크기(글꼴 배율, `fontScale`)를 함께 따릅니다. 구버전 롤백용 px 키(`config.settingFontSize`)가 나란히 남아 있습니다.

### 2.1 저장 값과 기본값

| 항목 | 값 | 정의처 |
| --- | --- | --- |
| 환경설정 키 | `SETTING_FONT_SIZE_SP = "font_size_sp"` (legacy SharedPreferences, Float, sp) | `helper/Constants.kt:688` |
| 범위·간격·기본값 상수 | `FONT_SIZE_SP_MIN = 10.0F`, `FONT_SIZE_SP_MAX = 35.0F`, `FONT_SIZE_SP_STEP = 0.5F`, `FONT_SIZE_SP_DEFAULT = 15.0F` | `helper/Constants.kt:689-692` |
| 읽기·쓰기 | `Config.settingFontSizeSp: Float` | `helper/Config.kt:144-157` |
| 키가 없을 때 getter가 돌려주는 값 | `FONT_SIZE_SP_DEFAULT` (15.0F, 기록하지 않음) | `helper/Config.kt:155` |
| 첫 실행에 실제로 기록되는 값 | `FONT_SIZE_SP_DEFAULT` (15.0F) | `utils/FontUtils.kt:81-86` (`checkFontSetting` → `initDefaultFontSetting`) |
| 설정 카드에 보이는 처음 값 | `15.0 sp` | `presentation/settings/components/FontSettingCard.kt:308,335` |
| 레거시 키(롤백 안전장치) | `SETTING_FONT_SIZE = "font_size"` (legacy SharedPreferences, Float, px) | `helper/Constants.kt:685` |

첫 실행에서 `activities/DiaryMainActivity.kt:386`의 `FontUtils.checkFontSetting()`이 `font_size_sp` 키가 없을 때, 레거시 `font_size`도 없으면 `font_size_sp = 15.0F`를 저장하고, 레거시 `font_size`만 있으면(업그레이드) `config.settingFontSizeSp`를 읽어 [2.4](#24-레거시-px-키와-지연-마이그레이션)의 지연 마이그레이션을 실행합니다. 그래서 레거시 px 값이 기본값으로 덮이지 않습니다. `initNanumPenFontSetting`은 이번 변경에서 제거되었습니다.

### 2.2 설정 화면의 범위와 단위

설정 → 폰트설정의 **전역 폰트크기 설정** 카드 `FontSize`(`presentation/settings/components/FontSettingCard.kt:258-373`)가 `settingFontSizeSp`를 고칩니다.

| 항목 | 값 | 정의처 |
| --- | --- | --- |
| 범위 | 10.0 – 35.0 sp (`FontSizeSpMath.normalizeSp` — 0.5 sp 격자 반올림 후 `coerceIn(FONT_SIZE_SP_MIN, FONT_SIZE_SP_MAX)`) | `FontSettingCard.kt:320,344`, `helper/FontSizeSpMath.kt:28-33` |
| 단위·간격 | 0.5 sp 단계, − / + `IconButton` 한 번에 `FONT_SIZE_SP_STEP` (슬라이더 없음) | `FontSettingCard.kt:318-360` |
| 저장 값 | sp 값 그대로 (`ctx.config.settingFontSizeSp = newSp`) — px 왕복 변환 없음 | `FontSettingCard.kt:321,345` |
| 표시 | `currentSp = fontSize`를 `%.1f sp`로 | `FontSettingCard.kt:308,335` |
| 화면 상태 | `SettingsViewModel._fontSize: MutableStateFlow<Float>` (sp) | `presentation/settings/SettingsViewModel.kt:131-136` |

`SettingsFontFragment`는 카드 콜백에서 `setFontsStyle()`(글꼴 서체 적용)과 `settingsViewModel.setFontSize(fontSizeSp)`을 부릅니다(`fragments/SettingsFontFragment.kt:182-185`).

### 2.3 sp 기준과 시스템 글자 크기

- 설정은 sp로 입력·표시·저장합니다. XML은 `TypedValue.COMPLEX_UNIT_SP`로, Compose `SimpleText`는 `TextUnit(fontSize, TextUnitType.Sp)`로 그립니다. 그래서 앱 글자는 설정한 sp 값에 기기 시스템 글자 크기(글꼴 배율)를 곱한 크기로 그려지고, 레이아웃에 직접 적은 sp 크기와 같은 배율로 함께 커집니다.
- 레이아웃에 직접 적은 `sp`(예: `basic_text_extra_small` 11sp, Compose `14.sp`)도 같은 배율을 따릅니다. 반면 `dp`로 적은 크기(`10dp`, `13dp` 등)와 Compose에서 `with(LocalDensity.current) { 10.dp.toSp().value }`처럼 dp를 sp로 바꿔 넘기는 고정 dp 크기(잠금 화면 16 / 14dp, `CustomElevatedSquareButton` 10 / 7dp)는 배율과 무관하게 dp 크기를 유지합니다.
- 설정 카드의 `±0.5 sp` 계산은 `FontSizeSpMath.normalizeSp(currentSp ± FONT_SIZE_SP_STEP)`로 sp 값을 바로 더하고 빼므로, px 변환에서 생기던 반올림 드리프트가 없습니다.

### 2.4 레거시 px 키와 지연 마이그레이션

`config.settingFontSizeSp` getter(`helper/Config.kt:144-157`)는 어느 진입점(액티비티, 알림, 위젯, 딥링크)에서 처음 읽든 그 자리에서 한 번 마이그레이션합니다.

1. `font_size_sp`가 있으면 → 범위로 clamp(`FontSizeSpMath.coerceSp`)해 돌려줍니다.
2. 없고 레거시 `font_size`(px)가 있으면 → `px / scaledDensity`를 `FontSizeSpMath.legacyPxToSp`로 0.5 sp 격자에 반올림하고 10.0–35.0 sp로 clamp한 뒤 `font_size_sp`에 저장하고 돌려줍니다. 레거시 `font_size` 키는 지우거나 덮어쓰지 않으므로 구버전 앱도 그대로 px 값을 읽습니다.
3. 둘 다 없으면 → `15.0F`를 기록하지 않고 돌려줍니다(첫 실행 기본값은 `FontUtils.checkFontSetting()`이 기록).

- `scaledDensity`는 `resources.displayMetrics.scaledDensity`(density × fontScale — `spToPixelFloatValue`의 역수)이고, 유한한 양수가 아니면 `density`, 그것도 아니면 `1`로 떨어집니다(`Config.kt:196-201`).
- setter는 `FontSizeSpMath.coerceSp(value)`를 `font_size_sp`에 저장합니다(`Config.kt:157`).
- **롤백 안전장치인 `config.settingFontSize`** (`Config.kt:128-133`): getter는 `font_size`가 있으면 그 px 값을, 없으면 `spToPixelFloatValue(settingFontSizeSp)`를 돌려줍니다. setter는 `font_size`에 px를 쓰고 `font_size_sp`를 제거해, 다음 `settingFontSizeSp` 읽기에서 새 px 값을 다시 마이그레이션하게 합니다. 현재 앱 코드에서 이 getter를 읽는 곳은 백업 export(`extensions/Context.kt:2049`) 하나뿐입니다.
- `FontSizeSpMath`(`helper/FontSizeSpMath.kt`)는 Android 타입 없이 `legacyPxToSp`, `normalizeSp`, `coerceSp`를 제공해 JVM 테스트 `app/src/test/java/me/blog/korn123/easydiary/helper/FontSizeSpMathTest.kt`로 검증하고, 계측 테스트 `app/src/androidTest/java/me/blog/korn123/easydiary/settings/FontSizePreferenceMigrationTest.kt`가 환경설정 마이그레이션(레거시 px → sp, 구백업 복원 후 재마이그레이션, 레거시 setter 시 `font_size_sp` 제거)을 확인합니다.

### 2.5 백업·복원 호환

- **내보내기:** `Context.preferenceToJsonString()`(`extensions/Context.kt:2026`, 글자 크기 항목 `:2048-2049`)이 `font_size_sp`(sp)와 레거시 `font_size`(px, 롤백용) 두 키를 모두 내보냅니다.
- **복원:** `Context.jsonStringToPreference()`(`extensions/Context.kt:2121`, 글자 크기 항목 `:2139-2143`)가 `Config.restoreFontSize(legacyPx, sp)`(`helper/Config.kt:168-189`)를 부릅니다.
  - 백업에 `font_size_sp`가 있으면 → 0.5 sp 격자로 반올림·clamp한 값을 저장하고, `font_size`는 백업 값이 있으면 그 값, 없으면 `sp × scaledDensity`(소수 첫째 자리)를 계산해 함께 저장합니다(구버전 다운그레이드 대비).
  - `font_size_sp`는 없고 레거시 `font_size`(구백업)만 있으면 → `font_size`에 그 px를 저장하고 `font_size_sp`를 제거합니다. 다음 `settingFontSizeSp` 읽기에서 업그레이드와 같은 환산으로 마이그레이션됩니다.
  - 둘 다 없으면 → 현재 설정을 그대로 둡니다.
- **다른 기기의 구백업은 근사값:** 구백업의 px는 백업한 기기의 density × fontScale로 계산된 값인데 백업에는 그 값이 저장되지 않습니다. 복원하는 기기의 `scaledDensity`로 나누므로 같은 해상도·글꼴 배율이면 정확하고, 예를 들어 density 3.0 → 2.75 기기에서는 약 −8% 달라집니다.
- **OS 자동 백업·기기 이전:** 구버전에서 넘어온 설정에는 `font_size`만 있어 같은 환산을 타고, 새 버전에서 넘어온 설정에는 `font_size_sp`가 있어 그 값이 이깁니다.

## 3. XML 적용 규칙: initTextSize

`Context.initTextSize(viewGroup, fontSizeSp = config.settingFontSizeSp)`(`extensions/Context.kt:1889-1940`)가 화면의 ViewGroup을 깊이 우선으로 돌며 TextView의 크기를 정합니다. XML 화면은 `EasyDiaryActivity.onResume()`(`activities/EasyDiaryActivity.kt:76`), `Fragment.updateFragmentUI()`(`extensions/Fragment.kt:24`), 목록 어댑터의 바인드와 화면별 `onResume`에서 이 함수를 부릅니다.

### 3.1 순회 규칙

| 만난 뷰 | 처리 |
| --- | --- |
| `FixedTextView`, `app:fontSizeRatio` 지정 (`xs`·`s`·`m`·`l`·`xl`) | `fontSizeSp × FONT_SIZE_RATIO_*` sp (`:1899-1909`) — [6.1](#61-정책-배율) |
| `FixedTextView`, `applyGlobalSize = true` (기본값, 비율 없음) | `fontSizeSp` sp (`:1907`; 기본값은 `views/FixedTextView.kt`) |
| `FixedTextView`, `applyGlobalSize = false`, 비율 없음 | 건드리지 않음 — 레이아웃·스타일의 크기가 고정으로 남음 ([7.2](#72-xml-고정-크기)) |
| `Button` | 건드리지 않음 (`:1911`) — 버튼은 레이아웃·테마 크기 유지 |
| `TextView`, `tag == "tabTitle"` | 건드리지 않음 (`:1914`) — `SymbolTabStrip` 탭이 스스로 `settingFontSizeSp × FONT_SIZE_RATIO_XS` sp을 적용 ([6.1](#61-정책-배율)) |
| `TextView`, 글자가 `dashboard_title` 문자열과 같음 | 건드리지 않음 (`:1915`) |
| `TextView`, `id == contentsLength` 또는 `locationLabel` | `fontSizeSp × FONT_SIZE_RATIO_S`(0.85) sp (`:1917-1920`) — [6.1](#61-정책-배율) |
| `TextView`, `id == symbolTextArrow` | `fontSizeSp × FONT_SIZE_RATIO_XS`(0.75) sp (`:1922-1925`) — 편집 화면 심벌 선택 줄의 `▼` 화살표 |
| `TextView`, `id == createdDate` | 건드리지 않음 (`:1927`) — 갤러리·포스트카드 날짜 스탬프 |
| 그 밖의 `TextView` (일반 `TextView`, `MyTextView`, `MyEditText`, `EditText` 포함) | `fontSizeSp` sp (`:1929-1931`) |
| `ViewGroup` | 자식으로 내려가 같은 규칙 반복 (`:1935-1937`) |

- 모든 `setTextSize`는 `TypedValue.COMPLEX_UNIT_SP`입니다.
- **`app:fontSizeRatio` 속성** (`res/values/attrs.xml:51`, `views/FixedTextView.kt:26,36-44`): `FixedTextView`에 두는 enum 속성으로, `app:fontSizeRatio="xs|s|m|l|xl"`은 각각 `FONT_SIZE_RATIO_*`를 가리킵니다. `Context.initTextSize`는 비율이 있는 뷰를 `fontSizeSp × fontSizeRatio` sp로 그리고(비율이 있으면 `applyGlobalSize`보다 우선), 비율이 없는 `FixedTextView`만 `applyGlobalSize`에 따라 설정 크기 또는 고정 크기로 그립니다. 스타일의 `<item name="fontSizeRatio">`로도 지정할 수 있습니다. 레이아웃의 `android:textSize`는 `initTextSize`가 돌기 전과 미리보기의 크기로 남습니다.
- `initTextSize`가 한 번 돈 뒤에는 일반 `TextView`·`MyTextView`에 레이아웃이 적어 둔 `android:textSize`가 `fontSizeSp`로 덮입니다. 예를 들어 메인 툴바 칩 `text_task_todo_chip`의 `12sp`(`layout/activity_diary_main.xml:50`, `layout-land/activity_diary_main.xml:50`)과 일정 다이얼로그의 `text_alarm_days` `16sp`(`layout/dialog_alarm.xml:41`; `fragments/SettingsScheduleFragment.kt`가 `initTextSize(root)`)는 설정 크기로 바뀝니다. XML에서 고정으로 남는 크기는 [7.2](#72-xml-고정-크기)의 확정 예외뿐입니다.

### 3.2 오프셋 보조 함수

- **`Context.updateTextSize(viewGroup, context, addSizeSp: Float)`** (`:1865-1887`): `settingFontSizeSp + addSizeSp` sp을 적용합니다. `Button`을 거르지 않고 모든 TextView에 더합니다. 호출부는 `PostcardActivity` 하나입니다 — 글자 크기 `SeekBar`의 `progress − 20`에 `POSTCARD_FONT_SIZE_STEP_SP`(0.5 sp)를 곱한 값을 `addFontSizeSp`로 두어(`activities/PostcardActivity.kt:164-165`) `max=40, progress=20`(`layout/activity_postcard.xml:47-48`)으로 40단계 = **±10.0 sp** 오프셋을 주고, `onResume`에서도 다시 적용합니다(`:204`).

## 4. Compose 적용 규칙: SimpleText

`SimpleText`(`presentation/components/SimpleText.kt:23-60` String, `:63-100` AnnotatedString)가 앱 Compose 글자의 기본입니다.

- `fontSize: Float = LocalContext.current.config.settingFontSizeSp` — **sp**를 받습니다(`:28,68`).
- `TextUnit(fontSize, TextUnitType.Sp)`로 그립니다(`:42,82`). `toDp().toSp()` 왕복 변환이 없어 기기 글꼴 배율이 그대로 반영됩니다.
- `lineHeight = textUnit.value × lineSpacingScaleFactor`(`:56,96`). 기본값은 `config.lineSpacingScaleFactor`(기본 1.0F, `helper/Config.kt:211-213`; 설정 범위 0.2–1.8, 0.1 단위, `FontSettingCard.kt:179-228`)이고, 태그 칩은 `lineSpacingScaleFactor = 1F`를 넘겨 카드 줄간격을 따르지 않습니다(`TagChip.kt:187`).
- `fontFamily` 기본값은 `FontUtils.getComposeFontFamily(context)`(미리보기 모드에서는 `null`), `fontWeight` 기본값 `FontWeight.Normal`, `alpha` 기본값 `1.0f`입니다.

`SimpleText`를 쓰지 않고 Material3 `Text`·`BasicTextField`를 직접 그리는 컴포넌트는 `fontSize`를 스스로 넘깁니다.

| 적용 방식 | 컴포넌트 (예) |
| --- | --- |
| `settingFontSizeSp`를 그대로 (파라미터 기본값 · Compose 상태 또는 `SimpleText` 기본값) | 설정 카드(`SwitchSettingCard`, `SimpleSettingCard`, `FontSettingCard`, `AlarmSettingCard`), `MainBottomSheet`(`:77`), `CollapsedBottomSheetButton`(`:42`), `TagFilterAllDialog` 본문, `TagManagementScreen`(`:84`), `MainSearchInput`(`:47`), `TreeComponent` 노드(`:352`), `CalendarContent.SelectedDateEventsSection`, `EasyDiaryAlertDialog` 본문, `CustomElevatedButton`(`Button.kt:60`), `TagChip`/`TagFilterBar`/`TagFilterAllDialog`(`TagChip.kt:133,224`, `TagFilterAllDialog.kt:86`), `LegacyDiaryItemCard`(`LegacyItemCard.kt:95`), `DDayCard` 제목(`:127,134`) |
| `settingFontSizeSp`에 5단계 비율 적용 | `FONT_SIZE_RATIO_*`([6장](#6-상대-배율-예외)) — 칩 S, 작은 툴바 제목 L·부제 S, 큰 툴바 제목 XL·부제 S, 심벌 탭 XS, 다이얼로그 제목·버튼 M, D-Day 부제 XS, 플로팅 검색 바 M, 트리 부제 S·디버그 상태 XS, 연속기록 카드 제목 L·월·요일 숫자 XS·규칙 칩·최장·상태 S, 캘린더 날짜·"+N"·일기 라벨 XS, 알람 태그 XS, 타임라인 필터 화살표 XS, 빈 목록 문구 M, 통계 차트 배율([6.2](#62-통계-차트-배율)) |
| 고정 sp·dp (확정 예외) | 잠금 화면 16dp / 14dp, 알람 대형 시각 44sp, 연속기록 카드 현재 숫자 ×1.6(상한 36sp), 태그 도넛 중앙 값 ×1.9([7.1](#71-compose-고정-크기)) |

**Compose 입력 필드:** 테두리형 Compose 입력 필드는 모두 `EasyDiaryOutlinedTextField`(`presentation/components/EasyDiaryOutlinedTextField.kt` — `TimelineFilterPanel`, `TagFilterAllDialog`, `TagPickerScreen`, `TagManagementScreen`, `CustomSymbolEditorScreen`, `DevComponents`의 export `Symbol Sequence` 필드)이고, 밑줄형 다이얼로그 필드는 `EasyDiaryTextField`(`presentation/components/EasyDiaryTextField.kt` — `DDayDialog`, `BackupPasswordDialogs`)입니다. 둘 다 입력 글자와 placeholder를 `config.settingFontSizeSp`(sp), 줄 간격 설정, 설정에서 고른 글꼴(`fontFamily` 기본값 `FontUtils.getComposeFontFamily(context)`, 미리보기 모드에서는 `null`)로 그리고, 호스트가 Compose 상태로 들고 있는 곳(`TagFilterAllDialog`, `TagManagementScreen`)에서는 `fontFamily`·`fontSize` 파라미터로 받습니다. 테두리형 필드는 최소 48dp(`고정 height`가 아닌 `heightIn`이라 큰 글꼴에서는 늘어남)이고, floating label이 있으면 라벨이 올라갈 자리를 위해 최소 56dp입니다. 메인 시트의 채움형 Material `TextField`(`MainSearchInput`)와 트리 뷰·개발자 콘솔이 함께 쓰는 플로팅 검색 바(`FloatingSearchBar`, `presentation/components/FloatingSearchBar.kt`)는 입력 글자와 라벨에 `settingFontSizeSp` × `FONT_SIZE_RATIO_M`·`fontFamily`를 적용하며 Material의 라벨 필드 높이 56dp를 그대로 유지합니다.

`fontSize`는 sp 단위라는 점에 주의합니다. `10.sp.toPx()`나 `16.dp.dpToPx()`처럼 px로 환산해 `SimpleText`에 넘기면 sp로 다시 해석되어 배율만큼 더 커집니다. 고정 dp 크기를 넘길 때는 `with(LocalDensity.current) { 16.dp.toSp().value }`처럼 dp를 sp로 바꿔 넘기고, 그 밖에는 `TextStyle(fontSize = 13.sp)`처럼 직접 sp를 적으면 [7.1](#71-compose-고정-크기)의 고정 크기가 됩니다.

## 5. 설정 변경의 즉시 반영

설정에서 크기를 바꾸면 `ctx.config.settingFontSizeSp = newSp`가 그 자리에서 저장됩니다(`FontSettingCard.kt:321,345`). 글자 크기 변경은 액티비티를 다시 만들지 않습니다(백업 복구가 `updatePreference`를 세워 `EasyDiaryActivity.onResume`에서 화면을 다시 여는 것과 다릅니다 — `extensions/Context.kt:2231`, `activities/EasyDiaryActivity.kt:70-71`). 각 화면은 다시 활성화될 때 새 값을 읽어 이미 그려 둔 글자에 반영합니다(이슈 #480).

### 5.1 Compose

- **설정 화면 안:** `SettingsViewModel.fontSize` StateFlow를 `SettingsFontFragment`가 `collectAsState()`로 읽어 `FontSize`·`LineSpacing` 등 카드에 넘깁니다(`fragments/SettingsFontFragment.kt:143-186`). − / +를 누르면 같은 카드의 제목·안내·`sp` 표시가 바로 새 값으로 다시 그려집니다.
- **메인 화면(`activities.DiaryMainActivity`, 런처 대상):** `mainFontSize`·`mainFontFamily`·`mainFontName`을 Compose 상태로 두고(`activities/DiaryMainActivity.kt:194-203`), `onResume()`이 부르는 `refreshMainFont()`(`:479-496`, 호출 `:542`)가 `config.settingFontSizeSp`와 비교해 달라졌으면 상태를 갱신하고 `diaryMainItemAdapter?.notifyDataSetChanged()`로 일기 카드를 다시 바인드합니다. 이 상태는 `MainBottomSheet(fontSize = mainFontSize)`(`:1192`)와 `CollapsedBottomSheetButton(fontSize = mainFontSize)`(`:1261`)로 내려가고, 다시 바인드된 카드는 `initTextSize`와 `TagChipFontState.update()`로 새 크기를 받습니다.
- **`TagChipFontState`** (`presentation/components/TagChip.kt:58-90`): 한 번만 `setContent`를 부르는 `ComposeView`의 칩 줄(`DiaryMainItemAdapter:163,405`, `DiaryDashboardItemAdapter:225-260`, `LegacyItemCard:355-365,424`, `DiaryReadingActivity:1171,1192,1595`)이 글꼴 이름·크기를 Compose 상태로 들고, 바인드·`onResume`마다 `update(context)`를 불러 값이 다를 때만 상태를 바꿉니다.
- **Compose 레이아웃 화면:** `CompactLayout`(`:123-132`, `:370-379`), `MediumLayout`(`:120-129`), `CalendarContent.SelectedDateEventsSection`(`:373-376`)이 `fontSize`·`fontFamily`를 Compose 상태로 두고 `LifecycleEventEffect(Lifecycle.Event.ON_RESUME)`에서 `config.settingFontSizeSp`를 다시 읽습니다. 이 값이 `MainBottomSheet`, `TagFilterBar`, `TagFilterAllDialog`, `LegacyDiaryItemCard`, `TagChip`으로 내려갑니다. 이 Compose 레이아웃은 `presentation.main.DiaryMainActivity`(`presentation/main/DiaryMainActivity.kt:136,164`)와 캘린더·개발용 화면이 씁니다.
- **Compose 다이얼로그:** PR #608에서 Compose로 옮긴 `presentation/settings/components/BackupPasswordDialogs.kt`(`BackupPasswordDialog`, `RecoveryPasswordDialog`)와 `presentation/dday/DDayDialog.kt`(`DDayDialog`)는 본문을 `SimpleText`로, 입력 필드를 `EasyDiaryTextField`(`presentation/components/EasyDiaryTextField.kt:81`에서 `config.settingFontSizeSp`를 sp로 읽음)로 그려 별도 `initTextSize` 없이 설정 글자 크기·줄 간격·글꼴을 따릅니다. `DDayDialog`의 날짜·시간·남은 날·남은 상세는 설정의 M · L · S 단계를 따릅니다([6.1](#61-정책-배율)).

### 5.2 XML

- **앱 공통:** `EasyDiaryActivity.onResume()`이 `getMainViewGroup()`(있으면 `R.id.main_holder`, 아니면 `R.id.compose_view`)에 `initTextSize`·`updateTextColors`·`updateAppViews`·`updateCardViewPolicy`를 부르고 `FontUtils.setFontsTypeface`로 서체까지 다시 겁니다(`activities/EasyDiaryActivity.kt:64-88`). `StatisticsActivity.applyUIConfig()`(`:173-186`)과 `CustomizationActivity`(`:60`)도 같은 순서로 직접 부릅니다.
- **프래그먼트·다이얼로그:** `Fragment.updateFragmentUI()`가 `initTextSize`를 부르고(`extensions/Fragment.kt:21-31`), 상세보기 `PlaceholderFragment`는 `onResume`의 `tagChipFontState.update()`와 `setFontsSize()`의 `initTextSize(rootView)`로 XML과 칩을 함께 갱신합니다(`activities/DiaryReadingActivity.kt:1190-1193`, `:1593-1596`). `Context.updateAlertDialog`는 메시지 레이아웃에 `initTextSize`를 부르고(`extensions/Context.kt:1438`), customView 다이얼로그는 호출부가 직접 부릅니다(`fragments/SettingsScheduleFragment.kt:548`, `fragments/SettingsLocalBackupFragment.kt:720`, `fragments/SettingsGMSBackupFragment.kt:933`).
- **`initTextSize`를 부르지 않던 다이얼로그·팝업:** 이제 설정을 따릅니다 — `ColorPickerDialog`·`LineColorPickerDialog`는 `setupDialogStuff` 콜백에서 `initTextSize(root)`를 부르고(`dialogs/ColorPickerDialog.kt:168-172`, `dialogs/LineColorPickerDialog.kt:97-102`), `WhatsNewDialog`는 본문 M·안내 S를 직접 지정합니다(`dialogs/WhatsNewDialog.kt`). `setupDialogStuff`의 커스텀 제목(`dialog_title.xml`)과 `openFeelingSymbolDialog`의 검색 필드(`dialog_feeling_pager.xml`)는 M을 직접 지정합니다(`extensions/Activity.kt:1249-1255`, `:734-739`). 옵션 메뉴(`popup_menu_main`·`popup_menu_read`·`popup_menu_statistics`)는 메뉴를 열 때마다 `DiaryMainActivity.openCustomOptionMenu()`·`StatisticsActivity.openCustomOptionMenu()`·`DiaryReadingActivity.createCustomOptionMenu()`가 `initTextSize(root)`를 부르고, `popup_encryption`은 `DiaryReadingActivity`가 팝업을 만들 때 `initTextSize(root)`를 부릅니다(`activities/DiaryReadingActivity.kt:536-540`, 옵션 메뉴는 `:938` · `activities/DiaryMainActivity.kt:988` · `activities/StatisticsActivity.kt:107`).
- **목록 카드:** `DiaryMainItemAdapter.bindTo`(`:223-225`), `DiaryDashboardItemAdapter.bindData`(`:83-85`), `TimelineItemAdapter`(`:92`), `DiaryCalendarItemAdapter`(`:88`), `TimelineItemCard`(`:89`), `LegacyDiaryItemCard`(`LegacyItemCard.kt:136` — 부모 Compose 상태의 `fontSize`를 넘김)가 바인드마다, `DiaryReadingActivity`의 암호 해제 등 내용이 바뀌는 시점에 다시 적용합니다.
- `DiaryMainActivity`는 메인 목록 카드를 다시 바인드할 때 `applyMarkDownPolicy`도 다시 불러(`DiaryMainItemAdapter.kt:265`) 본문 Markdown의 코드 크기까지 새 설정으로 맞춥니다.

## 6. 상대 배율 예외

전역 설정에 배율을 곱하거나 오프셋을 더하는 자리는 아래 목록이 전부입니다. 배율은 다섯 단계 공용 상수 가운데 하나이고, 오프셋만 따로 남습니다. 곱한 결과는 모두 sp 단위로 `SimpleText`·`setTextSize(COMPLEX_UNIT_SP, …)`에 들어갑니다.

### 6.1 정책 배율

`helper/Constants.kt:654-669`의 다섯 상수가 앱의 모든 상대 배율입니다(이슈 #615, PR #617). 15 sp 기준 환산값은 참고용이며 실제 크기는 항상 현재 설정값 × 배율로 계산합니다. 예전에 파일마다 흩어져 있던 `CHIP_FONT_SIZE_RATIO`·`TAB_TEXT_SIZE_RATIO`·`SUB_TEXT_SIZE_RATIO`·`TITLE_FONT_SIZE_SCALE`·`BUTTON_FONT_SIZE_SCALE`과 인라인 배율은 모두 이 다섯 상수로 옮겼습니다.

| 단계 | 상수 | 배율 | 15 sp 기준 | 적용 대상 |
| --- | --- | --- | --- | --- |
| XS | `FONT_SIZE_RATIO_XS` | ×0.75 | 11.25 sp | 배지·캡션: 심벌 선택 탭(`SymbolTabStrip.kt:125`), D-Day 카드 날짜·남은 날(`DDayCard.kt:130-131`), 캘린더 날짜 숫자·"+N"·일기 라벨(`CalendarContent.kt:187,194`), 연속기록 카드 월·요일 숫자(`WritingStreakCard.kt:297-298`), 알람 태그(`AlarmSettingCard.kt:123`), 타임라인 필터 화살표(`TimelineFilterPanel.kt:402`), 트리 디버그 상태 줄(`TreeComponent.kt:503`), 편집 화면 `symbolTextArrow`(`Context.kt:1924`), 차트 축·범례·툴팁([6.2](#62-통계-차트-배율)), Markwon H6, XML `fontSizeRatio="xs"`(D-Day 배지·백업 시각·하단 툴바 배지) |
| S | `FONT_SIZE_RATIO_S` | ×0.85 | 12.75 sp | 칩·보조·코드: `TagChip`과 XML `contentsLength`·`locationLabel` 칩(`TagChip.kt:139`, `Context.kt:1919`), 작은 툴바·큰 툴바 부제(`TopAppBar.kt:103,205`), 트리 노드 부제(`TreeComponent.kt:493`), 연속기록 카드 규칙 칩·최장(상한 18 sp)·상태(상한 16 sp)(`WritingStreakCard.kt:132,145,212,515-516`), D-Day 다이얼로그 남은 상세(`DDayDialog.kt:97`), 차트 이름·개수·퍼센트([6.2](#62-통계-차트-배율)), Markwon 코드·H5, XML `fontSizeRatio="s"`(대시보드 설명·랭킹 표식·배지) |
| M | `FONT_SIZE_RATIO_M` | ×1.00 | 15.00 sp | 본문·기본: 다이얼로그 제목·버튼(`EasyDiaryAlertDialog.kt:116,224`), `DDayCard` ADD 라벨, `DDayCardFlow` 펼침·접기(`DDayCardFlow.kt:53`), `DDayDialog` 날짜·시간(`DDayDialog.kt:95`), 빈 목록 문구(`TimelineScreen.kt:158`, `TreeComponent.kt:201`), 차트 요약·셀 라벨([6.2](#62-통계-차트-배율)), Markwon H3·H4, XML `fontSizeRatio="m"`(대시보드 제목·부제, 옵션 메뉴) |
| L | `FONT_SIZE_RATIO_L` | ×1.15 | 17.25 sp | 카드·작은 툴바 제목: 작은 툴바 제목(`TopAppBar.kt:81`), `DDayDialog` 남은 날(`DDayDialog.kt:96`), 연속기록 카드 제목(`WritingStreakCard.kt:97`), 대시보드 카드 제목(기존 17 sp, XML `fontSizeRatio="l"`), Markwon H2 |
| XL | `FONT_SIZE_RATIO_XL` | ×1.30 | 19.50 sp | 큰 제목: 큰 툴바 제목(`TopAppBar.kt:183`), 포스트카드 뷰어·갤러리 펼침 제목(`PostcardViewerActivity.kt`, `GalleryActivity.kt` — `CollapsingTextAppearance.Inverse` 25 sp), `popup_encryption` 제목·키패드(20·23 sp, XML `fontSizeRatio="xl"`), Markwon H1 |

- Compose는 `SimpleText(fontSize = config.settingFontSizeSp * FONT_SIZE_RATIO_*)`로, XML은 `Context.initTextSize`가 `fontSizeSp * it.fontSizeRatio` sp로 그립니다(`extensions/Context.kt:1899-1909`).
- XML의 비율은 `views/FixedTextView.kt:26`의 `fontSizeRatio`가 `res/values/attrs.xml:51`의 `app:fontSizeRatio`(enum `xs`·`s`·`m`·`l`·`xl`)를 읽어 정합니다. 스타일(`styles.xml`의 `text_number_button`·`text_dashboard_ranking`·`text_dashboard_description`·`text_popup_menu_item`·`text_dashboard_summary_sub_title`)에도 쓸 수 있고, 레이아웃의 `android:textSize`는 `initTextSize`가 돌기 전과 미리보기의 크기로 남습니다.
- 5단계 값으로 조정된 기존 배율: 심벌 탭 0.7 → XS 0.75, D-Day 부제 0.70 → XS, 작은 툴바 제목 1.1 → L 1.15, 큰 툴바 제목 1.2·1.3 → XL 1.30, 툴바 부제·연속기록 상태 0.9 → S 0.85, 트리 부제 0.8 → S 0.85, 통계 차트 4종([6.2](#62-통계-차트-배율)), Markwon H1–H6.
- **오프셋 예외 — 포스트카드 글자 크기 슬라이더:** `addFontSizeSp = (progress − 20) × POSTCARD_FONT_SIZE_STEP_SP`(0.5 sp)로 `settingFontSizeSp + addFontSizeSp`를 적용합니다(±10.0 sp, 40단계 — `PostcardActivity.kt:164-165,204,307`, `activity_postcard.xml:47-48`, `Context.updateTextSize`). 확정 예외로 유지합니다.

### 6.2 통계 차트 배율

네 통계 차트는 모두 `labelFontSize = config.settingFontSizeSp`(sp)에서 출발해 요소마다 5단계 상수를 곱합니다(`SymbolUsageChart.kt:85`, `TagTopTenChart.kt:103`, `WeightLineChart.kt:110`, `WritingTimeChart.kt:122`). px로 주어지는 상한(플롯 폭, 도넛 구멍 크기 등)은 `toSp()`로 sp로 바꾼 뒤 sp 배율과 비교합니다. 파일마다 따로 두던 `private const` 배율은 없어졌고, 확정 예외 `CENTER_VALUE_FONT_SCALE`(×1.9)과 하한 `SEGMENT_FONT_SCALE_MIN`(0.6)만 남았습니다.

| 차트 | 요소 | 배율 | 정의처 |
| --- | --- | --- | --- |
| `WritingTimeChart` | 요일 구간 셀의 라벨 · 범위 · 개수 · 퍼센트 | M · XS · S · XS, 여기에 셀 높이 맞춤 배율 `segmentFontScale` 0.6–1.0을 한 번 더 곱함 | `WritingTimeChart.kt:465-521,591,1161` |
| `WritingTimeChart` | 요약 · 전체 합계 | M · S(자리가 좁으면 `room / slotWidth`로 축소) | `WritingTimeChart.kt:624-683` |
| `WritingTimeChart` | 축 라벨 | XS, 폭 ÷ 12를 넘지 않게 제한 | `WritingTimeChart.kt:752` |
| `TagTopTenChart` | 도넛 가운데 값 · 이름 · 캡션 | ×1.9(예외) · M · XS, 도넛 구멍 크기의 0.30 · 0.13 · 0.11을 넘지 않게 제한 | `TagTopTenChart.kt:482-485,816` |
| `TagTopTenChart` | 전체 범례의 이름 · 개수 · 퍼센트 | M(`labelFontSize` 그대로) · M · S | `TagTopTenChart.kt:590-613` |
| `TagTopTenChart` | 축약 칩의 이름 · 개수 · 퍼센트 | S · S · XS | `TagTopTenChart.kt:707-726` |
| `SymbolUsageChart` | 순위 숫자 · 더 보기 줄 | S · S | `SymbolUsageChart.kt:271,323` |
| `WeightLineChart` | 축 라벨 · 값 · 범례 · 툴팁 | XS(폭 ÷ 9 상한) · XS · XS · XS | `WeightLineChart.kt:240,297,332,530-535` |

## 7. 고정 글자 크기

전역 설정을 따르지 않고 sp·dp·px을 고정하는 자리입니다. 이슈 #615의 5단계 비율화(PR #617 · #618 · #619) 뒤에는 아래 확정 예외만 남습니다. 고정 sp 크기는 시스템 글자 크기(글꼴 배율)를 전역 설정과 똑같이 따릅니다. 고정 dp 크기는 `with(LocalDensity.current) { N.dp.toSp().value }`처럼 dp를 sp로 바꿔 넘기므로 기기 배율과 무관하게 dp 크기를 유지합니다.

### 7.1 Compose 고정 크기

| 컴포넌트 | 정의처 | 크기 | 비고 |
| --- | --- | --- | --- |
| `AlarmSettingCard` 알람 시각 | `AlarmSettingCard.kt:155-156` | 44 sp | 확정 예외. 알람 태그는 XS([6.1](#61-정책-배율)) |
| `WritingStreakCard` 현재 연속기록 숫자 | `WritingStreakCard.kt:124,514` | ×1.6, 상한 36 sp | 확정 예외 |
| `TagTopTenChart` 도넛 중앙 값 | `TagTopTenChart.kt:483,816` | ×1.9, 구멍 크기 상한 | 확정 예외 |
| `PinLockScreen` 안내 · 자리 · 키패드 | `PinLockScreen.kt` | 16 dp | `with(LocalDensity.current) { 16.dp.toSp().value }` — 확정 예외 |
| `FingerprintLockScreen` 안내 · PIN 변경 | `FingerprintLockScreen.kt` | 16 · 14 dp | 같은 방식 — 확정 예외 |
| `CustomElevatedSquareButton` 라벨 · 배지 | `Button.kt:143,157` | 10 · 7 dp | 같은 방식 — 확정 예외. 아이콘은 `iconSize: Dp = 24.dp` 등 dp 유지 |

### 7.2 XML 고정 크기

XML에서 설정을 따르지 않고 남는 크기는 확정 예외와 `Button`·RemoteViews 위젯뿐입니다. `FixedTextView`의 `app:applyGlobalSize="false"`는 이제 "설정 크기를 그대로 쓰지 않는다"는 뜻이고, 여기에 `app:fontSizeRatio`(xs·s·m·l·xl)를 주면 `initTextSize`가 그 단계로 그리고 [6.1](#61-정책-배율)의 비율로 들어갑니다. 비율을 주지 않은 `applyGlobalSize="false"` 뷰만 레이아웃 크기를 지킵니다.

| 갈래 | 대상 · 값 | 정의처 |
| --- | --- | --- |
| 확정 예외 — 잠금 화면 | 잠금 화면 키패드 dp(Compose) | [7.1](#71-compose-고정-크기) |
| 확정 예외 — 알람 시계 | `dialog_alarm.xml:31` `text_alarm_time` 44 sp | `applyGlobalSize="false"`, 비율 없음 |
| 확정 예외 — 날짜 스탬프 | `createdDate` (`item_post_card.xml:36`, `item_gallery.xml:30` — 레이아웃에 크기 없음, TextView 기본 14 sp이고 기기 배율을 따름), `GalleryAdapter`·`PostcardAdapter`의 `timeStampView` 10 dp | [3.1](#31-순회-규칙) 건너뛰는 id |
| 확정 예외 — 위젯 | `widget_item_diary_main.xml` 16 · 13 · 11 sp(`@dimen/widget_text_title`·`_body`·`_meta`), `widget_diary_main.xml`·`layout-v29/widget_diary_main.xml` 16 sp(`bigger_text_size`) | RemoteViews — [7.3](#73-위젯페이지-표시내보내기) |
| 확정 예외 — 기타 | `PostcardActivity` 글자 크기 슬라이더(±10.0 sp 오프셋), `DiaryPdfExporter` pt 고정 | [6.1](#61-정책-배율) · [7.3](#73-위젯페이지-표시내보내기) |
| `Button` | `Button`의 `android:textSize`(테마·레이아웃 크기), 예: `popup_encryption.xml`의 `decMode` 라디오 버튼 | [3.1](#31-순회-규칙) `is Button -> {}` |

- 레이아웃에 적힌 `android:textSize`는 `initTextSize`가 돌기 전과 미리보기의 크기일 뿐입니다. 예를 들어 D-Day 배지 `text_d_day_count`의 `@dimen/basic_text_extra_small`(11 sp)은 `app:fontSizeRatio="xs"`로 15 sp 설정에서 11.25 sp가 되고, 대시보드 카드 제목의 `basic_text_large`(17 sp)는 `fontSizeRatio="l"`로 17.25 sp가 됩니다.
- `applyGlobalSize="false"` 뷰의 비율은 15 sp 설정에서 이전 고정 크기와 가장 가까운 단계로 잡았습니다 — 17 sp → L, 15 sp → M, 13 sp → S, 11 sp → XS. 그래서 대부분의 레이아웃은 15 sp 설정에서 거의 같은 크기로 보이고, 설정을 바꾸면 함께 커지거나 작아집니다.
- `initTextSize`를 부르지 않던 다이얼로그·팝업도 이제 설정을 읽습니다 — `setupDialogStuff` 제목(M), `WhatsNewDialog` 본문 M·안내 S, `ColorPickerDialog`와 `LineColorPickerDialog`는 `initTextSize(root)`(M), `popup_encryption`은 `initTextSize(root)`(제목·키패드 XL, 안내·패스 표시 M), `openFeelingSymbolDialog` 검색 필드 M.
- `activity_postcard_viewer.xml`·`activity_gallery.xml`의 펼침 제목은 `CollapsingTextAppearance.Inverse`(25 sp) 대신 `PostcardViewerActivity.applyHeaderColors()`·`GalleryActivity.applyHeaderColors()`가 `CollapsingToolbarLayout.setExpandedTitleTextSize`로 XL을 px로 넣습니다(`spToPixelFloatValue(config.settingFontSizeSp * FONT_SIZE_RATIO_XL)`).

### 7.3 위젯·페이지 표시·내보내기

- **홈 화면 위젯:** `DiaryMainWidgetFactory`의 `widget_item_diary_main.xml`이 16 · 13 · 11 sp 고정(`res/values/dimens.xml`의 `widget_text_title`·`_body`·`_meta`), 빈 목록 위젯 `widget_diary_main.xml`이 16 sp 고정입니다. 위젯은 앱 프로세스의 `initTextSize`를 타지 않습니다.
- **갤러리·포스트카드 날짜 스탬프:** `createdDate`는 `initTextSize`가 건너뛰어 TextView 기본 크기로 남고, `GalleryAdapter.kt:91`·`PostcardAdapter.kt:77`의 `timeStampView`는 `dpToPixelFloatValue(10F)` 10 dp 고정입니다.
- **빠른 스크롤 말풍선:** `FastScrollRecyclerView`의 기본 글자 크기는 32 sp(`views/FastScrollRecyclerView.kt:82,555`)이고 `fastScrollPopupTextSize` 속성으로 바꿀 수 있습니다.
- **페이지 표시 말풍선:** `FigureIndicatorView`는 호출부가 넘긴 `spToPixelFloatValue(12F)` 12 sp 고정(`BannerViewPager.kt:43`, `DiaryFragment.kt:113`, `PhotoHighlightFragment.kt:124`)입니다.
- **PDF 내보내기:** `DiaryPdfExporter`는 설정과 무관하게 pt 고정 — 본문 12 · 제목 17 · 메타 9.5 · 꼬리말 8(`utils/DiaryPdfExporter.kt:36-41`).
- **알림:** 실제 알림은 시스템 알림 레이아웃을 씁니다. `partial_notification.xml`(10 sp)·`partial_notification_contents.xml`(13 sp)는 개발 화면 `BaseDevActivity.kt:323-345`의 미리보기용입니다.

## 8. Markdown(Markwon) 글자 크기

`config.enableMarkdown`이 켜져 있으면 일기 본문(메인 목록 카드, 대시보드 카드, 타임라인, 캘린더, 읽기 화면, 포스트카드)은 `Context.applyMarkDownPolicy(contentsView, contents, ...)`(`extensions/Context.kt:2703`)가 Markwon 4.6.2(`gradle/libs.versions.toml:45`)로 그립니다. 크기를 정하는 곳은 이 함수 안의 `codeBlockTheme` 플러그인(`:2738-2762`) 하나와, 호출 전에 TextView에 적용된 `fontSizeSp` sp입니다.

### 8.1 제목 배율

| 제목 | 단계 · 배율 | 15 sp 설정 기준 | Markwon 기본값 |
| --- | --- | --- | --- |
| H1 `#` | XL · `FONT_SIZE_RATIO_XL` 1.30 | 19.5 sp | 2.0 |
| H2 `##` | L · `FONT_SIZE_RATIO_L` 1.15 | 17.25 sp | 1.5 |
| H3 `###` | M · `FONT_SIZE_RATIO_M` 1.00 | 15.0 sp | 1.17 |
| H4 `####` | M · `FONT_SIZE_RATIO_M` 1.00 | 15.0 sp | 1.0 |
| H5 `#####` | S · `FONT_SIZE_RATIO_S` 0.85 | 12.75 sp | 0.83 |
| H6 `######` | XS · `FONT_SIZE_RATIO_XS` 0.75 | 11.25 sp | 0.67 |

- `headingTextSizeMultipliers(floatArrayOf(FONT_SIZE_RATIO_XL, FONT_SIZE_RATIO_L, FONT_SIZE_RATIO_M, FONT_SIZE_RATIO_M, FONT_SIZE_RATIO_S, FONT_SIZE_RATIO_XS))`(`extensions/Context.kt:2743-2753`)가 Markwon 기본값(HTML 명세 비율 2.0 / 1.5 / 1.17 / 1.0 / 0.83 / 0.67)을 대신합니다. 앱은 5단계 공용 상수를 그대로 씁니다.
- Markwon의 `HeadingSpan`은 그릴 때마다 TextView의 현재 글자 크기에 이 배율을 곱합니다(`MarkwonTheme.applyHeadingTextStyle`: `paint.setTextSize(paint.getTextSize() * multiplier)`). 그래서 제목은 TextView에 적용된 `fontSizeSp` sp를 그대로 상속하고, 시스템 글자 크기(글꼴 배율)도 함께 따릅니다.
- 제목 서체는 지정하지 않아 fake bold로 그립니다(`headingTypeface`를 넘기지 않음).
- `headingBreakHeight(0)`(`:2754`)이 Markwon 기본값 1dp로 H1·H2 아래에 그려지던 구분선을 없앱니다.

### 8.2 코드 크기

- `codeTextSizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, config.settingFontSizeSp * FONT_SIZE_RATIO_S, resources.displayMetrics).toInt()`(`:2736-2741`)를 한 번 계산해 코드 블록 `codeBlockTextSize(codeTextSizePx)`(`:2755`)과 인라인 코드 `codeTextSize(codeTextSizePx)`(`:2761`)에 같이 씁니다. 설정 sp의 85%(S)를 sp 단위로 환산한 뒤 `.toInt()`로 소수점을 버린 **px 정수**입니다. 15 sp 설정, density 3배·fontScale 1.0이면 12.75 sp → 38 px이고, fontScale 1.3이면 16.575 sp → 49 px로 시스템 배율을 함께 탑니다.
- 코드 서체는 `FontUtils.getCommonTypeface(...)`로 앱 글꼴을 씁니다(모노스페이스 아님, `:2760`). 인라인 코드 글자색 `Color.BLACK` · 배경 `0x9FFFCC80`(`:2759,2761`), 코드 블록 글자색 `config.textColor` · 배경 `config.backgroundColor.darkenColor()`(`:2757,2758`).
- 코드 스팬들은 Markwon의 `CodeSpan`·`CodeBlockSpan`이 `paint.setTextSize(codeTextSize)`로 이 px 절대값을 넣습니다. 그래서 제목과 달리 TextView 크기를 나중에 바꿔도 따라오지 않고, `applyMarkDownPolicy`가 Markwon을 다시 빌드할 때(목록 카드 재바인드, 읽기 화면 내용을 다시 넣을 때) 새 `config.settingFontSizeSp`로 계산됩니다.

### 8.3 상속과 적용 순서

- **본문·표·인용·목록·링크:** Markwon의 표 플러그인(`:2777-2792`: 테두리 1dp, 셀 패딩 6dp, 머리행 배경 primary 50/255), 인용, 목록 불릿, 링크는 글자 크기를 정하지 않고 TextView의 크기를 그대로 씁니다 → `initTextSize`가 정한 `fontSizeSp` sp.
- **제목:** 상대 배율이라 `applyMarkDownPolicy`와 `initTextSize`의 순서와 무관하게 TextView의 최종 크기를 따릅니다. `DiaryMainItemAdapter`·`DiaryDashboardItemAdapter`는 `initTextSize` 뒤에, `TimelineItemAdapter`·`DiaryCalendarItemAdapter`는 앞에 `applyMarkDownPolicy`를 부르지만 결과는 같습니다.
- **코드:** 적용 시점의 `config.settingFontSizeSp`를 굳혀 쓰므로 순서와 재적용에 민감합니다. 읽기 화면은 `onResume`에서 `initTextSize(rootView)`만 다시 불러(`DiaryReadingActivity.kt:1596`) 제목은 즉시 새 크기가 되지만, 코드 크기는 `storedContents`가 달라져 `applyMarkDownPolicy`가 다시 돌 때 새 값으로 바뀝니다.
- `isRecyclerItem = true`(목록 카드) 경로도 같은 `codeBlockTheme`를 쓰고 이동·링크 플러그인만 다릅니다(`:2794-2826`).

### 8.4 그 밖의 Markwon 사용처

일기 본문 밖에서 Markwon을 쓰는 두 곳은 `codeBlockTheme`를 쓰지 않고 Markwon 기본값으로 그립니다.

- **설정 매뉴얼 뷰어 `MarkDownViewerScreen`** (`presentation/markdown/components/MarkDownViewerScreen.kt:143-170`): plain `TextView`에 `setTextSize`를 하지 않아 Android 기본 14 sp(기기 글꼴 배율 적용)이고, `Markwon.builder(...)`에 테마를 넘기지 않아 제목은 Markwon 기본 배율(2.0 / 1.5 / 1.17 / 1.0 / 0.83 / 0.67), 코드는 기본 비율(0.87)입니다. 앱 글꼴·글자 크기 설정을 따르지 않습니다. `MarkDownViewerActivity`(`presentation/markdown/MarkDownViewerActivity.kt`)가 설정 매뉴얼과 FAQ·약관 문서를 엽니다.
- **홈 위젯 `DiaryMainWidgetFactory.mMarkwon`** (`widgets/DiaryMainWidgetFactory.kt:49-77`): 기본 테마에 굵게·기울임·목록 불릿 스팬만 지정합니다. 위젯 TextView의 고정 크기(16 · 13 · 11 sp) 위에 Markwon 기본 제목 배율이 적용됩니다.
- `Context.parsedMarkdownString`(`extensions/Context.kt:3011`)은 테마 없는 기본 Markwon으로 문자열을 변환하며 기준 커밋에서 호출하는 곳이 없습니다.

## 9. 새 UI 글자 크기 규칙

- **설정을 따르는 것이 기본입니다.** Compose는 `SimpleText`를 쓰거나 `fontSize`에 `config.settingFontSizeSp`(sp)를 넘기고, 그 값을 Compose 상태로 들고 `ON_RESUME`에 다시 읽게 합니다. sp는 `TextUnit(sp, Sp)` 또는 `.sp`로 넘기고 px로 환산하지 않습니다.
- **기준에서 벗어난 크기는 5단계 비율 상수 가운데 하나만 씁니다.** `FONT_SIZE_RATIO_XS`·`S`·`M`·`L`·`XL`(`helper/Constants.kt:654-669`)을 `config.settingFontSizeSp`에 곱합니다. 새 배율 숫자를 만들지 말고, 다섯 단계로 표현할 수 없는 예외만 [6장](#6-상대-배율-예외)에 이유와 함께 적습니다.
- **XML은 `FixedTextView`나 일반 `TextView`를 쓰고**, 화면을 여는 순간과 `onResume`에서 `initTextSize(root)`가 돌게 합니다. 레이아웃에 적어 둔 고정 크기를 비율로 바꾸려면 `FixedTextView`에 `app:applyGlobalSize="false"`와 `app:fontSizeRatio="xs|s|m|l|xl"`을 줍니다(스타일에도 쓸 수 있음). `initTextSize`가 닿지 않는 다이얼로그 레이아웃은 호출부에서 `initTextSize(root)`를 부르거나 `setTextSize(COMPLEX_UNIT_SP, config.settingFontSizeSp * FONT_SIZE_RATIO_*)`를 직접 지정합니다.
- **비율이 없는 `applyGlobalSize = false`·고정 크기를 쓸 때는 이유를 주석 한 줄로 남기고** [7장](#7-고정-글자-크기)에 추가합니다. 고정 크기의 단위는 의도로 고릅니다 — `sp`는 시스템 글자 크기(글꼴 배율)를 타고, `dp`는 타지 않으므로 Compose에서 고정 dp는 `with(LocalDensity.current) { N.dp.toSp().value }`로 넘깁니다.
- **Markdown 크기 규칙은 `applyMarkDownPolicy`의 `codeBlockTheme` 한 곳**에서 고치고 [8장](#8-markdownmarkwon-글자-크기)을 함께 고칩니다. 제목 배율은 5단계 상수(XL / L / M / M / S / XS)를 씁니다.
- **저장 값은 10.0 – 35.0 sp 범위**를 지키도록 새 진입점도 `FontSizeSpMath.normalizeSp`(0.5 sp 격자) 또는 `coerceSp`와 `config.settingFontSizeSp`를 거치게 합니다. 레거시 `config.settingFontSize`(px)를 새로 읽지 않습니다.

## 10. 보류 목록

아래는 당장 고치지 않고 현행 유지·보류로 둔 항목입니다. 필요해지면 별도 이슈로 다룹니다.

- **레이아웃에 보이지만 덮이는 크기:** `text_task_todo_chip` 12 sp(`activity_diary_main.xml:50`·land), `dialog_alarm.xml` `text_alarm_days` 16 sp(`:50`)은 `initTextSize`가 도는 순간 M(`fontSizeSp`)이 됩니다. 레이아웃만 보면 고정 크기로 오해하기 쉽습니다.
- **`Context.updateTextSize`의 버튼:** `updateTextSize`는 `Button`을 거르지 않고 모든 글자에 같은 sp을 더합니다(`:1865-1887`).
- **백업에 남은 설정 키:** 레거시 `Config.settingFontSize` getter는 백업 export(`Context.kt:2049`)에서만 읽힙니다.
- **확정 예외로 남긴 크기:** `AlarmSettingCard` 시각 44 sp(`AlarmSettingCard.kt:156`), `WritingStreakCard` 현재 숫자 ×1.6·상한 36 sp(`:124,514`), `TagTopTenChart` 도넛 중앙 값 ×1.9(`:483,816`), 잠금 화면 16 dp / 14 dp(`PinLockScreen.kt`, `FingerprintLockScreen.kt`, `Button.kt:143,157`)은 [7장](#7-고정-글자-크기)의 확정 예외입니다.
- **비율화 대상 밖으로 남긴 크기:** 심벌 선택 검색 결과 타일의 이름 `item_weather.xml` 12 dp, 설정 진행 메시지 `fragment_settings_progress.xml` 15 dp, 개발용 알림 미리보기 `partial_notification.xml` 10 sp·`partial_notification_contents.xml` 13 sp는 이번 5단계 비율화에서 다루지 않았습니다.
- **Markwon 기본값을 쓰는 매뉴얼 뷰어·위젯:** `MarkDownViewerScreen`은 앱 글꼴·크기 설정을 따르지 않고(Android 기본 14 sp, Markwon 기본 제목 배율 2.0 / 1.5 / 1.17), 위젯 Markwon도 기본 제목 배율을 씁니다.
- **내보내기·빠른 스크롤·페이지 표시:** `DiaryPdfExporter`는 pt 고정(12 / 17 / 9.5 / 8, `:36-41`), 빠른 스크롤 말풍선은 32 sp 기본(`FastScrollRecyclerView.kt:82,555`), `FigureIndicatorView` 페이지 표시는 12 sp 고정입니다(`FigureIndicatorView.kt:58`).
