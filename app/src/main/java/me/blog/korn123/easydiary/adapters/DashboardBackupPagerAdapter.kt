package me.blog.korn123.easydiary.adapters

import android.content.Context
import android.view.View
import android.view.ViewGroup
import com.zhpan.bannerview.BaseBannerAdapter
import com.zhpan.bannerview.BaseViewHolder
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.databinding.PageDashboardBackupDriveBinding
import me.blog.korn123.easydiary.databinding.PageDashboardBackupLocalBinding
import me.blog.korn123.easydiary.extensions.applyDashboardCardStyle
import me.blog.korn123.easydiary.extensions.fillPagerPage
import me.blog.korn123.easydiary.extensions.initTextSize
import me.blog.korn123.easydiary.extensions.storedTimeFormat
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.views.FixedCardView
import java.text.SimpleDateFormat

/**
 * One card of the dashboard's backup history row: the backup it states and the layout that states it.
 *
 * The row states the Google Drive backup history and the local device backup history. Only the local card is a page of
 * a build without Google Drive (`BuildConfig.IS_FOSS`), so the row is one card wide there.
 */
sealed class DashboardBackupCard(
    val layoutId: Int,
) {
    class GoogleDrive(
        val diaryBackupMillis: Long,
        val photoBackupMillis: Long,
    ) : DashboardBackupCard(R.layout.page_dashboard_backup_drive)

    class Local(
        val diaryBackupMillis: Long,
        val fullBackupMillis: Long,
    ) : DashboardBackupCard(R.layout.page_dashboard_backup_local)
}

/**
 * The backup history row of the dashboard: the Google Drive card and the local device card as the pages of one
 * `BannerViewPager`, the way the diary cards, the ranking and the statistics rows page.
 *
 * The row used to be a `HorizontalScrollView` of the cards side by side — one card in a build without Google Drive —
 * each at a width `DashBoardSummaryFragment` set by hand, which came to rest wherever a finger left it with the card
 * after it half cut off. A card is a page bound by the pager now, and the fragment that holds the row keeps the times
 * it states. A card is bound by the pager rather than by a fragment, so the card styling the activity applies to its
 * own views is applied here as well — a page built after `EasyDiaryActivity.onResume()`, or one the pager keeps and
 * binds again, then looks like every other card.
 */
class DashboardBackupPagerAdapter(
    val cards: List<DashboardBackupCard>,
) : BaseBannerAdapter<DashboardBackupCard>() {
    override fun getViewType(position: Int): Int = position

    override fun getLayoutId(viewType: Int): Int = cards[viewType].layoutId

    /** A backup card is a page of the row, so it fills the page area rather than its own content. */
    override fun createViewHolder(
        parent: ViewGroup,
        itemView: View,
        viewType: Int,
    ): BaseViewHolder<DashboardBackupCard> {
        itemView.fillPagerPage()
        return super.createViewHolder(parent, itemView, viewType)
    }

    override fun bindData(
        holder: BaseViewHolder<DashboardBackupCard>,
        data: DashboardBackupCard,
        position: Int,
        pageSize: Int,
    ) {
        val itemView = holder.itemView
        (itemView as? FixedCardView)?.applyDashboardCardStyle()
        // A page the pager binds after the activity's own `initTextSize` walk, or binds again as it comes back,
        // reads the font size setting here so the backup card never falls back to the layout's fixed sizes (#615).
        (itemView as? ViewGroup)?.let { itemView.context.initTextSize(it) }
        when (data) {
            is DashboardBackupCard.GoogleDrive ->
                PageDashboardBackupDriveBinding.bind(itemView).run {
                    diaryBackupUsingGMS.text = backupTime(itemView.context, data.diaryBackupMillis)
                    attachedPhotoBackupUsingGMS.text = backupTime(itemView.context, data.photoBackupMillis)
                }

            is DashboardBackupCard.Local ->
                PageDashboardBackupLocalBinding.bind(itemView).run {
                    diaryBackupLocal.text = backupTime(itemView.context, data.diaryBackupMillis)
                    fullBackupLocal.text = backupTime(itemView.context, data.fullBackupMillis)
                }
        }
    }

    /** The time a backup was taken, or the card's guide message while there is no backup of that kind yet. */
    private fun backupTime(
        context: Context,
        backupMillis: Long,
    ): String =
        when {
            backupMillis > 0L ->
                DateUtils.getDateTimeStringFromTimeMillis(
                    backupMillis,
                    SimpleDateFormat.FULL,
                    SimpleDateFormat.FULL,
                    timeFormatMode = context.storedTimeFormat(),
                )

            else -> context.getString(R.string.dashboard_backup_guide_message)
        }
}
