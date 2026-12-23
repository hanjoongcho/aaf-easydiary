package me.blog.korn123.easydiary.presentation.symbol.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.CustomSymbolPhotoCrop
import me.blog.korn123.easydiary.domain.model.SymbolPhotoCropTransform
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.SimpleText
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The dialog that chooses the square of a still picture to store as a custom symbol (issue #352).
 *
 * It works like the crop dialog of `vocabook`: the picture is dragged with one finger and pinched between 1x and 4x
 * (the [SymbolPhotoCropTransform] keeps the position in relative values, so the same part is saved whatever the screen
 * or the resolution of the picture is). The icon of a symbol is drawn as a rounded square by the app, so the viewport
 * is a square with rounded corners: the corner outside the rounded square is darkened to show what the rounded tile
 * will cut off.
 *
 * The dialog opens on the square that fills the icon (zoom 1, centred), which is the centre square the symbols were
 * cut from before the dialog existed: applying without moving keeps the result the user already knew.
 *
 * @param source the picked picture, upright (EXIF orientation applied) and at most
 *   [CustomSymbolPhotoCrop.SOURCE_MAX_SIZE] on its longest side.
 * @param initialCrop the square the dialog opens on, the current one when the user reopens it to adjust.
 * @param onCancel closes the dialog without changing the square; the picture stays in the editor.
 * @param onApply hands over the chosen square.
 */
@Composable
fun CustomSymbolCropDialog(
    source: Bitmap,
    initialCrop: SymbolPhotoCropTransform,
    onCancel: () -> Unit,
    onApply: (SymbolPhotoCropTransform) -> Unit,
) {
    var crop by remember(source) { mutableStateOf(CustomSymbolPhotoCrop.normalize(initialCrop)) }
    val context = LocalContext.current
    val textColor = Color(context.config.textColor)
    // A landscape screen is short: the viewport shrinks with the height so the dialog never runs off the screen.
    val configuration = LocalConfiguration.current

    EasyDiaryAlertDialog(
        onDismissRequest = onCancel,
        title = stringResource(R.string.custom_symbol_crop_title),
        buttons = {
            EasyDiaryDialogButton(
                text = stringResource(R.string.custom_symbol_crop_reset),
                onClick = { crop = SymbolPhotoCropTransform() },
            )
            EasyDiaryDialogButton(
                text = stringResource(R.string.cancel),
                onClick = onCancel,
            )
            EasyDiaryDialogButton(
                text = stringResource(R.string.custom_symbol_crop_apply),
                onClick = { onApply(crop) },
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val side =
                    minOf(
                        maxWidth.value,
                        CROP_VIEWPORT_SIZE_DP,
                        configuration.screenHeightDp * CROP_VIEWPORT_HEIGHT_FRACTION,
                    ).dp
                CustomSymbolCropViewport(
                    source = source,
                    crop = crop,
                    onCropChange = { crop = it },
                    modifier = Modifier.size(side),
                )
            }
            SimpleText(
                text = stringResource(R.string.custom_symbol_crop_hint),
                modifier = Modifier.padding(top = 12.dp),
                fontColor = textColor,
                alpha = 0.7f,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The rounded-square crop viewport: draws the picture as it is moved and zoomed, darkens the corner the rounded tile
 * cuts off, and turns drags and pinches into [SymbolPhotoCropTransform] through [CustomSymbolPhotoCrop.applyGesture].
 *
 * The drawn position and the saved square are computed by the same rules, so what the viewport shows inside the rounded
 * square is what the repository cuts when the symbol is stored.
 */
@Composable
private fun CustomSymbolCropViewport(
    source: Bitmap,
    crop: SymbolPhotoCropTransform,
    onCropChange: (SymbolPhotoCropTransform) -> Unit,
    modifier: Modifier = Modifier,
) {
    val image = remember(source) { source.asImageBitmap() }
    val sourceWidth = source.width
    val sourceHeight = source.height
    // The gesture handler is installed once per picture, so it reads the latest state through these wrappers.
    val latestCrop by rememberUpdatedState(crop)
    val latestOnCropChange by rememberUpdatedState(onCropChange)

    Canvas(
        modifier =
            modifier
                .clipToBounds()
                .background(Color.Black)
                .pointerInput(sourceWidth, sourceHeight) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        latestOnCropChange(
                            CustomSymbolPhotoCrop.applyGesture(
                                current = latestCrop,
                                sourceWidth = sourceWidth,
                                sourceHeight = sourceHeight,
                                viewportPx = size.width.toFloat(),
                                zoomChange = zoom,
                                panX = pan.x,
                                panY = pan.y,
                                focusX = centroid.x - size.width / 2f,
                                focusY = centroid.y - size.height / 2f,
                            ),
                        )
                    }
                },
    ) {
        val viewport = min(size.width, size.height)
        val baseScale = viewport / min(sourceWidth, sourceHeight)
        val displayScale = baseScale * CustomSymbolPhotoCrop.clampZoom(crop.zoom)
        val displayWidth = sourceWidth * displayScale
        val displayHeight = sourceHeight * displayScale
        val centerX = size.width / 2f + CustomSymbolPhotoCrop.clampOffset(crop.offsetX) * (displayWidth - viewport) / 2f
        val centerY = size.height / 2f + CustomSymbolPhotoCrop.clampOffset(crop.offsetY) * (displayHeight - viewport) / 2f
        drawImage(
            image = image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(sourceWidth, sourceHeight),
            dstOffset =
                IntOffset(
                    (centerX - displayWidth / 2f).roundToInt(),
                    (centerY - displayHeight / 2f).roundToInt(),
                ),
            dstSize =
                IntSize(
                    displayWidth.roundToInt().coerceAtLeast(1),
                    displayHeight.roundToInt().coerceAtLeast(1),
                ),
            filterQuality = FilterQuality.Medium,
        )
        // The app draws a symbol as a rounded square (rounded corners on the tile, the diary card and the editor
        // preview), so the corner outside that rounded square is darkened here the way the tile will cut it.
        val cornerRadius = viewport * CROP_CORNER_RADIUS_RATIO
        val roundedShape =
            Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(Offset.Zero, Size(size.width, size.height)),
                        cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                    ),
                )
            }
        val outsideShape =
            Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, Size(size.width, size.height)))
                addPath(roundedShape)
            }
        drawPath(path = outsideShape, color = Color.Black.copy(alpha = OUTSIDE_SCRIM_ALPHA))
        drawPath(path = roundedShape, color = Color.White, style = Stroke(width = 2.dp.toPx()))
    }
}

/** The largest side of the crop viewport; the viewport shrinks when the dialog or the screen is narrower. */
private const val CROP_VIEWPORT_SIZE_DP = 264F

/** In a landscape screen the viewport takes at most this share of the screen height so the dialog fits. */
private const val CROP_VIEWPORT_HEIGHT_FRACTION = 0.5F

/** Rounded corners of the crop square, as a share of the viewport side, the shape a symbol tile gives the picture. */
private const val CROP_CORNER_RADIUS_RATIO = 0.1F

/** How dark the corner outside the rounded square is, so the part the tile cuts off stays visible underneath. */
private const val OUTSIDE_SCRIM_ALPHA = 0.56F
