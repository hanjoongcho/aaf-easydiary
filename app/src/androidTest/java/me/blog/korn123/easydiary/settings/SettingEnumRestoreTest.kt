package me.blog.korn123.easydiary.settings

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.Gson
import me.blog.korn123.easydiary.data.local.mapper.toDomain
import me.blog.korn123.easydiary.data.local.mapper.toEntity
import me.blog.korn123.easydiary.domain.model.ActionLog
import me.blog.korn123.easydiary.domain.model.WeightChartMode
import me.blog.korn123.easydiary.enums.ActionLogKey
import me.blog.korn123.easydiary.enums.DateTimeFormat
import me.blog.korn123.easydiary.enums.DiaryMode
import me.blog.korn123.easydiary.enums.TimeFormatMode
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.getSharedPrefs
import me.blog.korn123.easydiary.extensions.jsonStringToPreference
import me.blog.korn123.easydiary.extensions.preferenceToJsonString
import me.blog.korn123.easydiary.extensions.storedDatetimeFormat
import me.blog.korn123.easydiary.extensions.storedTimeFormat
import me.blog.korn123.easydiary.helper.SETTING_DATETIME_FORMAT
import me.blog.korn123.easydiary.helper.SETTING_TIME_FORMAT
import me.blog.korn123.easydiary.testutil.PrefGuard
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The enums whose constant names are stored as strings (TC-SMOKE-08, TC-STAT-04, TC-MAIN-08).
 *
 * `ActionLogKey`, `DateTimeFormat`, `TimeFormatMode`, `DiaryMode` and `WeightChartMode` are written to the
 * database or the saved state by name and looked up again by name. R8 renames those names unless the keep
 * rules of PR #562 hold, which would silently turn a stored value into its fallback; the names pinned here are
 * the ones already stored by the released versions. The two preferences the tests write are put back to the
 * exact previous state (including "not stored") in [tearDown], because the app on the device is the user's own.
 */
@RunWith(AndroidJUnit4::class)
class SettingEnumRestoreTest {
    private lateinit var context: Context
    private lateinit var datetimeFormatPref: PrefGuard
    private lateinit var timeFormatPref: PrefGuard

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPrefs()
        datetimeFormatPref = PrefGuard(prefs, SETTING_DATETIME_FORMAT)
        timeFormatPref = PrefGuard(prefs, SETTING_TIME_FORMAT)
    }

    @After
    fun tearDown() {
        datetimeFormatPref.restore()
        timeFormatPref.restore()
    }

    @Test
    fun actionLogKey_keepsPersistedNamesAndFallsBackToUndefined() {
        assertEquals(
            listOf("DEBUG", "INFO", "WARN", "ERROR", "FATAL", "UNDEFINED"),
            ActionLogKey.entries.map { key -> key.name },
        )
        ActionLogKey.entries.forEach { key ->
            assertEquals(key, ActionLogKey.fromString(key.name))
            val actionLog = ActionLog(id = 1, className = "c", signature = "s", key = key, value = "v")
            val entity = actionLog.toEntity()
            assertEquals(key.name, entity.key)
            assertEquals(actionLog, entity.toDomain())
        }
        assertEquals(ActionLogKey.UNDEFINED, ActionLogKey.fromString("NOT_A_KEY"))
        assertEquals(ActionLogKey.UNDEFINED, ActionLogKey.fromString(null))
        assertEquals(ActionLogKey.UNDEFINED, ActionLogKey.fromString(""))
    }

    @Test
    fun dateTimeFormat_keepsPersistedNamesAndRestoresThroughPreferences() {
        assertEquals(
            listOf(
                "DATE_FULL_AND_TIME_FULL",
                "DATE_FULL_AND_TIME_SHORT",
                "DATE_LONG_AND_TIME_LONG",
                "DATE_MEDIUM_AND_TIME_MEDIUM",
                "DATE_MEDIUM_AND_TIME_SHORT",
                "DATE_SHORT_AND_TIME_SHORT",
            ),
            DateTimeFormat.entries.map { format -> format.name },
        )
        DateTimeFormat.entries.forEach { format ->
            assertEquals(format, DateTimeFormat.valueOf(format.name))
            context.config.settingDatetimeFormat = format.name
            assertEquals(format.name, context.config.settingDatetimeFormat)
            assertEquals(format, context.storedDatetimeFormat())
        }
    }

    @Test
    fun timeFormatMode_keepsPersistedNamesAndFallsBackToSystemDefault() {
        assertEquals(
            listOf("SYSTEM_DEFAULT", "HOUR_12", "HOUR_24"),
            TimeFormatMode.entries.map { mode -> mode.name },
        )
        TimeFormatMode.entries.forEach { mode ->
            assertEquals(mode, TimeFormatMode.fromName(mode.name))
            context.config.settingTimeFormat = mode.name
            assertEquals(mode.name, context.config.settingTimeFormat)
            assertEquals(mode, context.storedTimeFormat())
        }
        assertEquals(TimeFormatMode.SYSTEM_DEFAULT, TimeFormatMode.fromName("HOUR_99"))
        assertEquals(TimeFormatMode.SYSTEM_DEFAULT, TimeFormatMode.fromName(null))
        assertEquals(TimeFormatMode.SYSTEM_DEFAULT, TimeFormatMode.fromName(""))
    }

    @Test
    fun diaryMode_keepsPersistedNamesAndSurvivesBundleSerialization() {
        assertEquals(listOf("READ", "DELETE"), DiaryMode.entries.map { mode -> mode.name })
        DiaryMode.entries.forEach { mode ->
            assertEquals(mode, DiaryMode.valueOf(mode.name))
            val bundle = Bundle().apply { putSerializable(DIARY_MODE_STATE_KEY, mode) }
            val restored =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    bundle.getSerializable(DIARY_MODE_STATE_KEY, DiaryMode::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    bundle.getSerializable(DIARY_MODE_STATE_KEY) as? DiaryMode
                }
            assertEquals(mode, restored)
        }
    }

    @Test
    fun weightChartMode_keepsPersistedNamesAndRestoresFromSavedStateString() {
        assertEquals(listOf("ENTRY", "MONTHLY"), WeightChartMode.entries.map { mode -> mode.name })
        WeightChartMode.entries.forEach { mode ->
            assertEquals(mode, WeightChartMode.valueOf(mode.name))
            // The weight chart keeps the name string in the saved instance state and looks it up by name again.
            assertEquals(mode, WeightChartMode.entries.firstOrNull { entry -> entry.name == mode.name })
        }
        assertNull(WeightChartMode.entries.firstOrNull { entry -> entry.name == "WEEKLY" })
    }

    @Test
    fun preferenceBackupJson_roundTripsTheStoredEnumSettings() {
        context.config.settingDatetimeFormat = DateTimeFormat.DATE_MEDIUM_AND_TIME_SHORT.name
        context.config.settingTimeFormat = TimeFormatMode.HOUR_24.name
        val preferenceMap = context.preferenceToJsonString()
        assertEquals(DateTimeFormat.DATE_MEDIUM_AND_TIME_SHORT.name, preferenceMap[SETTING_DATETIME_FORMAT])
        assertEquals(TimeFormatMode.HOUR_24.name, preferenceMap[SETTING_TIME_FORMAT])

        val backupJson =
            Gson().toJson(
                mapOf(
                    SETTING_DATETIME_FORMAT to DateTimeFormat.DATE_SHORT_AND_TIME_SHORT.name,
                    SETTING_TIME_FORMAT to TimeFormatMode.HOUR_12.name,
                ),
            )
        context.jsonStringToPreference(backupJson)

        assertEquals(DateTimeFormat.DATE_SHORT_AND_TIME_SHORT.name, context.config.settingDatetimeFormat)
        assertEquals(DateTimeFormat.DATE_SHORT_AND_TIME_SHORT, context.storedDatetimeFormat())
        assertEquals(TimeFormatMode.HOUR_12.name, context.config.settingTimeFormat)
        assertEquals(TimeFormatMode.HOUR_12, context.storedTimeFormat())
    }

    private companion object {
        const val DIARY_MODE_STATE_KEY = "diary_mode"
    }
}
