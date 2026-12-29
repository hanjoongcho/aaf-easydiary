package me.blog.korn123.easydiary.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.Gson
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.jsonStringToPreference
import me.blog.korn123.easydiary.extensions.preferenceToJsonString
import me.blog.korn123.easydiary.helper.FONT_SIZE_SP_DEFAULT
import me.blog.korn123.easydiary.helper.FONT_SIZE_SP_MAX
import me.blog.korn123.easydiary.helper.FONT_SIZE_SP_MIN
import me.blog.korn123.easydiary.helper.SETTING_FONT_SIZE
import me.blog.korn123.easydiary.helper.SETTING_FONT_SIZE_SP
import me.blog.korn123.easydiary.testutil.PrefGuard
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The lazy px → sp migration and the backup compatibility of the global font size (issue #587, PR 1).
 *
 * The tests run against the app installed on the user's own device, so both keys (font_size and font_size_sp)
 * are put back to their exact previous state, including "not stored", in [tearDown] through [PrefGuard].
 */
@RunWith(AndroidJUnit4::class)
class FontSizePreferenceMigrationTest {
    private lateinit var context: Context
    private lateinit var legacyPrefs: SharedPreferences
    private lateinit var fontSpPref: PrefGuard
    private lateinit var fontSizePref: PrefGuard

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        legacyPrefs = PreferenceManager.getDefaultSharedPreferences(context)
        fontSpPref = PrefGuard(legacyPrefs, SETTING_FONT_SIZE_SP)
        fontSizePref = PrefGuard(legacyPrefs, SETTING_FONT_SIZE)
    }

    @After
    fun tearDown() {
        fontSpPref.restore()
        fontSizePref.restore()
    }

    private fun scaledDensity(): Float = context.resources.displayMetrics.scaledDensity

    private fun legacyPxOf(sp: Float): Float = sp * scaledDensity()

    @Test
    fun legacyPxValue_migratesOnceAndLeavesTheLegacyKeyUntouched() {
        val legacyPx = legacyPxOf(17.5f)
        legacyPrefs.edit().remove(SETTING_FONT_SIZE_SP).putFloat(SETTING_FONT_SIZE, legacyPx).commit()

        assertEquals(17.5f, context.config.settingFontSizeSp, 0.001f)
        assertTrue("the migration stores font_size_sp", legacyPrefs.contains(SETTING_FONT_SIZE_SP))
        assertEquals(17.5f, legacyPrefs.getFloat(SETTING_FONT_SIZE_SP, 0f), 0.001f)
        assertEquals(
            "the legacy px key must not be overwritten",
            legacyPx,
            legacyPrefs.getFloat(SETTING_FONT_SIZE, 0f),
            0.01f,
        )
    }

    @Test
    fun storedSpValue_winsOverTheLegacyPxKey() {
        legacyPrefs.edit().putFloat(SETTING_FONT_SIZE, legacyPxOf(17.5f)).putFloat(SETTING_FONT_SIZE_SP, 22.5f).commit()

        assertEquals(22.5f, context.config.settingFontSizeSp, 0.001f)
    }

    @Test
    fun storedSpValueOutsideTheRange_isClampedOnRead() {
        legacyPrefs.edit().putFloat(SETTING_FONT_SIZE_SP, 99f).commit()
        assertEquals(FONT_SIZE_SP_MAX, context.config.settingFontSizeSp, 0.001f)

        legacyPrefs.edit().putFloat(SETTING_FONT_SIZE_SP, 1f).commit()
        assertEquals(FONT_SIZE_SP_MIN, context.config.settingFontSizeSp, 0.001f)
    }

    @Test
    fun neitherKey_returnsTheDefaultWithoutWriting() {
        legacyPrefs.edit().remove(SETTING_FONT_SIZE_SP).remove(SETTING_FONT_SIZE).commit()

        assertEquals(FONT_SIZE_SP_DEFAULT, context.config.settingFontSizeSp, 0.001f)
        assertFalse("a getter must not write the default", legacyPrefs.contains(SETTING_FONT_SIZE_SP))
    }

    @Test
    fun setter_clampsAndStoresTheSpValue() {
        context.config.settingFontSizeSp = 18.5f
        assertEquals(18.5f, legacyPrefs.getFloat(SETTING_FONT_SIZE_SP, 0f), 0.001f)

        context.config.settingFontSizeSp = 50f
        assertEquals(FONT_SIZE_SP_MAX, legacyPrefs.getFloat(SETTING_FONT_SIZE_SP, 0f), 0.001f)
    }

    @Test
    fun legacyPxWrite_dropsTheStoredSpValueSoTheNextReadMigratesAgain() {
        val newPx = legacyPxOf(19.5f)
        legacyPrefs.edit().putFloat(SETTING_FONT_SIZE_SP, 22.5f).putFloat(SETTING_FONT_SIZE, legacyPxOf(15f)).commit()

        context.config.settingFontSize = newPx

        assertFalse("a legacy px write must drop the stale sp value", legacyPrefs.contains(SETTING_FONT_SIZE_SP))
        assertEquals(newPx, legacyPrefs.getFloat(SETTING_FONT_SIZE, 0f), 0.01f)
        assertEquals(19.5f, context.config.settingFontSizeSp, 0.001f)
    }

    @Test
    fun backupExport_carriesBothKeys_andNewKeyRestoreAppliesTheSpValue() {
        context.config.settingFontSizeSp = 21.5f
        val exported = context.preferenceToJsonString()

        assertEquals(21.5f, (exported[SETTING_FONT_SIZE_SP] as Number).toFloat(), 0.001f)
        assertTrue("the backup keeps the legacy px key for older builds", exported.containsKey(SETTING_FONT_SIZE))

        context.jsonStringToPreference(Gson().toJson(mapOf(SETTING_FONT_SIZE_SP to 16.5f)))
        assertEquals(16.5f, context.config.settingFontSizeSp, 0.001f)
    }

    @Test
    fun legacyOnlyBackup_storesThePxValueAndRemovesTheSpKeyForTheLazyMigration() {
        val backupPx = legacyPxOf(12.5f)
        legacyPrefs.edit().putFloat(SETTING_FONT_SIZE_SP, 22.5f).commit()

        context.jsonStringToPreference(Gson().toJson(mapOf(SETTING_FONT_SIZE to backupPx)))

        assertEquals(backupPx, legacyPrefs.getFloat(SETTING_FONT_SIZE, 0f), 0.01f)
        assertFalse(
            "an old backup must clear the sp key so the restored px value is migrated",
            legacyPrefs.contains(SETTING_FONT_SIZE_SP),
        )
        assertEquals(12.5f, context.config.settingFontSizeSp, 0.001f)
        assertEquals(12.5f, legacyPrefs.getFloat(SETTING_FONT_SIZE_SP, 0f), 0.001f)
    }

    @Test
    fun backupWithBothKeys_theSpValueWins() {
        context.jsonStringToPreference(
            Gson().toJson(
                mapOf(
                    SETTING_FONT_SIZE to legacyPxOf(12.5f),
                    SETTING_FONT_SIZE_SP to 24.0f,
                ),
            ),
        )

        assertEquals(24.0f, context.config.settingFontSizeSp, 0.001f)
    }

    @Test
    fun offGridSpValueInBackup_isRoundedToTheHalfSpGridAndClamped() {
        context.jsonStringToPreference(Gson().toJson(mapOf(SETTING_FONT_SIZE_SP to 15.3f)))
        assertEquals(15.5f, context.config.settingFontSizeSp, 0.001f)

        context.jsonStringToPreference(Gson().toJson(mapOf(SETTING_FONT_SIZE_SP to 99.0f)))
        assertEquals(FONT_SIZE_SP_MAX, context.config.settingFontSizeSp, 0.001f)
    }
}
