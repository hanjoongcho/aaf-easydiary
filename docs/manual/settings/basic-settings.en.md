# Basic Settings

**English** · [한국어](basic-settings.ko.md)

**Settings → Basic Settings** is the first page of [Settings](README.en.md). It holds the everyday options — the theme, how the editor and keyboard behave, what a diary card shows, and how the calendar and search work. Most changes are saved the moment you make them; only **Theme** opens a screen of its own with a save button. In portrait the cards stack in one column; in landscape they sit two to a row.

- **Baseline:** `origin/develop` at [`4cd8ed11446ee80740fb3e33dc309aa1178f8698`](https://github.com/hanjoongcho/aaf-easydiary/commit/4cd8ed11446ee80740fb3e33dc309aa1178f8698) (2026-12-23).
- **Related documents:** [Settings](README.en.md), [FAQ](../../faq/faq_en.md).

## Contents

- [At a glance](#at-a-glance)
- [Theme](#theme)
- [Writing and the editor](#writing-and-the-editor)
- [Photo highlights](#photo-highlights)
- [Tasks, tags and location](#tasks-tags-and-location)
- [Language and display](#language-and-display)
- [Search and calendar](#search-and-calendar)
- [Diary cards and editor](#diary-cards-and-editor)

## At a glance

| Card | Kind | Starts at | Notes |
| --- | --- | --- | --- |
| **Theme** | Opens the theme screen | — | Four colors and four theme presets |
| **Markdown Syntax** | Switch | Off | Also on the [BETA] Quick Settings screen |
| **Keyboard Incognito Mode** | Switch | Off | Keyboards that support the no-learning flag |
| **[BETA] Quick Settings** | Switch | Off | Shake the device to open it |
| **Attached photo highlights (Main Screen)** | Switch | Off | — |
| **Attached photo highlights (Dashboard)** | Switch | Off | — |
| **Align the task symbol to the top** | Switch | Off | Diary list and home-screen widget |
| **Overdue task notification** | Switch | Off | Needs the notification permission (Android 13+) |
| **Manage tags** | Opens tag management | — | — |
| **Location information display** | Switch | Off | Asks for the location permissions |
| **Language** | Dialog; the card shows the current language | System Default | 12 languages and System Default |
| **Thumbnail size** | Dialog; the card shows e.g. `50.0dp x 50.0dp` | 50 dp | 40–200 dp in 10 dp steps |
| **Datetime Formatting** | Dialog; the card previews the current format | Full date + short time | Six choices |
| **All day by default** | Switch | Off | — |
| **Time Format** | Choice: Default / 12-hour (AM/PM) / 24-hour | Default | — |
| **Diary content summary** | Switch | On | — |
| **Max Lines** (shown only while Diary content summary is on) | Dialog; the card shows `3 Lines` | 3 lines | 1–20 lines |
| **Optimize card view design** | Switch | On | — |
| **Case sensitive** | Switch | Off | — |
| **Calendar start day** | Choice: Saturday / Sunday / Monday | Sunday | — |
| **Calendar sort option** | Choice: Ascending / Descending | Descending | — |
| **Text counting** | Switch | Off | — |
| **Elapsed days** | Switch | Off | — |
| **Scroll position setting** | Switch | Off | — |
| **Google Play In-App Review** (GMS build only) | Switch | On | Hidden in the F-Droid build |

## Theme

**Theme** — *Set the primary color of the application.*

Tapping the card opens the customization screen. It has two groups:

* **User Custom Setting** — **Primary color**, **Card View background color**, **Screen background color** and **Text color**. Tap one to pick its color.
* **Automatic setting using themes** — **EasyDiary Theme**, **Dark Theme**, **Green Theme**, **Brown Theme**. Each fills in a ready-made set of the four colors.

A **Save** button appears in the top bar once you change a color. Saving applies the colors; the main screen then reopens with the new theme.

## Writing and the editor

### Markdown Syntax

*If you activate the Markdown Syntax option, you can enter various formats using MarkDown syntax when writing a diary.*

Off at first. Turned on, the diary text is drawn with Markdown formatting: headings, bold and italic, code blocks and the rest. The switch also appears on the **[BETA] Quick Settings** screen.

### Keyboard Incognito Mode

*Stops the keyboard from learning the words you type in the diary, so diary contents are not kept as personalized suggestions or auto-completion. (Applies only to keyboards that support this mode.)*

Off at first. Turned on, the app asks the keyboard not to learn from or personalize suggestions for the diary title and body fields (`EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING`). A keyboard that ignores the flag behaves as before.

### [BETA] Quick Settings

*If you enable this option, you can shake your device to open the quick settings screen.*

Off at first. Turned on, shaking the device opens the quick settings screen. That screen holds **Markdown Syntax**, **Attached photo highlights (Main Screen)**, **Attached photo highlights (Dashboard)** and **Optimize card view design**; in the GMS build it also has a **Sync Google Calendar** card that starts the calendar sync at once.

## Photo highlights

### Attached photo highlights (Main Screen) / (Dashboard)

*Based on today's date, photos attached in the past are displayed in the highlight area in units of years and months. If there are no yearly or monthly attachments for today's date, the highlight area is not activated.*

Two separate switches, both off at first: one for the highlight banner on the main screen, one for the highlight area on the dashboard. Each shows photos attached on this day in past years and months; with nothing attached for today's date, the highlight area stays hidden. Switching one on clears the cached scan so the highlight is worked out again.

## Tasks, tags and location

### Align the task symbol to the top

*Diaries with a Task Symbol of TODO or DOING are placed at the top of the list.*

Off at first. Turned on, entries carrying the TODO or DOING task symbol are placed before the rest, in the diary list and in the home-screen widget's list.

### Overdue task notification

*At launch, the app tells you about unfinished TODO and DOING tasks whose date has already passed. Tasks dated today or later are left alone.*

Off at first. Turned on, each time the app launches it posts a notification for every TODO or DOING diary dated before today; tapping a notification opens that diary. An encrypted diary is announced with a notice instead of its content. The notifications use their own channel, so they can be silenced without muting schedules.

Turning the switch on needs Android's notification permission. When notifications are off, the app shows a dialog — **Notifications are turned off** — explaining that an overdue task cannot be announced, and the switch stays off until notifications are allowed.

### Manage tags

*Rename or delete the tags you have used*

Opens the tag management screen. Tags themselves are explained in [Diary Symbols and Tags (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Diary-Tags-and-Symbols).

### Location information display

*The location information is displayed in the diary using GPS information.*

Off at first. Turned on, the diary records and shows its location from GPS. Turning it on asks for the location permissions (coarse, then fine); if the phone's location service is off, the app opens the system location settings screen. When the setting is on, the app shows `GPS provider setting is activated!!!`; when the request does not complete, it shows `The request operation did not complete normally.` (both messages are in English in every app language). If the app does not hold the location permissions when the page opens, the switch is turned off again.

## Language and display

### Language

*Set the app language override device settings*

The card shows the language in use. Tapping it opens the language list: **System Default**, **Deutsch**, **English**, **Español**, **Français**, **हिन्दी**, **Italiano**, **日本語**, **한국어**, **Русский**, **Santali**, **简体中文**, **繁體中文**. The choice applies at once and recreates the screen; **System Default** follows the phone's language again.

### Thumbnail size

*Sets the thumbnail size of the photo attached to the diary. The set size only applies to the diary creation and modification screen, not to the search screen.*

The card shows the current size (for example `50.0dp x 50.0dp`). The dialog lists **40dp x 40dp** through **200dp x 200dp** in 10 dp steps; a fresh install starts at **50 dp**.

### Datetime Formatting

*Set the date and time display format. (The set display format is applied to most screens except for the timeline and diary creation screens.)*

The card previews the current format. The dialog (titled `Datetime formatting`) lists six choices, each shown as today's date and time written that way:

| Choice | Date part | Time part |
| --- | --- | --- |
| Full date + full time | Full | Full |
| **Full date + short time** (default) | Full | Short |
| Long date + long time | Long | Long |
| Medium date + medium time | Medium | Medium |
| Medium date + short time | Medium | Short |
| Short date + short time | Short | Short |

The chosen format applies to most screens except the timeline and the diary writing screen, and the home-screen widget is redrawn with it.

### All day by default

*New diary entries start with All day checked, so only the date is saved. Uncheck All day on the writing screen to enter a time. This does not affect an existing diary you edit.*

Off at first. Turned on, a new entry starts with **All day** checked — only the date is saved and the time is set to 00:00:00 — and you can uncheck it on the writing screen to enter a time.

### Time Format

*Choose how the time is displayed on diary screens. The default follows the display format of the device language.*

A choice of three:

* **Default** — follows the phone language's display format (the starting value).
* **12-hour (AM/PM)**
* **24-hour**

The choice is applied to the time shown on diary screens; the home-screen widget and the Datetime Formatting preview follow it too.

### Diary content summary

*Summarize the contents of the diary provided in the calendar, timeline, search screen, and so on.*

On at first. Turned on, diary contents are shown as a summary in the calendar, the timeline, the search screen and similar places.

### Max Lines

*Set the maximum number of lines to be displayed when the content summary option is activated.*

This card appears only while **Diary content summary** is on. The card shows the current value (`3 Lines` at first). The dialog offers **1 to 20 lines**; the starting value is **3 lines**.

### Optimize card view design

*Optimize the card view design for device.*

On at first. Adjusts the card layout — the spacing and padding of diary cards and settings cards — to suit the device.

## Search and calendar

### Case sensitive

*When enabled, search becomes case-sensitive.*

Off at first. Turned on, a diary search matches the upper and lower case of English letters exactly.

### Calendar start day

*Set the start day of the week.*

A choice of **Saturday**, **Sunday** and **Monday** (in that order); **Sunday** is the starting value. It sets the first column of the calendar.

### Calendar sort option

*Set the sort order of the daily diary list in the calendar screen.*

A choice of **Ascending** and **Descending**; **Descending** is the starting value. It sets the order of the diary list for a day in the calendar screen.

## Diary cards and editor

### Text counting

*Count the number of characters in the diary body.*

Off at first. Turned on, the app shows the number of characters in the diary body (`Characters: 123`) — while writing, in the reading view and on diary cards. An encrypted entry's preview is left out.

### Elapsed days

*Shows the days elapsed since the diary was written as a D-Day badge at the top left of the card.*

Off at first. Turned on, each diary card gets a D-Day badge at its top left: `D＋n` for n days since the entry was written, and `D-Day` for today. An entry dated in the future already shows `D－n` whether the switch is on or not.

### Scroll position setting

*When the edit screen starts, the scroll position on the browse screen is maintained. If this setting is not set, scrolling moves to the last position of the text.*

Off at first. Turned on, opening the edit screen keeps the scroll position you were at in the reading screen. Turned off, the editor puts the cursor in the body and scrolls to the end of the text.

### Google Play In-App Review (GMS build only)

*If you use Easy Diary for a specific period, the Google Play review registration dialog will be activated. If you do not want to use the review registration function or if the Google Play dialog opens after review registration, you can disable this option to prevent the dialog from opening.*

On at first. In the GMS build, after the app has been used for a while (in the current code, more than 30 launches and more than 300 diaries) the Google Play review dialog can appear; turn this switch off to stop it from opening. The switch is hidden in the F-Droid build, which has no Google Play review flow.

---

**[한국어로 보기 →](basic-settings.ko.md)**
