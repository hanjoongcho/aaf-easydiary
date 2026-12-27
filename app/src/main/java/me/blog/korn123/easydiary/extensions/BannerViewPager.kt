package me.blog.korn123.easydiary.extensions

import android.view.View
import androidx.lifecycle.Lifecycle
import com.zhpan.bannerview.BannerViewPager
import com.zhpan.bannerview.constants.IndicatorGravity
import com.zhpan.bannerview.constants.PageStyle
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.views.FigureIndicatorView

/**
 * Sets a dashboard row up the way the diary banner pages: no card peeks at the left edge and the next card shows at
 * the right edge by 20dp, the pager's default page transformer is removed as on the diary banner, the row loops back
 * to the first card after the last one, and the same figure indicator in the primary color states which card of the
 * row is on screen.
 *
 * A row whose cards are the pages of one `BannerViewPager` — the ranking, the statistics and the backup history rows of
 * the dashboard — is set up here, so every row of the page pages in the same way as the diary banner. The row's
 * height stays fixed — by the layout or by the tallest card its screen measures — instead of changing as it is
 * paged.
 *
 * @param cardCount how many cards the row has. A row of a single card does not loop, keeps no page margin or reveal
 *   and states no position, so nothing peeks at its edge and it does not state `1/1` under a card that has nowhere to
 *   be paged to.
 */
fun <T> BannerViewPager<T>.applyDashboardRowStyle(
    lifecycle: Lifecycle,
    cardCount: Int,
) {
    val isPaged = cardCount > 1
    val revealWidth = if (isPaged) resources.getDimensionPixelSize(R.dimen.dashboard_pager_reveal_width) else 0
    registerLifecycleObserver(lifecycle)
    setAutoPlay(false)
    setCanLoop(isPaged)
    setInterval(3000)
    setScrollDuration(1000)
    setPageMargin(0)
    setPageStyle(PageStyle.MULTI_PAGE_SCALE)
    setRevealWidth(0, revealWidth)
    removeDefaultPageTransformer()
    FigureIndicatorView(context).apply {
        setRadius(resources.getDimensionPixelOffset(R.dimen.dp_18))
        setTextSize(context.spToPixelFloatValue(12F).toInt())
        setBackgroundColor(context.config.primaryColor)
        setIndicatorGravity(IndicatorGravity.END)
        setIndicatorView(this)
    }
    // The pager builds an indicator of its own for a row that is given none, so a row of a single card states no
    // position by hiding the indicator rather than by never setting one.
    setIndicatorVisibility(if (isPaged) View.VISIBLE else View.GONE)
}

/**
 * The width a page of a dashboard row gets once the row is laid out.
 *
 * `BannerViewPager` pads the ViewPager2 inside it by the reveal width on the left and right, so a page of a row
 * whose cards are paged is narrower than the row by the right reveal (20dp) and the page margin (0dp); nothing is
 * kept on the left. A row of a single card has neither and its page fills the whole row. The screens that keep a row
 * as tall as its tallest card measure that card at this width.
 */
fun BannerViewPager<*>.dashboardPageWidth(cardCount: Int): Int {
    val isPaged = cardCount > 1
    val revealWidth = if (isPaged) resources.getDimensionPixelSize(R.dimen.dashboard_pager_reveal_width) else 0
    return width - paddingStart - paddingEnd - revealWidth
}
