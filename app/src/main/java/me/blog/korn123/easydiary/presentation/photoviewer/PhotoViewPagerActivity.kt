package me.blog.korn123.easydiary.presentation.photoviewer

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val photoIndex = intent.getIntExtra(DIARY_ATTACH_PHOTO_INDEX, 0)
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
                        val filePath = EasyDiaryUtils.getApplicationDataDirectory(this@PhotoViewPagerActivity) + photoUri.getFilePath()
                        shareFile(File(filePath), photoUri.mimeType ?: MIME_TYPE_JPEG)
                    },
                    onCloseClick = {
                        finishActivityWithTransition()
                    },
                )
            }
        }
    }
}
