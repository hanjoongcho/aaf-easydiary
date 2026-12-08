package me.blog.korn123.easydiary.adapters

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.GridView
import androidx.viewpager.widget.ViewPager
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.DiarySymbol
import me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START
import me.blog.korn123.easydiary.presentation.symbol.SymbolCategories
import me.blog.korn123.easydiary.presentation.symbol.SymbolCategoryPage
import me.blog.korn123.easydiary.views.SlidingTabLayout

/**
 * The [android.support.v4.view.PagerAdapter] of the symbol picker: one page per [SymbolCategoryPage], each a grid of
 * symbols under the tab that names it.
 *
 * The pages come from [SymbolCategories], so the picker of the editor and the symbol filter picker show the same tabs
 * built from the same list. A page owns what can be done from it: tapping a symbol reports its sequence, tapping the
 * `+` tile reports the tab it should be added to, and a long press on a custom symbol asks to edit it. The last one is
 * the second way into the editor, next to the edit mark every custom tile carries (issue #353), so the picker stays
 * usable when a long press is not found or not delivered by the grid. The filter picker passes the two last
 * callbacks as null, because it reads the symbols without changing them.
 */
class SymbolPagerAdapter(
    val activity: Activity,
    private val pages: List<SymbolCategoryPage>,
    private val selectedSymbolSequence: Int = 0,
    private val onSymbolSelected: (Int) -> Unit,
    private val onAddSymbol: ((category: String) -> Unit)? = null,
    private val onEditSymbol: ((sequence: Int) -> Unit)? = null,
) : androidx.viewpager.widget.PagerAdapter() {
    /**
     * @return the number of pages to display
     */
    override fun getCount(): Int = pages.size

    /**
     * @return true if the value returned from [.instantiateItem] is the
     * same object as the [View] added to the [ViewPager].
     */
    override fun isViewFromObject(view: View, o: Any): Boolean = o === view

    // BEGIN_INCLUDE (pageradapter_getpagetitle)
    /**
     * Return the title of the item at `position`. This is important as what this method
     * returns is what is displayed in the [SlidingTabLayout].
     */
    override fun getPageTitle(position: Int): CharSequence? = pages[position].title
    // END_INCLUDE (pageradapter_getpagetitle)

    /**
     * Instantiate the [View] which should be displayed at `position`. Here we
     * inflate a layout from the apps resources and then change the text view to signify the position.
     */
    override fun instantiateItem(
        container: ViewGroup,
        position: Int,
    ): Any {
        val page = pages[position]
        // Inflate a new layout from our resources
        val view = activity.layoutInflater.inflate(R.layout.dialog_feeling, container, false)
        // Add the newly created View to the ViewPager
        container.addView(view)

        val symbolList = arrayListOf<DiarySymbol>()
        var selectedItemPosition = 0
        page.symbols.forEach { item ->
            symbolList.add(item)
            if (item.sequence == selectedSymbolSequence) selectedItemPosition = symbolList.size.minus(1)
        }

        val arrayAdapter = DiaryWeatherItemAdapter(activity, R.layout.item_weather, symbolList, onEditSymbol)
        val gridView = view.findViewById<GridView>(R.id.feelingSymbols)
        Handler(Looper.getMainLooper()).post { gridView.adapter = arrayAdapter }
        if (selectedItemPosition > 0) {
            gridView.post { gridView.setSelection(selectedItemPosition) }
        }
        gridView.setOnItemClickListener { parent, _, clickedPosition, _ ->
            val diarySymbol = parent.adapter.getItem(clickedPosition) as DiarySymbol
            when (diarySymbol.sequence) {
                SymbolCategories.ADD_SYMBOL_SEQUENCE -> page.category?.let { category -> onAddSymbol?.invoke(category) }
                else -> onSymbolSelected(diarySymbol.sequence)
            }
        }
        gridView.setOnItemLongClickListener { parent, _, longClickedPosition, _ ->
            val diarySymbol = parent.adapter.getItem(longClickedPosition) as DiarySymbol
            // Only a stored symbol can be edited: the built-in ones belong to the app and the + tile is not a symbol.
            if (diarySymbol.sequence >= SYMBOL_USER_CUSTOM_START && onEditSymbol != null) {
                onEditSymbol.invoke(diarySymbol.sequence)
                true
            } else {
                false
            }
        }
        // The grid scrolls, so a long press is what a tap cannot be: the mark of a custom tile is the sound way in,
        // and the long press on the whole tile is kept for the user who knows the picker from earlier versions.
        gridView.isLongClickable = true
        return view
    }

    /**
     * Destroy the item from the [ViewPager]. In our case this is simply removing the
     * [View].
     */
    override fun destroyItem(
        container: ViewGroup,
        position: Int,
        `object`: Any,
    ) {
        container.removeView(`object` as View)
    }
}
