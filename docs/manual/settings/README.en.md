# Settings

**English** · [한국어](README.ko.md)

**Settings** holds everything you can change about how Easy Diary looks, writes and backs up. Open it from the main screen: tap the menu button (☰) at the top right, then **Settings**.

The screen is a row of pages you move through sideways — swipe left and right, or follow the dots at the bottom. The name of the page you are on appears in the top bar, next to the back arrow (in the GMS build as the subtitle under an empty title), and a lightbulb button in the bar opens the online user manual for that page.

- **Baseline:** `origin/develop` at [`4cd8ed11446ee80740fb3e33dc309aa1178f8698`](https://github.com/hanjoongcho/aaf-easydiary/commit/4cd8ed11446ee80740fb3e33dc309aa1178f8698) (2026-12-23).
- **Related documents:** [FAQ](../../faq/faq_en.md).

## Contents

- [The pages](#the-pages)
- [GMS build only](#gms-build-only)
- [Basic Settings](#basic-settings)
- [Font setting](#font-setting)
- [Lock setting](#lock-setting)
- [Backup and Restore](#backup-and-restore)
- [Schedule setting](#schedule-setting)
- [Application Information](#application-information)

## The pages

The two builds have the same pages except one. The Google Play / GitHub build (GMS) has **seven** pages; the F-Droid build (FOSS) has **six**, because the Google Drive page is not part of the F-Droid build.

| Page | GMS | FOSS | What it holds |
| --- | --- | --- | --- |
| [Basic Settings](basic-settings.en.md) | 1 | 1 | Theme, editor options, list and card display, language, calendar display, and more |
| [Font setting](font-settings.en.md) | 2 | 2 | Typeface, font size, line spacing, TTF fonts and bold titles |
| [Lock setting](lock-settings.en.md) | 3 | 3 | PIN lock and fingerprint lock |
| [Backup and Restore (Google Drive & Calendar)](backup-and-restore-gms.en.md) | 4 | — | **GMS only:** Google account, Google Drive backup and restore of the diary and the attached photos, Google Calendar sync |
| [Backup and Restore (Device Storage)](backup-and-restore-device.en.md) | 5 | 4 | Local database backup and restore, full data backup and restore |
| [Schedule setting](schedule-settings.en.md) | 6 | 5 | Schedules: diary writing reminder, backups, Google Calendar sync (**GMS only**) |
| [Application Information](application-information.en.md) | 7 | 6 | Rate App, Invite friends, FAQs, Privacy Policy, Release Notes, Open Source Licenses |

## GMS build only

These parts exist only in the Google Play / GitHub build (GMS). The F-Droid build (FOSS) has no Google libraries, so they are left out of the app instead of being shown switched off.

* **The whole [Backup and Restore (Google Drive & Calendar)](backup-and-restore-gms.en.md) page.** The F-Droid build has only the Device Storage page. The GMS page holds:
  * **Sign in with Google** — sign in once to use Google Drive backup and Google Calendar sync. Once signed in, the card shows **Linked Google account information**, and **Reset Google linked account** clears the token Easy Diary holds.
  * **Backup diary** / **Recover diary** — the database, without attached photos, to and from Google Drive.
  * **Backup attached photos** / **Recover attached photos** — attached photos and custom symbol pictures, as a separate job.
  * **Sync Google Calendar** — creates diaries from Google Calendar events within three months before and after today (v1.4.362; 30 days each way before). An event already synced is not created again.
* **Two of the five schedule types** in [Schedule setting](schedule-settings.en.md). **Diary backup (Google Drive)** and the Google Calendar event sync are hidden in the New schedule dialog in the F-Droid build. A schedule of either type that arrives from a restored backup is switched off with a notification instead of running into nothing.
* **The Google Play In-App Review switch** in [Basic Settings](basic-settings.en.md) is hidden in the F-Droid build.
* **The Sync Google Calendar card in Quick Settings** — the screen that opens when the device is shaken with **[BETA] Quick Settings** on — is also GMS only.

## Basic Settings

**Settings → Basic Settings** is the first page, the everyday options: theme, Markdown and keyboard behaviour, photo highlights, tasks, tags, location, language, date and time formats, calendar and search options, card display, and the Google Play review switch. Every card is described in **[Basic Settings](basic-settings.en.md)**.

## Font setting

**Settings → Font setting** is the second page: the typeface, text size, line spacing, TTF fonts you add, and bold titles. See **[Font Settings](font-settings.en.md)**.

## Lock setting

**Settings → Lock setting** is the third page: the 4-digit app lock PIN and fingerprint lock. The two cards are described in **[Lock Settings](lock-settings.en.md)**; how the lock behaves while it is on and how it interacts with backups are in that page too.

## Backup and Restore

**Settings → Backup and Restore** has two pages in the GMS build and one in the F-Droid build. Each page is described card by card in its own article; the comparison of every backup path, what each backup carries and how to restore it is in [Backup and Restore (Device Storage)](backup-and-restore-device.en.md) and [Backup and Restore (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Backup-and-Restore).

* **[Backup and Restore (Google Drive & Calendar)](backup-and-restore-gms.en.md)** — GMS build only, the fourth page. Google account sign-in, Google Drive backup and restore of the database and the attached photos, and the Google Calendar sync card.
* **[Backup and Restore (Device Storage)](backup-and-restore-device.en.md)** — the fifth page in the GMS build, the fourth in the F-Droid build. Local database backup and restore, deleting the app's own backup files, the full data backup and restore, and the comparison of all backup paths.

## Schedule setting

**Settings → Schedule setting** is the sixth page in the GMS build and the fifth in the F-Droid build. The **New schedule** button appears on this page only. A schedule is one of five types — diary writing, diary backup (app internal storage, database only), full backup (external folder), diary backup (Google Drive — GMS only) and Google Calendar event sync (GMS only) — and the page shows warning cards when the exact-alarm or notification permission a switched-on schedule needs is missing.

The page and its dialog are described in **[Schedule Settings](schedule-settings.en.md)**; the run details, the permission list and troubleshooting are in [Schedules and Permissions (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Schedules-and-Permissions).

## Application Information

The last page (seventh in the GMS build, sixth in the F-Droid build) has six cards: **Rate App**, **Invite friends**, **FAQs**, **Privacy Policy**, **Release Notes** and **Open Source Licenses**. Each one, and the long-press on **Open Source Licenses** that switches the debug console on or off, is described in **[Application Information](application-information.en.md)**.

---

**[한국어로 보기 →](README.ko.md)**
