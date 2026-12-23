package me.blog.korn123.easydiary.presentation.markdown

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.openWebPage
import me.blog.korn123.easydiary.helper.MarkdownConstants
import me.blog.korn123.easydiary.helper.TransitionHelper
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
                    onLinkClick = { link ->
                        openMarkdownLink(link)
                    },
                )
            }
        }
    }

    /**
     * Opens a link of the current document: a relative `.md` link in another viewer instance, an absolute
     * `http(s)` link in the browser, and a link that is neither (an in-page anchor or an unsupported scheme) by
     * doing nothing. In-page anchors are scrolled inside [MarkDownViewerScreen] before it gets here.
     */
    private fun openMarkdownLink(link: String) {
        val pageUrl = markDownViewModel.uiState.value.markdownUrl
        when (val target = MarkdownLinkResolver.resolve(pageUrl, link)) {
            is MarkdownLinkTarget.InApp -> {
                TransitionHelper.startActivityWithTransition(
                    this,
                    Intent(this, MarkDownViewerActivity::class.java).apply {
                        putExtra(MarkdownConstants.OPEN_URL_INFO, target.url)
                        putExtra(MarkdownConstants.OPEN_URL_DESCRIPTION, target.title)
                        putExtra(MarkdownConstants.FORCE_APPEND_CODE_BLOCK, false)
                    },
                )
            }

            is MarkdownLinkTarget.External -> openWebPage(target.url)

            is MarkdownLinkTarget.Anchor -> Unit

            null -> Unit
        }
    }
}
