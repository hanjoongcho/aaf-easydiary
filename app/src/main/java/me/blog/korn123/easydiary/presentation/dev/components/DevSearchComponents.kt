package me.blog.korn123.easydiary.presentation.dev.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.helper.ComposeConstants.HORIZONTAL_PADDING

/**
 * Search keyword typed in the [me.blog.korn123.easydiary.presentation.dev.DevActivity] search bar (issue #508).
 *
 * A blank value shows every dev card, the same as before the search bar existed. Both the `foss` and the `gms`
 * `DevActivity` provide the current value through this local and read it back in each section of
 * `DevComponents.kt`.
 */
val LocalDevSearchQuery = compositionLocalOf { "" }

/**
 * Tracks which cards of one dev section stay visible for the search [query].
 *
 * A blank query keeps every card; a query contained in the section title keeps the whole section; otherwise a card
 * stays visible when its title or description contains the query, ignoring case. [matches] is called once per card
 * with the same strings that card shows, and [hasVisibleCard] tells the section whether its title should be drawn
 * at all, so a section with no matching card leaves no empty header behind.
 */
class DevSectionSearch(
    query: String,
    sectionTitle: String,
) {
    private val keyword = query.trim()
    private val sectionMatched = keyword.isEmpty() || sectionTitle.contains(keyword, ignoreCase = true)
    private val cardResults = mutableListOf<Boolean>()

    fun matches(vararg fields: String?): Boolean {
        val matched =
            sectionMatched ||
                fields.any { field -> field?.contains(keyword, ignoreCase = true) == true }
        cardResults += matched
        return matched
    }

    val hasVisibleCard: Boolean get() = cardResults.any { it }
}

/**
 * The search field at the top of the dev screen, drawn compactly like the search field of the timeline filter panel
 * so it stays out of the way of the cards below it. Developer screen only, so the placeholder is an English literal
 * like the other dev labels instead of a translated string resource.
 */
@Composable
fun DevSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryColor = Color(context.config.primaryColor)
    val textColor = Color(context.config.textColor)
    val backgroundColor = Color(context.config.backgroundColor)
    val interactionSource = remember { MutableInteractionSource() }

    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = HORIZONTAL_PADDING.dp, vertical = 6.dp)
                .height(44.dp),
        textStyle = TextStyle(color = textColor, fontSize = 14.sp),
        singleLine = true,
        cursorBrush = SolidColor(primaryColor),
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = query,
                innerTextField = innerTextField,
                enabled = true,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                placeholder = {
                    Text(
                        text = "Search dev tools...",
                        color = textColor.copy(alpha = 0.5f),
                        fontSize = 14.sp,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingIcon =
                    if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = textColor.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    } else {
                        null
                    },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = true,
                        isError = false,
                        interactionSource = interactionSource,
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryColor,
                                unfocusedBorderColor = textColor.copy(alpha = 0.4f),
                                focusedContainerColor = backgroundColor,
                                unfocusedContainerColor = backgroundColor,
                            ),
                    )
                },
            )
        },
    )
}
