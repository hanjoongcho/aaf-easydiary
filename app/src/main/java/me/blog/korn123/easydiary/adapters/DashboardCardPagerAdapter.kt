package me.blog.korn123.easydiary.adapters

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

/**
 * The cards of one dashboard row, paged one at a time.
 *
 * The dashboard used to lay its ranking and chart cards out in a `HorizontalScrollView`, which came to rest
 * wherever the finger left it, with two cards half cut off. Each row is a `ViewPager2` now and every card is a page
 * of its own, so a swipe lands on one card. Each lambda builds the card the row used to `replace()` into the
 * activity, with the arguments it was given then, and the pager creates it only when its page is reached.
 */
class DashboardCardPagerAdapter(
    activity: FragmentActivity,
    private val cards: List<() -> Fragment>,
) : FragmentStateAdapter(activity) {
    override fun getItemCount(): Int = cards.size

    override fun createFragment(position: Int): Fragment = cards[position]()
}
