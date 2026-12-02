package com.simplemobiletools.commons.extensions

import android.content.Context
import android.database.Cursor
import android.graphics.Color
import android.net.Uri
import android.provider.OpenableColumns
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.loader.content.CursorLoader
import com.simplemobiletools.commons.helpers.*
import com.simplemobiletools.commons.helpers.MyContentProvider.Companion.COL_BACKGROUND_COLOR
import com.simplemobiletools.commons.helpers.MyContentProvider.Companion.COL_LAST_UPDATED_TS
import com.simplemobiletools.commons.helpers.MyContentProvider.Companion.COL_PRIMARY_COLOR
import com.simplemobiletools.commons.helpers.MyContentProvider.Companion.COL_TEXT_COLOR
import com.simplemobiletools.commons.models.SharedTheme
import com.simplemobiletools.commons.views.*
import me.blog.korn123.easydiary.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

fun Context.getSharedPrefs() = getSharedPreferences(PREFS_KEY, Context.MODE_PRIVATE)

val Context.isRTLLayout: Boolean get() = if (isJellyBean1Plus()) resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL else false

fun Context.updateTextColors(
    viewGroup: ViewGroup,
    tmpTextColor: Int = 0,
    tmpAccentColor: Int = 0,
) {
    val textColor = if (tmpTextColor == 0) baseConfig.textColor else tmpTextColor
    val backgroundColor = baseConfig.backgroundColor
    val accentColor =
        if (tmpAccentColor == 0) {
            if (isBlackAndWhiteTheme()) {
                Color.WHITE
            } else {
                baseConfig.primaryColor
            }
        } else {
            tmpAccentColor
        }

    val cnt = viewGroup.childCount
    (0 until cnt)
        .map { viewGroup.getChildAt(it) }
        .forEach {
            when (it) {
                is MyTextView -> it.setColors(textColor, accentColor, backgroundColor)

                is MyAppCompatSpinner -> it.setColors(textColor, accentColor, backgroundColor)

                is MySwitchCompat -> it.setColors(textColor, accentColor, backgroundColor)

                //                    is MyCompatRadioButton -> it.setColors(textColor, accentColor, backgroundColor)
//                    is MyAppCompatCheckbox -> it.setColors(textColor, accentColor, backgroundColor)
                is MyEditText -> it.setColors(textColor, accentColor, backgroundColor)

                is MyFloatingActionButton -> it.setColors(textColor, accentColor, backgroundColor)

                is MySeekBar -> it.setColors(textColor, accentColor, backgroundColor)

                is MyButton -> it.setColors(textColor, accentColor, backgroundColor)

                is ViewGroup -> updateTextColors(it, textColor, accentColor)
            }
        }
}

fun Context.getLinkTextColor(): Int =
    if (baseConfig.primaryColor == resources.getColor(R.color.color_primary)) {
        baseConfig.primaryColor
    } else {
        baseConfig.textColor
    }

fun Context.isBlackAndWhiteTheme() = baseConfig.textColor == Color.WHITE && baseConfig.primaryColor == Color.BLACK && baseConfig.backgroundColor == Color.BLACK

fun Context.getAdjustedPrimaryColor() = if (isBlackAndWhiteTheme()) Color.WHITE else baseConfig.primaryColor

fun Context.toast(
    id: Int,
    length: Int = Toast.LENGTH_SHORT,
) {
    Toast.makeText(this, id, length).show()
}

fun Context.toast(
    msg: String,
    length: Int = Toast.LENGTH_SHORT,
) {
    Toast.makeText(this, msg, length).show()
}

val Context.baseConfig: BaseConfig get() = BaseConfig.newInstance(this)

fun Context.getFilenameFromUri(uri: Uri): String =
    if (uri.scheme == "file") {
        File(uri.toString()).name
    } else {
        var name = getFilenameFromContentUri(uri) ?: ""
        if (name.isEmpty()) {
            name = uri.lastPathSegment ?: ""
        }
        name
    }

fun Context.getMimeTypeFromUri(uri: Uri): String {
    var mimetype = uri.path!!.getMimeType()
    if (mimetype.isEmpty()) {
        try {
            mimetype = contentResolver.getType(uri)!!
        } catch (e: IllegalStateException) {
        }
    }
    return mimetype
}

fun Context.getFilenameFromContentUri(uri: Uri): String? {
    var cursor: Cursor? = null
    try {
        cursor = contentResolver.query(uri, null, null, null, null)
        if (cursor?.moveToFirst() == true) {
            return cursor.getStringValue(OpenableColumns.DISPLAY_NAME)
        }
    } catch (e: Exception) {
    } finally {
        cursor?.close()
    }
    return ""
}

fun Context.getSharedTheme(callback: (sharedTheme: SharedTheme?) -> Unit) {
    var wasSharedThemeReturned = false
    val cursorLoader = CursorLoader(this, MyContentProvider.CONTENT_URI, null, null, null, null)
    Thread {
        val cursor = cursorLoader.loadInBackground()

        cursor?.use {
            if (cursor.moveToFirst()) {
                val textColor = cursor.getIntValue(COL_TEXT_COLOR)
                val backgroundColor = cursor.getIntValue(COL_BACKGROUND_COLOR)
                val primaryColor = cursor.getIntValue(COL_PRIMARY_COLOR)
                val lastUpdatedTS = cursor.getIntValue(COL_LAST_UPDATED_TS)
                val sharedTheme = SharedTheme(textColor, backgroundColor, primaryColor, lastUpdatedTS)
                callback(sharedTheme)
                wasSharedThemeReturned = true
            }
        }

        if (!wasSharedThemeReturned) {
            callback(null)
        }
    }.start()
}

fun Context.getCurrentFormattedDateTime(): String {
    val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.getDefault())
    return simpleDateFormat.format(Date(System.currentTimeMillis()))
}

fun Context.getUriMimeType(
    path: String,
    newUri: Uri,
): String {
    var mimeType = path.getMimeType()
    if (mimeType.isEmpty()) {
        mimeType = getMimeTypeFromUri(newUri)
    }
    return mimeType
}

fun Context.isThankYouInstalled() = isPackageInstalled("com.simplemobiletools.thankyou")

fun Context.isPackageInstalled(pkgName: String): Boolean =
    try {
        packageManager.getPackageInfo(pkgName, 0)
        true
    } catch (e: Exception) {
        false
    }

// format day bits to strings like "Mon, Tue, Wed"
fun Context.getSelectedDaysString(bitMask: Int): String {
    val dayBits = arrayListOf(MONDAY_BIT, TUESDAY_BIT, WEDNESDAY_BIT, THURSDAY_BIT, FRIDAY_BIT, SATURDAY_BIT, SUNDAY_BIT)
    val weekDays = resources.getStringArray(R.array.week_days).toList() as ArrayList<String>

    if (baseConfig.isSundayFirst) {
        dayBits.moveLastItemToFront()
        weekDays.moveLastItemToFront()
    }

    var days = ""
    dayBits.forEachIndexed { index, bit ->
        if (bitMask and bit != 0) {
            days += "${weekDays[index].substringTo(3)}, "
        }
    }
    return days.trim().trimEnd(',')
}

fun Context.formatMinutesToTimeString(totalMinutes: Int) = formatSecondsToTimeString(totalMinutes * 60)

fun Context.formatSecondsToTimeString(totalSeconds: Int): String {
    val days = totalSeconds / DAY_SECONDS
    val hours = (totalSeconds % DAY_SECONDS) / HOUR_SECONDS
    val minutes = (totalSeconds % HOUR_SECONDS) / MINUTE_SECONDS
    val seconds = totalSeconds % MINUTE_SECONDS
    val timesString = StringBuilder()
    if (days > 0) {
        val daysString = String.format(resources.getQuantityString(R.plurals.days, days, days))
        timesString.append("$daysString, ")
    }

    if (hours > 0) {
        val hoursString = String.format(resources.getQuantityString(R.plurals.hours, hours, hours))
        timesString.append("$hoursString, ")
    }

    if (minutes > 0) {
        val minutesString = String.format(resources.getQuantityString(R.plurals.minutes, minutes, minutes))
        timesString.append("$minutesString, ")
    }

    if (seconds > 0) {
        val secondsString = String.format(resources.getQuantityString(R.plurals.seconds, seconds, seconds))
        timesString.append(secondsString)
    }

    var result = timesString.toString().trim().trimEnd(',')
    if (result.isEmpty()) {
        result = String.format(resources.getQuantityString(R.plurals.minutes, 0, 0))
    }
    return result
}

fun Context.getFormattedMinutes(
    minutes: Int,
    showBefore: Boolean = true,
) = getFormattedSeconds(minutes * 60, showBefore)

fun Context.getFormattedSeconds(
    seconds: Int,
    showBefore: Boolean = true,
) = when (seconds) {
    -1 -> {
        getString(R.string.no_reminder)
    }

    0 -> {
        getString(R.string.at_start)
    }

    else -> {
        if (seconds % YEAR_SECONDS == 0) {
            resources.getQuantityString(R.plurals.years, seconds / YEAR_SECONDS, seconds / YEAR_SECONDS)
        }

        when {
            seconds % MONTH_SECONDS == 0 -> {
                resources.getQuantityString(R.plurals.months, seconds / MONTH_SECONDS, seconds / MONTH_SECONDS)
            }

            seconds % WEEK_SECONDS == 0 -> {
                resources.getQuantityString(R.plurals.weeks, seconds / WEEK_SECONDS, seconds / WEEK_SECONDS)
            }

            seconds % DAY_SECONDS == 0 -> {
                resources.getQuantityString(R.plurals.days, seconds / DAY_SECONDS, seconds / DAY_SECONDS)
            }

            seconds % HOUR_SECONDS == 0 -> {
                val base = if (showBefore) R.plurals.hours_before else R.plurals.by_hours
                resources.getQuantityString(base, seconds / HOUR_SECONDS, seconds / HOUR_SECONDS)
            }

            seconds % MINUTE_SECONDS == 0 -> {
                val base = if (showBefore) R.plurals.minutes_before else R.plurals.by_minutes
                resources.getQuantityString(base, seconds / MINUTE_SECONDS, seconds / MINUTE_SECONDS)
            }

            else -> {
                val base = if (showBefore) R.plurals.seconds_before else R.plurals.by_seconds
                resources.getQuantityString(base, seconds, seconds)
            }
        }
    }
}
