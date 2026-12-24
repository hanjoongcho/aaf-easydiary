# Image Processing Rules

**English** · [한국어](image-processing.ko.md)

This document is the source of truth (SSOT) for how the app processes pictures: the images stored as **custom symbols** and the **attached diary photos** (attaching, cropping and 90° rotation). It records the sizes, sampling, EXIF orientation, format and non-destructive rules each path follows, together with the source file that owns each rule.

## Contents

- [1. Custom Symbols](#1-custom-symbols)
- [2. Attached Diary Photos](#2-attached-diary-photos)
  - [2.1 Attach-time (`downSamplingImage`)](#21-attach-time-downsamplingimage)
  - [2.2 Editor viewer crop (자유 · 1:1 · 4:3 · 16:9)](#22-editor-viewer-crop-자유--11--43--169)
- [3. Formats and Rules Shared by Both Paths](#3-formats-and-rules-shared-by-both-paths)

## 1. Custom Symbols

| Rule | Value | Source |
| --- | --- | --- |
| Crop dialog | Fixed **1:1** square crop (rounded-square preview, corner radius 10% of the viewport, outside scrim 0.56). There is **no free (`자유`) mode**: the picture is dragged and pinched between 1x and 4x inside the square (`MIN_ZOOM = 1f`, `MAX_ZOOM = 4f`). | `app/src/main/java/me/blog/korn123/easydiary/presentation/symbol/components/CustomSymbolCropDialog.kt`, `app/src/main/java/me/blog/korn123/easydiary/domain/model/CustomSymbolPhotoCrop.kt` |
| Crop source decode | Longest side **`SOURCE_MAX_SIZE = 2048`** (`CustomSymbolPhotoCrop.SOURCE_MAX_SIZE`). The editor decodes the picked file at that bound and the repository samples the file to it before cropping (`cropSampleSizeFor`, `scaleToFit`). | `app/src/main/java/me/blog/korn123/easydiary/presentation/symbol/CustomSymbolEditorViewModel.kt` (`decodeBitmap(copied, CustomSymbolPhotoCrop.SOURCE_MAX_SIZE)`), `app/src/main/java/me/blog/korn123/easydiary/data/repository/CustomSymbolRepositoryImpl.kt` (`decodeSymbolBitmap`), `CustomSymbolPhotoCrop.kt` |
| Saved symbol size | **512×512 px** — `CustomSymbolPhotoCrop.OUTPUT_SIZE = 512` and `CustomSymbolRepositoryImpl.SYMBOL_IMAGE_MAX_SIZE = 512`. `2048 / 4 = 512`, so even a 4x zoomed crop still holds 512 native pixels. The chosen square is cut by `cropRect()` and scaled to `OUTPUT_SIZE` by `Bitmap.cropToSymbolSquare()`; the legacy path without a crop transform centre-crops and scales to at most `SYMBOL_IMAGE_MAX_SIZE`. | `CustomSymbolPhotoCrop.kt`, `app/src/main/java/me/blog/korn123/easydiary/extensions/Bitmap.kt` (`cropToSymbolSquare`), `CustomSymbolRepositoryImpl.kt` (`SYMBOL_IMAGE_MAX_SIZE`, `decodeSymbolBitmap`) |
| EXIF orientation | All eight EXIF orientation values (the four flips included) are applied **before** the crop, so a sideways camera photo is cropped on the right axis and stored upright. | `app/src/main/java/me/blog/korn123/easydiary/extensions/Bitmap.kt` (`applyExifOrientation`), `CustomSymbolRepositoryImpl.kt` (`decodeSymbolBitmap`) |
| Format | Non-GIF pictures are written as **PNG** at `SYMBOL_IMAGE_QUALITY = 100`, which keeps the transparency of logos, drawings and stickers. Stored as `<sequence>-<uuid>.png` in `USER_CUSTOM_SYMBOL_DIRECTORY` (`/AAFactory/EasyDiary/CustomSymbols/`). | `CustomSymbolRepositoryImpl.kt` (`writePngSymbol`, `SYMBOL_IMAGE_QUALITY`) |
| GIF | A file whose first six bytes are `GIF87a` or `GIF89a` (`CustomSymbolImageFile.isGif`) is **not cropped**: the crop dialog is skipped and the repository copies the GIF byte for byte to `<sequence>-<uuid>.gif`, so the animation stays intact. | `app/src/main/java/me/blog/korn123/easydiary/utils/CustomSymbolImageFile.kt`, `CustomSymbolEditorViewModel.kt` (`CustomSymbolImageFile.isGif`), `CustomSymbolRepositoryImpl.kt` (`writeGifSymbol`) |
| Decode failure | A decode that runs out of memory (or any decode error) returns `null` and the editor reports the picture as failed instead of crashing. | `CustomSymbolRepositoryImpl.kt` (`decodeSymbolBitmap`), `CustomSymbolEditorViewModel.kt` |

## 2. Attached Diary Photos

Attached photos live in `DIARY_PHOTO_DIRECTORY` (`/AAFactory/EasyDiary/Photos/`) under the application data directory, named with a random UUID without an extension (`getApplicationDataDirectory(context) + DIARY_PHOTO_DIRECTORY + UUID.randomUUID()`), and are referenced by `PhotoUri` as `FILE_URI_PREFIX` (`file:/`) + absolute path plus the mime type. Because the files sit in the same photo directory as every other attachment, the diary reader, backups, ZIP export, Google Drive backup and gallery pick them up unchanged.

### 2.1 Attach-time (`downSamplingImage`)

Source: `app/src/main/java/me/blog/korn123/easydiary/utils/EasyDiaryUtils.kt` (mostly `downSamplingImage`, `writeDownSampledImage`, `decodeDownSampled`, `hasTransparentPixel`), called from `BaseDiaryEditingActivity.attachPhotos()`.

| Rule | Value |
| --- | --- |
| GIF | When the content resolver mime type is `image/gif` the file is copied as it is (`copyInto`); it is never decoded, so its frames survive. |
| Temporary copy | A content URI is first copied to a temporary file (`UUID.tmp`), removed in `finally` after decoding. |
| Sampling | `inSampleSize` is the power-of-two from `PdfExportUtils.calculateInSampleSize(width, height, PHOTO_MAX_WIDTH = 612, PHOTO_MAX_HEIGHT = 816)`: the largest power of two that keeps both sides at or above 612×816. It is a sampling target only — the decoded bitmap is **not** scaled afterwards, so a 4000×3000 photo is stored at 2000×1500. |
| Out of memory | The decode is retried up to `PHOTO_DECODE_ATTEMPTS = 3` times, halving the resolution (doubling `inSampleSize`) on each `OutOfMemoryError`; a picture that still does not fit raises `IOException` and no photo entry is kept. |
| EXIF orientation | `Bitmap.applyExifOrientation(sourceFile.absolutePath)` is applied to the decoded pixels before encoding, so the stored file is upright. |
| Format | PNG when the decode `hasAlpha()` **and** the upright bitmap `hasTransparentPixel()`; otherwise JPEG at `PHOTO_QUALITY = 70`. PNG keeps transparency; an opaque PNG is written as JPEG so it does not bloat, and JPEG has no alpha channel. |
| Failure | A half-written destination file is deleted before the error propagates. |

### 2.2 Editor viewer crop (자유 · 1:1 · 4:3 · 16:9)

Source: `app/src/main/java/me/blog/korn123/easydiary/presentation/photoviewer/` (`PhotoViewPagerActivity.kt`, `PhotoViewPagerViewModel.kt`, `PhotoViewerExtras.kt`, `components/PhotoViewPagerScreen.kt`, `components/AttachedPhotoCropDialog.kt`), `app/src/main/java/me/blog/korn123/easydiary/domain/model/AttachedPhotoCrop.kt`, `app/src/main/java/me/blog/korn123/easydiary/utils/AttachedPhotoCropper.kt`, `app/src/main/java/me/blog/korn123/easydiary/activities/BaseDiaryEditingActivity.kt`.

| Rule | Value |
| --- | --- |
| Where the crop action appears | The editor's full-size viewer (`BaseDiaryEditingActivity.openPhotoDetailView()`) launches `PhotoViewPagerActivity` with `PhotoViewerExtras.putPhotos(..., allowCrop = true)` (`DIARY_ATTACH_PHOTO_ALLOW_CROP`). `PhotoViewPagerScreen` shows the crop icon (`Icons.Default.Crop`) in the top app bar **only** when `allowCrop` is true. The read-only viewer opened from `DiaryReadingActivity` never sets the flag, so it has no crop action. |
| Aspect modes | `PhotoCropAspect` in `AttachedPhotoCrop.kt`: **자유 (`FREE`)**, **1:1 (`SQUARE`)**, **4:3 (`RATIO_4_3`)**, **16:9 (`RATIO_16_9`)**. Free drags the four corners and moves the box from inside; a fixed ratio drags a corner with the opposite corner fixed and the pixel ratio locked. `초기화` resets the box to the centred maximal box of the current mode and the rotation to 0°, `취소` closes the dialog without changing the photo, `적용` saves the crop. |
| 90° rotation | The rotate icon (`ic_rotate`) in the crop dialog's title bar turns the picture **90° clockwise per tap** (`0° → 90° → 180° → 270° → 0°`, `AttachedPhotoCrop.nextRotation()`). Each tap resets the crop box to the centred default of the current ratio on the turned picture (`AttachedPhotoCrop.fitRotatedAspectRect()`), so it always stays inside it. The preview is turned with `AttachedPhotoCropper.rotate()`, and `cropAndSave()` turns the full resolution upright decode with the same call before measuring `toPixelRect()` on the turned picture; `rotatedWidth()` / `rotatedHeight()` swap width and height at 90°/270° only. | `AttachedPhotoCropDialog.kt`, `AttachedPhotoCrop.kt`, `AttachedPhotoCropper.kt` |
| Crop arithmetic | Pure Kotlin `AttachedPhotoCrop` in `domain/model/AttachedPhotoCrop.kt`, no Android dependency: normalized rectangle (0..1 of width and height), `clamp()` (inside 0..1, both sides at least `MIN_SIZE = 0.05`), `fitAspectRect()` (centred maximal box), `fitRotatedAspectRect()`, `translate()`, `resizeFree()`, `resizeAspectLocked()` with `normalizedRatio() = pixelRatio × sourceHeight / sourceWidth`, `toPixelRect()` (rounded and clamped to at least 1 px inside the picture), and the rotation rules `normalizeRotation()`, `nextRotation()`, `rotationSwapsAxes()`, `rotatedWidth()`, `rotatedHeight()`. Unit tests: `app/src/test/java/me/blog/korn123/easydiary/domain/model/AttachedPhotoCropTest.kt`. |
| Canvas clipping | The crop canvas always applies `.clipToBounds()` inside the dialog, so the picture, border and corner brackets never draw over the title bar, aspect chips or action row (`AttachedPhotoCropDialog.kt`). |
| Preview | `AttachedPhotoCropper.decodePreviewUpright()` decodes the stored photo upright (EXIF applied) with its longest side at most `PREVIEW_MAX_SIZE = 2048` for drawing in the dialog only. `readUprightSize()` gives the full upright dimensions used by the ratio math. The dialog turns the preview with `AttachedPhotoCropper.rotate(source, rotationDegrees)` and measures the crop box on the turned size, so the preview matches the saved picture. |
| Saved resolution | **Full cropped resolution** — no 256/512 downscale: `AttachedPhotoCropper.cropAndSave()` decodes the upright source at `inSampleSize = 1`, turns it clockwise by the chosen 90° step with `AttachedPhotoCropper.rotate()` (a quarter turn shares the half-resolution OOM retry), and cuts `AttachedPhotoCrop.toPixelRect(width, height, crop)` from the turned bitmap. Only on `OutOfMemoryError` is the decode retried at half resolution (up to `FULL_DECODE_ATTEMPTS = 3`), keeping the aspect ratio and the same normalized crop. |
| EXIF orientation | The upright decode uses `Bitmap.applyExifOrientation` before the crop, so the cut matches the preview and the result carries the same orientation as a newly attached photo. |
| Format | Same rule as attach-time: PNG when the full decode `hasAlpha()` **and** the cropped bitmap `hasTransparentPixel()`, otherwise JPEG at `EasyDiaryUtils.PHOTO_QUALITY` (`70`). `cropAndSave()` returns the mime type of the file it wrote (`image/png` or `image/jpeg`). |
| GIF | A photo whose `mimeType` is `image/gif` or whose file starts with `GIF87a`/`GIF89a` (`AttachedPhotoCropper.isGif` → `CustomSymbolImageFile.isGif`) is **blocked with a toast** (`photo_crop_gif_unsupported`) and the crop dialog does not open, so the animation is preserved. |
| Non-destructive save | The crop is written to a **new file** in the existing photo directory (`getApplicationDataDirectory + DIARY_PHOTO_DIRECTORY + UUID.randomUUID()`). The original file is never overwritten or deleted by the crop, so canceling the diary edit leaves the stored diary and its photo untouched. A failed write deletes the partial new file. |
| Round-trip to the editor | The viewer's ViewModel updates `photoUris[index]` immediately, so the cropped photo shows at once and several photos can be cropped in one viewer session. When the viewer finishes, `PhotoViewPagerActivity.finish()` returns `RESULT_OK` with `PhotoViewerExtras.putCropEdits(...)` (`DIARY_ATTACH_PHOTO_CROPPED_INDEXES` / `_URIS` / `_MIME_TYPES`). `BaseDiaryEditingActivity.applyPhotoCropResult()` maps the handed-over (draft) index back through `photoUris.indices.filter { it !in removeIndexes }` to the real index in `photoUris`, replaces the entry, swaps the thumbnail `ImageView` at that draft position in `photoContainer`, and calls `onEditorStateChanged()` so the draft autosave stores the cropped path. |

## 3. Formats and Rules Shared by Both Paths

- **GIF detection** is read from the file bytes (`GIF87a` / `GIF89a`), not from a file name or mime type alone: `CustomSymbolImageFile.isGif` is the one place both the custom symbol path and the attached photo crop ask.
- **EXIF orientation** is applied by `Bitmap.applyExifOrientation` (`app/src/main/java/me/blog/korn123/easydiary/extensions/Bitmap.kt`) before any crop or encode in all three paths (symbol decode, attach-time downsample, viewer crop).
- **Transparency** is preserved as PNG only when the pixels actually carry alpha (`hasAlpha() && hasTransparentPixel()`); opaque PNGs and camera JPEGs are stored as JPEG at `EasyDiaryUtils.PHOTO_QUALITY = 70` (custom symbols are always PNG at quality 100).
- **Unit tests**: `AttachedPhotoCropTest` and `CustomSymbolPhotoCropTest` run on the JVM (`./gradlew test`). The `FOSS Release CI` workflow (`./gradlew assembleFossRelease -PciBuild=true`) compiles the FOSS release build only and does not run JVM unit tests.
