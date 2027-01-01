# Inner Card and Chip UI Policy

**English** · [한국어](inner-card-policy.ko.md)

This document is the single source of truth (SSOT) for the UI rules of components placed **inside** a card — inner cards and chips. It records which tokens draw their background, elevation, corner radius, border and ripple, how a clickable element is told apart from an information-only one, and how a selected element is emphasized. The starting point is issue #454, which unified the dashboard inner cards onto a flat primary tint, and issue #488, which gave only the clickable inner cards a faint 1dp border; PR #573 applied the same rules to the linked diary inner card, tag chips, and the location and character-count chips, and PR #574 tidied the `MainBottomSheet` corners, the `AlarmCard` alarm tag, and the setting card clicks and elevation; PR #575 then settled the outer-card elevation at `2dp`, the XML main and timeline card ripple, the `CustomCircleIconButton` ripple contrast, the chip font rule (85% of the global font size, applied immediately), and the chip color unification on `config.textColor`.

- **Baseline:** `develop` @ `13fff63d1` (after PR #573 and PR #574 merged)
- **Definition files:** `app/src/main/java/me/blog/korn123/easydiary/helper/DashboardInnerCardStyle.kt`, `app/src/main/java/me/blog/korn123/easydiary/views/FixedCardView.kt`, `app/src/main/java/me/blog/korn123/easydiary/helper/Constants.kt` (`FONT_SIZE_RATIO_S = 0.85F`), `app/src/main/java/me/blog/korn123/easydiary/extensions/Context.kt` (the chip color handling in `updateTextColors()`), `app/src/main/res/values/styles.xml` (`card_dashboard_inner_tint`, `card_dashboard_inner`), `app/src/main/res/values/attrs.xml` (`dashboardInnerCardBorder`), `app/src/main/res/values/dimens.xml` (`dashboard_card_radius_inner`)
- **Read together with:** [Architecture](../architecture.en.md), [issue #572 audit](https://github.com/hanjoongcho/aaf-easydiary/issues/572)

## Contents

- [1. Scope](#1-scope)
- [2. Core tokens (option A)](#2-core-tokens-option-a)
- [3. Selected-state emphasis rules](#3-selected-state-emphasis-rules)
  - [3.1 Default policy: WritingTimeChart](#31-default-policy-writingtimechart)
  - [3.2 Explicit exceptions](#32-explicit-exceptions)
  - [3.3 Out-of-scope note: CalendarContent](#33-out-of-scope-note-calendarcontent)
- [4. Agreed exceptions](#4-agreed-exceptions)
- [5. XML implementation rules](#5-xml-implementation-rules)
- [6. Applied components](#6-applied-components)
  - [6.1 Compose components](#61-compose-components)
  - [6.2 XML layouts](#62-xml-layouts)
  - [6.3 Chip typography: 85% of the global font size and immediate updates](#63-chip-typography-85-of-the-global-font-size-and-immediate-updates)
  - [6.4 Chip color: unified on textColor](#64-chip-color-unified-on-textcolor)
- [7. Related container: TimelineFilterPanel](#7-related-container-timelinefilterpanel)
- [8. Out-of-scope follow-ups](#8-out-of-scope-follow-ups)

## 1. Scope

Applies to components placed inside a card that have a small surface of their own (inner cards and chips), both clickable elements and information-only elements.

- Dashboard inner cards (issues #454 and #488)
- The linked diary inner card `LegacyDiarySubItemCard` in the reading screen
- Tag chips `TagChip`, `TagFilterAllChip`, `ChartLegendTagChip`
- Location and character-count chips of the main list, reading screen, editor and dashboard diary card
- Icon inner cards placed inside a card, such as the daily symbol filter button
- The alarm tag inside a setting card (`AlarmCard`)

Outer cards (a card that is itself one click target), panels, bottom sheets and dialogs outside a card, toolbars and home widgets are outside this document. The rest of the component inventory and the outer-card rules follow in issue [#572](https://github.com/hanjoongcho/aaf-easydiary/issues/572).

## 2. Core tokens (option A)

Compose and XML read the same tokens. Compose calls `DashboardInnerCardStyle.tint(...)` and `border(...)` directly; XML sets the `dashboardInnerCard` flag through the `card_dashboard_inner_tint` style, and `Context.updateAppViews` → `Context.updateDashboardInnerCard` paints `DashboardInnerCardStyle.tintColor(...)`.

| Token | Value | Defined by |
| --- | --- | --- |
| Background | `DashboardInnerCardStyle.tint(...)` — base color at 6% alpha (`TINT_ALPHA = 0.06F`) | `helper/DashboardInnerCardStyle.kt`; XML `style="@style/card_dashboard_inner_tint"` (`res/values/styles.xml`) |
| Elevation / shadow | `0dp` — flat, no shadow | Compose: no `shadow`. XML: `cardElevation=0dp`, and `Context.updateCardViewPolicy()` sets `cardElevation=0F` on `fixedAppcompatPadding=false` cards |
| Corner radius | `8dp` — Compose `ROUNDED_CORNER_SHAPE_SIZE = 8F`, XML `@dimen/dashboard_card_radius_inner` → `dashboard_card_radius` → `card_radius` 8dp | `helper/Constants.kt`, `res/values/dimens.xml` |
| Border (clickable) | `1dp`, `DashboardInnerCardStyle.border(...)` — base color at 18% alpha (`BORDER_ALPHA = 0.18F`, `BORDER_WIDTH_DP = 1`) | `DashboardInnerCardStyle.kt`; XML `app:dashboardInnerCardBorder="true"` → `FixedCardView.onDrawForeground` |
| Ripple (clickable) | Ripple clipped to the rounded corner — Compose `clickable`/`combinedClickable` after `clip(shape)`, XML `?attr/selectableItemBackground` or `?attr/selectableItemBackgroundBorderless` for a stand-alone icon | — |
| Border and ripple (information-only) | None — the 6% tint alone | — |

**Base color and the Dark preset fallback:** the base color is `primaryColor`. Only when the background luminance is below 0.35 (`DARK_BACKGROUND_LUMINANCE`) and the primary luminance is below 0.05 (`DARK_PRIMARY_LUMINANCE`) — the Dark preset (background `#464646`, primary `#000000`) — does it fall back to `textColor`. The tint and the border share `baseColor()`, so they always come from the same color family. A dark primary on a light background, such as Brown (`#5D4037`), still uses the primary color.

**Clickable vs information-only:**

| State | Background | Border | Ripple | Tap |
| --- | --- | --- | --- | --- |
| Clickable | 6% tint (selected states follow [section 3](#3-selected-state-emphasis-rules)) | 1dp at 18% | Ripple clipped to the corner | Runs the action |
| Read-only / information-only | 6% tint | None | None | Swallowed, so it does not leak to the parent card (no action) |

Even a read-only element may need to swallow a tap that would otherwise fall through to its parent card. It does so with `Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})`. A dashboard diary card, for example, opens the entry through the pager's page click listener, so a tag chip that did not take the tap would open the entry when tapped. This is the same pattern `MainBottomSheet` uses for its background.

## 3. Selected-state emphasis rules

A component inside a card shows that it is selected in one of two ways: the default policy or one of two explicit exceptions. Components without a selected state are not covered by this section.

### 3.1 Default policy: WritingTimeChart

The default policy is the shape of the day segment cell `WritingSegmentCell` (`presentation/statistics/components/WritingTimeChart.kt:418-460`) in the dashboard writing-time chart. A new selected state, or a selected emphasis unified in another component, follows this shape.

| Item | Selected cell (`isChosen`) | Unselected cell |
| --- | --- | --- |
| Background | 14% tint of `primaryColor` — `primaryColor.copy(alpha = SEGMENT_CELL_CHOSEN_TINT_ALPHA)`, `SEGMENT_CELL_CHOSEN_TINT_ALPHA = 0.14F` | 6% tint of `primaryColor` — `SEGMENT_CELL_TINT_ALPHA = 0.06F` |
| Border | 1dp of the raw `primaryColor` — `SEGMENT_CELL_BORDER_WIDTH = DashboardInnerCardStyle.BORDER_WIDTH_DP.dp` | 1dp at 18% — `DashboardInnerCardStyle.border(backgroundColor, primaryColor, textColor)` |
| Corner radius | `8dp` (`ROUNDED_CORNER_SHAPE_SIZE.dp`) | Same |
| Elevation | None (flat) | Same |
| Text | Only the value of the busiest segment (`isBusiest`) is `primaryColor`; the rest is `textColor` | Same |

**Dark preset behavior:** the selected cell's 14% tint and 1dp border do not go through `DashboardInnerCardStyle.tint(...)` or `border(...)`; they use the `primaryColor` written in the code as it is. On the Dark preset (background `#464646`, primary `#000000`) they are therefore not swapped to `textColor`: the cell draws a 14% tint of `primaryColor` (#000000) and a black 1dp border. The unselected cell's border, in contrast, uses `DashboardInnerCardStyle.border(...)`, which is `textColor` at 18% on the Dark preset. The selected cell replaces the faint 18% border instead of drawing on top of it, so the border is never doubled.

### 3.2 Explicit exceptions

Only the two selected states below differ from the default policy, and each stays an exception for a reason.

- **`ChartLegendTagChip` — dashboard Tags Top 10 chart (`presentation/statistics/components/TagTopTenChart.kt:680-730`):** the chosen tag chip takes a **16% tint of the tag color** — `color.copy(alpha = CHOSEN_ROW_ALPHA)`, `CHOSEN_ROW_ALPHA = 0.16F` — and keeps its 1dp 18% border (`DashboardInnerCardStyle.border(...)`) whether chosen or not. The text color stays `textColor`; only the chosen chip sets its tag name to SemiBold and its percent alpha to 1F. This is the exception tied to the chart: the chip takes the slice and legend series color so the reader can trace a chosen tag from the ring to the chip. The full-width legend `TagLegendRow` (`TagTopTenChart.kt:567-617`) on the statistics screen shares `CHOSEN_ROW_ALPHA`, tinting only the chosen row with its tag color at 16% (unselected rows stay transparent).
- **`TagChip` — tag filter chip (`presentation/components/TagChip.kt:71-132`):** the selected chip is `primaryColor` solid with `Color.White` text and a `Color.Transparent` border (a 1dp transparent border keeps its height level with an unselected chip). An active filter shows "filtering by this tag right now" as one solid, high-contrast chip, clearly apart from the 6% unselected chip. Drawing the unselected border color (18%) on the selected chip would put a gray ring around the black chip on the Dark preset (primary `#000000`), looking like a double border, so the selected chip draws no border. The 'All' chip of `TagFilterBar` and the tag chips of `TagFilterAllDialog` are the same `TagChip`, so they share this look.

### 3.3 Out-of-scope note: CalendarContent

The date cell `CalendarContent.DayContent` (`presentation/calendar/CalendarContent.kt:505-534`) on the calendar screen draws only a `1dp` `MaterialTheme.colorScheme.primary` border (`RoundedCornerShape(1.dp)`, 1dp corners) on the selected date, with no background fill. The border is drawn only when `isSelected && enableScroll`, so the dashboard calendar card that enters with `enableScroll = false` (`DailySymbolFragment.kt:104`) has no selected border. It is a date grid cell rather than an inner card, so it is not covered by the default policy of this section and keeps its current shape.

## 4. Agreed exceptions

- **Selected filter `TagChip`:** background `primaryColor` solid, white text, border `Color.Transparent`. An active filter shows "filtering by this tag right now" as one solid, high-contrast chip, clearly apart from the 6% unselected chip. Drawing the unselected border on the selected chip would put an 18% gray ring around the black chip on the Dark preset (primary `#000000`), looking like a double border, so the selected chip draws no border. The 'All' chip of `TagFilterBar` is also a `TagChip`, so it takes the same selected look while no filter is active. (Selected-state rule in [3.2](#32-explicit-exceptions))
- **`TagFilterAllChip`:** an icon-only search chip with no selected state, so it always takes the unselected surface (6% tint + 1dp 18% border + clipped ripple) with a `primaryColor` icon. It shares the corner radius and height of the tag chips.
- **`ChartLegendTagChip` (dashboard Tags Top 10 chart):** the chosen tag takes a 16% tint of its tag color (`CHOSEN_ROW_ALPHA = 0.16F`). This is an exception tied to the chart legend; the border stays 1dp at 18% whether chosen or not. (Selected-state rule in [3.2](#32-explicit-exceptions))
- **Read-only `TagChip`:** omitting `onClick` (default `null`) makes the chip a read-only label with no border and no ripple that only swallows the tap. Call sites choose between a clickable filter chip and a read-only label just by passing `onClick` or leaving it out.

## 5. XML implementation rules

- **Style:** an XML inner card uses `style="@style/card_dashboard_inner_tint"`. The style sets `cardCornerRadius=@dimen/dashboard_card_radius_inner` (8dp), `cardElevation=0dp`, `cardUseCompatPadding=false`, `fixedAppcompatPadding=false` and `dashboardInnerCard=true`. `card_dashboard_inner` is the parent style that adds `contentPadding 5dp` and `android:foreground="?attr/selectableItemBackground"`.
- **Do not use `app:fixedAppcompatPadding="true"`:** `Context.updateCardViewPolicy()` turns that flag into `useCompatPadding=true`, `cardElevation=3dp` and 3dp margins on all sides. A `FixedCardView` with neither `applyCardBackgroundColor` nor `dashboardInnerCard` matches no branch at all, so the CardView default background (white on the light theme) shows through. An inner card's background comes only from the style and the code tint.
- **Border attribute:** add `app:dashboardInnerCardBorder="true"` only on an XML inner card that has a click listener. `Context.updateCardViewPolicy()` hands `DashboardInnerCardStyle.borderColor(...)` to `FixedCardView`, and `FixedCardView.onDrawForeground` strokes 1dp inside the card's rounded corner. Do not set it on information-only inner cards.
- **Ripple attributes:** keep a ripple attribute such as `android:foreground="?attr/selectableItemBackgroundBorderless"` only on chips that have a real click listener, and remove it from information-only chips (including a leftover attribute that had no effect).
- **Compose modifier order:** `clip(shape)` → `background(tint)` → `[border(1.dp, borderColor, shape)]` → `clickable`/`combinedClickable` → `padding`. Do not rely on the Material3 `Card` default elevation or click structure; draw the surface with `Box` + `clip` so the ripple is clipped inside the 8dp corner.

## 6. Applied components

### 6.1 Compose components

| Component | File | Clickable | Applied |
| --- | --- | --- | --- |
| `LegacyDiarySubItemCard` | `presentation/main/components/LegacyItemCard.kt` | Tap (open linked diary), long-press (unlink) | 6% tint, 1dp 18% border, `combinedClickable` inside `clip(8dp)`, flat `Box`, 8dp corner |
| `TagChip` — filter chip (`onClick` given) | `presentation/components/TagChip.kt` | Yes | Unselected: 6% tint + 1dp 18% border + clipped ripple / Selected: primary solid + white text + no border ([3.2](#32-explicit-exceptions)) |
| `TagChip` — read-only (`onClick` omitted) | `presentation/components/TagChip.kt` | No | 6% tint, no border, no ripple, swallows the tap |
| `TagFilterAllChip` | `presentation/components/TagChip.kt` | Yes (opens the all-tags search dialog) | 6% tint + 1dp 18% border + clipped ripple, `primaryColor` icon |
| `ChartLegendTagChip` | `presentation/statistics/components/TagTopTenChart.kt` | Yes (chooses a tag) | Unselected: 6% tint + 1dp 18% border + ripple / Chosen: 16% tint of the tag color ([3.2](#32-explicit-exceptions)) |
| `AlarmCard` alarm tag | `presentation/settings/components/AlarmSettingCard.kt` | Information-only (the parent `AlarmCard` takes the tap) | 6% tint (`DashboardInnerCardStyle.tint`), 8dp corner, `clip → background → padding(5.dp)`, no border, shadow or ripple, text `config.textColor` 11sp (PR #574) |

Call sites:

- Clickable filter chips: `DiaryMainItemAdapter` (main list card tags), `DiaryReadingActivity` (reading screen tags), the 'All' and tag chips of `TagFilterBar` (`TagChip.kt`), `TagFilterAllDialog` (all-tags dialog)
- Read-only chips: `LegacyItemCard` (Compose main card), `DiaryDashboardItemAdapter.bindTags` (dashboard diary card), `TagManagementScreen` (tag management row)
- Alarm tag: the `AlarmCard(alarmTag = ...)` call sites in `AlarmAdapter`, `SettingsScheduleFragment` and `DevComponents`

Dashboard inner cards already drawn by this rule (issues #454 and #488, unchanged in PR #573): `DDayCard`, the day-segment cells of `WritingTimeChart` (selected cell in [3.1](#31-default-policy-writingtimechart)), `StreakRuleChips`, `ChartLegendTagChip`, the daily symbol filter button (`fragment_daily_symbol.xml`, `layout-land/fragment_daily_symbol.xml`), the backup history cards (`page_dashboard_backup_drive.xml`, `page_dashboard_backup_local.xml`, including `gmsProd`), the symbol ranking cards (`fragment_dashboard_rank.xml`), the daily symbol chips (`partial_daily_symbol.xml`), and the location/character-count chips of the dashboard diary card (`item_diary_dashboard.xml`).

### 6.2 XML layouts

| Screen | Layout file | Chip | Clickable | Style and border |
| --- | --- | --- | --- | --- |
| Main list (`DiaryMainItemAdapter`) | `res/layout/item_diary_main.xml` | `locationContainer`, `contentsLengthContainer` | Information-only | `card_dashboard_inner_tint`, no border |
| Main list Compose card (`LegacyDiaryItemCard`) | `res/layout/item_diary_main_mig.xml` | `locationContainer`, `contentsLengthContainer` | Information-only | `card_dashboard_inner_tint`, no border |
| Reading screen (`DiaryReadingActivity`) | `res/layout/fragment_diary_read.xml` | `locationContainer`, `card_contents_counting` | Information-only | `card_dashboard_inner_tint`, no border; the unused `selectableItemBackgroundBorderless` ripple on the inner `LinearLayout` removed |
| Editor portrait (`BaseDiaryEditingActivity`) | `res/layout/partial_edit_contents.xml` | Location chip `FixedCardView` (inner `locationContainer`) | Yes (`requestLocationInfo()`) | `card_dashboard_inner_tint` + `dashboardInnerCardBorder="true"` |
| Editor portrait | `res/layout/partial_edit_contents.xml` | `contentsLengthContainer` | Information-only | `card_dashboard_inner_tint`, no border |
| Editor landscape | `res/layout-land/partial_edit_contents.xml` | Location chip `FixedCardView` (inner `locationContainer`) | Yes (same listener as portrait) | `card_dashboard_inner_tint` + `dashboardInnerCardBorder="true"` |
| Editor landscape | `res/layout-land/partial_edit_contents.xml` | `contentsLengthContainer` | Information-only | `card_dashboard_inner_tint`, no border |
| Dashboard diary card | `res/layout/item_diary_dashboard.xml` | `locationContainer`, `contentsLengthContainer` | Information-only | `card_dashboard_inner_tint` (issue #454, unchanged) |
| Daily symbol filter button | `res/layout/fragment_daily_symbol.xml`, `res/layout-land/fragment_daily_symbol.xml` | `FixedCardView` wrapping `editSymbolFilter` | Yes (opens the symbol picker) | `card_dashboard_inner` + `dashboardInnerCardBorder="true"` (issue #488) |

### 6.3 Chip typography: 85% of the global font size and immediate updates

The tag chip (`TagChip`), the location chip (`locationLabel`) and the character-count chip (`contentsLength`) apply font style and size by the same rules.

- **Size — 85% of the global font size:** one constant, `FONT_SIZE_RATIO_S = 0.85F` (`helper/Constants.kt`, the S step of the five shared ratios of issue #615), is read by both Compose and XML. `TagChip` passes `fontSize * FONT_SIZE_RATIO_S` to `SimpleText` (keeping `lineSpacingScaleFactor = 1F` and the single line `maxLines = 1`), and `Context.initTextSize()` sets `R.id.locationLabel` and `R.id.contentsLength` to `settingFontSizeSp * FONT_SIZE_RATIO_S` (replacing `0.7F`). `initTextSize()` computes the size once per `TextView` and `SimpleText` draws the value it is given, so nothing is scaled twice.
- **Immediate font style — Compose:** `TagChip` takes `fontFamily` and `fontSize` parameters (defaulting to the current setting as `SimpleText` does). `TagFilterBar`, `TagFilterAllDialog` and `TagManagementScreen` pass them straight down, and `MainBottomSheet` hands its `fontFamily` and `fontSize` to `TagFilterBar` and `TagFilterAllDialog`. `CompactLayout`, `MediumLayout` and `CalendarContent.SelectedDateEventsSection` hold `fontFamily` and `fontSize` as Compose state and re-read them on `ON_RESUME`, so a font changed in Settings redraws `MainBottomSheet`, `LegacyDiaryItemCard` and their `TagChip`s when the screen returns. Card `ComposeView`s whose `setContent` runs once (`DiaryMainItemAdapter`, `DiaryDashboardItemAdapter`, `LegacyItemCard.bindTags`) hold a `TagChipFontState` as Compose state and call `update()` on every bind, so the chips of a recycled card redraw with the new font too. The legacy main `DiaryMainActivity` refreshes its `mainFontFamily` and `mainFontSize` state in `refreshMainFont()` on `onResume` and rebinds the adapter when the font name or size changed. `PlaceholderFragment` of `DiaryReadingActivity` refreshes its `TagChipFontState` on `onResume` and in `setFontsSize()`.
- **Immediate font style — XML:** `Context.initTextSize()` only changes the size, so each screen applies the font style to the XML chips with `FontUtils.setFontsTypeface()` — `DiaryMainItemAdapter.bindTo()` for the legacy main list, `DiaryDashboardItemAdapter.bindData()` for the dashboard, the `AndroidView` update of `LegacyDiaryItemCard`, and `EasyDiaryActivity.onResume()` across the reading and editor screens.

### 6.4 Chip color: unified on textColor

The tag chip (`TagChip`), the location chip (`locationLabel` and the `locationSymbol` pin icon) and the character-count chip (`contentsLength`) all use `config.textColor`.

- **XML chips:** the `TextView`s of the location and character-count chips are plain `TextView`s rather than `MyTextView` or `FixedTextView`, so the color walk of `Context.updateTextColors()` skipped them and the `android:textColor="?attr/colorPrimary"` baked into the layout showed through. `updateTextColors()` now calls `setTextColor` with the resolved `textColor` on `R.id.locationLabel` and `R.id.contentsLength`, and applies an `SRC_IN` color filter of the same color to the `R.id.locationSymbol` `ImageView`. A `tmpTextColor` override such as the `CustomizationActivity` color preview uses the same value.
- **Coverage:** `android:textColor="?attr/colorPrimary"` is gone from the six chip layouts (`item_diary_main.xml`, `item_diary_main_mig.xml`, `item_diary_dashboard.xml`, `fragment_diary_read.xml`, `partial_edit_contents.xml`, `layout-land/partial_edit_contents.xml`), and the color is set whenever the screen calls `updateTextColors()` (main, dashboard and `LegacyDiaryItemCard` binds, the reading screen's `onViewCreated()`, and the editor's `EasyDiaryActivity.onResume()`).
- **Pin icon:** `ic_map_marker_2` is a white bitmap drawable, and the old `changeDrawableIconColor(config.primaryColor, R.drawable.ic_map_marker_2)` call filtered a drawable instance fetched on the spot and thrown away, so it never reached the `locationSymbol` `ImageView` (it could at most touch the `BitmapDrawable` constant state in the resource cache). Those calls are removed and the `locationSymbol` `ImageView` takes `config.textColor` through its color filter.

## 7. Related container: TimelineFilterPanel

`TimelineFilterPanel` (`presentation/timeline/components/TimelineFilterPanel.kt`) is not a card but the filter panel that hangs under the action bar of the timeline screen, so the inner-card rules do not apply to it. PR #573 aligned the panel with the `MainBottomSheet` theme tokens: background `Color(context.config.backgroundColor)`, 1dp `primaryColor` border, 15dp shadow, 8dp bottom corners (`ROUNDED_CORNER_SHAPE_SIZE`), placeholder `textColor` at 60%, and unfocused field border `textColor` at 40%. Because the panel is flush against the action bar at the top, it is the upside-down `MainBottomSheet` with rounded corners only on the bottom edge, and it sits in the same Compose tree with no RecyclerView card behind it, so it does not carry the tap-swallowing clickable. PR #574 unified `MainBottomSheet` onto one `sheetShape` (top `8dp`, bottom `0dp`) for its shadow, background and border, so this panel is that shape flipped upside down.

## 8. Out-of-scope follow-ups

This document settles the base rules (option A) for components inside a card, the selected-state emphasis rules ([section 3](#3-selected-state-emphasis-rules)), the follow-ups completed in PR #574, and the outer-card and ripple cleanup completed in PR #575. With outer cards also settled in PR #575, what remains is tracked in issue [#572](https://github.com/hanjoongcho/aaf-easydiary/issues/572).

Completed in PR #575:

- **Outer-card elevation unified at `2dp`** — the Compose outer cards reused the corner radius constant (`ROUNDED_CORNER_SHAPE_SIZE` = 8dp) as their elevation; they now use `ComposeConstants.CARD_ELEVATION_DP = 2F`, matching the 2dp that the XML card policy (`Context.updateCardViewPolicy()` on `ItemCardView` and `CardView`) gives a card. Applied to `SwitchSettingCard` (3), `FontSettingCard` (3), `SimpleSettingCard`, `RadioSettingCard`, `SymbolSettingCard`, `AlarmSettingCard`, `AlarmPermissionWarningCard`, `CompactLayout` (2), `MediumLayout`, `CalendarContent`, `TreeComponent` and `Demo1Activity` (2). Inner cards stay `0dp`. Compose outer cards keep `2dp` regardless of `enableCardViewPolicy` (an XML card goes to `0dp` when the policy is off).
- **XML main and timeline card ripple fixed** — the `ItemCardView` of the main list (`item_diary_main.xml`) and the diary card of the timeline (`item_timeline.xml`) now have a `diary_card` id, and the click and long-click listeners moved from the outer root (`item_holder`) onto the card itself, which holds the `?attr/selectableItemBackground` foreground. Tapping the card now draws the ripple inside its 8dp rounded corners. The timeline date header and timeline lines still open the entry through the root listener without a ripple.
- **`CustomCircleIconButton` ripple contrast** — the `rippleColor` default changed from `Color.White` to `Color? = null` and resolves to `Color.Black` when `containerColor.luminance() > 0.5f` and `Color.White` otherwise. The ripple stays visible on light primary presets such as `Red_100` (luminance 0.70) and `Yellow_100` (0.93), and a caller's `rippleColor` still wins.
- **Chip font at `85%` with immediate updates** — unified the label size of `TagChip`, the location chip and the character-count chip to 85% of the global font size setting (`FONT_SIZE_RATIO_S = 0.85F`); Compose passes `fontFamily` and `fontSize` (as parameters or `TagChipFontState`) and XML reads the same constant in `initTextSize()` and applies `FontUtils.setFontsTypeface()`, so font style and size follow a settings change at once. Details in [6.3](#63-chip-typography-85-of-the-global-font-size-and-immediate-updates).
- **Location and character-count chip color unified on `textColor`** — the text and pin color of the location chip (`locationLabel`, `locationSymbol`) and the character-count chip (`contentsLength`) now follow `config.textColor` instead of the layout's `?attr/colorPrimary`. `Context.updateTextColors()` handles the two `TextView`s and the `locationSymbol` `ImageView`, the six chip layouts drop `android:textColor="?attr/colorPrimary"`, and the ineffective `changeDrawableIconColor(color, resourceId)` calls that tinted `ic_map_marker_2` with the primary color are removed. Details in [6.4](#64-chip-color-unified-on-textcolor).

Remaining:

- Settling and applying the rules for the remaining components inside cards — including which exception in [3.2](#32-explicit-exceptions) records the selected state of the dashboard `StreakRuleChip` (primary solid + white text)
