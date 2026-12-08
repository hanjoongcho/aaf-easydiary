package me.blog.korn123.easydiary.presentation.symbol

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.CustomSymbolCategory
import me.blog.korn123.easydiary.domain.repository.CustomSymbolRepository
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.io.File
import java.util.UUID
import javax.inject.Inject

/** One tab the editor can put a symbol in, named as the symbol picker names it. */
data class SymbolCategoryOption(
    val category: String,
    val title: String,
)

/** What the editor is doing: adding a picture as a new symbol, or changing a stored one. */
enum class CustomSymbolEditorMode { ADD, EDIT }

/** The question the editor puts before a symbol is deleted, with the number of entries that would lose it. */
data class CustomSymbolDeleteConfirm(
    val name: String,
    val diaryCount: Int,
)

/**
 * State of the screen that adds or edits a custom symbol (issue #352).
 *
 * [preview] is the picture as the screen shows it: the picked one while a symbol is added, and the stored one while
 * a symbol is edited. [closed] is how the screen knows the work is done and it can hand the result back; [saved]
 * carries the tab the change belongs to, so the symbol picker opens that tab when the editor returns.
 */
data class CustomSymbolEditorUiState(
    val mode: CustomSymbolEditorMode = CustomSymbolEditorMode.ADD,
    val sequence: Int? = null,
    val name: String = "",
    val category: String = CustomSymbolCategory.CUSTOM,
    val categories: List<SymbolCategoryOption> = emptyList(),
    val preview: Bitmap? = null,
    val pickedImagePath: String? = null,
    val nameRequired: Boolean = false,
    val imageFailed: Boolean = false,
    val saving: Boolean = false,
    val deleteConfirm: CustomSymbolDeleteConfirm? = null,
    val saved: SavedCustomSymbol? = null,
    val closed: Boolean = false,
)

/** The symbol the editor finished with, and the tab the picker should show it in. */
data class SavedCustomSymbol(
    val category: String,
    val isDeleted: Boolean,
)

/**
 * Adds a picture as a custom symbol of a tab, and edits or deletes a stored one (issue #352).
 *
 * The picture is copied out of the picked `content://` uri into the cache before it is stored, because the repository
 * reads a file and the uri may stop being readable as soon as the picker closes. That copy is deleted as soon as the
 * symbol is written, and with the screen when it closes, so a cancelled add leaves nothing behind.
 */
@HiltViewModel
class CustomSymbolEditorViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val customSymbolRepository: CustomSymbolRepository,
        private val diaryRepository: DiaryRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(CustomSymbolEditorUiState())
        val uiState: StateFlow<CustomSymbolEditorUiState> = _uiState.asStateFlow()

        /** The tabs a symbol can be put in, named the way the picker names them. */
        private val categoryOptions: List<SymbolCategoryOption>
            get() =
                listOf(
                    CustomSymbolCategory.WEATHER to R.string.category_weather,
                    CustomSymbolCategory.EMOTION to R.string.category_emotion,
                    CustomSymbolCategory.DAILY to R.string.category_daily,
                    CustomSymbolCategory.TASKS to R.string.category_tasks,
                    CustomSymbolCategory.FOOD to R.string.category_food,
                    CustomSymbolCategory.LEISURE to R.string.category_leisure,
                    CustomSymbolCategory.LANDSCAPE to R.string.category_landscape,
                    CustomSymbolCategory.SYMBOL to R.string.category_symbol,
                    CustomSymbolCategory.FLAG to R.string.category_flag,
                    CustomSymbolCategory.CUSTOM to R.string.category_custom,
                ).map { (category, titleResourceId) ->
                    SymbolCategoryOption(category = category, title = context.getString(titleResourceId))
                }

        /** Starts an empty symbol in [category], the tab whose `+` tile the user tapped. */
        fun startAdd(category: String) {
            _uiState.update {
                it.copy(
                    mode = CustomSymbolEditorMode.ADD,
                    category = CustomSymbolCategory.of(category),
                    categories = categoryOptions,
                )
            }
        }

        /** Loads the stored symbol [sequence] for renaming, moving to another tab or deleting. */
        fun startEdit(sequence: Int) {
            viewModelScope.launch {
                val symbol = customSymbolRepository.getCustomSymbol(sequence)
                if (symbol == null) {
                    // Nothing to edit: the symbol was deleted while its picker was open.
                    _uiState.update { it.copy(closed = true) }
                    return@launch
                }
                val preview = withContext(Dispatchers.IO) { decodePreview(File(EasyDiaryUtils.getApplicationDataDirectory(context) + symbol.imagePath)) }
                _uiState.update {
                    it.copy(
                        mode = CustomSymbolEditorMode.EDIT,
                        sequence = symbol.sequence,
                        name = symbol.description,
                        category = CustomSymbolCategory.of(symbol.category),
                        categories = categoryOptions,
                        preview = preview,
                    )
                }
            }
        }

        fun updateName(name: String) {
            _uiState.update { it.copy(name = name, nameRequired = false) }
        }

        fun selectCategory(category: String) {
            _uiState.update { it.copy(category = CustomSymbolCategory.of(category)) }
        }

        /**
         * Copies the picked picture into the cache and shows it, naming the symbol after the file it came from.
         *
         * @param uri the picture the picker returned, or `null` when the user picked nothing.
         */
        fun onImagePicked(uri: Uri?) {
            if (uri == null) {
                _uiState.update { it.copy(closed = true) }
                return
            }
            viewModelScope.launch {
                val copied = withContext(Dispatchers.IO) { copyToCache(uri) }
                if (copied == null) {
                    _uiState.update { it.copy(imageFailed = true) }
                    return@launch
                }
                val preview = withContext(Dispatchers.IO) { decodePreview(copied) }
                _uiState.update {
                    it.copy(
                        preview = preview,
                        pickedImagePath = copied.absolutePath,
                        name = it.name.ifBlank { displayNameOf(uri) },
                    )
                }
            }
        }

        /** Stores the symbol with the name and tab the screen shows, refusing an empty name. */
        fun save() {
            val state = _uiState.value
            val name = state.name.trim()
            if (name.isEmpty()) {
                _uiState.update { it.copy(nameRequired = true) }
                return
            }
            viewModelScope.launch {
                _uiState.update { it.copy(saving = true) }
                when (state.mode) {
                    CustomSymbolEditorMode.ADD -> {
                        val source = state.pickedImagePath?.let { File(it) }
                        val added = source?.let { customSymbolRepository.addCustomSymbol(state.category, name, it) }
                        deletePickedImage()
                        if (added == null) {
                            _uiState.update { it.copy(saving = false, imageFailed = true) }
                        } else {
                            _uiState.update {
                                it.copy(saving = false, saved = SavedCustomSymbol(added.category, false), closed = true)
                            }
                        }
                    }

                    CustomSymbolEditorMode.EDIT -> {
                        val sequence = state.sequence
                        val stored = sequence?.let { customSymbolRepository.getCustomSymbol(it) }
                        if (stored == null) {
                            _uiState.update { it.copy(saving = false, closed = true) }
                        } else {
                            customSymbolRepository.updateCustomSymbol(
                                stored.copy(description = name, category = state.category),
                            )
                            _uiState.update {
                                it.copy(saving = false, saved = SavedCustomSymbol(state.category, false), closed = true)
                            }
                        }
                    }
                }
            }
        }

        /**
         * Asks whether the symbol should be deleted, counting the entries that carry it.
         *
         * The count is what tells the user what deleting costs: those entries stay, and are drawn with the empty
         * symbol once the picture is gone.
         */
        fun requestDelete() {
            val sequence = _uiState.value.sequence ?: return
            viewModelScope.launch {
                val diaryCount = diaryRepository.countDiariesBySymbol(sequence)
                _uiState.update {
                    it.copy(deleteConfirm = CustomSymbolDeleteConfirm(name = it.name.trim(), diaryCount = diaryCount))
                }
            }
        }

        fun cancelDelete() {
            _uiState.update { it.copy(deleteConfirm = null) }
        }

        fun confirmDelete() {
            val state = _uiState.value
            val sequence = state.sequence ?: return
            viewModelScope.launch {
                customSymbolRepository.deleteCustomSymbol(sequence)
                _uiState.update {
                    it.copy(deleteConfirm = null, saved = SavedCustomSymbol(state.category, true), closed = true)
                }
            }
        }

        /** Drops the picked picture of an add that was never stored. */
        override fun onCleared() {
            deletePickedImage()
            super.onCleared()
        }

        private fun deletePickedImage() {
            val path = _uiState.value.pickedImagePath ?: return
            _uiState.update { it.copy(pickedImagePath = null) }
            try {
                File(path).delete()
            } catch (e: Exception) {
                // A cache file the system removes as well: failing to delete it costs nothing.
            }
        }

        /**
         * Copies the picture [uri] names into the cache folder of the app.
         *
         * The picker hands out a uri that may only be readable while the screen that returned it is alive, so the
         * bytes are taken now rather than when the symbol is saved.
         *
         * @return the copy, or `null` when the picture cannot be read.
         */
        private fun copyToCache(uri: Uri): File? {
            val target = File(context.cacheDir, "custom_symbol_${UUID.randomUUID()}.img")
            return try {
                val input = context.contentResolver.openInputStream(uri) ?: return null
                input.use { source -> target.outputStream().use { output -> source.copyTo(output) } }
                target
            } catch (e: Exception) {
                target.delete()
                null
            }
        }

        /** The picture at [file] as the screen previews it, scaled down so a camera photo costs no full bitmap. */
        private fun decodePreview(file: File): Bitmap? {
            if (!file.isFile) return null
            return try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth < 1 || bounds.outHeight < 1) return null
                val options = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight) }
                BitmapFactory.decodeFile(file.absolutePath, options)
            } catch (e: OutOfMemoryError) {
                null
            } catch (e: Exception) {
                null
            }
        }

        private fun sampleSizeFor(
            width: Int,
            height: Int,
        ): Int {
            var sampleSize = 1
            while (width / (sampleSize * 2) >= PREVIEW_MAX_SIZE && height / (sampleSize * 2) >= PREVIEW_MAX_SIZE) {
                sampleSize *= 2
            }
            return sampleSize
        }

        /** The name of the picked file without its extension, the name the symbol starts with. */
        private fun displayNameOf(uri: Uri): String =
            try {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }?.substringBeforeLast('.')?.trim().orEmpty()
            } catch (e: Exception) {
                ""
            }

        companion object {
            /** The length of the longest side of the preview, in pixels. */
            private const val PREVIEW_MAX_SIZE = 512
        }
    }
