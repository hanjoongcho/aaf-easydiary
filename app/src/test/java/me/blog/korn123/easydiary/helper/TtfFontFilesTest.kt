package me.blog.korn123.easydiary.helper

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the TTF picker filter: the picker asks for the TTF MIME types (plus generic binary for providers
 * that misreport `.ttf`) and the selection callback accepts only names ending with `.ttf`, whatever their case.
 */
class TtfFontFilesTest {
    @Test
    fun `a ttf extension is accepted whatever its case`() {
        assertTrue(TtfFontFiles.isTtfFileName("NanumPen.ttf"))
        assertTrue(TtfFontFiles.isTtfFileName("NanumPen.TTF"))
        assertTrue(TtfFontFiles.isTtfFileName("NanumPen.Ttf"))
        assertTrue(TtfFontFiles.isTtfFileName("my.font.ttf"))
    }

    @Test
    fun `a name that does not end with ttf is rejected`() {
        assertFalse(TtfFontFiles.isTtfFileName("NanumPen.otf"))
        assertFalse(TtfFontFiles.isTtfFileName("NanumPen.ttf.bak"))
        assertFalse(TtfFontFiles.isTtfFileName("NanumPen.ttc"))
        assertFalse(TtfFontFiles.isTtfFileName("ttf"))
        assertFalse(TtfFontFiles.isTtfFileName("NanumPen.ttf "))
        assertFalse(TtfFontFiles.isTtfFileName(""))
        assertFalse(TtfFontFiles.isTtfFileName(null))
    }

    @Test
    fun `the picker asks for the ttf mime types and generic binary without a wildcard`() {
        val mimeTypes = TtfFontFiles.PICKER_MIME_TYPES.toList()
        assertTrue(
            mimeTypes.containsAll(
                listOf(
                    "font/ttf",
                    "application/x-font-ttf",
                    "application/x-font-truetype",
                    "application/octet-stream",
                ),
            ),
        )
        assertFalse(mimeTypes.any { it.contains('*') })
    }
}
