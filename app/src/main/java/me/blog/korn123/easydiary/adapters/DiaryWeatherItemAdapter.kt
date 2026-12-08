package me.blog.korn123.easydiary.adapters

import android.content.res.ColorStateList
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.widget.ImageViewCompat
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.DiarySymbol
import me.blog.korn123.easydiary.extensions.adjustAlpha
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.helper.SYMBOL_USER_CUSTOM_START
import me.blog.korn123.easydiary.presentation.symbol.SymbolCategories
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * Created by CHO HANJOONG on 2017-03-16.
 * Refactored code on 2019-12-26.
 *
 * The grid of one tab of the symbol picker (issue #352).
 *
 * A stored custom symbol carries an edit mark in the corner of its tile (issue #353): tapping it opens the editor,
 * where the symbol is renamed, moved or deleted. The mark is how the picker says out loud what a long press does, and
 * it is offered only where [onEditSymbol] is given, so the read-only symbol filter picker has no mark.
 */
class DiaryWeatherItemAdapter(
    context: Context,
    private val layoutResourceId: Int,
    private val mList: List<DiarySymbol>,
    private val onEditSymbol: ((sequence: Int) -> Unit)? = null,
) : ArrayAdapter<DiarySymbol>(context, layoutResourceId, mList) {
    override fun getView(
        position: Int,
        convertView: View?,
        parent: ViewGroup,
    ): View = initRow(position, convertView, parent)

    override fun getDropDownView(
        position: Int,
        convertView: View?,
        parent: ViewGroup,
    ): View? = initRow(position, convertView, parent)

    private fun initRow(
        position: Int,
        convertView: View?,
        parent: ViewGroup,
    ): View {
        val itemView: View = convertView ?: LayoutInflater.from(parent.context).inflate(this.layoutResourceId, parent, false)

        when (itemView.tag is ViewHolder) {
            true -> {
                itemView.tag as ViewHolder
            }

            false -> {
                val viewHolder =
                    ViewHolder(
                        itemView.findViewById(R.id.text1),
                        itemView.findViewById(R.id.imageView1),
                        itemView.findViewById(R.id.item_holder),
                        itemView.findViewById(R.id.customSymbolEdit),
                    )
                itemView.tag = viewHolder
                viewHolder
            }
        }.run {
            textView1.setTextColor(context.config.textColor)
            FontUtils.setFontsTypeface(context, null, item_holder)
            val symbol = mList[position]
            if (symbol.sequence == SymbolCategories.ADD_SYMBOL_SEQUENCE) {
                // The + tile the category tab ends with (issue #352): the add icon in the text color and no name,
                // because the tile adds a picture the user has not named yet. The name line is gone rather than
                // empty, so the icon sits in the middle of the tile instead of being pushed up by the height of a
                // line that shows nothing (issue #353).
                imageView1.setImageResource(R.drawable.ic_symbol_add)
                ImageViewCompat.setImageTintList(imageView1, ColorStateList.valueOf(context.config.textColor))
                imageView1.visibility = View.VISIBLE
                textView1.text = ""
                textView1.visibility = View.GONE
            } else {
                FlavorUtils.initWeatherView(context, imageView1, symbol.sequence, false)
                ImageViewCompat.setImageTintList(imageView1, null)
                textView1.text = symbol.description
                textView1.visibility = View.VISIBLE
                imageView1.visibility = if (symbol.sequence == 0) View.GONE else View.VISIBLE
            }

            // The edit mark of a stored custom symbol (issue #353): it opens the editor on a tap, so renaming,
            // moving and deleting a symbol do not depend on the user finding a long press.
            val editSymbol = onEditSymbol
            if (symbol.sequence >= SYMBOL_USER_CUSTOM_START && editSymbol != null) {
                // The mark is drawn in the colors of the theme, like the name under the tile: the pencil in
                // `textColor`, and the disk behind it in `backgroundColor` so a dark pencil of a light theme stays
                // readable on the picture of the symbol, and a light one of a dark theme does too.
                ImageViewCompat.setImageTintList(customSymbolEdit, ColorStateList.valueOf(context.config.textColor))
                ViewCompat.setBackgroundTintList(
                    customSymbolEdit,
                    ColorStateList.valueOf(context.config.backgroundColor.adjustAlpha(EDIT_BADGE_SCRIM_ALPHA)),
                )
                customSymbolEdit.visibility = View.VISIBLE
                customSymbolEdit.setOnClickListener { editSymbol.invoke(symbol.sequence) }
            } else {
                customSymbolEdit.visibility = View.GONE
                customSymbolEdit.setOnClickListener(null)
            }
        }

        return itemView
    }

    private class ViewHolder(
        val textView1: TextView,
        val imageView1: ImageView,
        val item_holder: LinearLayout,
        val customSymbolEdit: ImageView,
    )

    companion object {
        /**
         * How much of the background color the disk behind the edit mark takes.
         *
         * The pictures of the symbols are any color, so the mark sits on a scrim of its own; the theme background
         * behind it is what the pencil of the theme is drawn to stand on.
         */
        private const val EDIT_BADGE_SCRIM_ALPHA = 0.85F
    }
}
