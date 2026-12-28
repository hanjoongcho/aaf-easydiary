# 이너카드 · 칩 UI 정책

[English](inner-card-policy.en.md) · **한국어**

이 문서는 카드 **안쪽**에 배치하는 컴포넌트, 곧 이너카드와 칩의 UI 규칙을 정하는 정본(SSOT)입니다. 배경·그림자·모서리·보더·리플을 어떤 토큰으로 그리는지, 클릭 가능한 요소와 정보 전용 요소를 어떻게 구분하는지를 기록합니다. 출발점은 대시보드 내부 카드를 평평한 primary 틴트로 통일한 이슈 #454와 클릭 가능한 내부 카드에만 1dp 보더를 준 이슈 #488이고, PR #573에서 연결 일기 이너카드·태그 칩·위치/글자수 칩에 같은 규칙을 적용했습니다.

- **기준 커밋:** PR #573 head `074abfb24` (`chore/linked-diary-inner-card-dashboard-policy`)
- **정의 파일:** `app/src/main/java/me/blog/korn123/easydiary/helper/DashboardInnerCardStyle.kt`, `app/src/main/java/me/blog/korn123/easydiary/views/FixedCardView.kt`, `app/src/main/res/values/styles.xml`(`card_dashboard_inner_tint`·`card_dashboard_inner`), `app/src/main/res/values/attrs.xml`(`dashboardInnerCardBorder`), `app/src/main/res/values/dimens.xml`(`dashboard_card_radius_inner`)
- **같이 보는 문서:** [아키텍처](../architecture.ko.md), [이슈 #572 현황 조사](https://github.com/hanjoongcho/aaf-easydiary/issues/572)

## 목차

- [1. 적용 범위](#1-적용-범위)
- [2. 핵심 토큰 (A안)](#2-핵심-토큰-a안)
- [3. 합의한 예외](#3-합의한-예외)
- [4. XML 적용 규칙](#4-xml-적용-규칙)
- [5. 이번 PR에서 적용한 컴포넌트](#5-이번-pr에서-적용한-컴포넌트)
  - [5.1 Compose 컴포넌트](#51-compose-컴포넌트)
  - [5.2 XML 레이아웃](#52-xml-레이아웃)
- [6. 관련 컨테이너: TimelineFilterPanel](#6-관련-컨테이너-timelinefilterpanel)
- [7. 범위 밖 후속 작업](#7-범위-밖-후속-작업)

## 1. 적용 범위

카드 컴포넌트 안쪽에 놓이는 요소 중 자기 자신이 작은 면(이너카드·칩)을 갖는 것에 적용합니다. 클릭할 수 있는 요소와 정보만 보여 주는 요소 모두 대상입니다.

- 대시보드 내부 카드(이슈 #454·#488)
- 상세보기의 연결 일기 이너카드 `LegacyDiarySubItemCard`
- 태그 칩 `TagChip`, `TagFilterAllChip`, `CompactTagChip`
- 메인 목록·상세보기·편집 화면·대시보드 일기 카드의 위치 정보 칩과 글자수 칩
- 일일 심벌 필터 버튼처럼 카드 안에 놓이는 아이콘 이너카드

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
| 클릭 가능 | 6% 틴트 (선택 상태는 [3장](#3-합의한-예외)) | 1dp 18% | 모서리 안쪽 리플 | 동작 실행 |
| 읽기 전용 · 정보 전용 | 6% 틴트 | 없음 | 없음 | 부모 카드로 새지 않게 삼킴(아무 동작 없음) |

읽기 전용 요소라도 탭이 부모 카드로 새면 안 되는 자리는 `Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})`로 탭만 삼킵니다. 예를 들어 대시보드 일기 카드는 페이지 클릭 리스너가 상세보기를 열기 때문에, 카드 안의 태그 칩이 탭을 먹지 않으면 칩을 눌러도 일기가 열립니다. 이 패턴은 `MainBottomSheet` 배경이 탭을 삼킬 때와 같습니다.

## 3. 합의한 예외

- **선택된 필터 `TagChip`:** 배경 `primaryColor` solid, 글자 흰색, 보더 `Color.Transparent`. 활성 필터는 "지금 이 태그로 거르는 중"을 한 덩어리 고대비 칩으로 보여 주고, 비선택 6% 틴트와 확실히 구분합니다. 비선택 보더 색을 선택 칩에도 그리면 Dark 프리셋(primary `#000000`)에서는 검은 칩 둘레에 18% 회색 테두리가 생겨 이중 보더처럼 보이므로 선택일 때는 보더를 그리지 않습니다. `TagFilterBar`의 'All' 칩도 `TagChip`이라 필터가 없을 때 같은 선택 모양입니다.
- **`TagFilterAllChip`:** 선택 상태가 없는 아이콘 전용 검색 칩이라 항상 비선택 표면(6% 틴트 + 1dp 18% 보더 + 잘린 리플)에 `primaryColor` 아이콘을 씁니다. 태그 칩과 같은 모서리·높이를 갖습니다.
- **`CompactTagChip` (대시보드 태그 Top 10 차트):** 선택된 태그는 태그 색 16% 틴트(`CHOSEN_ROW_ALPHA = 0.16F`)를 씁니다. 차트 범례와 연결된 예외이고, 보더는 선택 여부와 관계없이 1dp 18%입니다.
- **읽기 전용 `TagChip`:** `onClick`을 생략(기본값 `null`)하면 보더·리플 없는 읽기 전용 라벨이 되고, 탭 삼킴만 남습니다. 호출부는 `onClick`을 넘기거나 생략하는 것만으로 클릭 가능한 필터 칩과 읽기 전용 라벨이 갈립니다.

## 4. XML 적용 규칙

- **스타일:** XML 이너카드는 `style="@style/card_dashboard_inner_tint"`를 씁니다. 이 스타일이 `cardCornerRadius=@dimen/dashboard_card_radius_inner`(8dp), `cardElevation=0dp`, `cardUseCompatPadding=false`, `fixedAppcompatPadding=false`, `dashboardInnerCard=true`를 정합니다. `card_dashboard_inner`는 여기에 `contentPadding 5dp`와 `android:foreground="?attr/selectableItemBackground"`를 더한 마더 스타일입니다.
- **`app:fixedAppcompatPadding="true"` 금지:** `Context.updateCardViewPolicy()`가 이 플래그를 `useCompatPadding=true`, `cardElevation=3dp`, 사방 3dp 마진으로 바꿉니다. 또 `applyCardBackgroundColor`·`dashboardInnerCard`가 없는 `FixedCardView`는 어느 분기에도 걸리지 않아 CardView 기본 배경(라이트 테마 흰색)이 그대로 나옵니다. 이너카드 배경은 스타일과 코드 틴트로만 정합니다.
- **보더 속성:** `app:dashboardInnerCardBorder="true"`는 클릭 리스너가 있는 XML 이너카드에만 붙입니다. `Context.updateCardViewPolicy()`가 `DashboardInnerCardStyle.borderColor(...)`를 `FixedCardView`에 넘기고, `FixedCardView.onDrawForeground`가 카드 라운드 안쪽에 1dp 스트로크를 그립니다. 정보 전용 이너카드에는 붙이지 않습니다.
- **리플 속성:** `android:foreground="?attr/selectableItemBackgroundBorderless"` 같은 리플 속성은 실제 클릭 리스너가 있는 칩에만 남기고, 정보 전용 칩에서는 뺍니다(동작하지 않던 미사용 속성 포함).
- **Compose modifier 순서:** `clip(shape)` → `background(tint)` → `[border(1.dp, borderColor, shape)]` → `clickable`/`combinedClickable` → `padding`. Material3 `Card`의 기본 그림자·클릭 구조에 기대지 않고 `Box` + `clip`으로 그립니다(리플이 8dp 라운드 안에 잘리도록).

## 5. 이번 PR에서 적용한 컴포넌트

### 5.1 Compose 컴포넌트

| 컴포넌트 | 파일 | 클릭 여부 | 적용 |
| --- | --- | --- | --- |
| `LegacyDiarySubItemCard` | `presentation/main/components/LegacyItemCard.kt` | 클릭(연결 일기 이동) · 길게 누르기(연결 해제) | 6% 틴트, 1dp 18% 보더, `clip(8dp)` 안쪽 `combinedClickable`, flat `Box`, 8dp 모서리 |
| `TagChip` — 필터 칩(`onClick` 있음) | `presentation/components/TagChip.kt` | 클릭 | 비선택: 6% 틴트 + 1dp 18% 보더 + 잘린 리플 / 선택: primary solid + 흰 글자 + 보더 없음 |
| `TagChip` — 읽기 전용(`onClick` 생략) | `presentation/components/TagChip.kt` | 읽기 전용 | 6% 틴트, 보더·리플 없음, 탭 삼킴 |
| `TagFilterAllChip` | `presentation/components/TagChip.kt` | 클릭(전체 태그 검색 다이얼로그) | 6% 틴트 + 1dp 18% 보더 + 잘린 리플, `primaryColor` 아이콘 |
| `CompactTagChip` | `presentation/statistics/components/TagTopTenChart.kt` | 클릭(태그 선택) | 비선택: 6% 틴트 + 1dp 18% 보더 + 리플 / 선택: 태그 색 16% 틴트 (예외) |

호출부:

- 클릭 가능한 필터 칩: `DiaryMainItemAdapter`(메인 목록 카드 태그), `DiaryReadingActivity`(상세보기 태그), `TagFilterBar`의 'All' 칩과 태그 칩(`TagChip.kt`), `TagFilterAllDialog`(전체 태그 다이얼로그)
- 읽기 전용 칩: `LegacyItemCard`(Compose 메인 카드), `DiaryDashboardItemAdapter.bindTags`(대시보드 일기 카드), `TagManagementScreen`(태그 관리 행)

이미 이 규칙으로 그려지고 있던 대시보드 내부 카드(이슈 #454·#488, 이번 PR에서 변경 없음): `DDayCard`, `WritingTimeChart`의 요일 구간 셀, `StreakRuleChips`, `CompactTagChip`, 일일 심벌 필터 버튼(`fragment_daily_symbol.xml`, `layout-land/fragment_daily_symbol.xml`), 백업 기록 카드(`page_dashboard_backup_drive.xml`·`page_dashboard_backup_local.xml`, `gmsProd` 포함), 심벌 랭킹 카드(`fragment_dashboard_rank.xml`), 일일 심벌 칩(`partial_daily_symbol.xml`), 대시보드 일기 카드의 위치/글자수 칩(`item_diary_dashboard.xml`).

### 5.2 XML 레이아웃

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

## 6. 관련 컨테이너: TimelineFilterPanel

`TimelineFilterPanel`(`presentation/timeline/components/TimelineFilterPanel.kt`)은 카드가 아니라 타임라인 화면의 액션 바 아래에 붙는 필터 패널 컨테이너라서 이너카드 규칙의 대상이 아닙니다. PR #573에서는 이 패널을 `MainBottomSheet`와 같은 테마 토큰으로 맞췄습니다: 배경 `Color(context.config.backgroundColor)`, 1dp `primaryColor` 보더, 15dp 그림자, 8dp 하단 모서리(`ROUNDED_CORNER_SHAPE_SIZE`), placeholder `textColor` 60%, 비활성 필드 보더 `textColor` 40%. 액션 바 아래에 위쪽이 붙는 패널이라 `MainBottomSheet`를 위아래로 뒤집어 하단 모서리만 8dp로 두었고, 같은 Compose 트리에 있어 뒤쪽 RecyclerView 카드가 없으므로 탭 삼킴 clickable은 붙이지 않았습니다.

## 7. 범위 밖 후속 작업

이번 PR에서 정한 것은 카드 안쪽 컴포넌트의 기본 규칙(A안)까지입니다. 나머지는 이슈 [#572](https://github.com/hanjoongcho/aaf-easydiary/issues/572)의 현황 조사와 후속 이슈에서 다룹니다.

- 바깥 카드 그림자 통일 — XML `CardView`/`ItemCardView` 2dp(`enableCardViewPolicy`) vs Compose `Card` 8dp
- `MainBottomSheet` 모서리 불일치 — 15dp 그림자 모양, 상단만 8dp인 배경, 사방 8dp 보더
- `AlarmCard` 태그의 하드코딩 흰색 배경
- 설정 카드 이중 클릭(`SwitchSettingCard`·`AlarmSettingCard`의 `Card(onClick)` + `.clickable`)과 `SymbolSettingCard`의 다른 클릭 구현
- `TagChip` 글꼴을 `SimpleText`로 맞추기(현재 Material `Text` 12sp 고정)
- 선택 상태 강조를 대시보드 차트 규칙(primary 14% 틴트 + 1dp primary 보더)까지 통일할지
- 그림자가 없어진 뒤에도 남아 있는 호출부 주석("Room for the 2dp shadow of a chip" 등) 정리
- 나머지 카드 내부 컴포넌트의 규칙 확정과 적용
