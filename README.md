**English** | [한국어](README_ko.md) | [Wiki](https://github.com/hanjoongcho/aaf-easydiary/wiki)

# Easy Diary

[![Awesome](https://raw.githubusercontent.com/sindresorhus/awesome/main/media/badge.svg)](https://github.com/unicodeveloper/awesome-opensource-apps)
[![Awesome Kotlin Badge](https://kotlin.link/awesome-kotlin.svg)](https://github.com/KotlinBy/awesome-kotlin)
[![GitHub Release](https://img.shields.io/github/v/release/hanjoongcho/aaf-easydiary?label=release)](https://github.com/hanjoongcho/aaf-easydiary/releases/latest)
[![License][licensesvg]][LICENSE]
[![Wiki](https://img.shields.io/badge/docs-wiki-blue)](https://github.com/hanjoongcho/aaf-easydiary/wiki)

<img src="screenshots/ic_launcher.png" width="96" alt="Easy Diary app icon">

**Your days, kept simply — and kept yours.** Easy Diary is a diary application optimized for the best user experience: free, ad-free and open source (GPL-3.0), maintained since 2017, with your entries stored on your device.

<p align="center">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/en/01.jpg" width="260" alt="Easy Diary splash screen — Your Own Diary">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/en/02.jpg" width="260" alt="Easy Diary home feed with photo diary cards, tags and quick actions">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/en/03.jpg" width="260" alt="Easy Diary entry detail with attached photos and tags">
</p>
<p align="center">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/en/04.jpg" width="260" alt="Easy Diary calendar with the writing-streak grass map">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/en/05.jpg" width="260" alt="Easy Diary tag statistics with symbol rankings and the top 10 tag chart">
  <img src="https://aafactory.github.io/repo_images/2026/easydiary/en/06.jpg" width="260" alt="Easy Diary schedule settings for diary reminders and auto backup">
</p>

## Why Easy Diary

- **No ads, no account, no in-app purchases.** Free and open source under GPL-3.0, and your entries stay on your device.
- **Write it your way.** Keyboard or voice, Markdown preview, a sketch pad and photos right inside the entry.
- **Find it again later.** Calendar, timeline, highlighted search, multi-tag filters, about 300 built-in symbols and room for your own custom symbols.
- **See the bigger picture.** Dashboard rankings for symbols and tags, a writing-streak heatmap, the diary tree, a D-Day counter and "On This Day".
- **Back it up safely.** Back up to the app, a folder you pick, or Google Drive in the Play build — with a password it becomes an AES-256 ZIP.
- **Make it yours.** 192 color themes, a color picker, custom TTF fonts, and a PIN or fingerprint lock when you want one.

## Download
Download the latest APK from the [Releases](https://github.com/hanjoongcho/aaf-easydiary/releases/latest) page or click the badges below.

<a href='https://play.google.com/store/apps/details?id=me.blog.korn123.easydiary'><img alt='Get it on Google Play' src='https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png' width="258" height="98"/></a>
<a href='https://f-droid.org/en/packages/me.blog.korn123.easydiary'><img alt='Get it on F-Droid' src='screenshots/fdroid.png' height="98"/></a>
<a href='https://github.com/hanjoongcho/aaf-easydiary/releases/latest'><img alt='Get it on GitHub' src='screenshots/get-it-on-github.png' height="98"/></a>

Every [GitHub release](https://github.com/hanjoongcho/aaf-easydiary/releases/latest) carries two APKs — pick the one that matches how you installed the app:

| Build | APK file | Signing key |
| --- | --- | --- |
| Google Play | `app-gmsProdRelease-*.apk` | Same key as Google Play, so it updates the Play build in place |
| FOSS | `app-fossRelease-*.apk` | Different key from F-Droid — back up, uninstall, then reinstall to switch |

**Obtainium** ([ImranR98/Obtainium](https://github.com/ImranR98/Obtainium)) can follow these releases for you. Add `hanjoongcho/aaf-easydiary` and set the APK filter to match your build:

- Google Play build: `app-gmsProdRelease-.*\.apk$`
- FOSS build: `app-fossRelease-.*\.apk$`

> Back up your entries before switching builds. The Google Play, F-Droid and GitHub FOSS builds each use a different signing key, so the installed app has to be removed first — and removing it deletes the diary stored on the phone.

## Features

### ✍ Say it out loud or type it out, then see it before you save
Write or edit an entry with the keyboard or with voice recognition, in Markdown syntax, and check the preview to see how the finished page will look.

### 🔍 Find the line you only half remember
Search brings up saved entries at once and highlights the matching words, so you land on the right sentence instead of scrolling past it.

### 📅 Every day keeps its own place
Entries are organized by date in the built-in calendar. Tap a date and read what that day was like.

### 🕒 Read it back in order
The timeline lays your entries out from the earliest to today, for the days when you simply want to keep reading.

### 🏷 One entry, as many tags as it deserves
Attach several tags to a single entry, keep the tag list tidy, and filter the whole diary by one or more tags at once.

### 🎯 A face for every kind of day
Nine families — weather, mood, daily life, tasks, food, leisure, landscape, symbols and flags — and about 300 built-in symbols among them. One look at the list tells you what kind of day it was. (The FOSS build carries the weather and task families.)

Your own pictures can join them: register a photo or an icon as a custom symbol, add it to a category in the symbol picker, then rename, move or delete it there. Custom symbols have appeared alongside the standard symbols since [v1.4.359](https://github.com/hanjoongcho/aaf-easydiary/releases/tag/v1.4.359.202612110).

### 📊 The dashboard keeps the score
Lifetime, last 30 days and last 7 days rankings of symbols and tags, a writing streak with a heatmap, a diary tree, a D-Day counter (BETA) and "On This Day" — all on one screen.

### ⏰ Reminders and backups that turn up on time
Set a diary-writing reminder for an exact time, and let automatic backups run the same way: the database, Google Drive in the Google Play build, or a full archive to a folder you pick.

### 📷 Photos and sketches, right next to the words
Attach a photo to an entry or draw a sketch in it, let the dashboard pull your photos into a highlight, and open any of them in a full-screen viewer.

### 🃏 Send a day as a postcard
Build a postcard out of an entry and its photos and share it with someone. Anniversaries and holiday greetings land a little better that way.

### 🔒 Yours alone
A PIN or your fingerprint stands between the diary and anyone else holding the phone.

### 🎨 192 themes, and a color picker on top
Choose one of 192 color themes, or mix your own text and background colors with the color picker when none of them fits.

### 🔤 Bring your own font
Custom TTF fonts are supported: drop the file into the Easy Diary font directory and use it in the app.

### 📊 Three charts, straight to the point
When in the day you write, how much each symbol is used, and the top 10 tags. That is the whole set.

### 💾 Back it up, lock it up, bring it back
Back up the database, tags, custom symbols, schedules and attached photos to the app's own storage or a folder you pick — optionally as a password-protected (AES-256) ZIP — and restore them from there. The Google Play build also backs these up to Google Drive.

What each backup path carries and how to restore from it is described in **[Backup and Restore](https://github.com/hanjoongcho/aaf-easydiary/wiki/Backup-and-Restore)**. The app lock, symbols and tags, and schedules are on the **[Wiki Home](https://github.com/hanjoongcho/aaf-easydiary/wiki)**.

## Previews (v1.4.360.202612150 – Present)
### Overview
https://github.com/user-attachments/assets/ce00f5bf-701d-4a02-ade7-0db7234e8a10

### Markdown & Tag-Chips
https://github.com/user-attachments/assets/a0e2bb39-2674-40ee-9a95-46743e69534b

### Custom Themes
https://github.com/user-attachments/assets/acb8cc59-45ca-48ce-9d02-039f0462d8c3

### Custom Symbols
https://github.com/user-attachments/assets/6b74526e-2242-4b28-9183-2773e1484c1b

### Attach Photos
https://github.com/user-attachments/assets/ac3e3510-4378-4dc4-9bb7-f3731edd689f

### Post Card
https://github.com/user-attachments/assets/6722e469-7c76-4b41-b8e5-1c8c84a3ea4f

### Dashboard
https://github.com/user-attachments/assets/3f3ad3a6-76ba-4d38-b2dd-c65da4ed8781

## Previews (2018 – 2026)

<details markdown="1">
<summary>Expand / Collapse</summary>

### Overview
[![Video Label](https://user-images.githubusercontent.com/7098851/236051294-2977764f-8878-4b3f-a1b2-e66e22daa99a.png)](https://youtu.be/7Lg8o-RHFhY)
### Custom Themes
[![Video Label](https://user-images.githubusercontent.com/7098851/236051470-ca8585ec-2552-4d89-8385-63f8b60a40a6.png)](https://youtu.be/hqdfXEfhvxQ)
### Markdown Syntax
[![Video Label](https://user-images.githubusercontent.com/7098851/236051854-5a71dec5-ef8d-4555-bbfd-fad54450c810.png)](https://youtu.be/dViTBSIHpwU)
### Welcome Dashboard Popup
[![Video Label](https://user-images.githubusercontent.com/7098851/236052799-2d4fad30-30df-4698-8d53-96d0a19e3ca4.png)](https://youtu.be/wzSXtfg_JEs)
### Attached Photo Highlights
[![Video Label](https://user-images.githubusercontent.com/7098851/236053272-be8f0682-03c7-41b6-b490-8eae065b7236.png)](https://youtu.be/9AuGKZwZEB0)
### Location Information Display
[![Video Label](https://user-images.githubusercontent.com/7098851/236053735-f5ba6818-9ccd-439d-87ca-81cfbcde76f4.png)](https://youtu.be/DqJadC7YqKQ)
### Optimized Card View Design
[![Video Label](https://user-images.githubusercontent.com/7098851/236054115-895f0795-f50c-4553-b4ce-108ed14f270b.png)](https://youtu.be/T-9l0Q1GmF4)
### Calendar Start Day
[![Video Label](https://user-images.githubusercontent.com/7098851/236054537-e768d899-230b-43bd-9bb6-7cc98d9d95d0.png)](https://youtu.be/8JBuV5pHyXY)
### Font Settings
[![Video Label](https://user-images.githubusercontent.com/7098851/236054817-c28de2ce-4ce9-477f-acac-ccaa91067e21.png)](https://youtu.be/o4RUw3lBEtc)
### Google Drive Integration
[![Video Label](https://user-images.githubusercontent.com/7098851/236055151-cbb8d709-9d90-4c26-85f1-dc945aaeb118.png)](https://youtu.be/vS9aszhEhwk)
### Easter Egg (Custom Symbols)
[![Video Label](https://user-images.githubusercontent.com/7098851/236055835-87247600-9b85-4a7e-9765-e3741b8c7c0e.png)](https://youtu.be/2vLxdrQTAio)

</details>

## Classic Previews (Prior to 2018)

<details markdown="1">
<summary>Expand / Collapse</summary>

### Write Diary (Voice or Keypad)
<p align="left">
<img src="screenshots/01_1.jpg">
<img src="screenshots/01_2.jpg">
</p>

### Search Diary
<p align="left">
<img src="screenshots/02.jpg">
</p>

### Read Diary
<p align="left">
<img src="screenshots/03_1.jpg">
<img src="screenshots/03_2.jpg">
</p>

### Edit Diary
<p align="left">
<img src="screenshots/04.jpg">
</p>

### Chart
<p align="left">
<img src="screenshots/05.jpg">
</p>

### Calendar
<p align="left">
<img src="screenshots/06.jpg">
</p>

### Diary Postcards
<p align="left">
<img src="screenshots/app_easydiary10_01_en.png" width="288" height="512">
<img src="screenshots/app_easydiary10_02_en.png" width="288" height="512">
<img src="screenshots/app_easydiary10_03.png" width="288" height="512">
<img src="screenshots/app_easydiary10_04.png" width="288" height="512">
<img src="screenshots/app_easydiary10_05_en.png" width="288" height="512">
<img src="screenshots/app_easydiary10_06_en.png" width="288" height="512">
<img src="screenshots/app_easydiary10_07_en.png" width="288" height="512">
</p>

### Timeline
<p align="left">
<img src="screenshots/08_1.jpg">
<img src="screenshots/08_2.jpg">
<img src="screenshots/08_3.jpg">
</p>

### Advanced Settings
<p align="left">
<img src="screenshots/app_easydiary09_01_en.png" width="288" height="512">
<img src="screenshots/app_easydiary09_03_en.png" width="288" height="512">
<img src="screenshots/app_easydiary09_02_en.png" width="288" height="512">
<img src="screenshots/app_easydiary06_en.png" width="288" height="512">
</p>

</details>

## Documentation
* [Wiki Home](https://github.com/hanjoongcho/aaf-easydiary/wiki) — backup and restore, app lock, symbols and tags, schedules and permissions
* [FAQ](./docs/faq/faq_en.md) — short answers to the questions that come up most
* [Build Guide](./docs/build-guide.en.md) — requirements, the four flavors, signing, and the build, test and Room schema steps
* [Android Version History](./docs/android-version-history.en.md) — every Android release from 1.0 to 17 and how Easy Diary handles each API level
* [ADR and Diagram Guide](./docs/adr/README.en.md) — how architecture decisions and diagrams are recorded

## User Manual
As of 2023, user manuals are available on Notion and YouTube. These manuals are based on versions before v1.4.360.202612150, so some features may differ from the current version.
* [Easy Diary Manual v0.1](https://spiced-skirt-15c.notion.site/User-Manual-v0-1-909b1fc94f5e40ccb8e8e560911c2e52)

For the latest features and more detailed explanations, see the **[Wiki Home](https://github.com/hanjoongcho/aaf-easydiary/wiki)**. If a guide you need is still missing from the wiki, open an [issue](https://github.com/hanjoongcho/aaf-easydiary/issues) to request it, and we'll add it to the wiki.

## Privacy Policy
* [Easy Diary Privacy Policy](https://hanjoongcho.github.io/aaf-easydiary/Privacy)

## How to Build
The FOSS flavor and the Google development flavor (`gmsDev`) build out of the box, with nothing but Android Studio. `foss` and `gmsDev` share the fifteen 2D flat vector weather symbols in `app/src/weatherCommon/res`; the Google Play flavor (`gmsProd`) and the local `lab` need the icon resources that are not in the repository.

* FOSS (`foss`) — no extra setup: `./gradlew assembleFossRelease`
* GMS development (`gmsDev`) — no extra setup: `./gradlew assembleGmsDevDebug` (the OAuth client ID in `keys.xml` and the shared weather vectors are in the repository)
* Google Play (`gmsProd`) and `lab` — needs an OAuth client ID in `keys.xml`, the ten Flaticon weather icons and the other symbol drawables that `.gitignore` keeps out of the repository

Signing keys (`local.properties`), requirements, per-flavor icon lists and build commands are in the **[Build Guide](./docs/build-guide.en.md)**.
The rest of the documentation, including backup and lock details, is at the **[Wiki Home](https://github.com/hanjoongcho/aaf-easydiary/wiki)**.

## Translation
Special thanks to everyone who helped translate this app. The app ships in the 12 languages below; its text lives in 13 `strings.xml` resources — these 12 plus the default `values` (English) — as [CONTRIBUTING.md](CONTRIBUTING.md#ui-strings-and-the-13-locales) describes. The AI-assisted text in each language is maintained with Pickle (AI assistant) and Gemini (AI assistant):

| Language | Resource | Contributors |
| --- | --- | --- |
| Korean | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-ko/strings.xml) | [hanjoongcho](https://github.com/hanjoongcho) |
| English | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-en/strings.xml) | [hanjoongcho](https://github.com/hanjoongcho) |
| Japanese | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-ja/strings.xml) | [ScratchBuild](https://github.com/ScratchBuild) |
| German | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-de/strings.xml) | [fulmeek](https://github.com/fulmeek) |
| Italian | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-it/strings.xml) | [FrancescoFernicola](https://github.com/FrancescoFernicola)<br>[margherita-martinelli](https://github.com/margherita-martinelli)<br>[antcont](https://github.com/antcont) |
| French | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-fr/strings.xml) | [Larnicone](https://github.com/Larnicone) |
| Hindi | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-hi/strings.xml) | [Prasanta-Hembram](https://github.com/Prasanta-Hembram) |
| Santali | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-sat/strings.xml) | [Prasanta-Hembram](https://github.com/Prasanta-Hembram) |
| Russian | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-ru/strings.xml) | [stikice](https://github.com/stikice)<br>Nikita Epifanov |
| Chinese (Simplified) | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-zh-rCN/strings.xml) | [WAining](https://github.com/WAining)<br>[liuteng-sy](https://github.com/liuteng-sy)<br>[Nriver](https://github.com/Nriver) |
| Chinese (Traditional) | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-zh-rTW/strings.xml) | [ei9](https://github.com/ei9) |
| Spanish | [strings.xml](https://github.com/hanjoongcho/aaf-easydiary/blob/master/app/src/main/res/values-es/strings.xml) | [Khahory](https://github.com/Khahory) |

## Contributing
* [Contributing](CONTRIBUTING.md) — the contribution rules; pull requests go to the `develop` branch, not to `master`.
* [Build Guide](./docs/build-guide.en.md) — how to build the app and run its tests before you open one.

## License

| Component | License |
| --- | --- |
| Easy Diary | [GNU General Public License v3.0][LICENSE] |
| Third-party libraries | [Third-Party License][THIRDPARTY.md] |

## Star History

If Easy Diary helped you keep a few days, a star ⭐ helps someone else find it too — thank you!

[![Star History Chart](https://api.star-history.com/svg?repos=hanjoongcho/aaf-easydiary,hanjoongcho/aaf-easyphotomap,hanjoongcho/aaf-easypassword&type=Date)](https://star-history.com/#hanjoongcho/aaf-easydiary&hanjoongcho/aaf-easyphotomap&hanjoongcho/aaf-easypassword&Date)

## Other Apps by the Developer (Ad-Free & No In-App Purchases)

These apps by the same developer have no ads and no in-app purchases. They need neither an account nor a network connection: everything is stored on the device.

* [vocabook](https://github.com/hanjoongcho/vocabook) — [Web](https://hanjoongcho.github.io/vocabook/): an English vocabulary app built with Jetpack Compose. Add words by hand or import them as CSV, then learn them with flashcards, pronunciation, multiple-choice and spelling quizzes, a wrong-answer notebook and spaced repetition.
* [gugudan](https://github.com/hanjoongcho/gugudan) — [Web](https://hanjoongcho.github.io/gugudan/): a multiplication-table game built with Jetpack Compose. Practise one table at a time, take random quizzes or a 60-second time attack, and compete in the on-device hall of fame.
* [watchface-octocat](https://github.com/hanjoongcho/watchface-octocat) — [Web](https://hanjoongcho.github.io/watchface-octocat/): Octocat Dark, a watch face for the Galaxy Watch 7 and any Wear OS 5+ watch. The inverted GitHub mark sits on pure black with the date, a 24-hour clock, battery, steps and heart rate, drawn by the watch itself with Watch Face Format v2.

[licensesvg]: https://img.shields.io/badge/License-GPL--3.0-brightgreen.svg
[LICENSE]: https://github.com/hanjoongcho/aaf-easydiary/blob/master/LICENSE
[THIRDPARTY.md]: https://github.com/hanjoongcho/aaf-easydiary/blob/master/THIRDPARTY.md
