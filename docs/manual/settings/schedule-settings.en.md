# Schedule Settings

**English** · [한국어](schedule-settings.ko.md)

**Settings → Schedule setting** is the sixth page of [Settings](README.en.md) in the Google Play / GitHub build (GMS) and the fifth in the F-Droid build (FOSS). It lists your schedules and is the only page with the **New schedule** button. What each schedule type does when it runs is in [Schedules and Permissions (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Schedules-and-Permissions); this page walks through the page and its dialog.

- **Baseline:** `origin/develop` at [`4cd8ed11446ee80740fb3e33dc309aa1178f8698`](https://github.com/hanjoongcho/aaf-easydiary/commit/4cd8ed11446ee80740fb3e33dc309aa1178f8698) (2026-12-23).
- **Related documents:** [Settings](README.en.md), [Backup and Restore (Device Storage)](backup-and-restore-device.en.md), [Schedules and Permissions (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Schedules-and-Permissions).

## Contents

- [At a glance](#at-a-glance)
- [The page](#the-page)
- [Warning cards](#warning-cards)
- [The schedule dialog](#the-schedule-dialog)
- [Saving, editing and deleting](#saving-editing-and-deleting)
- [F-Droid build](#f-droid-build)
- [When a schedule runs](#when-a-schedule-runs)

## At a glance

| Part | What it is |
| --- | --- |
| **New schedule** | A button at the bottom right that appears on this page only; opens the schedule dialog for a new schedule |
| Schedule card | Time, weekdays, description and an on/off switch; tap the card to edit it, tap the switch to turn it on or off |
| Warning card | Appears above the schedules when a permission a switched-on schedule needs is missing |
| Empty text | Shows when no schedule is set yet |

## The page

* **New schedule** — at the bottom right, labelled **New schedule** with a calendar icon. It is shown on this page only.
* **Empty state** — with no schedule at all, the page shows *There is no set schedule information. Click the plus button on the bottom right to add a new schedule.*
* **Schedule card** — the time in large digits, the selected weekdays, your description and the on/off switch. A small tag in the corner names the type: `diary-writing`, `diary-backup-local`, `diary-backup-external`, `diary-backup-gms` or `calendar-schedule-sync`. Tapping the card opens the dialog with that schedule loaded.
* **The switch on a card** — turning it off cancels the registered alarm. Turning it on registers the next alarm at once; when exact alarms are not allowed, the switch stays off and the exact-alarm dialog below explains why and offers the system screen.

## Warning cards

When at least one schedule is switched on, the page checks the two permissions a schedule needs and shows a warning card above the schedules for each one that is missing:

| Card | Shown when | Action |
| --- | --- | --- |
| **Exact alarm permission required** | Android is not allowing exact alarms for Easy Diary, so the schedules that are turned on would not run at the time you set | **Settings** opens the system screen where exact alarms are granted for Easy Diary |
| **Notification permission required** | Android is not allowing notifications for Easy Diary, so a schedule that runs could not tell you about it | **Settings** opens Easy Diary's notification settings |

Both states are read again every time you come back to this page. Once exact alarms are allowed again, the schedules that are switched on are registered again by themselves, without a restart, and the warning cards disappear. The same dialog appears when you try to switch a schedule on without exact alarms, or open the dialog to add one: **Android is not allowing exact alarms for Easy Diary, so this schedule cannot run at the time you set. Allow exact alarms for Easy Diary in the system settings, then turn the schedule on.** (title **Schedule setting**, buttons **Settings** and **Cancel**).

## The schedule dialog

Opened by **New schedule** or by tapping a schedule card. The dialog is scrolled and has these sections; what applies to each **Schedule type** appears below the description.

### Day and time

* The time is shown in large digits; tap it to open the time picker.
* Seven weekday circles — tap a day to select or clear it. The circles follow the device's first day of the week (Sunday first when the locale starts the week on Sunday, otherwise Monday first). The line under the time lists the selected days, e.g. `Mon, Wed, Fri`.

### Schedule type

Five choices; the last two exist only in the GMS build.

| Choice | Summary shown in the dialog |
| --- | --- |
| **Diary writing** | *Register the diary writing schedule. When the schedule is registered, a notification message is provided according to the set day and time.* |
| **Diary backup (App internal storage, database only — no photos)** | *Backs up the database file, without attached photos, to the internal storage of the app according to the scheduled day and time, and provides the operation result as a notification message. Only Easy Diary can read it, and a folder sync tool cannot reach it.* |
| **Full backup (External folder)** | *Backs up the database, the attached photos and the whole working directory as a single zip file to the folder you choose, according to the scheduled day and time. The archive is the same as [BETA] Backup full data, so [BETA] Recover full data restores it, and a folder sync tool can collect it.* |
| **Diary backup (Google Drive)** — GMS only | *Backs up database files and attached photos to Google Drive according to the scheduled day and time, and provides the operation result as a notification message.* |
| **Google Calendar event sync** — GMS only | Turns Google Calendar events in a range around today into diaries. Since v1.4.362 the range is 3 months before and 3 months after today, and an event already synced is not created again. (The dialog row in the current build still prints the older wording `[BETA] Create a diary of Google Calendar events from -30 days to +30 days.` in English in every language.) |

### Schedule description

A single-line text field for your own label, used on the schedule card and in the notification (hint **Alarm description**). The schedule dialog asks for at least one day, a description and, for the external folder type, a backup folder; pressing **OK** without one shows **Please select days.**, **Please input schedule description.** (these two toasts are in English in every app language) or **Please select the folder the backup is written to.** respectively.

### Backup folder

Shown for **Full backup (External folder)** only. The row shows the chosen folder, or **No folder selected. Tap to choose one.** Tapping it opens the system folder picker, and Easy Diary keeps the permission to write into that folder so later runs need no asking. A folder whose permission Android will not keep (for example a folder that cannot be reached by background work) is refused with **This folder cannot be used for a scheduled backup. Choose another folder.**

### Backup password (optional)

Shown for **Diary backup (App internal storage)**, **Diary backup (Google Drive)** and **Full backup (External folder)**. The password encrypts the archive the schedule writes; leave it empty to write an unencrypted zip file. A password cannot be recovered if you forget it.

The password is never stored as plain text: it is sealed with a key in the Android Keystore of this phone and only opens there. A schedule restored to another phone, or after the phone's Keystore was reset, cannot open its password — it skips the run, switches itself off and asks for the password again by notification, rather than writing an unencrypted archive. Lock settings and every other backup exclusion are listed in [Backup and Restore (Device Storage)](backup-and-restore-device.en.md) and [Lock Settings](lock-settings.en.md).

### File handling

Shown for **Full backup (External folder)** only. Two choices:

* **Overwrite a fixed file name (`easy_diary.zip`)** — the starting value; one archive in the folder, replaced on every run.
* **Create a new file on every run (`easy_diary_yyyyMMdd_HHmmss.zip`)** — a dated archive on every run, so the folder keeps a history.

### Backups to keep

Shown for **Full backup (External folder)** with **Create a new file on every run** only. Choose **Keep every backup** (the starting value), or **Keep the latest 3 backups**, **Keep the latest 5 backups**, **Keep the latest 10 backups**. Once the new archive is in the folder, the older archives are deleted so only the chosen number remains; only files named like `easy_diary_yyyyMMdd_HHmmss.zip` are counted and deleted, and nothing else in the folder is touched.

## Saving, editing and deleting

* **New schedule** starts switched off. Press **OK** to save it, with the switch in the dialog or on the card turning it on; a schedule that is off keeps its settings and registers no alarm.
* **Editing** — tapping a card opens the same dialog with its values. **OK** re-registers the alarm when the schedule is on, or cancels it when it is off.
* **Deleting** — the dialog of an existing schedule has a delete icon in its top-right corner. It asks **Are you sure you want to delete the selected schedule?** and then removes the schedule, cancels its alarm and releases the folder permission it held.

## F-Droid build

The two Google types — **Diary backup (Google Drive)** and **Google Calendar event sync** — are hidden in the F-Droid build (FOSS). A schedule of one of those types that arrives from a restored backup is switched off with a notification instead of running with nothing to do, and opening it in the dialog shows it as **Diary writing**, so OK never saves a type the build cannot run. See [Schedules and Permissions (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Schedules-and-Permissions).

## When a schedule runs

The result is posted as a notification, schedules survive a reboot and a restore, and a schedule that cannot work stops and says why. The run details and the permission list are in [Schedules and Permissions (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Schedules-and-Permissions); the backup archives are compared in [Backup and Restore (Device Storage)](backup-and-restore-device.en.md).

---

**[한국어로 보기 →](schedule-settings.ko.md)**
