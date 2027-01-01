package me.blog.korn123.easydiary.dialogs

import android.app.Activity
import android.util.TypedValue
import androidx.appcompat.app.AlertDialog
import android.view.LayoutInflater
import android.widget.TextView
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.setupDialogStuff
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_M
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_S

class WhatsNewDialog(val activity: Activity, val releases: List<Release>) {
    init {
        val view = LayoutInflater.from(activity).inflate(R.layout.dialog_whats_new, null)
        // `setupDialogStuff` does not run `Context.initTextSize`, so the dialog reads the steps of the font size
        // setting itself: the body at M and the disclaimer at S (issue #615).
        val fontSizeSp = activity.config.settingFontSizeSp
        view.findViewById<TextView>(R.id.whats_new_content).run {
            text = getNewReleases()
            setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp * FONT_SIZE_RATIO_M)
        }
        view.findViewById<TextView>(R.id.whats_new_disclaimer).setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            fontSizeSp * FONT_SIZE_RATIO_S,
        )

        AlertDialog.Builder(activity)
                .setPositiveButton(R.string.ok, null)
                .create().apply {
                    activity.setupDialogStuff(view, this, R.string.whats_new)
                }
    }

    private fun getNewReleases(): String {
        val sb = StringBuilder()

        releases.forEach {
            val parts = activity.getString(it.textId).split("\n").map(String::trim)
            parts.forEachIndexed { index, description -> 
                when (index) {
                    0 -> sb.append("* $description\n") 
                    else -> sb.append("- $description\n")
                }
            }
            sb.append("\n")
        }

        return sb.toString()
    }
}
