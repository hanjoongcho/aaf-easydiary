# Font Size Policy

**English** · [한국어](font-size-policy.ko.md)

This document is the single source of truth (SSOT) for how the app decides the text size of every UI text. It records what the global font size setting (`config.settingFontSize`) stores and which range it has, how XML views (`Context.initTextSize`) and Compose (`SimpleText`) apply that setting, how a change reaches screens that are already open, the exceptions that give the setting a relative multiplier or offset (the 85% chip, and others), the places that use fixed sizes, and the heading and code size rules of Markdown (Markwon). The starting points are PR #575 (commit `8a49aa672`), which unified the chip font at 85% of the global font size and applied font style immediately, and issue #480 (PR #481), which brought a font size or font style changed in Settings to the main screen, bottom sheet and diary cards already on screen.

- **Baseline:** `develop` @ `88eaf29f2` (after PR #577 merged)
- **Definition files:** `app/src/main/java/me/blog/korn123/easydiary/helper/Constants.kt` (`SUPPORT_LANGUAGE_FONT_SIZE_DEFAULT_DP = 20`, `UN_SUPPORT_LANGUAGE_FONT_SIZE_DEFAULT_SP = 15`, `CHIP_FONT_SIZE_RATIO = 0.85F`, `SETTING_FONT_SIZE = "font_size"`), `app/src/main/java/me/blog/korn123/easydiary/helper/Config.kt` (`settingFontSize`), `app/src/main/java/me/blog/korn123/easydiary/extensions/Context.kt` (`initTextSize`, `updateTextSize`, `applyMarkDownPolicy`), `app/src/main/java/me/blog/korn123/easydiary/presentation/components/SimpleText.kt`, `app/src/main/java/me/blog/korn123/easydiary/views/FixedTextView.kt`, `app/src/main/java/me/blog/korn123/easydiary/presentation/settings/components/FontSettingCard.kt` (`FontSize`), `app/src/main/java/me/blog/korn123/easydiary/utils/FontUtils.kt` (`checkFontSetting`), `app/src/main/java/me/blog/korn123/easydiary/presentation/components/TagChip.kt` (`TagChipFontState`)
- **Read together with:** [Inner card and chip UI policy](inner-card-policy.en.md), [Architecture](../architecture.en.md), [Font settings manual](../manual/settings/font-settings.en.md)

## Contents

- [1. Scope](#1-scope)
- [2. Global font size setting](#2-global-font-size-setting)
  - [2.1 Stored value and default](#21-stored-value-and-default)
  - [2.2 Range and unit of the setting card](#22-range-and-unit-of-the-setting-card)
  - [2.3 Pixel basis and the system font size](#23-pixel-basis-and-the-system-font-size)
- [3. XML implementation rules: initTextSize](#3-xml-implementation-rules-inittextsize)
  - [3.1 Traversal rules](#31-traversal-rules)
  - [3.2 Overload and offset helper](#32-overload-and-offset-helper)
- [4. Compose implementation rules: SimpleText](#4-compose-implementation-rules-simpletext)
- [5. Immediate update of a setting change](#5-immediate-update-of-a-setting-change)
  - [5.1 Compose](#51-compose)
  - [5.2 XML](#52-xml)
- [6. Relative multiplier exceptions](#6-relative-multiplier-exceptions)
  - [6.1 Policy multipliers](#61-policy-multipliers)
  - [6.2 Statistics chart multipliers](#62-statistics-chart-multipliers)
- [7. Fixed font sizes](#7-fixed-font-sizes)
  - [7.1 Compose fixed sizes](#71-compose-fixed-sizes)
  - [7.2 XML fixed sizes](#72-xml-fixed-sizes)
  - [7.3 Widget, page indicator, export](#73-widget-page-indicator-export)
- [8. Markdown (Markwon) font sizes](#8-markdown-markwon-font-sizes)
  - [8.1 Heading multipliers](#81-heading-multipliers)
  - [8.2 Code sizes](#82-code-sizes)
  - [8.3 Inheritance and order of application](#83-inheritance-and-order-of-application)
  - [8.4 Other Markwon call sites](#84-other-markwon-call-sites)
- [9. Rules for new UI text](#9-rules-for-new-ui-text)
- [10. Cleanup candidates (not yet policy)](#10-cleanup-candidates-not-yet-policy)

## 1. Scope

Every text the app draws is in scope — the XML layouts and Jetpack Compose components of the diary list, dashboard, reading screen, editor, timeline, calendar, statistics, settings, dialogs and lock screens, and the Markdown rendering (Markwon) of diary contents. Home screen widgets, the gallery and postcard date stamps, PDF export and the settings manual Markdown viewer set their own sizes and are described separately in [7.3](#73-widget-page-indicator-export) and [8.4](#84-other-markwon-call-sites). The font name, weight and line spacing settings are covered by the [Font settings manual](../manual/settings/font-settings.en.md); of those, this document mentions only the Compose line height that is computed together with the text size, in [section 4](#4-compose-implementation-rules-simpletext).

## 2. Global font size setting

The size of every variable text comes from one value, `config.settingFontSize`. Its unit is **px (Float)**, not sp or dp.

### 2.1 Stored value and default

| Item | Value | Defined by |
| --- | --- | --- |
| Preference key | `SETTING_FONT_SIZE = "font_size"` (legacy SharedPreferences, Float) | `helper/Constants.kt:656` |
| Getter and setter | `Config.settingFontSize: Float` | `helper/Config.kt:118-120` |
| Value the getter returns when the key is absent | `dpToPixelFloatValue(20F)` — 20dp in px | `helper/Config.kt:119`, `helper/Constants.kt:636` (`SUPPORT_LANGUAGE_FONT_SIZE_DEFAULT_DP = 20`) |
| Value actually stored on first launch | `spToPixelFloatValue(15F)` — 15sp in px | `utils/FontUtils.kt:73-84` (`checkFontSetting` → `initDefaultFontSetting`), `helper/Constants.kt:637` (`UN_SUPPORT_LANGUAGE_FONT_SIZE_DEFAULT_SP = 15`) |
| First value shown in the setting card | `15.0 sp` | `presentation/settings/components/FontSettingCard.kt:309,337` |

On first launch `FontUtils.checkFontSetting()` (`activities/DiaryMainActivity.kt:392`) writes 15sp converted to px when the `font_size` key is absent. The first value the user sees is therefore 15.0 sp. The 20dp-in-px default of the `Config` getter is only used before `checkFontSetting()` writes the key. `initNanumPenFontSetting` is commented out at its call site (`utils/FontUtils.kt:198`) and is not used.

### 2.2 Range and unit of the setting card

The **global font size** card `FontSize` (`presentation/settings/components/FontSettingCard.kt:258-377`) on Settings → Font changes `settingFontSize`.

| Item | Value | Defined by |
| --- | --- | --- |
| Range | 10.0 – 35.0 sp (`coerceIn(10f, 35f)`) | `FontSettingCard.kt:321,346` |
| Unit and step | 0.5 sp per tap of the − / + `IconButton` (no slider) | `FontSettingCard.kt:315-360` |
| Stored value | `round(spToPixelFloatValue(newSp) * 10) / 10` px | `FontSettingCard.kt:322,347` |
| Display | `fontSize.toSp()` formatted as `%.1f sp` | `FontSettingCard.kt:309,337` |
| Screen state | `SettingsViewModel._fontSize: MutableStateFlow<Float>` | `presentation/settings/SettingsViewModel.kt:132-137` |

`SettingsFontFragment` calls `setFontsStyle()` (the typeface) and `settingsViewModel.setFontSize(fontSizePixel)` from the card callback (`fragments/SettingsFontFragment.kt:170-183`).

### 2.3 Pixel basis and the system font size

- The setting is entered and shown in sp, but stored and applied in **px**. XML sets `TypedValue.COMPLEX_UNIT_PX` and Compose `SimpleText` converts `fontSize.toDp().toSp()`, so app text is drawn at the configured px value regardless of the device system font size (font scale).
- In contrast, an `sp` written directly in a layout (for example `basic_text_extra_small` 11sp, or Compose `14.sp`) follows the device font scale wherever `initTextSize` does not reach. A `dp` size in XML (`10dp`, `13dp`, and so on) is on the dp scale and ignores the device font scale.
- The sp shown in the setting card and the ±0.5 sp step go through the current device font scale (`fontSize.toSp()`, `spToPixelFloatValue`). The same stored px value shows as a different sp on a device with a different font scale.

## 3. XML implementation rules: initTextSize

`Context.initTextSize(viewGroup, fontSize = config.settingFontSize)` (`extensions/Context.kt:1864-1906`) walks a screen's ViewGroup depth-first and sets the size of its TextViews. XML screens call it from `EasyDiaryActivity.onResume()` (`activities/EasyDiaryActivity.kt:76`), `Fragment.updateFragmentUI()` (`extensions/Fragment.kt:24`), list adapter binds and the `onResume` of individual screens.

### 3.1 Traversal rules

| View encountered | Handling |
| --- | --- |
| `FixedTextView` with `applyGlobalSize = true` (the default) | `settingFontSize` px as it is (`:1878-1879`; the default is in `views/FixedTextView.kt:10-17`) |
| `FixedTextView` with `applyGlobalSize = false` | Left alone — the layout or style size stays fixed ([7.2](#72-xml-fixed-sizes)) |
| `Button` | Left alone (`:1882`) — a button keeps its layout or theme size |
| `TextView` with `tag == "tabTitle"` | Left alone (`:1885`) — `SymbolTabStrip` tabs apply `settingFontSize × 0.7` px themselves ([6.1](#61-policy-multipliers)) |
| `TextView` whose text equals the `dashboard_title` string | Left alone (`:1886`) |
| `TextView` with `id == contentsLength` or `locationLabel` | `settingFontSize × CHIP_FONT_SIZE_RATIO` (0.85) px (`:1888-1891`) — [6.1](#61-policy-multipliers) |
| `TextView` with `id == symbolTextArrow` | Left alone (`:1893`) — the `10dp` `▼` arrow on the editor's symbol row |
| `TextView` with `id == createdDate` | Left alone (`:1895`) — the gallery and postcard date stamp |
| Any other `TextView` (plain `TextView`, `MyTextView`, `MyEditText`, `EditText`) | `settingFontSize` px (`:1897-1898`) |
| `ViewGroup` | Descend into children and repeat the rules (`:1901-1902`) |

- Every `setTextSize` call uses `TypedValue.COMPLEX_UNIT_PX` (`:1879,1890,1898,1915`).
- Once `initTextSize` has run, the `android:textSize` a layout writes on a plain `TextView` or `MyTextView` is overwritten with `settingFontSize`. For example the main toolbar chip `text_task_todo_chip` at `12sp` (`layout/activity_diary_main.xml:43`, `layout-land/activity_diary_main.xml:50`) and `text_alarm_days` at `16sp` in the schedule dialog (`layout/dialog_alarm.xml:41`; `fragments/SettingsScheduleFragment.kt:535` calls `initTextSize(root)`) take the configured size. The only XML sizes that stay fixed are the groups in [7.2](#72-xml-fixed-sizes).
- The `if (isNightMode()) return` guard on the first line of `initTextSize` never skips anything, because `isNightMode()` returns `false` in every branch (`extensions/Context.kt:1545-1550`) ([section 10](#10-cleanup-candidates-not-yet-policy)).

### 3.2 Overload and offset helper

- **`Context.initTextSize(textView: TextView)`** (`extensions/Context.kt:1910-1916`): applies `settingFontSize` px unconditionally, with no skips and no 0.85 ratio. Nothing calls it at the baseline commit.
- **`Context.updateTextSize(viewGroup, context, addSize: Int)`** (`:1840-1861`): applies `settingFontSize + addSize` px to every text. It does not skip `Button` and adds the same offset to every TextView. Its only caller is `PostcardActivity` — the font size `SeekBar` gives `addFontSize = progress − 20` (`activities/PostcardActivity.kt:156`, `:163`), a ±20 px offset with `max=40, progress=20` (`layout/activity_postcard.xml:47-48`), applied again on `onResume` (`:202`).

## 4. Compose implementation rules: SimpleText

`SimpleText` (`presentation/components/SimpleText.kt:24-65` for String, `:69-110` for AnnotatedString) is the base of Compose text in the app.

- `fontSize: Float = LocalContext.current.config.settingFontSize` — it takes **px** (`:29,74`).
- It converts px→dp→sp with `with(density) { fontSize.toDp().toSp() }` and draws `TextStyle(fontSize = TextUnit(textUnit.value, Sp))` (`:43-59`). The device font scale cancels out, so the configured px value is what is drawn.
- `lineHeight = textUnit.value × lineSpacingScaleFactor` (`:62`). The default is `config.lineSpacingScaleFactor` (default 1.0F, `helper/Constants.kt:722`; setting range 0.2–1.8 in 0.1 steps, `FontSettingCard.kt:181-225`). A tag chip passes `lineSpacingScaleFactor = 1F` so it does not follow the card line spacing (`TagChip.kt:181-188`).
- `fontFamily` defaults to `FontUtils.getComposeFontFamily(context)` (`null` in inspection mode), `fontWeight` defaults to `FontWeight.Normal` and `alpha` to `1.0f`.

Components that draw a Material3 `Text` or `BasicTextField` themselves pass `fontSize` on their own.

| How the size is applied | Components (examples) |
| --- | --- |
| `settingFontSize` as it is (parameter default, Compose state or `SimpleText` default) | Setting cards (`SwitchSettingCard`, `SimpleSettingCard`, `FontSettingCard`, `AlarmSettingCard`), `MainBottomSheet` (`:77`), `CollapsedBottomSheetButton` (`:42`), `TagFilterAllDialog` body, `TagManagementScreen` (`:84`), `MainSearchInput` (`:48`), `TreeComponent` node and search (`:352,435`), `CalendarContent.SelectedDateEventsSection`, `EasyDiaryAlertDialog` body, `CustomElevatedButton` (`Button.kt:60`), `TagChip`/`TagFilterBar`/`TagFilterAllDialog` (`TagChip.kt:133,224`, `TagFilterAllDialog.kt:86`), `LegacyDiaryItemCard` (`LegacyItemCard.kt:95`), `DDayCard` title (`:130`) |
| `settingFontSize` with a multiplier | Chips 0.85, toolbars 1.1 / 1.2 / 1.3 / 0.9, symbol tabs 0.7, D-Day sub-lines 0.70, tree sub-line 0.8, streak card 1.6 / 0.85 / 0.9, statistics chart multipliers ([section 6](#6-relative-multiplier-exceptions)) |
| Fixed sp or dp | Dialog button 14sp, lock screens 16dp / 14dp, calendar day 11sp / 8sp, streak card title 17sp, etc. ([7.1](#71-compose-fixed-sizes)) |

Note that `fontSize` is in px. Converting it to px before passing it to `SimpleText` (`10.sp.toPx()`, `16.dp.dpToPx()`) keeps it in the system; bypassing `SimpleText` and writing `TextStyle(fontSize = 13.sp)` directly produces the fixed sizes of [7.1](#71-compose-fixed-sizes).

## 5. Immediate update of a setting change

Changing the size in Settings stores `ctx.config.settingFontSize = roundedPixel` on the spot (`FontSettingCard.kt:323,348`). A font size change does not recreate activities (a backup restore sets `updatePreference` and reopens the screen from `EasyDiaryActivity.onResume` — `extensions/Context.kt:2186`, `activities/EasyDiaryActivity.kt:70-71` — which is different). Each screen reads the new value when it becomes active again and applies it to text already drawn (issue #480).

### 5.1 Compose

- **Inside Settings:** `SettingsFontFragment` reads the `SettingsViewModel.fontSize` StateFlow with `collectAsState()` and passes it to the `FontSize`, `LineSpacing` and other cards (`fragments/SettingsFontFragment.kt:135-183`). A − / + tap immediately redraws the card's title, description and `sp` readout at the new size.
- **Main screen (`activities.DiaryMainActivity`, the launcher target):** `mainFontSize`, `mainFontFamily` and `mainFontName` are Compose state (`activities/DiaryMainActivity.kt:194-203`). `refreshMainFont()` (`:476-497`), called from `onResume()` (`:539`), compares `config.settingFontSize` with `mainFontSize`; when it differs it updates the state and calls `diaryMainItemAdapter?.notifyDataSetChanged()` to rebind the diary cards. The state is handed to `MainBottomSheet(fontSize = mainFontSize)` (`:1184`) and `CollapsedBottomSheetButton(fontSize = mainFontSize)` (`:1253`), and a rebound card takes the new size through `initTextSize` and `TagChipFontState.update()`.
- **`TagChipFontState`** (`presentation/components/TagChip.kt:58-90`): the chip row of a `ComposeView` whose `setContent` runs once (`DiaryMainItemAdapter:163,405`, `DiaryDashboardItemAdapter:225-260`, `LegacyItemCard:355-365,424`, `DiaryReadingActivity:1171,1192,1595`) holds the font name and size as Compose state and calls `update(context)` on each bind and `onResume`, changing the state only when the value differs.
- **Compose layout screens:** `CompactLayout` (`:123-132`, `:370-379`), `MediumLayout` (`:120-129`) and `CalendarContent.SelectedDateEventsSection` (`:350-353`) hold `fontSize` and `fontFamily` as Compose state and re-read `config.settingFontSize` in `LifecycleEventEffect(Lifecycle.Event.ON_RESUME)`. That value is passed to `MainBottomSheet`, `TagFilterBar`, `TagFilterAllDialog`, `LegacyDiaryItemCard` and `TagChip`. These Compose layouts are used by `presentation.main.DiaryMainActivity` (`presentation/main/DiaryMainActivity.kt:136,164`) and by the calendar and developer screens.

### 5.2 XML

- **Across the app:** `EasyDiaryActivity.onResume()` runs `initTextSize`, `updateTextColors`, `updateAppViews` and `updateCardViewPolicy` on `getMainViewGroup()` (`R.id.main_holder` when present, otherwise `R.id.compose_view`) and applies the typeface again with `FontUtils.setFontsTypeface` (`activities/EasyDiaryActivity.kt:64-88`). `StatisticsActivity.applyUIConfig()` (`:173-186`) and `CustomizationActivity` (`:60`) run the same sequence directly.
- **Fragments and dialogs:** `Fragment.updateFragmentUI()` calls `initTextSize` (`extensions/Fragment.kt:20-30`). The reading screen's `PlaceholderFragment` refreshes the chips in `onResume` with `tagChipFontState.update()` and the XML in `setFontsSize()` with `initTextSize(rootView)` (`activities/DiaryReadingActivity.kt:1190-1193`, `:1593-1596`). `Context.updateAlertDialog` calls `initTextSize` on the message layout (`extensions/Context.kt:1411-1417`); a customView dialog has its caller do it (`fragments/SettingsScheduleFragment.kt:535`, `fragments/BackupPasswordDialogs.kt:90,232`, `presentation/dday/DDayDialog.kt:84`, `fragments/SettingsLocalBackupFragment.kt:721`, `fragments/SettingsGMSBackupFragment.kt:879`).
- **List cards:** `DiaryMainItemAdapter.bindTo` (`:223-225`), `DiaryDashboardItemAdapter.bindData` (`:83-85`), `TimelineItemAdapter` (`:92`), `DiaryCalendarItemAdapter` (`:88`), `TimelineItemCard` (`:89`) and `LegacyDiaryItemCard` (`LegacyItemCard.kt:136`, given the parent Compose state's `fontSize`) apply the size on every bind, and the reading screen reapplies it whenever the contents change, such as after a decryption.
- When the main list rebinds its cards, `DiaryMainActivity` calls `applyMarkDownPolicy` again (`DiaryMainItemAdapter.kt:265`), so the code size of Markdown contents in the cards also takes the new setting.

## 6. Relative multiplier exceptions

The places that multiply the global setting or add a px offset to it are exactly the list below. Each multiplier is a named constant or an inline number defined only at that site.

### 6.1 Policy multipliers

| Target | Multiplier | Defined by | Note |
| --- | --- | --- | --- |
| Tag chip, location chip, character-count chip (`TagChip`, XML `contentsLength` and `locationLabel`) | ×0.85 | `CHIP_FONT_SIZE_RATIO = 0.85F` (`helper/Constants.kt:645`), `TagChip.kt:139`, `Context.kt:1890` | PR #575. Compose and XML read the one constant. The chip line height is fixed at `lineSpacingScaleFactor = 1F` |
| Symbol picker tab title (`SymbolTabStrip`) | ×0.7 | `TAB_TEXT_SIZE_RATIO = 0.7f` (`views/SymbolTabStrip.kt:124,272`) | Excluded from `initTextSize` by `tag == "tabTitle"`; the tab `TextView` calls `setTextSize(PX)` itself |
| Small toolbar title and subtitle (`EasyDiaryActionBar`) | ×1.1 and ×0.9 | inline (`TopAppBar.kt:84,106`) | Multiplied onto `settingFontSize` px after `toDp().toSp()` |
| Large toolbar title and subtitle (`EasyDiaryLargeActionBar`) | Title ×1.2 (with subtitle) or ×1.3 (no subtitle); subtitle ×0.9 | inline (`TopAppBar.kt:191,213`) | Same method |
| Dialog title (`EasyDiaryAlertDialog`) | ×1.0 | `TITLE_FONT_SIZE_SCALE = 1.0F` (`EasyDiaryAlertDialog.kt:92,212`) | Same size as the body. The KDoc "1.2 times" wording is the old value ([section 10](#10-cleanup-candidates-not-yet-policy)) |
| D-Day card date and remaining days | ×0.70 | `SUB_TEXT_SIZE_RATIO = 0.70F` (`DDayCard.kt:131-132,240`) | The title stays `settingFontSize` (`:130,137`) |
| Tree node sub-line and debug status line | ×0.8 | inline (`TreeComponent.kt:489,499`) | The node title stays `settingFontSize` (`:435,480,543`) |
| Streak card current, longest, status | ×1.6 (cap 36sp), ×0.85 (cap 18sp), ×0.9 (cap 16sp) | inline + `MAX_*_FONT_SIZE_SP` (`WritingStreakCard.kt:127,135,148,524-526`) | Capped with `coerceAtMost`. The 0.85F is a separate literal that only matches `CHIP_FONT_SIZE_RATIO` in value |
| Postcard font size slider | ±20 px (addition) | `addFontSize = progress - 20` (`PostcardActivity.kt:156,163,202`, `activity_postcard.xml:47-48`) | `updateTextSize` applies `settingFontSize + addFontSize` px |

### 6.2 Statistics chart multipliers

All four statistics charts start from `labelFontSize = config.settingFontSize` (px) and multiply it by a different factor per element (`SymbolUsageChart.kt:84`, `TagTopTenChart.kt:103`, `WeightLineChart.kt:110`, `WritingTimeChart.kt:122`).

| Chart | Element | Multiplier | Defined by |
| --- | --- | --- | --- |
| `WritingTimeChart` | Day segment cell label, range, count, percent | 0.95, 0.78, 0.9, 0.78, multiplied once more by the cell-fit factor `segmentFontScale` 0.6–1.0 | `WritingTimeChart.kt:462-518,585-591,1162-1166` |
| `WritingTimeChart` | Summary and total | 0.95 and 0.85 (shrunk by `room / slotWidth` when narrow) | `WritingTimeChart.kt:627-671,1158-1159` |
| `WritingTimeChart` | Axis label | 0.78, limited to width ÷ 12 | `WritingTimeChart.kt:750,1155,1157` |
| `TagTopTenChart` | Donut centre value, name, caption | 1.9, 0.95, 0.8, limited to 0.30, 0.13, 0.11 of the hole size | `TagTopTenChart.kt:481-483,812-817` |
| `TagTopTenChart` | Full-width legend name, count, percent | 1.0, 0.95, 0.85 | `TagTopTenChart.kt:591-610,822-823` |
| `TagTopTenChart` | Compact chip name, count, percent | 0.9, 0.85, 0.8 | `TagTopTenChart.kt:708-724,824-826` |
| `SymbolUsageChart` | Rank digit and more line | 0.9 and 0.85 | `SymbolUsageChart.kt:269,321,416,428` |
| `WeightLineChart` | Axis label, value, legend, tooltip | 0.78 (capped at width ÷ 9), 0.72, 0.72, 0.78 | `WeightLineChart.kt:239,294,329,528-533,945-949` |

Every chart multiplier is a `private const` inside its chart file and none lives in `Constants.kt`. The only lower bound on a multiplier is `SEGMENT_FONT_SCALE_MIN = 0.6F` in `WritingTimeChart` (`:1166`); every other bound is an upper limit.

## 7. Fixed font sizes

These are the places that do not follow the global setting and fix an sp, dp or px size. The sizes below are the fixed sizes verified at the baseline commit.

### 7.1 Compose fixed sizes

| Component | Defined by | Size | Note |
| --- | --- | --- | --- |
| `EasyDiaryDialogButton` | `EasyDiaryAlertDialog.kt:179,218` | 14 sp | Dialog button. The body `SimpleText` follows the setting |
| `DDayCard` ADD label | `DDayCard.kt:101,239` | 15 sp | `ADD_LABEL_TEXT_SIZE_SP` |
| `DDayCardFlow` expand/collapse row | `DDayCardFlow.kt:54,223` | 15 sp | `TOGGLE_TEXT_SIZE_SP` — commented as the old `basic_text_medium` value moved over |
| `WritingStreakCard` title, rule chip, month, day number | `WritingStreakCard.kt:98,215,301-302,518,521,533-534` | 17, 12, 9, 8 sp | The card title is fixed at 17sp like the dashboard card titles |
| `CalendarContent` day number, "+N", diary label | `CalendarContent.kt:600,611,630,640` | 11, 8, 10 sp | Cards and chips of the selected-date section follow the setting (`:401`) |
| `AlarmSettingCard` alarm tag and time | `AlarmSettingCard.kt:122,154` | 11 and 44 sp | The tag is the 11sp of the inner-card policy (PR #574) |
| `PinLockScreen` guide, boxes, keypad | `PinLockScreen.kt:172,215,364` | 16 dp | Converted with `dpToPx()` |
| `FingerprintLockScreen` guide and change PIN | `FingerprintLockScreen.kt:66,84` | 16 and 14 dp | |
| `CustomElevatedSquareButton` label and badge | `Button.kt:128,142` | 10 and 7 dp | |
| `TagFilterAllDialog` search field | `TagFilterAllDialog.kt:121,235` | 13 sp | The chips of the same dialog follow the setting |
| `TimelineFilterPanel` search field and arrow | `TimelineFilterPanel.kt:356,439` | 13 and 11 sp | The placeholder `SimpleText` of the same panel follows the setting (`:368`) |
| `TimelineScreen` and `TreeComponent` empty-list message | `TimelineScreen.kt:157`, `TreeComponent.kt:196` | 16 sp | |
| `DevSearchComponents` (developer) | `DevSearchComponents.kt:92,108` | 14 sp | |

### 7.2 XML fixed sizes

An XML size that does not follow the setting comes from one of four sources only — (1) a `FixedTextView` with `app:applyGlobalSize="false"` (or a style that carries it), (2) an id or string that `initTextSize` skips ([3.1](#31-traversal-rules)), (3) a layout in a path that never calls `initTextSize`, and (4) a `Button`. Any other `android:textSize` is overwritten with `settingFontSize` the moment `initTextSize` runs.

| Source | Typical element and value | Defined by |
| --- | --- | --- |
| (1) D-Day badge | `text_d_day_count` 11sp (`item_diary_main.xml:51`, `item_diary_main_mig.xml:44`, `item_diary_dashboard.xml:161`, `fragment_diary_read.xml:53`, `item_diary_sub.xml:44`); the timeline badge alone is 13sp (`item_timeline.xml:38`) | `applyGlobalSize="false"` |
| (1) Dashboard card title and description | `@dimen/basic_text_large` 17sp, `basic_text_medium` 15sp, `basic_text_small` 13sp (`fragment_daily_symbol.xml` and land, `fragment_dday.xml` and land, `fragment_dashboard_rank.xml`, `fragment_symbol_barchart.xml`, `fragment_tag_horizontal_barchart.xml`, `fragment_weight_line_chart.xml`, `fragment_writing_barchart.xml`, `item_daily_symbol.xml`, `partial_daily_symbol.xml`, `page_dashboard_backup_drive.xml`, `page_dashboard_backup_local.xml` and their `gmsProd/` copies) | `applyGlobalSize="false"` |
| (1) Styles | `text_dashboard_description` 13sp, `text_dashboard_summary_sub_title` 15sp, `text_popup_menu_item` 15sp | `res/values/styles.xml:226-238,282-292,269-280` — `applyGlobalSize=false` inside the style |
| (1) Dialogs | `dialog_dday.xml:32-83` (15, 17, 13sp), `dialog_alarm.xml:31` time 44sp, `dialog_sync_google_calendar.xml:33,60` 13dp | `applyGlobalSize="false"` |
| (1) Others | `partial_bottom_toolbar.xml:56` 11dp (+land `:56`), `fragment_photo_highlight.xml:36` 13dp, `item_history.xml:35` 13dp, `fragment_diary.xml:39` 13sp, `activity_postcard_viewer.xml:23` `CollapsingTextAppearance.Inverse` 25sp (`styles.xml:73`) | `applyGlobalSize="false"` |
| (2) Skipped ids | `createdDate` (`item_post_card.xml:36`, `item_gallery.xml:30` — no size in the layout, so the TextView default 14sp follows the device scale), `symbolTextArrow` (`partial_edit_contents.xml:89`, `layout-land/partial_edit_contents.xml:74` 10dp), the `dashboard_title` string (`fragment_dday.xml:11`) | [3.1](#31-traversal-rules) |
| (3) Dialogs and popups without `initTextSize` | `setupDialogStuff` dialogs: `dialog_whats_new.xml` 14sp and 12sp, `dialog_action_log.xml` 14sp, `dialog_color_picker.xml` 14sp ×3, `dialog_line_color_picker.xml` 16sp, `dialog_title.xml` 14sp. The `updateAlertDialog` title at 18dp (`Context.kt:1449`). `popup_encryption.xml` 20sp and the `text_number_button` keypad at 23sp (`styles.xml:183`); `layout-land/popup_encryption.xml:20` also has the 20sp description. `dialog_feeling_pager.xml` search field `diarySymbolGuide` 14sp | `Activity.kt:1224-1254` (`setupDialogStuff`); those parents apply only color and typeface (`DiaryReadingActivity.kt:532-538`, `Activity.kt:737`) |
| (3) Widgets | `widget_item_diary_main.xml` 16, 13, 11sp (`@dimen/widget_text_title`, `_body`, `_meta`), `widget_diary_main.xml` and `layout-v29/widget_diary_main.xml` 16sp (`bigger_text_size`) | RemoteViews — [7.3](#73-widget-page-indicator-export) |

### 7.3 Widget, page indicator, export

- **Home screen widget:** `DiaryMainWidgetFactory`'s `widget_item_diary_main.xml` is fixed at 16, 13 and 11sp (`widget_text_title`, `_body`, `_meta` in `res/values/dimens.xml`), and the empty widget `widget_diary_main.xml` at 16sp. A widget never goes through the app process's `initTextSize`.
- **Gallery and postcard date stamp:** `createdDate` is skipped by `initTextSize` and stays at the TextView default size, while `timeStampView` in `GalleryAdapter.kt:91` and `PostcardAdapter.kt:77` is fixed at `dpToPixelFloatValue(10F)`, 10dp.
- **Fast scroll bubble:** `FastScrollRecyclerView` defaults to 32sp (`views/FastScrollRecyclerView.kt:82,555`); the `fastScrollPopupTextSize` attribute can change it.
- **Page indicator bubble:** `FigureIndicatorView` is fixed at `spToPixelFloatValue(12F)`, 12sp, passed by its callers (`BannerViewPager.kt:43`, `DiaryFragment.kt:113`, `PhotoHighlightFragment.kt:124`), and the line that read `config.settingFontSize` is left commented out (`views/FigureIndicatorView.kt:59`).
- **PDF export:** `DiaryPdfExporter` fixes its sizes in pt regardless of the setting — body 12, title 17, meta 9.5, footer 8 (`utils/DiaryPdfExporter.kt:36-41`).
- **Notifications:** real notifications use the system notification layout. `partial_notification.xml` (10sp) and `partial_notification_contents.xml` (13sp) are previews on the developer screen `BaseDevActivity.kt:323-345`.

## 8. Markdown (Markwon) font sizes

With `config.enableMarkdown` on, diary contents (main list cards, dashboard cards, timeline, calendar, reading screen, postcard) are drawn by Markwon 4.6.2 (`gradle/libs.versions.toml:45`) through `Context.applyMarkDownPolicy(contentsView, contents, ...)` (`extensions/Context.kt:2640`). Their sizes are decided in one place, the `codeBlockTheme` plugin inside that function (`:2673-2684`), together with the `settingFontSize` already applied to the TextView before the call.

### 8.1 Heading multipliers

| Heading | Multiplier | At the 15sp setting | Markwon default |
| --- | --- | --- | --- |
| H1 `#` | 1.3 | 19.5 sp | 2.0 |
| H2 `##` | 1.2 | 18.0 sp | 1.5 |
| H3 `###` | 1.1 | 16.5 sp | 1.17 |
| H4 `####` | 1.0 | 15.0 sp | 1.0 |
| H5 `#####` | 0.83 | 12.45 sp | 0.83 |
| H6 `######` | 0.67 | 10.05 sp | 0.67 |

- `headingTextSizeMultipliers(floatArrayOf(1.3F, 1.2F, 1.1F, 1.0F, .83F, .67F))` (`extensions/Context.kt:2675`) replaces the Markwon defaults (the HTML spec ratios 2.0 / 1.5 / 1.17 / 1.0 / 0.83 / 0.67). Only H1–H3 are lowered for the app.
- Markwon's `HeadingSpan` multiplies the TextView's current text size by this factor each time it draws (`MarkwonTheme.applyHeadingTextStyle`: `paint.setTextSize(paint.getTextSize() * multiplier)`). Headings therefore inherit the `settingFontSize` applied to the TextView.
- No heading typeface is set, so headings are drawn fake-bold (`headingTypeface` is not passed).
- `headingBreakHeight(0)` (`:2676`) removes the rule Markwon's default 1dp would draw below H1 and H2.

### 8.2 Code sizes

- Inline code uses `codeTextSize(config.settingFontSize.times(0.8).toInt())` (`:2683`) and a code block uses `codeBlockTextSize(...)` (`:2677`) — the same expression, an **integer px** with the fraction dropped by `.toInt()`. At 15sp on a 3× screen (45px) that is 36px, the equivalent of 12sp.
- Code uses the app typeface through `FontUtils.getCommonTypeface(...)`, not a monospace font (`:2681`). Inline code is `Color.BLACK` on `0x9FFFCC80` (`:2679,2682`); a code block is `config.textColor` on `config.backgroundColor.darkenColor()` (`:2678,2680`).
- Markwon's `CodeSpan` and `CodeBlockSpan` write this absolute px with `paint.setTextSize(codeTextSize)`. Unlike headings they do not follow a later TextView size change: they take a new `config.settingFontSize` only when `applyMarkDownPolicy` builds Markwon again (a list card rebind, or the reading screen putting its contents in again).

### 8.3 Inheritance and order of application

- **Body, tables, quotes, lists and links:** Markwon's table plugin (`:2699-2710`: 1dp border, 6dp cell padding, header row background primary at 50/255), quotes, list bullets and links set no text size and use the TextView's size as it is — the `settingFontSize` set by `initTextSize`.
- **Headings:** a relative multiplier, so headings follow the TextView's final size whatever the order of `applyMarkDownPolicy` and `initTextSize`. `DiaryMainItemAdapter` and `DiaryDashboardItemAdapter` call `initTextSize` first, while `TimelineItemAdapter` (`:87-92`) and `DiaryCalendarItemAdapter` (`:59-88`) call `applyMarkDownPolicy` first; the result is the same.
- **Code:** bound to the `config.settingFontSize` of the moment it is applied, so it is sensitive to order and reapplication. On `onResume` the reading screen reruns only `initTextSize(rootView)` (`DiaryReadingActivity.kt:1594`), so headings take the new size at once while the code size changes when `storedContents` differs and `applyMarkDownPolicy` runs again (`:1472-1484`).
- The `isRecyclerItem = true` path (list cards) uses the same `codeBlockTheme` and differs only in the movement and link plugins (`:2716-2731`).

### 8.4 Other Markwon call sites

The two places outside diary contents that use Markwon do not use `codeBlockTheme` and draw with the Markwon defaults.

- **Settings manual viewer `MarkDownViewerScreen`** (`presentation/markdown/components/MarkDownViewerScreen.kt:143-170`): a plain `TextView` without `setTextSize` (Android default 14sp, following the device font scale) and `Markwon.builder(...)` with no theme, so headings take the Markwon defaults (2.0 / 1.5 / 1.17 / 1.0 / 0.83 / 0.67) and code the default 0.87 ratio. It does not follow the app font or font size setting. `MarkDownViewerActivity` (`presentation/markdown/MarkDownViewerActivity.kt`) opens the settings manual and the FAQ and privacy documents in it.
- **Home widget `DiaryMainWidgetFactory.mMarkwon`** (`widgets/DiaryMainWidgetFactory.kt:49-77`): the default theme with spans only for bold, italic and list bullets. Markwon's default heading multipliers apply on top of the widget TextView's fixed sizes (16, 13 and 11sp).
- `Context.parsedMarkdownString` (`extensions/Context.kt:2933`) converts a string with a plain, theme-less Markwon and nothing calls it at the baseline commit.

## 9. Rules for new UI text

- **Following the setting is the default.** In Compose use `SimpleText` or pass `config.settingFontSize` (px) as `fontSize`, hold that value as Compose state and re-read it on `ON_RESUME`. Convert px to sp with `fontSize.toDp().toSp()` or `TextUnit(px, Sp)`.
- **In XML use a `FixedTextView` (default `applyGlobalSize = true`) or a plain `TextView`** and make `initTextSize(root)` run when the screen opens and in `onResume`. A dialog layout that `initTextSize` does not reach has its caller call it.
- **Do not add a new multiplier or offset.** When one is truly needed, give it a named constant and add a row to the table in [section 6](#6-relative-multiplier-exceptions). A constant that reads the global setting belongs in `helper/Constants.kt` (for example `CHIP_FONT_SIZE_RATIO`). Do not add new inline numbers (`* 1.1f`, `16.sp`).
- **When a fixed size is right, leave a one-line comment with the reason** and add it to [section 7](#7-fixed-font-sizes). Do not mix `sp` and `dp` — `sp` follows the device font scale and `dp` does not.
- **Change Markdown size rules in one place**, the `codeBlockTheme` of `applyMarkDownPolicy`, and update [section 8](#8-markdown-markwon-font-sizes) with it. The heading multipliers (1.3 / 1.2 / 1.1 / 1.0 / 0.83 / 0.67) are app values, not Markwon defaults, and stay.
- **Keep stored values within 10.0 – 35.0 sp:** a new entry point goes through the same `coerceIn(10f, 35f)` and px conversion.

## 10. Cleanup candidates (not yet policy)

The items below are inconsistencies verified at the baseline commit and are not policy yet. Fixing any of them is tracked in a separate issue.

- **`EasyDiaryAlertDialog` title:** `TITLE_FONT_SIZE_SCALE = 1.0F` (`EasyDiaryAlertDialog.kt:212`) while the KDoc still says "1.2 times" (`:41-42,209-210`). The XML `Context.updateAlertDialog` draws its title at a fixed `setTextSize(DIP, 18F)` (`Context.kt:1449`), unlike the Compose dialog title (`settingFontSize × 1.0`).
- **Streak card rule chip:** the comment says it is "the size of the tag chips" at a fixed `12sp` (`WritingStreakCard.kt:215,521`), but tag chips have been `settingFontSize × 0.85` since PR #575. The `×0.85F` in the same card (`:135`) is a separate literal that only matches `CHIP_FONT_SIZE_RATIO` in value.
- **Only the input field is fixed:** the `TimelineFilterPanel` search field is fixed at `13.sp` (`:356`) while the placeholder of the same panel is the `SimpleText` default (`settingFontSize`). The `TagFilterAllDialog` search field is also fixed at `13.sp` (`:121,235`) while its chips follow the setting.
- **Scattered inline multipliers:** toolbar `1.1f / 0.9F / 1.2F / 1.3F` (`TopAppBar.kt:84,106,191,213`), `SymbolTabStrip` `TAB_TEXT_SIZE_RATIO = 0.7f` (`:272`), `DDayCard` `0.70F` (`:240`) and `TreeComponent` `0.8f` (`:489,499`) each live in their own file. The 0.7 of `SymbolTabStrip` sits outside `Constants.kt`.
- **Sizes that look fixed in the layout but are overwritten:** `text_task_todo_chip` 12sp (`activity_diary_main.xml:43` and land) and `dialog_alarm.xml` `text_alarm_days` 16sp (`:41`) become `settingFontSize` as soon as `initTextSize` runs. Reading only the layout makes them look fixed.
- **Leftovers around `Context.initTextSize`:** `isNightMode()` returns `false` in every branch (`Context.kt:1545-1550`), so the guard on the first line never stops the walk. The `defaultFontSize` local in both `initTextSize` overloads (`:1871,1913`) is unused. Nothing calls the `initTextSize(textView: TextView)` overload (`:1910-1916`). `updateTextSize` does not skip `Button` and adds the same px to every text (`:1840-1861`).
- **Two defaults and unused constants:** the `Config.settingFontSize` getter default is 20dp px (`Config.kt:119`) while the first launch stores 15sp px (`FontUtils.kt:82`). `initNanumPenFontSetting` (`FontUtils.kt:87-93`) has its call commented out, and nothing reads `CHART_LABEL_FONT_SIZE_DEFAULT_DP` (`Constants.kt:638`) or `settingCalendarFontScale` (`Config.kt:138-140`).
- **Screen text left at fixed sizes:** empty-list message 16sp (`TimelineScreen.kt:157`, `TreeComponent.kt:196`), `DDayCard` ADD label 15sp (`DDayCard.kt:239`), `DDayCardFlow` toggle 15sp (`DDayCardFlow.kt:223`), `CalendarContent` day 11sp, "+N" 8sp and diary label 10sp (`CalendarContent.kt:600,611,630`), `AlarmSettingCard` time 44sp (`:154`), `WritingStreakCard` title 17sp, month 9sp and day number 8sp (`:518,533-534`), and the lock screens at 16dp / 14dp (`PinLockScreen.kt:172,215,364`, `FingerprintLockScreen.kt:66,84`) are each defined on their own.
- **Mixed D-Day badge sizes:** the list, reading screen and dashboard badges are 11sp (`basic_text_extra_small`), while only the timeline badge is 13sp (`basic_text_small`, `item_timeline.xml:38`).
- **Manual viewer and widget using Markwon defaults:** `MarkDownViewerScreen` does not follow the app font or size setting (Android default 14sp, Markwon default heading multipliers 2.0 / 1.5 / 1.17), and the widget Markwon also uses the default heading multipliers.
- **Export, fast scroll and page indicator:** `DiaryPdfExporter` fixes pt sizes (12 / 17 / 9.5 / 8, `:36-41`), the fast scroll bubble defaults to 32sp (`FastScrollRecyclerView.kt:82,555`), and the `FigureIndicatorView` page indicator is fixed at 12sp with `// textSize = context.config.settingFontSize` left commented out (`FigureIndicatorView.kt:59`).
