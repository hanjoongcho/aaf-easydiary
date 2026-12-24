# 이미지 처리 규칙

**한국어** · [English](image-processing.en.md)

이 문서는 앱이 사진을 처리하는 방식 — **커스텀 심벌**로 저장하는 이미지와 **첨부 일기 사진**(첨부 시점, 자르기, 90° 회전) — 의 정본(SSOT)입니다. 각 경로가 따르는 크기, 샘플링, EXIF 방향, 포맷, 비파괴 규칙과 그 규칙을 소유한 소스 파일을 함께 기록합니다.

## 목차

- [1. 커스텀 심벌](#1-커스텀-심벌)
- [2. 첨부 일기 사진](#2-첨부-일기-사진)
  - [2.1 첨부 시점 (`downSamplingImage`)](#21-첨부-시점-downsamplingimage)
  - [2.2 편집기 보기 화면의 자르기 (자유 · 1:1 · 4:3 · 16:9)](#22-편집기-보기-화면의-자르기-자유--11--43--169)
- [3. 두 경로가 함께 쓰는 포맷과 규칙](#3-두-경로가-함께-쓰는-포맷과-규칙)

## 1. 커스텀 심벌

| 규칙 | 값 | 소스 |
| --- | --- | --- |
| 자르기 대화상자 | 고정 **1:1** 정사각형 자르기(둥근 정사각형 미리보기, 모서리 반지름은 뷰포트의 10%, 바깥 스크림 0.56). **자유(`FREE`) 모드는 없고**, 정사각형 안에서 1x~4x 사이로 끌고 두 손가락으로 확대합니다(`MIN_ZOOM = 1f`, `MAX_ZOOM = 4f`). | `app/src/main/java/me/blog/korn123/easydiary/presentation/symbol/components/CustomSymbolCropDialog.kt`, `app/src/main/java/me/blog/korn123/easydiary/domain/model/CustomSymbolPhotoCrop.kt` |
| 자르기 원본 디코드 | 긴 변 **`SOURCE_MAX_SIZE = 2048`**(`CustomSymbolPhotoCrop.SOURCE_MAX_SIZE`). 편집기는 고른 파일을 이 한도로 디코드하고, 저장소는 자르기 전에 파일을 이 크기로 샘플링합니다(`cropSampleSizeFor`, `scaleToFit`). | `app/src/main/java/me/blog/korn123/easydiary/presentation/symbol/CustomSymbolEditorViewModel.kt` (`decodeBitmap(copied, CustomSymbolPhotoCrop.SOURCE_MAX_SIZE)`), `app/src/main/java/me/blog/korn123/easydiary/data/repository/CustomSymbolRepositoryImpl.kt` (`decodeSymbolBitmap`), `CustomSymbolPhotoCrop.kt` |
| 저장 심벌 크기 | **512×512 px** — `CustomSymbolPhotoCrop.OUTPUT_SIZE = 512`, `CustomSymbolRepositoryImpl.SYMBOL_IMAGE_MAX_SIZE = 512`. `2048 / 4 = 512`이라 4배 확대한 자르기도 원본 픽셀 512px을 그대로 갖습니다. 고른 정사각형은 `cropRect()`로 잘라 `Bitmap.cropToSymbolSquare()`가 `OUTPUT_SIZE`로 맞추며, 자르기 변환이 없는 기존 경로는 가운데를 잘라 `SYMBOL_IMAGE_MAX_SIZE` 이하로 맞춥니다. | `CustomSymbolPhotoCrop.kt`, `app/src/main/java/me/blog/korn123/easydiary/extensions/Bitmap.kt` (`cropToSymbolSquare`), `CustomSymbolRepositoryImpl.kt` (`SYMBOL_IMAGE_MAX_SIZE`, `decodeSymbolBitmap`) |
| EXIF 방향 | EXIF 방향 값 8종(뒤집기 4종 포함)을 자르기 **전에** 모두 적용해, 옆으로 누운 카메라 사진도 올바른 축으로 자르고 바로 선 채로 저장합니다. | `app/src/main/java/me/blog/korn123/easydiary/extensions/Bitmap.kt` (`applyExifOrientation`), `CustomSymbolRepositoryImpl.kt` (`decodeSymbolBitmap`) |
| 포맷 | GIF가 아닌 사진은 **PNG**로 `SYMBOL_IMAGE_QUALITY = 100`으로 씁니다. 로고·그림·스티커의 투명도가 유지됩니다. `USER_CUSTOM_SYMBOL_DIRECTORY`(`/AAFactory/EasyDiary/CustomSymbols/`)에 `<sequence>-<uuid>.png`로 저장합니다. | `CustomSymbolRepositoryImpl.kt` (`writePngSymbol`, `SYMBOL_IMAGE_QUALITY`) |
| GIF | 첫 6바이트가 `GIF87a` 또는 `GIF89a`인 파일(`CustomSymbolImageFile.isGif`)은 **자르지 않습니다**. 자르기 대화상자를 건너뛰고 저장소가 GIF를 바이트 그대로 `<sequence>-<uuid>.gif`로 복사해 움직임을 유지합니다. | `app/src/main/java/me/blog/korn123/easydiary/utils/CustomSymbolImageFile.kt`, `CustomSymbolEditorViewModel.kt` (`CustomSymbolImageFile.isGif`), `CustomSymbolRepositoryImpl.kt` (`writeGifSymbol`) |
| 디코드 실패 | 메모리 부족 등으로 디코드하지 못하면 `null`을 돌려주고, 앱이 종료되지 않도록 편집기에서 사진 실패로 알립니다. | `CustomSymbolRepositoryImpl.kt` (`decodeSymbolBitmap`), `CustomSymbolEditorViewModel.kt` |

## 2. 첨부 일기 사진

첨부 사진은 앱 데이터 디렉터리의 `DIARY_PHOTO_DIRECTORY`(`/AAFactory/EasyDiary/Photos/`)에 확장자 없는 임의 UUID 이름(`getApplicationDataDirectory(context) + DIARY_PHOTO_DIRECTORY + UUID.randomUUID()`)으로 저장되고, `PhotoUri`가 `FILE_URI_PREFIX`(`file:/`) + 절대 경로와 MIME 타입으로 가리킵니다. 다른 첨부 사진과 같은 사진 폴더에 있어 일기 보기, 백업, ZIP 내보내기, Google Drive 백업, 갤러리가 그대로 읽습니다.

### 2.1 첨부 시점 (`downSamplingImage`)

소스: `app/src/main/java/me/blog/korn123/easydiary/utils/EasyDiaryUtils.kt`(주로 `downSamplingImage`, `writeDownSampledImage`, `decodeDownSampled`, `hasTransparentPixel`), 호출처 `BaseDiaryEditingActivity.attachPhotos()`.

| 규칙 | 값 |
| --- | --- |
| GIF | Content resolver의 MIME 타입이 `image/gif`이면 파일을 그대로 복사(`copyInto`)합니다. 디코드하지 않아 프레임이 유지됩니다. |
| 임시 복사 | Content URI는 먼저 임시 파일(`UUID.tmp`)로 복사하고 디코드 뒤 `finally`에서 지웁니다. |
| 샘플링 | `inSampleSize`는 `PdfExportUtils.calculateInSampleSize(width, height, PHOTO_MAX_WIDTH = 612, PHOTO_MAX_HEIGHT = 816)`이 주는 2의 거듭제곱 — 양쪽 변이 모두 612×816 이상으로 남는 가장 큰 값입니다. 샘플링 목표일 뿐 디코드 뒤에 다시 크기를 줄이지 않으므로, 4000×3000 사진은 2000×1500으로 저장됩니다. |
| 메모리 부족 | 디코드는 `PHOTO_DECODE_ATTEMPTS = 3`번까지 `OutOfMemoryError`마다 해상도를 절반으로(`inSampleSize` 두 배) 낮춰 다시 시도합니다. 그래도 들어가지 않으면 `IOException`으로 실패하고 사진 항목을 남기지 않습니다. |
| EXIF 방향 | 인코드 전에 `Bitmap.applyExifOrientation(sourceFile.absolutePath)`를 적용해 저장 파일이 바로 서게 합니다. |
| 포맷 | 디코드가 `hasAlpha()`이고 바로 선 비트맵에 `hasTransparentPixel()`이 참일 때만 PNG, 아니면 JPEG `PHOTO_QUALITY = 70`. PNG는 투명도를 지키고, 불투명 PNG는 크기를 불리지 않도록 JPEG로 씁니다(JPEG에는 알파 채널이 없습니다). |
| 실패 | 반쯤 쓴 대상 파일은 오류를 전파하기 전에 지웁니다. |

### 2.2 편집기 보기 화면의 자르기 (자유 · 1:1 · 4:3 · 16:9)

소스: `app/src/main/java/me/blog/korn123/easydiary/presentation/photoviewer/`(`PhotoViewPagerActivity.kt`, `PhotoViewPagerViewModel.kt`, `PhotoViewerExtras.kt`, `components/PhotoViewPagerScreen.kt`, `components/AttachedPhotoCropDialog.kt`), `app/src/main/java/me/blog/korn123/easydiary/domain/model/AttachedPhotoCrop.kt`, `app/src/main/java/me/blog/korn123/easydiary/utils/AttachedPhotoCropper.kt`, `app/src/main/java/me/blog/korn123/easydiary/activities/BaseDiaryEditingActivity.kt`.

| 규칙 | 값 |
| --- | --- |
| 자르기 버튼이 나오는 곳 | 편집기의 전체 화면 보기(`BaseDiaryEditingActivity.openPhotoDetailView()`)가 `PhotoViewerExtras.putPhotos(..., allowCrop = true)`(`DIARY_ATTACH_PHOTO_ALLOW_CROP`)로 `PhotoViewPagerActivity`를 엽니다. `PhotoViewPagerScreen`은 `allowCrop`이 참일 때만 상단 앱 바에 자르기 아이콘(`Icons.Default.Crop`)을 보여 줍니다. `DiaryReadingActivity`에서 여는 읽기 전용 보기는 이 플래그를 세우지 않아 자르기 동작이 없습니다. |
| 비율 모드 | `AttachedPhotoCrop.kt`의 `PhotoCropAspect`: **자유(`FREE`)**, **1:1(`SQUARE`)**, **4:3(`RATIO_4_3`)**, **16:9(`RATIO_16_9`)**. 자유는 네 모서리를 끌어 크기를 바꾸고 상자 안을 끌어 옮기며, 고정 비율은 반대쪽 모서리를 고정한 채 픽셀 비율을 지키며 모서리를 끕니다. `초기화`는 현재 모드의 가운데 최대 상자와 회전 0°로 되돌리고, `취소`는 사진을 바꾸지 않고 닫으며, `적용`은 자른 결과를 저장합니다. |
| 90° 회전 | 자르기 대화상자 제목 바의 회전 아이콘(`ic_rotate`)이 탭할 때마다 사진을 **시계 방향 90°**씩 돌립니다(`0° → 90° → 180° → 270° → 0°`, `AttachedPhotoCrop.nextRotation()`). 회전할 때마다 자르기 상자는 돌아간 사진의 현재 비율 가운데 기본 상자로 초기화되어(`AttachedPhotoCrop.fitRotatedAspectRect()`) 항상 그림 안에 남습니다. 미리보기는 `AttachedPhotoCropper.rotate()`로 돌리고, `cropAndSave()`는 전체 해상도 바로 선 디코드를 같은 호출로 돌린 뒤 그 사진에서 `toPixelRect()`를 잽니다. `rotatedWidth()` / `rotatedHeight()`는 90°/270°에서만 가로·세로를 맞바꿉니다. | `AttachedPhotoCropDialog.kt`, `AttachedPhotoCrop.kt`, `AttachedPhotoCropper.kt` |
| 자르기 계산 | Android 의존성이 없는 순수 Kotlin `AttachedPhotoCrop`(`domain/model/AttachedPhotoCrop.kt`): 정규화 사각형(가로·세로 0..1), `clamp()`(0..1 안, 양쪽 변 최소 `MIN_SIZE = 0.05`), `fitAspectRect()`(가운데 최대 상자), `fitRotatedAspectRect()`, `translate()`, `resizeFree()`, `resizeAspectLocked()`(비율은 `normalizedRatio() = 픽셀 비율 × sourceHeight / sourceWidth`), `toPixelRect()`(반올림하고 그림 안 1px 이상으로 제한), 그리고 회전 규칙 `normalizeRotation()`, `nextRotation()`, `rotationSwapsAxes()`, `rotatedWidth()`, `rotatedHeight()`. 단위 테스트: `app/src/test/java/me/blog/korn123/easydiary/domain/model/AttachedPhotoCropTest.kt`. |
| 캔버스 클리핑 | 자르기 캔버스는 대화상자 안에서 항상 `.clipToBounds()`를 적용해, 사진·테두리·모서리 괄호가 제목 바, 비율 칩, 동작 행 위로 그려지지 않습니다(`AttachedPhotoCropDialog.kt`). |
| 미리보기 | `AttachedPhotoCropper.decodePreviewUpright()`가 저장된 사진을 바로 선 채(EXIF 적용) 긴 변이 `PREVIEW_MAX_SIZE = 2048` 이하로 디코드해 대화상자에 그리기만 합니다. 비율 계산에는 `readUprightSize()`가 주는 원본 바로 선 크기를 씁니다. 대화상자는 `AttachedPhotoCropper.rotate(source, rotationDegrees)`로 미리보기를 돌리고 돌아간 크기에서 자르기 상자를 재므로 미리보기와 저장 결과가 같습니다. |
| 저장 해상도 | **자른 영역의 전체 해상도** — 256/512로 줄이지 않습니다. `AttachedPhotoCropper.cropAndSave()`가 원본을 바로 선 채 `inSampleSize = 1`로 디코드하고, 고른 90° 단계만큼 `AttachedPhotoCropper.rotate()`로 시계 방향 회전한 뒤(사분 회전도 절반 해상도 재시도를 함께 씁니다) 그 비트맵에서 `AttachedPhotoCrop.toPixelRect(width, height, crop)`로 잘라 냅니다. `OutOfMemoryError`일 때만 해상도를 절반으로 낮춰 `FULL_DECODE_ATTEMPTS = 3`번까지 다시 시도하며, 비율과 같은 정규화 자르기 영역을 유지합니다. |
| EXIF 방향 | 바로 선 디코드가 자르기 전에 `Bitmap.applyExifOrientation`을 적용하므로, 잘린 결과가 미리보기와 같고 새로 첨부한 사진과 같은 방향을 가집니다. |
| 포맷 | 첨부 시점과 같은 규칙: 전체 디코드가 `hasAlpha()`이고 잘린 비트맵에 `hasTransparentPixel()`이 참이면 PNG, 아니면 JPEG `EasyDiaryUtils.PHOTO_QUALITY`(`70`). `cropAndSave()`는 쓴 파일의 MIME 타입(`image/png` 또는 `image/jpeg`)을 돌려줍니다. |
| GIF | `mimeType`이 `image/gif`이거나 파일이 `GIF87a`/`GIF89a`로 시작하면(`AttachedPhotoCropper.isGif` → `CustomSymbolImageFile.isGif`) **토스트로 막고**(`photo_crop_gif_unsupported`) 자르기 대화상자를 열지 않아 움직임을 지킵니다. |
| 비파괴 저장 | 자른 결과는 기존 사진 폴더의 **새 파일**(`getApplicationDataDirectory + DIARY_PHOTO_DIRECTORY + UUID.randomUUID()`)로 씁니다. 자르기는 원본 파일을 덮어쓰거나 지우지 않으므로, 일기 편집을 취소해도 저장된 일기와 원본 사진이 그대로 남습니다. 쓰기에 실패하면 반쯤 쓴 새 파일을 지웁니다. |
| 편집기로 되돌리기 | 보기 화면 ViewModel이 `photoUris[index]`를 바로 바꿔 자른 사진이 즉시 보이고 한 보기 세션에서 여러 장을 자를 수 있습니다. 보기 화면이 닫힐 때 `PhotoViewPagerActivity.finish()`가 `PhotoViewerExtras.putCropEdits(...)`(`DIARY_ATTACH_PHOTO_CROPPED_INDEXES` / `_URIS` / `_MIME_TYPES`)로 `RESULT_OK`를 돌려줍니다. `BaseDiaryEditingActivity.applyPhotoCropResult()`가 넘겨받은(초안) 위치를 `photoUris.indices.filter { it !in removeIndexes }`로 실제 `photoUris` 위치에 되돌려 항목을 바꾸고, `photoContainer`의 같은 초안 위치 썸네일 `ImageView`를 교체한 뒤 `onEditorStateChanged()`를 불러 초안 자동 저장이 자른 경로를 갖게 합니다. |

## 3. 두 경로가 함께 쓰는 포맷과 규칙

- **GIF 판별**은 파일 이름이나 MIME 타입만이 아니라 파일 바이트(`GIF87a` / `GIF89a`)로 합니다. 커스텀 심벌 경로와 첨부 사진 자르기 경로가 모두 `CustomSymbolImageFile.isGif` 한 곳에 묻습니다.
- **EXIF 방향**은 세 경로(심벌 디코드, 첨부 시점 다운샘플, 보기 화면 자르기) 모두 자르기·인코드 전에 `Bitmap.applyExifOrientation`(`app/src/main/java/me/blog/korn123/easydiary/extensions/Bitmap.kt`)으로 적용합니다.
- **투명도**는 픽셀이 실제로 알파를 가질 때(`hasAlpha() && hasTransparentPixel()`)만 PNG로 지킵니다. 불투명 PNG와 카메라 JPEG는 JPEG `EasyDiaryUtils.PHOTO_QUALITY = 70`으로 저장합니다(커스텀 심벌은 항상 PNG 품질 100).
- **단위 테스트**: `AttachedPhotoCropTest`와 `CustomSymbolPhotoCropTest`는 JVM에서 실행합니다(`./gradlew test`). `FOSS Release CI` 워크플로(`./gradlew assembleFossRelease -PciBuild=true`)는 FOSS 릴리스 빌드만 컴파일하며 JVM 단위 테스트는 돌리지 않습니다.
