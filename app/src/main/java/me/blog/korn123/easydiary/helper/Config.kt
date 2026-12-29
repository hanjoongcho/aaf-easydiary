package me.blog.korn123.easydiary.helper

import android.content.Context
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.graphics.toColorInt
import androidx.preference.PreferenceManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.enums.DateTimeFormat
import me.blog.korn123.easydiary.enums.TimeFormatMode
import me.blog.korn123.easydiary.extensions.EMPTY
import me.blog.korn123.easydiary.extensions.getSharedPrefs
import me.blog.korn123.easydiary.extensions.spToPixelFloatValue
import java.security.KeyStore
import java.util.*
import kotlin.math.roundToInt
import me.blog.korn123.easydiary.domain.model.PhotoUri as PhotoUriDomain

/**
 * Created by CHO HANJOONG on 2017-12-24.
 * This code based 'Simple-Commons' package
 * You can see original 'Simple-Commons' from below link.
 * https://github.com/SimpleMobileTools/Simple-Commons
 */

class Config(
    val context: Context,
) {
    private val legacyPrefs = PreferenceManager.getDefaultSharedPreferences(context)!!
    private val prefs = context.getSharedPrefs()

    /** The PIN and fingerprint lock state, in a file of its own so [LOCK_PREFS_NAME] can be excluded from a backup. */
    private val lockPrefs = context.getSharedPreferences(LOCK_PREFS_NAME, Context.MODE_PRIVATE)

    init {
        migrateLockPreferencesOnce()
    }

    // / ------------------------------------------------------------------
    // / Simple Mobile Tools properties
    // / ------------------------------------------------------------------
    var textColor: Int
        get() = prefs.getInt(TEXT_COLOR, ContextCompat.getColor(context, R.color.default_text_color))
        set(textColor) = prefs.edit { putInt(TEXT_COLOR, textColor) }

    var backgroundColor: Int
        get() = prefs.getInt(BACKGROUND_COLOR, ContextCompat.getColor(context, R.color.default_background_color))
        set(backgroundColor) = prefs.edit { putInt(BACKGROUND_COLOR, backgroundColor) }

    var primaryColor: Int
        get() = prefs.getInt(PRIMARY_COLOR, ContextCompat.getColor(context, R.color.color_primary))
        set(primaryColor) = prefs.edit { putInt(PRIMARY_COLOR, primaryColor) }

    var use24HourFormat: Boolean
        get() = prefs.getBoolean(USE_24_HOUR_FORMAT, DateFormat.is24HourFormat(context))
        set(use24HourFormat) = prefs.edit { putBoolean(USE_24_HOUR_FORMAT, use24HourFormat) }

    var isSundayFirst: Boolean
        get() {
            val isSundayFirst = Calendar.getInstance(Locale.getDefault()).firstDayOfWeek == Calendar.SUNDAY
            return prefs.getBoolean(SUNDAY_FIRST, isSundayFirst)
        }
        set(sundayFirst) = prefs.edit { putBoolean(SUNDAY_FIRST, sundayFirst) }

    var screenBackgroundColor: Int
        get() = prefs.getInt(SETTING_CARD_VIEW_BACKGROUND_COLOR, EASYDIARY_THEME_SCREEN_BACKGROUND_COLOR.toColorInt())
        set(screenBackgroundColor) = prefs.edit { putInt(SETTING_CARD_VIEW_BACKGROUND_COLOR, screenBackgroundColor) }

    /**
     * Version code of the release whose "what's new" the user has already seen.
     *
     * Also the marker for a fresh install: [me.blog.korn123.easydiary.extensions.checkWhatsNew] stores the current
     * version on the first run instead of showing every release note the app ever had.
     */
    var lastVersion: Int
        get() = prefs.getInt(LAST_VERSION, 0)
        set(lastVersion) = prefs.edit { putInt(LAST_VERSION, lastVersion) }

    /**
     * Whether the release notes dialog is skipped after an app update. Toggled by the switch card above
     * Release Notes in Application Info; [me.blog.korn123.easydiary.extensions.checkWhatsNew] checks it only
     * for the automatic popup, so opening Release Notes manually still works while it is set.
     */
    var avoidWhatsNew: Boolean
        get() = prefs.getBoolean(AVOID_WHATS_NEW, false)
        set(avoidWhatsNew) = prefs.edit { putBoolean(AVOID_WHATS_NEW, avoidWhatsNew) }

    // / ------------------------------------------------------------------
    // / Awesome Application Factory legacy properties
    // / ------------------------------------------------------------------
    var aafPinLockPauseMillis: Long
        get() = lockPrefs.getLong(AAF_PIN_LOCK_PAUSE_MILLIS, 0L)
        set(aafPinLockPauseMillis) = lockPrefs.edit { putLong(AAF_PIN_LOCK_PAUSE_MILLIS, aafPinLockPauseMillis) }

    var isThemeChanged: Boolean
        get() = prefs.getBoolean(AAF_THEME_CHANGE, false)
        set(isThemeChanged) = prefs.edit { putBoolean(AAF_THEME_CHANGE, isThemeChanged) }

    // / ------------------------------------------------------------------
    // / Dev properties
    // / ------------------------------------------------------------------
    // / Easy Diary properties
    // / ------------------------------------------------------------------
    var settingFontName: String
        get() = legacyPrefs.getString(SETTING_FONT_NAME, CUSTOM_FONTS_SUPPORTED_LANGUAGE_DEFAULT)!!
        set(settingFontName) = legacyPrefs.edit { putString(SETTING_FONT_NAME, settingFontName) }

    var aafPinLockSavedPassword: String
        get() = lockPrefs.getString(APP_LOCK_SAVED_PASSWORD, APP_LOCK_DEFAULT_PASSWORD)!!
        set(aafPinLockSavedPassword) = lockPrefs.edit { putString(APP_LOCK_SAVED_PASSWORD, aafPinLockSavedPassword) }

    var previousActivity: Int
        get() = legacyPrefs.getInt(PREVIOUS_ACTIVITY, -1)
        set(previousActivity) = legacyPrefs.edit { putInt(PREVIOUS_ACTIVITY, previousActivity) }

    /**
     * Legacy global text size in px (`font_size`).
     *
     * Kept until the rendering paths move to sp (PR 2 of issue #587) and as the rollback guard: an older build reads
     * this key. A write through this setter is a legacy px write, so the stored `font_size_sp` is dropped and the next
     * [settingFontSizeSp] read migrates the new px value again. When the legacy key is absent (a fresh install stores
     * only [SETTING_FONT_SIZE_SP]) the px equivalent of the sp setting is returned, so the px render path keeps the
     * same size.
     */
    var settingFontSize: Float
        get() = legacyPrefs.getFloat(SETTING_FONT_SIZE, context.spToPixelFloatValue(settingFontSizeSp))
        set(settingFontSize) = legacyPrefs.edit {
            putFloat(SETTING_FONT_SIZE, settingFontSize)
            remove(SETTING_FONT_SIZE_SP)
        }

    /**
     * Global text size in sp (`font_size_sp`): [FONT_SIZE_SP_MIN]–[FONT_SIZE_SP_MAX] sp, default [FONT_SIZE_SP_DEFAULT].
     *
     * The first read — whichever entry point (activity, notification, widget, deep link) makes it — migrates a legacy
     * px value (`font_size`) once: `px / scaledDensity` → rounded to the 0.5 sp grid → clamped → stored under
     * `font_size_sp`. The legacy key is neither deleted nor overwritten, so an older build still reads its px value.
     * With neither key stored the default is returned without writing; the first-run default is written by
     * `FontUtils.checkFontSetting`.
     */
    var settingFontSizeSp: Float
        get() {
            if (legacyPrefs.contains(SETTING_FONT_SIZE_SP)) {
                return FontSizeSpMath.coerceSp(legacyPrefs.getFloat(SETTING_FONT_SIZE_SP, FONT_SIZE_SP_DEFAULT))
            }
            if (legacyPrefs.contains(SETTING_FONT_SIZE)) {
                val legacyPx = legacyPrefs.getFloat(SETTING_FONT_SIZE, context.spToPixelFloatValue(FONT_SIZE_SP_DEFAULT))
                val migratedSp = FontSizeSpMath.legacyPxToSp(legacyPx, currentScaledDensity())
                legacyPrefs.edit { putFloat(SETTING_FONT_SIZE_SP, migratedSp) }
                return migratedSp
            }
            return FONT_SIZE_SP_DEFAULT
        }
        set(value) = legacyPrefs.edit { putFloat(SETTING_FONT_SIZE_SP, FontSizeSpMath.coerceSp(value)) }

    /**
     * Applies the font size of a restored backup (`Context.jsonStringToPreference`).
     *
     * A backup that carries `font_size_sp` wins (rounded to the 0.5 sp grid and clamped), and the legacy px key is
     * stored beside it for downgrade — taken from the backup, or derived from the sp value when the backup carries
     * only `font_size_sp`. A legacy-only backup (px) is stored in [SETTING_FONT_SIZE] and `font_size_sp` is removed,
     * so the next [settingFontSizeSp] read migrates it with the same conversion as an app upgrade. A backup with
     * neither key leaves the current setting untouched.
     */
    fun restoreFontSize(
        legacyPx: Float?,
        sp: Float?,
    ) {
        when {
            sp != null -> {
                val normalizedSp = FontSizeSpMath.normalizeSp(sp)
                val px = legacyPx?.takeIf { it.isFinite() } ?: ((normalizedSp * currentScaledDensity() * 10f).roundToInt() / 10f)
                legacyPrefs.edit {
                    putFloat(SETTING_FONT_SIZE, px)
                    putFloat(SETTING_FONT_SIZE_SP, normalizedSp)
                }
            }

            legacyPx != null -> {
                legacyPrefs.edit {
                    putFloat(SETTING_FONT_SIZE, legacyPx)
                    remove(SETTING_FONT_SIZE_SP)
                }
            }
        }
    }

    /**
     * The scaled density (density × fontScale) the legacy px → sp conversion divides by — the inverse of
     * `spToPixelFloatValue`. A metrics reading that is missing or non-positive falls back to density, then 1, so a
     * broken reading can never turn the font size into an invalid number.
     */
    private fun currentScaledDensity(): Float {
        val metrics = context.resources.displayMetrics
        return metrics.scaledDensity.takeIf { it.isFinite() && it > 0f }
            ?: metrics.density.takeIf { it.isFinite() && it > 0f }
            ?: 1f
    }

    var diarySearchQueryCaseSensitive: Boolean
        get() = legacyPrefs.getBoolean(DIARY_SEARCH_QUERY_CASE_SENSITIVE, false)
        set(diarySearchQueryCaseSensitive) = legacyPrefs.edit { putBoolean(DIARY_SEARCH_QUERY_CASE_SENSITIVE, diarySearchQueryCaseSensitive) }

    var aafPinLockEnable: Boolean
        get() = lockPrefs.getBoolean(APP_LOCK_ENABLE, false)
        set(aafPinLockEnable) = lockPrefs.edit { putBoolean(APP_LOCK_ENABLE, aafPinLockEnable) }

    var lineSpacingScaleFactor: Float
        get() = legacyPrefs.getFloat(LINE_SPACING_SCALE_FACTOR, LINE_SPACING_SCALE_DEFAULT)
        set(lineSpacingScaleFactor) = legacyPrefs.edit { putFloat(LINE_SPACING_SCALE_FACTOR, lineSpacingScaleFactor) }

    var settingThumbnailSize: Float
        get() = prefs.getFloat(SETTING_THUMBNAIL_SIZE, THUMBNAIL_SIZE_DEFAULT_DP.toFloat())
        set(settingThumbnailSize) = prefs.edit { putFloat(SETTING_THUMBNAIL_SIZE, settingThumbnailSize) }

    var settingCalendarFontScale: Float
        get() = prefs.getFloat(SETTING_CALENDAR_FONT_SCALE, DEFAULT_CALENDAR_FONT_SCALE)
        set(calendarFontScale) = prefs.edit { putFloat(SETTING_CALENDAR_FONT_SCALE, calendarFontScale) }

    var boldStyleEnable: Boolean
        get() = prefs.getBoolean(SETTING_BOLD_STYLE, false)
        set(boldStyleEnable) = prefs.edit { putBoolean(SETTING_BOLD_STYLE, boldStyleEnable) }

//    var multiPickerEnable: Boolean
//        get() = prefs.getBoolean(SETTING_MULTIPLE_PICKER, false)
//        set(multiPickerEnable) = prefs.edit().putBoolean(SETTING_MULTIPLE_PICKER, multiPickerEnable).apply()

    var fingerprintLockEnable: Boolean
        get() = lockPrefs.getBoolean(SETTING_FINGERPRINT_LOCK, false)
        set(fingerprintLockEnable) = lockPrefs.edit { putBoolean(SETTING_FINGERPRINT_LOCK, fingerprintLockEnable) }

    var fingerprintEncryptData: String
        get() = lockPrefs.getString(FINGERPRINT_ENCRYPT_DATA, String.EMPTY) ?: String.EMPTY
        set(fingerprintEncryptData) = lockPrefs.edit { putString(FINGERPRINT_ENCRYPT_DATA, fingerprintEncryptData) }

    var fingerprintEncryptDataIV: String
        get() = lockPrefs.getString(FINGERPRINT_ENCRYPT_DATA_IV, String.EMPTY) ?: String.EMPTY
        set(fingerprintEncryptDataIV) = lockPrefs.edit { putString(FINGERPRINT_ENCRYPT_DATA_IV, fingerprintEncryptDataIV) }

    var fingerprintAuthenticationFailCount: Int
        get() = lockPrefs.getInt(FINGERPRINT_AUTHENTICATION_FAIL_COUNT, 0)
        set(fingerprintAuthenticationFailCount) = lockPrefs.edit { putInt(FINGERPRINT_AUTHENTICATION_FAIL_COUNT, fingerprintAuthenticationFailCount) }

    var enableCardViewPolicy: Boolean
        get() = prefs.getBoolean(ENABLE_CARD_VIEW_POLICY, true)
        set(enableCardViewPolicy) = prefs.edit { putBoolean(ENABLE_CARD_VIEW_POLICY, enableCardViewPolicy) }

    var enableContentsSummary: Boolean
        get() = prefs.getBoolean(SETTING_CONTENTS_SUMMARY, true)
        set(enableContentsSummary) = prefs.edit { putBoolean(SETTING_CONTENTS_SUMMARY, enableContentsSummary) }

    var calendarStartDay: Int
        get() = prefs.getInt(SETTING_CALENDAR_START_DAY, CALENDAR_START_DAY_SUNDAY)
        set(calendarStartDay) = prefs.edit { putInt(SETTING_CALENDAR_START_DAY, calendarStartDay) }

    var enableCountCharacters: Boolean
        get() = prefs.getBoolean(SETTING_COUNT_CHARACTERS, false)
        set(enableCountCharacters) = prefs.edit { putBoolean(SETTING_COUNT_CHARACTERS, enableCountCharacters) }

    var enableElapsedDays: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_ELAPSED_DAYS, false)
        set(enableElapsedDays) = prefs.edit { putBoolean(SETTING_ENABLE_ELAPSED_DAYS, enableElapsedDays) }

    var diaryBackupGoogle: Long
        get() = prefs.getLong(DIARY_LAST_BACKUP_TIMESTAMP_GOOGLE_DRIVE, 0)
        set(diaryBackupGoogle) = prefs.edit { putLong(DIARY_LAST_BACKUP_TIMESTAMP_GOOGLE_DRIVE, diaryBackupGoogle) }

    var photoBackupGoogle: Long
        get() = prefs.getLong(PHOTO_LAST_BACKUP_TIMESTAMP_GOOGLE_DRIVE, 0)
        set(photoBackupGoogle) = prefs.edit { putLong(PHOTO_LAST_BACKUP_TIMESTAMP_GOOGLE_DRIVE, photoBackupGoogle) }

    var diaryBackupLocal: Long
        get() = prefs.getLong(DIARY_LAST_BACKUP_TIMESTAMP_LOCAL, 0)
        set(diaryBackupLocal) = prefs.edit { putLong(DIARY_LAST_BACKUP_TIMESTAMP_LOCAL, diaryBackupLocal) }

    var fullBackupLocal: Long
        get() = prefs.getLong(DIARY_LAST_FULL_BACKUP_TIMESTAMP_LOCAL, 0)
        set(fullBackupLocal) = prefs.edit { putLong(DIARY_LAST_FULL_BACKUP_TIMESTAMP_LOCAL, fullBackupLocal) }

    var calendarSorting: Int
        get() = prefs.getInt(SETTING_CALENDAR_SORTING, CALENDAR_SORTING_DESC)
        set(calendarSorting) = prefs.edit { putInt(SETTING_CALENDAR_SORTING, calendarSorting) }

    var updatePreference: Boolean
        get() = prefs.getBoolean(UPDATE_SHARED_PREFERENCE, false)
        set(updatePreference) = prefs.edit { putBoolean(UPDATE_SHARED_PREFERENCE, updatePreference) }

    var holdPositionEnterEditScreen: Boolean
        get() = prefs.getBoolean(HOLD_POSITION_ENTER_EDIT_SCREEN, false)
        set(holdPositionEnterEditScreen) = prefs.edit { putBoolean(HOLD_POSITION_ENTER_EDIT_SCREEN, holdPositionEnterEditScreen) }

    var summaryMaxLines: Int
        get() = prefs.getInt(SETTING_SUMMARY_MAX_LINES, SETTING_SUMMARY_MAX_LINES_DEFAULT)
        set(summaryMaxLines) = prefs.edit { putInt(SETTING_SUMMARY_MAX_LINES, summaryMaxLines) }

    var enableDebugMode: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_DEBUG_CONSOLE, false)
        set(enableDebugMode) = prefs.edit { putBoolean(SETTING_ENABLE_DEBUG_CONSOLE, enableDebugMode) }

    var enableLocationInfo: Boolean
        get() = prefs.getBoolean(SETTING_LOCATION_INFO, false)
        set(enableLocationInfo) = prefs.edit { putBoolean(SETTING_LOCATION_INFO, enableLocationInfo) }

    var enableTaskSymbolTopOrder: Boolean
        get() = prefs.getBoolean(SETTING_TASK_SYMBOL_TOP_ORDER, false)
        set(enableTaskSymbolTopOrder) = prefs.edit { putBoolean(SETTING_TASK_SYMBOL_TOP_ORDER, enableTaskSymbolTopOrder) }

    var enableTaskOverdueNotification: Boolean
        get() = prefs.getBoolean(SETTING_TASK_OVERDUE_NOTIFICATION, false)
        set(enableTaskOverdueNotification) = prefs.edit { putBoolean(SETTING_TASK_OVERDUE_NOTIFICATION, enableTaskOverdueNotification) }

    /**
     * Whether the one-time notification permission request has been made at launch. Kept out of the settings backup:
     * a restore on a new device asks once there, the way a fresh install does.
     */
    var postNotificationsRequested: Boolean
        get() = prefs.getBoolean(PREF_POST_NOTIFICATIONS_REQUESTED, false)
        set(postNotificationsRequested) = prefs.edit { putBoolean(PREF_POST_NOTIFICATIONS_REQUESTED, postNotificationsRequested) }

    var selectedSymbols: String
        get() = prefs.getString(SETTING_SELECTED_SYMBOLS, SELECTED_SYMBOLS_DEFAULT)!!
        set(selectedSymbols) = prefs.edit { putString(SETTING_SELECTED_SYMBOLS, selectedSymbols) }

    var appExecutionCount: Int
        get() = prefs.getInt(APP_EXECUTION_COUNT, APP_EXECUTION_COUNT_DEFAULT)
        set(appExecutionCount) = prefs.edit { putInt(APP_EXECUTION_COUNT, appExecutionCount) }

    var enableReviewFlow: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_REVIEW_FLOW, true)
        set(enableReviewFlow) = prefs.edit { putBoolean(SETTING_ENABLE_REVIEW_FLOW, enableReviewFlow) }

    var postcardSpanCountLandscape: Int
        get() = prefs.getInt(SETTING_POSTCARD_SPAN_COUNT_LANDSCAPE, 5)
        set(postcardSpanCountLandscape) = prefs.edit { putInt(SETTING_POSTCARD_SPAN_COUNT_LANDSCAPE, postcardSpanCountLandscape) }

    var postcardSpanCountPortrait: Int
        get() = prefs.getInt(SETTING_POSTCARD_SPAN_COUNT_PORTRAIT, 2)
        set(postcardSpanCountPortrait) = prefs.edit { putInt(SETTING_POSTCARD_SPAN_COUNT_PORTRAIT, postcardSpanCountPortrait) }

    var diaryMainSpanCountLandscape: Int
        get() = prefs.getInt(SETTING_DIARY_MAIN_SPAN_COUNT_LANDSCAPE, 1)
        set(diaryMainSpanCountLandscape) = prefs.edit { putInt(SETTING_DIARY_MAIN_SPAN_COUNT_LANDSCAPE, diaryMainSpanCountLandscape) }

    var diaryMainSpanCountPortrait: Int
        get() = prefs.getInt(SETTING_DIARY_MAIN_SPAN_COUNT_PORTRAIT, 1)
        set(diaryMainSpanCountPortrait) = prefs.edit { putInt(SETTING_DIARY_MAIN_SPAN_COUNT_PORTRAIT, diaryMainSpanCountPortrait) }

    var enablePhotoHighlight: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_PHOTO_HIGHLIGHT, false)
        set(enablePhotoHighlight) = prefs.edit { putBoolean(SETTING_ENABLE_PHOTO_HIGHLIGHT, enablePhotoHighlight) }

    var enablePhotoHighlightInDiaryMain: Boolean
        get() =
            if (prefs.contains(SETTING_ENABLE_PHOTO_HIGHLIGHT_DIARY_MAIN)) {
                prefs.getBoolean(SETTING_ENABLE_PHOTO_HIGHLIGHT_DIARY_MAIN, false)
            } else {
                enablePhotoHighlight
            }
        set(enablePhotoHighlight) = prefs.edit { putBoolean(SETTING_ENABLE_PHOTO_HIGHLIGHT_DIARY_MAIN, enablePhotoHighlight) }

    var enablePhotoHighlightInDashboard: Boolean
        get() =
            if (prefs.contains(SETTING_ENABLE_PHOTO_HIGHLIGHT_DASHBOARD)) {
                prefs.getBoolean(SETTING_ENABLE_PHOTO_HIGHLIGHT_DASHBOARD, false)
            } else {
                enablePhotoHighlight
            }
        set(enablePhotoHighlight) = prefs.edit { putBoolean(SETTING_ENABLE_PHOTO_HIGHLIGHT_DASHBOARD, enablePhotoHighlight) }

    var enableStatusBarDarkenColor: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_STATUSBAR_DARKEN_COLOR, true)
        set(enableStatusBarDarkenColor) = prefs.edit { putBoolean(SETTING_ENABLE_STATUSBAR_DARKEN_COLOR, enableStatusBarDarkenColor) }

    var enableWelcomeDashboardPopup: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_WELCOME_DASHBOARD_POPUP, false)
        set(enableWelcomeDashboardPopup) = prefs.edit { putBoolean(SETTING_ENABLE_WELCOME_DASHBOARD_POPUP, enableWelcomeDashboardPopup) }

    var enableDDayFlexboxLayout: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_DDAY_FLEXBOX_LAYOUT, false)
        set(enableDDayFlexboxLayout) = prefs.edit { putBoolean(SETTING_ENABLE_DDAY_FLEXBOX_LAYOUT, enableDDayFlexboxLayout) }

    var enableDashboardCalendar: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_DASHBOARD_CALENDAR, true)
        set(enableDashboardCalendar) = prefs.edit { putBoolean(SETTING_ENABLE_DASHBOARD_CALENDAR, enableDashboardCalendar) }

    /**
     * The rule the dashboard writing streak counts with (issue #88): false keeps a chain of daily entries,
     * true is the two day rule that allows one skipped day.
     */
    var enableStreakTwoDayRule: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_STREAK_TWO_DAY_RULE, false)
        set(enableStreakTwoDayRule) = prefs.edit { putBoolean(SETTING_ENABLE_STREAK_TWO_DAY_RULE, enableStreakTwoDayRule) }

    var settingDatetimeFormat: String
        get() = prefs.getString(SETTING_DATETIME_FORMAT, DateTimeFormat.DATE_FULL_AND_TIME_SHORT.toString())!!
        set(settingDatetimeFormat) = prefs.edit { putString(SETTING_DATETIME_FORMAT, settingDatetimeFormat) }

    var settingTimeFormat: String
        get() = prefs.getString(SETTING_TIME_FORMAT, TimeFormatMode.SYSTEM_DEFAULT.name)!!
        set(settingTimeFormat) = prefs.edit { putString(SETTING_TIME_FORMAT, settingTimeFormat) }

    var enableAllDayDefault: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_ALL_DAY_DEFAULT, false)
        set(enableAllDayDefault) = prefs.edit { putBoolean(SETTING_ENABLE_ALL_DAY_DEFAULT, enableAllDayDefault) }

    var enableMarkdown: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_MARKDOWN, false)
        set(enableMarkdown) = prefs.edit { putBoolean(SETTING_ENABLE_MARKDOWN, enableMarkdown) }

    var enableDebugOptionToastLocation: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_TOAST_LOCATION, false)
        set(enableDebugOptionToastLocation) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_TOAST_LOCATION, enableDebugOptionToastLocation) }

    var enableDebugOptionToastAttachedPhoto: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_TOAST_ATTACHED_PHOTO, false)
        set(enableDebugOptionToastAttachedPhoto) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_TOAST_ATTACHED_PHOTO, enableDebugOptionToastAttachedPhoto) }

    var enableDebugOptionToastNotificationInfo: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_TOAST_NOTIFICATION_INFO, false)
        set(enableDebugOptionToastNotificationInfo) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_TOAST_NOTIFICATION_INFO, enableDebugOptionToastNotificationInfo) }

    var enableDebugOptionToastReviewFlowInfo: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_TOAST_REVIEW_FLOW_INFO, false)
        set(enableDebugOptionToastReviewFlowInfo) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_TOAST_REVIEW_FLOW_INFO, enableDebugOptionToastReviewFlowInfo) }

    var enableDebugOptionToastPhotoHighlightUpdateTime: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_TOAST_PHOTO_HIGHLIGHT_UPDATE_TIME, false)
        set(enableDebugOptionToastPhotoHighlightUpdateTime) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_TOAST_PHOTO_HIGHLIGHT_UPDATE_TIME, enableDebugOptionToastPhotoHighlightUpdateTime) }

    var enableDebugOptionVisibleDiarySequence: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_DIARY_SEQUENCE, false)
        set(enableDebugOptionVisibleDiarySequence) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_DIARY_SEQUENCE, enableDebugOptionVisibleDiarySequence) }

    var enableDebugOptionVisibleAlarmSequence: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_ALARM_SEQUENCE, false)
        set(enableDebugOptionVisibleAlarmSequence) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_ALARM_SEQUENCE, enableDebugOptionVisibleAlarmSequence) }

    var enableDebugOptionVisibleTreeStatus: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_TREE_STATUS, false)
        set(enableDebugOptionVisibleTreeStatus) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_TREE_STATUS, enableDebugOptionVisibleTreeStatus) }

    var enableDebugOptionVisibleChartWeight: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_CHART_WEIGHT, false)
        set(enableDebugOptionVisibleChartWeight) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_CHART_WEIGHT, enableDebugOptionVisibleChartWeight) }

    var enableDebugOptionVisibleFontPreviewEmoji: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_FONT_PREVIEW_EMOJI, false)
        set(enableDebugOptionVisibleFontPreviewEmoji) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_FONT_PREVIEW_EMOJI, enableDebugOptionVisibleFontPreviewEmoji) }

    var enableDebugOptionVisibleTemporaryDiary: Boolean
        get() = prefs.getBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_TEMPORARY_DIARY, false)
        set(enableDebugOptionVisibleTemporaryDiary) = prefs.edit { putBoolean(SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_TEMPORARY_DIARY, enableDebugOptionVisibleTemporaryDiary) }

    var enableJetpackRoomDatabase: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_JETPACK_ROOM_DATABASE, false)
        set(enableJetpackRoomDatabase) =
            prefs.edit {
                putBoolean(
                    SETTING_ENABLE_JETPACK_ROOM_DATABASE,
                    enableJetpackRoomDatabase,
                )
            }

    var gallerySpanCountLandscape: Int
        get() = prefs.getInt(SETTING_GALLERY_SPAN_COUNT_LANDSCAPE, 5)
        set(gallerySpanCountLandscape) = prefs.edit { putInt(SETTING_GALLERY_SPAN_COUNT_LANDSCAPE, gallerySpanCountLandscape) }

    var gallerySpanCountPortrait: Int
        get() = prefs.getInt(SETTING_GALLERY_SPAN_COUNT_PORTRAIT, 2)
        set(gallerySpanCountPortrait) = prefs.edit { putInt(SETTING_GALLERY_SPAN_COUNT_PORTRAIT, gallerySpanCountPortrait) }

    var visibleUnlinkedPhotos: Boolean
        get() = prefs.getBoolean(SETTING_VISIBLE_UNLINKED_PHOTOS, false)
        set(visibleUnlinkedPhotos) = prefs.edit { putBoolean(SETTING_VISIBLE_UNLINKED_PHOTOS, visibleUnlinkedPhotos) }

    var disableFutureDiary: Boolean
        get() = prefs.getBoolean(SETTING_DISABLE_FUTURE_DIARY, false)
        set(disableFutureDiary) = prefs.edit { putBoolean(SETTING_DISABLE_FUTURE_DIARY, disableFutureDiary) }

    var enableShakeDetector: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_SHAKE_DETECTOR, false)
        set(enableShakeDetector) = prefs.edit { putBoolean(SETTING_ENABLE_SHAKE_DETECTOR, enableShakeDetector) }

    var enableKeyboardIncognito: Boolean
        get() = prefs.getBoolean(SETTING_ENABLE_KEYBOARD_INCOGNITO, false)
        set(enableKeyboardIncognito) = prefs.edit { putBoolean(SETTING_ENABLE_KEYBOARD_INCOGNITO, enableKeyboardIncognito) }

    /**
     * Whether the main screen keeps its bottom sheet put away and shows only the button that brings it back
     * (issue #414). The state is a setting rather than a value of the screen alone, so the screen opens the way it
     * was left after a restart or a rotation, and a restored settings backup carries it.
     */
    var isMainBottomSheetCollapsed: Boolean
        get() = prefs.getBoolean(SETTING_MAIN_BOTTOM_SHEET_COLLAPSED, false)
        set(isMainBottomSheetCollapsed) =
            prefs.edit { putBoolean(SETTING_MAIN_BOTTOM_SHEET_COLLAPSED, isMainBottomSheetCollapsed) }

    var settingAppLanguage: String
        get() = prefs.getString(SETTING_APP_LANGUAGE, LANGUAGE_SYSTEM_DEFAULT)!!
        set(settingAppLanguage) = prefs.edit { putString(SETTING_APP_LANGUAGE, settingAppLanguage) }

    /**
     * The photos of the easter egg diary, as the easter egg feature used to collect them (issue #352).
     *
     * Nothing new writes this setting: the custom symbols live in the `custom_symbols` table since Step 1, and the
     * pickers, the renderers and the statistics read that table. It stays readable for the one-time migration of the
     * symbols of earlier versions, which falls back to it when the easter egg diary itself cannot be found.
     */
    var customSymbolPaths: List<PhotoUriDomain>
        get() {
            val jsonString = prefs.getString(SETTING_CUSTOM_SYMBOL_PATHS, null)
            return if (jsonString == null) {
                emptyList()
            } else {
                val type = object : TypeToken<List<PhotoUriDomain>>() {}.type
                Gson().fromJson(jsonString, type)
            }
        }
        set(value) = prefs.edit { putString(SETTING_CUSTOM_SYMBOL_PATHS, Gson().toJson(value)) }

    /**
     * Whether the custom symbols of the easter egg diary have been copied into the `custom_symbols` table
     * (issue #352).
     *
     * The migration runs once. Without the flag it would run again after the user deleted every custom symbol,
     * and bring the easter egg photos back as symbols the user already removed.
     */
    var customSymbolMigrationDone: Boolean
        get() = prefs.getBoolean(SETTING_CUSTOM_SYMBOL_MIGRATION_DONE, false)
        set(customSymbolMigrationDone) = prefs.edit { putBoolean(SETTING_CUSTOM_SYMBOL_MIGRATION_DONE, customSymbolMigrationDone) }

    /**
     * Moves the seven lock keys out of [legacyPrefs] and [prefs] into [lockPrefs], once per install.
     *
     * The platform backup copies every file of `shared_prefs/`, and `<exclude domain="sharedpref">` takes a whole
     * `.xml` rather than single keys, so a lock that has to stay out of a cloud backup or a device transfer needs a
     * file of its own - `data_extraction_rules.xml` excludes that one. These keys have lived in the two general bags
     * until this version, which is why they are copied over once and then removed: leaving them behind would keep them
     * inside the next backup of those two files, and the problem would only move one backup cycle forward.
     *
     * The order is what a crash may interrupt safely. The copied values are persisted first, then the source keys are
     * removed with `commit()`, and only then is [LOCK_PREFS_MIGRATED] written. A run interrupted before the removals
     * leaves the values in both files, and one interrupted before the marker copies nothing on the next launch (the
     * sources no longer hold the keys) and writes the marker alone, so no window leaves the app either unlocked or
     * half copied. Two threads racing the first construction write the same values to the same file and are harmless
     * for the same reason; the in-memory flag keeps every later construction out of the function.
     */
    private fun migrateLockPreferencesOnce() {
        if (lockPreferencesMigrated) return
        // The marker keeps this to once per install, but the bag is checked as well: an older version installed over
        // this one cannot see the lock file and writes the keys back into the general bags, so a lock set or changed
        // while downgraded has to be picked up on the next upgrade instead of staying behind in the platform backup.
        if (lockPrefs.getBoolean(LOCK_PREFS_MIGRATED, false) && !legacyBagsHoldLockKey()) {
            lockPreferencesMigrated = true
            return
        }

        // A key is copied only when its bag actually holds it, so an install that never set a lock gets no false or
        // "0000" row written into the new file.
        val lockEditor = lockPrefs.edit()
        val legacyEditor = legacyPrefs.edit()
        val prefsEditor = prefs.edit()

        if (legacyPrefs.contains(APP_LOCK_ENABLE)) {
            lockEditor.putBoolean(APP_LOCK_ENABLE, legacyPrefs.getBoolean(APP_LOCK_ENABLE, false))
            legacyEditor.remove(APP_LOCK_ENABLE)
        }
        if (legacyPrefs.contains(APP_LOCK_SAVED_PASSWORD)) {
            lockEditor.putString(APP_LOCK_SAVED_PASSWORD, legacyPrefs.getString(APP_LOCK_SAVED_PASSWORD, APP_LOCK_DEFAULT_PASSWORD))
            legacyEditor.remove(APP_LOCK_SAVED_PASSWORD)
        }
        if (prefs.contains(AAF_PIN_LOCK_PAUSE_MILLIS)) {
            lockEditor.putLong(AAF_PIN_LOCK_PAUSE_MILLIS, prefs.getLong(AAF_PIN_LOCK_PAUSE_MILLIS, 0L))
            prefsEditor.remove(AAF_PIN_LOCK_PAUSE_MILLIS)
        }

        // The guard blob is sealed with a Keystore key that never leaves the device that made it, so a blob this
        // device cannot open is dropped together with the settings that would ask for it: on the restored device the
        // fingerprint screen could only show its error guide, and the PIN lock the user still has is the lock that
        // works. containsAlias is a metadata check with no crypto operation and no prompt, so it runs here silently.
        val fingerprintGuardBlob = prefs.getString(FINGERPRINT_ENCRYPT_DATA, String.EMPTY).orEmpty()
        if (fingerprintGuardBlob.isEmpty() || containsFingerprintLockKey()) {
            if (prefs.contains(SETTING_FINGERPRINT_LOCK)) {
                lockEditor.putBoolean(SETTING_FINGERPRINT_LOCK, prefs.getBoolean(SETTING_FINGERPRINT_LOCK, false))
                prefsEditor.remove(SETTING_FINGERPRINT_LOCK)
            }
            if (prefs.contains(FINGERPRINT_ENCRYPT_DATA)) {
                lockEditor.putString(FINGERPRINT_ENCRYPT_DATA, fingerprintGuardBlob)
                prefsEditor.remove(FINGERPRINT_ENCRYPT_DATA)
            }
            if (prefs.contains(FINGERPRINT_ENCRYPT_DATA_IV)) {
                lockEditor.putString(FINGERPRINT_ENCRYPT_DATA_IV, prefs.getString(FINGERPRINT_ENCRYPT_DATA_IV, String.EMPTY).orEmpty())
                prefsEditor.remove(FINGERPRINT_ENCRYPT_DATA_IV)
            }
            if (prefs.contains(FINGERPRINT_AUTHENTICATION_FAIL_COUNT)) {
                lockEditor.putInt(FINGERPRINT_AUTHENTICATION_FAIL_COUNT, prefs.getInt(FINGERPRINT_AUTHENTICATION_FAIL_COUNT, 0))
                prefsEditor.remove(FINGERPRINT_AUTHENTICATION_FAIL_COUNT)
            }
        } else {
            // Nothing of the fingerprint lock is copied: no blob this device cannot open, no counter that belongs to
            // it, and the switch that would start that screen is written as off.
            lockEditor.putBoolean(SETTING_FINGERPRINT_LOCK, false)
            prefsEditor.remove(SETTING_FINGERPRINT_LOCK)
            prefsEditor.remove(FINGERPRINT_ENCRYPT_DATA)
            prefsEditor.remove(FINGERPRINT_ENCRYPT_DATA_IV)
            prefsEditor.remove(FINGERPRINT_AUTHENTICATION_FAIL_COUNT)
        }

        lockEditor.commit()
        legacyEditor.commit()
        prefsEditor.commit()
        lockPrefs.edit().putBoolean(LOCK_PREFS_MIGRATED, true).commit()
        lockPreferencesMigrated = true
    }

    /** Whether the two general bags still hold a lock key, which only a version built before [lockPrefs] writes. */
    private fun legacyBagsHoldLockKey(): Boolean = LOCK_KEYS.any { legacyPrefs.contains(it) || prefs.contains(it) }

    /** Whether this device holds the Keystore key the fingerprint guard blob was sealed with. */
    private fun containsFingerprintLockKey(): Boolean =
        try {
            KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }.containsAlias(FingerprintLockConstants.KEY_NAME)
        } catch (_: Exception) {
            false
        }

    companion object {
        /** The file holding the PIN and fingerprint lock state; `data_extraction_rules.xml` excludes it from backups. */
        private const val LOCK_PREFS_NAME = "aaf_lock_prefs"

        /** Set once the lock keys have been moved into [LOCK_PREFS_NAME], so the migration happens once per install. */
        private const val LOCK_PREFS_MIGRATED = "lock_prefs_migrated"

        /** The seven keys [migrateLockPreferencesOnce] owns, wherever an older version of the app left them. */
        private val LOCK_KEYS =
            listOf(
                APP_LOCK_ENABLE,
                APP_LOCK_SAVED_PASSWORD,
                AAF_PIN_LOCK_PAUSE_MILLIS,
                SETTING_FINGERPRINT_LOCK,
                FINGERPRINT_ENCRYPT_DATA,
                FINGERPRINT_ENCRYPT_DATA_IV,
                FINGERPRINT_AUTHENTICATION_FAIL_COUNT,
            )

        private const val ANDROID_KEY_STORE = "AndroidKeyStore"

        /**
         * Whether this process already ran the lock migration. `Context.config` builds a [Config] on every access, so
         * this keeps the common case to one field read, and [LOCK_PREFS_MIGRATED] on disk is what survives a restart.
         */
        @Volatile
        private var lockPreferencesMigrated = false

        fun newInstance(context: Context) = Config(context)
    }
}
