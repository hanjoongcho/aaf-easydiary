# Lock Settings

**English** · [한국어](lock-settings.ko.md)

**Settings → Lock setting** is the third page of [Settings](README.en.md). It holds the app lock — a 4-digit PIN and fingerprint — as two switches on one page. How the lock behaves while it is on, what it protects and what it does not are covered in [Security and Lock (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Security-and-Lock); this page is the map of the two cards and of how the lock interacts with backups.

- **Baseline:** `origin/develop` at [`4cd8ed11446ee80740fb3e33dc309aa1178f8698`](https://github.com/hanjoongcho/aaf-easydiary/commit/4cd8ed11446ee80740fb3e33dc309aa1178f8698) (2026-12-23).
- **Related documents:** [Settings](README.en.md), [Security and Lock (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Security-and-Lock).

## Contents

- [At a glance](#at-a-glance)
- [PIN lock setting](#pin-lock-setting)
- [Fingerprint lock](#fingerprint-lock)
- [Lock settings and backups](#lock-settings-and-backups)
- [Where the lock is set and where it is not](#where-the-lock-is-set-and-where-it-is-not)

## At a glance

| Card | Kind | Starts at |
| --- | --- | --- |
| **PIN lock setting** | Switch | Off |
| **Fingerprint lock** | Switch | Off |

## PIN lock setting

*Set the PIN to lock the application.*

Off at first. Turning the switch on opens the PIN keypad with the guide **Please enter a number to use as a PIN.** Enter a 4-digit PIN, and the app shows the number back in a confirmation dialog — **Do you want to set the PIN lock number to 「1234」?** Tapping OK saves the PIN and turns the lock on; from then on the app asks for that PIN when it comes to the front.

Turning the switch off is refused while fingerprint lock is on: the app shows **To disable PIN lock, you need to turn off fingerprint lock.** With fingerprint lock off, the switch turns off and the app shows **PIN lock disabled.** The home-screen widget is redrawn at the same moment, because its diary rows are hidden while the app lock is on (issue #440).

The PIN is stored in the app's own private preferences and is not sent anywhere. It is not carried by any backup, and there is no reset for a forgotten PIN — with a backup, the way back is to reinstall (or clear app data) and restore. [Security and Lock (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Security-and-Lock) explains the unlock behaviour and why a wrong PIN closes the app.

## Fingerprint lock

*If the device supports fingerprint recognition and has a registered fingerprint, lock the application with the registered fingerprint.*

Off at first. Fingerprint lock needs the PIN lock first: with PIN lock off, turning this switch on only shows **To use fingerprint lock, you need to set PIN first.** With the PIN lock on, the switch opens the fingerprint screen, the device asks for a fingerprint, and the confirmation **Fingerprint lock setting is completed.** turns the lock on.

Turning the switch off shows **Fingerprint lock is off.** and removes the fingerprint unlock; the PIN lock stays as it was.

The fingerprint lock is tied to the fingerprints enrolled on this device. If the device's fingerprint enrolment changes (a fingerprint is added or all are removed), the saved key can no longer be used: the unlock screen offers **Changing to PIN lock mode**, and after unlocking with the PIN the fingerprint lock has to be set again.

## Lock settings and backups

* **The app's own backup leaves out the lock.** Seven values — PIN enabled, PIN, pause timestamp, fingerprint enabled, the encrypted fingerprint key and its IV, and the fingerprint failure count — are excluded on purpose, so a restored phone starts without an app lock.
* **Android's own backup excludes them too, since v1.4.358.** The lock settings live in their own file, `aaf_lock_prefs.xml`, which is excluded from both cloud backup and device-to-device transfer (`data_extraction_rules.xml`). Before that version the PIN sat in the general preferences file and was carried along by Android 12+ backups.
* **A restored phone starts without an app lock.** With an OS backup made before v1.4.358 a PIN can come back, while the fingerprint lock is off because its key belongs to the old device's Keystore. Set the lock again on the new phone.
* **The fingerprint lock is tied to this phone.** A phone whose Keystore was reset, or a backup restored on another phone, starts without fingerprint lock until the fingerprint is registered again.
* **The app lock is not encryption of the data.** It is a screen lock for the app; the database is protected by Android's file-based encryption and the optional per-entry encryption — see [Security and Lock (Wiki)](https://github.com/hanjoongcho/aaf-easydiary/wiki/Security-and-Lock).

## Where the lock is set and where it is not

* **Diary encryption** — a 6-digit PIN that protects one entry's title and body — is not on this page. Open the entry, then ⋮ → **Encrypt Diary**.
* **Backup passwords** are asked on the backup cards themselves, or set per schedule — see [Backup and Restore (Device Storage)](backup-and-restore-device.en.md) and [Schedule Settings](schedule-settings.en.md).
* **The app lock never travels in a backup.** A restored phone starts without an app lock; set the PIN and fingerprint again on the new phone.

---

**[한국어로 보기 →](lock-settings.ko.md)**
