package me.blog.korn123.easydiary.helper

import org.junit.Assert.assertEquals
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

    @Test
    fun `an empty font folder has no existing name`() {
        assertTrue(TtfFontFiles.findExistingNames(emptyList(), "NanumPen.ttf").isEmpty())
        assertTrue(TtfFontFiles.findExistingNames(listOf("Other.ttf"), "NanumPen.ttf").isEmpty())
    }

    @Test
    fun `an existing font is found by its exact name`() {
        assertEquals(
            listOf("NanumPen.ttf"),
            TtfFontFiles.findExistingNames(listOf("Other.ttf", "NanumPen.ttf"), "NanumPen.ttf"),
        )
    }

    @Test
    fun `a name that differs only in letter case is found with its stored spelling`() {
        assertEquals(
            listOf("nanumpen.ttf"),
            TtfFontFiles.findExistingNames(listOf("NanumPen.ttf", "nanumpen.ttf"), "NANUMPEN.TTF"),
        )
    }

    @Test
    fun `every stored spelling of the same font is returned so case variants are all replaced`() {
        assertEquals(
            listOf("Font.ttf", "font.ttf"),
            TtfFontFiles.findExistingNames(listOf("Font.ttf", "Other.ttf", "font.ttf"), "FONT.TTF"),
        )
    }

    @Test
    fun `a different font name is not a duplicate`() {
        assertTrue(TtfFontFiles.findExistingNames(listOf("NanumPen.ttf"), "NanumPen2.ttf").isEmpty())
        assertTrue(TtfFontFiles.findExistingNames(listOf("NanumPen.ttf"), "Nanum.ttf").isEmpty())
    }
}
