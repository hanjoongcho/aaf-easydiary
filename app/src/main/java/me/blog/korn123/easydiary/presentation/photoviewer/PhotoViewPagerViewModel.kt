package me.blog.korn123.easydiary.presentation.photoviewer

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.domain.model.NormalizedCropRect
import me.blog.korn123.easydiary.domain.model.PhotoUri
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import me.blog.korn123.easydiary.helper.DIARY_PHOTO_DIRECTORY
import me.blog.korn123.easydiary.helper.FILE_URI_PREFIX
import me.blog.korn123.easydiary.helper.MIME_TYPE_GIF
import me.blog.korn123.easydiary.utils.AttachedPhotoCropper
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.io.File
import java.util.UUID
import javax.inject.Inject

/**
 * The picture the crop dialog works on: the upright preview drawn on screen and the upright size of the full
 * resolution source the crop is cut from.
 *
 * [index] is the position in [PhotoViewPagerUiState.photoUris] the crop belongs to.
 */
data class PhotoCropSession(
    val index: Int,
    val preview: Bitmap,
    val sourceWidth: Int,
    val sourceHeight: Int,
)

/** Why the crop dialog cannot open for a photo: an animated GIF, or a picture that cannot be read. */
enum class PhotoCropUnavailable {
    GIF,
    UNREADABLE,
}

data class PhotoViewPagerUiState(
    val photoUris: List<PhotoUri> = emptyList(),
    val isEncrypt: Boolean = false,
    val initialPosition: Int = 0,
    val isLoading: Boolean = true,
    val cropSession: PhotoCropSession? = null,
    val isApplyingCrop: Boolean = false,
)

@HiltViewModel
class PhotoViewPagerViewModel
    @Inject
    constructor(
        application: Application,
        private val diaryRepository: DiaryRepository,
    ) : AndroidViewModel(application) {
        private val _uiState = MutableStateFlow(PhotoViewPagerUiState())
        val uiState: StateFlow<PhotoViewPagerUiState> = _uiState.asStateFlow()

        /** Whether a route was already applied; a recreated activity must not wipe the crops made in the viewer. */
        private var initialized: Boolean = false

        /** The photos the viewer was handed, before any crop; the result is the difference to [uiState]. */
        private var originalPhotoUris: List<PhotoUri> = emptyList()

        /**
         * Shows the photos of the stored diary [diarySequence], which is what the reading screen opens the screen for.
         *
         * The photos of an encrypted diary are replaced by their encryption policy, so the screen keeps showing that
         * the diary has to be decrypted before its pictures can be seen.
         */
        fun initData(
            diarySequence: Long,
            initialPosition: Int,
        ) {
            if (initialized) return
            initialized = true
            _uiState.update { it.copy(initialPosition = initialPosition, isLoading = true) }
            loadDiary(diarySequence)
        }

        /**
         * Shows [photoUris], the photos an editor holds (issue #417), with no database read: they are not stored yet,
         * and the ones whose removal is still pending are not part of them.
         *
         * They are drawn as they are. A diary has to be unlocked before its editor opens
         * (`DiaryReadingActivity.startEditing()` hands the password over), and the editor already shows these photos
         * as thumbnails, so there is nothing left for the encryption policy of the reading screen to hide.
         */
        fun initData(
            photoUris: List<PhotoUri>,
            initialPosition: Int,
        ) {
            if (initialized) return
            initialized = true
            originalPhotoUris = photoUris
            _uiState.update {
                it.copy(
                    photoUris = photoUris,
                    isEncrypt = false,
                    initialPosition = initialPosition,
                    isLoading = false,
                )
            }
        }

        /**
         * Opens the crop dialog on the photo at [index]: decodes its upright preview on the IO dispatcher and keeps the
         * full resolution size for the crop arithmetic.
         *
         * A GIF is refused before anything is decoded so its animation is preserved, and a picture that cannot be read
         * is reported the same way instead of leaving the dialog stuck on an empty preview.
         */
        fun startCrop(
            index: Int,
            onUnavailable: (PhotoCropUnavailable) -> Unit,
        ) {
            val state = _uiState.value
            if (state.cropSession != null || state.isApplyingCrop) return
            val photo = state.photoUris.getOrNull(index) ?: return
            val sourceFile = photoFile(photo)
            viewModelScope.launch {
                val outcome =
                    withContext(Dispatchers.IO) {
                        when {
                            !sourceFile.isFile -> CropPrepareOutcome.Unavailable
                            photo.mimeType == MIME_TYPE_GIF || AttachedPhotoCropper.isGif(sourceFile) ->
                                CropPrepareOutcome.Gif
                            else -> {
                                try {
                                    val size = AttachedPhotoCropper.readUprightSize(sourceFile)
                                    if (size == null) {
                                        CropPrepareOutcome.Unavailable
                                    } else {
                                        val preview = AttachedPhotoCropper.decodePreviewUpright(sourceFile)
                                        CropPrepareOutcome.Ready(PhotoCropSession(index, preview, size.first, size.second))
                                    }
                                } catch (e: kotlinx.coroutines.CancellationException) {
                                    throw e
                                } catch (e: Throwable) {
                                    CropPrepareOutcome.Unavailable
                                }
                            }
                        }
                    }
                when (outcome) {
                    is CropPrepareOutcome.Ready -> _uiState.update { it.copy(cropSession = outcome.session) }
                    CropPrepareOutcome.Gif -> onUnavailable(PhotoCropUnavailable.GIF)
                    CropPrepareOutcome.Unavailable -> onUnavailable(PhotoCropUnavailable.UNREADABLE)
                }
            }
        }

        /** Closes the crop dialog without changing the photo. */
        fun cancelCrop() {
            _uiState.update { it.copy(cropSession = null, isApplyingCrop = false) }
        }

        /**
         * Turns the full resolution photo of the open crop session clockwise by [rotationDegrees], cuts [crop]
         * (normalized on the turned picture) out of it, writes the result to a new diary photo file and shows it in
         * the viewer right away.
         *
         * The original file is left untouched: canceling the diary edit never loses the photo. The new path replaces
         * the photo in [PhotoViewPagerUiState.photoUris] so the viewer shows the cropped picture at once, and
         * [cropEdits] reports it to the editor when the viewer closes.
         *
         * [onResult] is called on the main thread with whether the crop was saved.
         */
        fun applyCrop(
            crop: NormalizedCropRect,
            rotationDegrees: Int,
            onResult: (Boolean) -> Unit,
        ) {
            val state = _uiState.value
            val session = state.cropSession ?: return
            if (state.isApplyingCrop) return
            val photo = state.photoUris.getOrNull(session.index) ?: return
            val sourceFile = photoFile(photo)
            val dimension = session
            viewModelScope.launch {
                _uiState.update { it.copy(isApplyingCrop = true) }
                val app = getApplication<Application>()
                val destFile =
                    File(
                        EasyDiaryUtils.getApplicationDataDirectory(app) +
                            DIARY_PHOTO_DIRECTORY +
                            UUID.randomUUID().toString(),
                    )
                val saved =
                    withContext(Dispatchers.IO) {
                        try {
                            val mimeType = AttachedPhotoCropper.cropAndSave(sourceFile, destFile, crop, rotationDegrees)
                            PhotoUri(photoUri = FILE_URI_PREFIX + destFile.absolutePath, mimeType = mimeType)
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            destFile.delete()
                            throw e
                        } catch (e: Throwable) {
                            destFile.delete()
                            null
                        }
                    }
                if (saved != null) {
                    _uiState.update { current ->
                        val updated = current.photoUris.toMutableList()
                        if (dimension.index in updated.indices) updated[dimension.index] = saved
                        current.copy(photoUris = updated, cropSession = null, isApplyingCrop = false)
                    }
                    onResult(true)
                } else {
                    _uiState.update { it.copy(isApplyingCrop = false) }
                    onResult(false)
                }
            }
        }

        /**
         * The photos cropped in this viewer session: the position in the handed-over list to the new photo written for
         * it. Empty while no crop was applied.
         */
        fun cropEdits(): Map<Int, PhotoUri> {
            val current = _uiState.value.photoUris
            val edits = LinkedHashMap<Int, PhotoUri>()
            current.forEachIndexed { index, photo ->
                val original = originalPhotoUris.getOrNull(index) ?: return@forEachIndexed
                if (original.photoUri != photo.photoUri) edits[index] = photo
            }
            return edits
        }

        private fun photoFile(photo: PhotoUri): File =
            File(EasyDiaryUtils.getApplicationDataDirectory(getApplication()) + photo.getFilePath())

        private fun loadDiary(diarySequence: Long) {
            viewModelScope.launch(Dispatchers.IO) {
                val diary = diaryRepository.observeDiaryWithPhotosById(diarySequence).firstOrNull()
                val photos = diary?.photoUrisWithEncryptionPolicy() ?: emptyList()
                _uiState.update {
                    it.copy(
                        photoUris = photos,
                        isEncrypt = diary?.isEncrypt == true,
                        isLoading = false,
                    )
                }
            }
        }

        private sealed interface CropPrepareOutcome {
            data class Ready(
                val session: PhotoCropSession,
            ) : CropPrepareOutcome

            data object Gif : CropPrepareOutcome

            data object Unavailable : CropPrepareOutcome
        }
    }
