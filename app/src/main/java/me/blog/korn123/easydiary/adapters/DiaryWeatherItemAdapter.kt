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
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.DiarySymbol
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.presentation.symbol.SymbolCategories
import me.blog.korn123.easydiary.utils.FontUtils

/**
 * Created by CHO HANJOONG on 2017-03-16.
 * Refactored code on 2019-12-26.
 *
 */

class DiaryWeatherItemAdapter(
    context: Context,
    private val layoutResourceId: Int,
    private val mList: List<DiarySymbol>,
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
                val viewHolder = ViewHolder(itemView.findViewById(R.id.text1), itemView.findViewById(R.id.imageView1), itemView.findViewById(R.id.item_holder))
                itemView.tag = viewHolder
                viewHolder
            }
        }.run {
            textView1.setTextColor(context.config.textColor)
            FontUtils.setFontsTypeface(context, null, item_holder)
            val symbol = mList[position]
            if (symbol.sequence == SymbolCategories.ADD_SYMBOL_SEQUENCE) {
                // The + tile the category tab ends with (issue #352): the add icon in the text color and no name,
                // because the tile adds a picture the user has not named yet.
                imageView1.setImageResource(R.drawable.ic_symbol_add)
                imageView1.imageTintList = ColorStateList.valueOf(context.config.textColor)
                imageView1.visibility = View.VISIBLE
                textView1.text = ""
            } else {
                FlavorUtils.initWeatherView(context, imageView1, symbol.sequence, false)
                imageView1.imageTintList = null
                textView1.text = symbol.description
                imageView1.visibility = if (symbol.sequence == 0) View.GONE else View.VISIBLE
            }
        }

        return itemView
    }

    private class ViewHolder(
        val textView1: TextView,
        val imageView1: ImageView,
        val item_holder: LinearLayout,
    )
}
