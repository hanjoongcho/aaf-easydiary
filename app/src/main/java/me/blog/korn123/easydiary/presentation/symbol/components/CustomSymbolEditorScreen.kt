package me.blog.korn123.easydiary.presentation.symbol.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.skydoves.landscapist.ImageOptions
import com.skydoves.landscapist.glide.GlideImage
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.CustomSymbolCategory
import me.blog.korn123.easydiary.domain.model.SymbolPhotoCropTransform
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.presentation.components.EasyDiaryActionBar
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.presentation.settings.components.SettingsBottomSpacer
import me.blog.korn123.easydiary.presentation.symbol.CustomSymbolDeleteConfirm
import me.blog.korn123.easydiary.presentation.symbol.CustomSymbolEditorMode
import me.blog.korn123.easydiary.presentation.symbol.CustomSymbolEditorUiState
import me.blog.korn123.easydiary.presentation.symbol.SymbolCategoryOption
import me.blog.korn123.easydiary.presentation.theme.AppTheme

/**
 * The screen that adds or edits a custom symbol (issue #352).
 *
 * It shows the picture the symbol is drawn from, the name it is listed under, and the tab of the symbol picker it
 * belongs to, which is the tab whose `+` tile opened the screen and can be changed to move the symbol. Deleting is
 * offered only for a stored symbol, and it asks first with the number of entries that carry it.
 *
 * The name is optional (issue #353): the field is a hint of what the picker will list the symbol as, not a condition
 * of saving, so a picture the user wants on an entry can be stored without naming it.
 *
 * A still picture is cut by [CustomSymbolCropDialog] before the screen shows it, and the screen opens that dialog
 * again from [onCropAdjustClick] so the square can be changed until the symbol is saved (issue #352). A GIF has no
 * crop source and keeps its animation instead.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CustomSymbolEditorScreen(
    uiState: CustomSymbolEditorUiState,
    onNameChanged: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onSaveClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onCloseClick: () -> Unit,
    onCropAdjustClick: () -> Unit,
    onCropApplied: (SymbolPhotoCropTransform) -> Unit,
    onCropCancelled: () -> Unit,
) {
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    val primaryColor = Color(context.config.primaryColor)

    Scaffold(
        topBar = {
            EasyDiaryActionBar(
                title =
                    stringResource(
                        id =
                            when (uiState.mode) {
                                CustomSymbolEditorMode.ADD -> R.string.custom_symbol_add_title
                                CustomSymbolEditorMode.EDIT -> R.string.custom_symbol_edit_title
                            },
                    ),
                useCloseIcon = true,
                actions = {
                    IconButton(onClick = onSaveClick, enabled = !uiState.saving) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_check),
                            contentDescription = stringResource(id = R.string.save),
                            tint = Color.White,
                        )
                    }
                },
                close = onCloseClick,
            )
        },
        containerColor = Color(context.config.backgroundColor),
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier =
                    Modifier
                        // The adjust label sits right under the preview, so the gap below the preview is smaller when it
                        // is shown.
                        .padding(top = 24.dp, bottom = if (uiState.cropSource != null) 8.dp else 16.dp)
                        .size(SYMBOL_PREVIEW_SIZE_DP.dp)
                        .clip(RoundedCornerShape(SYMBOL_PREVIEW_CORNER_DP.dp))
                        .background(textColor.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                val preview = uiState.preview
                val previewImagePath = uiState.previewImagePath
                when {
                    // The picture is drawn from its file so a GIF moves the way it will in the picker. Glide applies
                    // the EXIF orientation and crops the centre, the same way the repository turns the stored icon.
                    // A still picture that was cropped has no file preview yet: the repository cuts it when it is
                    // saved, so the screen shows the cut bitmap of the crop dialog instead.
                    !previewImagePath.isNullOrEmpty() -> {
                        GlideImage(
                            imageModel = { previewImagePath },
                            imageOptions = ImageOptions(contentScale = ContentScale.Crop),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    preview != null -> {
                        Image(
                            bitmap = preview.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }

                    else -> {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_symbol_add),
                            contentDescription = null,
                            modifier = Modifier.size(SYMBOL_PREVIEW_ICON_SIZE_DP.dp),
                            tint = textColor.copy(alpha = 0.5f),
                        )
                    }
                }
            }

            // A still picture keeps its crop source while the editor is open: the square can be adjusted again from
            // here until the symbol is saved. A GIF has none and keeps its animation as it is.
            if (uiState.cropSource != null) {
                Box(
                    modifier =
                        Modifier
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(CROP_ADJUST_CORNER_DP.dp))
                            .clickable(role = Role.Button, onClick = onCropAdjustClick)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SimpleText(
                        text = stringResource(R.string.custom_symbol_crop_adjust),
                        fontColor = primaryColor,
                        maxLines = 1,
                    )
                }
            }

            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChanged,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { SimpleText(text = stringResource(R.string.custom_symbol_name_label), fontColor = textColor) },
                placeholder = {
                    SimpleText(
                        text = stringResource(R.string.custom_symbol_name_hint),
                        alpha = 0.6f,
                        fontColor = textColor,
                    )
                },
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        cursorColor = primaryColor,
                        focusedBorderColor = primaryColor,
                        unfocusedBorderColor = textColor.copy(alpha = 0.4f),
                    ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSaveClick() }),
            )

            SimpleText(
                text = stringResource(R.string.custom_symbol_tab_label),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
                fontWeight = FontWeight.Bold,
                fontColor = textColor,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                uiState.categories.forEach { option ->
                    FilterChip(
                        selected = option.category == uiState.category,
                        onClick = { onCategorySelected(option.category) },
                        label = { SimpleText(text = option.title, fontColor = textColor, maxLines = 1) },
                        colors =
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primaryColor.copy(alpha = 0.25f),
                                containerColor = Color.Transparent,
                            ),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (uiState.mode == CustomSymbolEditorMode.EDIT) {
                    EasyDiaryDialogButton(
                        text = stringResource(R.string.custom_symbol_delete),
                        onClick = onDeleteClick,
                    )
                }
                Spacer(modifier = Modifier.weight(1F))
                EasyDiaryDialogButton(
                    text = stringResource(R.string.save),
                    onClick = onSaveClick,
                )
            }

            if (uiState.imageFailed) {
                SimpleText(
                    text = stringResource(R.string.custom_symbol_image_failed),
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    fontColor = textColor,
                )
            }

            SettingsBottomSpacer()
        }
    }

    uiState.deleteConfirm?.let { confirm ->
        DeleteConfirmDialog(
            confirm = confirm,
            onCancel = onCancelDelete,
            onConfirm = onConfirmDelete,
        )
    }

    val cropSource = uiState.cropSource
    if (cropSource != null && uiState.showCropDialog) {
        CustomSymbolCropDialog(
            source = cropSource,
            initialCrop = uiState.cropTransform,
            onCancel = onCropCancelled,
            onApply = onCropApplied,
        )
    }
}

/** Asks before a symbol is deleted, telling the user how many entries are drawn with it. */
@Composable
private fun DeleteConfirmDialog(
    confirm: CustomSymbolDeleteConfirm,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    EasyDiaryAlertDialog(
        onDismissRequest = onCancel,
        title = stringResource(R.string.custom_symbol_delete),
        titleIconResId = R.drawable.ic_warning,
        buttons = {
            EasyDiaryDialogButton(
                text = stringResource(id = R.string.cancel),
                onClick = onCancel,
            )
            EasyDiaryDialogButton(
                text = stringResource(id = R.string.ok),
                onClick = onConfirm,
            )
        },
    ) {
        SimpleText(
            text =
                when {
                    // A symbol the user saved without a name (issue #353) is asked about as the symbol it is: the
                    // name is optional, so an empty one is an ordinary case and not a missing label.
                    confirm.name.isBlank() && confirm.diaryCount == 0 -> stringResource(R.string.custom_symbol_delete_unused_unnamed_message)
                    confirm.name.isBlank() -> stringResource(R.string.custom_symbol_delete_used_unnamed_message, confirm.diaryCount)
                    confirm.diaryCount == 0 -> stringResource(R.string.custom_symbol_delete_unused_message, confirm.name)
                    else -> stringResource(R.string.custom_symbol_delete_used_message, confirm.name, confirm.diaryCount)
                },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CustomSymbolEditorScreenPreview() {
    AppTheme {
        CustomSymbolEditorScreen(
            uiState =
                CustomSymbolEditorUiState(
                    mode = CustomSymbolEditorMode.EDIT,
                    sequence = 10001,
                    name = "Puppy",
                    category = CustomSymbolCategory.CUSTOM,
                    categories =
                        listOf(
                            SymbolCategoryOption(CustomSymbolCategory.WEATHER, "Weather"),
                            SymbolCategoryOption(CustomSymbolCategory.CUSTOM, "Custom"),
                        ),
                ),
            onNameChanged = {},
            onCategorySelected = {},
            onSaveClick = {},
            onDeleteClick = {},
            onCancelDelete = {},
            onConfirmDelete = {},
            onCloseClick = {},
            onCropAdjustClick = {},
            onCropApplied = {},
            onCropCancelled = {},
        )
    }
}

/** The square the picture of the symbol is previewed in, the size a symbol is drawn at on a large screen. */
private const val SYMBOL_PREVIEW_SIZE_DP = 120F
private const val SYMBOL_PREVIEW_CORNER_DP = 8F
private const val SYMBOL_PREVIEW_ICON_SIZE_DP = 40F

/** The small corner of the adjust-crop label under the preview, the shape of a chip button. */
private const val CROP_ADJUST_CORNER_DP = 6F
