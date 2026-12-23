package me.blog.korn123.easydiary.presentation.symbol

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
import me.blog.korn123.easydiary.domain.model.CustomSymbolPhotoCrop
import me.blog.korn123.easydiary.domain.model.SymbolPhotoCropTransform
import me.blog.korn123.easydiary.domain.repository.CustomSymbolRepository
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import me.blog.korn123.easydiary.extensions.applyExifOrientation
import me.blog.korn123.easydiary.extensions.cropToSymbolSquare
import me.blog.korn123.easydiary.utils.CustomSymbolImageFile
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

/** One tab the editor can put a symbol in, named as the symbol picker names it. */
data class SymbolCategoryOption(
    val category: String,
    val title: String,
)

/** What the editor is doing: adding a picture as a new symbol, or changing a stored one. */
enum class CustomSymbolEditorMode { ADD, EDIT }

/**
 * The question the editor puts before a symbol is deleted, with the number of entries that would lose it.
 *
 * [name] is the name of the symbol, empty when the user saved it without one: the dialog then speaks of the symbol
 * itself, so the sentence reads the same whether the user named it or not (issue #353).
 */
data class CustomSymbolDeleteConfirm(
    val name: String,
    val diaryCount: Int,
)

/**
 * State of the screen that adds or edits a custom symbol (issue #352).
 *
 * [preview] is the picture as the screen shows it: the picked one while a symbol is added, and the stored one while
 * a symbol is edited. [previewImagePath] is the file of that picture for a screen that draws it through Glide, so a
 * GIF previews as the animation it is instead of as its first frame. [closed] is how the screen knows the work is
 * done and it can hand the result back; [saved] carries the tab the change belongs to, so the symbol picker opens
 * that tab when the editor returns.
 *
 * [cropSource] is the picked still picture decoded at crop source size, which the crop dialog measures and the
 * preview is cut from, and is `null` while no still picture is picked and for a GIF, which skips the crop dialog and
 * keeps its animated frames (issue #352). [cropTransform] is the square chosen in that dialog; [showCropDialog]
 * opens the dialog, first right after a still picture is picked and again whenever the user asks to adjust the crop.
 *
 * The name is optional: a symbol the user cannot name yet (a picture they just want on an entry) is stored with an
 * empty description and listed without a name, and the tiles, the charts and the export carry that empty name as it
 * is (issue #353).
 */
data class CustomSymbolEditorUiState(
    val mode: CustomSymbolEditorMode = CustomSymbolEditorMode.ADD,
    val sequence: Int? = null,
    val name: String = "",
    val category: String = CustomSymbolCategory.CUSTOM,
    val categories: List<SymbolCategoryOption> = emptyList(),
    val preview: Bitmap? = null,
    val previewImagePath: String? = null,
    val pickedImagePath: String? = null,
    val cropSource: Bitmap? = null,
    val cropTransform: SymbolPhotoCropTransform = SymbolPhotoCropTransform(),
    val showCropDialog: Boolean = false,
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
                    cropSource = null,
                    cropTransform = SymbolPhotoCropTransform(),
                    showCropDialog = false,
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
                val previewFile = File(EasyDiaryUtils.getApplicationDataDirectory(context) + symbol.imagePath)
                val preview = withContext(Dispatchers.IO) { decodePreview(previewFile) }
                _uiState.update {
                    it.copy(
                        mode = CustomSymbolEditorMode.EDIT,
                        sequence = symbol.sequence,
                        name = symbol.description,
                        category = CustomSymbolCategory.of(symbol.category),
                        categories = categoryOptions,
                        preview = preview,
                        previewImagePath = if (preview != null) previewFile.absolutePath else null,
                    )
                }
            }
        }

        fun updateName(name: String) {
            _uiState.update { it.copy(name = name) }
        }

        fun selectCategory(category: String) {
            _uiState.update { it.copy(category = CustomSymbolCategory.of(category)) }
        }

        /**
         * Copies the picked picture into the cache and shows it.
         *
         * The name field is left as it is, empty for a new symbol: a name is what the user types, and the name of the
         * file the picture came from is not one (issue #353).
         *
         * A GIF goes the way it always has: no crop, the preview drawn from the file so its frames move, and the
         * repository copies its bytes as they are when the symbol is saved. A still picture opens the crop dialog
         * right away on the square that fills the icon (issue #352), and the preview is cut from the same transform
         * the dialog starts with, so the editor behind the dialog already shows what will be saved.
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
                if (withContext(Dispatchers.IO) { CustomSymbolImageFile.isGif(copied) }) {
                    val preview = withContext(Dispatchers.IO) { decodePreview(copied) }
                    _uiState.update {
                        it.copy(
                            preview = preview,
                            previewImagePath = if (preview != null) copied.absolutePath else null,
                            pickedImagePath = copied.absolutePath,
                            cropSource = null,
                            cropTransform = SymbolPhotoCropTransform(),
                            showCropDialog = false,
                        )
                    }
                    return@launch
                }
                val source =
                    withContext(Dispatchers.IO) {
                        decodeBitmap(copied, CustomSymbolPhotoCrop.SOURCE_MAX_SIZE)
                    }
                if (source == null) {
                    // The picture has real bounds but could not be decoded: fall back to the plain preview so the
                    // screen can still report the picture as failed on save, as it did before the crop dialog.
                    val preview = withContext(Dispatchers.IO) { decodePreview(copied) }
                    _uiState.update {
                        it.copy(
                            preview = preview,
                            previewImagePath = if (preview != null) copied.absolutePath else null,
                            pickedImagePath = copied.absolutePath,
                            cropSource = null,
                            cropTransform = SymbolPhotoCropTransform(),
                            showCropDialog = false,
                        )
                    }
                    return@launch
                }
                val transform = SymbolPhotoCropTransform()
                val croppedPreview = withContext(Dispatchers.Default) { cropPreview(source, transform) }
                _uiState.update {
                    it.copy(
                        preview = croppedPreview,
                        previewImagePath = null,
                        pickedImagePath = copied.absolutePath,
                        cropSource = source,
                        cropTransform = transform,
                        showCropDialog = true,
                    )
                }
            }
        }

        /** Keeps the square [transform] the crop dialog returned and cuts the preview from it. */
        fun onCropApplied(transform: SymbolPhotoCropTransform) {
            val source = _uiState.value.cropSource ?: return
            val normalized = CustomSymbolPhotoCrop.normalize(transform)
            viewModelScope.launch {
                val preview = withContext(Dispatchers.Default) { cropPreview(source, normalized) }
                _uiState.update {
                    it.copy(
                        cropTransform = normalized,
                        preview = preview,
                        previewImagePath = null,
                        showCropDialog = false,
                    )
                }
            }
        }

        /** Closes the crop dialog without changing the square; the picked picture stays in the editor. */
        fun onCropCancelled() {
            _uiState.update { it.copy(showCropDialog = false) }
        }

        /** Opens the crop dialog again for the still picture of the editor, when there is one to adjust. */
        fun requestCropAdjust() {
            if (_uiState.value.cropSource == null) return
            _uiState.update { it.copy(showCropDialog = true) }
        }

        /**
         * Stores the symbol with the name and tab the screen shows.
         *
         * A name is optional (issue #353): a symbol the user adds from a picture without naming it is stored with an
         * empty description and the picker draws under the icon whatever the user typed, which is nothing. The name is
         * trimmed so a line of spaces is the same as no name at all.
         */
        fun save() {
            val state = _uiState.value
            val name = state.name.trim()
            viewModelScope.launch {
                _uiState.update { it.copy(saving = true) }
                when (state.mode) {
                    CustomSymbolEditorMode.ADD -> {
                        val source = state.pickedImagePath?.let { File(it) }
                        // A still picture carries the square chosen in the crop dialog; a GIF has no crop source and
                        // keeps its bytes, so it never reaches the PNG path.
                        val crop = state.cropSource?.let { state.cropTransform }
                        val added = source?.let { customSymbolRepository.addCustomSymbol(state.category, name, it, crop) }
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
         * symbol once the picture is gone. The name travels as the user typed it, empty when they saved the symbol
         * without one, and the dialog words that case on its own (issue #353).
         */
        fun requestDelete() {
            val sequence = _uiState.value.sequence ?: return
            viewModelScope.launch {
                val diaryCount = runCatching { diaryRepository.countDiariesBySymbol(sequence) }.getOrDefault(0)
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
                // The row is what makes the symbol exist, so the screen only closes when it is really gone: a failed
                // delete leaves the editor as it was, where the user can ask again.
                val deleted = runCatching { customSymbolRepository.deleteCustomSymbol(sequence) }.isSuccess
                if (!deleted) {
                    _uiState.update { it.copy(deleteConfirm = null) }
                    return@launch
                }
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
            // The file is gone, so the screen falls back to the bitmap it already holds instead of asking Glide for a
            // path that no longer exists.
            _uiState.update { it.copy(pickedImagePath = null, previewImagePath = null, cropSource = null, showCropDialog = false) }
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
        private fun decodePreview(file: File): Bitmap? = decodeBitmap(file, PREVIEW_MAX_SIZE)

        /**
         * Decodes [file] with its longest side at most [maxSize] and its EXIF orientation applied to the pixels.
         *
         * The size is only measured first (`inJustDecodeBounds`) and its return value is not looked at: on a real
         * device `BitmapFactory` returns `null` for that call and fills only the bounds. `inSampleSize` cuts the photo
         * to about [maxSize] first, and the remaining difference is scaled in one step so a large picture costs little
         * memory and the result lands on the exact size the crop arithmetic expects.
         */
        private fun decodeBitmap(
            file: File,
            maxSize: Int,
        ): Bitmap? {
            if (!file.isFile) return null
            return try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth < 1 || bounds.outHeight < 1) return null
                val options = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight, maxSize) }
                val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
                val fitted = scaleToFit(decoded, maxSize)
                if (fitted !== decoded) decoded.recycle()
                // The preview is turned the way the stored icon is: the repository applies the EXIF orientation before it
                // crops, so a photo of a symbol taken with the phone on its side previews upright instead of sideways
                // and showing a different crop than the one that is saved (#359 P3.6).
                val upright = fitted.applyExifOrientation(file.absolutePath)
                if (upright !== fitted) fitted.recycle()
                upright
            } catch (e: OutOfMemoryError) {
                null
            } catch (e: Exception) {
                null
            }
        }

        /** Cuts the editor preview of [source] with [transform], or `null` when the picture cannot be cut. */
        private fun cropPreview(
            source: Bitmap,
            transform: SymbolPhotoCropTransform,
        ): Bitmap? = runCatching { source.cropToSymbolSquare(transform, CROP_PREVIEW_SIZE) }.getOrNull()

        /** Cuts the decode until the longest side fits in about `maxSize`, using powers of two as `inSampleSize` takes them. */
        private fun sampleSizeFor(
            width: Int,
            height: Int,
            maxSize: Int,
        ): Int {
            if (maxSize <= 0) return 1
            var sampleSize = 1
            while (max(width, height) / (sampleSize * 2) >= maxSize) {
                sampleSize *= 2
            }
            return sampleSize
        }

        /** Scales [bitmap] down to [maxSize] on its longest side, keeping the aspect ratio, when it is larger. */
        private fun scaleToFit(
            bitmap: Bitmap,
            maxSize: Int,
        ): Bitmap {
            val longest = max(bitmap.width, bitmap.height)
            if (maxSize <= 0 || longest <= maxSize) return bitmap
            val scale = maxSize.toFloat() / longest
            val width = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
            val height = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(bitmap, width, height, true)
        }

        companion object {
            /** The length of the longest side of the preview of an edit or a GIF, in pixels. */
            private const val PREVIEW_MAX_SIZE = 512

            /** The side of the editor preview cut for a still picture, larger than the stored icon for a sharp preview. */
            private const val CROP_PREVIEW_SIZE = 512
        }
    }
