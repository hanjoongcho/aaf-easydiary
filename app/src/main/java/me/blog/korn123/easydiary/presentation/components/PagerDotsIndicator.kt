package me.blog.korn123.easydiary.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * The dots that say where the cards of a dashboard row are.
 *
 * A row that pages one card at a time holds more cards than the one on screen, and the card on screen fills the row,
 * so without the dots the row reads as a single wide card. The card being shown is the theme's primary color and the
 * other cards the text color at a low alpha, both taken from the theme the dashboard draws in, and a row with a
 * single card draws nothing. With [onPageClick] a dot also turns the row to its card, which is the way to the next
 * card over a chart that keeps sideways drags for reading a value.
 */
@Composable
fun PagerDotsIndicator(
    pageCount: Int,
    selectedPage: Int,
    modifier: Modifier = Modifier,
    onPageClick: ((Int) -> Unit)? = null,
) {
    if (pageCount <= 1) return

    val dotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = INACTIVE_DOT_ALPHA)
    val selectedDotColor = MaterialTheme.colorScheme.primary
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = VERTICAL_PADDING),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            Box(
                modifier =
                    Modifier
                        .size(DOT_TOUCH_TARGET)
                        .then(
                            if (onPageClick == null) {
                                Modifier
                            } else {
                                Modifier.clickable { onPageClick(index) }
                            },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(DOT_SIZE)
                            .background(
                                color = if (index == selectedPage) selectedDotColor else dotColor,
                                shape = CircleShape,
                            ),
                )
            }
        }
    }
}

private val DOT_SIZE = 8.dp
private val DOT_TOUCH_TARGET = 24.dp
private val VERTICAL_PADDING = 4.dp
private const val INACTIVE_DOT_ALPHA = 0.3F

@Preview(showBackground = true)
@Composable
private fun PagerDotsIndicatorPreview() {
    MaterialTheme {
        PagerDotsIndicator(pageCount = 3, selectedPage = 1)
    }
}
