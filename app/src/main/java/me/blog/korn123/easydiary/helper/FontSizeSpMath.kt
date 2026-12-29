package me.blog.korn123.easydiary.helper

import kotlin.math.roundToInt

/**
 * The arithmetic of the global text size setting without any Android type, so the legacy px → sp conversion and
 * the 0.5 sp grid can be verified on the JVM (issue #587).
 *
 * The setting is stored in sp (`font_size_sp`): [FONT_SIZE_SP_MIN]–[FONT_SIZE_SP_MAX] sp in [FONT_SIZE_SP_STEP]
 * steps, default [FONT_SIZE_SP_DEFAULT]. `font_size` (px) is the legacy key; an upgrade converts it once with
 * [legacyPxToSp], dividing by the same `displayMetrics.scaledDensity` that `spToPixelFloatValue` multiplies by.
 */
internal object FontSizeSpMath {
    /**
     * The sp value of a legacy px size: `px / scaledDensity`, rounded to the nearest 0.5 sp step and clamped to the
     * setting range. A non-finite px value (a corrupted preference) falls back to the default size, and a missing
     * or non-positive scaled density is treated as 1.
     */
    fun legacyPxToSp(
        px: Float,
        scaledDensity: Float,
    ): Float {
        if (!px.isFinite()) return FONT_SIZE_SP_DEFAULT
        val density = if (scaledDensity.isFinite() && scaledDensity > 0f) scaledDensity else 1f
        return normalizeSp(px / density)
    }

    /** Rounds a sp value to the nearest 0.5 sp step and clamps it to the setting range. */
    fun normalizeSp(sp: Float): Float {
        if (!sp.isFinite()) return FONT_SIZE_SP_DEFAULT
        val steps = (sp / FONT_SIZE_SP_STEP).roundToInt()
        return (steps * FONT_SIZE_SP_STEP).coerceIn(FONT_SIZE_SP_MIN, FONT_SIZE_SP_MAX)
    }

    /** Clamps a stored sp value to the setting range without moving it on the 0.5 sp grid. */
    fun coerceSp(sp: Float): Float {
        if (!sp.isFinite()) return FONT_SIZE_SP_DEFAULT
        return sp.coerceIn(FONT_SIZE_SP_MIN, FONT_SIZE_SP_MAX)
    }
}
