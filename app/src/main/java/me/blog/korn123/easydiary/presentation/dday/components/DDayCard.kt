package me.blog.korn123.easydiary.presentation.dday.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.darkenColor
import me.blog.korn123.easydiary.extensions.innerCardDarkenFactor
import me.blog.korn123.easydiary.presentation.components.SimpleText

/**
 * One card of the D-Day list of the dashboard.
 *
 * It is drawn the way `item_dday.xml` and `item_dday_add.xml` drew it inside the recycler: the same inner card of
 * the dashboard (the theme background a little darker, a 10dp corner, a 3dp shadow and a margin around it that the
 * recycler item set at 3dp and that is 5dp now, so two cards of a line sit 10dp apart) and the same font of the app.
 * A tap opens the dialog of the fragment, which adds a D-Day for the `ADD` card and changes or deletes one for a
 * stored card.
 *
 * A stored D-Day is one line of a title, the target date with its weekday under it and, at the right edge under the
 * date, one status badge: the remaining days in the color of their state — today orange, a day that has passed red, a
 * day still to come green — beside a dot of the same color. The card has always carried the three states at once as
 * three lights, two of them almost invisible; one badge states the state the card is actually in, and leaves the
 * remaining days as the boldest line of the card.
 *
 * The `ADD` card stays the small card it was: one label so it stands out beside the much taller stored cards, which
 * is why it is not given the height of its line ([DdayCardFlow]) nor the padding of a stored card.
 *
 * The content follows the minimum constraints the card is measured with: a card of the wrap mode is given the free
 * width of its line as a minimum ([DdayCardFlow]), and the box hands that width down to the content so the status
 * badge of a stored D-Day ends at the right edge of the card and not at the end of the text above it. A card of the
 * horizontal list has no minimum and keeps the width its content asks for.
 */
@Composable
fun DdayCard(
    item: DDayCardItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val config = context.config
    val shape = RoundedCornerShape(CARD_CORNER_RADIUS)
    val cardColor = Color(config.backgroundColor.darkenColor(context.innerCardDarkenFactor()))
    val textColor = Color(config.textColor)

    Box(
        modifier =
            modifier
                // The margin around the compat padded card, a little wider than the recycler item had it, and the
                // room the shadow is drawn in, so the cards of a line stay apart without a spacing of their own.
                .padding(CARD_MARGIN)
                .shadow(elevation = CARD_ELEVATION, shape = shape)
                .clip(shape)
                .background(cardColor)
                // A hairline of the text color, so the card keeps an edge of its own on a background that is close
                // to it: a white card of a light theme and a near-gray card of a dark theme both need it.
                .border(width = CARD_BORDER_WIDTH, color = textColor.copy(alpha = CARD_BORDER_ALPHA), shape = shape)
                .clickable(onClick = onClick)
                .padding(if (item.isNewItem) NEW_ITEM_CONTENT_PADDING else CARD_CONTENT_PADDING),
        // Off, the content of a card widened by its line would keep the width it asks for and stay at the start of
        // the card, so `Modifier.align(Alignment.End)` of the status badge would align to the text and not to the
        // card. On, the content is as wide as the card is, and a card with no minimum width is unchanged.
        propagateMinConstraints = true,
    ) {
        when (item.isNewItem) {
            true -> DdayAddLabel(textColor = textColor)
            false -> DdayContent(item = item, textColor = textColor, cardColor = cardColor)
        }
    }
}

/** The `ADD` card: one label, smaller padding and so a shorter card than a stored D-Day has. */
@Composable
private fun DdayAddLabel(textColor: Color) {
    val density = LocalDensity.current
    val textSize = with(density) { ADD_LABEL_TEXT_SIZE_SP.sp.toPx() }

    SimpleText(
        text = stringResource(R.string.dashboard_dday_add),
        fontSize = textSize,
        fontColor = textColor,
        maxLines = 1,
        lineSpacingScaleFactor = 1F,
    )
}

/**
 * The title, the target date under it and, at the right edge under the date, the status badge of the card.
 *
 * The title and the date are the same size and are told apart by weight and color instead: the title is the bold,
 * crisp line of the card, and the date is the plain weight of the app at 65% alpha, so it reads as the second line
 * of the title rather than as a line of its own even at the same size. The badge stands a little apart under the
 * date so the state of the D-Day reads before the details of it. The title is the only line that may be cut short,
 * and it is cut at the width the card got, so a long title of a card that fills its line hides the end of the name
 * instead of widening the card past the card of the dashboard.
 */
@Composable
private fun DdayContent(
    item: DDayCardItem,
    textColor: Color,
    cardColor: Color,
) {
    val density = LocalDensity.current
    val titleSize = with(density) { TITLE_TEXT_SIZE_SP.sp.toPx() }
    val targetDateSize = with(density) { TARGET_DATE_TEXT_SIZE_SP.sp.toPx() }
    val dayRemainingSize = with(density) { DAY_REMAINING_TEXT_SIZE_SP.sp.toPx() }

    Column {
        SimpleText(
            text = item.title,
            fontSize = titleSize,
            fontWeight = FontWeight.Bold,
            fontColor = textColor,
            maxLines = 1,
            lineSpacingScaleFactor = 1F,
        )
        SimpleText(
            text = item.targetDate,
            modifier = Modifier.padding(top = TITLE_TARGET_DATE_SPACING),
            fontSize = targetDateSize,
            alpha = TARGET_DATE_ALPHA,
            fontColor = textColor,
            maxLines = 1,
            lineSpacingScaleFactor = 1F,
        )
        DdayStatusBadge(
            text = item.dayRemaining,
            color = ddayStatusColor(item.highlight, cardColor),
            fontSize = dayRemainingSize,
            modifier =
                Modifier
                    .align(Alignment.End)
                    .padding(top = TARGET_DATE_STATUS_SPACING),
        )
    }
}

/**
 * The state of a D-Day: one dot and the remaining days, in the color of the state, on a faint tint of that same
 * color.
 *
 * The tint is what ties the two together as one badge instead of a dot followed by text. The dot is filled and keeps
 * the color of the state at full strength, so the badge says what the card is before the remaining days are read.
 */
@Composable
private fun DdayStatusBadge(
    text: String,
    color: Color,
    fontSize: Float,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clip(CircleShape)
                .background(color.copy(alpha = STATUS_BADGE_TINT_ALPHA))
                .padding(horizontal = STATUS_BADGE_HORIZONTAL_PADDING, vertical = STATUS_BADGE_VERTICAL_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(STATUS_DOT_SIZE)
                    .background(color = color, shape = CircleShape),
        )
        Spacer(modifier = Modifier.width(STATUS_DOT_SPACING))
        SimpleText(
            text = text,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            fontColor = color,
            maxLines = 1,
            lineSpacingScaleFactor = 1F,
        )
    }
}

/**
 * The color the state of a D-Day is written in on the card it is drawn on.
 *
 * A red, orange or green that reads on a light card turns muddy on the near-gray card of a dark theme, the way the
 * red and blue of the calendar did, so a dark card takes lifted versions of the same three colors (the same
 * threshold the calendar and the statistics charts read a background as dark with).
 */
private fun ddayStatusColor(
    highlight: DDayHighlight,
    cardColor: Color,
): Color {
    val isDarkCard = cardColor.luminance() < DARK_CARD_LUMINANCE
    return when (highlight) {
        DDayHighlight.ELAPSED -> if (isDarkCard) STATUS_RED_ON_DARK else STATUS_RED
        DDayHighlight.TODAY -> if (isDarkCard) STATUS_ORANGE_ON_DARK else STATUS_ORANGE
        DDayHighlight.UPCOMING -> if (isDarkCard) STATUS_GREEN_ON_DARK else STATUS_GREEN
    }
}

/** The inner card of `card_dashboard_inner`, the card the D-Day list has always been drawn in. */
private val CARD_CORNER_RADIUS = 10.dp

/** `android:cardElevation` and the `MarginLayoutParams` margin of the recycler item, as `updateCardViewPolicy` set them. */
private val CARD_ELEVATION = 3.dp

/** Wider than the 3dp margin the recycler item set, so that two cards of a line sit 10dp apart instead of 6dp. */
private val CARD_MARGIN = 6.dp

/** The hairline that keeps the edge of the card, and how faint it is. */
private val CARD_BORDER_WIDTH = 1.dp
private const val CARD_BORDER_ALPHA = 0.08F

/** `card_contents_padding`: the padding of a stored D-Day card, a little tighter than the recycler item had. */
private val CARD_CONTENT_PADDING = PaddingValues(horizontal = 14.dp, vertical = 12.dp)

/** `dashboard_card_padding` left and right and the 5dp of the card style above and below: the padding of the `ADD` card. */
private val NEW_ITEM_CONTENT_PADDING = PaddingValues(horizontal = 10.dp, vertical = 5.dp)

/**
 * `basic_text_medium`, and the sizes the three lines of a stored card take from it: the title and the target date
 * take it, so the two lines differ by weight and alpha rather than by size, and the remaining days sit one step
 * under them in the badge.
 */
private const val ADD_LABEL_TEXT_SIZE_SP = 15F
private const val TITLE_TEXT_SIZE_SP = 15F
private const val TARGET_DATE_TEXT_SIZE_SP = TITLE_TEXT_SIZE_SP
private const val DAY_REMAINING_TEXT_SIZE_SP = 14F
private const val TARGET_DATE_ALPHA = 0.65F

/**
 * The room the lines of a stored card are set apart with.
 *
 * The date stays close to the title it belongs to - the two are the same size, so a small gap and the softer color
 * are what keep them two lines instead of one - and the status badge stands further below so it reads as the state
 * of the whole card rather than as a third line of the same block.
 */
private val TITLE_TARGET_DATE_SPACING = 4.dp
private val TARGET_DATE_STATUS_SPACING = 8.dp

/** The dot of the status badge and the room between it and the remaining days. */
private val STATUS_DOT_SIZE = 6.dp
private val STATUS_DOT_SPACING = 4.dp
private val STATUS_BADGE_HORIZONTAL_PADDING = 8.dp
private val STATUS_BADGE_VERTICAL_PADDING = 2.dp
private const val STATUS_BADGE_TINT_ALPHA = 0.14F

/** A card surface this dark would swallow the colors of the three states. */
private const val DARK_CARD_LUMINANCE = 0.35F

/** `bg_circle_red`, `bg_circle_orange` and `bg_circle_green`, deepened enough to be read as text on a light card. */
private val STATUS_RED = Color(0xFFD32F2F)
private val STATUS_ORANGE = Color(0xFFD35400)
private val STATUS_GREEN = Color(0xFF2E7D32)

/** The same three state colors lifted for the card of a dark theme, as the calendar lifts its red and blue. */
private val STATUS_RED_ON_DARK = Color(0xFFFF8A80)
private val STATUS_ORANGE_ON_DARK = Color(0xFFFFB74D)
private val STATUS_GREEN_ON_DARK = Color(0xFF81C784)
