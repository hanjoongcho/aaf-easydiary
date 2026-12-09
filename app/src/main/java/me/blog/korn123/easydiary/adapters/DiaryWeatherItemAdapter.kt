package me.blog.korn123.easydiary.adapters

import android.content.res.ColorStateList
import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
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
 * Only the parts of a tile that a tap does something on answer it (issue #353): the circle around the symbol picks the
 * symbol, and the edit mark of a stored custom symbol opens the editor, where the symbol is renamed, moved or deleted.
 * The padding of the cell in between and around them, and the name under the tile, answer nothing, so the color of the
 * grid never covers a whole cell for a tap. The mark is how the picker says out loud what a long press does, and it is
 * offered only where [onEditSymbol] is given, so the read-only symbol filter picker has no mark.
 *
 * A tap ripples in a circle on the symbol and on the mark, not over the whole cell: both circles are tinted here with
 * the text color of the theme, which stays visible whatever background color the user chose.
 */
class DiaryWeatherItemAdapter(
    context: Context,
    private val layoutResourceId: Int,
    private val mList: List<DiarySymbol>,
    private val onSymbolClick: (symbol: DiarySymbol) -> Unit,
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
                        itemView.findViewById(R.id.symbolRipple),
                        itemView.findViewById(R.id.customSymbolEdit),
                        itemView.findViewById(R.id.customSymbolEditIcon),
                    )
                itemView.tag = viewHolder
                viewHolder
            }
        }.run {
            textView1.setTextColor(context.config.textColor)
            FontUtils.setFontsTypeface(context, null, item_holder)
            // The ripple of the tile follows the theme like the name under it, so it is visible on the background
            // color the user chose: the text color at a fifth of its alpha, in the circle `item_weather` bounds it to.
            applySymbolRipple(symbolRipple.background)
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

            // The circle of the symbol is the whole target of picking it (issue #353): the grid under the tile no
            // longer answers a tap, so the empty padding of a cell does nothing and a tap that lands on it neither
            // picks a symbol nor ripples. The circle names itself for a screen reader, since the name under the tile
            // is outside it.
            symbolRipple.contentDescription =
                if (symbol.sequence == SymbolCategories.ADD_SYMBOL_SEQUENCE) {
                    context.getString(R.string.custom_symbol_add_title)
                } else {
                    symbol.description
                }
            symbolRipple.setOnClickListener { onSymbolClick.invoke(symbol) }

            // The edit mark of a stored custom symbol (issue #353): it opens the editor on a tap, so renaming,
            // moving and deleting a symbol do not depend on the user finding a long press.
            val editSymbol = onEditSymbol
            if (symbol.sequence >= SYMBOL_USER_CUSTOM_START && editSymbol != null) {
                // The mark is drawn in the colors of the theme, like the name under the tile: the pencil in
                // `textColor`, and the disk behind it in `backgroundColor` so a dark pencil of a light theme stays
                // readable on the picture of the symbol, and a light one of a dark theme does too.
                ImageViewCompat.setImageTintList(customSymbolEditIcon, ColorStateList.valueOf(context.config.textColor))
                ViewCompat.setBackgroundTintList(
                    customSymbolEditIcon,
                    ColorStateList.valueOf(context.config.backgroundColor.adjustAlpha(EDIT_BADGE_SCRIM_ALPHA)),
                )
                customSymbolEdit.visibility = View.VISIBLE
                customSymbolEdit.setOnClickListener { editSymbol.invoke(symbol.sequence) }
                // The ripple of the mark is a circle of its own, in the same color as the ripple of the tile.
                applySymbolRipple(customSymbolEdit.foreground)
                // A long press on the circle of a custom symbol opens the editor as well, for the user who knows the
                // picker from earlier versions; the grid itself no longer listens for it.
                symbolRipple.setOnLongClickListener {
                    editSymbol.invoke(symbol.sequence)
                    true
                }
            } else {
                customSymbolEdit.visibility = View.GONE
                customSymbolEdit.setOnClickListener(null)
                symbolRipple.setOnLongClickListener(null)
            }
        }

        return itemView
    }

    /** Colors the ripple of a view with the text color of the theme, keeping its shape and bounds. */
    private fun applySymbolRipple(ripple: Drawable?) {
        (ripple as? RippleDrawable)?.setColor(
            ColorStateList.valueOf(context.config.textColor.adjustAlpha(SYMBOL_RIPPLE_ALPHA)),
        )
    }

    private class ViewHolder(
        val textView1: TextView,
        val imageView1: ImageView,
        val item_holder: LinearLayout,
        val symbolRipple: View,
        val customSymbolEdit: View,
        val customSymbolEditIcon: ImageView,
    )

    companion object {
        /**
         * How much of the background color the disk behind the edit mark takes.
         *
         * The pictures of the symbols are any color, so the mark sits on a scrim of its own; the theme background
         * behind it is what the pencil of the theme is drawn to stand on.
         */
        private const val EDIT_BADGE_SCRIM_ALPHA = 0.85F

        /**
         * How much of the text color the ripple of a tile takes.
         *
         * The background of the picker is any color the user chose, so the ripple is tinted from the theme rather
         * than from the color of a stock Material theme, which would disappear on a dark background.
         */
        private const val SYMBOL_RIPPLE_ALPHA = 0.2F
    }
}
