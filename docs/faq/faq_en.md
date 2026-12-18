# FAQ

**English** · [한국어](https://github.com/hanjoongcho/aaf-easydiary/blob/master/docs/faq/faq_ko.md)

Short answers to the questions that come up most. Each answer links to the page that explains it in full.

## Getting started

**Do I need an account or a sign-up?**
No. Download it and write. There is no registration, no profile, and no server that holds your diary. A Google sign-in is optional and only needed for Google Drive backup or the calendar schedule in the Google Play build.

**Is it free?**
Yes. Every feature is free, there are no ads, and there are no in-app purchases.

**Where do I download it?**
From [Google Play](https://play.google.com/store/apps/details?id=me.blog.korn123.easydiary) or [F-Droid](https://f-droid.org/en/packages/me.blog.korn123.easydiary), or install the APK attached to each [GitHub release](https://github.com/hanjoongcho/aaf-easydiary/releases). The GitHub APK is the same build as Google Play.

**Why does the app come with sample entries?**
So you can see what entries look like with a symbol, photos, a location and a postcard. Open one and use **⋮ → Delete** to remove it; you can also edit it instead.

**Which Android versions are supported?**
Android 8.0 (API 26) and later.

**Which languages does it speak?**
Twelve: German, English, Spanish, French, Hindi, Italian, Japanese, Korean, Russian, Santali, and Chinese in both Simplified and Traditional. You can change the language for Easy Diary alone in Settings → Basic Settings.

## Google Play build vs F-Droid build

**Which one should I install?**
If you use Google Drive or Google Calendar with the app, install the Google Play build (or the APK from GitHub Releases). If you avoid Google services, install the F-Droid build — you lose Google Drive backup, calendar sync and most of the symbol set, and keep the diary, backup-to-file, schedules, tags and charts.

**Can I switch from one to the other in place?**
No. The two builds are signed with different keys, so Android will not update one over the other. Back up, uninstall, install the other build, restore.

**Why is the F-Droid version behind?**
New features arrive on the Google Play build first. The F-Droid build has to have the Google parts removed and then pass F-Droid's build, which can take a release or two.

**How do I get automatic updates without Google Play?**
[Obtainium](https://github.com/ImranR98/Obtainium) can follow the GitHub Releases page: add `hanjoongcho/aaf-easydiary` to it and it will offer each new APK.

## Writing

**Is there a length limit for an entry?**
No. Write as much as you like; the editor shows a character count while you type.

**Does it support Markdown?**
Yes, once you turn on **Settings → Basic Settings → Markdown Syntax**. The reading view then renders headings, lists, tables, quotes, code and strikethrough, and URLs and phone numbers in the body are tappable.

**Can I write with my voice?**
Yes — tap the microphone in the editor and the system speech recognizer turns your speech into text. If your keyboard has a voice input key, that works too.

**Can I attach photos?**
Yes. In the editor, the photo button opens the gallery; the camera button takes a photo; the sketchpad button lets you draw one. On Android 13 and later you can pick up to 10 photos at once.

**Can I attach audio or video?**
No. Photos, camera shots and sketches only.

**Can I use it in landscape?**
Yes. The editor has a landscape layout, and the main list, gallery and postcard screens show more columns in landscape. The reading screen keeps its scrolling layout.

## Lock and encryption

**I set a PIN lock and forgot it. Can I reset it?**
There is no reset. The PIN is stored on the device only. If you have a backup, uninstall or clear the app's data, then restore the backup; the restored app starts without a lock. Without a backup, the entries cannot be recovered through the app.

**Why is the app lock PIN 4 digits but the diary encryption PIN 6?**
They do different jobs. The 4-digit PIN locks the app screen; the 6-digit PIN encrypts one entry's title and body. See [Security and Lock](https://github.com/hanjoongcho/aaf-easydiary/wiki/Security-and-Lock) for the reasoning.

**Is there a limit on wrong PIN attempts?**
No. A wrong app PIN closes the app.

**What exactly does the 6-digit encryption protect?**
The title and body of that entry, so a leaked backup does not hold them as plain text. Attached photos are not encrypted (they cannot be opened from the app while the entry is encrypted). See [Security and Lock](https://github.com/hanjoongcho/aaf-easydiary/wiki/Security-and-Lock).

**I encrypted an entry and forgot its PIN. Can you help?**
No. The PIN is not stored anywhere in recoverable form, by design.

**Does an encrypted entry stay encrypted in a backup?**
Yes. The backup holds the ciphertext as it is, and the same 6-digit PIN opens it on the new phone. An entry written before v1.4.360 also brings the SHA-256 of its PIN along, which is what that older version compares against; from v1.4.360 no hash is stored at all and the PIN is proven by decrypting the entry.

## Backup and restore

**Where is my diary stored?**
In a database in the app's private storage (`easy_diary.db`), with attached photos in the app's own `AAFactory/EasyDiary/Photos/` folder. Nothing is in shared storage unless you export it there.

**What happens if I uninstall the app?**
The app's private storage is deleted, and with it the diary and the backups kept inside the app. Export a backup to another location first.

**Does it sync between my phone and tablet?**
Not automatically. Use a backup (Google Drive, or a file in a folder your other devices can reach) and restore it on the other device. Restoring replaces the data on that device.

**Which backup should I use to move to a new phone?**
A **full data backup** (it carries photos, fonts and postcards too), then **\[BETA] Recover full data** and finally **Recover diary** on the new phone. See [Backup and Restore](https://github.com/hanjoongcho/aaf-easydiary/wiki/Backup-and-Restore).

**Does the backup include my photos?**
A full data backup does. A database backup does not — it holds the entries, not the image files.

**Does the backup include my lock settings?**
No. Neither the app's backup nor (since v1.4.358) Android's own backup carries the PIN or fingerprint lock. A restored phone has no app lock.

**I forgot my backup password. Can I open the file?**
No. Use an unencrypted backup you made earlier, or accept the loss. Passwords are never stored in a recoverable form.

**How many backups does a backup schedule keep?**
A full backup into an external folder that creates a new file on every run can be told to keep **every** archive or only the latest **3, 5 or 10** (**Backups to keep** on the schedule dialog, since v1.4.359). The older archives are deleted only after the new one has been written, and only files the app named `easy_diary_yyyyMMdd_HHmmss.zip` are counted. The database backups a schedule keeps in the app's own storage are not pruned — **Delete backup file** clears those.

**Why does Android's own backup not restore my diary properly?**
Android's cloud backup has a 25 MB per-app quota and does not include your photo folder. For a diary of any size, use the app's own backup.

**Can I open a backup file on my computer?**
A backup is a ZIP. With no password, any unzip tool can open it; the database inside is a JSON file you can read. With a password, it is an AES-256 ZIP that needs the password (and a tool that supports AES ZIP, such as 7-Zip).

## Schedules

**Why does the app ask for notification permission?**
Because a schedule that cannot notify you is a schedule that fails silently, and a backup or recovery reports its progress and result the same way. Since v1.4.361 the app asks once on the first launch where notifications are still off, whatever schedules are set, and does not bring the request up again. If the permission is still off, starting a backup or recovery asks then, the overdue-task setting (Settings → Task) asks when you turn it on, and the screens whose feature needs a notification explain the state and offer the app's notification settings.

**Why does it ask for permission to set exact alarms?**
So a schedule runs at the minute you chose. Android 14 and later require the user to grant this, and the app warns you on the schedule page when it is missing.

**My schedule did not run. What do I check?**
The switch is on, notifications are allowed, exact alarms are allowed, and the phone is not aggressively killing the app. See [Schedules and Permissions](https://github.com/hanjoongcho/aaf-easydiary/wiki/Schedules-and-Permissions).

**Does a schedule survive a reboot or a restore?**
Yes, both. The app registers enabled schedules again when the phone boots, and after a backup is restored.

## Privacy and permissions

**Why does the app not ask for storage permission?**
Because it does not need one. It reads and writes its own private folder, and for anything else it uses the system file picker, the folder picker or the photo picker, which hand back access to just the file or folder you chose. On Android 12 and older a legacy request used to be declared and is gone since v1.4.358, so the app asks for nothing there either.

**Does the app collect my data?**
No. There is no analytics and no account. What leaves the phone is what you send: a Google Drive backup, a postcard you share, or a link you open in the manual.

**Does it need internet?**
Only for Google Drive backup, the calendar schedule, and opening the in-app manual or privacy policy. Everything else works offline.

**Where is the privacy policy?**
[PRIVACY.md](https://github.com/hanjoongcho/aaf-easydiary/blob/master/PRIVACY.md) · [한국어](https://github.com/hanjoongcho/aaf-easydiary/blob/master/PRIVACY_ko.md)

## Features and odds and ends

**Can I export an entry as a PDF?**
Yes — reading view → **⋮ → Save as PDF**. An encrypted entry asks for its PIN first; the PDF itself is not encrypted.

**What is a diary postcard?**
Reading view → **⋮ → Postcard Creation** turns an entry into a picture you can save or share, with the font and background you choose.

**Can I add my own font?**
Yes. **Settings → Font setting → Add TTF font** registers a TTF file you pick; it then appears in the font list alongside the built-in fonts, and the app applies the chosen font across screens.

**Can I customise the colours?**
Yes. There are many built-in colour themes and a colour picker for text and background.

**Can I add my own symbol?**
Yes, since v1.4.359. Open the symbol picker in the editor, choose a tab, tap the `+` tile at its end, pick a picture and give it a name if you like; the pencil mark on a stored symbol (or a long press on it) lets you rename it, move it to another tab or delete it. Before v1.4.359 this needed a hidden debug mode. See [Diary Symbols and Tags](https://github.com/hanjoongcho/aaf-easydiary/wiki/Diary-Tags-and-Symbols).

**Is there a home-screen widget?**
Yes, a diary widget you add like any other.

**Can I search?**
Yes — keyword search with highlighted matches, combined with a symbol filter (one symbol at a time) and a tag filter where you can pick several tags at once: an entry stays in the list if it carries any one of the chosen tags (OR). The tag row keeps **All** at its front and ends with a search chip that opens **All tags**, where every tag you use is listed and can be searched; a chip tapped there toggles in or out while the dialog stays open, and **All** clears them all (v1.4.360).

**Does it support D-Day countdowns?**
Yes, as cards on the dashboard (BETA), with an elapsed-days badge on the diary cards and on the reading screen if you turn it on.

**Can I see only the unfinished tasks?**
Yes. While an entry carries a TODO or DOING symbol, the main toolbar shows a chip with the number of them (**Incomplete Tasks: N**); tap it to read only those entries. With none, the toolbar subtitle says **No tasks in progress** (v1.4.359).

**Why are photos from years ago on my main screen?**
That is the photo highlight banner. It shows the photos of the same day a month or a year back — one line for each of the last eleven months and one for each year back to your oldest entry, labelled **3 Months Ago**, **2 Years Ago** and so on; when that exact day has no photo it uses the nearest photo day within three days. Settings → Basic Settings turns it on for the main screen and for the dashboard separately.

**How do I report a bug or ask for a feature?**
[Open an issue](https://github.com/hanjoongcho/aaf-easydiary/issues/new). Include the app version (Settings → Application Information), your Android version and device, and the steps to reproduce. Or email hanjoongcho@gmail.com.

**Can I contribute?**
Yes, please. See [Contributing and Release](https://github.com/hanjoongcho/aaf-easydiary/wiki/Contributing-and-Release).

---

**[한국어로 보기 →](https://github.com/hanjoongcho/aaf-easydiary/blob/master/docs/faq/faq_ko.md)**
