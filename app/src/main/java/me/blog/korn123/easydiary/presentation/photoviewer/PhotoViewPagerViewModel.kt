package me.blog.korn123.easydiary.presentation.photoviewer

import android.app.Application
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
import me.blog.korn123.easydiary.domain.model.PhotoUri
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import javax.inject.Inject

data class PhotoViewPagerUiState(
    val photoUris: List<PhotoUri> = emptyList(),
    val isEncrypt: Boolean = false,
    val initialPosition: Int = 0,
    val isLoading: Boolean = true,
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
            _uiState.update {
                it.copy(
                    photoUris = photoUris,
                    isEncrypt = false,
                    initialPosition = initialPosition,
                    isLoading = false,
                )
            }
        }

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
    }
