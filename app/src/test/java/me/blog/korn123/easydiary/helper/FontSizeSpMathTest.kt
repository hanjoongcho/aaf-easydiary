package me.blog.korn123.easydiary.helper

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for the global font size arithmetic of issue #587 — the legacy px → sp conversion, the 0.5 sp grid,
 * the 10.0–35.0 sp range and the 15.0 sp default. [FontSizeSpMath] holds no Android type, so the whole migration
 * rule is verified here on the JVM.
 */
class FontSizeSpMathTest {
    private val delta = 0.0001f

    @Test
    fun `legacy px splits by the scaled density back to the sp value it was written from`() {
        // spToPixelFloatValue(sp) = sp * scaledDensity; the migration divides by the same value.
        listOf(1.0f, 1.3f, 1.5f).forEach { fontScale ->
            listOf(2.75f, 3.0f).forEach { density ->
                val scaledDensity = density * fontScale
                listOf(10.0f, 12.5f, 15.0f, 21.5f, 35.0f).forEach { sp ->
                    assertEquals(sp, FontSizeSpMath.legacyPxToSp(sp * scaledDensity, scaledDensity), delta)
                }
            }
        }
    }

    @Test
    fun `a legacy px value between two steps rounds to the nearest 0_5 sp step`() {
        assertEquals(15.5f, FontSizeSpMath.legacyPxToSp(15.38f * 3.0f, 3.0f), delta)
        assertEquals(15.0f, FontSizeSpMath.legacyPxToSp(15.2f * 3.0f, 3.0f), delta)
        assertEquals(15.5f, FontSizeSpMath.legacyPxToSp(15.3f * 3.0f, 3.0f), delta)
        // The 20dp-in-px fallback of the old getter at a 1.3 font scale: 20 / 1.3 = 15.38 → 15.5 sp.
        assertEquals(15.5f, FontSizeSpMath.legacyPxToSp(20f * 3.0f, 3.0f * 1.3f), delta)
    }

    @Test
    fun `the legacy conversion clamps to the setting range`() {
        assertEquals(FONT_SIZE_SP_MIN, FontSizeSpMath.legacyPxToSp(2.0f * 3.0f, 3.0f), delta)
        assertEquals(FONT_SIZE_SP_MAX, FontSizeSpMath.legacyPxToSp(80.0f * 3.0f, 3.0f), delta)
        assertEquals(FONT_SIZE_SP_MIN, FontSizeSpMath.legacyPxToSp(0f, 3.0f), delta)
    }

    @Test
    fun `a broken px or density value never produces an invalid size`() {
        // A missing or non-positive scaled density is treated as 1.
        assertEquals(15.0f, FontSizeSpMath.legacyPxToSp(15f, 0f), delta)
        assertEquals(15.0f, FontSizeSpMath.legacyPxToSp(15f, -2f), delta)
        assertEquals(15.0f, FontSizeSpMath.legacyPxToSp(15f, Float.NaN), delta)
        assertEquals(FONT_SIZE_SP_DEFAULT, FontSizeSpMath.legacyPxToSp(Float.NaN, 3f), delta)
        assertEquals(FONT_SIZE_SP_DEFAULT, FontSizeSpMath.legacyPxToSp(Float.POSITIVE_INFINITY, 3f), delta)
    }

    @Test
    fun `normalize snaps a restored sp value to the 0_5 grid and clamps it`() {
        assertEquals(15.0f, FontSizeSpMath.normalizeSp(15.2f), delta)
        assertEquals(15.5f, FontSizeSpMath.normalizeSp(15.3f), delta)
        assertEquals(15.5f, FontSizeSpMath.normalizeSp(15.74f), delta)
        assertEquals(16.0f, FontSizeSpMath.normalizeSp(15.76f), delta)
        assertEquals(FONT_SIZE_SP_MIN, FontSizeSpMath.normalizeSp(9f), delta)
        assertEquals(FONT_SIZE_SP_MAX, FontSizeSpMath.normalizeSp(99f), delta)
        assertEquals(FONT_SIZE_SP_DEFAULT, FontSizeSpMath.normalizeSp(Float.NaN), delta)
    }

    @Test
    fun `coerce clamps a stored sp value without moving it off the grid`() {
        assertEquals(10.0f, FontSizeSpMath.coerceSp(9f), delta)
        assertEquals(35.0f, FontSizeSpMath.coerceSp(40f), delta)
        assertEquals(15.3f, FontSizeSpMath.coerceSp(15.3f), delta)
        assertEquals(15.0f, FontSizeSpMath.coerceSp(15.0f), delta)
        assertEquals(FONT_SIZE_SP_DEFAULT, FontSizeSpMath.coerceSp(Float.NaN), delta)
    }
}
