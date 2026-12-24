package me.blog.korn123.easydiary.presentation.gallery.components

import android.graphics.BitmapFactory
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.GalleryAdapter
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.presentation.components.EasyDiaryActionBar
import me.blog.korn123.easydiary.presentation.components.ZoomableImage
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.FontUtils

@Composable
fun GalleryViewPagerScreen(
    attachedPhotos: List<GalleryAdapter.AttachedPhoto>,
    initialPosition: Int,
    isLoading: Boolean,
    onShareClick: (GalleryAdapter.AttachedPhoto) -> Unit,
    onDiaryClick: (GalleryAdapter.AttachedPhoto) -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // rememberPagerState keeps the initialPage it was first composed with, so the pager is only
    // created once the photos have loaded. Creating it while attachedPhotos is still empty made
    // the initial position collapse to 0 and always opened the first photo instead of the tapped one.
    if (attachedPhotos.isNotEmpty()) {
        GalleryViewPagerContent(
            attachedPhotos = attachedPhotos,
            initialPosition = initialPosition,
            onShareClick = onShareClick,
            onDiaryClick = onDiaryClick,
            onCloseClick = onCloseClick,
            modifier = modifier,
        )
    } else {
        GalleryViewPagerLoading(
            isLoading = isLoading,
            onCloseClick = onCloseClick,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GalleryViewPagerLoading(
    isLoading: Boolean,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            EasyDiaryActionBar(
                title = "0 / 0",
                useCloseIcon = false,
                close = onCloseClick,
            )
        },
        containerColor = Color(context.config.screenBackgroundColor),
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(Color(context.config.screenBackgroundColor)),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier =
                        Modifier
                            .size(30.dp)
                            .align(Alignment.Center),
                    color = Color(context.config.primaryColor),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GalleryViewPagerContent(
    attachedPhotos: List<GalleryAdapter.AttachedPhoto>,
    initialPosition: Int,
    onShareClick: (GalleryAdapter.AttachedPhoto) -> Unit,
    onDiaryClick: (GalleryAdapter.AttachedPhoto) -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val totalCount = attachedPhotos.size
    val safeInitialPage = if (initialPosition in attachedPhotos.indices) initialPosition else 0
    val pagerState =
        rememberPagerState(
            initialPage = safeInitialPage,
            pageCount = { attachedPhotos.size },
        )

    val zoomedPages = remember { mutableStateMapOf<Int, Boolean>() }
    val currentPage = pagerState.currentPage
    val currentPhoto = attachedPhotos.getOrNull(currentPage)
    val currentTitle = "${currentPage + 1} / $totalCount"

    Scaffold(
        topBar = {
            EasyDiaryActionBar(
                title = currentTitle,
                useCloseIcon = false,
                actions = {
                    // Unlinked photos have no diary to open, so the button is only shown
                    // while the current photo has a linked diary.
                    if (currentPhoto != null && currentPhoto.diary != null) {
                        IconButton(
                            onClick = { onDiaryClick(currentPhoto) },
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_note),
                                contentDescription = "Linked Diary",
                                tint = Color.White,
                            )
                        }
                    }
                    if (currentPhoto != null) {
                        IconButton(
                            onClick = { onShareClick(currentPhoto) },
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_sharethis_w),
                                contentDescription = "Share",
                                tint = Color.White,
                            )
                        }
                    }
                },
                close = onCloseClick,
            )
        },
        containerColor = Color(context.config.screenBackgroundColor),
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(Color(context.config.screenBackgroundColor)),
        ) {
            HorizontalPager(
                state = pagerState,
                // A zoomed-in photo pans in every direction, so paging must not
                // steal the drag gestures while the current page is zoomed.
                userScrollEnabled = zoomedPages[currentPage] != true,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val attachedPhoto = attachedPhotos[page]
                val bitmap =
                    remember(attachedPhoto) {
                        if (attachedPhoto.diary?.isEncrypt == true) {
                            null
                        } else {
                            BitmapFactory.decodeFile(attachedPhoto.file.path)
                        }
                    }

                if (bitmap != null) {
                    ZoomableImage(
                        bitmap = bitmap,
                        modifier = Modifier.fillMaxSize(),
                        onZoomChanged = { isZoomed -> zoomedPages[page] = isZoomed },
                    )
                } else {
                    val errorMessage =
                        if (attachedPhoto.diary?.isEncrypt == true) {
                            "The diary is encrypted. You will need to decrypt the diary to see the attached photos."
                        } else {
                            stringResource(id = R.string.photo_view_error_info)
                        }
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { viewContext ->
                            TextView(viewContext).apply {
                                gravity = android.view.Gravity.CENTER
                                val padding = viewContext.dpToPixel(10F)
                                setPadding(padding, padding, padding, padding)
                                typeface = FontUtils.getCommonTypeface(viewContext)
                                text = errorMessage
                            }
                        },
                        update = { textView ->
                            textView.text = errorMessage
                        },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun GalleryViewPagerScreenPreview() {
    AppTheme {
        GalleryViewPagerScreen(
            attachedPhotos = emptyList(),
            initialPosition = 0,
            isLoading = false,
            onShareClick = {},
            onDiaryClick = {},
            onCloseClick = {},
        )
    }
}
