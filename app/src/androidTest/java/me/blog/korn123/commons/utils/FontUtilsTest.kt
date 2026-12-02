package me.blog.korn123.commons.utils

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.utils.FontUtils
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Created by Administrator on 2017-11-06.
 *
 * The class lived in this package next to a FontUtils that has since moved to `me.blog.korn123.easydiary.utils`, so it
 * stopped compiling. The expected title of a listed font comes from the font arrays now, because those titles are
 * localized (`NanumPen` in English, `나눔손글씨 펜` in Korean) and the assertions used to hold only in English.
 */

class FontUtilsTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun test_03() {
        assertEquals(expectedDisplayName("NanumPen.ttf"), FontUtils.fontFileNameToDisplayName(context, "NanumPen.ttf"))
    }

    @Test
    fun test_04() {
        assertEquals("consola", FontUtils.fontFileNameToDisplayName(context, "consola.ttf"))
    }

    /** The title the font list shows for the file, or its name without the extension when the list does not know it. */
    private fun expectedDisplayName(fontFileName: String): String {
        val fontValues = context.resources.getStringArray(R.array.pref_list_fonts_values)
        val fontTitles = context.resources.getStringArray(R.array.pref_list_fonts_title)
        val index = fontValues.indexOfFirst { value -> value.equals(fontFileName, ignoreCase = true) }
        return when (index) {
            -1 -> fontFileName.substringBeforeLast('.')
            else -> fontTitles[index]
        }
    }
}
