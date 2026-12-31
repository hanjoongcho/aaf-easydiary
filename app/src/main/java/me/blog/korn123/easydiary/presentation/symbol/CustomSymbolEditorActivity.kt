package me.blog.korn123.easydiary.presentation.symbol

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.CustomSymbolCategory
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.presentation.base.EasyDiaryComposeBaseActivity
import me.blog.korn123.easydiary.presentation.symbol.components.CustomSymbolEditorScreen
import me.blog.korn123.easydiary.presentation.theme.AppTheme

/**
 * Adds a picture as a custom symbol, or renames, moves and deletes a stored one (issue #352).
 *
 * The symbol picker opens it and reads the result from the tab it reports back, which is the tab the symbol is in
 * after the change: the one whose `+` tile was tapped, or the new tab of a symbol that was moved.
 *
 * Adding starts at the picture picker, so the screen the user came from is followed by a single choice of photo and
 * then by the symbol screen; picking nothing simply closes the editor and leaves the picker as it was.
 */
@AndroidEntryPoint
class CustomSymbolEditorActivity : EasyDiaryComposeBaseActivity() {
    private val viewModel: CustomSymbolEditorViewModel by viewModels()

    private val pickPicture =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            viewModel.onImagePicked(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    finishWithoutResult()
                }
            },
        )

        // The picked picture is copied into the cache by the view model, so nothing of it survives the process: a screen
        // that was restored without it starts over rather than storing a symbol with no picture.
        if (savedInstanceState != null && viewModel.uiState.value.categories.isEmpty()) {
            finishWithoutResult()
            return
        }

        val sequence = intent.getIntExtra(EXTRA_SEQUENCE, NO_SEQUENCE)
        if (savedInstanceState == null) {
            if (sequence == NO_SEQUENCE) {
                viewModel.startAdd(intent.getStringExtra(EXTRA_CATEGORY) ?: CustomSymbolCategory.CUSTOM)
                pickPicture.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } else {
                viewModel.startEdit(sequence)
            }
        }

        setContent {
            AppTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.closed) {
                    if (uiState.closed) finishWithResult(uiState.saved)
                }

                CustomSymbolEditorScreen(
                    uiState = uiState,
                    onNameChanged = { name -> viewModel.updateName(name) },
                    onCategorySelected = { category -> viewModel.selectCategory(category) },
                    onSaveClick = { viewModel.save() },
                    onDeleteClick = { viewModel.requestDelete() },
                    onCancelDelete = { viewModel.cancelDelete() },
                    onConfirmDelete = { viewModel.confirmDelete() },
                    onCloseClick = { finishWithoutResult() },
                    onCropAdjustClick = { viewModel.requestCropAdjust() },
                    onCropApplied = { crop -> viewModel.onCropApplied(crop) },
                    onCropCancelled = { viewModel.onCropCancelled() },
                )
            }
        }
    }

    /** Hands the tab the change belongs to back to the picker, which shows that tab. */
    private fun finishWithResult(saved: SavedCustomSymbol?) {
        if (saved == null) {
            finishWithoutResult()
            return
        }
        if (saved.isDeleted) makeToast(getString(R.string.custom_symbol_delete_complete))
        setResult(
            Activity.RESULT_OK,
            Intent().putExtra(EXTRA_RESULT_CATEGORY, saved.category).putExtra(EXTRA_RESULT_DELETED, saved.isDeleted),
        )
        finishActivityWithTransition()
    }

    private fun finishWithoutResult() {
        setResult(Activity.RESULT_CANCELED)
        finishActivityWithTransition()
    }

    companion object {
        /** The tab a new symbol is added to. */
        const val EXTRA_CATEGORY = "extra_custom_symbol_category"

        /** The symbol that is edited, or [NO_SEQUENCE] for a new one. */
        const val EXTRA_SEQUENCE = "extra_custom_symbol_sequence"

        /** The tab the symbol is in after the change, which the picker opens when the editor returns. */
        const val EXTRA_RESULT_CATEGORY = "extra_custom_symbol_result_category"

        /** Whether the symbol that was edited was deleted, so the picker knows the tile is gone. */
        const val EXTRA_RESULT_DELETED = "extra_custom_symbol_result_deleted"

        const val NO_SEQUENCE = -1

        fun newIntent(
            context: Context,
            category: String,
        ): Intent =
            Intent(context, CustomSymbolEditorActivity::class.java)
                .putExtra(EXTRA_CATEGORY, category)

        fun editIntent(
            context: Context,
            sequence: Int,
        ): Intent =
            Intent(context, CustomSymbolEditorActivity::class.java)
                .putExtra(EXTRA_SEQUENCE, sequence)
    }
}
