package me.blog.korn123.easydiary.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_M
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * The floating search bar the Tree View and the Dev Console share. It sits over the top of the scrollable content,
 * so the items pass behind it, and reports its measured height through [onHeightChanged] so the host can start the
 * content below it with a top content padding.
 *
 * - Default colors: the card background ([me.blog.korn123.easydiary.extensions.Config.backgroundColor]) and the
 *   global text color ([me.blog.korn123.easydiary.extensions.Config.textColor]).
 * - Active colors: while the keyboard is visible or the query is not empty the colors are inverted to the primary
 *   color and white, so the field reads as active even after the keyboard closes with a query still typed.
 * - Clear (X) button: drawn at the trailing end while the query is not empty; tapping it clears the query. When the
 *   keyboard is already closed the clear button also releases focus (PR #625).
 * - Focus-out: when the keyboard closes the bar clears focus, so the cursor and the focused state go away. Only a
 *   visible-to-hidden change of the keyboard triggers it; on first composition the keyboard is not visible yet and
 *   clearing focus there would fight a field that is being focused (or restored) as the screen opens.
 *
 * The typed text and label follow the global font size ([me.blog.korn123.easydiary.extensions.Config.settingFontSizeSp]
 * times [FONT_SIZE_RATIO_M]) and the font chosen in Settings, like [SimpleText].
 *
 * @param query The search text the screen holds.
 * @param onQueryChange Invoked with the new text on every change and with an empty string when the clear button is
 * tapped.
 * @param label The hint written into the field, such as the tree search title or the dev console placeholder.
 * @param modifier The modifier of the bar as a whole (width, alignment, ...). The bar adds its own margin around the
 * card; [onHeightChanged] reports the height including that margin.
 * @param clearContentDescription The accessibility description of the clear button.
 * @param onHeightChanged Invoked with the measured height of the floating bar, margin included, so the host can use
 * it as the top content padding of the scrolling content.
 */
@Composable
fun FloatingSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    clearContentDescription: String = stringResource(R.string.tree_search_clear),
    onHeightChanged: (Dp) -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val config = context.config
    val focusManager = LocalFocusManager.current
    val fontFamily = if (LocalInspectionMode.current) null else FontUtils.getComposeFontFamily(context)
    val textUnit = (config.settingFontSizeSp * FONT_SIZE_RATIO_M).sp

    var text by remember(query) { mutableStateOf(query) }

    // Reading the IME inset in composition makes the colors and the focus effect follow the keyboard.
    val isKeyboardVisible = WindowInsets.ime.getBottom(density) > 0
    val isActive = isKeyboardVisible || text.isNotEmpty()
    val containerColor = if (isActive) Color(config.primaryColor) else Color(config.backgroundColor)
    val contentColor = if (isActive) Color.White else Color(config.textColor)

    var wasKeyboardVisible by remember { mutableStateOf(isKeyboardVisible) }
    LaunchedEffect(isKeyboardVisible) {
        if (wasKeyboardVisible && !isKeyboardVisible) {
            focusManager.clearFocus()
        }
        wasKeyboardVisible = isKeyboardVisible
    }

    Box(
        modifier =
            modifier
                .onGloballyPositioned { onHeightChanged(with(density) { it.size.height.toDp() }) }
                .padding(FLOATING_SEARCH_BAR_MARGIN_DP.dp)
                .shadow(
                    elevation = FLOATING_SEARCH_BAR_ELEVATION_DP.dp,
                    shape = RoundedCornerShape(FLOATING_SEARCH_BAR_CORNER_DP.dp),
                )
                .background(
                    color = containerColor,
                    shape = RoundedCornerShape(FLOATING_SEARCH_BAR_CORNER_DP.dp),
                ),
    ) {
        TextField(
            value = text,
            onValueChange = {
                text = it
                onQueryChange(it)
            },
            label = {
                Text(
                    text = label,
                    style =
                        TextStyle(
                            fontFamily = fontFamily,
                            color = contentColor,
                            fontSize = textUnit,
                        ),
                )
            },
            colors =
                TextFieldDefaults.colors(
                    cursorColor = contentColor,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                ),
            textStyle =
                TextStyle(
                    fontFamily = fontFamily,
                    color = contentColor,
                    fontSize = textUnit,
                ),
            singleLine = true,
            trailingIcon = {
                if (text.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            text = ""
                            onQueryChange("")
                            if (!isKeyboardVisible) focusManager.clearFocus()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = clearContentDescription,
                            tint = contentColor,
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The room around the floating card; the host's content padding includes this margin. */
private const val FLOATING_SEARCH_BAR_MARGIN_DP = 10

/** The corner radius of the floating search card. */
private const val FLOATING_SEARCH_BAR_CORNER_DP = 15

/** The shadow elevation of the floating search card over the scrolling content. */
private const val FLOATING_SEARCH_BAR_ELEVATION_DP = 15
