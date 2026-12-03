# Easy Diary FAQs

This is the list of Frequently asked questions for Easy Diary. It is intended to serve as a self-service utility document. This is to aid new users or already existing users of Easy Diary. This document may be updated from time to time to suit any new changes to the software as new developments or changes will be implemented.

---

## What is a Diary?

- A diary is a private place where you write down your feelings, thoughts and opinions, as well as record events and discuss experiences.

---

## What is Easy Diary?

- Easy Diary is a diary application that is optimized to give you the best user experience. The application is designed with many features that you won't find in a regular diary app. Nothing is uploaded to a server run by the developer: the diary lives on your phone, and a backup goes only where you send it.

The features/functions of the app include;

- Write and edit a diary (keypad, voice, Markdown)
- Attach photos (gallery, camera, sketchpad — up to 10 photos at once on Android 13 and later)
- Diary symbols (about 300 in the Google Play build) and tags
- Search with highlighted matches, a symbol filter and a tag filter
- Calendar, timeline and a tree timeline
- Dashboard (writing streak and heatmap, D-Day, On This Day)
- Charts (top 10 symbols, top 10 tags, all symbols, writing time)
- Diary postcard, PDF export, Excel export
- PIN lock, fingerprint lock and per-entry encryption
- Themes, colours and fonts
- Backup and recovery (device storage, a file you pick, a folder you pick, or Google Drive)
- Schedules (writing reminder, backup, Google Calendar sync)
- Home screen widget and a link to open an entry directly (`easydiary://diary/{sequence}`)

---

## Do I have to sign up or register before using Easy Diary?

- Easy Diary doesn't require any registrations or sign up processes before users can make use of it. Download, and start writing, or recording whatever you wish of your daily activities.
- A Google sign-in is optional and is needed only for Google Drive backup and the Google Calendar schedule, in the Google Play build.

---

## Which Android versions and languages are supported?

- Android 8.0 (API 26) and later.
- Twelve languages: German, English, Spanish, French, Hindi, Italian, Japanese, Korean, Russian, Santali, and Chinese in both Simplified and Traditional. You can change the language of Easy Diary alone in Settings → Basic Settings.

---

## Easy Diary comes preloaded with diary entries, why?

- Yes, the app comes with preloaded entries. This is so that you can get the feel of how your own entries would look like on the app, with a symbol, photos, a location and a postcard.

---

## Can I delete these preloaded entries?

- Yes, you are free to delete the preloaded entries. You can also edit the entries if you wish.

---

## How can I delete them?

To delete a preloaded entry or any other entry you created;
- Open the entry
- Click the menu button (⋮) at the top right of the app
- Click Delete

---

## How can I edit an entry?

To edit an entry either preloaded or created by you;
- Open the entry
- Click on the edit button, and make the desired changes you want. 

*The edit button is represented by the first icon from the left, at the top left area of the app*  

---

## How do I create a new entry?

This is the basic thing you can do on the app. To create a new entry, simply click the icon on the bottom corner of the app, to get started. 

You can add extra information to your entries, like a symbol, weather, time and location.

---

## Can my entries be written in markdown?

- Yes. Turn on `Markdown Syntax` in Settings → Basic Settings and the reading view renders headings, lists, tables, quotes, code and strikethrough. URLs and phone numbers in the body can be tapped.

---

## Is there a maximum length of word I can write on an entry?

- No, there is no limit to how many words can be used in an entry. You can write as long as you want, and the editor shows a character count while you type. However, it is advisable to keep your entry short, for easy readability next time. 

---

## How can I use the voice entry feature?

- To enter the contents of your entry with your voice, simply click on the microphone icon. When you click it, you get the prompt to speak whatever you wish to input.
- You can also use your keyboard if it supports speech input method. 

---

## Can I attach photos to my entry?

- Yes, you can attach photos to your entry. 
- You can do this by clicking on the photo icon on the bottom of the entry page. It opens the gallery (or the system photo picker).
- The camera icon next to it takes a photo with the device's camera app, and the sketchpad icon lets you draw a picture.

---

## Can I add multiple photos at a time?

- Yes. On Android 13 and later the photo button opens the system photo picker, and you can select up to 10 photos at once. There is no setting to turn on; on Android 12 and earlier the gallery hands back one photo each time.

---

## Can I add pictures using a camera, directly on the app?

- Yes. Tap the camera icon at the bottom of the editor to take a photo and attach it to the entry.

---

## Can other media like audio and video be added to my entry?

No, audio and video cannot be added to your entries at the moment. Photos, camera shots and sketches only.

---

## Can I use the app in landscape?

- Yes. The editor has its own landscape layout, and the main list, gallery and postcard screens show more columns in landscape. The reading screen keeps its scrolling layout in landscape.

---

## What is a Diary postcard?

- You can convert your diary entries into postcards and share them to other people, if you desire it. 

---

## How can I make a postcard out of my entry?

- Open the entry you created, tap the menu button (⋮) at the top right, and choose **Postcard Creation**.
- You can customize the font size, font text and background colours to your desire. 

---

## Can I customize the user interface of the app?

Yes, the user interface of the app is highly customizable. You can customize the colour schemes, font size, font spacing and font colour. You can also add your own fonts.

To add your own font, open **Settings → Font setting → Add TTF font**, pick a TTF file, and it appears in the font list next to the built-in fonts.

There are some other useful customizations you will find on the settings page. 

---

## Can I set up a security measure on the app?

Yes, you can do that. You can protect access to the app by setting up a security measure. 
You can secure the app with a pin code or with your fingerprint. A PIN must be set before the fingerprint lock can be turned on.

A diary entry can also be encrypted on its own with a separate 6-digit PIN (`⋮ → Encrypt Diary`); the title and body of that entry are then stored encrypted.

---

## I forgot my PIN. Can I reset it?

- There is no reset. The PIN is stored only on the device. If you have a backup, uninstall the app or clear its data, then restore the backup; a restored app starts without a lock. Without a backup, the entries cannot be recovered through the app.

---

## Where is my diary stored?

- In a database in the app's private storage, with attached photos in the app's own folder. Nothing is in shared storage unless you export it there.
- If you uninstall the app, the app's private storage is deleted, and with it the diary and the backups kept inside the app. Export a backup to another location first.

---

## Which backup should I use, and what does it contain?

- **Backup diary** (Settings → Backup and Restore → Device Storage) writes your entries, tags, schedules, D-Days and settings as one ZIP file. It does not contain the photos.
- **Backup to external storage** writes the same ZIP to a file you pick with the system file picker.
- **[BETA] Backup full data** writes everything (database snapshot, attached photos, postcards, fonts) into a single ZIP at a location you pick. Use this one to move to a new phone.
- **Google Drive backup** (Google Play build only) uploads the database and the attached photos to a folder in your own Google Drive.
- To restore a full data backup, first run **[BETA] Recover full data** and then **Recover diary** and pick the database file that arrived inside the archive.

---

## Can I put a password on my backup?

- Yes. Before saving a database backup or a full data backup, the app asks for a password. Leave it empty and the file is an ordinary ZIP; enter a password and the file is written as an AES-256 encrypted ZIP that needs a password to open.
- A schedule can keep its own backup password. The password is stored sealed with a key in the Android Keystore, never in plain text. If it can no longer be opened on the device, the schedule skips the run, turns itself off and tells you, instead of writing a backup without a password.
- A forgotten backup password cannot be recovered, by you or by the developer.

---

## Are there other OS versions of Easy Diary?

- For now, this app is only available to use by Android users. I am currently working on making the Android experience as amazing as possible. Only then will porting to other platforms be considered. 

---

## What is the difference between the Google Play build and the F-Droid build?

- The Google Play build has the Google integration: Google Drive backup, Google Calendar sync, Google sign-in and the full set of about 300 symbols.
- The F-Droid build has no Google integration. You keep the diary, backup to a file or folder, schedules, tags, charts and export, and you lose Google Drive backup, calendar sync and most symbols.
- The two builds are signed with different keys, so one cannot be installed over the other. Back up, uninstall, install the other build and restore.

---

## Where can I download Easy Diary?

- Easy Diary can be downloaded from [F-Droid](https://f-droid.org/en/packages/me.blog.korn123.easydiary) or [Google Play store](https://play.google.com/store/apps/details?id=me.blog.korn123.easydiary). The APK of each release is also attached to [GitHub Releases](https://github.com/hanjoongcho/aaf-easydiary/releases).

---

## Do I need to pay to use any feature on the app?

No, you don't need to pay any fee to use any feature available on the app. All the services of the app are provided for free.
The app is also rid of unnecessary ads and pop-ups. 

---

## Does the app collect my data?

- No. There is no analytics, no advertising and no account on a server run by the developer. What leaves the phone is what you send: a Google Drive backup, a postcard or link you share, or a page you open from the app.

---

## Why does the app not ask for storage permission?

- Because it does not need one. It reads and writes its own private folder, and for anything else it uses the system photo picker, file picker or folder picker, which hand back access to just the file or folder you chose.
- It does not ask for the camera permission either: a photo is taken by the device's camera app through a system intent.

---

## Why does the app ask for notification permission?

- A schedule that cannot notify you is a schedule that fails silently. The app asks for the notification permission only when at least one schedule is turned on. If notifications are off while a schedule is on, the schedule screen explains it and offers a way into the system settings.

---

## Why does it ask for permission to set exact alarms?

- So that a schedule runs at the minute you chose. Android 14 and later require you to allow this in the system settings, and the app shows a warning on the schedule screen while the permission is missing.

---

## My schedule did not run. What do I check?

- The switch is on, notifications are allowed, exact alarms are allowed, and the phone is not aggressively killing the app. A schedule that writes a backup to an external folder also needs the folder permission, which the app keeps; if the folder was deleted or the permission was lost, the app posts a notification asking you to choose the folder again.

---

## Can I contribute to Easy Diary project?

Yes, please!

Feel free to share your ideas(feature requests), submit a bug or pull request for anything you feel should be added.

This project is opened to contributions of any kind. You can also fork the project and further develop it on your own so long as you work within the confines of the license. Pull requests of your contributions will be merged if they fulfil some certain requirements. Read the project's [Contributor's guide](https://github.com/hanjoongcho/aaf-easydiary/blob/master/Contributing.md) and the [wiki](https://github.com/hanjoongcho/aaf-easydiary/wiki/Contributing-and-Release) to get started on how to contribute.

## I have some questions not contained in this FAQs document, how can I contact the developer?

For further inquiries, you can contact the developer via email. Send an email to hanjoongcho@gmail.com. The developer can also be contacted by opening an [issue](https://github.com/hanjoongcho/aaf-easydiary/issues/new) on the repository. When reporting a bug, include the app version (Settings → Application Information), your Android version and device, and the steps to reproduce.

You can also check out the developer's profile [here](https://github.com/hanjoongcho).
