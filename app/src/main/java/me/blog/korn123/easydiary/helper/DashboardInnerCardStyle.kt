package me.blog.korn123.easydiary.helper

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

/**
 * The flat inner card surface the dashboard inner cards are unified on (issue #454).
 *
 * A dashboard card holds inner cards — the ranking grid, the daily symbol chips and filter button, the backup
 * history cards, the D-Day cards, the streak rule chips and the compact tag chips. They all take the look of the
 * day segment cells of the reference `WritingTimeChart`: an 8dp corner (`ROUNDED_CORNER_SHAPE_SIZE`), the primary
 * color at 6% alpha, no shadow and no border. The tint is translucent, so it is drawn over the outer dashboard
 * card's background color (`Config.backgroundColor`).
 *
 * The Dark preset has a black primary color (`#000000`) on a near-gray background (`#464646`), and 6% of black over
 * it moves the surface by only a few levels (`#464646` -> `#424242`), so a card would have no edge at all without
 * the shadow and the border it used to carry. When the background is dark (`luminance() < 0.35F`, the same threshold
 * the calendar and the statistics charts read a background as dark with) and the primary color is near-black
 * (`luminance() < 0.05F`), the tint is taken from the text color instead, which lifts the card the way the primary
 * tint does on the light presets (`#464646` -> `#4D4D4D` on Dark). A dark primary color on a light background, such
 * as Brown (`#5D4037` on `#F2ECDF`), still tints with the primary color.
 *
 * Both the XML inner cards (`card_dashboard_inner`, `FixedCardView.dashboardInnerCard`) and the Compose inner cards
 * (D-Day, streak rule chips, compact tag chips) read the tint from here, so every dashboard inner card has one
 * surface.
 */
object DashboardInnerCardStyle {
    /** `SEGMENT_CELL_TINT_ALPHA` of the reference `WritingTimeChart` cells: the flat tint of an inner card. */
    const val TINT_ALPHA = 0.06F

    /** A background this dark would swallow the colors of a state badge on it and a primary tint of a dark primary. */
    const val DARK_BACKGROUND_LUMINANCE = 0.35F

    /**
     * A primary color this dark (the black of the Dark preset is 0, Brown `#5D4037` is about 0.06) cannot tint a
     * dark background at 6% alpha, so it falls back to the text color tint on a dark background.
     */
    const val DARK_PRIMARY_LUMINANCE = 0.05F

    /** The ARGB tint, alpha included, an inner card surface is painted with. */
    fun tintColor(
        backgroundColor: Int,
        primaryColor: Int,
        textColor: Int,
    ): Int {
        val isDarkBackground = ColorUtils.calculateLuminance(backgroundColor) < DARK_BACKGROUND_LUMINANCE
        val isDarkPrimary = ColorUtils.calculateLuminance(primaryColor) < DARK_PRIMARY_LUMINANCE
        val tintColor = if (isDarkBackground && isDarkPrimary) textColor else primaryColor
        return ColorUtils.setAlphaComponent(tintColor, (TINT_ALPHA * 255F).roundToInt())
    }

    /** The Compose color of [tintColor]. */
    fun tint(
        backgroundColor: Color,
        primaryColor: Color,
        textColor: Color,
    ): Color = Color(tintColor(backgroundColor.toArgb(), primaryColor.toArgb(), textColor.toArgb()))
}
