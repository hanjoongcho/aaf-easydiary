# Font Size Policy

**English** · [한국어](font-size-policy.ko.md)

This document is the single source of truth (SSOT) for how the app decides the text size of every UI text. It records what the global font size setting (`config.settingFontSizeSp`) stores and which range it has, how XML views (`Context.initTextSize`) and Compose (`SimpleText`) apply that setting, how a change reaches screens that are already open, the exceptions that give the setting a relative multiplier or offset (the 85% chip, and others), the places that use fixed sizes, and the heading and code size rules of Markdown (Markwon). The starting points are PR #575 (commit `8a49aa672`), which unified the chip font at 85% of the global font size and applied font style immediately, issue #480 (PR #481), which brought a font size or font style changed in Settings to the main screen, bottom sheet and diary cards already on screen, and issue #587 (PR #588 — commits `ceae2aa`, `8e42e8e`, `7f2a50a`, `6293a1c`, `832ccd4`), which moved the global font size from px to **sp** so that it follows the system font size (font scale), and issue #615 (PR #617, #618 and #619 — three steps in commits `ff193e991`, `7d23739bb`, `a310dd796`, `046fc4ab2`), which unifies fixed sizes and per-file multipliers in Compose and XML under **five shared font size ratios** (`FONT_SIZE_RATIO_*`) of the global setting.

- **Baseline:** `develop` @ `cd99496dd` (after PR #617, #618 and #619 merged — steps 1–3 of issue #615)
- **Definition files:** `app/src/main/java/me/blog/korn123/easydiary/helper/Constants.kt` (`SETTING_FONT_SIZE_SP = "font_size_sp"`, `FONT_SIZE_SP_MIN = 10.0F`, `FONT_SIZE_SP_MAX = 35.0F`, `FONT_SIZE_SP_STEP = 0.5F`, `FONT_SIZE_SP_DEFAULT = 15.0F`, legacy `SETTING_FONT_SIZE = "font_size"`, `FONT_SIZE_RATIO_XS = 0.75F`, `FONT_SIZE_RATIO_S = 0.85F`, `FONT_SIZE_RATIO_M = 1.00F`, `FONT_SIZE_RATIO_L = 1.15F`, `FONT_SIZE_RATIO_XL = 1.30F`), `app/src/main/java/me/blog/korn123/easydiary/helper/Config.kt` (`settingFontSizeSp`, legacy `settingFontSize`, `restoreFontSize(legacyPx, sp)`, `currentScaledDensity()`), `app/src/main/java/me/blog/korn123/easydiary/helper/FontSizeSpMath.kt` (`legacyPxToSp`, `normalizeSp`, `coerceSp`), `app/src/main/java/me/blog/korn123/easydiary/extensions/Context.kt` (`initTextSize`, `updateTextSize`, `applyMarkDownPolicy`, `preferenceToJsonString`, `jsonStringToPreference`), `app/src/main/java/me/blog/korn123/easydiary/presentation/components/SimpleText.kt`, `app/src/main/res/values/attrs.xml` (`fontSizeRatio`), `app/src/main/java/me/blog/korn123/easydiary/views/FixedTextView.kt` (`fontSizeRatio`), `app/src/main/java/me/blog/korn123/easydiary/presentation/settings/components/FontSettingCard.kt` (`FontSize`), `app/src/main/java/me/blog/korn123/easydiary/utils/FontUtils.kt` (`checkFontSetting`, `initDefaultFontSetting`), `app/src/main/java/me/blog/korn123/easydiary/presentation/components/TagChip.kt` (`TagChipFontState`), `app/src/main/java/me/blog/korn123/easydiary/activities/PostcardActivity.kt`
- **Read together with:** [Inner card and chip UI policy](inner-card-policy.en.md), [Architecture](../architecture.en.md), [Font settings manual](../manual/settings/font-settings.en.md)

## Contents

- [1. Scope](#1-scope)
- [2. Global font size setting](#2-global-font-size-setting)
  - [2.1 Stored value and default](#21-stored-value-and-default)
  - [2.2 Range and unit of the setting card](#22-range-and-unit-of-the-setting-card)
  - [2.3 sp basis and the system font size](#23-sp-basis-and-the-system-font-size)
  - [2.4 Legacy px key and lazy migration](#24-legacy-px-key-and-lazy-migration)
  - [2.5 Backup and restore compatibility](#25-backup-and-restore-compatibility)
- [3. XML implementation rules: initTextSize](#3-xml-implementation-rules-inittextsize)
  - [3.1 Traversal rules](#31-traversal-rules)
  - [3.2 Offset helper](#32-offset-helper)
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
- [10. Deferred items](#10-deferred-items)

## 1. Scope

Every text the app draws is in scope — the XML layouts and Jetpack Compose components of the diary list, dashboard, reading screen, editor, timeline, calendar, statistics, settings, dialogs and lock screens, and the Markdown rendering (Markwon) of diary contents. Home screen widgets, the gallery and postcard date stamps, PDF export and the settings manual Markdown viewer set their own sizes and are described separately in [7.3](#73-widget-page-indicator-export) and [8.4](#84-other-markwon-call-sites). The font name, weight and line spacing settings are covered by the [Font settings manual](../manual/settings/font-settings.en.md); of those, this document mentions only the Compose line height that is computed together with the text size, in [section 4](#4-compose-implementation-rules-simpletext).

## 2. Global font size setting

The size of every variable text comes from one value, `config.settingFontSizeSp`. Its unit is **sp (Float)**, and it follows the device system font size (font scale) as well. A legacy px key (`config.settingFontSize`) stays beside it as the rollback guard.

### 2.1 Stored value and default

| Item | Value | Defined by |
| --- | --- | --- |
| Preference key | `SETTING_FONT_SIZE_SP = "font_size_sp"` (legacy SharedPreferences, Float, sp) | `helper/Constants.kt:688` |
| Range, step and default constants | `FONT_SIZE_SP_MIN = 10.0F`, `FONT_SIZE_SP_MAX = 35.0F`, `FONT_SIZE_SP_STEP = 0.5F`, `FONT_SIZE_SP_DEFAULT = 15.0F` | `helper/Constants.kt:689-692` |
| Getter and setter | `Config.settingFontSizeSp: Float` | `helper/Config.kt:144-157` |
| Value the getter returns when the key is absent | `FONT_SIZE_SP_DEFAULT` (15.0F, not written) | `helper/Config.kt:155` |
| Value actually stored on first launch | `FONT_SIZE_SP_DEFAULT` (15.0F) | `utils/FontUtils.kt:81-86` (`checkFontSetting` → `initDefaultFontSetting`) |
| First value shown in the setting card | `15.0 sp` | `presentation/settings/components/FontSettingCard.kt:308,335` |
| Legacy key (rollback guard) | `SETTING_FONT_SIZE = "font_size"` (legacy SharedPreferences, Float, px) | `helper/Constants.kt:685` |

On first launch, `FontUtils.checkFontSetting()` (`activities/DiaryMainActivity.kt:386`) writes `font_size_sp = 15.0F` when neither `font_size_sp` nor the legacy `font_size` is stored, and when only the legacy `font_size` is stored (an upgrade) it reads `config.settingFontSizeSp` so that the lazy migration of [2.4](#24-legacy-px-key-and-lazy-migration) runs. The legacy px value is therefore never overwritten with the default. `initNanumPenFontSetting` was removed in this change.

### 2.2 Range and unit of the setting card

The **global font size** card `FontSize` (`presentation/settings/components/FontSettingCard.kt:258-373`) on Settings → Font changes `settingFontSizeSp`.

| Item | Value | Defined by |
| --- | --- | --- |
| Range | 10.0 – 35.0 sp (`FontSizeSpMath.normalizeSp` — rounded to the 0.5 sp grid, then `coerceIn(FONT_SIZE_SP_MIN, FONT_SIZE_SP_MAX)`) | `FontSettingCard.kt:320,344`, `helper/FontSizeSpMath.kt:28-33` |
| Unit and step | 0.5 sp per tap of the − / + `IconButton` (`FONT_SIZE_SP_STEP`, no slider) | `FontSettingCard.kt:318-360` |
| Stored value | the sp value as it is (`ctx.config.settingFontSizeSp = newSp`) — no px round trip | `FontSettingCard.kt:321,345` |
| Display | `currentSp = fontSize` formatted as `%.1f sp` | `FontSettingCard.kt:308,335` |
| Screen state | `SettingsViewModel._fontSize: MutableStateFlow<Float>` (sp) | `presentation/settings/SettingsViewModel.kt:131-136` |

`SettingsFontFragment` calls `setFontsStyle()` (the typeface) and `settingsViewModel.setFontSize(fontSizeSp)` from the card callback (`fragments/SettingsFontFragment.kt:182-185`).

### 2.3 sp basis and the system font size

- The setting is entered, shown and stored in sp. XML sets `TypedValue.COMPLEX_UNIT_SP` and Compose `SimpleText` draws `TextUnit(fontSize, TextUnitType.Sp)`, so app text is drawn at the configured sp multiplied by the device system font size (font scale) and grows together with the sp sizes written directly in layouts.
- An `sp` written directly in a layout (for example `basic_text_extra_small` 11sp, or Compose `14.sp`) follows the same scale. A `dp` size in XML (`10dp`, `13dp`, and so on) and a fixed dp size handed over from Compose as `with(LocalDensity.current) { 10.dp.toSp().value }` (the lock screens at 16 / 14dp, `CustomElevatedSquareButton` at 10 / 7dp) keep their dp size regardless of the scale.
- The setting card's `±0.5 sp` step adds or subtracts through `FontSizeSpMath.normalizeSp(currentSp ± FONT_SIZE_SP_STEP)` on the sp value itself, so the rounding drift of the px round trip is gone.

### 2.4 Legacy px key and lazy migration

The `config.settingFontSizeSp` getter (`helper/Config.kt:144-157`) migrates once, on the first read from whatever entry point makes it (activity, notification, widget, deep link).

1. When `font_size_sp` is stored → return it clamped to the range (`FontSizeSpMath.coerceSp`).
2. When it is absent and the legacy `font_size` (px) is stored → divide `px / scaledDensity`, round it to the 0.5 sp grid and clamp it to 10.0–35.0 sp with `FontSizeSpMath.legacyPxToSp`, store it under `font_size_sp` and return it. The legacy `font_size` key is neither deleted nor overwritten, so an older build still reads its px value.
3. When neither is stored → return `15.0F` without writing (the first-run default is written by `FontUtils.checkFontSetting()`).

- `scaledDensity` is `resources.displayMetrics.scaledDensity` (density × fontScale — the inverse of `spToPixelFloatValue`), falling back to `density`, then `1`, when the reading is missing or non-positive (`Config.kt:196-201`).
- The setter stores `FontSizeSpMath.coerceSp(value)` under `font_size_sp` (`Config.kt:157`).
- **The rollback guard `config.settingFontSize`** (`Config.kt:128-133`): its getter returns the stored `font_size` px when present, otherwise `spToPixelFloatValue(settingFontSizeSp)`. Its setter writes px to `font_size` and removes `font_size_sp`, so the next `settingFontSizeSp` read migrates the new px value again. The only reader of this getter in the app code is the backup export (`extensions/Context.kt:2049`).
- `FontSizeSpMath` (`helper/FontSizeSpMath.kt`) exposes `legacyPxToSp`, `normalizeSp` and `coerceSp` without any Android type, verified by the JVM test `app/src/test/java/me/blog/korn123/easydiary/helper/FontSizeSpMathTest.kt`, and the instrumented test `app/src/androidTest/java/me/blog/korn123/easydiary/settings/FontSizePreferenceMigrationTest.kt` covers the preference migration (legacy px to sp, re-migration after a legacy backup restore, `font_size_sp` removed on a legacy setter write).

### 2.5 Backup and restore compatibility

- **Export:** `Context.preferenceToJsonString()` (`extensions/Context.kt:2026`, font entries `:2048-2049`) exports both `font_size_sp` (sp) and the legacy `font_size` (px, for rollback).
- **Restore:** `Context.jsonStringToPreference()` (`extensions/Context.kt:2121`, font entries `:2139-2143`) calls `Config.restoreFontSize(legacyPx, sp)` (`helper/Config.kt:168-189`).
  - A backup that carries `font_size_sp` → stores the value rounded to the 0.5 sp grid and clamped, and stores `font_size` beside it: the backup's px when present, otherwise `sp × scaledDensity` rounded to one decimal (for an older build).
  - A backup with only the legacy `font_size` (px) → stores that px under `font_size` and removes `font_size_sp`; the next `settingFontSizeSp` read migrates it with the same conversion as an upgrade.
  - A backup with neither key → leaves the current setting untouched.
- **An old backup restored on another device is approximate:** the px in an old backup was computed with the backup device's density × fontScale, and the backup does not store those. The conversion divides by the restoring device's `scaledDensity`, so it is exact at the same density and font scale, and about −8% on a 3.0 → 2.75 device.
- **OS auto backup and device transfer:** settings carried over from an old build hold only `font_size` and take the same conversion; settings carried over from a new build hold `font_size_sp`, which wins.

## 3. XML implementation rules: initTextSize

`Context.initTextSize(viewGroup, fontSizeSp = config.settingFontSizeSp)` (`extensions/Context.kt:1889-1940`) walks a screen's ViewGroup depth-first and sets the size of its TextViews. XML screens call it from `EasyDiaryActivity.onResume()` (`activities/EasyDiaryActivity.kt:76`), `Fragment.updateFragmentUI()` (`extensions/Fragment.kt:24`), list adapter binds and the `onResume` of individual screens.

### 3.1 Traversal rules

| View encountered | Handling |
| --- | --- |
| `FixedTextView` with `app:fontSizeRatio` (`xs`, `s`, `m`, `l`, `xl`) | `fontSizeSp × FONT_SIZE_RATIO_*` sp (`:1899-1909`) — [6.1](#61-policy-multipliers) |
| `FixedTextView` with `applyGlobalSize = true` (the default, no ratio) | `fontSizeSp` sp (`:1907`; the default is in `views/FixedTextView.kt`) |
| `FixedTextView` with `applyGlobalSize = false` and no ratio | Left alone — the layout or style size stays fixed ([7.2](#72-xml-fixed-sizes)) |
| `Button` | Left alone (`:1911`) — a button keeps its layout or theme size |
| `TextView` with `tag == "tabTitle"` | Left alone (`:1914`) — `SymbolTabStrip` tabs apply `settingFontSizeSp × FONT_SIZE_RATIO_XS` sp themselves ([6.1](#61-policy-multipliers)) |
| `TextView` whose text equals the `dashboard_title` string | Left alone (`:1915`) |
| `TextView` with `id == contentsLength` or `locationLabel` | `fontSizeSp × FONT_SIZE_RATIO_S` (0.85) sp (`:1917-1920`) — [6.1](#61-policy-multipliers) |
| `TextView` with `id == symbolTextArrow` | `fontSizeSp × FONT_SIZE_RATIO_XS` (0.75) sp (`:1922-1925`) — the `▼` arrow on the editor's symbol row |
| `TextView` with `id == createdDate` | Left alone (`:1927`) — the gallery and postcard date stamp |
| Any other `TextView` (plain `TextView`, `MyTextView`, `MyEditText`, `EditText`) | `fontSizeSp` sp (`:1929-1931`) |
| `ViewGroup` | Descend into children and repeat the rules (`:1935-1937`) |

- Every `setTextSize` call uses `TypedValue.COMPLEX_UNIT_SP`.
- **The `app:fontSizeRatio` attribute** (`res/values/attrs.xml:51`, `views/FixedTextView.kt:26,36-44`): an enum attribute on `FixedTextView`; `app:fontSizeRatio="xs|s|m|l|xl"` points at the matching `FONT_SIZE_RATIO_*`. `Context.initTextSize` draws a view with a ratio at `fontSizeSp × fontSizeRatio` sp (a ratio takes precedence over `applyGlobalSize`) and a `FixedTextView` without one follows `applyGlobalSize` for the setting size or the fixed size. A style can set `<item name="fontSizeRatio">` too. The `android:textSize` in the layout stays as the size before `initTextSize` runs and for previews.
- Once `initTextSize` has run, the `android:textSize` a layout writes on a plain `TextView` or `MyTextView` is overwritten with `fontSizeSp`. For example the main toolbar chip `text_task_todo_chip` at `12sp` (`layout/activity_diary_main.xml:50`, `layout-land/activity_diary_main.xml:50`) and `text_alarm_days` at `16sp` in the schedule dialog (`layout/dialog_alarm.xml:41`; `fragments/SettingsScheduleFragment.kt` calls `initTextSize(root)`) take the configured size. The only XML sizes that stay fixed are the confirmed exceptions in [7.2](#72-xml-fixed-sizes).

### 3.2 Offset helper

- **`Context.updateTextSize(viewGroup, context, addSizeSp: Float)`** (`:1865-1887`): applies `settingFontSizeSp + addSizeSp` sp. It does not skip `Button` and adds the same offset to every TextView. Its only caller is `PostcardActivity` — the font size `SeekBar` gives `addFontSizeSp = (progress − 20) × POSTCARD_FONT_SIZE_STEP_SP` (0.5 sp) (`activities/PostcardActivity.kt:164-165`), a **±10.0 sp** offset in 40 steps with `max=40, progress=20` (`layout/activity_postcard.xml:47-48`), applied again on `onResume` (`:204`).

## 4. Compose implementation rules: SimpleText

`SimpleText` (`presentation/components/SimpleText.kt:23-60` for String, `:63-100` for AnnotatedString) is the base of Compose text in the app.

- `fontSize: Float = LocalContext.current.config.settingFontSizeSp` — it takes **sp** (`:28,68`).
- It draws `TextUnit(fontSize, TextUnitType.Sp)` (`:42,82`). With no `toDp().toSp()` round trip, the device font scale applies directly.
- `lineHeight = textUnit.value × lineSpacingScaleFactor` (`:56,96`). The default is `config.lineSpacingScaleFactor` (default 1.0F, `helper/Config.kt:211-213`; setting range 0.2–1.8 in 0.1 steps, `FontSettingCard.kt:179-228`). A tag chip passes `lineSpacingScaleFactor = 1F` so it does not follow the card line spacing (`TagChip.kt:187`).
- `fontFamily` defaults to `FontUtils.getComposeFontFamily(context)` (`null` in inspection mode), `fontWeight` defaults to `FontWeight.Normal` and `alpha` to `1.0f`.

Components that draw a Material3 `Text` or `BasicTextField` themselves pass `fontSize` on their own.

| How the size is applied | Components (examples) |
| --- | --- |
| `settingFontSizeSp` as it is (parameter default, Compose state or `SimpleText` default) | Setting cards (`SwitchSettingCard`, `SimpleSettingCard`, `FontSettingCard`, `AlarmSettingCard`), `MainBottomSheet` (`:77`), `CollapsedBottomSheetButton` (`:42`), `TagFilterAllDialog` body, `TagManagementScreen` (`:84`), `MainSearchInput` (`:47`), `TreeComponent` node (`:352`), `CalendarContent.SelectedDateEventsSection`, `EasyDiaryAlertDialog` body, `CustomElevatedButton` (`Button.kt:60`), `TagChip`/`TagFilterBar`/`TagFilterAllDialog` (`TagChip.kt:133,224`, `TagFilterAllDialog.kt:86`), `LegacyDiaryItemCard` (`LegacyItemCard.kt:95`), `DDayCard` title (`:127,134`) |
| `settingFontSizeSp` with one of the five ratios | `FONT_SIZE_RATIO_*` ([section 6](#6-relative-multiplier-exceptions)) — chip S, small toolbar title L and subtitle S, large toolbar title XL and subtitle S, symbol tabs XS, dialog title and button M, D-Day sub-lines XS, floating search bar M, tree sub-line S and debug status XS, streak card title L, month and day number XS, rule chip, longest and status S, calendar day, "+N" and diary label XS, alarm tag XS, timeline filter arrow XS, empty list message M, statistics chart multipliers ([6.2](#62-statistics-chart-multipliers)) |
| Fixed sp or dp (confirmed exceptions) | Lock screens 16dp / 14dp, alarm clock 44sp, streak card current number ×1.6 (cap 36sp), tag donut centre value ×1.9 ([7.1](#71-compose-fixed-sizes)) |

**Compose input fields:** every outlined Compose input field is `EasyDiaryOutlinedTextField` (`presentation/components/EasyDiaryOutlinedTextField.kt` — `TimelineFilterPanel`, `TagFilterAllDialog`, `TagPickerScreen`, `TagManagementScreen`, `CustomSymbolEditorScreen`, and the export `Symbol Sequence` field of `DevComponents`), and the underlined dialog fields are `EasyDiaryTextField` (`presentation/components/EasyDiaryTextField.kt` — `DDayDialog`, `BackupPasswordDialogs`). Both draw the typed text and the placeholder with `config.settingFontSizeSp` in sp, the line spacing setting and the font chosen in Settings (`fontFamily` defaults to `FontUtils.getComposeFontFamily(context)`, `null` in inspection mode), and take `fontFamily`/`fontSize` parameters where the host holds them as Compose state (`TagFilterAllDialog`, `TagManagementScreen`). The outlined field is at least 48dp tall (`heightIn`, not a fixed height, so a large font grows it) and at least 56dp when it has a floating label, the room the cutout label needs over the text. The filled Material `TextField`s of the main sheet (`MainSearchInput`) and the floating search bar shared by Tree View and Dev Console (`FloatingSearchBar`, `presentation/components/FloatingSearchBar.kt`) draw their text and label with `settingFontSizeSp` × `FONT_SIZE_RATIO_M` and `fontFamily` and stay at Material's 56dp labelled-field height.

Note that `fontSize` is in sp. Converting it to px before passing it (`10.sp.toPx()`, `16.dp.dpToPx()`) makes `SimpleText` read the number as sp again and grow it by the font scale. A fixed dp size is handed over as `with(LocalDensity.current) { 16.dp.toSp().value }`, and everywhere else writing `TextStyle(fontSize = 13.sp)` directly produces the fixed sizes of [7.1](#71-compose-fixed-sizes).

## 5. Immediate update of a setting change

Changing the size in Settings stores `ctx.config.settingFontSizeSp = newSp` on the spot (`FontSettingCard.kt:321,345`). A font size change does not recreate activities (a backup restore sets `updatePreference` and reopens the screen from `EasyDiaryActivity.onResume` — `extensions/Context.kt:2231`, `activities/EasyDiaryActivity.kt:70-71` — which is different). Each screen reads the new value when it becomes active again and applies it to text already drawn (issue #480).

### 5.1 Compose

- **Inside Settings:** `SettingsFontFragment` reads the `SettingsViewModel.fontSize` StateFlow with `collectAsState()` and passes it to the `FontSize`, `LineSpacing` and other cards (`fragments/SettingsFontFragment.kt:143-186`). A − / + tap immediately redraws the card's title, description and `sp` readout at the new size.
- **Main screen (`activities.DiaryMainActivity`, the launcher target):** `mainFontSize`, `mainFontFamily` and `mainFontName` are Compose state (`activities/DiaryMainActivity.kt:194-203`). `refreshMainFont()` (`:479-496`), called from `onResume()` (`:542`), compares `config.settingFontSizeSp` with `mainFontSize`; when it differs it updates the state and calls `diaryMainItemAdapter?.notifyDataSetChanged()` to rebind the diary cards. The state is handed to `MainBottomSheet(fontSize = mainFontSize)` (`:1192`) and `CollapsedBottomSheetButton(fontSize = mainFontSize)` (`:1261`), and a rebound card takes the new size through `initTextSize` and `TagChipFontState.update()`.
- **`TagChipFontState`** (`presentation/components/TagChip.kt:58-90`): the chip row of a `ComposeView` whose `setContent` runs once (`DiaryMainItemAdapter:163,405`, `DiaryDashboardItemAdapter:225-260`, `LegacyItemCard:355-365,424`, `DiaryReadingActivity:1171,1192,1595`) holds the font name and size as Compose state and calls `update(context)` on each bind and `onResume`, changing the state only when the value differs.
- **Compose layout screens:** `CompactLayout` (`:123-132`, `:370-379`), `MediumLayout` (`:120-129`) and `CalendarContent.SelectedDateEventsSection` (`:373-376`) hold `fontSize` and `fontFamily` as Compose state and re-read `config.settingFontSizeSp` in `LifecycleEventEffect(Lifecycle.Event.ON_RESUME)`. That value is passed to `MainBottomSheet`, `TagFilterBar`, `TagFilterAllDialog`, `LegacyDiaryItemCard` and `TagChip`. These Compose layouts are used by `presentation.main.DiaryMainActivity` (`presentation/main/DiaryMainActivity.kt:136,164`) and by the calendar and developer screens.
- **Compose dialogs:** the dialogs moved to Compose in PR #608 — `presentation/settings/components/BackupPasswordDialogs.kt` (`BackupPasswordDialog`, `RecoveryPasswordDialog`) and `presentation/dday/DDayDialog.kt` (`DDayDialog`) — draw their body with `SimpleText` and their input fields with `EasyDiaryTextField` (`presentation/components/EasyDiaryTextField.kt:81`, which reads `config.settingFontSizeSp` as sp), so they follow the configured font size, line spacing and font with no `initTextSize` call. The date, time, remaining days and remaining detail of `DDayDialog` follow the M, L and S steps of the setting ([6.1](#61-policy-multipliers)).

### 5.2 XML

- **Across the app:** `EasyDiaryActivity.onResume()` runs `initTextSize`, `updateTextColors`, `updateAppViews` and `updateCardViewPolicy` on `getMainViewGroup()` (`R.id.main_holder` when present, otherwise `R.id.compose_view`) and applies the typeface again with `FontUtils.setFontsTypeface` (`activities/EasyDiaryActivity.kt:64-88`). `StatisticsActivity.applyUIConfig()` (`:173-186`) and `CustomizationActivity` (`:60`) run the same sequence directly.
- **Fragments and dialogs:** `Fragment.updateFragmentUI()` calls `initTextSize` (`extensions/Fragment.kt:21-31`). The reading screen's `PlaceholderFragment` refreshes the chips in `onResume` with `tagChipFontState.update()` and the XML in `setFontsSize()` with `initTextSize(rootView)` (`activities/DiaryReadingActivity.kt:1190-1193`, `:1593-1596`). `Context.updateAlertDialog` calls `initTextSize` on the message layout (`extensions/Context.kt:1438`); a customView dialog has its caller do it (`fragments/SettingsScheduleFragment.kt:548`, `fragments/SettingsLocalBackupFragment.kt:720`, `fragments/SettingsGMSBackupFragment.kt:933`).
- **Dialogs and popups that never called `initTextSize`:** they follow the setting now — `ColorPickerDialog` and `LineColorPickerDialog` call `initTextSize(root)` in the `setupDialogStuff` callback (`dialogs/ColorPickerDialog.kt:168-172`, `dialogs/LineColorPickerDialog.kt:97-102`), and `WhatsNewDialog` sets the body at M and the disclaimer at S itself (`dialogs/WhatsNewDialog.kt`). The custom title of `setupDialogStuff` (`dialog_title.xml`) and the search field of `openFeelingSymbolDialog` (`dialog_feeling_pager.xml`) set M themselves (`extensions/Activity.kt:1249-1255`, `:734-739`). The option menus (`popup_menu_main`, `popup_menu_read`, `popup_menu_statistics`) call `initTextSize(root)` each time the menu opens (`DiaryMainActivity.openCustomOptionMenu()`, `StatisticsActivity.openCustomOptionMenu()`, `DiaryReadingActivity.createCustomOptionMenu()`), and `DiaryReadingActivity` calls `initTextSize(root)` on `popup_encryption` when the popup is built (`activities/DiaryReadingActivity.kt:536-540`, option menu `:938`, `activities/DiaryMainActivity.kt:988`, `activities/StatisticsActivity.kt:107`).
- **List cards:** `DiaryMainItemAdapter.bindTo` (`:223-225`), `DiaryDashboardItemAdapter.bindData` (`:83-85`), `TimelineItemAdapter` (`:92`), `DiaryCalendarItemAdapter` (`:88`), `TimelineItemCard` (`:89`) and `LegacyDiaryItemCard` (`LegacyItemCard.kt:136`, given the parent Compose state's `fontSize`) apply the size on every bind, and the reading screen reapplies it whenever the contents change, such as after a decryption.
- When the main list rebinds its cards, `DiaryMainActivity` calls `applyMarkDownPolicy` again (`DiaryMainItemAdapter.kt:265`), so the code size of Markdown contents in the cards also takes the new setting.

## 6. Relative multiplier exceptions

The places that multiply the global setting or add an offset to it are exactly the list below. A multiplier is one of the five shared constants; only the offset stands apart. Every product is in sp and reaches `SimpleText` or `setTextSize(COMPLEX_UNIT_SP, …)`.

### 6.1 Policy multipliers

The five constants in `helper/Constants.kt:654-669` are every relative multiplier of the app (issue #615, PR #617). The values at the 15 sp setting are for reference; the drawn size is always the current setting × ratio. The old `CHIP_FONT_SIZE_RATIO`, `TAB_TEXT_SIZE_RATIO`, `SUB_TEXT_SIZE_RATIO`, `TITLE_FONT_SIZE_SCALE` and `BUTTON_FONT_SIZE_SCALE`, and the inline multipliers scattered across files, all moved to these five constants.

| Step | Constant | Ratio | At 15 sp | Targets |
| --- | --- | --- | --- | --- |
| XS | `FONT_SIZE_RATIO_XS` | ×0.75 | 11.25 sp | Badges and captions: symbol picker tabs (`SymbolTabStrip.kt:125`), D-Day card date and remaining days (`DDayCard.kt:130-131`), calendar day number, "+N" and diary label (`CalendarContent.kt:187,194`), streak card month and day number (`WritingStreakCard.kt:297-298`), alarm tag (`AlarmSettingCard.kt:123`), timeline filter arrow (`TimelineFilterPanel.kt:402`), tree debug status line (`TreeComponent.kt:503`), editor `symbolTextArrow` (`Context.kt:1924`), chart axes, legends and tooltips ([6.2](#62-statistics-chart-multipliers)), Markwon H6, XML `fontSizeRatio="xs"` (D-Day badge, backup times, bottom toolbar badge) |
| S | `FONT_SIZE_RATIO_S` | ×0.85 | 12.75 sp | Chips, secondary lines and code: `TagChip` and the XML `contentsLength`/`locationLabel` chips (`TagChip.kt:139`, `Context.kt:1919`), small and large toolbar subtitles (`TopAppBar.kt:103,205`), tree node sub-line (`TreeComponent.kt:493`), streak card rule chip, longest (cap 18 sp) and status (cap 16 sp) (`WritingStreakCard.kt:132,145,212,515-516`), D-Day dialog remaining detail (`DDayDialog.kt:97`), chart names, counts and percentages ([6.2](#62-statistics-chart-multipliers)), Markwon code and H5, XML `fontSizeRatio="s"` (dashboard description and rank mark, badges) |
| M | `FONT_SIZE_RATIO_M` | ×1.00 | 15.00 sp | Body and default: dialog title and button (`EasyDiaryAlertDialog.kt:116,224`), `DDayCard` ADD label, `DDayCardFlow` expand/collapse (`DDayCardFlow.kt:53`), `DDayDialog` date and time (`DDayDialog.kt:95`), empty list messages (`TimelineScreen.kt:158`, `TreeComponent.kt:201`), chart summary and segment labels ([6.2](#62-statistics-chart-multipliers)), Markwon H3 and H4, XML `fontSizeRatio="m"` (dashboard card titles and subtitles, option menu) |
| L | `FONT_SIZE_RATIO_L` | ×1.15 | 17.25 sp | Cards and small toolbar title: small toolbar title (`TopAppBar.kt:81`), `DDayDialog` remaining days (`DDayDialog.kt:96`), streak card title (`WritingStreakCard.kt:97`), dashboard card titles (was 17 sp, XML `fontSizeRatio="l"`), Markwon H2 |
| XL | `FONT_SIZE_RATIO_XL` | ×1.30 | 19.50 sp | Large titles: large toolbar title (`TopAppBar.kt:183`), postcard viewer and gallery expanded title (`PostcardViewerActivity.kt`, `GalleryActivity.kt` — `CollapsingTextAppearance.Inverse` 25 sp), `popup_encryption` description and keypad (20 and 23 sp, XML `fontSizeRatio="xl"`), Markwon H1 |

- Compose draws `SimpleText(fontSize = config.settingFontSizeSp * FONT_SIZE_RATIO_*)`, and XML `Context.initTextSize` draws `fontSizeSp * it.fontSizeRatio` sp (`extensions/Context.kt:1899-1909`).
- An XML ratio comes from `fontSizeRatio` (`views/FixedTextView.kt:26`), which reads the `app:fontSizeRatio` enum (`xs`, `s`, `m`, `l`, `xl`) of `res/values/attrs.xml:51`. A style can set it too (`styles.xml`: `text_number_button`, `text_dashboard_ranking`, `text_dashboard_description`, `text_popup_menu_item`, `text_dashboard_summary_sub_title`), and the `android:textSize` in the layout stays as the size before `initTextSize` runs and for previews.
- Ratios adjusted to the five steps: symbol tabs 0.7 → XS 0.75, D-Day sub-lines 0.70 → XS, small toolbar title 1.1 → L 1.15, large toolbar title 1.2/1.3 → XL 1.30, toolbar and streak status subtitles 0.9 → S 0.85, tree sub-line 0.8 → S 0.85, the four statistics charts ([6.2](#62-statistics-chart-multipliers)), Markwon H1–H6.
- **Offset exception — postcard font size slider:** `addFontSizeSp = (progress − 20) × POSTCARD_FONT_SIZE_STEP_SP` (0.5 sp) adds to `settingFontSizeSp` (±10.0 sp, 40 steps — `PostcardActivity.kt:164-165,204,307`, `activity_postcard.xml:47-48`, `Context.updateTextSize`). It stays a confirmed exception.

### 6.2 Statistics chart multipliers

All four statistics charts start from `labelFontSize = config.settingFontSizeSp` (sp) and multiply it by one of the five constants per element (`SymbolUsageChart.kt:85`, `TagTopTenChart.kt:103`, `WeightLineChart.kt:110`, `WritingTimeChart.kt:122`). A cap given in px (plot width, donut hole size, and so on) is converted to sp with `toSp()` before it is compared with the sp multiplier. The per-file `private const` multipliers are gone; only the confirmed exception `CENTER_VALUE_FONT_SCALE` (×1.9) and the lower bound `SEGMENT_FONT_SCALE_MIN` (0.6) remain.

| Chart | Element | Ratio | Defined by |
| --- | --- | --- | --- |
| `WritingTimeChart` | Day segment cell label, range, count, percent | M, XS, S, XS, multiplied once more by the cell-fit factor `segmentFontScale` 0.6–1.0 | `WritingTimeChart.kt:465-521,591,1161` |
| `WritingTimeChart` | Summary and total | M and S (shrunk by `room / slotWidth` when narrow) | `WritingTimeChart.kt:624-683` |
| `WritingTimeChart` | Axis label | XS, limited to width ÷ 12 | `WritingTimeChart.kt:752` |
| `TagTopTenChart` | Donut centre value, name, caption | ×1.9 (exception), M, XS, limited to 0.30, 0.13, 0.11 of the hole size | `TagTopTenChart.kt:482-485,816` |
| `TagTopTenChart` | Full-width legend name, count, percent | M (`labelFontSize` as it is), M, S | `TagTopTenChart.kt:590-613` |
| `TagTopTenChart` | Compact chip name, count, percent | S, S, XS | `TagTopTenChart.kt:707-726` |
| `SymbolUsageChart` | Rank digit and more line | S and S | `SymbolUsageChart.kt:271,323` |
| `WeightLineChart` | Axis label, value, legend, tooltip | XS (capped at width ÷ 9), XS, XS, XS | `WeightLineChart.kt:240,297,332,530-535` |

## 7. Fixed font sizes

These are the places that do not follow the global setting and fix an sp, dp or px size. After the five-step ratio work of issue #615 (PR #617, #618 and #619) only the confirmed exceptions below remain. A fixed sp size follows the system font size (font scale) exactly as the global setting does. A fixed dp size is handed over as `with(LocalDensity.current) { N.dp.toSp().value }`, so it keeps its dp size regardless of the scale.

### 7.1 Compose fixed sizes

| Component | Defined by | Size | Note |
| --- | --- | --- | --- |
| `AlarmSettingCard` alarm time | `AlarmSettingCard.kt:155-156` | 44 sp | Confirmed exception. The alarm tag uses XS ([6.1](#61-policy-multipliers)) |
| `WritingStreakCard` current streak number | `WritingStreakCard.kt:124,514` | ×1.6, cap 36 sp | Confirmed exception |
| `TagTopTenChart` donut centre value | `TagTopTenChart.kt:483,816` | ×1.9, capped by the hole size | Confirmed exception |
| `PinLockScreen` guide, boxes, keypad | `PinLockScreen.kt` | 16 dp | `with(LocalDensity.current) { 16.dp.toSp().value }` — confirmed exception |
| `FingerprintLockScreen` guide and change PIN | `FingerprintLockScreen.kt` | 16 and 14 dp | Same method — confirmed exception |
| `CustomElevatedSquareButton` label and badge | `Button.kt:143,157` | 10 and 7 dp | Same method — confirmed exception. The icon keeps its dp (`iconSize: Dp = 24.dp`, etc.) |

### 7.2 XML fixed sizes

The only XML sizes that stay outside the setting are the confirmed exceptions, `Button` and RemoteViews widgets. On a `FixedTextView`, `app:applyGlobalSize="false"` now means "do not draw at the plain setting size", and adding `app:fontSizeRatio` (xs, s, m, l, xl) makes `initTextSize` draw it at that step, the ratios of [6.1](#61-policy-multipliers). Only a view with `applyGlobalSize="false"` and no ratio keeps its layout size.

| Source | Target and value | Defined by |
| --- | --- | --- |
| Confirmed exception — lock screens | Lock screen keypad dp (Compose) | [7.1](#71-compose-fixed-sizes) |
| Confirmed exception — alarm clock | `dialog_alarm.xml:31` `text_alarm_time` 44 sp | `applyGlobalSize="false"`, no ratio |
| Confirmed exception — date stamps | `createdDate` (`item_post_card.xml:36`, `item_gallery.xml:30` — no size in the layout, so the TextView default 14 sp follows the device scale), `timeStampView` in `GalleryAdapter` and `PostcardAdapter` at 10 dp | skipped id of [3.1](#31-traversal-rules) |
| Confirmed exception — widgets | `widget_item_diary_main.xml` 16, 13, 11 sp (`@dimen/widget_text_title`, `_body`, `_meta`), `widget_diary_main.xml` and `layout-v29/widget_diary_main.xml` 16 sp (`bigger_text_size`) | RemoteViews — [7.3](#73-widget-page-indicator-export) |
| Confirmed exception — others | `PostcardActivity` font size slider (±10.0 sp offset), `DiaryPdfExporter` fixed pt sizes | [6.1](#61-policy-multipliers), [7.3](#73-widget-page-indicator-export) |
| `Button` | `android:textSize` of a `Button` (theme or layout size), for example the `decMode` radio buttons of `popup_encryption.xml` | [3.1](#31-traversal-rules) `is Button -> {}` |

- An `android:textSize` in a layout is only the size before `initTextSize` runs and for previews. For example `@dimen/basic_text_extra_small` (11 sp) of the D-Day badge `text_d_day_count` becomes 11.25 sp at the 15 sp setting through `app:fontSizeRatio="xs"`, and `basic_text_large` (17 sp) of a dashboard card title becomes 17.25 sp through `fontSizeRatio="l"`.
- A ratio on an `applyGlobalSize="false"` view takes the step closest to its old fixed size at the 15 sp setting — 17 sp → L, 15 sp → M, 13 sp → S, 11 sp → XS. Most layouts therefore look nearly the same at 15 sp and grow or shrink with the setting.
- Dialogs and popups that never called `initTextSize` read the setting now — the `setupDialogStuff` title (M), `WhatsNewDialog` body M and disclaimer S, `ColorPickerDialog` and `LineColorPickerDialog` through `initTextSize(root)` (M), `popup_encryption` through `initTextSize(root)` (description and keypad XL, guide and pass indicators M), and the `openFeelingSymbolDialog` search field (M).
- The expanded title of `activity_postcard_viewer.xml` and `activity_gallery.xml` is set in px at XL by `CollapsingToolbarLayout.setExpandedTitleTextSize` in `PostcardViewerActivity.applyHeaderColors()` and `GalleryActivity.applyHeaderColors()` (`spToPixelFloatValue(config.settingFontSizeSp * FONT_SIZE_RATIO_XL)`), instead of the fixed 25 sp of `CollapsingTextAppearance.Inverse`.

### 7.3 Widget, page indicator, export

- **Home screen widget:** `DiaryMainWidgetFactory`'s `widget_item_diary_main.xml` is fixed at 16, 13 and 11 sp (`widget_text_title`, `_body`, `_meta` in `res/values/dimens.xml`), and the empty widget `widget_diary_main.xml` at 16 sp. A widget never goes through the app process's `initTextSize`.
- **Gallery and postcard date stamp:** `createdDate` is skipped by `initTextSize` and stays at the TextView default size, while `timeStampView` in `GalleryAdapter.kt:91` and `PostcardAdapter.kt:77` is fixed at `dpToPixelFloatValue(10F)`, 10 dp.
- **Fast scroll bubble:** `FastScrollRecyclerView` defaults to 32 sp (`views/FastScrollRecyclerView.kt:82,555`); the `fastScrollPopupTextSize` attribute can change it.
- **Page indicator bubble:** `FigureIndicatorView` is fixed at `spToPixelFloatValue(12F)`, 12 sp, passed by its callers (`BannerViewPager.kt:43`, `DiaryFragment.kt:113`, `PhotoHighlightFragment.kt:124`).
- **PDF export:** `DiaryPdfExporter` fixes its sizes in pt regardless of the setting — body 12, title 17, meta 9.5, footer 8 (`utils/DiaryPdfExporter.kt:36-41`).
- **Notifications:** real notifications use the system notification layout. `partial_notification.xml` (10 sp) and `partial_notification_contents.xml` (13 sp) are previews on the developer screen `BaseDevActivity.kt:323-345`.

## 8. Markdown (Markwon) font sizes

With `config.enableMarkdown` on, diary contents (main list cards, dashboard cards, timeline, calendar, reading screen, postcard) are drawn by Markwon 4.6.2 (`gradle/libs.versions.toml:45`) through `Context.applyMarkDownPolicy(contentsView, contents, ...)` (`extensions/Context.kt:2703`). Their sizes are decided in one place, the `codeBlockTheme` plugin inside that function (`:2738-2762`), together with the `fontSizeSp` sp already applied to the TextView before the call.

### 8.1 Heading multipliers

| Heading | Step and ratio | At the 15 sp setting | Markwon default |
| --- | --- | --- | --- |
| H1 `#` | XL, `FONT_SIZE_RATIO_XL` 1.30 | 19.5 sp | 2.0 |
| H2 `##` | L, `FONT_SIZE_RATIO_L` 1.15 | 17.25 sp | 1.5 |
| H3 `###` | M, `FONT_SIZE_RATIO_M` 1.00 | 15.0 sp | 1.17 |
| H4 `####` | M, `FONT_SIZE_RATIO_M` 1.00 | 15.0 sp | 1.0 |
| H5 `#####` | S, `FONT_SIZE_RATIO_S` 0.85 | 12.75 sp | 0.83 |
| H6 `######` | XS, `FONT_SIZE_RATIO_XS` 0.75 | 11.25 sp | 0.67 |

- `headingTextSizeMultipliers(floatArrayOf(FONT_SIZE_RATIO_XL, FONT_SIZE_RATIO_L, FONT_SIZE_RATIO_M, FONT_SIZE_RATIO_M, FONT_SIZE_RATIO_S, FONT_SIZE_RATIO_XS))` (`extensions/Context.kt:2743-2753`) replaces the Markwon defaults (the HTML spec ratios 2.0 / 1.5 / 1.17 / 1.0 / 0.83 / 0.67). The app uses the five shared constants as they are.
- Markwon's `HeadingSpan` multiplies the TextView's current text size by this factor each time it draws (`MarkwonTheme.applyHeadingTextStyle`: `paint.setTextSize(paint.getTextSize() * multiplier)`). Headings therefore inherit the `fontSizeSp` sp applied to the TextView and follow the device font scale with it.
- No heading typeface is set, so headings are drawn fake-bold (`headingTypeface` is not passed).
- `headingBreakHeight(0)` (`:2754`) removes the rule Markwon's default 1dp would draw below H1 and H2.

### 8.2 Code sizes

- `codeTextSizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, config.settingFontSizeSp * FONT_SIZE_RATIO_S, resources.displayMetrics).toInt()` (`:2736-2741`) is computed once and given to both the code block `codeBlockTextSize(codeTextSizePx)` (`:2755`) and inline code `codeTextSize(codeTextSizePx)` (`:2761`). It converts 85% (S) of the sp setting in the sp unit and drops the fraction with `.toInt()` into an **integer px**. At 15 sp on a density-3, fontScale-1.0 screen that is 12.75 sp → 38 px, and at fontScale 1.3 it is 16.575 sp → 49 px, following the system scale.
- Code uses the app typeface through `FontUtils.getCommonTypeface(...)`, not a monospace font (`:2760`). Inline code is `Color.BLACK` on `0x9FFFCC80` (`:2759,2761`); a code block is `config.textColor` on `config.backgroundColor.darkenColor()` (`:2757,2758`).
- Markwon's `CodeSpan` and `CodeBlockSpan` write this absolute px with `paint.setTextSize(codeTextSize)`. Unlike headings they do not follow a later TextView size change: they take a new `config.settingFontSizeSp` only when `applyMarkDownPolicy` builds Markwon again (a list card rebind, or the reading screen putting its contents in again).

### 8.3 Inheritance and order of application

- **Body, tables, quotes, lists and links:** Markwon's table plugin (`:2777-2792`: 1dp border, 6dp cell padding, header row background primary at 50/255), quotes, list bullets and links set no text size and use the TextView's size as it is — the `fontSizeSp` sp set by `initTextSize`.
- **Headings:** a relative multiplier, so headings follow the TextView's final size whatever the order of `applyMarkDownPolicy` and `initTextSize`. `DiaryMainItemAdapter` and `DiaryDashboardItemAdapter` call `initTextSize` first, while `TimelineItemAdapter` and `DiaryCalendarItemAdapter` call `applyMarkDownPolicy` first; the result is the same.
- **Code:** bound to the `config.settingFontSizeSp` of the moment it is applied, so it is sensitive to order and reapplication. On `onResume` the reading screen reruns only `initTextSize(rootView)` (`DiaryReadingActivity.kt:1596`), so headings take the new size at once while the code size changes when `storedContents` differs and `applyMarkDownPolicy` runs again.
- The `isRecyclerItem = true` path (list cards) uses the same `codeBlockTheme` and differs only in the movement and link plugins (`:2794-2826`).

### 8.4 Other Markwon call sites

The two places outside diary contents that use Markwon do not use `codeBlockTheme` and draw with the Markwon defaults.

- **Settings manual viewer `MarkDownViewerScreen`** (`presentation/markdown/components/MarkDownViewerScreen.kt:143-170`): a plain `TextView` without `setTextSize` (Android default 14 sp, following the device font scale) and `Markwon.builder(...)` with no theme, so headings take the Markwon defaults (2.0 / 1.5 / 1.17 / 1.0 / 0.83 / 0.67) and code the default 0.87 ratio. It does not follow the app font or font size setting. `MarkDownViewerActivity` (`presentation/markdown/MarkDownViewerActivity.kt`) opens the settings manual and the FAQ and privacy documents in it.
- **Home widget `DiaryMainWidgetFactory.mMarkwon`** (`widgets/DiaryMainWidgetFactory.kt:49-77`): the default theme with spans only for bold, italic and list bullets. Markwon's default heading multipliers apply on top of the widget TextView's fixed sizes (16, 13 and 11 sp).
- `Context.parsedMarkdownString` (`extensions/Context.kt:3011`) converts a string with a plain, theme-less Markwon and nothing calls it at the baseline commit.

## 9. Rules for new UI text

- **Following the setting is the default.** In Compose use `SimpleText` or pass `config.settingFontSizeSp` (sp) as `fontSize`, hold that value as Compose state and re-read it on `ON_RESUME`. Pass sp as `TextUnit(sp, Sp)` or `.sp`, and do not convert it to px.
- **A size that differs from the plain setting uses one of the five ratio constants.** Multiply `config.settingFontSizeSp` by `FONT_SIZE_RATIO_XS`, `S`, `M`, `L` or `XL` (`helper/Constants.kt:654-669`). Do not add a new multiplier number; an exception the five steps cannot express is listed with its reason in [section 6](#6-relative-multiplier-exceptions).
- **In XML use a `FixedTextView` or a plain `TextView`** and make `initTextSize(root)` run when the screen opens and in `onResume`. To turn a fixed size of a layout into a ratio, give the `FixedTextView` `app:applyGlobalSize="false"` and `app:fontSizeRatio="xs|s|m|l|xl"` (a style can set the ratio too). A dialog layout that `initTextSize` does not reach has its caller call `initTextSize(root)` or set `setTextSize(COMPLEX_UNIT_SP, config.settingFontSizeSp * FONT_SIZE_RATIO_*)` itself.
- **When `applyGlobalSize = false` without a ratio or another fixed size is right, leave a one-line comment with the reason** and add it to [section 7](#7-fixed-font-sizes). Pick the unit deliberately — `sp` follows the system font size (font scale) and `dp` does not, so a fixed dp size in Compose is handed over as `with(LocalDensity.current) { N.dp.toSp().value }`.
- **Change Markdown size rules in one place**, the `codeBlockTheme` of `applyMarkDownPolicy`, and update [section 8](#8-markdown-markwon-font-sizes) with it. The heading multipliers use the five steps (XL / L / M / M / S / XS).
- **Keep stored values within 10.0 – 35.0 sp:** a new entry point goes through `FontSizeSpMath.normalizeSp` (the 0.5 sp grid) or `coerceSp` and `config.settingFontSizeSp`. Do not read the legacy `config.settingFontSize` (px) in new code.

## 10. Deferred items

The items below are intentionally kept as is / deferred for now. Revisit them in a separate issue when needed.

- **Sizes that look fixed in the layout but are overwritten:** `text_task_todo_chip` 12 sp (`activity_diary_main.xml:50` and land) and `dialog_alarm.xml` `text_alarm_days` 16 sp (`:50`) become M (`fontSizeSp`) as soon as `initTextSize` runs. Reading only the layout makes them look fixed.
- **Buttons in `Context.updateTextSize`:** `updateTextSize` does not skip `Button` and adds the same sp to every text (`:1865-1887`).
- **Settings keys kept for backup:** The legacy `Config.settingFontSize` getter is read only by the backup export (`Context.kt:2049`).
- **Sizes kept as confirmed exceptions:** `AlarmSettingCard` time 44 sp (`AlarmSettingCard.kt:156`), `WritingStreakCard` current number ×1.6 with the 36 sp cap (`:124,514`), `TagTopTenChart` donut centre value ×1.9 (`:483,816`), and the lock screens at 16 dp / 14 dp (`PinLockScreen.kt`, `FingerprintLockScreen.kt`, `Button.kt:143,157`) are the confirmed exceptions of [section 7](#7-fixed-font-sizes).
- **Sizes left outside the ratio work:** the name label `item_weather.xml` at 12 dp on the symbol picker search results, the settings progress message `fragment_settings_progress.xml` at 15 dp, and the developer notification previews `partial_notification.xml` at 10 sp and `partial_notification_contents.xml` at 13 sp were not part of this five-step ratio work.
- **Manual viewer and widget using Markwon defaults:** `MarkDownViewerScreen` does not follow the app font or size setting (Android default 14 sp, Markwon default heading multipliers 2.0 / 1.5 / 1.17), and the widget Markwon also uses the default heading multipliers.
- **Export, fast scroll, page indicator:** `DiaryPdfExporter` fixes pt sizes (12 / 17 / 9.5 / 8, `:36-41`), the fast scroll bubble defaults to 32 sp (`FastScrollRecyclerView.kt:82,555`), and the `FigureIndicatorView` page indicator is fixed at 12 sp (`FigureIndicatorView.kt:58`).
