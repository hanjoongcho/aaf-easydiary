package me.blog.korn123.easydiary.presentation.photoviewer

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.shareFile
import me.blog.korn123.easydiary.helper.DIARY_ATTACH_PHOTO_INDEX
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.MIME_TYPE_JPEG
import me.blog.korn123.easydiary.presentation.base.EasyDiaryComposeBaseActivity
import me.blog.korn123.easydiary.presentation.photoviewer.components.PhotoViewPagerScreen
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import java.io.File

@AndroidEntryPoint
class PhotoViewPagerActivity : EasyDiaryComposeBaseActivity() {
    private val photoViewPagerViewModel: PhotoViewPagerViewModel by viewModels()
    private var cropResultDelivered: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val photoIndex = intent.getIntExtra(DIARY_ATTACH_PHOTO_INDEX, 0)
        val allowCrop = PhotoViewerExtras.isCropAllowed(intent)
        // An editor hands its own photos over (they are not stored yet, and the ones the user already removed are not
        // part of them); the reading screen names the diary instead and the photos are read from it (issue #417).
        when (val editorPhotos = PhotoViewerExtras.photoUris(intent)) {
            null -> photoViewPagerViewModel.initData(intent.getLongExtra(DIARY_SEQUENCE, 0), photoIndex)
            else -> photoViewPagerViewModel.initData(editorPhotos, photoIndex)
        }

        setContent {
            AppTheme {
                val uiState by photoViewPagerViewModel.uiState.collectAsStateWithLifecycle()

                PhotoViewPagerScreen(
                    photoUris = uiState.photoUris,
                    isEncrypt = uiState.isEncrypt,
                    initialPosition = uiState.initialPosition,
                    isLoading = uiState.isLoading,
                    onShareClick = { photoUri ->
                        if (photoUri.hasPhotoFile()) {
                            val filePath = EasyDiaryUtils.getApplicationDataDirectory(this@PhotoViewPagerActivity) + photoUri.getFilePath()
                            shareFile(File(filePath), photoUri.mimeType ?: MIME_TYPE_JPEG)
                        } else {
                            // No photo file to hand over (a locked diary or a photo without a path); nothing to share.
                            makeToast(getString(R.string.photo_view_error_info))
                        }
                    },
                    onCloseClick = {
                        finishActivityWithTransition()
                    },
                    allowCrop = allowCrop,
                    cropSession = uiState.cropSession,
                    isApplyingCrop = uiState.isApplyingCrop,
                    onCropClick = { index ->
                        photoViewPagerViewModel.startCrop(index) { reason ->
                            val messageRes =
                                when (reason) {
                                    PhotoCropUnavailable.GIF -> R.string.photo_crop_gif_unsupported
                                    PhotoCropUnavailable.UNREADABLE -> R.string.photo_crop_failed
                                }
                            makeToast(getString(messageRes))
                        }
                    },
                    onCropCancel = {
                        photoViewPagerViewModel.cancelCrop()
                    },
                    onCropApply = { crop, rotationDegrees ->
                        photoViewPagerViewModel.applyCrop(crop, rotationDegrees) { success ->
                            if (!success) makeToast(getString(R.string.photo_crop_failed))
                        }
                    },
                )
            }
        }
    }

    /**
     * Hands the crops the viewer made back to the editor that opened it (issue #417 flow), right before the screen
     * closes. The editor applies them to its own photo list; a read-only launch never crops, so nothing is returned
     * and the result stays canceled.
     */
    override fun finish() {
        deliverCropResult()
        super.finish()
    }

    private fun deliverCropResult() {
        if (cropResultDelivered) return
        val edits = photoViewPagerViewModel.cropEdits()
        if (edits.isEmpty()) return
        cropResultDelivered = true
        val data =
            Intent().apply {
                PhotoViewerExtras.putCropEdits(this, edits)
            }
        setResult(RESULT_OK, data)
    }
}
