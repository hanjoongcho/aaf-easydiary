# 이너카드 · 칩 UI 정책

[English](inner-card-policy.en.md) · **한국어**

이 문서는 카드 **안쪽**에 배치하는 컴포넌트, 곧 이너카드와 칩의 UI 규칙을 정하는 정본(SSOT)입니다. 배경·그림자·모서리·보더·리플을 어떤 토큰으로 그리는지, 클릭 가능한 요소와 정보 전용 요소를 어떻게 구분하는지, 선택된 요소를 어떤 방식으로 강조하는지를 기록합니다. 출발점은 대시보드 내부 카드를 평평한 primary 틴트로 통일한 이슈 #454와 클릭 가능한 내부 카드에만 1dp 보더를 준 이슈 #488이고, PR #573에서 연결 일기 이너카드·태그 칩·위치/글자수 칩에 같은 규칙을 적용했으며, PR #574에서 `MainBottomSheet` 모서리·`AlarmCard` 알람 태그·설정 카드 클릭과 elevation을 정리했고, PR #575에서 바깥 카드 그림자 `2dp`·XML 메인·타임라인 리플·`CustomCircleIconButton` 리플 대비·칩 글꼴 규칙(전역 글자 크기의 85%·즉시 반영)·칩 색상 `config.textColor` 통일을 정리했습니다.

- **기준 커밋:** `develop` @ `13fff63d1` (PR #573·PR #574 머지 이후)
- **정의 파일:** `app/src/main/java/me/blog/korn123/easydiary/helper/DashboardInnerCardStyle.kt`, `app/src/main/java/me/blog/korn123/easydiary/views/FixedCardView.kt`, `app/src/main/java/me/blog/korn123/easydiary/helper/Constants.kt`(`FONT_SIZE_RATIO_S = 0.85F`), `app/src/main/java/me/blog/korn123/easydiary/extensions/Context.kt`(`updateTextColors()`의 칩 색상 처리), `app/src/main/res/values/styles.xml`(`card_dashboard_inner_tint`·`card_dashboard_inner`), `app/src/main/res/values/attrs.xml`(`dashboardInnerCardBorder`), `app/src/main/res/values/dimens.xml`(`dashboard_card_radius_inner`)
- **같이 보는 문서:** [아키텍처](../architecture.ko.md), [이슈 #572 현황 조사](https://github.com/hanjoongcho/aaf-easydiary/issues/572)

## 목차

- [1. 적용 범위](#1-적용-범위)
- [2. 핵심 토큰 (A안)](#2-핵심-토큰-a안)
- [3. 선택 상태 강조 규칙](#3-선택-상태-강조-규칙)
  - [3.1 기본 정책: WritingTimeChart](#31-기본-정책-writingtimechart)
  - [3.2 예외 케이스](#32-예외-케이스)
  - [3.3 범위 밖 참고: CalendarContent](#33-범위-밖-참고-calendarcontent)
- [4. 합의한 예외](#4-합의한-예외)
- [5. XML 적용 규칙](#5-xml-적용-규칙)
- [6. 적용된 컴포넌트](#6-적용된-컴포넌트)
  - [6.1 Compose 컴포넌트](#61-compose-컴포넌트)
  - [6.2 XML 레이아웃](#62-xml-레이아웃)
  - [6.3 칩 글꼴: 전역 글자 크기의 85%와 즉시 반영](#63-칩-글꼴-전역-글자-크기의-85와-즉시-반영)
  - [6.4 칩 색상: textColor 통일](#64-칩-색상-textcolor-통일)
- [7. 관련 컨테이너: TimelineFilterPanel](#7-관련-컨테이너-timelinefilterpanel)
- [8. 범위 밖 후속 작업](#8-범위-밖-후속-작업)

## 1. 적용 범위

카드 컴포넌트 안쪽에 놓이는 요소 중 자기 자신이 작은 면(이너카드·칩)을 갖는 것에 적용합니다. 클릭할 수 있는 요소와 정보만 보여 주는 요소 모두 대상입니다.

- 대시보드 내부 카드(이슈 #454·#488)
- 상세보기의 연결 일기 이너카드 `LegacyDiarySubItemCard`
- 태그 칩 `TagChip`, `TagFilterAllChip`, `ChartLegendTagChip`
- 메인 목록·상세보기·편집 화면·대시보드 일기 카드의 위치 정보 칩과 글자수 칩
- 일일 심벌 필터 버튼처럼 카드 안에 놓이는 아이콘 이너카드
- 설정 카드 안의 알람 태그(`AlarmCard`)

바깥 카드(카드 자체가 한 덩어리로 클릭되는 카드), 카드 밖의 패널·바텀시트·다이얼로그, 툴바·위젯은 이 문서의 범위가 아닙니다. 현황 조사에 남은 나머지 컴포넌트와 바깥 카드 규칙은 [#572](https://github.com/hanjoongcho/aaf-easydiary/issues/572)와 그 후속 작업에서 다룹니다.

## 2. 핵심 토큰 (A안)

Compose와 XML 모두 같은 토큰을 읽습니다. Compose는 `DashboardInnerCardStyle.tint(...)`·`border(...)`를 직접 호출하고, XML은 `card_dashboard_inner_tint` 스타일의 `dashboardInnerCard` 플래그를 보고 `Context.updateAppViews` → `Context.updateDashboardInnerCard`가 `DashboardInnerCardStyle.tintColor(...)`를 칠합니다.

| 토큰 | 값 | 정의처 |
| --- | --- | --- |
| 배경 | `DashboardInnerCardStyle.tint(...)` — 기준색 6% 알파(`TINT_ALPHA = 0.06F`) | `helper/DashboardInnerCardStyle.kt`; XML `style="@style/card_dashboard_inner_tint"`(`res/values/styles.xml`) |
| 그림자 (elevation) | `0dp` — 그림자 없음 | Compose: `shadow` 없음. XML: `cardElevation=0dp`, `Context.updateCardViewPolicy()`가 `fixedAppcompatPadding=false` 카드에 `cardElevation=0F` |
| 모서리 | `8dp` — Compose `ROUNDED_CORNER_SHAPE_SIZE = 8F`, XML `@dimen/dashboard_card_radius_inner` → `dashboard_card_radius` → `card_radius` 8dp | `helper/Constants.kt`, `res/values/dimens.xml` |
| 보더 (클릭 가능) | `1dp`, `DashboardInnerCardStyle.border(...)` — 기준색 18% 알파(`BORDER_ALPHA = 0.18F`, `BORDER_WIDTH_DP = 1`) | `DashboardInnerCardStyle.kt`; XML `app:dashboardInnerCardBorder="true"` → `FixedCardView.onDrawForeground` |
| 리플 (클릭 가능) | 모서리 안쪽으로 잘린 리플 — Compose `clip(shape)` 뒤 `clickable`/`combinedClickable`, XML `?attr/selectableItemBackground` 또는 아이콘 단독이면 `?attr/selectableItemBackgroundBorderless` | — |
| 보더·리플 (정보 전용) | 없음 — 6% 틴트만 | — |

**기준색과 Dark 프리셋 대체:** 기준색은 `primaryColor`이고, 배경 luminance가 0.35 미만(`DARK_BACKGROUND_LUMINANCE`)이면서 primary luminance가 0.05 미만(`DARK_PRIMARY_LUMINANCE`)일 때만 — Dark 프리셋(배경 `#464646`, primary `#000000`) — `textColor`로 바꿉니다. 틴트와 보더가 같은 `baseColor()`를 쓰므로 항상 같은 색 계열입니다. Brown(`#5D4037`)처럼 어두운 primary라도 배경이 밝으면 primary를 그대로 씁니다.

**클릭 가능 여부에 따른 구분:**

| 상태 | 배경 | 보더 | 리플 | 탭 |
| --- | --- | --- | --- | --- |
| 클릭 가능 | 6% 틴트 (선택 상태는 [3장](#3-선택-상태-강조-규칙)) | 1dp 18% | 모서리 안쪽 리플 | 동작 실행 |
| 읽기 전용 · 정보 전용 | 6% 틴트 | 없음 | 없음 | 부모 카드로 새지 않게 삼킴(아무 동작 없음) |

읽기 전용 요소라도 탭이 부모 카드로 새면 안 되는 자리는 `Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})`로 탭만 삼킵니다. 예를 들어 대시보드 일기 카드는 페이지 클릭 리스너가 상세보기를 열기 때문에, 카드 안의 태그 칩이 탭을 먹지 않으면 칩을 눌러도 일기가 열립니다. 이 패턴은 `MainBottomSheet` 배경이 탭을 삼킬 때와 같습니다.

## 3. 선택 상태 강조 규칙

카드 안 컴포넌트가 "선택됨"을 보여 주는 방식은 기본 정책 하나와 명시적 예외 두 가지로 정합니다. 선택 상태가 없는 컴포넌트는 이 장의 적용을 받지 않습니다.

### 3.1 기본 정책: WritingTimeChart

기본 정책은 대시보드 작성시간별 차트의 요일 구간 셀 `WritingSegmentCell`(`presentation/statistics/components/WritingTimeChart.kt:418-460`)이 쓰는 모양입니다. 선택 상태를 새로 만들거나 다른 컴포넌트의 선택 강조를 통일할 때는 이 모양을 기준으로 합니다.

| 항목 | 선택 셀 (`isChosen`) | 비선택 셀 |
| --- | --- | --- |
| 배경 | `primaryColor` 14% 틴트 — `primaryColor.copy(alpha = SEGMENT_CELL_CHOSEN_TINT_ALPHA)`, `SEGMENT_CELL_CHOSEN_TINT_ALPHA = 0.14F` | `primaryColor` 6% 틴트 — `SEGMENT_CELL_TINT_ALPHA = 0.06F` |
| 보더 | `1dp` `primaryColor` 원색 — `SEGMENT_CELL_BORDER_WIDTH = DashboardInnerCardStyle.BORDER_WIDTH_DP.dp` | `1dp` 18% — `DashboardInnerCardStyle.border(backgroundColor, primaryColor, textColor)` |
| 모서리 | `8dp` (`ROUNDED_CORNER_SHAPE_SIZE.dp`) | 같음 |
| 그림자 | 없음(flat) | 같음 |
| 글자 | 가장 많은 작성량 구간(`isBusiest`)의 값만 `primaryColor`, 나머지 `textColor` | 같음 |

**Dark 프리셋 동작:** 선택 셀의 14% 틴트와 1dp 보더는 `DashboardInnerCardStyle.tint(...)`·`border(...)`를 거치지 않고 코드에 적힌 `primaryColor`를 그대로 씁니다. 그래서 Dark 프리셋(배경 `#464646`, primary `#000000`)에서도 `textColor`로 바꾸지 않고 `primaryColor`(#000000)의 14% 틴트와 검은 1dp 보더를 그립니다. 반대로 비선택 셀의 보더는 `DashboardInnerCardStyle.border(...)`를 써서 Dark 프리셋에서 `textColor` 18%가 됩니다. 선택 셀은 비선택 셀의 18% 보더 위에 그리는 대신 그 보더를 `1dp` `primaryColor` 보더로 바꿔 그립니다(보더가 두 겹으로 쌓이지 않습니다).

### 3.2 예외 케이스

기본 정책과 다른 모양을 쓰는 선택 상태는 아래 두 가지뿐이고, 각각 이유가 있어 예외로 둡니다.

- **`ChartLegendTagChip` — 대시보드 태그 Top 10 차트 (`presentation/statistics/components/TagTopTenChart.kt:680-730`):** 선택한 태그 칩은 **태그 색 16% 틴트** — `color.copy(alpha = CHOSEN_ROW_ALPHA)`, `CHOSEN_ROW_ALPHA = 0.16F` — 를 쓰고, 보더는 선택 여부와 관계없이 `1dp` 18%(`DashboardInnerCardStyle.border(...)`)를 유지합니다. 글자색은 `textColor` 그대로이고, 선택한 칩만 태그 이름이 SemiBold, 퍼센트 알파가 1F가 됩니다. 차트의 도넛 조각·범례와 같은 시리즈 색을 칩에도 칠해 어느 태그를 골랐는지 도넛에서 칩까지 따라갈 수 있게 하는 예외입니다. 통계 화면의 전체 범례 `TagLegendRow`(`TagTopTenChart.kt:567-617`)도 같은 `CHOSEN_ROW_ALPHA`를 써서, 선택한 행만 태그 색 16% 틴트(비선택은 투명)로 칠합니다.
- **`TagChip` — 태그 필터 칩 (`presentation/components/TagChip.kt:71-132`):** 선택한 칩은 배경 `primaryColor` solid, 글자 `Color.White`, 보더 `Color.Transparent`(1dp 투명 보더로 높이를 비선택 칩과 맞춥니다)입니다. 활성 필터는 "지금 이 태그로 거르는 중"을 한 덩어리 고대비 칩으로 보여 주고, 비선택 6% 틴트와 확실히 구분합니다. 비선택 보더 색(18%)을 선택 칩에도 그리면 Dark 프리셋(primary `#000000`)에서 검은 칩 둘레에 회색 테두리가 생겨 이중 보더처럼 보이므로 선택일 때는 보더를 그리지 않습니다. `TagFilterBar`의 'All' 칩과 `TagFilterAllDialog`의 태그 칩도 같은 `TagChip`이라 같은 모양입니다.

### 3.3 범위 밖 참고: CalendarContent

캘린더 화면의 날짜 셀 `CalendarContent.DayContent`(`presentation/calendar/CalendarContent.kt:505-534`)은 선택한 날짜에 배경 채움 없이 `1dp` `MaterialTheme.colorScheme.primary` 보더(`RoundedCornerShape(1.dp)`, 1dp 모서리)만 그립니다. 보더는 `isSelected && enableScroll`일 때만 그려서, `enableScroll = false`로 들어오는 대시보드 캘린더 카드(`DailySymbolFragment.kt:104`)에는 선택 보더가 없습니다. 카드 안 이너카드가 아니라 날짜 그리드 셀이라 이 장의 기본 정책 대상이 아니며, 기존 모양을 바꾸지 않습니다.

## 4. 합의한 예외

- **선택된 필터 `TagChip`:** 배경 `primaryColor` solid, 글자 흰색, 보더 `Color.Transparent`. 활성 필터는 "지금 이 태그로 거르는 중"을 한 덩어리 고대비 칩으로 보여 주고, 비선택 6% 틴트와 확실히 구분합니다. 비선택 보더 색을 선택 칩에도 그리면 Dark 프리셋(primary `#000000`)에서는 검은 칩 둘레에 18% 회색 테두리가 생겨 이중 보더처럼 보이므로 선택일 때는 보더를 그리지 않습니다. `TagFilterBar`의 'All' 칩도 `TagChip`이라 필터가 없을 때 같은 선택 모양입니다. (선택 상태 규칙은 [3.2](#32-예외-케이스))
- **`TagFilterAllChip`:** 선택 상태가 없는 아이콘 전용 검색 칩이라 항상 비선택 표면(6% 틴트 + 1dp 18% 보더 + 잘린 리플)에 `primaryColor` 아이콘을 씁니다. 태그 칩과 같은 모서리·높이를 갖습니다.
- **`ChartLegendTagChip` (대시보드 태그 Top 10 차트):** 선택된 태그는 태그 색 16% 틴트(`CHOSEN_ROW_ALPHA = 0.16F`)를 씁니다. 차트 범례와 연결된 예외이고, 보더는 선택 여부와 관계없이 1dp 18%입니다. (선택 상태 규칙은 [3.2](#32-예외-케이스))
- **읽기 전용 `TagChip`:** `onClick`을 생략(기본값 `null`)하면 보더·리플 없는 읽기 전용 라벨이 되고, 탭 삼킴만 남습니다. 호출부는 `onClick`을 넘기거나 생략하는 것만으로 클릭 가능한 필터 칩과 읽기 전용 라벨이 갈립니다.

## 5. XML 적용 규칙

- **스타일:** XML 이너카드는 `style="@style/card_dashboard_inner_tint"`를 씁니다. 이 스타일이 `cardCornerRadius=@dimen/dashboard_card_radius_inner`(8dp), `cardElevation=0dp`, `cardUseCompatPadding=false`, `fixedAppcompatPadding=false`, `dashboardInnerCard=true`를 정합니다. `card_dashboard_inner`는 여기에 `contentPadding 5dp`와 `android:foreground="?attr/selectableItemBackground"`를 더한 마더 스타일입니다.
- **`app:fixedAppcompatPadding="true"` 금지:** `Context.updateCardViewPolicy()`가 이 플래그를 `useCompatPadding=true`, `cardElevation=3dp`, 사방 3dp 마진으로 바꿉니다. 또 `applyCardBackgroundColor`·`dashboardInnerCard`가 없는 `FixedCardView`는 어느 분기에도 걸리지 않아 CardView 기본 배경(라이트 테마 흰색)이 그대로 나옵니다. 이너카드 배경은 스타일과 코드 틴트로만 정합니다.
- **보더 속성:** `app:dashboardInnerCardBorder="true"`는 클릭 리스너가 있는 XML 이너카드에만 붙입니다. `Context.updateCardViewPolicy()`가 `DashboardInnerCardStyle.borderColor(...)`를 `FixedCardView`에 넘기고, `FixedCardView.onDrawForeground`가 카드 라운드 안쪽에 1dp 스트로크를 그립니다. 정보 전용 이너카드에는 붙이지 않습니다.
- **리플 속성:** `android:foreground="?attr/selectableItemBackgroundBorderless"` 같은 리플 속성은 실제 클릭 리스너가 있는 칩에만 남기고, 정보 전용 칩에서는 뺍니다(동작하지 않던 미사용 속성 포함).
- **Compose modifier 순서:** `clip(shape)` → `background(tint)` → `[border(1.dp, borderColor, shape)]` → `clickable`/`combinedClickable` → `padding`. Material3 `Card`의 기본 그림자·클릭 구조에 기대지 않고 `Box` + `clip`으로 그립니다(리플이 8dp 라운드 안에 잘리도록).

## 6. 적용된 컴포넌트

### 6.1 Compose 컴포넌트

| 컴포넌트 | 파일 | 클릭 여부 | 적용 |
| --- | --- | --- | --- |
| `LegacyDiarySubItemCard` | `presentation/main/components/LegacyItemCard.kt` | 클릭(연결 일기 이동) · 길게 누르기(연결 해제) | 6% 틴트, 1dp 18% 보더, `clip(8dp)` 안쪽 `combinedClickable`, flat `Box`, 8dp 모서리 |
| `TagChip` — 필터 칩(`onClick` 있음) | `presentation/components/TagChip.kt` | 클릭 | 비선택: 6% 틴트 + 1dp 18% 보더 + 잘린 리플 / 선택: primary solid + 흰 글자 + 보더 없음 ([3.2](#32-예외-케이스)) |
| `TagChip` — 읽기 전용(`onClick` 생략) | `presentation/components/TagChip.kt` | 읽기 전용 | 6% 틴트, 보더·리플 없음, 탭 삼킴 |
| `TagFilterAllChip` | `presentation/components/TagChip.kt` | 클릭(전체 태그 검색 다이얼로그) | 6% 틴트 + 1dp 18% 보더 + 잘린 리플, `primaryColor` 아이콘 |
| `ChartLegendTagChip` | `presentation/statistics/components/TagTopTenChart.kt` | 클릭(태그 선택) | 비선택: 6% 틴트 + 1dp 18% 보더 + 리플 / 선택: 태그 색 16% 틴트 ([3.2](#32-예외-케이스)) |
| `AlarmCard` 알람 태그 | `presentation/settings/components/AlarmSettingCard.kt` | 정보 전용(부모 `AlarmCard`가 클릭 대상) | 6% 틴트(`DashboardInnerCardStyle.tint`), 8dp 모서리, `clip → background → padding(5.dp)`, 보더·그림자·리플 없음, 글자 `config.textColor` 11sp (PR #574) |

호출부:

- 클릭 가능한 필터 칩: `DiaryMainItemAdapter`(메인 목록 카드 태그), `DiaryReadingActivity`(상세보기 태그), `TagFilterBar`의 'All' 칩과 태그 칩(`TagChip.kt`), `TagFilterAllDialog`(전체 태그 다이얼로그)
- 읽기 전용 칩: `LegacyItemCard`(Compose 메인 카드), `DiaryDashboardItemAdapter.bindTags`(대시보드 일기 카드), `TagManagementScreen`(태그 관리 행)
- 알람 태그: `AlarmAdapter`, `SettingsScheduleFragment`, `DevComponents`의 `AlarmCard(alarmTag = ...)` 호출부

이미 이 규칙으로 그려지고 있던 대시보드 내부 카드(이슈 #454·#488, PR #573에서 변경 없음): `DDayCard`, `WritingTimeChart`의 요일 구간 셀(선택 셀은 [3.1](#31-기본-정책-writingtimechart)), `StreakRuleChips`, `ChartLegendTagChip`, 일일 심벌 필터 버튼(`fragment_daily_symbol.xml`, `layout-land/fragment_daily_symbol.xml`), 백업 기록 카드(`page_dashboard_backup_drive.xml`·`page_dashboard_backup_local.xml`, `gmsProd` 포함), 심벌 랭킹 카드(`fragment_dashboard_rank.xml`), 일일 심벌 칩(`partial_daily_symbol.xml`), 대시보드 일기 카드의 위치/글자수 칩(`item_diary_dashboard.xml`).

### 6.2 XML 레이아웃

| 화면 | 레이아웃 파일 | 칩 | 클릭 여부 | 스타일 · 보더 |
| --- | --- | --- | --- | --- |
| 메인 목록 (`DiaryMainItemAdapter`) | `res/layout/item_diary_main.xml` | `locationContainer`, `contentsLengthContainer` | 정보 전용 | `card_dashboard_inner_tint`, 보더 없음 |
| 메인 목록 Compose 카드 (`LegacyDiaryItemCard`) | `res/layout/item_diary_main_mig.xml` | `locationContainer`, `contentsLengthContainer` | 정보 전용 | `card_dashboard_inner_tint`, 보더 없음 |
| 상세보기 (`DiaryReadingActivity`) | `res/layout/fragment_diary_read.xml` | `locationContainer`, `card_contents_counting` | 정보 전용 | `card_dashboard_inner_tint`, 보더 없음. 안쪽 `LinearLayout`의 미사용 `selectableItemBackgroundBorderless` 리플 제거 |
| 편집 세로 (`BaseDiaryEditingActivity`) | `res/layout/partial_edit_contents.xml` | 위치 칩 `FixedCardView`(안쪽 `locationContainer`) | 클릭(`requestLocationInfo()`) | `card_dashboard_inner_tint` + `dashboardInnerCardBorder="true"` |
| 편집 세로 | `res/layout/partial_edit_contents.xml` | `contentsLengthContainer` | 정보 전용 | `card_dashboard_inner_tint`, 보더 없음 |
| 편집 가로 | `res/layout-land/partial_edit_contents.xml` | 위치 칩 `FixedCardView`(안쪽 `locationContainer`) | 클릭(세로와 같은 리스너) | `card_dashboard_inner_tint` + `dashboardInnerCardBorder="true"` |
| 편집 가로 | `res/layout-land/partial_edit_contents.xml` | `contentsLengthContainer` | 정보 전용 | `card_dashboard_inner_tint`, 보더 없음 |
| 대시보드 일기 카드 | `res/layout/item_diary_dashboard.xml` | `locationContainer`, `contentsLengthContainer` | 정보 전용 | `card_dashboard_inner_tint` (이슈 #454, 변경 없음) |
| 일일 심벌 필터 버튼 | `res/layout/fragment_daily_symbol.xml`, `res/layout-land/fragment_daily_symbol.xml` | `editSymbolFilter`를 감싼 `FixedCardView` | 클릭(심벌 선택기 열기) | `card_dashboard_inner` + `dashboardInnerCardBorder="true"` (이슈 #488) |

### 6.3 칩 글꼴: 전역 글자 크기의 85%와 즉시 반영

태그 칩(`TagChip`), 위치 정보 칩(`locationLabel`), 글자수 칩(`contentsLength`)은 글꼴 스타일과 크기를 같은 규칙으로 적용합니다.

- **크기 — 전역 글자 크기의 85%:** `FONT_SIZE_RATIO_S = 0.85F`(`helper/Constants.kt`, 이슈 #615의 5단계 공용 비율 가운데 S 단계) 하나를 Compose와 XML이 함께 읽습니다. `TagChip`은 `fontSize * FONT_SIZE_RATIO_S`를 `SimpleText`에 넘기고(줄 높이는 `lineSpacingScaleFactor = 1F`, 한 줄 `maxLines = 1` 유지), XML 칩은 `Context.initTextSize()`가 `R.id.locationLabel`·`R.id.contentsLength`에 `settingFontSizeSp * FONT_SIZE_RATIO_S`를 적용합니다(기존 `0.7F` 대체). `initTextSize()`가 `TextView`마다 한 번만 크기를 계산하고 `SimpleText`도 넘긴 값을 그대로 그리므로 이중 배율은 없습니다.
- **글꼴 스타일 즉시 반영 — Compose:** `TagChip`은 `fontFamily`·`fontSize` 파라미터를 받습니다(기본값은 `SimpleText`처럼 현재 설정을 읽음). `TagFilterBar`·`TagFilterAllDialog`·`TagManagementScreen`은 이 값을 그대로 내려 주고, `MainBottomSheet`는 받은 `fontFamily`·`fontSize`를 `TagFilterBar`·`TagFilterAllDialog`에 넘깁니다. `CompactLayout`·`MediumLayout`·`CalendarContent`의 `SelectedDateEventsSection`은 `fontFamily`·`fontSize`를 Compose 상태로 들고 `ON_RESUME`에 다시 읽어, 설정에서 글꼴을 바꾸고 돌아오면 `MainBottomSheet`·`LegacyDiaryItemCard`와 그 안의 `TagChip`이 함께 다시 그려집니다. 한 번만 `setContent`를 호출하는 카드 ComposeView(`DiaryMainItemAdapter`, `DiaryDashboardItemAdapter`, `LegacyItemCard.bindTags`)는 `TagChipFontState`를 Compose 상태로 두고 바인드마다 `update()`해서 재사용된 카드의 칩도 같은 글꼴로 다시 그려집니다. 레거시 메인 `DiaryMainActivity`는 `mainFontFamily`·`mainFontSize` 상태를 `onResume`의 `refreshMainFont()`에서 갱신하고, 글꼴 이름이나 크기가 바뀌면 어댑터를 다시 바인드합니다. 상세보기 `DiaryReadingActivity`의 `PlaceholderFragment`는 `onResume`과 `setFontsSize()`에서 `TagChipFontState`를 갱신합니다.
- **글꼴 스타일 즉시 반영 — XML:** `Context.initTextSize()`는 글자 크기만 바꾸므로, 글꼴 스타일은 각 화면이 `FontUtils.setFontsTypeface()`로 XML 칩까지 적용합니다 — 레거시 메인 `DiaryMainItemAdapter.bindTo()`, 대시보드 `DiaryDashboardItemAdapter.bindData()`, `LegacyDiaryItemCard`의 `AndroidView` 갱신, 그리고 상세보기·편집 화면은 `EasyDiaryActivity.onResume()`이 화면 전체에 적용합니다.

### 6.4 칩 색상: textColor 통일

태그 칩(`TagChip`)과 위치 정보 칩(`locationLabel`·`locationSymbol` 핀 아이콘), 글자수 칩(`contentsLength`)은 모두 `config.textColor`를 씁니다.

- **XML 칩:** 위치 정보 칩과 글자수 칩의 `TextView`는 `MyTextView`·`FixedTextView`가 아닌 일반 `TextView`라서 `Context.updateTextColors()`의 색상 순회가 건너뛰었고, 레이아웃에 박혀 있던 `android:textColor="?attr/colorPrimary"`가 그대로 보였습니다. 이제 `updateTextColors()`가 `R.id.locationLabel`·`R.id.contentsLength`에 계산된 `textColor`를 `setTextColor`하고, `R.id.locationSymbol` `ImageView`에는 같은 색으로 `SRC_IN` 컬러 필터를 겁니다. `tmpTextColor`를 넘기는 `CustomizationActivity` 색상 미리보기에서도 같은 값을 씁니다.
- **커버리지:** 6개 칩 레이아웃(`item_diary_main.xml`, `item_diary_main_mig.xml`, `item_diary_dashboard.xml`, `fragment_diary_read.xml`, `partial_edit_contents.xml`, `layout-land/partial_edit_contents.xml`)에서 `android:textColor="?attr/colorPrimary"`를 뺐고, 색은 각 화면이 `updateTextColors()`를 부르는 시점(메인·대시보드·`LegacyDiaryItemCard` 바인드, 상세보기 `onViewCreated()`, 편집 `EasyDiaryActivity.onResume()`)에 정해집니다.
- **핀 아이콘:** `ic_map_marker_2`는 흰색 비트맵 드로어블이고, 예전 `changeDrawableIconColor(config.primaryColor, R.drawable.ic_map_marker_2)` 호출은 그 자리에서 불러온 드로어블 인스턴스에 필터를 걸고 버리는 코드라 `locationSymbol` `ImageView`에는 적용되지 않았습니다(자원 캐시의 `BitmapDrawable` 상수 상태를 건드릴 여지만 있었습니다). 이 호출들을 지우고 `locationSymbol` `ImageView`의 컬러 필터로 `config.textColor`를 입힙니다.

## 7. 관련 컨테이너: TimelineFilterPanel

`TimelineFilterPanel`(`presentation/timeline/components/TimelineFilterPanel.kt`)은 카드가 아니라 타임라인 화면의 액션 바 아래에 붙는 필터 패널 컨테이너라서 이너카드 규칙의 대상이 아닙니다. PR #573에서는 이 패널을 `MainBottomSheet`와 같은 테마 토큰으로 맞췄습니다: 배경 `Color(context.config.backgroundColor)`, 1dp `primaryColor` 보더, 15dp 그림자, 8dp 하단 모서리(`ROUNDED_CORNER_SHAPE_SIZE`), placeholder `textColor` 60%, 비활성 필드 보더 `textColor` 40%. 액션 바 아래에 위쪽이 붙는 패널이라 `MainBottomSheet`를 위아래로 뒤집어 하단 모서리만 8dp로 두었고, 같은 Compose 트리에 있어 뒤쪽 RecyclerView 카드가 없으므로 탭 삼킴 clickable은 붙이지 않았습니다. PR #574에서 `MainBottomSheet`가 상단 `8dp`·하단 `0dp`의 단일 `sheetShape`로 그림자·배경·보더를 통일했으므로 이 패널은 그 모양을 위아래로 뒤집은 짝이 됩니다.

## 8. 범위 밖 후속 작업

이 문서는 카드 안쪽 컴포넌트의 기본 규칙(A안), 선택 상태 강조 규칙([3장](#3-선택-상태-강조-규칙)), PR #574에서 끝난 후속 정리와 PR #575에서 끝난 바깥 카드·리플 정리를 확정했습니다. 바깥 카드도 PR #575에서 그림자와 리플이 정리됐으므로, 남은 항목은 이슈 [#572](https://github.com/hanjoongcho/aaf-easydiary/issues/572)에서 이어서 다룹니다.

PR #575에서 정리한 항목:

- **바깥 카드 그림자 `2dp` 통일** — Compose 바깥 카드가 코너 상수(`ROUNDED_CORNER_SHAPE_SIZE` = 8dp)를 그림자로 재사용하던 `8dp`를 `ComposeConstants.CARD_ELEVATION_DP = 2F`로 바꿔, XML 카드 정책(`Context.updateCardViewPolicy()`가 `ItemCardView`·`CardView`에 주는 2dp)과 맞췄습니다. 대상: `SwitchSettingCard`(3곳), `FontSettingCard`(3곳), `SimpleSettingCard`, `RadioSettingCard`, `SymbolSettingCard`, `AlarmSettingCard`, `AlarmPermissionWarningCard`, `CompactLayout`(2곳), `MediumLayout`, `CalendarContent`, `TreeComponent`, `Demo1Activity`(2곳). 이너카드(`0dp`)는 그대로입니다. Compose 바깥 카드는 `enableCardViewPolicy`와 상관없이 `2dp`를 유지합니다(XML 카드는 정책을 끄면 `0dp`).
- **XML 메인·타임라인 카드 리플 정상화** — 메인 목록 `item_diary_main.xml`의 `ItemCardView`와 타임라인 `item_timeline.xml`의 일기 카드에 `diary_card` id를 주고, 클릭·롱클릭 리스너를 바깥 루트(`item_holder`)에서 `?attr/selectableItemBackground` 리플을 가진 카드 자체로 옮겼습니다. 카드를 누르면 8dp 라운드 안쪽에 리플이 그려집니다. 타임라인의 날짜 헤더와 타임라인 선은 리플 없이 기존처럼 루트 리스너로 일기를 엽니다.
- **`CustomCircleIconButton` 리플 대비** — `rippleColor` 기본값을 `Color.White`에서 `Color? = null`로 바꾸고, `containerColor.luminance() > 0.5f`이면 `Color.Black`, 아니면 `Color.White`로 정합니다. `Red_100`(luminance 0.70)·`Yellow_100`(0.93)처럼 밝은 primary 프리셋에서도 리플이 보이고, 호출부가 `rippleColor`를 넘기면 그 값이 우선합니다.
- **칩 글꼴 `85%`와 즉시 반영** — `TagChip`·위치 정보 칩·글자수 칩의 글자 크기를 전역 글자 크기 설정의 85%(`FONT_SIZE_RATIO_S = 0.85F`)로 통일하고, Compose는 `fontFamily`·`fontSize` 파라미터/상태(`TagChipFontState` 포함)로, XML은 `initTextSize()`의 같은 상수와 `FontUtils.setFontsTypeface()`로 글꼴 스타일과 크기를 설정 변경 직후 반영합니다. 상세는 [6.3](#63-칩-글꼴-전역-글자-크기의-85와-즉시-반영).
- **위치 정보·글자수 칩 색상 `textColor` 통일** — 위치 정보 칩(`locationLabel`·`locationSymbol`)과 글자수 칩(`contentsLength`)의 글자·핀 색을 XML의 `?attr/colorPrimary` 대신 `config.textColor`로 맞췄습니다. `Context.updateTextColors()`가 두 `TextView`와 `locationSymbol` `ImageView`를 처리하고, 6개 칩 레이아웃에서 `android:textColor="?attr/colorPrimary"`와 `ic_map_marker_2`를 primary로 칠하던 무효 `changeDrawableIconColor(color, resourceId)` 호출을 제거했습니다. 상세는 [6.4](#64-칩-색상-textcolor-통일).

남은 항목:

- 나머지 카드 내부 컴포넌트의 규칙 확정과 적용 — 대시보드 `StreakRuleChip`의 선택 상태(primary solid + 흰 글자)를 [3.2](#32-예외-케이스)의 어느 예외로 기록할지 포함
