package me.blog.korn123.easydiary.presentation.markdown

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.helper.MarkdownConstants
import me.blog.korn123.easydiary.presentation.base.EasyDiaryComposeBaseActivity
import me.blog.korn123.easydiary.presentation.markdown.components.MarkDownViewerScreen
import me.blog.korn123.easydiary.presentation.theme.AppTheme

@AndroidEntryPoint
class MarkDownViewerActivity : EasyDiaryComposeBaseActivity() {
    private val markDownViewModel: MarkDownViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pageTitle = intent.getStringExtra(MarkdownConstants.OPEN_URL_DESCRIPTION)
        val forceAppendCodeBlock = intent.getBooleanExtra(MarkdownConstants.FORCE_APPEND_CODE_BLOCK, true)
        val markdownUrl = intent.getStringExtra(MarkdownConstants.OPEN_URL_INFO) ?: String.EMPTY

        markDownViewModel.initData(
            pageTitle = pageTitle,
            markdownUrl = markdownUrl,
            forceAppendCodeBlock = forceAppendCodeBlock,
        )

        markDownViewModel.loadMarkdownFile()

        setContent {
            AppTheme {
                val uiState by markDownViewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.toastMessage) {
                    uiState.toastMessage?.let { message ->
                        makeToast(message)
                        markDownViewModel.clearToastMessage()
                    }
                }

                MarkDownViewerScreen(
                    pageTitle = uiState.pageTitle,
                    isLoading = uiState.isLoading,
                    markdownText = uiState.markdownText,
                    onRefreshClick = {
                        markDownViewModel.refreshMarkdownFile()
                    },
                    onCloseClick = {
                        finishActivityWithTransition()
                    },
                )
            }
        }
    }
}
