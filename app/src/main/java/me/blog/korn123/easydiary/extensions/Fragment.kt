package me.blog.korn123.easydiary.extensions

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import androidx.fragment.app.Fragment
import me.blog.korn123.easydiary.helper.Config
import me.blog.korn123.easydiary.utils.FontUtils

val Fragment.config: Config get() = Config.newInstance(requireContext().applicationContext)

fun Fragment.updateFragmentUI(rootView: ViewGroup) {
    rootView.let {
        context?.run {
            initTextSize(it)
            updateTextColors(it, 0, 0)
            updateAppViews(it)
            updateCardViewPolicy(it)
            FontUtils.setFontsTypeface(this, null, it, true)
        }
    }
}

fun Fragment.scaledDrawable(
    id: Int,
    width: Int,
    height: Int,
): Drawable? {
    val drawable = AppCompatResources.getDrawable(context!!, id)

    val bitmap = Bitmap.createBitmap(drawable!!.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return BitmapDrawable(resources, Bitmap.createScaledBitmap(bitmap, width, height, false))
}
