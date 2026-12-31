package me.blog.korn123.easydiary.presentation.photoviewer.components

import android.graphics.BitmapFactory
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import me.blog.korn123.easydiary.domain.model.NormalizedCropRect
import me.blog.korn123.easydiary.domain.model.PhotoUri
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.dpToPixel
import me.blog.korn123.easydiary.presentation.components.EasyDiaryActionBar
import me.blog.korn123.easydiary.presentation.components.ZoomableImage
import me.blog.korn123.easydiary.presentation.photoviewer.PhotoCropSession
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoViewPagerScreen(
    photoUris: List<PhotoUri>,
    isEncrypt: Boolean,
    initialPosition: Int,
    isLoading: Boolean,
    onShareClick: (PhotoUri) -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
    allowCrop: Boolean = false,
    cropSession: PhotoCropSession? = null,
    isApplyingCrop: Boolean = false,
    onCropClick: (Int) -> Unit = {},
    onCropCancel: () -> Unit = {},
    onCropApply: (NormalizedCropRect, Int) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val totalCount = photoUris.size
    val safeInitialPage = if (initialPosition in photoUris.indices) initialPosition else 0
    val pagerState =
        rememberPagerState(
            initialPage = safeInitialPage,
            pageCount = { photoUris.size },
        )

    // The photos of a stored diary arrive after this screen is composed, while the list is still empty, and the pager
    // takes its first page when it is created: the page the thumbnail pointed at is applied once the photos are here
    // (issue #417). The editor's list is already there at the first composition, so this leaves its page untouched.
    LaunchedEffect(totalCount) {
        if (safeInitialPage != pagerState.currentPage && safeInitialPage in photoUris.indices) {
            pagerState.scrollToPage(safeInitialPage)
        }
    }

    val rotations = remember { mutableStateMapOf<Int, Float>() }
    val zoomedPages = remember { mutableStateMapOf<Int, Boolean>() }

    val currentTitle =
        if (totalCount > 0) {
            "${pagerState.currentPage + 1} / $totalCount"
        } else {
            "0 / 0"
        }

    // A locked (encrypted) diary shows a padlock instead of its photos, and a photo without a file has
    // nothing to share: neither can be handed to FileProvider, which would throw IllegalArgumentException.
    val currentPhoto = photoUris.getOrNull(pagerState.currentPage)
    val canShare = !isEncrypt && currentPhoto?.hasPhotoFile() == true

    Scaffold(
        topBar = {
            EasyDiaryActionBar(
                title = currentTitle,
                useCloseIcon = false,
                actions = {
                    if (allowCrop) {
                        IconButton(
                            onClick = {
                                if (pagerState.currentPage in photoUris.indices) {
                                    onCropClick(pagerState.currentPage)
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Crop,
                                contentDescription = stringResource(R.string.photo_crop_title),
                                tint = Color.White,
                            )
                        }
                    }
                    if (canShare) {
                        IconButton(
                            onClick = { currentPhoto?.let(onShareClick) },
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_sharethis_w),
                                contentDescription = "Share",
                                tint = Color.White,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val page = pagerState.currentPage
                            val nextRotation = (rotations[page] ?: 0f) + 90f
                            rotations[page] = nextRotation
                        },
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_rotate),
                            contentDescription = "Rotate",
                            tint = Color.White,
                        )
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
            if (isLoading) {
                CircularProgressIndicator(
                    modifier =
                        Modifier
                            .size(30.dp)
                            .align(Alignment.Center),
                    color = Color(context.config.primaryColor),
                )
            } else if (photoUris.isNotEmpty()) {
                HorizontalPager(
                    state = pagerState,
                    // A zoomed-in photo pans in every direction, so paging must not
                    // steal the drag gestures while the current page is zoomed.
                    userScrollEnabled = zoomedPages[pagerState.currentPage] != true,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val photoUri = photoUris[page]
                    val imageFilePath = EasyDiaryUtils.getApplicationDataDirectory(context) + photoUri.getFilePath()
                    val bitmap =
                        remember(imageFilePath, isEncrypt) {
                            if (isEncrypt) {
                                null
                            } else {
                                BitmapFactory.decodeFile(imageFilePath)
                            }
                        }

                    if (bitmap != null) {
                        ZoomableImage(
                            bitmap = bitmap,
                            rotationDegrees = rotations[page] ?: 0f,
                            modifier = Modifier.fillMaxSize(),
                            onZoomChanged = { isZoomed -> zoomedPages[page] = isZoomed },
                        )
                    } else {
                        val errorMessage =
                            if (isEncrypt) {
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

    cropSession?.let { session ->
        AttachedPhotoCropDialog(
            source = session.preview,
            sourceWidth = session.sourceWidth,
            sourceHeight = session.sourceHeight,
            isApplying = isApplyingCrop,
            onCancel = onCropCancel,
            onApply = onCropApply,
        )
    }
}

@Preview
@Composable
private fun PhotoViewPagerScreenPreview() {
    AppTheme {
        PhotoViewPagerScreen(
            photoUris = emptyList(),
            isEncrypt = false,
            initialPosition = 0,
            isLoading = false,
            onShareClick = {},
            onCloseClick = {},
        )
    }
}
