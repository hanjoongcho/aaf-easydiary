# Backup and Restore (Device Storage)

**English** · [한국어](backup-and-restore-device.ko.md)

**Settings → Backup and Restore (Device Storage)** is the fifth page of [Settings](README.en.md) in the Google Play / GitHub build (GMS) and the fourth in the F-Droid build (FOSS). It holds the cards that back the diary up on the phone itself: the database ZIP, the full data ZIP, restoring them, and deleting the copies the app keeps. This page walks through the cards and compares every backup path; what each archive contains and how a restore behaves are covered in [Backup and Restore (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Backup-and-Restore).

- **Baseline:** `origin/develop` at [`4cd8ed11446ee80740fb3e33dc309aa1178f8698`](https://github.com/hanjoongcho/aaf-easydiary/commit/4cd8ed11446ee80740fb3e33dc309aa1178f8698) (2026-12-23).
- **Related documents:** [Settings](README.en.md), [Backup and Restore (Google Drive & Calendar)](backup-and-restore-gms.en.md), [Schedule setting](schedule-settings.en.md), [FAQ](../../faq/faq_en.md).

## Contents

- [At a glance](#at-a-glance)
- [Before a backup or a restore starts](#before-a-backup-or-a-restore-starts)
- [Backup diary](#backup-diary)
- [Recover diary](#recover-diary)
- [Delete backup file](#delete-backup-file)
- [\[BETA\] Backup full data](#beta-backup-full-data)
- [\[BETA\] Recover full data](#beta-recover-full-data)
- [Backup paths compared](#backup-paths-compared)
- [What no backup carries](#what-no-backup-carries)
- [Android's own backup](#androids-own-backup)

## At a glance

| Card | Kind | What it does |
| --- | --- | --- |
| **Backup diary** | Password dialog → destination popup | Database ZIP (without attached photos) to internal or external storage |
| **Recover diary** | Source popup | Restores the database from a ZIP in internal or external storage |
| **Delete backup file** | Checkbox list | Deletes the database ZIPs kept in the app's internal storage |
| **\[BETA] Backup full data** | Password dialog → system file picker | Packs the whole working directory into one ZIP |
| **\[BETA] Recover full data** | System file picker | Unpacks a full backup ZIP; entries come back with **Recover diary** |

## Before a backup or a restore starts

Every card here except **Delete backup file** checks the notification permission first. With notifications off (Android 13 and later) the app asks for the permission, because a backup or recovery reports its progress and result by notification. When Android will no longer show its request, the app explains why — **Android is not allowing notifications for Easy Diary, so a backup or recovery cannot show its progress. Allow notifications for Easy Diary in the system settings, then try again.** — and offers a button to Easy Diary's notification settings. The permission itself is described in [Schedules and Permissions (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Schedules-and-Permissions).

## Backup diary

*Back up database files except the attached photo to the device storage. Since files backed up in the internal storage are deleted when the application is deleted, use the external public storage or Google Drive backup function to permanently store the created data.*

1. The **Backup password (optional)** dialog opens. Leave both fields empty and press **Continue** for an ordinary ZIP; type the same password twice for an AES-256 encrypted ZIP. Different values show **The passwords do not match.** and keep the dialog open, and **Cancel** writes nothing.
2. Choose where the file goes:
   * **Backup to internal storage** — *The backup file is saved in the Easy Diary internal storage. The backed up files cannot be accessed using applications other than Easy Diary.* The ZIP is written to `AAFactory/EasyDiary/Backup/Database/` inside the app's private storage as `easy_diary.db_<yyyyMMdd_HHmmss>.zip`, and the app shows **Operation completed.**
   * **Backup to external storage** — *The backup file is stored in an external public storage. The backed up files can be accessed using File Explorer.* The system file picker opens so you can choose the location; once the file is written the app shows **Operation completed.**

Closing the destination popup without choosing writes nothing, and the password typed for that attempt is dropped.

## Recover diary

*Recovers database files from device storage except attachments.*

1. Choose the source:
   * **Restore from internal storage** — *Diary contents are restored using the database backup file stored in the Easy Diary internal storage.* The app lists the backup ZIPs in its internal storage, newest first, in a dialog titled **Diary Recovery (Total: N)**.
   * **Restore from external storage** — *Diary contents are restored using the database backup file stored in the external public storage.* The system file picker opens for the file you saved earlier.
2. The chosen archive is checked before anything is imported:
   * An unencrypted archive is imported straight away.
   * An encrypted archive opens the **Backup password** dialog. The password is checked against the archive while the dialog stays open — an empty field shows **Enter the password of this backup file.**, a wrong password shows **Wrong password. Please try again.**, and **Recover** with the right one goes on.
   * A file that cannot be read as a backup is reported with **This file is not a valid backup file.**
3. The import **replaces the current data** (it is not a merge), re-registers the restored schedules, applies the restored app language and refreshes the app. The comparison below lists what a restore replaces.

## Delete backup file

*Delete the backup file stored in the storage.*

Lists the database backup ZIPs kept in Easy Diary's internal storage — newest first — as tick boxes in a dialog titled **Delete backup file (Total: N)**. Tick the files to remove, press **Delete**, and confirm **Are you sure you want to delete?**; the ticked files are then deleted.

Only the copies in the app's own internal storage are listed here. Backups you saved with **Backup to external storage**, or a full data backup saved with the file picker, are not touched by this card.

## \[BETA] Backup full data

*Compress and back up all data related to the diary, such as the database, attached photos, postcards, fonts, etc., into a single file. This is a beta feature, so it may not work properly on some devices.*

1. The optional password dialog opens (the same as for **Backup diary**), then the system file picker with a name made from the date and time (`yyyyMMddHHmmss.zip`).
2. The app first writes a fresh database snapshot, then compresses the whole working directory into that one ZIP in the background, with a **Full data backup** progress notification.
3. When the archive has been written, a notification reports **Export complete** with the file size (**The exported file size is …**), and the full data backup time is recorded for the dashboard.

The archive holds the database snapshot, `Photos/`, `CustomSymbols/`, `Postcards/`, `Fonts/` and `Markdown/`.

## \[BETA] Recover full data

*Decompress and restore all data related to the diary, such as the database, attached photos, postcards, fonts, etc. This is a beta feature, so it may not work properly on some devices.*

1. The system file picker opens for a `.zip` file.
2. The app checks the archive first. A file that is not a full backup (a damaged archive, an unrelated ZIP, or the database-only ZIP of **Backup diary**) is refused at once with **This file is not a valid backup file.** An encrypted archive opens the **Backup password** dialog at this point.
3. A valid archive is unpacked into the working directory by a foreground job with the **Full data recovery** notification, and the result is posted as **Import complete** — **You can now select a restore point using the Restore Diary feature.**
4. Now run **Recover diary** and pick the database snapshot that came inside the archive. Unpacking alone does not change the entries you see — the restore in step 4 is what writes them into the app.

## Backup paths compared

Every backup path writes an archive; they differ in where it goes, what it carries and whether a schedule can run it. The Google Drive paths exist only in the GMS build.

| Path | Menu | What it carries | Where it goes | Password | Schedule |
| --- | --- | --- | --- | --- | --- |
| Database backup and restore | **Backup diary** / **Recover diary** | Entries, tags, custom symbol list, schedules, D-Days and settings as a JSON file in a ZIP; no photos, symbol pictures, fonts or postcards | Internal storage (`AAFactory/EasyDiary/Backup/Database/`), or a location you pick | Optional AES-256 ZIP | Diary backup (App internal storage) |
| Google Drive backup and restore — GMS only | **Backup diary** / **Recover diary**, **Backup attached photos** / **Recover attached photos** | Database ZIP, and separately `Photos/` and `CustomSymbols/` | Your Google Drive | Optional AES-256 ZIP on the database archive | Diary backup (Google Drive) |
| Full data backup and restore | **\[BETA] Backup full data** / **\[BETA] Recover full data** | The whole working directory: database snapshot, `Photos/`, `CustomSymbols/`, `Postcards/`, `Fonts/`, `Markdown/` | A file you pick | Optional AES-256 ZIP | Full backup (External folder) |
| Diary backup (App internal storage, database only) | Schedule type | The database ZIP, without attached photos | The app's internal storage | Optional AES-256 ZIP | — |
| Full backup (External folder) | Schedule type | The same archive as **\[BETA] Backup full data** | A folder you pick | Optional AES-256 ZIP | — |

* **Encryption** — a backup written with a password is an AES-256 encrypted ZIP (zip4j); with the field left empty it is an ordinary ZIP anyone can open. The file names and folder structure stay visible in an encrypted ZIP; only the data is encrypted. A backup password cannot be recovered.
* **A schedule has to run without anyone to type the password**, so the app stores the schedule's password sealed with a key that lives in the Android Keystore of that phone (`ks1:<iv>:<ciphertext>`). The plain password is never written to the database.
* **When the sealed password cannot be opened** — after moving to a new phone, or after the phone's Keystore was reset — the schedule does not fall back to writing an unencrypted archive. It skips the run, switches itself off, and posts a notification asking for the password again. A schedule restored from another phone's backup is switched off with a notification for the same reason.
* **A restore replaces the current data** (it is not a merge): the sections in the file — action log, schedules, D-Days, entries, tags, tag links, settings — are cleared and written back from the backup. Schedules are registered again, the restored app language is applied, and entries written after the backup are gone once you restore.

## What no backup carries

* **Lock settings.** The app's own backup leaves out the PIN lock and the fingerprint lock; Android's own backup excludes them too (see [Lock Settings](lock-settings.en.md)). A restored phone starts without an app lock.
* **Your backup password and your diary-encryption PIN.** Neither can be recovered. If you forget them, an encrypted archive stays closed and an encrypted entry stays unreadable.
* **Files a database backup leaves out.** A database backup holds the entries, their photo URIs and the custom symbol list, but none of the files in the working directory: no photos, no symbol pictures, no fonts and no postcards. Use **Backup attached photos** (Google Drive) or a full data backup for those.

## Android's own backup

Separately from everything above, Android may back up app data to your Google account. The app allows this, with rules:

* On Android 12 and later, the app's database, shared preferences and its `files/` directory are included in **cloud backup** and in **device-to-device transfer**; the cache and no-backup folders are excluded. `AAFactory/`, the working directory that holds the photos and the symbol pictures, sits at the root of the app's data directory, which these rules do not include. Google's cloud backup has a 25 MB per-app quota, which a large diary can exceed.
* On Android 11 and earlier, the app opts out of Android Auto Backup, so nothing is backed up this way.
* Since v1.4.358 the PIN and fingerprint lock settings live in their own file, `aaf_lock_prefs.xml`, and that file is excluded from both cloud backup and device transfer — the same rule the app's own backup follows.

An OS backup made by an older version than v1.4.358 can still restore an app PIN, because the PIN sat in the general preferences file at that time. The fingerprint lock is switched off in that case, since its key belongs to the old device's Keystore.

---

**[한국어로 보기 →](backup-and-restore-device.ko.md)**
