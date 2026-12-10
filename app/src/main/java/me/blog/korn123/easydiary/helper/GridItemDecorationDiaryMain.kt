package me.blog.korn123.easydiary.helper

import android.app.Activity
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import me.blog.korn123.easydiary.extensions.diaryMainSpanCount

/**
 * The spaces between the diary cards of the main grid, and the room the last row keeps at the bottom for what
 * stands over the list there: the bottom sheet, or the floating button that takes its place while it is put away.
 *
 * The room at the bottom belongs to every card of the last row, not to its last card alone: the grid is drawn in
 * two or more columns, so a card that alone made room would stop short of the card beside it and break the row's
 * bottom line.
 */
class GridItemDecorationDiaryMain(
    private val space: Int,
    private val activity: Activity,
    private val getBottomSheetHeightPx: () -> Int = { 0 },
) : RecyclerView.ItemDecoration() {
    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State,
    ) {
        val spanCount = activity.diaryMainSpanCount().coerceAtLeast(1)
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return
        val isTopColumn = position < spanCount
        val isStartColumn = position % spanCount == 0
        outRect.top = if (isTopColumn) 0 else space
        outRect.left = if (isStartColumn) 0 else space
        outRect.bottom =
            if (isInLastRow(position, parent.adapter?.itemCount ?: 0, spanCount)) {
                getBottomSheetHeightPx()
            } else {
                0
            }
    }

    companion object {
        /**
         * Whether [position] lies in the last row of a [spanCount] column grid that holds [itemCount] items, which
         * is where the room for the bottom sheet goes. That row is not always full, so its first item is the start
         * of the row that holds the last item.
         */
        fun isInLastRow(
            position: Int,
            itemCount: Int,
            spanCount: Int,
        ): Boolean {
            if (spanCount <= 0 || itemCount <= 0) return false
            if (position < 0 || position >= itemCount) return false
            val lastRowStart = (itemCount - 1) / spanCount * spanCount
            return position >= lastRowStart
        }
    }
}
