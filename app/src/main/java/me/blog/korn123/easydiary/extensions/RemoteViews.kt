package me.blog.korn123.easydiary.extensions

import android.view.View
import android.widget.RemoteViews

fun RemoteViews.setVisibleIf(id: Int, beVisible: Boolean) {
    setViewVisibility(id, if (beVisible) View.VISIBLE else View.GONE)
}
