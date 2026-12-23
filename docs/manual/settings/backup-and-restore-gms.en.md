# Backup and Restore (Google Drive & Calendar)

**English** · [한국어](backup-and-restore-gms.ko.md)

**Settings → Backup and Restore (Google Drive & Calendar)** is the fourth page of [Settings](README.en.md), and it exists only in the Google Play / GitHub build (GMS). The F-Droid build (FOSS) has no Google libraries, so it has only the [Backup and Restore (Device Storage)](backup-and-restore-device.en.md) page. This page walks through the cards on the Google Drive page; the comparison of every backup path and what each backup carries are in [Backup and Restore (Device Storage)](backup-and-restore-device.en.md) and [Backup and Restore (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Backup-and-Restore).

- **Baseline:** `origin/develop` at [`4cd8ed11446ee80740fb3e33dc309aa1178f8698`](https://github.com/hanjoongcho/aaf-easydiary/commit/4cd8ed11446ee80740fb3e33dc309aa1178f8698) (2026-12-23).
- **Related documents:** [Settings](README.en.md), [Backup and Restore (Device Storage)](backup-and-restore-device.en.md), [Schedule setting](schedule-settings.en.md).

## Contents

- [At a glance](#at-a-glance)
- [Google account](#google-account)
- [Google Drive backup and restore](#google-drive-backup-and-restore)
- [Sync Google Calendar](#sync-google-calendar)
- [GMS build only](#gms-build-only)

## At a glance

| Card | Kind | What it does |
| --- | --- | --- |
| **Sign in with Google** → **Linked Google account information** | Account card with a picture | Signs in to a Google account once for Drive backup and Calendar sync; once signed in, shows the account |
| **Reset Google linked account** | Card | Clears the Google token Easy Diary holds |
| **Backup diary** | Card | Uploads the database ZIP (without attached photos) to Google Drive |
| **Recover diary** | Card | Downloads a database ZIP from Google Drive and restores it |
| **Backup attached photos** | Card | Runs the photo backup job (attached photos and custom symbol pictures) |
| **Recover attached photos** | Card | Runs the photo recovery job |
| **Sync Google Calendar** | Card | Creates diaries from Google Calendar events in a date range of your choosing |

## Google account

### Sign in with Google / Linked Google account information

*Sign in to your Google account to back up and restore your diary using Google Drive or automatically create a diary using Google Calendar events.*

Signed out, the card is titled **Sign in with Google**. Tapping it opens Google's account picker and asks for permission to use the account's Google Drive files; once that is granted the sign-in is kept by the app, and the card becomes **Linked Google account information** — showing the account's display name, email address and profile picture.

Tapping the card while signed in changes nothing; the app shows **You are signed in to Google Account** (in English in every app language) and waits for the account to be reset instead.

### Reset Google linked account

*Remove token information issued by Easy Diary using your linked Google account.*

Signs out of the linked Google account and clears the token Easy Diary holds. The card goes back to **Sign in with Google**, and Google Drive backup and Google Calendar sync ask for an account again the next time they are used.

## Google Drive backup and restore

### Backup diary

*Back up all content except attachments to Google Drive.*

Before anything starts, the app asks for the notification permission if it is off, because the progress and result arrive as notifications (Android 13 and later; see [Schedules and Permissions (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Schedules-and-Permissions)). Then the **Backup password (optional)** dialog opens:

* Leave both fields empty and press **Continue** to write an ordinary, unencrypted ZIP.
* Type the same password twice to write an AES-256 encrypted ZIP. The password cannot be recovered if you forget it.
* If the two fields differ, the dialog shows **The passwords do not match.** and stays open, writing nothing. **Cancel** writes nothing either.

The app exports the database (all entries, tags, custom symbols, schedules, D-Days and settings — no photos or symbol pictures) as `easy_diary.db_<yyyyMMdd_HHmmss>.zip` and uploads it to Easy Diary's folder in your Google Drive. On success the app shows **Diary backup job is complete.** and records the backup time; a failure shows the error message instead. The scheduled **Diary backup (Google Drive)** writes the same database archive with the optional password set on the schedule; a password the schedule cannot open makes it skip the run, switch itself off and notify instead of writing an unencrypted archive — see [Schedule Settings](schedule-settings.en.md).

### Recover diary

*Recover all content except attachments using data backed up to Google Drive.*

Asks for the notification permission when it is off, then lists the database backups found on your Google Drive in a dialog titled **Diary Recovery (Total: N)**. Pick one:

* A plain archive is downloaded and imported as it is.
* An encrypted archive opens the **Backup password** dialog first. The password is checked against the archive before anything is imported — **Wrong password. Please try again.** lets you correct it, and **Recover** with the right password goes on.
* A file that is not a valid backup archive is reported with **This file is not a valid backup file.**

The restore **replaces the current data** (it is not a merge): schedules are registered again, the restored app language is applied, and the app refreshes afterwards. The temporary copy downloaded from Drive is deleted once the import is done.

### Backup attached photos

*Backup your attached photos to Google Drive. This feature may not work on some devices due to beta status.*

Asks for the notification permission when it is off and checks the Drive photo folder, then asks **Do you want to start an attached photo backup task?** Confirming starts a foreground service with its own progress notification and closes the Settings screen. The job copies the `Photos/` folder (attached photos and sketches) and the `CustomSymbols/` folder (the pictures of your custom symbols, since v1.4.359) to Google Drive. This feature is marked beta.

### Recover attached photos

*Recover attached photos backed up to Google Drive. This feature may not work on some devices due to beta status.*

Asks for the notification permission when it is off and checks the Drive folder, then asks **Do you want to start an attached photo recovery task?** Confirming starts the photo recovery foreground service and closes the Settings screen. It brings back both `Photos/` and the custom symbol pictures. This feature is marked beta.

The symbol rows themselves come with the database, so a full restore from Google Drive is two jobs: **Recover diary** for the rows and **Recover attached photos** for the pictures.

## Sync Google Calendar

*A diary is automatically created using schedules within 3 months before and after today in Google Calendar. Previously synchronized schedules will not be created again.*

Tapping the card asks for read-only access to Google Calendar, then opens the **Sync Google Calendar** dialog:

* **From Date** and **To Date** — the range to read. It starts at three months before today (00:00) and three months after today (23:59:59) — in v1.4.362; before that it was 30 days each way. Tap a date to change it with a date picker.
* Below the dates is the list of your Google calendars. Choose one and the sync starts: every event in the range (single events expanded) is turned into a diary, and an event that was already synced is not created again.

A progress bar shows while the sync runs; when it ends, a dialog reports the date range and how many events were registered (the completion message is written in Korean in every app language). If the sync cannot start — for example because the account or permission is missing — the app shows the error in a snackbar instead.

A sync can also run on a schedule — choose the Google Calendar type in [Schedule Settings](schedule-settings.en.md), or use the **Sync Google Calendar** card of the Quick Settings screen ([Basic Settings](basic-settings.en.md), **[BETA] Quick Settings**).

## GMS build only

The whole page is left out of the F-Droid build. A schedule that uses Google Drive or Google Calendar is also hidden there; a schedule of either type that arrives from a restored backup is switched off with a notification instead of running with nothing to do — see [Schedule Settings](schedule-settings.en.md).

---

**[한국어로 보기 →](backup-and-restore-gms.ko.md)**
