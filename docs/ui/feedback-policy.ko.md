# 피드백 알림 정책

[English](feedback-policy.en.md) · **한국어**

이 문서는 앱이 저장·수정·삭제 같은 작업의 완료를 사용자에게 알리는 방식을 정하는 정본(SSOT)입니다. 어떤 알림을 `Toast`로 띄우고 어떤 알림을 `Snackbar`·다이얼로그로 남기는지, 완료 알림이 쓰는 표준 헬퍼 `makeToast(...)`의 동작, 토스트를 띄우지 않는 배경 동작의 범위, 13개 로케일에 넣는 완료 문구의 규칙을 기록합니다. 목록 선택 다이얼로그(`OptionItemDialog`, `FontSettingDialog`)의 저장·취소 버튼 피드백 규칙도 함께 정합니다. 출발점은 일기 삭제 알림을 추가한 PR #612(커밋 `b2df9b241`)와, 같은 PR에서 저장·수정·삭제 완료 알림을 앱 전체의 `makeToast`로 통일한 B안입니다.

- **기준 커밋:** `develop` @ `c5c46c3e0` (PR #611 머지 이후)
- **정의 파일:** `app/src/main/java/me/blog/korn123/easydiary/extensions/Context.kt`(`makeToast`, `makeSnackBar`, `toast`), `app/src/main/java/me/blog/korn123/easydiary/extensions/Activity.kt`(`Activity.makeSnackBar`), `app/src/main/res/values*/strings.xml`(13개 로케일 완료 문구), `docs/ui/feedback-policy.en.md`·`docs/ui/feedback-policy.ko.md`
- **같이 보는 문서:** [이너카드 · 칩 UI 정책](inner-card-policy.ko.md), [글꼴 크기 정책](font-size-policy.ko.md), [아키텍처](../architecture.ko.md)

## 목차

- [1. 적용 범위](#1-적용-범위)
- [2. 표준 헬퍼: makeToast](#2-표준-헬퍼-maketoast)
- [3. Toast와 Snackbar 선택 기준](#3-toast와-snackbar-선택-기준)
- [4. 토스트를 띄우지 않는 동작](#4-토스트를-띄우지-않는-동작)
- [5. 다국어 완료 문구 규칙](#5-다국어-완료-문구-규칙)
- [6. 적용된 사이트](#6-적용된-사이트)
- [7. 변경하지 않은 사이트](#7-변경하지-않은-사이트)
- [8. 새 완료 알림을 추가할 때](#8-새-완료-알림을-추가할-때)

## 1. 적용 범위

사용자가 버튼이나 메뉴로 직접 실행한 **저장·수정·삭제**가 실제로 끝났을 때 띄우는 완료 알림이 대상입니다. 일기, 엽서, 첨부 사진, 백업 파일, D-Day, 태그, 커스텀 심벌, 스케줄처럼 앱이 보관하는 항목이 대상이고, 화면 전환·종료가 따르는 저장과 삭제, 목록에서 항목이 사라지는 삭제가 모두 포함됩니다. 오류·입력 검증 알림과 액션 버튼이 붙는 안내는 이 문서의 대상이 아니며, [3장](#3-toast와-snackbar-선택-기준)과 [7장](#7-변경하지-않은-사이트)에 그대로 남긴 이유를 적었습니다. 설정 목록 다이얼로그의 `저장`·`취소` 버튼은 저장(확정)과 취소를 사용자가 직접 누른 동작이므로, 그 토스트(`setting_save_complete`, `setting_change_canceled`)도 이 문서에서 정합니다.

## 2. 표준 헬퍼: makeToast

완료 알림은 `extensions/Context.kt`의 `Context.makeToast(message, duration = Toast.LENGTH_SHORT)` 하나를 씁니다.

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

- **`applicationContext` 기반:** 액티비티가 `finish`되거나 다이얼로그가 닫힌 뒤에도 토스트가 남도록 `applicationContext`로 띄웁니다. 그래서 상세 화면 삭제(`DiaryReadingActivity`)·일기 저장(`DiaryWritingActivity`, `DiaryEditingActivity`)·D-Day 다이얼로그·커스텀 심벌 편집처럼 완료 직후 화면이 닫히는 자리에서도 호출 순서가 자유롭습니다.
- **메인 스레드 안전:** 메인 루퍼면 바로 `show()`, 아니면 `Handler(Looper.getMainLooper()).post`로 넘깁니다. `Dispatchers.IO` 블록(`GalleryActivity`) 안에서 호출해도 안전하고, `lifecycleScope.launch`·`rememberCoroutineScope().launch`·`viewModelScope.launch`는 기본 디스패처가 Main이라 반환 직후 바로 표시됩니다.
- **별칭:** `Context.toast(id, length)`·`Context.toast(msg, length)`는 내부적으로 `makeToast`를 호출하는 얇은 별칭입니다. 새 코드는 `makeToast(getString(...))`를 직접 쓰는 것을 기본으로 합니다.

## 3. Toast와 Snackbar 선택 기준

| 알림의 성격 | 선택 | 이유 |
| --- | --- | --- |
| 저장·수정·삭제가 완료되어 화면 전환·종료가 따르거나, 완료 사실만 짧게 알리면 되는 경우 | `makeToast` | 화면이 닫혀도 남고, 사용자의 추가 조작을 기다리지 않습니다 |
| 현재 화면에 머무르며 입력 경고·검증 실패를 알리거나, 복사 성공처럼 액션 버튼·화면 안 안내가 필요한 경우 | `makeSnackBar` | 현재 화면의 레이아웃에 붙어 액션을 받을 수 있습니다 |

- `makeSnackBar`는 `Context.makeSnackBar(view, message)`와 `Activity.makeSnackBar(message, duration)` 두 오버로드가 있습니다. 토스트는 액션 버튼을 가질 수 없으므로, 스낵바에 액션을 두거나 화면 안에서만 의미가 있는 알림은 스낵바를 유지합니다.
- 오류 토스트(사진 자르기 실패 등)는 완료 알림이 아니므로 기존 `makeToast` 호출을 그대로 둡니다.
- **목록 선택 다이얼로그의 저장·취소:** `OptionItemDialog`·`FontSettingDialog`는 행을 누르면 `pendingSelectedValue`·`pendingFontName`만 바꿔 체크 마크를 옮기고, `저장`을 누르면 그 행으로 호스트의 저장 콜백(`onSelect`·`onFontSelect`)을 호출한 뒤 `setting_save_complete` 토스트를 띄우고 닫습니다. `취소`를 누르면 `setting_change_canceled` 토스트를 띄우고 `onDismissRequest`로 닫습니다. 다이얼로그 바깥 터치와 뒤로가기는 토스트 없이 닫으며, 취소 토스트는 명시적 `취소` 버튼을 눌렀을 때만 띄웁니다.

## 4. 토스트를 띄우지 않는 동작

임시저장·자동저장처럼 **사용자가 저장·삭제 버튼을 직접 누르지 않은 배경 동작**에는 토스트를 띄우지 않습니다.

- `BaseDiaryEditingActivity`의 초안 자동저장(`persistDraftIfDirty`, 일정 시간마다 실행), 화면 전환 시 초안 저장(`onPause` → `persistDraftOnPause`), 버리기(`discardDraft`)는 사용자가 요청하지 않은 배경 쓰기입니다(이슈 #261). 타이핑 중에 토스트가 반복해서 뜨면 편집을 방해합니다.
- 명시적 저장 뒤 초안을 지우는 `clearDraftAfterSave`는 저장의 뒷정리이므로 별도 토스트를 띄우지 않습니다. 사용자가 본 저장 완료 토스트 하나로 충분합니다.
- 삭제가 실제로 하나도 되지 않은 경우(`deletedCount == 0`)에는 완료 토스트를 띄우지 않습니다. 삭제 개수를 세는 자리(`PostcardViewerActivity`, `GalleryActivity`, `SettingsLocalBackupFragment`)는 `File.delete()`가 반환한 성공 개수가 1 이상일 때만 토스트를 호출합니다.

## 5. 다국어 완료 문구 규칙

- **13개 로케일 동시 반영:** `values`, `values-en`, `values-ko`, `values-de`, `values-es`, `values-fr`, `values-hi`, `values-it`, `values-ja`, `values-ru`, `values-sat`, `values-zh-rCN`, `values-zh-rTW`의 `strings.xml`에 같은 키를 모두 추가합니다. 키 집합은 13개 파일이 서로 같아야 합니다.
- **짧은 평서형 완료 문장:** 한국어는 `~했습니다.`, 영어는 `... deleted.` / `... saved.` 같은 짧은 평서형으로 씁니다. "삭제하시겠습니까?" 같은 확인 질문이나 "삭제되었습니다" 수동태 대신, 방금 끝난 일을 한 문장으로 알립니다.
- **개수 표기:** 여러 항목을 지우는 자리만 `%d` 하나를 씁니다(`delete_selected_items_complete`, `postcard_delete_complete`, `unlinked_photo_delete_complete`, `backup_file_delete_complete`). 인자 순서 문제가 없도록 위치 지정자 없이 `%d`만 씁니다. 완료 문구가 아닌 스케줄 남은 시간 안내 `schedule_remaining_time`은 시간 문자열 인자 하나(`%s`)를 받고, 폰트 추가 안내 `add_ttf_fonts_registered`, `add_ttf_fonts_not_ttf`, `add_ttf_fonts_register_failed`와 덮어쓰기 확인 질문 `add_ttf_fonts_overwrite_confirm`은 각각 글꼴 이름 또는 고른 파일 이름 하나(`%s`)를 받습니다.
- **문구 재사용:** 완료 문구가 이미 있으면 새 키를 만들지 않고 재사용합니다. 이번 범위에서는 일기 단건 삭제(`delete_complete`)와 선택 삭제(`delete_selected_items_complete`)를 PR #612의 기존 키 그대로 씁니다.
- **취소 안내:** 저장하지 않고 닫은 것을 알리는 `setting_change_canceled`는 완료 문장과 달리 한국어 `취소되었습니다.`, 영어 `Canceled.`를 씁니다.

## 6. 적용된 사이트

| 화면 · 파일 | 트리거 | 동작 | 문자열 키 | 표시 문구 (ko / en) |
| --- | --- | --- | --- | --- |
| `DiaryMainActivity.handleDeleteSelected()` | 메인 체크박스 선택 삭제 확인 | `deleteDiariesByIds` 1회 호출(한 트랜잭션) → `DiaryMainWidget.requestUpdate` → 토스트 (PR #612) | `delete_selected_items_complete` | `선택한 %d건의 일기를 삭제했습니다.` / `Deleted %d selected diaries.` |
| `DiaryReadingActivity` `R.id.delete` | 상세 옵션 메뉴 단건 삭제 확인 | `deleteDiaryById` → `DiaryMainWidget.requestUpdate` → 토스트 → `finishActivityWithTransition` (PR #612) | `delete_complete` | `일기를 삭제했습니다.` / `Diary deleted.` |
| `DiaryWritingActivity.saveContents()` | 새 일기 저장 | 내용 검증 통과 → `diaryRepository.insertDiary` → `DiaryMainWidget.requestUpdate` → 토스트 → 화면 종료 또는 메인 재시작 | `diary_save_complete` | `일기를 저장했습니다.` / `Diary saved.` |
| `DiaryEditingActivity.saveContents()` | 일기 수정 저장 | 내용 검증 통과 → `diaryRepository.updateDiaryWithPhotos` → `DiaryMainWidget.requestUpdate` → 토스트 → `finishActivityWithTransition` | `diary_edit_complete` | `일기를 수정했습니다.` / `Diary updated.` |
| `PostcardViewerActivity.setupComposeView()` | 엽서 선택 삭제 확인 | `file.delete()` 성공 개수 집계 → `initPostCard()` → 1장 이상이면 토스트 | `postcard_delete_complete` | `선택한 %d장의 포스트카드를 삭제했습니다.` / `Deleted %d selected postcards.` |
| `GalleryActivity.showGalleryOptionsDialog()` | 링크정보 없는 사진 삭제 확인 | `Dispatchers.IO`에서 `delete()` 성공 개수 집계 → `Dispatchers.Main`에서 목록 갱신 → 1장 이상이면 토스트 | `unlinked_photo_delete_complete` | `링크정보 없는 사진 %d장을 삭제했습니다.` / `Deleted %d unlinked photos.` |
| `BaseDiaryEditingActivity.confirmRemovePhoto()` | 첨부 사진 삭제 확인 | 썸네일 제거·`removeIndexes` 기록·`initBottomToolbar()`·`onEditorStateChanged()` → 토스트 | `photo_delete_complete` | `사진을 삭제했습니다.` / `Photo deleted.` |
| `SettingsLocalBackupFragment.deleteRealmBackupFiles()` | 백업 파일 삭제 확인 | 파일별 `delete()` 성공 개수를 돌려주고 1개 이상이면 다이얼로그를 닫으며 토스트 | `backup_file_delete_complete` | `백업파일 %d개를 삭제했습니다.` / `Deleted %d backup files.` |
| `DDayDialog` OK | D-Day 추가·수정 | `dDayRepository.updateDDay`(id가 0이면 추가, 아니면 수정) → 토스트 → `onChanged()` | `dday_save_complete` | `D-Day를 저장했습니다.` / `D-Day saved.` |
| `DDayDialog` 삭제 확인 | D-Day 삭제 | `dDayRepository.deleteDDay` → 토스트 → `onChanged()` | `dday_delete_complete` | `D-Day를 삭제했습니다.` / `D-Day deleted.` |
| `TagManagementViewModel.confirmDelete()` → `TagManagementActivity` | 태그 삭제 확인 | `tagRepository.deleteTag` → 상태 `toastMessageRes` 설정 → `LaunchedEffect`가 `makeToast` 호출 후 초기화 | `tag_delete_complete` | `태그를 삭제했습니다.` / `Tag deleted.` |
| `CustomSymbolEditorActivity.finishWithResult(saved)` | 커스텀 심벌 삭제 확인 | `saved.isDeleted`가 참이면 편집 화면을 닫기 전에 토스트 | `custom_symbol_delete_complete` | `심벌을 삭제했습니다.` / `Symbol deleted.` |
| `SettingsScheduleFragment` 삭제 확인 | 스케줄 삭제 확인 | 확인 다이얼로그에 `schedule_delete_confirm` 사용(기존 하드코딩 영문 대체) → `cancelAlarmClock` → 다이얼로그 닫기 → 폴더 권한 반환 → `alarmRepository.deleteAlarmById` → 토스트 | `schedule_delete_complete` | `스케줄을 삭제했습니다.` / `Schedule deleted.` |
| `SettingsScheduleFragment` 저장 확인(OK) | 스케줄 추가·수정 저장 | 알람이 꺼져 있거나 `scheduleNextAlarm(targetAlarm, true)`가 `false`(정확 알람 권한 없음 등)를 반환하면 `alarmRepository.updateAlarm` 성공 직후 토스트. 켜져 있고 등록에 성공하면 `scheduleNextAlarm`이 남은 시간 토스트(`schedule_remaining_time`, `Toast.LENGTH_LONG`)를 띄우므로 저장 완료 토스트는 생략 | `schedule_save_complete` | `스케줄을 저장했습니다.` / `Schedule saved.` |
| `OptionItemDialog` 저장 (`SettingsBasicFragment` 4곳) | 언어·썸네일 크기·날짜/시간 형식·요약 최대 줄 수 설정 저장 | 행 탭은 `pendingSelectedValue`만 갱신(체크 이동) → `저장` 클릭 시 `onSelect(pendingItem)` → 토스트 | `setting_save_complete` | `설정을 저장했습니다.` / `Setting saved.` |
| `OptionItemDialog` 취소 (`SettingsBasicFragment` 4곳) | 같은 4개 다이얼로그의 `취소` 버튼 | `makeToast` → `onDismissRequest`(닫기). 바깥 터치·뒤로가기는 토스트 없이 닫기 | `setting_change_canceled` | `취소되었습니다.` / `Canceled.` |
| `FontSettingDialog` 저장 (`SettingsFontFragment`) | 폰트 설정 저장 | 행 탭은 `pendingFontName`만 갱신(체크 이동) → `저장` 클릭 시 `onFontSelect(pendingFont)` → 토스트 | `setting_save_complete` | `설정을 저장했습니다.` / `Setting saved.` |
| `FontSettingDialog` 취소 (`SettingsFontFragment`) | 폰트 설정 다이얼로그의 `취소` 버튼 | `makeToast` → `onDismissRequest`(닫기). 바깥 터치·뒤로가기는 토스트 없이 닫기 | `setting_change_canceled` | `취소되었습니다.` / `Canceled.` |
| `SettingsFontFragment` TTF 폰트 추가 | SAF 문서 선택기에서 `.ttf` 파일 선택 | TTF MIME 타입과 일반 바이너리로 `ActivityResultContracts.OpenDocument` 실행 → 콜백에서 표시 이름이 `.ttf`로 끝나는지 대소문자 무시 검증 → `Fonts/`에 대소문자 무시 같은 이름이 있으면 `add_ttf_fonts_overwrite_confirm` 확인 다이얼로그 → 확인 시 백그라운드 스레드로 `Fonts/`에 복사하고 대소문자만 다른 기존 파일 삭제 → 진행 표시 숨김 → 토스트. `.ttf`가 아니면 `add_ttf_fonts_not_ttf`, 복사 실패면 `add_ttf_fonts_register_failed` | `add_ttf_fonts_registered` | `%s 폰트를 등록했습니다.` / `%s font registered.` |
| `SettingsFontFragment` TTF 덮어쓰기 취소 | 같은 이름의 폰트가 있을 때 확인 다이얼로그의 `취소` 버튼 | 파일을 건드리지 않고 `makeToast` → 다이얼로그 닫기. 바깥 터치·뒤로가기는 토스트 없이 닫기 | `setting_change_canceled` | `취소되었습니다.` / `Canceled.` |

세부 메모:

- **첨부 사진 삭제(`BaseDiaryEditingActivity`):** 사진을 빼는 즉시 썸네일이 사라지므로 확인 시점에 토스트로 알립니다. 일기에 대한 실제 반영(사진 목록과 사진 행 삭제)은 `applyRemoveIndex()`를 거쳐 일기를 저장할 때 이뤄지고, 그때 `diary_edit_complete` 또는 `diary_save_complete`가 다시 알립니다.
- **D-Day 저장·수정:** `DDayRepositoryImpl.updateDDay`가 `id == 0`이면 새 id를 매겨 추가하고 아니면 수정하므로, 추가와 수정을 `dday_save_complete` 하나로 알립니다.
- **태그 삭제:** `TagManagementViewModel`은 `Context`를 갖지 않으므로 문자열 리소스 id(`toastMessageRes`)만 상태에 싣고, `TagManagementActivity`의 `LaunchedEffect(uiState.toastMessageRes)`가 `makeToast(getString(...))`를 호출한 뒤 `clearToastMessage()`로 비웁니다. 스낵바가 아니라 토스트를 쓰는 이유는 태그 행이 목록에서 사라지는 완료 알림이고, 다이얼로그·목록이 닫힌 뒤에도 남아야 하기 때문입니다.
- **커스텀 심벌 삭제:** `CustomSymbolEditorViewModel.confirmDelete()`가 삭제에 성공하면 `closed = true`, `saved.isDeleted = true`로 편집 화면을 닫습니다. `CustomSymbolEditorActivity`가 결과를 돌려주는 `finishWithResult(saved)`에서 토스트를 띄운 뒤 `finishActivityWithTransition()`으로 닫습니다.
- **스케줄 삭제(`SettingsScheduleFragment`):** 저장된 스케줄의 삭제 확인 다이얼로그가 하드코딩 영문 대신 `schedule_delete_confirm`을 씁니다. 삭제 리스너는 `lifecycleScope.launch`(Main) 안에서 `alarmRepository.deleteAlarmById`가 끝난 뒤 `currentActivity.makeToast(...)`를 호출하며, 폴더 권한 반환과 목록 갱신 순서는 그대로입니다.
- **스케줄 저장(`SettingsScheduleFragment`):** 저장 확인(OK)에서 알람이 켜져 있고 등록에 성공하면 `scheduleNextAlarm(targetAlarm, true)`가 다음 실행까지 남은 시간 토스트를 띄우고, 꺼져 있거나 `scheduleNextAlarm`이 `false`를 반환하면 `alarmRepository.updateAlarm(targetAlarm)`이 끝난 직후 `currentActivity.makeToast(getString(R.string.schedule_save_complete))`를 띄웁니다. 두 토스트는 한 번의 저장에 하나만 표시됩니다. 남은 시간 토스트(`Context.showRemainingTimeMessage`)는 하드코딩 영문 대신 13개 로케일 `schedule_remaining_time`을 `formatMinutesToTimeString(totalMinutes)`로 채워 `makeToast(..., Toast.LENGTH_LONG)`로 표시합니다. 정확 알람 권한이 없으면 스케줄 편집 다이얼로그가 열리지 않고 권한 안내가 먼저 뜨므로, 다이얼로그를 연 뒤 권한이 회수된 경우에만 `scheduleNextAlarm`의 `false` 분기를 탑니다.
- **목록 선택 다이얼로그 저장·취소(`OptionItemDialog`, `FontSettingDialog`):** 설정 목록 다이얼로그는 행을 눌러도 바로 저장하지 않고 체크 마크만 옮긴 뒤 `저장` 버튼으로 확정합니다. `저장` 버튼은 현재 설정과 같은 행이 체크되어 있어도 저장 콜백을 호출하고 `setting_save_complete`를 띄웁니다. `OptionItemDialog`는 언어·썸네일 크기·날짜/시간 형식·요약 최대 줄 수 네 곳(`SettingsBasicFragment`), `FontSettingDialog`는 폰트 설정 한 곳(`SettingsFontFragment`)에서 씁니다. 언어 설정 저장은 `applyAppLanguage`가 액티비티를 재생성하지만 `makeToast`가 `applicationContext`로 띄우므로 토스트는 그대로 남습니다. 다이얼로그 바깥 터치·뒤로가기는 `onDismissRequest`만 불러 취소 토스트 없이 닫습니다.
- **TTF 폰트 추가(`SettingsFontFragment`):** 선택기는 `TtfFontFiles.PICKER_MIME_TYPES`(`font/ttf`, `application/x-font-ttf`, `application/x-font-truetype`, `application/octet-stream`)로 실행하는 `ActivityResultContracts.OpenDocument`(`ACTION_OPEN_DOCUMENT`)입니다. SAF는 확장자가 아니라 MIME 타입으로 거르며, `.ttf`를 일반 바이너리로 보고하는 제공자는 `application/octet-stream`을 빼면 그 파일을 회색으로 막습니다. 대신 그런 제공자에서는 다른 바이너리 파일도 함께 보이므로 콜백이 항상 `displayName.endsWith(".ttf", ignoreCase = true)`를 검사합니다. `.ttf`가 아닌 이름은 `makeToast`로 `add_ttf_fonts_not_ttf`를 띄우고 아무것도 저장하지 않습니다. 통과한 파일은 먼저 `TtfFontFiles.findExistingNames`로 `AAFactory/EasyDiary/Fonts/`에 대소문자 무시 같은 이름이 이미 있는지 확인합니다. 없으면 곧바로, 있으면 `add_ttf_fonts_overwrite_confirm`을 메시지로 `showAlertDialog(..., DialogMode.DEFAULT)` 확인 다이얼로그를 띄웁니다. **확인**을 누르면 진행 표시 아래 백그라운드 스레드에서 `AAFactory/EasyDiary/Fonts/`로 복사하며, 복사가 성공하면 대소문자만 다른 이름으로 저장돼 있던 기존 파일을 지워 글꼴이 목록에 한 번만 남게 합니다. 복사가 끝나면 진행 표시를 숨기고 `add_ttf_fonts_registered`(복사 실패면 부분 파일을 지운 뒤 `add_ttf_fonts_register_failed`)를 `makeToast`로 띄웁니다. **취소**를 누르면 파일을 건드리지 않고 `setting_change_canceled` 토스트를 띄우며, 바깥 터치·뒤로가기는 토스트 없이 닫습니다. 선택 거부와 복사 실패 모두 파일 선택기에서 돌아온 설정 화면에 액션 버튼 없이 결과만 알리므로 토스트를 유지합니다.

## 7. 변경하지 않은 사이트

- **임시저장·자동저장:** `BaseDiaryEditingActivity.persistDraftIfDirty()`, `persistDraftOnPause()`(`DiaryWritingActivity.onPause`, `DiaryEditingActivity.onPause`에서 호출), `discardDraft()`, `clearDraftAfterSave()` — [4장](#4-토스트를-띄우지-않는-동작)의 제외 원칙.
- **현재 화면 입력 검증:** `DiaryWritingActivity`·`DiaryEditingActivity`의 빈 내용 경고(`request_content_message`)는 `makeSnackBar`를 유지합니다. 잠긴 암호화 일기의 저장 거부(`pin_verification_fail`)는 기존 `makeToast` 오류 알림을 그대로 둡니다.
- **복사·링크 안내:** `DiaryReadingActivity`의 링크 복사 성공(`copy_diary_link_success`)은 액션 버튼이 있는 `makeSnackBar`, 이미 연결된 일기·링크 없음 안내(`link_entry_already_linked`, `diary_link_not_found`)는 기존 스낵바·토스트를 유지합니다.
- **오류 알림:** `PhotoViewPagerActivity`의 자르기 실패(`photo_crop_failed`, `photo_crop_gif_unsupported`) 등 완료가 아닌 오류 토스트는 그대로 둡니다. `SettingsFontFragment`의 TTF 선택 거부(`add_ttf_fonts_not_ttf`)와 복사 실패(`add_ttf_fonts_register_failed`)도 `makeToast`를 씁니다. 파일 선택기에서 돌아온 설정 화면에서 결과만 알리고 추가 조작을 묻지 않기 때문입니다.
- **데이터 가져오기·백업 결과:** 전체 백업·복구·가져오기 화면의 완료 다이얼로그와 스낵바(`backup_completed_message`, `recovery_full_complete_title` 등)는 이미 결과 화면이 있어 바꾸지 않습니다.
- **목록에서 고르는 다른 다이얼로그:** `SettingsLocalBackupFragment`·`SettingsGMSBackupFragment`의 `RealmFilesDialog`는 백업 파일을 골라 복구·가져오기를 시작하는 파일 선택기이고, `DeleteRealmFilesDialog`는 여러 파일을 체크해 지우는 확인 다이얼로그이며, `SettingsGMSBackupFragment`의 Google 캘린더 동기화 다이얼로그는 캘린더를 고르는 즉시 동기화를 시작하는 실행 선택이라 설정값을 저장하는 목록 다이얼로그가 아닙니다. 그래서 `저장`/`취소` 버튼과 토스트 개편 대상에서 제외했습니다.

## 8. 새 완료 알림을 추가할 때

1. 사용자가 직접 누른 저장·수정·삭제이고 실제로 성공했을 때만 `makeToast(getString(R.string.키))`를 호출합니다. 화면 전환이나 종료보다 앞뒤 어느 쪽이든 `applicationContext` 기반이라 안전합니다.
2. 현재 화면에 머무는 입력 경고·복사 성공·액션 버튼이 필요한 알림이면 `makeToast`가 아니라 `makeSnackBar`를 씁니다.
3. 배경 자동 저장이나 실패 결과에는 토스트를 띄우지 않습니다.
4. 다수 항목을 지우는 경우에만 `%d` 개수를 넘기고, 성공 개수가 0이면 토스트를 생략합니다.
5. 새 문자열 키는 13개 `strings.xml`에 같은 순서로 추가하고, 짧은 평서형 완료 문장으로 씁니다.
6. 이 문서의 [6장](#6-적용된-사이트) 표에 화면·트리거·문자열 키를 함께 갱신합니다.
7. 목록에서 설정값을 고르는 다이얼로그는 행 클릭으로 바로 저장하지 않고 `저장`·`취소` 버튼으로 확정하며, `저장`은 `setting_save_complete`, `취소`는 `setting_change_canceled` 토스트를 띄웁니다.
