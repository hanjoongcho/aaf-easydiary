# Feedback Policy

**English** · [한국어](feedback-policy.ko.md)

This document is the single source of truth (SSOT) for how the app tells the user that a save, edit or delete has completed. It records which notification is a `Toast` and which stays a `Snackbar` or dialog, how the standard helper `makeToast(...)` behaves, which background operations show no toast, and the rules for completion wording in the 13 locales. It also sets the save and cancel feedback of the list-selection dialogs (`OptionItemDialog`, `FontSettingDialog`). The starting point is PR #612 (commit `b2df9b241`), which added the diary delete toasts, and option B in the same pull request, which unified the save, edit and delete completion notices across the app on `makeToast`.

- **Baseline:** `develop` @ `c5c46c3e0` (after PR #611 merged)
- **Definition files:** `app/src/main/java/me/blog/korn123/easydiary/extensions/Context.kt` (`makeToast`, `makeSnackBar`, `toast`), `app/src/main/java/me/blog/korn123/easydiary/extensions/Activity.kt` (`Activity.makeSnackBar`), `app/src/main/res/values*/strings.xml` (completion wording in the 13 locales), `docs/ui/feedback-policy.en.md` · `docs/ui/feedback-policy.ko.md`
- **Read together with:** [Inner card and chip UI policy](inner-card-policy.en.md), [Font size policy](font-size-policy.en.md), [Architecture](../architecture.en.md)

## Contents

- [1. Scope](#1-scope)
- [2. Standard helper: makeToast](#2-standard-helper-maketoast)
- [3. Choosing Toast or Snackbar](#3-choosing-toast-or-snackbar)
- [4. What shows no toast](#4-what-shows-no-toast)
- [5. Completion wording across locales](#5-completion-wording-across-locales)
- [6. Applied sites](#6-applied-sites)
- [7. Sites kept as they are](#7-sites-kept-as-they-are)
- [8. Adding a new completion notice](#8-adding-a-new-completion-notice)

## 1. Scope

This covers the completion notice shown when a **save, edit or delete** the user started from a button or menu has actually succeeded. The items the app keeps are the subject: diaries, postcards, attached photos, backup files, D-Days, tags, custom symbols and schedules, whether the completion is followed by a screen change or close or the item just disappears from a list. Error and input-validation notices and messages that carry an action button are outside this document; [section 3](#3-choosing-toast-or-snackbar) and [section 7](#7-sites-kept-as-they-are) say why each stays as it is. The `Save` and `Cancel` buttons of the settings list dialogs are a save (confirm) and a cancel the user started, so their toasts (`setting_save_complete`, `setting_change_canceled`) are set by this document as well.

## 2. Standard helper: makeToast

A completion notice uses one helper, `Context.makeToast(message, duration = Toast.LENGTH_SHORT)` in `extensions/Context.kt`.

```kotlin
fun Context.makeToast(
    message: String,
    duration: Int = Toast.LENGTH_SHORT,
) {
    val appContext = applicationContext ?: this
    if (Looper.myLooper() == Looper.getMainLooper()) {
        Toast.makeText(appContext, message, duration).show()
    } else {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(appContext, message, duration).show()
        }
    }
}
```

- **`applicationContext` based:** the toast is shown through `applicationContext` so it survives the activity finishing or the dialog closing. That frees the call order where the screen closes right after completion: the reading screen delete (`DiaryReadingActivity`), diary save (`DiaryWritingActivity`, `DiaryEditingActivity`), the D-Day dialogs and the custom symbol editor.
- **Main-thread safe:** on the main looper it calls `show()` directly; otherwise it posts through `Handler(Looper.getMainLooper())`. It is safe to call inside a `Dispatchers.IO` block (`GalleryActivity`), and `lifecycleScope.launch`, `rememberCoroutineScope().launch` and `viewModelScope.launch` default to Main, so the toast appears as soon as the call returns.
- **Alias:** `Context.toast(id, length)` and `Context.toast(msg, length)` are thin aliases that call `makeToast`. New code calls `makeToast(getString(...))` directly.

## 3. Choosing Toast or Snackbar

| Nature of the notice | Choice | Why |
| --- | --- | --- |
| A save, edit or delete has completed and the screen changes or closes, or the completion alone needs a short notice | `makeToast` | It stays after the screen closes and asks nothing further of the user |
| An input warning or validation failure on the current screen, or a notice that needs an action button or in-screen guidance such as a successful copy | `makeSnackBar` | It is anchored to the current screen's layout and can carry an action |

- `makeSnackBar` has two overloads: `Context.makeSnackBar(view, message)` and `Activity.makeSnackBar(message, duration)`. A toast cannot carry an action button, so a snackbar with an action or a notice meaningful only inside the current screen stays a snackbar.
- Error toasts (a failed photo crop, and the like) are not completion notices, so the existing `makeToast` calls stay as they are.
- **Save and cancel of the list-selection dialogs:** in `OptionItemDialog` and `FontSettingDialog`, tapping a row only changes `pendingSelectedValue` or `pendingFontName` and moves the check mark. Tapping `Save` calls the host save callback (`onSelect` or `onFontSelect`) with that row, then shows the `setting_save_complete` toast and closes. Tapping `Cancel` shows the `setting_change_canceled` toast and closes through `onDismissRequest`. A tap outside the dialog or the back key closes it without a toast; the cancel toast appears only for the explicit `Cancel` button.

## 4. What shows no toast

Background work that the user did **not** trigger with a save or delete button shows no toast, such as temporary-save and autosave.

- The draft autosave of `BaseDiaryEditingActivity` (`persistDraftIfDirty`, run on a timer), the draft write when the screen pauses (`onPause` → `persistDraftOnPause`) and discarding a draft (`discardDraft`) are background writes the user did not ask for (issue #261). A toast repeating during typing would get in the way of editing.
- `clearDraftAfterSave`, which clears the draft after an explicit save, is the cleanup of that save and shows no separate toast. The single save completion toast is enough.
- When nothing was actually deleted (`deletedCount == 0`), no completion toast is shown. The sites that count deletions (`PostcardViewerActivity`, `GalleryActivity`, `SettingsLocalBackupFragment`) call the toast only when the number of `File.delete()` successes is 1 or more.

## 5. Completion wording across locales

- **All 13 locales at once:** the same key is added to `strings.xml` in `values`, `values-en`, `values-ko`, `values-de`, `values-es`, `values-fr`, `values-hi`, `values-it`, `values-ja`, `values-ru`, `values-sat`, `values-zh-rCN` and `values-zh-rTW`. The key set must be identical in all 13 files.
- **Short declarative completion sentence:** Korean uses `~했습니다.` and English uses a short declarative such as `... deleted.` / `... saved.` — not a confirmation question such as "Are you sure?" and not a passive "has been deleted". It states in one sentence what just finished.
- **Counts:** only sites that delete several items use a single `%d` (`delete_selected_items_complete`, `postcard_delete_complete`, `unlinked_photo_delete_complete`, `backup_file_delete_complete`). They use a bare `%d` so there is no argument-order issue in any locale. The remaining-time notice `schedule_remaining_time` takes a single time string argument (`%s`), and the font-add notices `add_ttf_fonts_registered`, `add_ttf_fonts_not_ttf`, `add_ttf_fonts_register_failed` and the overwrite question `add_ttf_fonts_overwrite_confirm` each take one `%s` (the font name or the picked file name).
- **Reusing wording:** when a completion string already exists, it is reused rather than adding a new key. In this scope the single diary delete (`delete_complete`) and the selected delete (`delete_selected_items_complete`) use the keys PR #612 already added.
- **Cancel notice:** `setting_change_canceled`, which announces a close without saving, reads `취소되었습니다.` in Korean and `Canceled.` in English, unlike the completion sentences.

## 6. Applied sites

| Screen · file | Trigger | Behaviour | String key | Message (ko / en) |
| --- | --- | --- | --- | --- |
| `DiaryMainActivity.handleDeleteSelected()` | Main screen checkbox selection delete confirmed | `deleteDiariesByIds` single call (one transaction) → `DiaryMainWidget.requestUpdate` → toast (PR #612) | `delete_selected_items_complete` | `선택한 %d건의 일기를 삭제했습니다.` / `Deleted %d selected diaries.` |
| `DiaryReadingActivity` `R.id.delete` | Reading screen option menu single delete confirmed | `deleteDiaryById` → `DiaryMainWidget.requestUpdate` → toast → `finishActivityWithTransition` (PR #612) | `delete_complete` | `일기를 삭제했습니다.` / `Diary deleted.` |
| `DiaryWritingActivity.saveContents()` | Save a new diary | Content validation passes → `diaryRepository.insertDiary` → `DiaryMainWidget.requestUpdate` → toast → close or restart the main screen | `diary_save_complete` | `일기를 저장했습니다.` / `Diary saved.` |
| `DiaryEditingActivity.saveContents()` | Save an edited diary | Content validation passes → `diaryRepository.updateDiaryWithPhotos` → `DiaryMainWidget.requestUpdate` → toast → `finishActivityWithTransition` | `diary_edit_complete` | `일기를 수정했습니다.` / `Diary updated.` |
| `PostcardViewerActivity.setupComposeView()` | Selected postcards delete confirmed | Count the `file.delete()` successes → `initPostCard()` → toast when 1 or more were deleted | `postcard_delete_complete` | `선택한 %d장의 포스트카드를 삭제했습니다.` / `Deleted %d selected postcards.` |
| `GalleryActivity.showGalleryOptionsDialog()` | Unlinked photos delete confirmed | Count the `delete()` successes on `Dispatchers.IO` → reload the list on `Dispatchers.Main` → toast when 1 or more were deleted | `unlinked_photo_delete_complete` | `링크정보 없는 사진 %d장을 삭제했습니다.` / `Deleted %d unlinked photos.` |
| `BaseDiaryEditingActivity.confirmRemovePhoto()` | Attached photo delete confirmed | Remove the thumbnail, record `removeIndexes`, `initBottomToolbar()`, `onEditorStateChanged()` → toast | `photo_delete_complete` | `사진을 삭제했습니다.` / `Photo deleted.` |
| `SettingsLocalBackupFragment.deleteRealmBackupFiles()` | Backup file delete confirmed | Return the number of successful `delete()` calls and, when 1 or more, close the dialog and show the toast | `backup_file_delete_complete` | `백업파일 %d개를 삭제했습니다.` / `Deleted %d backup files.` |
| `DDayDialog` OK | Add or edit a D-Day | `dDayRepository.updateDDay` (adds when the id is 0, updates otherwise) → toast → `onChanged()` | `dday_save_complete` | `D-Day를 저장했습니다.` / `D-Day saved.` |
| `DDayDialog` delete confirmation | Delete a D-Day | `dDayRepository.deleteDDay` → toast → `onChanged()` | `dday_delete_complete` | `D-Day를 삭제했습니다.` / `D-Day deleted.` |
| `TagManagementViewModel.confirmDelete()` → `TagManagementActivity` | Tag delete confirmed | `tagRepository.deleteTag` → set `toastMessageRes` in the state → a `LaunchedEffect` calls `makeToast` and clears it | `tag_delete_complete` | `태그를 삭제했습니다.` / `Tag deleted.` |
| `CustomSymbolEditorActivity.finishWithResult(saved)` | Custom symbol delete confirmed | When `saved.isDeleted` is true, show the toast before closing the editor | `custom_symbol_delete_complete` | `심벌을 삭제했습니다.` / `Symbol deleted.` |
| `SettingsScheduleFragment` delete confirmation | Schedule delete confirmed | Confirm dialog uses `schedule_delete_confirm` (replaces hardcoded English) → `cancelAlarmClock` → dismiss → release the folder permission → `alarmRepository.deleteAlarmById` → toast | `schedule_delete_complete` | `스케줄을 삭제했습니다.` / `Schedule deleted.` |
| `SettingsScheduleFragment` save confirmation (OK) | Add or edit a schedule | When the schedule is off, or `scheduleNextAlarm(targetAlarm, true)` returns `false` (such as without the exact alarm permission), show the toast right after `alarmRepository.updateAlarm` succeeds. When it is on and registration succeeds, `scheduleNextAlarm` shows the remaining-time toast (`schedule_remaining_time`, `Toast.LENGTH_LONG`) and the save toast is skipped | `schedule_save_complete` | `스케줄을 저장했습니다.` / `Schedule saved.` |
| `OptionItemDialog` save (`SettingsBasicFragment`, 4 places) | Save language, thumbnail size, datetime formatting or maximum summary lines | A row tap only updates `pendingSelectedValue` (moves the check mark) → `Save` calls `onSelect(pendingItem)` → toast | `setting_save_complete` | `설정을 저장했습니다.` / `Setting saved.` |
| `OptionItemDialog` cancel (`SettingsBasicFragment`, 4 places) | `Cancel` button of the same four dialogs | `makeToast` → `onDismissRequest` (close). A tap outside or the back key closes without a toast | `setting_change_canceled` | `취소되었습니다.` / `Canceled.` |
| `FontSettingDialog` save (`SettingsFontFragment`) | Save the font setting | A row tap only updates `pendingFontName` (moves the check mark) → `Save` calls `onFontSelect(pendingFont)` → toast | `setting_save_complete` | `설정을 저장했습니다.` / `Setting saved.` |
| `FontSettingDialog` cancel (`SettingsFontFragment`) | `Cancel` button of the font setting dialog | `makeToast` → `onDismissRequest` (close). A tap outside or the back key closes without a toast | `setting_change_canceled` | `취소되었습니다.` / `Canceled.` |
| `SettingsFontFragment` add TTF font | `.ttf` file picked in the SAF document picker | `ActivityResultContracts.OpenDocument` with the TTF MIME types and generic binary → callback checks the display name ends with `.ttf` (case-insensitive) → if `Fonts/` already holds the same name ignoring case, `add_ttf_fonts_overwrite_confirm` confirmation dialog → on OK copy into `Fonts/` on a background thread and delete existing files that differ only in letter case → progress hidden → toast. A name that is not `.ttf` shows `add_ttf_fonts_not_ttf`; a failed copy shows `add_ttf_fonts_register_failed` | `add_ttf_fonts_registered` | `%s 폰트를 등록했습니다.` / `%s font registered.` |
| `SettingsFontFragment` TTF overwrite cancel | `Cancel` button of the confirmation dialog when the same font name exists | leaves the files untouched, `makeToast` → closes the dialog. A tap outside or the back key closes it without a toast | `setting_change_canceled` | `취소되었습니다.` / `Canceled.` |

Details:

- **Attached photo delete (`BaseDiaryEditingActivity`):** the thumbnail disappears as soon as the photo is removed, so the toast appears at confirmation. The change to the diary itself (its photo list and photo rows) is applied when the diary is saved through `applyRemoveIndex()`, and `diary_edit_complete` or `diary_save_complete` announces that save again.
- **D-Day save and edit:** `DDayRepositoryImpl.updateDDay` assigns a new id and inserts when `id == 0` and updates otherwise, so one key, `dday_save_complete`, announces both adding and editing.
- **Tag delete:** `TagManagementViewModel` has no `Context`, so the state carries only the string resource id (`toastMessageRes`); `LaunchedEffect(uiState.toastMessageRes)` in `TagManagementActivity` calls `makeToast(getString(...))` and clears it with `clearToastMessage()`. A toast rather than a snackbar is used because the notice marks a completed removal from the list and must outlast the dialog and list update.
- **Custom symbol delete:** when `CustomSymbolEditorViewModel.confirmDelete()` succeeds it sets `closed = true` and `saved.isDeleted = true` to close the editor. `CustomSymbolEditorActivity` shows the toast in `finishWithResult(saved)`, which hands the result back, and then closes with `finishActivityWithTransition()`.
- **Schedule delete (`SettingsScheduleFragment`):** the confirmation dialog of a saved schedule now reads `schedule_delete_confirm` instead of a hardcoded English sentence. The delete listener runs in `lifecycleScope.launch` (Main), so `currentActivity.makeToast(...)` runs right after `alarmRepository.deleteAlarmById` returns; the folder permission release and the list refresh follow as before.
- **Schedule save (`SettingsScheduleFragment`):** on the save confirmation (OK), when the alarm is on and registration succeeds, `scheduleNextAlarm(targetAlarm, true)` shows the time remaining to the next run; when the schedule is off, or `scheduleNextAlarm` returns `false`, `currentActivity.makeToast(getString(R.string.schedule_save_complete))` runs right after `alarmRepository.updateAlarm(targetAlarm)` returns. Only one of the two toasts is shown per save. The remaining-time toast (`Context.showRemainingTimeMessage`) no longer uses hardcoded English: it fills the 13-locale `schedule_remaining_time` with `formatMinutesToTimeString(totalMinutes)` and shows it through `makeToast(..., Toast.LENGTH_LONG)`. Without the exact alarm permission the schedule editor does not open and the permission notice appears first, so the `false` branch of `scheduleNextAlarm` is reached only if the permission is revoked while the dialog is open.
- **List-selection dialog save and cancel (`OptionItemDialog`, `FontSettingDialog`):** the settings list dialogs do not save on a row tap; the tap only moves the check mark and the `Save` button confirms. `Save` calls the save callback and shows `setting_save_complete` even when the row checked is the current setting. `OptionItemDialog` is used in four places of `SettingsBasicFragment` (language, thumbnail size, datetime formatting and maximum summary lines) and `FontSettingDialog` in one place of `SettingsFontFragment` (font setting). Saving the language setting recreates the activity through `applyAppLanguage`, yet the toast stays because `makeToast` shows it through `applicationContext`. A tap outside the dialog or the back key only calls `onDismissRequest` and closes without a cancel toast.
- **Add TTF font (`SettingsFontFragment`):** the picker is `ActivityResultContracts.OpenDocument` (`ACTION_OPEN_DOCUMENT`) launched with `TtfFontFiles.PICKER_MIME_TYPES` — `font/ttf`, `application/x-font-ttf`, `application/x-font-truetype` and `application/octet-stream`. SAF filters by MIME type, not by extension, and providers that report a `.ttf` file as generic binary would gray it out if `application/octet-stream` were left out; the trade-off is that such providers also list other binary files, so the callback always checks `displayName.endsWith(".ttf", ignoreCase = true)`. A failing name shows `add_ttf_fonts_not_ttf` through `makeToast` and stores nothing. A passing file is first checked with `TtfFontFiles.findExistingNames` for a name already in `AAFactory/EasyDiary/Fonts/` that matches ignoring letter case. When none matches the copy starts at once; otherwise a `showAlertDialog(..., DialogMode.DEFAULT)` confirmation dialog asks `add_ttf_fonts_overwrite_confirm`. On **OK** the file is copied into `AAFactory/EasyDiary/Fonts/` on a background thread under the progress overlay, and once the copy succeeds any existing file stored under a different letter case is deleted so the font is listed only once. When the copy ends the overlay is hidden and `add_ttf_fonts_registered` (or `add_ttf_fonts_register_failed`, after removing the partial file) is shown through `makeToast`. On **Cancel** the files are left untouched and `setting_change_canceled` is shown through `makeToast`; a tap outside or the back key closes the dialog without a toast. Both the pick rejection and the copy failure stay toasts because the picker result returns to the settings screen and needs no action button.

## 7. Sites kept as they are

- **Temporary save and autosave:** `BaseDiaryEditingActivity.persistDraftIfDirty()`, `persistDraftOnPause()` (called from `DiaryWritingActivity.onPause` and `DiaryEditingActivity.onPause`), `discardDraft()` and `clearDraftAfterSave()` — excluded by [section 4](#4-what-shows-no-toast).
- **Current-screen input validation:** the empty-content warning of `DiaryWritingActivity` and `DiaryEditingActivity` (`request_content_message`) stays a `makeSnackBar`. The refusal to save a locked encrypted diary (`pin_verification_fail`) keeps its existing `makeToast` error notice.
- **Copy and link notices:** the link-copy success of `DiaryReadingActivity` (`copy_diary_link_success`) stays a `makeSnackBar` with an action button, and the already-linked and link-not-found notices (`link_entry_already_linked`, `diary_link_not_found`) keep their existing snackbar and toast.
- **Error notices:** error toasts that are not completions, such as the crop failures of `PhotoViewPagerActivity` (`photo_crop_failed`, `photo_crop_gif_unsupported`), stay as they are. The TTF pick rejection (`add_ttf_fonts_not_ttf`) and copy failure (`add_ttf_fonts_register_failed`) of `SettingsFontFragment` also use `makeToast`: the file picker result returns to the settings screen, where the notice only states the outcome and asks for no action.
- **Data import and backup results:** the completion dialogs and snackbars of the full backup, restore and import screens (`backup_completed_message`, `recovery_full_complete_title`, and the like) already present a result screen and are left unchanged.
- **Other list-picking dialogs:** `RealmFilesDialog` in `SettingsLocalBackupFragment` and `SettingsGMSBackupFragment` is a file picker that starts a restore or import, `DeleteRealmFilesDialog` is a confirmation dialog that checks several files to delete, and the Google Calendar sync dialog of `SettingsGMSBackupFragment` starts a sync as soon as a calendar is picked, so none of them is a list dialog that saves a setting value. They are therefore outside the `Save`/`Cancel` button and toast change.

## 8. Adding a new completion notice

1. Call `makeToast(getString(R.string.key))` only after a save, edit or delete the user started has actually succeeded. Either order relative to the screen change or close is safe because the helper is `applicationContext` based.
2. For an input warning or copy success on the current screen, or a notice that needs an action button, use `makeSnackBar` instead of `makeToast`.
3. Show no toast for background autosave or for a failure result.
4. Pass a `%d` count only when several items are deleted, and skip the toast when the success count is 0.
5. Add the new string key to all 13 `strings.xml` files in the same position and write it as a short declarative completion sentence.
6. Update [section 6](#6-applied-sites) of this document with the screen, trigger and string key.
7. A dialog that picks a setting value from a list does not save on a row tap; it confirms with `Save` and `Cancel` buttons, where `Save` shows the `setting_save_complete` toast and `Cancel` shows the `setting_change_canceled` toast.
