## Easy Diary Privacy policy [(한국어)](https://github.com/hanjoongcho/aaf-easydiary/blob/master/PRIVACY_ko.md)
![](https://raw.githubusercontent.com/hanjoongcho/aaf-easydiary/master/app/src/main/res/mipmap-xxhdpi/ic_launcher.png)

v2026.12.29-01<br>
This document describes Easy Diary v1.4.365 and later.

The Awesome Application Factory ("AAF"), which develops and distributes Easy Diary, is not a for-profit corporation or sole proprietorship.
It aims to develop and distribute applications by mashup of open source libraries so that users can use convenient applications free of charge and without advertisements.
Therefore, AAF's application does not operate a separate server to store the user's data and personal information, and does not handle the user's personal information unnecessarily.

The diary, attached photos, postcards, fonts and settings are stored in the application's own private storage on the user's device. If the user wants to back up the data, the user chooses where it goes: a file or a folder the user picks in the system file picker, or, in the Google Play build, the user's own Google Drive after signing in with a Google account and giving consent. A backup that the user protects with a password is written as an AES-256 encrypted ZIP. The password of a scheduled backup is kept sealed with a key in the Android Keystore and is never stored as plain text.

Backup data is not disclosed to the outside unless the user sets up sharing in the place where it is stored, for example in Google Drive.

### ☑️ Privacy Policy

This privacy policy document is to clearly state, and provide information on what, how, and why personal data or information is collected, used, and disclosed, when this software is utilized, and the choices you have associated with that data. 

The objective of this policy document is to provide an open environment between developer and users of this software by openly stating what information the developer collects or not. By utilizing this software, it means you accept all the terms and conditions of the developer peculiar to only Easy Diary software. This Policy applies to this software only, and the developer would not be held responsible for the content or privacy practices on any third party app not operated by the developer to which this software links or that links to this software, therefore it is advisable to read up the privacy policies of third party services that may be linked to this software. 

### ☑️ Permissions requested and the reason for the request

Easy Diary declares the permissions listed below in its Android manifest. Normal permissions are granted automatically when the application is installed. Dangerous permissions are granted only after the user approves them, and the application asks for each of them at the moment its function is used. The Google Play build, which carries the Google Drive and Google Calendar integration, declares no permission the F-Droid build does not: the difference between the two builds is the Google features themselves, not the permissions.

#### SET_ALARM (normal)
* Allows an application to broadcast an Intent to set an alarm for the user.
* When using the Easy Diary Scheduler function, this permission is required to provide a notification at the time set by the user and proceed with the scheduled task.

#### INTERNET (normal)
* Allows applications to open network sockets.
* This permission is required when the user reads the manual, frequently asked questions and privacy policy, when the user opens the store page or writes a review, and when the Google Play build signs in to Google, backs up to Google Drive or reads Google Calendar.

#### FOREGROUND_SERVICE (normal)
* Allows a regular application to use Service.startForeground.
* This permission is required to provide progress status in the notification window when backing up or restoring all data and attached photos.

#### FOREGROUND_SERVICE_DATA_SYNC (normal)
* Allows the data sync foreground service type used by the backup and recovery work.
* This permission is required together with FOREGROUND_SERVICE for the same backup and recovery notifications.

#### RECEIVE_BOOT_COMPLETED (normal)
* Allows an application to receive the Intent.ACTION_BOOT_COMPLETED that is broadcast after the system finishes booting. If you don't request this permission, you will not receive the broadcast at that time. Though holding this permission does not have any security implications, it can have a negative impact on the user experience by increasing the amount of time it takes the system to start and allowing applications to have themselves running without the user being aware of them. As such, you must explicitly declare your use of this facility to make that visible to the user.
* This permission is required to re-register the task set in the scheduler when the device is restarted.

#### VIBRATE (normal)
* Allows access to the vibrator.
* This permission is required to give a vibration notification to the user when a task scheduled with the scheduler is started or completed.

#### USE_BIOMETRIC (normal)
* Allows an app to use device supported biometric modalities.
* This permission is required when the user uses the fingerprint lock function.

#### HIGH_SAMPLING_RATE_SENSORS (normal)
* Allows an app to access sensor data at a rate higher than 200 Hz.
* This permission is required for the optional shake gesture, which opens the quick settings screen when the user shakes the device.

#### SCHEDULE_EXACT_ALARM (special access)
* Allows applications to use exact alarm APIs.
* When using the Easy Diary Scheduler function, this permission is required to provide a notification at the time set by the user and proceed with the scheduled task. It is not granted by a permission dialog: the user allows it in the system settings, Android 14 and later start a fresh install without it, and the app shows a warning on the schedule screen while it is missing.

#### POST_NOTIFICATIONS (dangerous, Android 13 and later)
* Allows an app to post notifications.
* This permission is required for the notification that reports the result of a schedule, for the progress and result of a backup or recovery, and for the overdue-task reminder. Since v1.4.361 the app asks for it once on the first launch where notifications are off, whatever schedules are set, and does not ask again on later launches; starting a backup or recovery, or turning on the overdue-task notification setting, asks again or explains how to enable the app's notifications when it is still off.

#### ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION (dangerous)
* Allows an app to access precise or approximate location.
* If the user activates the "Location information display" option, these permissions are required to acquire the address information of the place where the diary is written. The app reads the device's location (GPS or network) and sends its coordinates to the device's geocoding service (the Google Play services geocoder in the Google Play build) to look up the street address. The returned address and the coordinates are saved with the entry on the device; the developer receives neither. If the user backs up to Google Drive, the entry's location is included in the user's own backup.

#### Permissions the app does not request
* **Storage.** The app reads and writes its own private storage, and reaches anything else only through the system photo picker, the system file picker or the folder picker, which hand back access to just the file or folder the user chose. A legacy `READ_EXTERNAL_STORAGE`/`WRITE_EXTERNAL_STORAGE` request that older versions declared for Android 12 and lower was removed in v1.4.358, so the app asks for no storage permission on any Android version.
* **Camera.** A photo is taken by the device's camera app through a system intent, so the app does not need the camera permission.
* **Microphone.** Voice input is handled by the system speech recognizer or the keyboard, so the app does not need the microphone permission.
* **Contacts, SMS, call log, and "all files access".** Easy Diary uses none of them.

### ☑️ Information Collection And Use
In order to provide more advanced functions, Easy Diary may request permission to allow the software to operate normally, and use the acquired permission to access the storage of the device or acquire location information.
The information obtained in this way may be stored on the user's device storage along with the content created by the user, but is not viewed by the developer or transmitted to a separate server. The exception is the location coordinates, which the app sends to the device's geocoding service to look up the address when the user has turned on "Location information display" (see the location permission section above); the returned address is saved on the device and the developer receives nothing.
Even if the user connects the user's personal Google Drive through Google's OAuth authentication and stores the diary data in the personal Google Drive, the developer cannot view the information.  
Easy Diary contains no analytics, advertising or crash-reporting library, and no account is created on any server operated by the developer.

### ☑️ Types of Data Collected

#### Personal Data

__Privacy__  
* Developers do not collect personally identifiable data while using the software.

__Location__  
* If the user activates the option to use location information, the location information is saved together with the written content when writing the diary. To look up the address, the app sends the coordinates to the device's geocoding service (see the location permission section above); the address returned is saved with the entry.

__Use of network data__  
* Easy Diary does not use data by default, but does use data in the following cases:
  1. When a user performs a backup or restore function using Google Drive (Google Play build)
  2. When a user creates a schedule that reads Google Calendar (Google Play build)
  3. When a user signs in with a Google account to use Google Drive or Google Calendar
  4. When users share diary postcards or a diary link
  5. When the user reads the manual, frequently asked questions, privacy policy, etc.
  6. When the user opens the store page or writes an in-app review
  7. When the user has turned on "Location information display", to look up the address of the place where the diary is written (the coordinates are sent to the device's geocoding service; the Google Play build uses the Google Play services geocoder)

__Use of device data__  
* The diary database, attached photos, sketches, postcards, fonts and settings are stored in the application's own private storage. Only Easy Diary can read them, and they are deleted when the application is uninstalled.
* When the user exports a backup, a postcard, a PDF or an Excel file, the system file picker lets the user choose the destination, and the application can write only to what the user chose.

### ☑️ Backup and storage

Easy Diary offers several ways to keep a copy of the data, and they differ in where the copy goes.

* **Database backup.** The entries, tags, schedules, D-Days and settings are written as one JSON file inside a ZIP (`easy_diary.db_<yyyyMMdd_HHmmss>.zip`). It is saved in the application's private storage by default, or in a file the user picks with the system file picker.
* **Full data backup.** The whole working directory (database snapshot, attached photos, postcards, added fonts) is compressed into a single ZIP at a location the user picks.
* **Backup password (optional).** If the user enters a password, the archive is written as an AES-256 encrypted ZIP and cannot be opened without that password. A password cannot be recovered by the developer.
* **Google Drive backup (Google Play build only).** The database backup and the attached photos are uploaded to a folder in the user's own Google Drive. The F-Droid build has no Google integration and offers no Google Drive backup.
* **Scheduled backup.** A schedule can write a database backup, a Google Drive backup or a full backup archive to an external folder the user picked. The password of that schedule is stored sealed with a key in the Android Keystore. If the sealed password can no longer be opened on the device, the schedule does not fall back to an unencrypted archive: it skips the run, turns itself off and posts a notification.
* **Android's own backup.** The application allows the Android platform backup defined in `res/xml/data_extraction_rules.xml`. On Android 12 and later, the database, shared preferences (except the lock settings file) and files are included in the Google cloud backup and in device-to-device transfer, subject to the platform's per-app quota. On Android 11 and earlier the application opts out of this backup. The PIN and fingerprint lock settings are excluded in every case, so a restored device starts without an app lock.

### ☑️ Data Deletion

Easy Diary keeps the user's data on the device and, if the user chooses, in the user's own Google Drive. No data is stored on a server operated by the developer.

* **On the device.** Deleting an entry in the app also deletes the address and coordinates saved with that entry. Backup files can be deleted in the app or, when the user saved them in a folder, in that folder. Uninstalling the app removes all of its data on the device. A copy kept by Android's own backup can be removed in the Android backup settings.
* **Location permission.** Turning off "Location information display" in the app stops location collection, and the location permission can be revoked at any time in Android's system settings (Settings → Apps → Easy Diary → Permissions). Revoking the permission does not delete locations already saved in entries.
* **Google Drive (Google Play build).** Backup files and attached photos uploaded to the user's own Google Drive can be deleted in Google Drive, and the app's access can be removed in the user's Google account settings. The developer cannot access or delete these files.

For deletion requests or questions, email hanjoongcho@gmail.com or open an issue at https://github.com/hanjoongcho/aaf-easydiary/issues/new.

### ☑️ Security Of Data

The security of your data is important, but remember that no method of transmission over the Internet, or method of electronic storage is 100% secure therefore the developer doesn't guarantee its absolute security. 

Passwords the user chooses are never stored by the developer: a diary-encryption PIN protects the title and body of that entry, a backup password protects the archive, and neither can be recovered if it is forgotten.

---

## Children's Privacy

This software is intended for general use and has no restrictions on utilization by children except otherwise stated in a law governing that locale. 

---

## Links To Other Sites

Easy Diary works independently, and the only outside places it can open are the ones listed here. Each of them is opened by the user, in the user's browser or in the app that handles it, and each has its own privacy policy.
* The user manual on Notion, opened from the help icon of a settings screen.
* The frequently asked questions and this privacy policy on GitHub, opened from Settings → Application Information.
* The Google Play listing or the F-Droid page, opened when the user rates the app or invites a friend.
* Google Drive and Google Calendar, used only in the Google Play build after the user signs in and consents.

---

## Changes To This Privacy Policy

The developer reserves the right to make modifications to the policy statement at any time without any notice. This privacy policy may be updated from time to time as the functionalities of the software are further developed and improved and may likely contain disparities that will nullify this current policy. Endeavour to check this document occasionally for any of such changes.

---

## Detailed information on Google API integration function
* EasyDiary can access the user's profile, Google Drive and Google Calendar data using the Google OAuth API if the user agrees.

|API|Request API details|Information displayed to users|Description|
|---|---|---|---|
| OAuth | openid | Associate you with your personal info on Google | Identifies the Google account the user chose |
| OAuth | /auth/userinfo.email | See your primary Google Account email address | Shows which account is signed in and addresses the backup to that account |
| OAuth | /auth/userinfo.profile | See your personal info, including any personal info you've made publicly available | Displays the user's account and profile picture in the diary |
| Google Drive API | /auth/drive.file | See, edit, create and delete only the specific Google Drive files you use with this app | Upload or download the diary backup file and the attached photos |
| Google Calendar API | /auth/calendar.readonly | See and download any calendar you can access using your Google Calendar | Calendar list lookup |
| Google Calendar API | /auth/calendar.events.readonly | View events on all your calendars | Automatic diary creation using calendar events |

* EasyDiary complies with the [Google API Service User Data Policy](https://developers.google.com/terms/api-services-user-data-policy) in using Google API.  
* Example of user consent for Google API integration

|Google Drive|Google Calendar|
|---|---|
|![image](https://github.com/AAFactory/aafactory.github.io/assets/7098851/2ae20a0a-218b-45cf-9562-8b4fe54ba900)|![image](https://github.com/AAFactory/aafactory.github.io/assets/7098851/39531151-13fc-4195-8160-0c87d83dedb1)|  

---
      
## Contact 

For further inquiries, regarding this privacy policy, you can contact the developer via email. Send an email to hanjoongcho@gmail.com. The developer can also be contacted by opening an [issue](https://github.com/hanjoongcho/aaf-easydiary/issues/new) on the repository.

You can also check out the developer's profile [here](https://github.com/hanjoongcho).
