package me.blog.korn123.easydiary.presentation.photoviewer.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.AttachedPhotoCrop
import me.blog.korn123.easydiary.domain.model.CropHandle
import me.blog.korn123.easydiary.domain.model.NormalizedCropRect
import me.blog.korn123.easydiary.domain.model.PhotoCropAspect
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.presentation.components.CustomElevatedButton
import me.blog.korn123.easydiary.presentation.components.EasyDiaryActionBar
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.utils.AttachedPhotoCropper
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The full-screen crop editor of an attached diary photo: 자유 · 1:1 · 4:3 · 16:9 with 90° clockwise rotation.
 *
 * [source] is the upright preview decoded for the screen ([me.blog.korn123.easydiary.utils.AttachedPhotoCropper])
 * and [sourceWidth]×[sourceHeight] the upright size of the full resolution source the crop is cut from. The crop box
 * is kept in normalized values ([NormalizedCropRect]) and computed by [AttachedPhotoCrop], the same rules the saver
 * uses, so the frame shown here is exactly the part that is written to the new photo file.
 *
 * The rotate button in the title bar turns the picture 90° clockwise per tap (0° → 90° → 180° → 270° → 0°). The
 * preview is turned by [AttachedPhotoCropper.rotate], the same call [AttachedPhotoCropper.cropAndSave] applies to the
 * full resolution decode, and the crop box is reset to the centred default of the current ratio on the rotated picture
 * so it always stays inside it. `초기화` resets both the crop box and the rotation to 0°.
 *
 * A free box can be dragged from its corners and moved from inside; a fixed ratio box keeps its pixel aspect ratio
 * while a corner is dragged. The canvas is clipped to its bounds (`clipToBounds()`), so the image and the handles never
 * draw over the title bar or the action row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachedPhotoCropDialog(
    source: Bitmap,
    sourceWidth: Int,
    sourceHeight: Int,
    isApplying: Boolean,
    onCancel: () -> Unit,
    onApply: (NormalizedCropRect, Int) -> Unit,
) {
    val context = LocalContext.current
    val backgroundColor = Color(context.config.backgroundColor)
    val primaryColor = Color(context.config.primaryColor)
    val textColor = Color(context.config.textColor)
    var aspect by remember(source) { mutableStateOf(PhotoCropAspect.FREE) }
    var rotation by remember(source) { mutableStateOf(0) }
    var crop by remember(source) {
        mutableStateOf(AttachedPhotoCrop.fitAspectRect(PhotoCropAspect.FREE, sourceWidth, sourceHeight))
    }
    val rotatedWidth = AttachedPhotoCrop.rotatedWidth(sourceWidth, sourceHeight, rotation)
    val rotatedHeight = AttachedPhotoCrop.rotatedHeight(sourceWidth, sourceHeight, rotation)
    val rotatedPreview =
        remember(source, rotation) {
            AttachedPhotoCropper.rotate(source, rotation)
        }

    Dialog(
        onDismissRequest = { if (!isApplying) onCancel() },
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Scaffold(
            topBar = {
                EasyDiaryActionBar(
                    title = stringResource(R.string.photo_crop_title),
                    useCloseIcon = true,
                    actions = {
                        IconButton(
                            enabled = !isApplying,
                            onClick = {
                                val next = AttachedPhotoCrop.nextRotation(rotation)
                                rotation = next
                                crop = AttachedPhotoCrop.fitRotatedAspectRect(aspect, sourceWidth, sourceHeight, next)
                            },
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_rotate),
                                contentDescription = stringResource(R.string.photo_crop_rotate),
                                tint = Color.White,
                            )
                        }
                    },
                    close = { if (!isApplying) onCancel() },
                )
            },
            containerColor = backgroundColor,
        ) { innerPadding ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PhotoCropAspect.entries.forEach { option ->
                        FilterChip(
                            selected = option == aspect,
                            onClick = {
                                if (isApplying) return@FilterChip
                                aspect = option
                                crop = AttachedPhotoCrop.fitAspectRect(option, rotatedWidth, rotatedHeight)
                            },
                            label = {
                                SimpleText(
                                    text = stringResource(option.labelRes()),
                                    fontColor = textColor,
                                    maxLines = 1,
                                )
                            },
                            colors =
                                FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primaryColor.copy(alpha = 0.25f),
                                    containerColor = Color.Transparent,
                                ),
                        )
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CropCanvas(
                        source = rotatedPreview,
                        sourceWidth = rotatedWidth,
                        sourceHeight = rotatedHeight,
                        crop = crop,
                        aspect = aspect,
                        onCropChange = { crop = it },
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(CROP_CANVAS_CORNER_DP.dp))
                                .background(Color.Black)
                                .clipToBounds(),
                    )
                    if (isApplying) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }

                SimpleText(
                    text = stringResource(R.string.photo_crop_hint),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    fontColor = textColor,
                    alpha = 0.7f,
                    textAlign = TextAlign.Center,
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EasyDiaryDialogButton(
                        text = stringResource(R.string.photo_crop_reset),
                        onClick = {
                            if (!isApplying) {
                                rotation = 0
                                crop = AttachedPhotoCrop.fitAspectRect(aspect, sourceWidth, sourceHeight)
                            }
                        },
                    )
                    Box(modifier = Modifier.weight(1f))
                    CustomElevatedButton(
                        text = stringResource(R.string.photo_crop_apply),
                        enabled = !isApplying,
                        onClick = { onApply(crop, rotation) },
                    )
                }
            }
        }
    }
}

/** The label resource of each aspect choice of the crop bar. */
private fun PhotoCropAspect.labelRes(): Int =
    when (this) {
        PhotoCropAspect.FREE -> R.string.photo_crop_ratio_free
        PhotoCropAspect.SQUARE -> R.string.photo_crop_ratio_square
        PhotoCropAspect.RATIO_4_3 -> R.string.photo_crop_ratio_4_3
        PhotoCropAspect.RATIO_16_9 -> R.string.photo_crop_ratio_16_9
    }

/**
 * Draws the fitted preview, darkens the part outside the crop box and turns corner drags into [AttachedPhotoCrop]
 * calls. A drag that starts near a corner resizes the box; a drag that starts inside it moves it.
 */
@Composable
private fun CropCanvas(
    source: Bitmap,
    sourceWidth: Int,
    sourceHeight: Int,
    crop: NormalizedCropRect,
    aspect: PhotoCropAspect,
    onCropChange: (NormalizedCropRect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val image = remember(source) { source.asImageBitmap() }
    val previewWidth = source.width
    val previewHeight = source.height
    val latestCrop by rememberUpdatedState(crop)
    val latestAspect by rememberUpdatedState(aspect)
    val latestOnCropChange by rememberUpdatedState(onCropChange)

    Canvas(
        modifier =
            modifier.pointerInput(previewWidth, previewHeight, sourceWidth, sourceHeight) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pad = CANVAS_PADDING.toPx()
                    val availableWidth = size.width - pad * 2f
                    val availableHeight = size.height - pad * 2f
                    if (availableWidth <= 0f || availableHeight <= 0f) return@awaitEachGesture
                    val scale = min(availableWidth / previewWidth, availableHeight / previewHeight)
                    val displayWidth = previewWidth * scale
                    val displayHeight = previewHeight * scale
                    val displayLeft = (size.width - displayWidth) / 2f
                    val displayTop = (size.height - displayHeight) / 2f
                    val current = latestCrop
                    val cropLeft = displayLeft + current.left * displayWidth
                    val cropTop = displayTop + current.top * displayHeight
                    val cropRight = cropLeft + current.width * displayWidth
                    val cropBottom = cropTop + current.height * displayHeight
                    val touchRadius = CROP_HANDLE_TOUCH_RADIUS.toPx()
                    val handle =
                        listOf(
                            CropHandle.TOP_LEFT to Offset(cropLeft, cropTop),
                            CropHandle.TOP_RIGHT to Offset(cropRight, cropTop),
                            CropHandle.BOTTOM_LEFT to Offset(cropLeft, cropBottom),
                            CropHandle.BOTTOM_RIGHT to Offset(cropRight, cropBottom),
                        ).firstOrNull { (_, corner) -> (down.position - corner).getDistance() <= touchRadius }?.first
                            ?: if (
                                down.position.x in cropLeft..cropRight &&
                                down.position.y in cropTop..cropBottom
                            ) {
                                CropHandle.INSIDE
                            } else {
                                null
                            }
                    if (handle == null) return@awaitEachGesture
                    down.consume()
                    var working = current
                    drag(down.id) { change ->
                        working =
                            when (handle) {
                                CropHandle.INSIDE -> {
                                    val delta = change.positionChange()
                                    AttachedPhotoCrop.translate(working, delta.x / displayWidth, delta.y / displayHeight)
                                }

                                else -> {
                                    val pointerX = ((change.position.x - displayLeft) / displayWidth).coerceIn(0f, 1f)
                                    val pointerY = ((change.position.y - displayTop) / displayHeight).coerceIn(0f, 1f)
                                    val currentAspect = latestAspect
                                    if (currentAspect.isFixedRatio) {
                                        AttachedPhotoCrop.resizeAspectLocked(
                                            rect = working,
                                            handle = handle,
                                            pointerX = pointerX,
                                            pointerY = pointerY,
                                            normalizedRatio =
                                                AttachedPhotoCrop.normalizedRatio(
                                                    currentAspect,
                                                    sourceWidth,
                                                    sourceHeight,
                                                ),
                                        )
                                    } else {
                                        AttachedPhotoCrop.resizeFree(working, handle, pointerX, pointerY)
                                    }
                                }
                            }
                        latestOnCropChange(working)
                        change.consume()
                    }
                }
            },
    ) {
        val pad = CANVAS_PADDING.toPx()
        val availableWidth = (size.width - pad * 2f).coerceAtLeast(1f)
        val availableHeight = (size.height - pad * 2f).coerceAtLeast(1f)
        val scale = min(availableWidth / previewWidth, availableHeight / previewHeight)
        val displayWidth = previewWidth * scale
        val displayHeight = previewHeight * scale
        val left = (size.width - displayWidth) / 2f
        val top = (size.height - displayHeight) / 2f
        drawImage(
            image = image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(previewWidth, previewHeight),
            dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
            dstSize =
                IntSize(
                    displayWidth.roundToInt().coerceAtLeast(1),
                    displayHeight.roundToInt().coerceAtLeast(1),
                ),
            filterQuality = FilterQuality.Medium,
        )

        val current = AttachedPhotoCrop.clamp(crop)
        val cropLeft = left + current.left * displayWidth
        val cropTop = top + current.top * displayHeight
        val cropWidth = current.width * displayWidth
        val cropHeight = current.height * displayHeight

        // Darken the picture outside the crop box so the kept area stands out.
        val outsidePath =
            Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset(left, top), Size(displayWidth, displayHeight)))
                addRect(Rect(Offset(cropLeft, cropTop), Size(cropWidth, cropHeight)))
            }
        drawPath(outsidePath, Color.Black.copy(alpha = CROP_OUTSIDE_SCRIM_ALPHA))

        // Thirds guide lines.
        val guideColor = Color.White.copy(alpha = 0.45f)
        val guideWidth = 1.dp.toPx()
        for (i in 1..2) {
            val x = cropLeft + cropWidth * i / 3f
            drawLine(guideColor, Offset(x, cropTop), Offset(x, cropTop + cropHeight), strokeWidth = guideWidth)
            val y = cropTop + cropHeight * i / 3f
            drawLine(guideColor, Offset(cropLeft, y), Offset(cropLeft + cropWidth, y), strokeWidth = guideWidth)
        }

        drawRect(
            color = Color.White,
            topLeft = Offset(cropLeft, cropTop),
            size = Size(cropWidth, cropHeight),
            style = Stroke(width = 2.dp.toPx()),
        )

        // Corner brackets make the draggable corners visible on any picture.
        val bracket = min(CORNER_BRACKET_LENGTH.toPx(), min(cropWidth, cropHeight) * 0.35f)
        val bracketWidth = 4.dp.toPx()
        val right = cropLeft + cropWidth
        val bottom = cropTop + cropHeight
        // Top-left
        drawLine(Color.White, Offset(cropLeft, cropTop + bracket), Offset(cropLeft, cropTop), strokeWidth = bracketWidth, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cropLeft, cropTop), Offset(cropLeft + bracket, cropTop), strokeWidth = bracketWidth, cap = StrokeCap.Round)
        // Top-right
        drawLine(Color.White, Offset(right - bracket, cropTop), Offset(right, cropTop), strokeWidth = bracketWidth, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(right, cropTop), Offset(right, cropTop + bracket), strokeWidth = bracketWidth, cap = StrokeCap.Round)
        // Bottom-left
        drawLine(Color.White, Offset(cropLeft, bottom - bracket), Offset(cropLeft, bottom), strokeWidth = bracketWidth, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cropLeft, bottom), Offset(cropLeft + bracket, bottom), strokeWidth = bracketWidth, cap = StrokeCap.Round)
        // Bottom-right
        drawLine(Color.White, Offset(right - bracket, bottom), Offset(right, bottom), strokeWidth = bracketWidth, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(right, bottom), Offset(right, bottom - bracket), strokeWidth = bracketWidth, cap = StrokeCap.Round)
    }
}

/** Space kept around the fitted picture inside the canvas, so the corner brackets stay visible. */
private val CANVAS_PADDING = 16.dp

/** How far from a corner a touch may land and still grab it. */
private val CROP_HANDLE_TOUCH_RADIUS = 28.dp

/** Length of the white bracket marking each corner of the crop box. */
private val CORNER_BRACKET_LENGTH = 20.dp

/** Corner radius of the crop canvas. */
private const val CROP_CANVAS_CORNER_DP = 8

/** How dark the part outside the crop box is, so the kept area stays visible underneath. */
private const val CROP_OUTSIDE_SCRIM_ALPHA = 0.55f
