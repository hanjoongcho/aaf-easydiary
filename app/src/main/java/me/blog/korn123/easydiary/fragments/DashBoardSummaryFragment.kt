package me.blog.korn123.easydiary.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.doOnLayout
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import com.zhpan.bannerview.BannerViewPager
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.adapters.DashboardBackupCard
import me.blog.korn123.easydiary.adapters.DashboardBackupPagerAdapter
import me.blog.korn123.easydiary.databinding.FragmentDashboardSummaryBinding
import me.blog.korn123.easydiary.extensions.applyDashboardCardStyle
import me.blog.korn123.easydiary.extensions.applyDashboardRowStyle
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.isGmsOrLabFlavor

/**
 * The backup history row of the dashboard: the Google Drive backup history and the local device backup history as the
 * pages of one `BannerViewPager` (`DashboardBackupPagerAdapter`), the way the diary cards, the ranking and the
 * statistics rows of the page are paged.
 *
 * A build without Google Drive (`BuildConfig.IS_FOSS`) has no Google Drive backup, so its row is the local card alone:
 * the page is given no reveal and the row states no position, because there is only the one card to show.
 */
class DashBoardSummaryFragment : Fragment() {
    private lateinit var binding: FragmentDashboardSummaryBinding

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = FragmentDashboardSummaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        val context = requireContext()
        val cards =
            mutableListOf<DashboardBackupCard>().apply {
                if (requireActivity().isGmsOrLabFlavor()) {
                    add(DashboardBackupCard.GoogleDrive(context.config.diaryBackupGoogle, context.config.photoBackupGoogle))
                }
                add(DashboardBackupCard.Local(context.config.diaryBackupLocal))
            }
        // A row of a single card shows nothing at its edge and states no position.
        val isPaged = cards.size > 1
        val revealWidth = if (isPaged) resources.getDimensionPixelSize(R.dimen.dashboard_pager_reveal_width) else 0

        @Suppress("UNCHECKED_CAST")
        (binding.backupPager as BannerViewPager<DashboardBackupCard>).apply {
            applyDashboardRowStyle(lifecycle, revealWidth = revealWidth, showIndicator = isPaged)
            adapter = DashboardBackupPagerAdapter(cards)
            create(cards)
            // A page fills the row, so the row keeps the room of the tallest card once it knows the width a page gets.
            doOnLayout { keepTallestBackupPageHeight(cards, revealWidth) }
        }
    }

    /**
     * Keeps the backup history row as tall as its tallest card.
     *
     * A card is a page that fills the row, so the height the row is given is the height of every card in it. The
     * Google Drive card states two backups and the local card one, so the row keeps the room of the taller card
     * instead of cutting the bottom of it or growing and shrinking as it is paged and moving the ranking and
     * statistics rows under it. The room is measured from the card layout at the width the row gives a page, because
     * its height follows the font setting the writer chose.
     */
    private fun keepTallestBackupPageHeight(
        cards: List<DashboardBackupCard>,
        revealWidth: Int,
    ) {
        val pager = binding.backupPager
        val pageWidth = pager.width - pager.paddingStart - pager.paddingEnd - revealWidth
        if (pageWidth <= 0) return

        val inflater = LayoutInflater.from(requireContext())
        val tallest =
            cards.maxOf { card ->
                val page = inflater.inflate(card.layoutId, pager, false) as ViewGroup
                // A page is styled by its adapter when it is bound; the measured copy takes the same styling so it is
                // asked for the room the card takes on screen.
                page.applyDashboardCardStyle()
                page.measure(
                    View.MeasureSpec.makeMeasureSpec(pageWidth, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                )
                val margins =
                    (page.layoutParams as? ViewGroup.MarginLayoutParams)?.let { it.topMargin + it.bottomMargin } ?: 0
                page.measuredHeight + margins
            }
        if (tallest > 0 && tallest != pager.layoutParams.height) {
            pager.updateLayoutParams { height = tallest }
        }
    }
}
