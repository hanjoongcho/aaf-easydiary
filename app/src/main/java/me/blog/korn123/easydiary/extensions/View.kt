package me.blog.korn123.easydiary.extensions

import android.view.View
import android.view.ViewTreeObserver
import android.widget.ScrollView

fun View.onGlobalLayout(callback: () -> Unit) {
    viewTreeObserver.addOnGlobalLayoutListener(object : ViewTreeObserver.OnGlobalLayoutListener {
        override fun onGlobalLayout() {
            viewTreeObserver.removeOnGlobalLayoutListener(this)
            callback()
        }
    })
}

/**
 * Distance (px) from the top of the scrolling content of the enclosing [ScrollView] to the top of this view.
 *
 * Sums the `top` of every ancestor up to the scroll view, so it includes the headers and other views that sit above
 * this one inside the scrolling content.
 */
fun View.topInScrollContent(): Int {
    var offset = 0
    var current: View? = this
    while (current != null && current !is ScrollView) {
        offset += current.top
        current = current.parent as? View
    }
    return offset
}
