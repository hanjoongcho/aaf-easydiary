# Inner Card and Chip UI Policy

**English** · [한국어](inner-card-policy.ko.md)

This document is the single source of truth (SSOT) for the UI rules of components placed **inside** a card — inner cards and chips. It records which tokens draw their background, elevation, corner radius, border and ripple, and how a clickable element is told apart from an information-only one. The starting point is issue #454, which unified the dashboard inner cards onto a flat primary tint, and issue #488, which gave only the clickable inner cards a faint 1dp border; PR #573 applied the same rules to the linked diary inner card, tag chips, and the location and character-count chips.

- **Baseline:** PR #573 head `074abfb24` (`chore/linked-diary-inner-card-dashboard-policy`)
- **Definition files:** `app/src/main/java/me/blog/korn123/easydiary/helper/DashboardInnerCardStyle.kt`, `app/src/main/java/me/blog/korn123/easydiary/views/FixedCardView.kt`, `app/src/main/res/values/styles.xml` (`card_dashboard_inner_tint`, `card_dashboard_inner`), `app/src/main/res/values/attrs.xml` (`dashboardInnerCardBorder`), `app/src/main/res/values/dimens.xml` (`dashboard_card_radius_inner`)
- **Read together with:** [Architecture](../architecture.en.md), [issue #572 audit](https://github.com/hanjoongcho/aaf-easydiary/issues/572)

## Contents

- [1. Scope](#1-scope)
- [2. Core tokens (option A)](#2-core-tokens-option-a)
- [3. Agreed exceptions](#3-agreed-exceptions)
- [4. XML implementation rules](#4-xml-implementation-rules)
- [5. Components applied in this PR](#5-components-applied-in-this-pr)
  - [5.1 Compose components](#51-compose-components)
  - [5.2 XML layouts](#52-xml-layouts)
- [6. Related container: TimelineFilterPanel](#6-related-container-timelinefilterpanel)
- [7. Out-of-scope follow-ups](#7-out-of-scope-follow-ups)

## 1. Scope

Applies to components placed inside a card that have a small surface of their own (inner cards and chips), both clickable elements and information-only elements.

- Dashboard inner cards (issues #454 and #488)
- The linked diary inner card `LegacyDiarySubItemCard` in the reading screen
- Tag chips `TagChip`, `TagFilterAllChip`, `CompactTagChip`
- Location and character-count chips of the main list, reading screen, editor and dashboard diary card
- Icon inner cards placed inside a card, such as the daily symbol filter button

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
| Clickable | 6% tint (selected states in [section 3](#3-agreed-exceptions)) | 1dp at 18% | Ripple clipped to the corner | Runs the action |
| Read-only / information-only | 6% tint | None | None | Swallowed, so it does not leak to the parent card (no action) |

Even a read-only element may need to swallow a tap that would otherwise fall through to its parent card. It does so with `Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})`. A dashboard diary card, for example, opens the entry through the pager's page click listener, so a tag chip that did not take the tap would open the entry when tapped. This is the same pattern `MainBottomSheet` uses for its background.

## 3. Agreed exceptions

- **Selected filter `TagChip`:** background `primaryColor` solid, white text, border `Color.Transparent`. An active filter shows "filtering by this tag right now" as one solid, high-contrast chip, clearly apart from the 6% unselected chip. Drawing the unselected border on the selected chip would put an 18% gray ring around the black chip on the Dark preset (primary `#000000`), looking like a double border, so the selected chip draws no border. The 'All' chip of `TagFilterBar` is also a `TagChip`, so it takes the same selected look while no filter is active.
- **`TagFilterAllChip`:** an icon-only search chip with no selected state, so it always takes the unselected surface (6% tint + 1dp 18% border + clipped ripple) with a `primaryColor` icon. It shares the corner radius and height of the tag chips.
- **`CompactTagChip` (dashboard Tags Top 10 chart):** the chosen tag takes a 16% tint of its tag color (`CHOSEN_ROW_ALPHA = 0.16F`). This is an exception tied to the chart legend; the border stays 1dp at 18% whether chosen or not.
- **Read-only `TagChip`:** omitting `onClick` (default `null`) makes the chip a read-only label with no border and no ripple that only swallows the tap. Call sites choose between a clickable filter chip and a read-only label just by passing `onClick` or leaving it out.

## 4. XML implementation rules

- **Style:** an XML inner card uses `style="@style/card_dashboard_inner_tint"`. The style sets `cardCornerRadius=@dimen/dashboard_card_radius_inner` (8dp), `cardElevation=0dp`, `cardUseCompatPadding=false`, `fixedAppcompatPadding=false` and `dashboardInnerCard=true`. `card_dashboard_inner` is the parent style that adds `contentPadding 5dp` and `android:foreground="?attr/selectableItemBackground"`.
- **Do not use `app:fixedAppcompatPadding="true"`:** `Context.updateCardViewPolicy()` turns that flag into `useCompatPadding=true`, `cardElevation=3dp` and 3dp margins on all sides. A `FixedCardView` with neither `applyCardBackgroundColor` nor `dashboardInnerCard` matches no branch at all, so the CardView default background (white on the light theme) shows through. An inner card's background comes only from the style and the code tint.
- **Border attribute:** add `app:dashboardInnerCardBorder="true"` only on an XML inner card that has a click listener. `Context.updateCardViewPolicy()` hands `DashboardInnerCardStyle.borderColor(...)` to `FixedCardView`, and `FixedCardView.onDrawForeground` strokes 1dp inside the card's rounded corner. Do not set it on information-only inner cards.
- **Ripple attributes:** keep a ripple attribute such as `android:foreground="?attr/selectableItemBackgroundBorderless"` only on chips that have a real click listener, and remove it from information-only chips (including a leftover attribute that had no effect).
- **Compose modifier order:** `clip(shape)` → `background(tint)` → `[border(1.dp, borderColor, shape)]` → `clickable`/`combinedClickable` → `padding`. Do not rely on the Material3 `Card` default elevation or click structure; draw the surface with `Box` + `clip` so the ripple is clipped inside the 8dp corner.

## 5. Components applied in this PR

### 5.1 Compose components

| Component | File | Clickable | Applied |
| --- | --- | --- | --- |
| `LegacyDiarySubItemCard` | `presentation/main/components/LegacyItemCard.kt` | Tap (open linked diary), long-press (unlink) | 6% tint, 1dp 18% border, `combinedClickable` inside `clip(8dp)`, flat `Box`, 8dp corner |
| `TagChip` — filter chip (`onClick` given) | `presentation/components/TagChip.kt` | Yes | Unselected: 6% tint + 1dp 18% border + clipped ripple / Selected: primary solid + white text + no border |
| `TagChip` — read-only (`onClick` omitted) | `presentation/components/TagChip.kt` | No | 6% tint, no border, no ripple, swallows the tap |
| `TagFilterAllChip` | `presentation/components/TagChip.kt` | Yes (opens the all-tags search dialog) | 6% tint + 1dp 18% border + clipped ripple, `primaryColor` icon |
| `CompactTagChip` | `presentation/statistics/components/TagTopTenChart.kt` | Yes (chooses a tag) | Unselected: 6% tint + 1dp 18% border + ripple / Chosen: 16% tint of the tag color (exception) |

Call sites:

- Clickable filter chips: `DiaryMainItemAdapter` (main list card tags), `DiaryReadingActivity` (reading screen tags), the 'All' and tag chips of `TagFilterBar` (`TagChip.kt`), `TagFilterAllDialog` (all-tags dialog)
- Read-only chips: `LegacyItemCard` (Compose main card), `DiaryDashboardItemAdapter.bindTags` (dashboard diary card), `TagManagementScreen` (tag management row)

Dashboard inner cards already drawn by this rule (issues #454 and #488, unchanged in this PR): `DDayCard`, the day-segment cells of `WritingTimeChart`, `StreakRuleChips`, `CompactTagChip`, the daily symbol filter button (`fragment_daily_symbol.xml`, `layout-land/fragment_daily_symbol.xml`), the backup history cards (`page_dashboard_backup_drive.xml`, `page_dashboard_backup_local.xml`, including `gmsProd`), the symbol ranking cards (`fragment_dashboard_rank.xml`), the daily symbol chips (`partial_daily_symbol.xml`), and the location/character-count chips of the dashboard diary card (`item_diary_dashboard.xml`).

### 5.2 XML layouts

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

## 6. Related container: TimelineFilterPanel

`TimelineFilterPanel` (`presentation/timeline/components/TimelineFilterPanel.kt`) is not a card but the filter panel that hangs under the action bar of the timeline screen, so the inner-card rules do not apply to it. PR #573 aligned the panel with the `MainBottomSheet` theme tokens: background `Color(context.config.backgroundColor)`, 1dp `primaryColor` border, 15dp shadow, 8dp bottom corners (`ROUNDED_CORNER_SHAPE_SIZE`), placeholder `textColor` at 60%, and unfocused field border `textColor` at 40%. Because the panel is flush against the action bar at the top, it is the upside-down `MainBottomSheet` with rounded corners only on the bottom edge, and it sits in the same Compose tree with no RecyclerView card behind it, so it does not carry the tap-swallowing clickable.

## 7. Out-of-scope follow-ups

This PR settles the base rules (option A) for components inside a card. The rest is tracked in the audit of issue [#572](https://github.com/hanjoongcho/aaf-easydiary/issues/572) and its follow-up issues:

- Unifying the outer-card elevation — XML `CardView`/`ItemCardView` 2dp (`enableCardViewPolicy`) vs Compose `Card` 8dp
- The `MainBottomSheet` corner mismatch — 15dp shadow shape, top-only 8dp background, four-corner 8dp border
- The hardcoded white background of the `AlarmCard` tag
- Double-clickable setting cards (`Card(onClick)` + `.clickable` in `SwitchSettingCard` and `AlarmSettingCard`) and the different click implementation of `SymbolSettingCard`
- Moving `TagChip` onto `SimpleText` (it currently uses Material `Text` fixed at 12sp)
- Whether to unify selected-state emphasis onto the dashboard chart rule (primary 14% tint + 1dp primary border)
- Tidying stale call-site comments such as "Room for the 2dp shadow of a chip" left behind after the shadows were removed
- Settling and applying the rules for the remaining components inside cards
