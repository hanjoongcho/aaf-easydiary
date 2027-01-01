package me.blog.korn123.easydiary.presentation.dev.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.helper.ComposeConstants.HORIZONTAL_PADDING
import me.blog.korn123.easydiary.presentation.components.EasyDiaryOutlinedTextField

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
 * The fixed top band of the dev screen: the primary color header that runs behind the status bar and holds the
 * [DevSearchBar] right under it, so the search field stays at the top while the cards scroll below it.
 *
 * The primary color is drawn before the status bar padding, so the color reaches the top of the screen behind the
 * status bar icons; `DevActivity` makes those icons white for this color with `applyFullScreenStatusBarTheme`
 * (`isAppearanceLightStatusBars = false` on a dark primary color). The horizontal system bar padding keeps the
 * field clear of the display cutout and the side navigation bar in landscape without ending the color band there.
 */
@Composable
fun DevSearchHeader(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryColor = Color(LocalContext.current.config.primaryColor)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(primaryColor)
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
    ) {
        DevSearchBar(
            query = query,
            onQueryChange = onQueryChange,
        )
    }
}

/**
 * The search field of the fixed primary-colored dev header: white text, icons and cursor on a translucent white
 * rounded box, so the field reads clearly on the primary color.
 *
 * It is the app's shared outlined field ([EasyDiaryOutlinedTextField]) with the font size and family of the other
 * screens and the dev console only colors passed in, so the other screens keep the outlined field of their own
 * screen colors. Developer screen only, so the placeholder is an English literal like the other dev labels instead
 * of a translated string resource.
 *
 * The trailing X clears the query. When the keyboard is open (IME visible) the field keeps focus and the keyboard
 * as before; when the keyboard is closed the clear button also releases focus, so the cursor and focused border
 * disappear.
 */
@Composable
fun DevSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onPrimary = Color.White
    val focusManager = LocalFocusManager.current
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    EasyDiaryOutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = HORIZONTAL_PADDING.dp, vertical = 6.dp),
        placeholder = "Search dev tools...",
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = onPrimary,
                modifier = Modifier.size(20.dp),
            )
        },
        trailingIcon =
            if (query.isNotEmpty()) {
                {
                    IconButton(
                        onClick = {
                            onQueryChange("")
                            if (!isImeVisible) focusManager.clearFocus()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                null
            },
        containerColor = onPrimary.copy(alpha = 0.14f),
        textColor = onPrimary,
        placeholderColor = onPrimary.copy(alpha = 0.7f),
        cursorColor = onPrimary,
        focusedBorderColor = onPrimary,
        unfocusedBorderColor = onPrimary.copy(alpha = 0.35f),
    )
}
