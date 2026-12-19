package me.blog.korn123.easydiary.extensions

import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.zhpan.bannerview.BannerViewPager
import com.zhpan.bannerview.constants.IndicatorGravity
import com.zhpan.bannerview.constants.PageStyle
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.views.FigureIndicatorView

/**
 * Sets a dashboard row up the way the diary cards at the top of the dashboard page: the card on screen fills the row,
 * the card after it shows at the edge, nothing plays or loops back on its own, and the same figure indicator in the
 * primary color states which card of the row is on screen.
 *
 * A row whose cards are the pages of one `BannerViewPager` — the ranking, the statistics and the backup history rows of
 * the dashboard — is set up here, so every row of the page pages in the same way.
 *
 * @param revealWidth how much of the card after the one on screen shows at the edge, in pixels. A row of a single card
 *   is given `0`, so nothing peeks at its edge.
 * @param showIndicator whether the row states its position with the figure indicator. A row of a single card is given
 *   `false`, so it does not state `1/1` under a card that has nowhere to be paged to.
 */
fun <T> BannerViewPager<T>.applyDashboardRowStyle(
    lifecycle: Lifecycle,
    revealWidth: Int = resources.getDimensionPixelSize(R.dimen.dashboard_pager_reveal_width),
    showIndicator: Boolean = true,
) {
    registerLifecycleObserver(lifecycle)
    setAutoPlay(false)
    setCanLoop(false)
    setInterval(3000)
    setScrollDuration(300)
    setPageMargin(0)
    setPageStyle(PageStyle.MULTI_PAGE_SCALE)
    setRevealWidth(0, revealWidth)
    removeDefaultPageTransformer()
    setIndicatorView(
        FigureIndicatorView(context).apply {
            setTextSize(context.spToPixelFloatValue(12F).toInt())
            setBackgroundColor(context.config.primaryColor)
            setIndicatorGravity(IndicatorGravity.END)
        },
    )
    // The pager builds an indicator of its own for a row that is given none, so a row of a single card states no
    // position by hiding the indicator rather than by never setting one.
    setIndicatorVisibility(if (showIndicator) View.VISIBLE else View.GONE)
}

/**
 * Asks the `ViewPager2` inside this pager to lay its pages out and measure them again, so a pager whose height wraps
 * its content takes the height of the card now on screen.
 *
 * A pager measures its pages once and keeps that size while swiping, and the diary cards of the dashboard differ in
 * height. Notifying the adapter (`notifyDataSetChanged()`) measures them again too, but it rebinds every page and
 * dropped the pages beside the one on screen at the loop edges, so the two cards at the edges need this instead.
 */
fun BannerViewPager<*>.requestPageMeasure() {
    // BannerViewPager inflates the library's ViewPager2 into itself, and the ViewPager2 holds its RecyclerView as its
    // only child. A request on the ViewPager2 alone keeps the size the RecyclerView already measured, so both are
    // asked to lay out again.
    val viewPager = (0 until childCount).firstNotNullOfOrNull { getChildAt(it) as? ViewPager2 } ?: return
    viewPager.requestLayout()
    (viewPager.getChildAt(0) as? RecyclerView)?.requestLayout()
}
