package me.blog.korn123.easydiary.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.skydoves.landscapist.ImageOptions
import com.skydoves.landscapist.glide.GlideImage
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.customSymbolImagePath
import me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * A container color brighter than this (relative luminance) takes a dark ripple. The white ripple of
 * [CustomCircleIconButton] blends into a light primary preset such as `Red_100` (luminance 0.70) or `Yellow_100`
 * (luminance 0.93).
 */
private const val LIGHT_CONTAINER_LUMINANCE = 0.5F

@Composable
fun CustomElevatedButton(
    text: String? = null,
    iconResourceId: Int? = null,
    iconSize: Dp = 24.dp,
    fontColor: Color = Color.White,
    fontSize: Float = LocalContext.current.config.settingFontSizeSp,
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ElevatedButton(
        onClick = onClick,
        colors =
            ButtonDefaults.elevatedButtonColors(
                containerColor = Color(LocalContext.current.config.primaryColor), // 배경색
                contentColor = fontColor, // 텍스트/아이콘 색
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant, // 비활성화 배경색
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant, // 비활성화 텍스트색
            ),
        contentPadding = PaddingValues(12.dp, 8.dp),
        shape = RoundedCornerShape(12.dp),
        enabled = enabled,
    ) {
        if (iconResourceId != null) {
            Icon(
                modifier = Modifier.size(iconSize),
                painter = painterResource(id = iconResourceId),
                contentDescription = text,
            )
        }
        if (iconResourceId != null && text != null) Spacer(modifier = Modifier.width(6.dp))
        if (text != null) {
            SimpleText(text = text, fontColor = fontColor, fontSize = fontSize, fontFamily = fontFamily)
        }
    }
}

@Composable
fun CustomElevatedSquareButton(
    text: String,
    iconResourceId: Int,
    iconSize: Dp = 16.dp,
    iconPadding: Dp = 0.dp,
    fontColor: Color = Color.White,
    enabled: Boolean = true,
    tint: Color = Color.White,
    containerColor: Color = Color(LocalContext.current.config.primaryColor),
    /** A small corner label such as "DEV" that marks a button shown only with the debug console. */
    badgeText: String? = null,
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
    onClick: () -> Unit,
) {
    Box {
        ElevatedButton(
            modifier = Modifier.defaultMinSize(68.dp),
            onClick = onClick,
            colors =
                ButtonDefaults.elevatedButtonColors(
                    containerColor = containerColor, // 배경색
                    contentColor = fontColor, // 텍스트/아이콘 색
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant, // 비활성화 배경색
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant, // 비활성화 텍스트색
                ),
            contentPadding = PaddingValues(10.dp, 8.dp),
            shape = RoundedCornerShape(10.dp),
            enabled = enabled,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    modifier = Modifier.size(iconSize).padding(iconPadding),
                    painter = painterResource(id = iconResourceId),
                    contentDescription = text,
                    tint = tint,
                )
                Spacer(modifier = Modifier.height(5.dp))
                SimpleText(text = text, fontColor = fontColor, fontSize = with(LocalDensity.current) { 10.dp.toSp().value }, fontFamily = fontFamily)
            }
        }
        if (badgeText != null) {
            SimpleText(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .background(fontColor.copy(alpha = 0.18f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                text = badgeText,
                alpha = 0.9f,
                fontColor = fontColor,
                fontSize = with(LocalDensity.current) { 7.dp.toSp().value },
                fontFamily = fontFamily,
            )
        }
    }
}

@Composable
fun CustomCircleIconButton(
    iconResourceId: Int,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    buttonSize: Dp = 32.dp,
    iconSize: Dp = 20.dp,
    iconPadding: Dp = 0.dp,
    containerColor: Color = Color(LocalContext.current.config.primaryColor),
    tint: Color = Color.White,
    rippleColor: Color? = null,
    elevation: Dp = 0.dp,
    onClick: () -> Unit,
) {
    val resolvedRippleColor = rippleColor ?: if (containerColor.luminance() > LIGHT_CONTAINER_LUMINANCE) Color.Black else Color.White
    Box(
        modifier =
            modifier
                .size(buttonSize)
                .shadow(elevation = elevation, shape = CircleShape)
                .clip(CircleShape)
                .background(containerColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = resolvedRippleColor, bounded = true),
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(iconSize).padding(iconPadding),
            painter = painterResource(id = iconResourceId),
            contentDescription = contentDescription,
            tint = tint,
        )
    }
}

@Composable
fun SymbolIconButton(
    symbolSequence: Int,
    modifier: Modifier = Modifier,
    symbolSize: Dp = 36.dp,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier =
            modifier
                .size(symbolSize)
                .clip(RoundedCornerShape(8.dp)),
        shape = RoundedCornerShape(8.dp),
    ) {
        SymbolIcon(symbolSequence = symbolSequence, symbolSize = symbolSize)
    }
}

/**
 * The icon of a diary symbol, the way a screen shows one: the drawable of a built-in symbol, the photo of a user
 * custom symbol, and the empty symbol as the fallback when neither can be resolved.
 *
 * It is split out of [SymbolIconButton] so a screen that lists symbols (the all-symbol statistics) draws the same
 * icon without a button around it. [contentDescription] is what a screen reader announces; a list passes null when
 * it states the symbol's name beside the icon.
 *
 * [showPlaceholderWhenMissing] draws the empty symbol (`ic_select_symbol`) when no drawable or custom symbol can
 * be resolved. A caller that gives the icon a spot of its own passes false to draw nothing there instead, the way
 * the old weather view hid itself for a symbol it had no resource for. The calendar's day rows ask
 * [me.blog.korn123.easydiary.extensions.hasResolvableSymbol] first, keep the 10dp spot (and the 2dp gap after it)
 * only when a symbol resolves, and pass false so a file that fails to load never falls back to the placeholder.
 */
@Composable
fun SymbolIcon(
    symbolSequence: Int,
    modifier: Modifier = Modifier,
    symbolSize: Dp = 32.dp,
    contentDescription: String? = "Symbol",
    showPlaceholderWhenMissing: Boolean = true,
) {
    val context = LocalContext.current
    if (symbolSequence < SYMBOL_USER_CUSTOM_START) {
        val symbolResourceId = FlavorUtils.sequenceToSymbolResourceId(symbolSequence)
        if (symbolResourceId > 0) {
            Image(
                painter = painterResource(id = symbolResourceId),
                contentDescription = contentDescription,
                modifier = Modifier.size(symbolSize),
            )
        } else if (showPlaceholderWhenMissing) {
            Image(
                painter = painterResource(id = R.drawable.ic_select_symbol),
                contentDescription = contentDescription,
                modifier = Modifier.size(symbolSize),
            )
        }
    } else {
        // The picture of a stored custom symbol, resolved from the copy of the table the repository keeps (issue #352):
        // a sequence whose symbol was deleted has no path and falls back to the empty symbol below.
        val fullPath =
            remember(symbolSequence) {
                val imagePath = context.customSymbolImagePath(symbolSequence)
                if (imagePath.isEmpty()) "" else EasyDiaryUtils.getApplicationDataDirectory(context) + imagePath
            }
        if (fullPath.isNotEmpty()) {
            // Glide draws the file the way the list views do, so a GIF symbol keeps moving in Compose as well instead
            // of being frozen on the first frame by `BitmapFactory.decodeFile`.
            GlideImage(
                imageModel = { fullPath },
                imageOptions =
                    ImageOptions(
                        contentScale = ContentScale.Crop,
                        contentDescription = contentDescription,
                    ),
                modifier = Modifier.size(symbolSize),
                failure = {
                    if (showPlaceholderWhenMissing) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_select_symbol),
                            contentDescription = contentDescription,
                            modifier = Modifier.size(symbolSize),
                        )
                    }
                },
            )
        } else if (showPlaceholderWhenMissing) {
            Image(
                painter = painterResource(id = R.drawable.ic_select_symbol),
                contentDescription = contentDescription,
                modifier = Modifier.size(symbolSize),
            )
        }
    }
}
