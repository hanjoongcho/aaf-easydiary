package me.blog.korn123.easydiary.extensions

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlendMode
import android.graphics.BlendModeColorFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkInfo
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.Spannable
import android.text.SpannableString
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.URLSpan
import android.text.util.Linkify
import android.util.TypedValue
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.MarginLayoutParams
import android.view.Window
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.SwitchCompat
import androidx.browser.customtabs.CustomTabsIntent
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import androidx.core.location.LocationManagerCompat
import androidx.core.os.LocaleListCompat
import androidx.core.view.updateLayoutParams
import androidx.preference.PreferenceManager
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestBuilder
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.bumptech.glide.request.target.Target
import com.google.android.material.snackbar.Snackbar
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.ext.tables.TableTheme
import io.noties.markwon.html.HtmlPlugin
import io.noties.markwon.image.AsyncDrawable
import io.noties.markwon.image.glide.GlideImagesPlugin
import io.noties.markwon.linkify.LinkifyPlugin
import io.noties.markwon.movement.MovementMethodPlugin
import io.noties.markwon.utils.Dip
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.DiaryMainActivity
import me.blog.korn123.easydiary.activities.DiaryReadingActivity
import me.blog.korn123.easydiary.activities.DiaryWritingActivity
import me.blog.korn123.easydiary.activities.SettingsActivity
import me.blog.korn123.easydiary.databinding.DialogMessageBinding
import me.blog.korn123.easydiary.databinding.PartialDialogTitleBinding
import me.blog.korn123.easydiary.di.ApplicationScope
import me.blog.korn123.easydiary.domain.model.ActionLog
import me.blog.korn123.easydiary.domain.model.Alarm
import me.blog.korn123.easydiary.domain.model.DDay
import me.blog.korn123.easydiary.domain.model.Diary
import me.blog.korn123.easydiary.domain.model.NotificationInfo
import me.blog.korn123.easydiary.domain.repository.ActionLogRepository
import me.blog.korn123.easydiary.domain.repository.AlarmRepository
import me.blog.korn123.easydiary.domain.repository.DDayRepository
import me.blog.korn123.easydiary.domain.repository.CustomSymbolRepository
import me.blog.korn123.easydiary.domain.repository.DiaryRepository
import me.blog.korn123.easydiary.domain.repository.TagRepository
import me.blog.korn123.easydiary.enums.ActionLogKey
import me.blog.korn123.easydiary.enums.Calculation
import me.blog.korn123.easydiary.enums.DateTimeFormat
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.enums.Launcher
import me.blog.korn123.easydiary.enums.TimeFormatMode
import me.blog.korn123.easydiary.helper.*
import me.blog.korn123.easydiary.helper.AlarmConstants
import me.blog.korn123.easydiary.helper.AlarmWorkExecutor
import me.blog.korn123.easydiary.helper.BACKUP_DB_DIRECTORY
import me.blog.korn123.easydiary.helper.CAPTURE_CAMERA_FILE_NAME
import me.blog.korn123.easydiary.helper.Config
import me.blog.korn123.easydiary.helper.DAILY_TODO
import me.blog.korn123.easydiary.helper.DIARY_EXECUTION_MODE
import me.blog.korn123.easydiary.helper.DIARY_PHOTO_DIRECTORY
import me.blog.korn123.easydiary.helper.DIARY_SEARCH_QUERY_CASE_SENSITIVE
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.DOZE_SCHEDULE
import me.blog.korn123.easydiary.helper.ENABLE_CARD_VIEW_POLICY
import me.blog.korn123.easydiary.helper.EXECUTION_MODE_ACCESS_FROM_OUTSIDE
import me.blog.korn123.easydiary.helper.HOLD_POSITION_ENTER_EDIT_SCREEN
import me.blog.korn123.easydiary.helper.LINE_SPACING_SCALE_FACTOR
import me.blog.korn123.easydiary.helper.MIME_TYPE_BINARY
import me.blog.korn123.easydiary.helper.NOTIFICATION_CHANNEL_DESCRIPTION
import me.blog.korn123.easydiary.helper.NOTIFICATION_CHANNEL_ID
import me.blog.korn123.easydiary.helper.NOTIFICATION_ID
import me.blog.korn123.easydiary.helper.NotificationConstants
import me.blog.korn123.easydiary.helper.PERMISSION_ACCESS_COARSE_LOCATION
import me.blog.korn123.easydiary.helper.PERMISSION_ACCESS_FINE_LOCATION
import me.blog.korn123.easydiary.helper.RoomConstants
import me.blog.korn123.easydiary.helper.SETTING_BOLD_STYLE
import me.blog.korn123.easydiary.helper.SETTING_CALENDAR_SORTING
import me.blog.korn123.easydiary.helper.SETTING_CALENDAR_START_DAY
import me.blog.korn123.easydiary.helper.SETTING_CONTENTS_SUMMARY
import me.blog.korn123.easydiary.helper.SETTING_COUNT_CHARACTERS
import me.blog.korn123.easydiary.helper.SETTING_FONT_NAME
import me.blog.korn123.easydiary.helper.SETTING_FONT_SIZE
import me.blog.korn123.easydiary.helper.SETTING_FONT_SIZE_SP
import me.blog.korn123.easydiary.helper.SETTING_SELECTED_SYMBOLS
import me.blog.korn123.easydiary.helper.SETTING_SUMMARY_MAX_LINES
import me.blog.korn123.easydiary.helper.SETTING_THUMBNAIL_SIZE
import me.blog.korn123.easydiary.helper.SettingConstants
import me.blog.korn123.easydiary.receivers.AlarmReceiver
import me.blog.korn123.easydiary.services.NotificationService
import me.blog.korn123.easydiary.utils.ClickableLinkUtils
import me.blog.korn123.easydiary.utils.CustomSymbolBackup
import me.blog.korn123.easydiary.utils.CustomSymbolRestore
import me.blog.korn123.easydiary.utils.DateUtils
import me.blog.korn123.easydiary.utils.DiaryLinkRange
import me.blog.korn123.easydiary.utils.DiaryLinkTarget
import me.blog.korn123.easydiary.utils.DiaryLinkUtils
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils
import me.blog.korn123.easydiary.views.FixedCardView
import me.blog.korn123.easydiary.views.FixedTextView
import me.blog.korn123.easydiary.views.ItemCardView
import me.blog.korn123.easydiary.views.MyEditText
import me.blog.korn123.easydiary.views.MyFloatingActionButton
import me.blog.korn123.easydiary.views.MySwitchCompat
import me.blog.korn123.easydiary.views.MyTextView
import net.lingala.zip4j.io.inputstream.ZipInputStream as Zip4jInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt
import me.blog.korn123.easydiary.domain.model.ActionLog as ActionLogDomain
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain
import me.blog.korn123.easydiary.domain.model.Diary as DiaryDomain
import me.blog.korn123.easydiary.domain.model.DiaryTagLink as DiaryTagLinkDomain
import me.blog.korn123.easydiary.domain.model.PhotoUri as PhotoUriDomain
import me.blog.korn123.easydiary.domain.model.Tag as TagDomain

/**
 * Created by CHO HANJOONG on 2018-02-06.
 * This code based 'Simple-Commons' package
 * You can see original 'Simple-Commons' from below link.
 * https://github.com/SimpleMobileTools/Simple-Commons
 */

/***************************************************************************************************
 *   Hilt EntryPoint for Repository access in extensions
 ***************************************************************************************************/

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AlarmRepositoryEntryPoint {
    fun alarmRepository(): AlarmRepository
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DiaryRepositoryEntryPoint {
    fun diaryRepository(): DiaryRepository
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ActionLogRepositoryEntryPoint {
    fun actionLogRepository(): ActionLogRepository
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DDayRepositoryEntryPoint {
    fun dDayRepository(): DDayRepository
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TagRepositoryEntryPoint {
    fun tagRepository(): TagRepository
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CustomSymbolRepositoryEntryPoint {
    fun customSymbolRepository(): CustomSymbolRepository
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ApplicationScopeEntryPoint {
    @ApplicationScope
    fun applicationScope(): CoroutineScope
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PhotoHighlightManagerEntryPoint {
    fun photoHighlightManager(): PhotoHighlightManager
}

/**
 * The photo highlight cache shared by the main screen and the dashboard (issue #399). A screen that changes what the
 * banner draws — a setting toggle, a saved entry — drops it here so the next request scans again.
 */
val Context.photoHighlightManager: PhotoHighlightManager
    get() =
        EntryPointAccessors
            .fromApplication(
                applicationContext,
                PhotoHighlightManagerEntryPoint::class.java,
            ).photoHighlightManager()

val Context.alarmRepository: AlarmRepository
    get() =
        EntryPointAccessors
            .fromApplication(
                this,
                AlarmRepositoryEntryPoint::class.java,
            ).alarmRepository()

val Context.diaryRepository: DiaryRepository
    get() =
        EntryPointAccessors
            .fromApplication(
                applicationContext,
                DiaryRepositoryEntryPoint::class.java,
            ).diaryRepository()

val Context.actionLogRepository: ActionLogRepository
    get() =
        EntryPointAccessors
            .fromApplication(
                applicationContext,
                ActionLogRepositoryEntryPoint::class.java,
            ).actionLogRepository()

val Context.dDayRepository: DDayRepository
    get() =
        EntryPointAccessors
            .fromApplication(
                applicationContext,
                DDayRepositoryEntryPoint::class.java,
            ).dDayRepository()

val Context.tagRepository: TagRepository
    get() =
        EntryPointAccessors
            .fromApplication(
                applicationContext,
                TagRepositoryEntryPoint::class.java,
            ).tagRepository()

val Context.customSymbolRepository: CustomSymbolRepository
    get() =
        EntryPointAccessors
            .fromApplication(
                applicationContext,
                CustomSymbolRepositoryEntryPoint::class.java,
            ).customSymbolRepository()

val Context.applicationScope: CoroutineScope
    get() =
        EntryPointAccessors
            .fromApplication(
                applicationContext,
                ApplicationScopeEntryPoint::class.java,
            ).applicationScope()

/***************************************************************************************************
 *   Alarm Extension
 *
 ***************************************************************************************************/
fun Context.openNotification(
    alarm: AlarmDomain,
    message: String? = null,
) {
    val pendingIntent = getAlarmNotificationIntent(alarm)
    val notification = getAlarmNotification(pendingIntent, alarm, message)
    val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    notificationManager.notify(alarm.alarmId, notification)

    val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
    if (isScreenOn()) {
        scheduleNextAlarm(alarm, true)
    } else {
        scheduleNextAlarm(alarm, false)
        powerManager
            .newWakeLock(
                PowerManager.FULL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
                "myApp:notificationLock",
            ).apply {
                acquire(3000)
            }
    }
}

/**
 * Builds the ongoing notification that shows a Google Calendar sync has started, before it fetches anything.
 *
 * It takes the schedule's own notification id and channel, so the result [openNotification] posts when the sync ends
 * replaces this one instead of leaving a second notification behind. It stays ongoing and shows an indeterminate
 * progress bar until then. The next run is not booked here: [openNotification] books it once when the sync is done, so
 * a run never registers its next alarm twice.
 *
 * The sync runs inside `CalendarSyncService` and hands this notification straight to `startForeground`, which is why
 * the builder returns the notification instead of posting it itself.
 */
@SuppressLint("NewApi")
fun Context.createCalendarSyncProgressNotification(alarm: AlarmDomain): Notification {
    val importance = NotificationManager.IMPORTANCE_HIGH
    val channel =
        NotificationChannel("${NOTIFICATION_CHANNEL_ID}_alarm", getString(R.string.notification_channel_name_alarm), importance)
    channel.description = NOTIFICATION_CHANNEL_DESCRIPTION
    val notificationManager = getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
    notificationManager.createNotificationChannel(channel)

    val description = getString(R.string.schedule_calendar_sync_in_progress)
    val builder =
        NotificationCompat
            .Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_alarm")
            .setDefaults(Notification.DEFAULT_ALL)
            .setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.logo_google_calendar))
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setProgress(0, 0, true)
            .setContentTitle(if (config.enableDebugOptionVisibleAlarmSequence) "[${alarm.alarmId}] ${alarm.label}" else alarm.label)
            .setContentText(description)
            .setStyle(NotificationCompat.BigTextStyle().bigText(description))
            .setContentIntent(getAlarmNotificationIntent(alarm))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
    return builder.build()
}

fun Context.reExecuteGmsBackup(
    alarm: AlarmDomain,
    errorMessage: String,
    className: String,
) {
    applicationScope.launch {
        actionLogRepository.insertActionLog(
            ActionLogDomain(
                className = className,
                signature = "reExecuteGmsBackup",
                key = ActionLogKey.WARN,
                value = errorMessage,
            ),
        )
        alarmRepository.updateAlarm(alarm.copy(retryCount = alarm.retryCount + 1))
        openSnoozeNotification(alarm)
    }
}

// fun Context.executeGmsBackup(alarm: Alarm) {
//    val realmPath = EasyDiaryDbHelper.getRealmPath()
//    GoogleOAuthHelper.getGoogleSignAccount(this)?.account?.let { account ->
//        DriveServiceHelper(this, account).run {
//            initDriveWorkingDirectory(DriveServiceHelper.AAF_EASY_DIARY_REALM_FOLDER_NAME) { realmFolderId ->
//                if (realmFolderId != null) {
//                    createFile(
//                        realmFolderId, realmPath,
//                        DIARY_DB_NAME + "_" + DateUtils.getCurrentDateTime("yyyyMMdd_HHmmss"),
//                        EasyDiaryUtils.easyDiaryMimeType
//                    ).addOnSuccessListener {
//                        openNotification(alarm)
//                    }.addOnFailureListener {}
//                } else {
//                    reExecuteGmsBackup(alarm, "The realm folder ID is not valid.")
//                }
//            }
//        }
//    }
// }

@SuppressLint("NewApi", "LaunchActivityFromNotification")
fun Context.openSnoozeNotification(alarm: AlarmDomain) {
    val notificationManager = getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
    val importance = NotificationManager.IMPORTANCE_HIGH
    val channel =
        NotificationChannel("${NOTIFICATION_CHANNEL_ID}_alarm", getString(R.string.notification_channel_name_alarm), importance)
    channel.description = NOTIFICATION_CHANNEL_DESCRIPTION
    notificationManager.createNotificationChannel(channel)

    val builder =
        NotificationCompat
            .Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_alarm")
            .setDefaults(Notification.DEFAULT_ALL)
            .setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.ic_schedule_error))
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentTitle(
                if (config.enableDebugOptionVisibleAlarmSequence) {
                    "[${alarm.alarmId}] ${getString(
                        R.string.schedule_gms_error_title,
                    )}"
                } else {
                    getString(R.string.schedule_gms_error_title)
                },
            ).setContentText(getString(R.string.schedule_gms_error_message))
            .setStyle(
                NotificationCompat
                    .BigTextStyle()
                    .bigText(
                        getString(R.string.schedule_gms_error_message),
                    ).setSummaryText(getString(R.string.schedule_gms_error_title)),
            ).setContentIntent(
                PendingIntent.getBroadcast(
                    this,
                    alarm.alarmId,
                    Intent(this, AlarmReceiver::class.java).apply {
                        putExtra(DOZE_SCHEDULE, true)
                    },
                    pendingIntentFlag(),
                ),
            )
    notificationManager.notify(alarm.alarmId, builder.build())
}

/**
 * Reports a scheduled full backup that could not write its archive because the destination folder is unusable: the
 * persisted grant was revoked (cleared by the system, or the app was reinstalled) or the folder was deleted.
 *
 * It is posted on [notificationId], the id of the schedule's own result notification, so the run leaves one message
 * about itself rather than a "completed" and a failure side by side, and it opens the schedule page of the settings
 * where the folder is picked again.
 */
@SuppressLint("NewApi", "LaunchActivityFromNotification")
fun Context.openBackupDestinationUnavailableNotification(
    notificationId: Int,
    scheduleLabel: String?,
) {
    val notificationManager = getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
    val importance = NotificationManager.IMPORTANCE_HIGH
    val channel =
        NotificationChannel("${NOTIFICATION_CHANNEL_ID}_alarm", getString(R.string.notification_channel_name_alarm), importance)
    channel.description = NOTIFICATION_CHANNEL_DESCRIPTION
    notificationManager.createNotificationChannel(channel)

    val message = getString(R.string.schedule_backup_external_invalid_message)
    val label = scheduleLabel?.takeIf { it.isNotBlank() }
    val title =
        when {
            config.enableDebugOptionVisibleAlarmSequence && label != null -> "[$notificationId] $label"
            config.enableDebugOptionVisibleAlarmSequence -> "[$notificationId] ${getString(R.string.schedule_backup_external_invalid_title)}"
            label != null -> label
            else -> getString(R.string.schedule_backup_external_invalid_title)
        }
    val builder =
        NotificationCompat
            .Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_alarm")
            .setDefaults(Notification.DEFAULT_ALL)
            .setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.ic_schedule_error))
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(
                NotificationCompat
                    .BigTextStyle()
                    .bigText(message)
                    .setSummaryText(getString(R.string.schedule_backup_external_invalid_title)),
            ).setContentIntent(
                PendingIntent.getActivity(
                    this,
                    notificationId,
                    scheduleSettingsPageIntent(),
                    pendingIntentFlag(),
                ),
            )
    notificationManager.notify(notificationId, builder.build())
}

/**
 * Reports a schedule that was turned off because the backup password it keeps could not be opened on this device.
 *
 * The password is sealed with a key of the Android Keystore, and such a key never leaves the device that made it: a row
 * restored from another device, from a device-to-device transfer or from the platform backup after the Keystore was
 * reset carries an envelope nothing here can open, and so does a row whose key was dropped. The run is skipped rather
 * than written without the password - the user asked for an encrypted archive, and a plain one in its place would be a
 * readable copy where they expect a locked one - so the schedule is turned off and this message says why and what to do.
 *
 * It is posted on its own id, in [NOTIFICATION_BACKUP_PASSWORD_UNREADABLE_ID_BASE] and up, so it stays beside the
 * result notification a schedule's runs post under the alarm id. A tap opens the schedule page of the settings, where
 * the password is entered again and the schedule is turned back on.
 */
@SuppressLint("NewApi", "LaunchActivityFromNotification")
fun Context.openBackupPasswordUnreadableNotification(
    notificationId: Int,
    scheduleLabel: String?,
    message: String,
) {
    val notificationManager = getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
    val importance = NotificationManager.IMPORTANCE_HIGH
    val channel =
        NotificationChannel("${NOTIFICATION_CHANNEL_ID}_alarm", getString(R.string.notification_channel_name_alarm), importance)
    channel.description = NOTIFICATION_CHANNEL_DESCRIPTION
    notificationManager.createNotificationChannel(channel)

    val label = scheduleLabel?.takeIf { it.isNotBlank() }
    val title =
        when {
            config.enableDebugOptionVisibleAlarmSequence && label != null -> "[$notificationId] $label"
            config.enableDebugOptionVisibleAlarmSequence -> "[$notificationId] ${getString(R.string.schedule_backup_password_unreadable_title)}"
            label != null -> label
            else -> getString(R.string.schedule_backup_password_unreadable_title)
        }
    val builder =
        NotificationCompat
            .Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_alarm")
            .setDefaults(Notification.DEFAULT_ALL)
            .setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.ic_schedule_error))
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(
                NotificationCompat
                    .BigTextStyle()
                    .bigText(message)
                    .setSummaryText(getString(R.string.schedule_backup_password_unreadable_title)),
            ).setContentIntent(
                PendingIntent.getActivity(
                    this,
                    notificationId,
                    scheduleSettingsPageIntent(),
                    pendingIntentFlag(),
                ),
            )
    notificationManager.notify(notificationId, builder.build())
}

/**
 * Turns a schedule off because the backup password it keeps could not be opened, and says so.
 *
 * The password is dropped and the schedule is disabled on the row, so the edit screen shows an empty password field and
 * a switch the user has to turn back on, and the pending alarm is cancelled so no run fires before that. The row is
 * re-read before the write, the same way the edit screen saves, so a change made in the meantime is not overwritten
 * with this copy of the alarm. The repair is best effort: failing to write it must not fail the run that asked for it,
 * and the message is posted either way, because the schedule is being skipped whatever the row ends up holding.
 */
suspend fun Context.disableScheduleWithUnreadableBackupPassword(alarm: AlarmDomain) {
    alarm.backupPassword = null
    alarm.isEnabled = false
    try {
        alarmRepository.getAlarmById(alarm.alarmId)?.let { row ->
            row.backupPassword = null
            row.isEnabled = false
            alarmRepository.updateAlarm(row)
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    cancelAlarmClock(alarm)
    openBackupPasswordUnreadableNotification(
        notificationId = NOTIFICATION_BACKUP_PASSWORD_UNREADABLE_ID_BASE + alarm.alarmId,
        scheduleLabel = alarm.label,
        message = getString(R.string.schedule_backup_password_unreadable_message),
    )
}

/**
 * Turns off a schedule of a type this build cannot run, and says which type it was.
 *
 * The calendar sync and the Google Drive backup both need the Google Play services of the Google Play build, so a build
 * without Google integration can only hold such a schedule when a database export or the platform backup of the Google
 * Play build was restored into it. Its runs would fire, do nothing and never come back - the executor of this build has
 * no branch for the type - so the schedule is turned off the same way the password case does it: disabled on the row,
 * its pending alarm cancelled, and a message that names [titleResId] explains why. A tap opens the schedule page of the
 * settings, where the schedule is deleted or replaced with a type this build supports.
 */
suspend fun Context.disableUnsupportedSchedule(
    alarm: AlarmDomain,
    titleResId: Int,
    messageResId: Int,
) {
    alarm.isEnabled = false
    try {
        alarmRepository.getAlarmById(alarm.alarmId)?.let { row ->
            row.isEnabled = false
            alarmRepository.updateAlarm(row)
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    cancelAlarmClock(alarm)
    openScheduleProblemNotification(
        notificationId = alarm.alarmId,
        scheduleLabel = alarm.label,
        title = getString(titleResId),
        message = getString(messageResId),
        contentIntent = PendingIntent.getActivity(this, alarm.alarmId, scheduleSettingsPageIntent(), pendingIntentFlag()),
    )
}

/**
 * Reports a schedule whose Google sign-in is missing on this device, and opens the settings page where it is signed in.
 *
 * Neither the calendar sync nor the Drive backup can reach Google without an account, and both keep their next run:
 * the schedule is only waiting for the sign-in, so it resumes by itself once the user is signed in again.
 */
fun Context.openScheduleSignInRequiredNotification(
    notificationId: Int,
    scheduleLabel: String?,
    titleResId: Int,
    messageResId: Int,
) {
    openScheduleProblemNotification(
        notificationId = notificationId,
        scheduleLabel = scheduleLabel,
        title = getString(titleResId),
        message = getString(messageResId),
        contentIntent = PendingIntent.getActivity(this, notificationId, googleSettingsPageIntent(), pendingIntentFlag()),
    )
}

/**
 * Posts a message about a schedule that could not do its work: a Google sign-in it needs is missing, or its type does
 * not exist in this build.
 *
 * Such a run posts no result of its own, so the message takes the id of the schedule's own notification and the run
 * leaves one message about itself instead of a "completed" beside a failure. A tap opens [contentIntent], the screen
 * where the user repairs what the message names.
 */
@SuppressLint("NewApi", "LaunchActivityFromNotification")
private fun Context.openScheduleProblemNotification(
    notificationId: Int,
    scheduleLabel: String?,
    title: String,
    message: String,
    contentIntent: PendingIntent,
) {
    val notificationManager = getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
    val importance = NotificationManager.IMPORTANCE_HIGH
    val channel =
        NotificationChannel("${NOTIFICATION_CHANNEL_ID}_alarm", getString(R.string.notification_channel_name_alarm), importance)
    channel.description = NOTIFICATION_CHANNEL_DESCRIPTION
    notificationManager.createNotificationChannel(channel)

    val label = scheduleLabel?.takeIf { it.isNotBlank() }
    val contentTitle =
        when {
            config.enableDebugOptionVisibleAlarmSequence && label != null -> "[$notificationId] $label"
            config.enableDebugOptionVisibleAlarmSequence -> "[$notificationId] $title"
            label != null -> label
            else -> title
        }
    val builder =
        NotificationCompat
            .Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_alarm")
            .setDefaults(Notification.DEFAULT_ALL)
            .setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.drawable.ic_schedule_error))
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentTitle(contentTitle)
            .setContentText(message)
            .setStyle(
                NotificationCompat
                    .BigTextStyle()
                    .bigText(message)
                    .setSummaryText(title),
            ).setContentIntent(contentIntent)
    notificationManager.notify(notificationId, builder.build())
}

/**
 * Says that Android is not allowing the app to schedule exact alarms, so the schedules that are turned on have no next
 * run registered.
 *
 * It is posted on its own id rather than on a schedule's, because the cause is one setting of the whole app and one
 * message covers every schedule it holds. A tap opens the schedule page of the settings, where the state is shown above
 * the schedules and the system screen that grants the permission is one press away.
 */
@SuppressLint("NewApi", "LaunchActivityFromNotification")
fun Context.openExactAlarmPermissionRequiredNotification(
    notificationId: Int,
    message: String,
) {
    openScheduleProblemNotification(
        notificationId = notificationId,
        scheduleLabel = null,
        title = getString(R.string.schedule_exact_alarm_permission_required_title),
        message = message,
        contentIntent = PendingIntent.getActivity(this, notificationId, scheduleSettingsPageIntent(), pendingIntentFlag()),
    )
}

/**
 * The settings screen opened on its schedule page: what the alarm clock shows for an upcoming run and what a
 * notification about a schedule opens.
 *
 * `CLEAR_TOP or SINGLE_TOP` hands a tap to the settings screen when it is already in the task instead of stacking a
 * second copy on top of it; [SettingsActivity] re-reads [SettingConstants.OPEN_SCHEDULE_SETTINGS] in `onNewIntent` for
 * that case.
 */
private fun Context.scheduleSettingsPageIntent() =
    Intent(this, SettingsActivity::class.java).apply {
        putExtra(SettingConstants.OPEN_SCHEDULE_SETTINGS, true)
        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

/**
 * The settings screen opened on its Google Drive page, where the Google account is signed in and the calendar sync
 * lives: what a notification about a missing sign-in opens.
 *
 * It carries the same reuse flags as [scheduleSettingsPageIntent], and [SettingsActivity] re-reads
 * [SettingConstants.OPEN_GOOGLE_SETTINGS] in `onNewIntent` for the same reason.
 */
private fun Context.googleSettingsPageIntent() =
    Intent(this, SettingsActivity::class.java).apply {
        putExtra(SettingConstants.OPEN_GOOGLE_SETTINGS, true)
        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

fun Context.getOpenAlarmTabIntent(alarm: AlarmDomain): PendingIntent {
    val intent: Intent? =
        when (alarm.workMode) {
            AlarmConstants.WORK_MODE_DIARY_WRITING -> {
                Intent(this, DiaryWritingActivity::class.java).apply {
                    putExtra(DIARY_EXECUTION_MODE, EXECUTION_MODE_ACCESS_FROM_OUTSIDE)
                }
            }

            AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL, AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS, AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC -> {
                Intent(this, DiaryMainActivity::class.java)
            }

            AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL -> {
                // The result of this schedule is a file in a folder the user picked, and the reason a run cannot write
                // it is that folder. The schedule page lists the schedule that has to be edited, so the upcoming alarm
                // shows it there. A run that finished keeps this off its notification - see
                // [getAlarmNotificationIntent] - because there is nothing left to edit.
                scheduleSettingsPageIntent()
            }

            else -> {
                null
            }
        }
    return PendingIntent.getActivity(this, alarm.alarmId, intent, pendingIntentFlag())
}

/**
 * The tap target of a schedule's own notification.
 *
 * The external full backup reports the archive it wrote into the folder the user picked, and a run that finished has
 * nothing left to open: a tap only takes the message away, which the auto-cancelling notification does by itself once
 * its content intent is sent. An empty broadcast is enough for that, and unlike an activity it is not held back by the
 * background activity launch rules of Android 10 and later, which an unattended run firing with the app in the
 * background runs into.
 *
 * The alarm clock keeps [getOpenAlarmTabIntent], so tapping the upcoming alarm still shows the schedule that will run.
 */
fun Context.getAlarmNotificationIntent(alarm: AlarmDomain): PendingIntent =
    when (alarm.workMode) {
        AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL -> {
            PendingIntent.getBroadcast(this, alarm.alarmId, Intent(), pendingIntentFlag())
        }

        else -> {
            getOpenAlarmTabIntent(alarm)
        }
    }

fun Context.getAlarmIntent(alarm: AlarmDomain): PendingIntent {
    val intent = Intent(this, AlarmReceiver::class.java)
    intent.putExtra(SettingConstants.ALARM_ID, alarm.alarmId)
    return PendingIntent.getBroadcast(this, alarm.alarmId, intent, pendingIntentFlag())
}

fun Context.cancelAlarmClock(alarm: AlarmDomain) {
    val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
    alarmManager.cancel(getAlarmIntent(alarm))
}

/**
 * Whether this device lets the app register an alarm that has to start at an exact time.
 *
 * `SCHEDULE_EXACT_ALARM` is not a runtime permission the app can ask for in a dialog but a special access the user gives
 * in the system settings, and the platform both starts a fresh install without it (Android 14 and later, for an app
 * targeting 33 or later) and deletes every alarm already registered as soon as it is taken away. So the schedules can
 * be on the rows and still have nothing behind them, which is what the screens and the messages read this for.
 */
fun Context.canScheduleExactAlarms(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
    return alarmManager.canScheduleExactAlarms()
}

/**
 * Whether this device lets the app post a notification.
 *
 * `POST_NOTIFICATIONS` is a runtime permission since Android 13, so a fresh install answers no until the user allows it,
 * and a notification posted without it is dropped by the system without a word. The screens read this to say why a
 * schedule that is on may run silently; below Android 13 the permission does not exist and nothing is in the way.
 */
fun Context.canPostNotifications(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        checkPermission(arrayOf(Manifest.permission.POST_NOTIFICATIONS))

/**
 * Opens the system screen that holds this app's notification switch.
 *
 * Notifications are not granted through a dialog once the app cannot put one up any more (the user turned them off in
 * the system settings, or the system dialog was denied enough times), so this is the way out offered beside the
 * explanation. `EXTRA_APP_PACKAGE` names this app, so the screen lands on its own notification page instead of the
 * list of every app that posts notifications.
 */
fun Context.openAppNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        },
    )
}

/**
 * Registers the next run of [alarm] as an alarm clock.
 *
 * Returns whether an alarm was registered. Without the exact alarm permission Android refuses the registration, and
 * this says so through the result instead of returning without a word: a schedule that is on, dismissed with the
 * remaining time in [showToast], and never wakes the app up is the failure this guards against. The caller decides what
 * the user is told, because only the caller knows whether the user is looking (see
 * [openExactAlarmPermissionRequiredNotification] and `SettingsScheduleFragment`).
 *
 * [minTriggerSeconds] lifts a next run that would fire sooner than that; the boot rescheduling uses it to keep the
 * alarm out of the boot broadcast's foreground-service allowlist window (see [setupAlarmClock]).
 */
fun Context.scheduleNextAlarm(
    alarm: AlarmDomain,
    showToast: Boolean,
    minTriggerSeconds: Int = 0,
): Boolean {
    if (!canScheduleExactAlarms()) return false

    val calendar = Calendar.getInstance()
    calendar.firstDayOfWeek = Calendar.MONDAY
    for (i in 0..7) {
        val currentDay = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val isCorrectDay = alarm.days and 2.0.pow(currentDay).toInt() != 0
        val currentTimeInMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        if (isCorrectDay && (alarm.timeInMinutes > currentTimeInMinutes || i > 0)) {
            val triggerInMinutes = alarm.timeInMinutes - currentTimeInMinutes + (i * DAY_MINUTES)
            setupAlarmClock(alarm, triggerInMinutes * 60 - calendar.get(Calendar.SECOND), minTriggerSeconds)

            if (showToast) {
                showRemainingTimeMessage(triggerInMinutes)
            }
            return true
        } else {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }
    }
    return false
}

/**
 * Books [alarm] at [triggerInSeconds] from now.
 *
 * [minTriggerSeconds] is a floor for that delay. A `BOOT_COMPLETED` broadcast gives the app a 20 second temporary
 * allowlist for starting foreground services from the boot reason; an alarm clock broadcast that fires inside that
 * window inherits the remaining entry instead of getting its own, and a `dataSync` service started by the schedule is
 * not allowed to start from the boot reason. Raising the trigger to [minTriggerSeconds] keeps the alarm past the
 * window while leaving the schedule itself as it is; normal scheduling leaves the floor at 0.
 */
fun Context.setupAlarmClock(
    alarm: AlarmDomain,
    triggerInSeconds: Int,
    minTriggerSeconds: Int = 0,
) {
    val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val targetMS = System.currentTimeMillis() + maxOf(triggerInSeconds, minTriggerSeconds) * 1000
    AlarmManagerCompat.setAlarmClock(alarmManager, targetMS, getOpenAlarmTabIntent(alarm), getAlarmIntent(alarm))
}

/**
 * Tells how long is left until the next run of a schedule that was just turned on or edited. The message comes from
 * the 13 locale string [R.string.schedule_remaining_time] with the formatted time filled into its `%s` argument, and
 * stays up longer than a completion toast because it carries a time the user reads. [makeToast] already posts to the
 * main looper from a background thread.
 */
fun Context.showRemainingTimeMessage(totalMinutes: Int) {
    makeToast(
        getString(R.string.schedule_remaining_time, formatMinutesToTimeString(totalMinutes)),
        Toast.LENGTH_LONG,
    )
}

fun Context.executeScheduledTask(alarm: AlarmDomain) {
    AlarmWorkExecutor(this).run { executeWork(alarm) }
}

fun Context.rescheduleEnabledAlarms(reportWhenBlocked: Boolean = false) {
    applicationScope.launch {
        rescheduleEnabledAlarmsNow(reportWhenBlocked)
    }
}

/**
 * [rescheduleEnabledAlarms] itself, for a caller that has to stay alive until the schedules are registered - a broadcast
 * receiver, which the platform may kill as soon as `onReceive` returns.
 *
 * [minTriggerSeconds] is passed on to [scheduleNextAlarm] for every schedule; the boot receiver uses it to keep the
 * first run out of the boot broadcast's allowlist window.
 */
suspend fun Context.rescheduleEnabledAlarmsNow(
    reportWhenBlocked: Boolean = false,
    minTriggerSeconds: Int = 0,
) {
    val enabledAlarms = alarmRepository.getAllAlarms().filter { it.isEnabled }
    if (enabledAlarms.isEmpty()) return
    if (!canScheduleExactAlarms()) {
        // Android deleted every exact alarm when the permission went away, so these schedules have nothing waiting
        // behind them. They stay on the rows - the user turned them on, and the next run is only one permission
        // away - and the caller decides whether this is said out loud: a reboot and the permission broadcast have
        // no screen to show it on, while the schedule page shows the state beside the schedules themselves.
        if (reportWhenBlocked) {
            openExactAlarmPermissionRequiredNotification(
                notificationId = NOTIFICATION_EXACT_ALARM_PERMISSION_ID_BASE,
                message = getString(R.string.schedule_exact_alarm_permission_required_message),
            )
        }
        return
    }
    // The permission is back, or never left: whatever an earlier revocation said is no longer true.
    (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTIFICATION_EXACT_ALARM_PERMISSION_ID_BASE)
    enabledAlarms.forEach { scheduleNextAlarm(it, false, minTriggerSeconds) }
}

@SuppressLint("NewApi")
fun Context.getAlarmNotification(
    pendingIntent: PendingIntent,
    alarm: AlarmDomain,
    message: String? = null,
): Notification {
    // Create the NotificationChannel
    val importance = NotificationManager.IMPORTANCE_HIGH
    val channel =
        NotificationChannel("${NOTIFICATION_CHANNEL_ID}_alarm", getString(R.string.notification_channel_name_alarm), importance)
    channel.description = NOTIFICATION_CHANNEL_DESCRIPTION
    // Register the channel with the system; you can't change the importance
    // or other notification behaviors after this
    val notificationManager = getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
    notificationManager.createNotificationChannel(channel)

    var largeIcon: Bitmap? = null
    var description: String? = null
    when (alarm.workMode) {
        AlarmConstants.WORK_MODE_DIARY_WRITING -> {
            largeIcon = BitmapFactory.decodeResource(resources, R.drawable.ic_diary_writing)
            description = getString(R.string.schedule_diary_writing_complete)
        }

        AlarmConstants.WORK_MODE_DIARY_BACKUP_LOCAL -> {
            largeIcon = BitmapFactory.decodeResource(resources, R.drawable.ic_diary_backup_local)
            description = getString(R.string.schedule_backup_local_complete)
        }

        AlarmConstants.WORK_MODE_DIARY_BACKUP_GMS -> {
            largeIcon = BitmapFactory.decodeResource(resources, R.drawable.ic_googledrive_upload)
            description = getString(R.string.schedule_backup_gms_complete)
        }

        AlarmConstants.WORK_MODE_DIARY_FULL_BACKUP_EXTERNAL -> {
            largeIcon = BitmapFactory.decodeResource(resources, R.drawable.ic_diary_backup_local)
            description = getString(R.string.schedule_backup_external_complete)
        }

        AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC -> {
            largeIcon = BitmapFactory.decodeResource(resources, R.drawable.logo_google_calendar)
            // The run passes the result it counted - how many diaries the sync added, none, or why it failed.
            // Without one the sync finished with nothing new to add.
            description = message ?: getString(R.string.schedule_calendar_sync_complete_none)
        }
    }
    val builder =
        NotificationCompat
            .Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_alarm")
            .setDefaults(Notification.DEFAULT_ALL)
            .setWhen(System.currentTimeMillis())
            .setSmallIcon(R.drawable.ic_easydiary)
            .setLargeIcon(largeIcon)
            .setOngoing(false)
            .setAutoCancel(true)
            // The calendar sync shows an ongoing progress notification under the same id first; saying explicitly that
            // this result is not in progress clears the progress bar the replacement would otherwise keep.
            .setProgress(0, 0, false)
            .setContentTitle(if (config.enableDebugOptionVisibleAlarmSequence) "[${alarm.alarmId}] ${alarm.label}" else alarm.label)
            .setContentText(description)
            .setStyle(NotificationCompat.BigTextStyle().bigText(description))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

    val notification = builder.build()
//    notification.flags = notification.flags or Notification.FLAG_INSISTENT
    return notification
}

fun Context.getSelectedDaysString(bitMask: Int): String {
    val dayBits = arrayListOf(MONDAY_BIT, TUESDAY_BIT, WEDNESDAY_BIT, THURSDAY_BIT, FRIDAY_BIT, SATURDAY_BIT, SUNDAY_BIT)
    val weekDays = resources.getStringArray(R.array.week_days).toMutableList()

    // 일요일 시작 설정에 따른 데이터 재배치
    if (config.isSundayFirst) {
        val lastBit = dayBits.removeAt(dayBits.size - 1)
        dayBits.add(0, lastBit)

        val lastDay = weekDays.removeAt(weekDays.size - 1)
        weekDays.add(0, lastDay)
    }

    // 필터링 및 문자열 결합 (Sequence와 joinToString 활용)
    return dayBits.indices
        .filter { index -> (bitMask and dayBits[index]) != 0 }
        .joinToString(", ") { index ->
            weekDays[index].take(3) // substringTo 대신 take(3) 사용
        }
}

/***************************************************************************************************
 *   Task Notification
 *
 ***************************************************************************************************/

/**
 * Announces the unfinished tasks of [diaryList], one notification per task, each opening that task's diary.
 *
 * The notices go to the channel of the overdue tasks rather than to the developer channel they were first tried on, so
 * a user who turned the setting on sees them among the app's own notifications and can silence them on their own. The
 * dismiss action is [NotificationConstants.ACTION_DEV_DISMISS], which only cancels the notification it names and so is
 * independent of the channel. A task is announced only while the device lets the app post a notification; the system
 * drops one posted without the permission without a word.
 */
fun Context.openOverDueNotification(diaryList: List<DiaryDomain>) {
    // Nothing to announce is the ordinary case - a launch with every task still on time - so the empty list leaves
    // before any channel is registered or any loop is entered.
    if (diaryList.isEmpty()) return

    val notificationStartId = 9000

    fun createNotification(
        notificationInfo: NotificationInfo,
        bitmap: Bitmap? = null,
    ): NotificationCompat.Builder {
        // Create the NotificationChannel. The overdue tasks have a channel of their own, so a user can silence them
        // without silencing the schedules that share the app, and a notification from one is never read as the other.
        val importance = NotificationManager.IMPORTANCE_HIGH
        val channel =
            NotificationChannel("${NOTIFICATION_CHANNEL_ID}_task", getString(R.string.notification_channel_name_task), importance)
        channel.description = NOTIFICATION_CHANNEL_DESCRIPTION

        // Register the channel with the system; you can't change the importance
        // or other notification behaviors after this
        val notificationManager = getSystemService(AppCompatActivity.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)

        val notificationBuilder =
            NotificationCompat.Builder(applicationContext, "${NOTIFICATION_CHANNEL_ID}_task").apply {
                setDefaults(Notification.DEFAULT_ALL)
                setWhen(System.currentTimeMillis())
                setSmallIcon(R.drawable.ic_easydiary)
                setOnlyAlertOnce(true)
                setOngoing(false)
                setAutoCancel(true)
            }

        if (notificationInfo.useActionButton) {
            notificationBuilder.addAction(
                R.drawable.ic_easydiary,
                getString(R.string.dismiss),
                PendingIntent.getService(
                    this,
                    notificationInfo.id,
                    Intent(this, NotificationService::class.java).apply {
                        action = NotificationConstants.ACTION_DEV_DISMISS
                        putExtra(
                            NOTIFICATION_ID,
                            notificationInfo.id, // An identifier for this notification unique within your application.
                        )
                    },
                    pendingIntentFlag(),
                ),
            )
        }

        return notificationBuilder
    }

    fun sendNotification(diary: DiaryDomain) {
        val notification =
            NotificationInfo(
                if (diary.symbolSequence == DAILY_TODO) R.drawable.ic_todo else R.drawable.ic_doing,
                useActionButton = true,
                (notificationStartId + diary.diaryId).toInt(),
            )
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat
                .from(this)
                .notify(
                    notification.id,
                    createNotification(notification)
                        .also {
                            val dday = DateUtils.getOnlyDayRemaining(diary.dateAnchorTimeMillis())
                            val contentTitle = "${if (dday.contains(
                                    "＋",
                                )
                            ) {
                                "\uD83D\uDD34"
                            } else {
                                "\uD83D\uDFE2"
                            }} 《$dday》 ${DateUtils.getDateStringFromTimeMillis(diary.dateAnchorTimeMillis())}"
                            // An encrypted entry is announced with the notice instead of its ciphertext (issue #430).
                            val contentText =
                                when {
                                    diary.previewIsEncrypted -> diary.previewContents(this@openOverDueNotification)
                                    diary.title.isNullOrEmpty() -> diary.contents!!.split("\n")[0]
                                    else -> diary.title
                                }
//                    contentText += diary.contents
                            it.setContentTitle(contentTitle)
                            it.setContentText(contentText)
//                    it.setLargeIcon(
//                        BitmapFactory.decodeResource(
//                            resources,
//                            notification.largeIconResourceId
//                        )
//                    )
                            it.setContentIntent(
                                PendingIntent.getActivity(
                                    this,
                                    notification.id,
                                    Intent(this, DiaryReadingActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                        putExtra(DIARY_SEQUENCE, diary.diaryId)
                                    },
                                    pendingIntentFlag(),
                                ),
                            )
                        }.build(),
                )
        }
    }

    diaryList.forEach { diary ->
        sendNotification(diary)
    }
}

/***************************************************************************************************
 *   Messages
 *
 ***************************************************************************************************/
fun Context.makeToast(
    message: String,
    duration: Int = Toast.LENGTH_SHORT,
) {
    val appContext = applicationContext ?: this
    if (Looper.myLooper() == Looper.getMainLooper()) {
        Toast.makeText(appContext, message, duration).show()
    } else {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(appContext, message, duration).show()
        }
    }
}

fun Context.makeSnackBar(
    view: View,
    message: String,
) {
    Snackbar.make(view, message, Snackbar.LENGTH_SHORT).setAction("Action", null).show()
}

/**
 * TODO
 *
 * @param message
 * @param positiveListener
 * @param negativeListener
 * @param dialogMode
 * @param cancelable
 * @param paramTitle
 * @param positiveButtonLabel
 * @param negativeButtonLabel
 * @param onCancelListener Invoked when the dialog is dismissed without a button, such as a tap outside it or the back key.
 */
fun Context.showAlertDialog(
    message: String,
    positiveListener: DialogInterface.OnClickListener?,
    negativeListener: DialogInterface.OnClickListener?,
    dialogMode: DialogMode = DialogMode.DEFAULT,
    cancelable: Boolean = true,
    paramTitle: String? = null,
    positiveButtonLabel: String = getString(R.string.ok),
    negativeButtonLabel: String = getString(R.string.cancel),
    onCancelListener: DialogInterface.OnCancelListener? = null,
) {
    showAlertDialog(
        message,
        positiveListener,
        negativeListener,
        null,
        dialogMode,
        cancelable,
        paramTitle,
        positiveButtonLabel,
        negativeButtonLabel,
        onCancelListener = onCancelListener,
    )
}

/**
 * TODO
 *
 * @param message
 * @param positiveListener
 * @param negativeListener
 * @param neutralListener
 * @param dialogMode
 * @param cancelable
 * @param paramTitle
 * @param positiveButtonLabel
 * @param negativeButtonLabel
 * @param neutralButtonLabel
 * @param onCancelListener Invoked when the dialog is dismissed without a button, such as a tap outside it or the back key.
 */
fun Context.showAlertDialog(
    message: String,
    positiveListener: DialogInterface.OnClickListener?,
    negativeListener: DialogInterface.OnClickListener?,
    neutralListener: DialogInterface.OnClickListener?,
    dialogMode: DialogMode = DialogMode.DEFAULT,
    cancelable: Boolean = true,
    paramTitle: String? = null,
    positiveButtonLabel: String = getString(R.string.ok),
    negativeButtonLabel: String = getString(R.string.cancel),
    neutralButtonLabel: String = "-",
    onCancelListener: DialogInterface.OnCancelListener? = null,
) {
    var iconResourceId: Int? = null
    var title: String? = null
    when (dialogMode) {
        DialogMode.INFO -> {
            title = getString(R.string.ok)
            iconResourceId = R.drawable.ic_info
        }

        DialogMode.WARNING -> {
            title = "WARNING"
            iconResourceId = R.drawable.ic_warning
        }

        DialogMode.ERROR -> {
            title = "ERROR"
            iconResourceId = R.drawable.ic_error
        }

        DialogMode.SETTING -> {
            title = getString(R.string.ok)
            iconResourceId = R.drawable.ic_settings_7
        }

        DialogMode.DEFAULT -> {
            title = getString(R.string.app_name)
            iconResourceId = R.drawable.ic_easydiary
        }
    }

    val builder = AlertDialog.Builder(this)
    builder.setCancelable(cancelable)
    builder.setPositiveButton(positiveButtonLabel, positiveListener)
    negativeListener?.let { builder.setNegativeButton(negativeButtonLabel, it) }
    neutralListener?.let { builder.setNeutralButton(neutralButtonLabel, it) }
    onCancelListener?.let { builder.setOnCancelListener(it) }
    builder.create().apply {
        updateAlertDialog(this, message, null, paramTitle ?: title, 255, iconResourceId)
    }
}

@Deprecated(
    message = "Legacy function",
    replaceWith =
        ReplaceWith(
            "showAlertDialogWithIcon()",
            "me.blog.korn123.easydiary.extensions.Context",
        ),
)
fun Context.showAlertDialog(
    message: String,
    positiveListener: DialogInterface.OnClickListener?,
    cancelable: Boolean = true,
) {
    showAlertDialog(message, positiveListener, null, DialogMode.INFO, cancelable)
}

fun Context.showAlertDialog(message: String) {
    showAlertDialog(message, null, null, DialogMode.INFO, true)
}

fun Context.updateAlertDialogWithIcon(
    dialogMode: DialogMode,
    alertDialog: AlertDialog,
    message: String? = null,
    customView: View? = null,
    customTitle: String? = null,
    backgroundAlpha: Int = 255,
) {
    var title: String? = null
    var iconResourceId: Int? = null
    when (dialogMode) {
        DialogMode.INFO -> {
            title = getString(R.string.ok)
            iconResourceId = R.drawable.ic_info
        }

        DialogMode.SETTING -> {
            title = getString(R.string.settings)
            iconResourceId = R.drawable.ic_settings_7
        }

        else -> {}
    }

    updateAlertDialog(
        alertDialog,
        message,
        customView,
        customTitle ?: title,
        backgroundAlpha,
        iconResourceId,
    )
}

fun Context.updateAlertDialog(
    alertDialog: AlertDialog,
    message: String? = null,
    customView: View? = null,
    customTitle: String? = null,
    backgroundAlpha: Int = 255,
    customTitleIcon: Int? = null,
) {
    alertDialog.run {
        when (customView == null) {
            true -> {
                DialogMessageBinding.inflate(layoutInflater).apply {
                    root.apply {
                        simpleMessage.text = message
                        if (this is ViewGroup) {
                            this.setBackgroundColor(config.backgroundColor)
                            initTextSize(this)
                            updateTextColors(this)
                            updateAppViews(this)
                            FontUtils.setFontsTypeface(this@updateAlertDialog, null, this)
                        }
                    }
                    setView(root)
                }
            }

            false -> {
                setView(customView)
            }
        }
//        if (!isNightMode()) window?.setBackgroundDrawable(ColorDrawable(config.backgroundColor))
        if (!isNightMode()) {
            window?.setBackgroundDrawable(
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(config.backgroundColor)
                    cornerRadius = dpToPixelFloatValue(3F)
                    alpha = backgroundAlpha
                },
            )
        }

        val globalTypeface = FontUtils.getCommonTypeface(this@updateAlertDialog)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        PartialDialogTitleBinding.inflate(layoutInflater).apply {
            textDialogTitle.run {
                text = customTitle ?: getString(R.string.app_name)
//                    if (!isNightMode()) setTextColor(config.textColor)
                if (!isNightMode()) setTextColor(Color.WHITE)
                typeface = globalTypeface
//                    val padding = dpToPixel(15F)
//                    setPadding(padding * 2, padding, padding * 2, padding)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, config.settingFontSizeSp)
            }
            customTitleIcon?.let {
                imgDialogTitle.run {
                    visibility = View.VISIBLE
                    setImageDrawable(ContextCompat.getDrawable(this@updateAlertDialog, it))
//                        changeDrawableIconColor(config.textColor, this)
                    changeDrawableIconColor(Color.WHITE, this)
                }
            }
            setCustomTitle(this.root)
        }
        show()
        getButton(AlertDialog.BUTTON_POSITIVE).run {
            if (!isNightMode()) setTextColor(config.textColor)
            typeface = globalTypeface
        }
        getButton(AlertDialog.BUTTON_NEGATIVE).run {
            if (!isNightMode()) setTextColor(config.textColor)
            typeface = globalTypeface
        }
        if (!isNightMode()) getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(config.textColor)
    }
}

/***************************************************************************************************
 *   ETC Extension
 *
 ***************************************************************************************************/
val Context.config: Config get() = Config.newInstance(this)

fun Context.getSharedPrefs() = getSharedPreferences(PREFS_KEY, Context.MODE_PRIVATE)

fun Context.toast(
    id: Int,
    length: Int = Toast.LENGTH_SHORT,
) = makeToast(getString(id), length)

fun Context.toast(
    msg: String,
    length: Int = Toast.LENGTH_SHORT,
) = makeToast(msg, length)

val Context.isRTLLayout: Boolean get() = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL

fun Context.isBlackAndWhiteTheme() = config.textColor == Color.WHITE && config.primaryColor == Color.BLACK && config.backgroundColor == Color.BLACK

fun Context.getAdjustedPrimaryColor() = if (isBlackAndWhiteTheme()) Color.WHITE else config.primaryColor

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

fun isBelowVanillaIceCream() = Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM

fun isVanillaIceCreamPlus() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

fun isQPlus() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

fun isRedVelvetCakePlus() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

fun Context.pendingIntentFlag() = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

fun Context.pendingIntentFlagMutable() = PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

fun Context.isNightMode() =
    when (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) {
        Configuration.UI_MODE_NIGHT_YES -> false
        Configuration.UI_MODE_NIGHT_NO -> false
        else -> false
    }

fun Context.pauseLock() {
    if (config.aafPinLockEnable || config.fingerprintLockEnable) {
        // FIXME remove test code
//        Toast.makeText(this, "${this::class.java.simpleName}", Toast.LENGTH_LONG).show()
        config.aafPinLockPauseMillis = System.currentTimeMillis()
    }
}

fun Context.startDiaryReadingActivity(sequence: Long) {
    val diaryReadingIntent =
        Intent(this, DiaryReadingActivity::class.java).apply {
            putExtra(DIARY_SEQUENCE, sequence)
            if (this@startDiaryReadingActivity !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    startActivity(diaryReadingIntent)
}

/**
 * Opens the dialer with the number already filled in. ACTION_DIAL only prepares the call so
 * that the user still decides to place it, and the app needs no CALL_PHONE permission.
 */
fun Context.dialPhoneNumber(number: String) {
    val dialIntent =
        Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
            if (this@dialPhoneNumber !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    startActivityOrNotify(dialIntent)
}

/** Opens a web page in a custom tab, the way the app opens its other external links. */
fun Context.openWebPage(url: String) {
    val customTabsIntent =
        CustomTabsIntent
            .Builder()
            .setToolbarColor(config.primaryColor)
            .setUrlBarHidingEnabled(true)
            .setShowTitle(false)
            .build()
    if (runCatching { customTabsIntent.launchUrl(this, Uri.parse(url)) }.isFailure) {
        makeToast(getString(R.string.no_app_found))
    }
}

private fun Context.startActivityOrNotify(intent: Intent) {
    if (runCatching { startActivity(intent) }.isFailure) {
        makeToast(getString(R.string.no_app_found))
    }
}

fun Context.updateTextColors(
    viewGroup: ViewGroup,
    tmpTextColor: Int = 0,
    tmpAccentColor: Int = 0,
) {
    if (isNightMode()) return

    val textColor = if (tmpTextColor == 0) config.textColor else tmpTextColor
    val backgroundColor = config.backgroundColor
    val accentColor =
        if (tmpAccentColor == 0) {
            if (isBlackAndWhiteTheme()) {
                Color.WHITE
            } else {
                config.primaryColor
            }
        } else {
            tmpAccentColor
        }

    val cnt = viewGroup.childCount
    (0 until cnt)
        .map { viewGroup.getChildAt(it) }
        .forEach {
            when (it) {
                is MyTextView -> {
                    it.setColors(textColor, accentColor, backgroundColor)
                }

                is FixedTextView -> {
                    if (it.applyGlobalColor) it.setColors(textColor, accentColor, backgroundColor)
                }

                is MySwitchCompat -> {
                    it.setColors(textColor, accentColor, backgroundColor)
                }

                //                    is MyCompatRadioButton -> it.setColors(textColor, accentColor, backgroundColor)
//                    is MyAppCompatCheckbox -> it.setColors(textColor, accentColor, backgroundColor)
                is MyEditText -> {
                    it.setTextColor(textColor)
                    it.setHintTextColor(textColor.adjustAlpha(0.5f))
                    it.setLinkTextColor(accentColor)
                }

                is MyFloatingActionButton -> {
                    it.backgroundTintList = ColorStateList.valueOf(accentColor)
                }

                // The location and character-count chips are plain TextViews, so this walk used to skip them and
                // they kept the `?attr/colorPrimary` of the layout. They now follow the configured text color like
                // every other label (PR #575), and so does the pin icon of the location chip.
                is TextView -> {
                    if (it.id == R.id.locationLabel || it.id == R.id.contentsLength) {
                        it.setTextColor(textColor)
                    }
                }

                is ImageView -> {
                    if (it.id == R.id.locationSymbol) {
                        it.setColorFilter(textColor, PorterDuff.Mode.SRC_IN)
                    }
                }

                is ViewGroup -> {
                    updateTextColors(it, textColor, accentColor)
                }
            }
        }
}

fun Context.innerCardDarkenFactor(): Int = if (isColorLight(config.backgroundColor)) 2 else 2.unaryMinus()

fun Context.updateDashboardInnerCard(cardView: CardView) {
    // Only the dashboard inner cards (the `card_dashboard_inner` style and `card_dashboard_inner_tint`) take the flat
    // primary tint of the dashboard (issue #454). The photo thumbnail cards of the main diary screen call this too
    // and keep the inner card tone they have always had.
    if (cardView is FixedCardView && cardView.dashboardInnerCard) {
        cardView.setCardBackgroundColor(
            DashboardInnerCardStyle.tintColor(config.backgroundColor, config.primaryColor, config.textColor),
        )
    } else {
        cardView.setCardBackgroundColor(config.backgroundColor.darkenColor(innerCardDarkenFactor()))
    }
}

fun Context.updateAppViews(
    viewGroup: ViewGroup,
    tmpBackgroundColor: Int = 0,
) {
    if (isNightMode()) return

    val backgroundColor = if (tmpBackgroundColor == 0) config.backgroundColor else tmpBackgroundColor
    val cnt = viewGroup.childCount
    (0 until cnt)
        .map { viewGroup.getChildAt(it) }
        .forEach {
            when (it) {
                is CardView -> {
                    when (it is FixedCardView) {
                        true -> {
                            if (it.applyCardBackgroundColor) it.setCardBackgroundColor(backgroundColor)
                            if (it.dashboardInnerCard) {
                                updateDashboardInnerCard(it)
                            }
                        }

                        false -> {
                            it.setCardBackgroundColor(backgroundColor)
                        }
                    }
                    updateAppViews(it)
                }

                is ViewGroup -> {
                    updateAppViews(it)
                }

                is RadioButton -> {
                    it.run {
                        setTextColor(config.textColor)
                        buttonTintList =
                            ColorStateList(
                                arrayOf(intArrayOf(-android.R.attr.state_checked), intArrayOf(android.R.attr.state_checked)),
                                intArrayOf(
                                    config.textColor,
                                    config.textColor,
                                ),
                            )
                    }
                }

                is CheckBox -> {
                    it.run {
                        setTextColor(config.textColor)
                        buttonTintList =
                            ColorStateList(
                                arrayOf(intArrayOf(-android.R.attr.state_checked), intArrayOf(android.R.attr.state_checked)),
                                intArrayOf(
                                    config.textColor,
                                    config.textColor,
                                ),
                            )
                    }
                }

                is SwitchCompat -> {
                    it.run {
                        if (config.primaryColor == config.backgroundColor) {
                            trackTintList =
                                ColorStateList(
                                    arrayOf(intArrayOf(-android.R.attr.state_checked), intArrayOf(android.R.attr.state_checked)),
                                    intArrayOf(
                                        ColorUtils.setAlphaComponent(config.textColor, 190),
                                        config.textColor,
                                    ),
                                )
                            thumbTintList =
                                ColorStateList(
                                    arrayOf(intArrayOf(-android.R.attr.state_checked), intArrayOf(android.R.attr.state_checked)),
                                    intArrayOf(
                                        ColorUtils.setAlphaComponent(config.textColor, 255),
                                        config.textColor,
                                    ),
                                )
                        }
                    }
                }

                is ProgressBar -> {
                    it.indeterminateTintList = ColorStateList.valueOf(config.primaryColor)
                }
            }
        }
}

fun Context.updateCardViewPolicy(viewGroup: ViewGroup) {
    if (isNightMode()) return

    val cnt = viewGroup.childCount
    (0 until cnt)
        .map { viewGroup.getChildAt(it) }
        .forEach {
            when (it) {
                is FixedCardView -> {
                    if (it.fixedAppcompatPadding) {
                        it.useCompatPadding = true
                        it.cardElevation = dpToPixelFloatValue(3F)
                        it.updateLayoutParams<MarginLayoutParams> {
                            val margin = dpToPixel(3F)
                            setMargins(margin, margin, margin, margin)
                        }
                    } else {
                        it.useCompatPadding = false
                        it.cardElevation = 0F
                    }

                    // A clickable dashboard inner card carries a faint 1dp border so it is told apart from an
                    // information card (issue #488). The cards that cannot be tapped do not set the attribute.
                    if (it.dashboardInnerCardBorder) {
                        it.setDashboardInnerCardBorderColor(
                            DashboardInnerCardStyle.borderColor(config.backgroundColor, config.primaryColor, config.textColor),
                        )
                    }

                    updateCardViewPolicy(it)
                }

                is CardView -> {
                    // Temporary code for Compose CardView UI/UX compatibility
                    var additionalMargin = 0

                    if (config.enableCardViewPolicy) {
                        if (it is ItemCardView && it.applyAdditionHorizontalMargin) {
                            additionalMargin = dpToPixel(3f)
                        }

                        it.useCompatPadding = true
                        it.cardElevation = dpToPixelFloatValue(2F)
                    } else {
                        it.useCompatPadding = false
                        it.cardElevation = 0F
                    }

                    val params = it.layoutParams as MarginLayoutParams
                    params.marginStart = additionalMargin
                    params.marginEnd = additionalMargin
                    it.layoutParams = params

                    updateCardViewPolicy(it)
                }

                is ViewGroup -> {
                    updateCardViewPolicy(it)
                }
            }
        }
}

fun Context.updateTextSize(
    viewGroup: ViewGroup,
    context: Context,
    addSizeSp: Float,
) {
    if (isNightMode()) return

    val cnt = viewGroup.childCount
    val settingFontSizeSp: Float = config.settingFontSizeSp + addSizeSp
    (0 until cnt)
        .map { index -> viewGroup.getChildAt(index) }
        .forEach {
            when (it) {
                is TextView -> {
                    it.setTextSize(TypedValue.COMPLEX_UNIT_SP, settingFontSizeSp)
                }

                is ViewGroup -> {
                    updateTextSize(it, context, addSizeSp)
                }
            }
        }
}

fun Context.initTextSize(
    viewGroup: ViewGroup,
    // A caller that holds the font size as state passes it so the views follow that state (issue #480).
    fontSizeSp: Float = config.settingFontSizeSp,
) {
    val cnt = viewGroup.childCount
    (0 until cnt)
        .map { index -> viewGroup.getChildAt(index) }
        .forEach {
            when (it) {
                is FixedTextView -> {
                    when {
                        // A view with `app:fontSizeRatio` draws at that step of the setting instead of its fixed
                        // layout size (issue #615). A view with only `applyGlobalSize = false` keeps its fixed size.
                        it.fontSizeRatio > 0F -> {
                            it.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp * it.fontSizeRatio)
                        }

                        it.applyGlobalSize -> it.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
                    }
                }

                is Button -> {}

                is TextView -> {
                    if (it.tag == "tabTitle") return
                    if (it.text == getString(R.string.dashboard_title)) return
                    when (it.id) {
                        R.id.contentsLength, R.id.locationLabel -> {
                            // The same 85% ratio Compose `TagChip` applies, so every chip label matches.
                            it.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp * FONT_SIZE_RATIO_S)
                        }

                        R.id.symbolTextArrow -> {
                            // The small "▼" beside the symbol label of the editor follows the XS step.
                            it.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp * FONT_SIZE_RATIO_XS)
                        }

                        R.id.createdDate -> {}

                        else -> {
                            it.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
                        }
                    }
                }

                is ViewGroup -> {
                    initTextSize(it, fontSizeSp)
                }
            }
        }
}

fun Context.updateDrawableColorInnerCardView(
    resourceId: Int,
    color: Int = config.textColor,
) {
    if (isNightMode()) return
    changeDrawableIconColor(color, resourceId)
}

fun Context.updateDrawableColorInnerCardView(
    imageView: ImageView,
    color: Int = config.textColor,
) {
    if (isNightMode()) return
    changeDrawableIconColor(color, imageView)
}

fun Context.changeDrawableIconColor(
    color: Int,
    imageView: ImageView,
) {
    imageView.setColorFilter(color, PorterDuff.Mode.SRC_IN)
}

fun Context.changeDrawableIconColor(
    color: Int,
    resourceId: Int,
) {
    AppCompatResources.getDrawable(this, resourceId)?.apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            colorFilter = BlendModeColorFilter(color, BlendMode.SRC_IN)
        } else {
            setColorFilter(color, PorterDuff.Mode.SRC_IN)
        }
    }
}

fun Context.checkPermission(permissions: Array<String>): Boolean {
    val listDeniedPermissions: List<String> =
        permissions.filter { permission ->
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_DENIED
        }
    return listDeniedPermissions.isEmpty()
}

fun Context.preferencesContains(key: String): Boolean {
    val preferences = PreferenceManager.getDefaultSharedPreferences(this)
    return preferences.contains(key)
}

fun Context.applyFontToMenuItem(mi: MenuItem) {
    val mNewTitle = SpannableString(mi.title)
    mNewTitle.setSpan(CustomTypefaceSpan("", FontUtils.getCommonTypeface(this)!!), 0, mNewTitle.length, Spannable.SPAN_INCLUSIVE_INCLUSIVE)
    mi.title = mNewTitle
}

fun Context.getUriForFile(targetFile: File): Uri {
    val authority = "${this.packageName}.provider"
    return FileProvider.getUriForFile(this, authority, targetFile)
}

fun Context.createTemporaryPhotoFile(
    uri: Uri? = null,
    fromUri: Boolean = false,
): File {
    val temporaryFile = File(EasyDiaryUtils.getApplicationDataDirectory(this) + DIARY_PHOTO_DIRECTORY, CAPTURE_CAMERA_FILE_NAME)
    if (temporaryFile.exists()) temporaryFile.delete()

    when (fromUri) {
        true -> {
            contentResolver.openInputStream(uri!!)?.use { inputStream ->
                FileOutputStream(temporaryFile.absoluteFile).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
        }

        false -> {
            temporaryFile.createNewFile()
        }
    }

    return temporaryFile
}

fun Context.preferenceToJsonString(): HashMap<String, Any> {
    val preferenceMap: HashMap<String, Any> = hashMapOf()

    config.run {
        // Simple Mobile Tools properties
        preferenceMap[PRIMARY_COLOR] = primaryColor
        preferenceMap[BACKGROUND_COLOR] = backgroundColor
        preferenceMap[SETTING_CARD_VIEW_BACKGROUND_COLOR] = screenBackgroundColor
        preferenceMap[TEXT_COLOR] = textColor
        preferenceMap[USE_24_HOUR_FORMAT] = use24HourFormat
        preferenceMap[SUNDAY_FIRST] = isSundayFirst

        // Awesome Application Factory legacy properties
//        preferenceMap[AAF_PIN_LOCK_PAUSE_MILLIS] = aafPinLockPauseMillis
//        preferenceMap[AAF_THEME_CHANGE] = isThemeChanged

        // Easy Diary properties
        preferenceMap[SETTING_FONT_NAME] = settingFontName
//        preferenceMap[APP_LOCK_SAVED_PASSWORD] = aafPinLockSavedPassword
        preferenceMap[PREVIOUS_ACTIVITY] = previousActivity
        // Global text size in sp (issue #587). The legacy px key stays beside it so an older build restoring the
        // backup still reads a valid px value.
        preferenceMap[SETTING_FONT_SIZE_SP] = settingFontSizeSp
        preferenceMap[SETTING_FONT_SIZE] = settingFontSize
        preferenceMap[DIARY_SEARCH_QUERY_CASE_SENSITIVE] = diarySearchQueryCaseSensitive
//        preferenceMap[APP_LOCK_ENABLE] = aafPinLockEnable
        preferenceMap[LINE_SPACING_SCALE_FACTOR] = lineSpacingScaleFactor
        preferenceMap[SETTING_THUMBNAIL_SIZE] = settingThumbnailSize
        preferenceMap[SETTING_BOLD_STYLE] = boldStyleEnable
//        preferenceMap[SETTING_FINGERPRINT_LOCK] = fingerprintLockEnable
//        preferenceMap[FINGERPRINT_ENCRYPT_DATA] = fingerprintEncryptData
//        preferenceMap[FINGERPRINT_ENCRYPT_DATA_IV] = fingerprintEncryptDataIV
//        preferenceMap[FINGERPRINT_AUTHENTICATION_FAIL_COUNT] = fingerprintAuthenticationFailCount
        preferenceMap[ENABLE_CARD_VIEW_POLICY] = enableCardViewPolicy
        preferenceMap[SETTING_CONTENTS_SUMMARY] = enableContentsSummary
        preferenceMap[SETTING_CALENDAR_START_DAY] = calendarStartDay
        preferenceMap[SETTING_COUNT_CHARACTERS] = enableCountCharacters
        preferenceMap[SETTING_ENABLE_ELAPSED_DAYS] = enableElapsedDays
        preferenceMap[DIARY_LAST_BACKUP_TIMESTAMP_GOOGLE_DRIVE] = diaryBackupGoogle
        preferenceMap[PHOTO_LAST_BACKUP_TIMESTAMP_GOOGLE_DRIVE] = photoBackupGoogle
        preferenceMap[DIARY_LAST_BACKUP_TIMESTAMP_LOCAL] = diaryBackupLocal
        preferenceMap[DIARY_LAST_FULL_BACKUP_TIMESTAMP_LOCAL] = fullBackupLocal
        preferenceMap[SETTING_CALENDAR_SORTING] = calendarSorting
        preferenceMap[UPDATE_SHARED_PREFERENCE] = updatePreference
        preferenceMap[HOLD_POSITION_ENTER_EDIT_SCREEN] = holdPositionEnterEditScreen
        preferenceMap[SETTING_SUMMARY_MAX_LINES] = summaryMaxLines
        preferenceMap[SETTING_ENABLE_DEBUG_CONSOLE] = enableDebugMode
        preferenceMap[SETTING_LOCATION_INFO] = enableLocationInfo
        preferenceMap[SETTING_TASK_SYMBOL_TOP_ORDER] = enableTaskSymbolTopOrder
        preferenceMap[SETTING_TASK_OVERDUE_NOTIFICATION] = enableTaskOverdueNotification
        preferenceMap[SETTING_SELECTED_SYMBOLS] = selectedSymbols
        preferenceMap[APP_EXECUTION_COUNT] = appExecutionCount
        preferenceMap[SETTING_ENABLE_REVIEW_FLOW] = enableReviewFlow
        preferenceMap[SETTING_POSTCARD_SPAN_COUNT_LANDSCAPE] = postcardSpanCountLandscape
        preferenceMap[SETTING_POSTCARD_SPAN_COUNT_PORTRAIT] = postcardSpanCountPortrait
        preferenceMap[SETTING_DIARY_MAIN_SPAN_COUNT_LANDSCAPE] = diaryMainSpanCountLandscape
        preferenceMap[SETTING_DIARY_MAIN_SPAN_COUNT_PORTRAIT] = diaryMainSpanCountPortrait
        preferenceMap[SETTING_ENABLE_PHOTO_HIGHLIGHT] = enablePhotoHighlight
        preferenceMap[SETTING_ENABLE_PHOTO_HIGHLIGHT_DIARY_MAIN] = enablePhotoHighlightInDiaryMain
        preferenceMap[SETTING_ENABLE_PHOTO_HIGHLIGHT_DASHBOARD] = enablePhotoHighlightInDashboard
        preferenceMap[SETTING_ENABLE_STATUSBAR_DARKEN_COLOR] = enableStatusBarDarkenColor
        preferenceMap[SETTING_ENABLE_WELCOME_DASHBOARD_POPUP] = enableWelcomeDashboardPopup
        preferenceMap[SETTING_ENABLE_DDAY_FLEXBOX_LAYOUT] = enableDDayFlexboxLayout
        preferenceMap[SETTING_ENABLE_DASHBOARD_CALENDAR] = enableDashboardCalendar
        preferenceMap[SETTING_ENABLE_STREAK_TWO_DAY_RULE] = enableStreakTwoDayRule
        preferenceMap[SETTING_DATETIME_FORMAT] = settingDatetimeFormat
        preferenceMap[SETTING_ENABLE_ALL_DAY_DEFAULT] = enableAllDayDefault
        preferenceMap[SETTING_TIME_FORMAT] = settingTimeFormat
        preferenceMap[SETTING_ENABLE_MARKDOWN] = enableMarkdown
        preferenceMap[SETTING_DEBUG_OPTION_TOAST_LOCATION] = enableDebugOptionToastLocation
        preferenceMap[SETTING_DEBUG_OPTION_TOAST_ATTACHED_PHOTO] = enableDebugOptionToastAttachedPhoto
        preferenceMap[SETTING_DEBUG_OPTION_TOAST_NOTIFICATION_INFO] = enableDebugOptionToastNotificationInfo
        preferenceMap[SETTING_DEBUG_OPTION_TOAST_REVIEW_FLOW_INFO] = enableDebugOptionToastReviewFlowInfo
        preferenceMap[SETTING_DEBUG_OPTION_TOAST_PHOTO_HIGHLIGHT_UPDATE_TIME] = enableDebugOptionToastPhotoHighlightUpdateTime
        preferenceMap[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_DIARY_SEQUENCE] = enableDebugOptionVisibleDiarySequence
        preferenceMap[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_ALARM_SEQUENCE] = enableDebugOptionVisibleAlarmSequence
        preferenceMap[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_TREE_STATUS] = enableDebugOptionVisibleTreeStatus
        preferenceMap[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_CHART_WEIGHT] = enableDebugOptionVisibleChartWeight
        preferenceMap[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_FONT_PREVIEW_EMOJI] = enableDebugOptionVisibleFontPreviewEmoji
        preferenceMap[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_TEMPORARY_DIARY] = enableDebugOptionVisibleTemporaryDiary
        preferenceMap[SETTING_ENABLE_JETPACK_ROOM_DATABASE] = enableJetpackRoomDatabase
        preferenceMap[SETTING_GALLERY_SPAN_COUNT_LANDSCAPE] = gallerySpanCountLandscape
        preferenceMap[SETTING_GALLERY_SPAN_COUNT_PORTRAIT] = gallerySpanCountPortrait
        preferenceMap[SETTING_VISIBLE_UNLINKED_PHOTOS] = visibleUnlinkedPhotos
        preferenceMap[SETTING_DISABLE_FUTURE_DIARY] = disableFutureDiary
        preferenceMap[SETTING_ENABLE_SHAKE_DETECTOR] = enableShakeDetector
        preferenceMap[SETTING_ENABLE_KEYBOARD_INCOGNITO] = enableKeyboardIncognito
        preferenceMap[SETTING_MAIN_BOTTOM_SHEET_COLLAPSED] = isMainBottomSheetCollapsed
        preferenceMap[SETTING_APP_LANGUAGE] = settingAppLanguage
        preferenceMap[SETTING_CUSTOM_SYMBOL_PATHS] = customSymbolPaths
    }

    return preferenceMap
}

fun Context.jsonStringToPreference(jsonString: String) {
    val gson = Gson()
    val type = object : TypeToken<HashMap<String, Any>>() {}.type
    val map: HashMap<String, Any> = gson.fromJson(jsonString, type)
    config.run {
        map[PRIMARY_COLOR]?.let { primaryColor = (it as? Double)?.toInt() ?: primaryColor }
        map[BACKGROUND_COLOR]?.let { backgroundColor = (it as? Double)?.toInt() ?: backgroundColor }
        map[SETTING_CARD_VIEW_BACKGROUND_COLOR]?.let { screenBackgroundColor = (it as? Double)?.toInt() ?: screenBackgroundColor }
        map[TEXT_COLOR]?.let { textColor = (it as? Double)?.toInt() ?: textColor }
        map[USE_24_HOUR_FORMAT]?.let { use24HourFormat = it as? Boolean ?: use24HourFormat }
        map[SUNDAY_FIRST]?.let { isSundayFirst = it as? Boolean ?: isSundayFirst }

//        map[AAF_PIN_LOCK_PAUSE_MILLIS]?.let { aafPinLockPauseMillis = (it as? Double)?.toLong() ?: aafPinLockPauseMillis }
//        map[AAF_THEME_CHANGE]?.let { isThemeChanged = it as? Boolean ?: isThemeChanged }

        map[SETTING_FONT_NAME]?.let { settingFontName = it as? String ?: settingFontName }
//        map[APP_LOCK_SAVED_PASSWORD]?.let { aafPinLockSavedPassword = it as? String ?: aafPinLockSavedPassword }
        map[PREVIOUS_ACTIVITY]?.let { previousActivity = (it as? Double)?.toInt() ?: previousActivity }
        restoreFontSize(
            legacyPx = (map[SETTING_FONT_SIZE] as? Double)?.toFloat(),
            sp = (map[SETTING_FONT_SIZE_SP] as? Double)?.toFloat(),
        )
        map[DIARY_SEARCH_QUERY_CASE_SENSITIVE]?.let { diarySearchQueryCaseSensitive = it as? Boolean ?: diarySearchQueryCaseSensitive }
//        map[APP_LOCK_ENABLE]?.let { aafPinLockEnable = it as? Boolean ?: aafPinLockEnable }
        map[LINE_SPACING_SCALE_FACTOR]?.let { lineSpacingScaleFactor = (it as? Double)?.toFloat() ?: lineSpacingScaleFactor }
        map[SETTING_THUMBNAIL_SIZE]?.let { settingThumbnailSize = (it as? Double)?.toFloat() ?: settingThumbnailSize }
        map[SETTING_BOLD_STYLE]?.let { boldStyleEnable = it as? Boolean ?: boldStyleEnable }
//        map[SETTING_FINGERPRINT_LOCK]?.let { fingerprintLockEnable = it as? Boolean ?: fingerprintLockEnable }
//        map[FINGERPRINT_ENCRYPT_DATA]?.let { fingerprintEncryptData = it as? String ?: fingerprintEncryptData }
//        map[FINGERPRINT_ENCRYPT_DATA_IV]?.let { fingerprintEncryptDataIV = it as? String ?: fingerprintEncryptDataIV }
//        map[FINGERPRINT_AUTHENTICATION_FAIL_COUNT]?.let { fingerprintAuthenticationFailCount = (it as? Double)?.toInt() ?: fingerprintAuthenticationFailCount }
        map[ENABLE_CARD_VIEW_POLICY]?.let { enableCardViewPolicy = it as? Boolean ?: enableCardViewPolicy }
        map[SETTING_CONTENTS_SUMMARY]?.let { enableContentsSummary = it as? Boolean ?: enableContentsSummary }
        map[SETTING_CALENDAR_START_DAY]?.let { calendarStartDay = (it as? Double)?.toInt() ?: calendarStartDay }
        map[SETTING_COUNT_CHARACTERS]?.let { enableCountCharacters = it as? Boolean ?: enableCountCharacters }
        map[SETTING_ENABLE_ELAPSED_DAYS]?.let { enableElapsedDays = it as? Boolean ?: enableElapsedDays }
        map[DIARY_LAST_BACKUP_TIMESTAMP_GOOGLE_DRIVE]?.let { diaryBackupGoogle = (it as? Double)?.toLong() ?: diaryBackupGoogle }
        map[PHOTO_LAST_BACKUP_TIMESTAMP_GOOGLE_DRIVE]?.let { photoBackupGoogle = (it as? Double)?.toLong() ?: photoBackupGoogle }
        map[DIARY_LAST_BACKUP_TIMESTAMP_LOCAL]?.let { diaryBackupLocal = (it as? Double)?.toLong() ?: diaryBackupLocal }
        map[DIARY_LAST_FULL_BACKUP_TIMESTAMP_LOCAL]?.let { fullBackupLocal = (it as? Double)?.toLong() ?: fullBackupLocal }
        map[SETTING_CALENDAR_SORTING]?.let { calendarSorting = (it as? Double)?.toInt() ?: calendarSorting }
        map[UPDATE_SHARED_PREFERENCE]?.let { updatePreference = it as? Boolean ?: updatePreference }
        map[HOLD_POSITION_ENTER_EDIT_SCREEN]?.let { holdPositionEnterEditScreen = it as? Boolean ?: holdPositionEnterEditScreen }
        map[SETTING_SUMMARY_MAX_LINES]?.let { summaryMaxLines = (it as? Double)?.toInt() ?: summaryMaxLines }
        map[SETTING_ENABLE_DEBUG_CONSOLE]?.let { enableDebugMode = it as? Boolean ?: enableDebugMode }
        map[SETTING_LOCATION_INFO]?.let {
            // The switch is only kept on while this device holds the runtime location permission. Restoring a backup
            // from a device where it was granted would otherwise turn the switch on without the permission, leaving
            // the editor to fail and show `location_info_error_message` on every diary. Only the permission is
            // checked, not `hasGPSPermissions()`: the system location switch can be off for a moment, and the
            // settings screen clears the switch for that case when it is opened.
            val restored = it as? Boolean ?: enableLocationInfo
            enableLocationInfo =
                restored && checkPermission(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
        map[SETTING_TASK_SYMBOL_TOP_ORDER]?.let { enableTaskSymbolTopOrder = it as? Boolean ?: enableTaskSymbolTopOrder }
        map[SETTING_TASK_OVERDUE_NOTIFICATION]?.let {
            // The switch is only kept on where Android lets the app post a notification, the same condition the
            // settings switch writes it under (`runWithNotificationPermission`). Restoring a backup on a device that
            // has not allowed notifications would otherwise leave the switch on for reminders the system drops
            // without a word. `canPostNotifications()` treats Android 12 and below as allowed, where the permission
            // does not exist.
            val restored = it as? Boolean ?: enableTaskOverdueNotification
            enableTaskOverdueNotification = restored && canPostNotifications()
        }
        map[SETTING_SELECTED_SYMBOLS]?.let { selectedSymbols = it as? String ?: selectedSymbols }
        map[APP_EXECUTION_COUNT]?.let { appExecutionCount = (it as? Double)?.toInt() ?: appExecutionCount }
        map[SETTING_ENABLE_REVIEW_FLOW]?.let { enableReviewFlow = it as? Boolean ?: enableReviewFlow }
        map[SETTING_POSTCARD_SPAN_COUNT_LANDSCAPE]?.let { postcardSpanCountLandscape = (it as? Double)?.toInt() ?: postcardSpanCountLandscape }
        map[SETTING_POSTCARD_SPAN_COUNT_PORTRAIT]?.let { postcardSpanCountPortrait = (it as? Double)?.toInt() ?: postcardSpanCountPortrait }
        map[SETTING_DIARY_MAIN_SPAN_COUNT_LANDSCAPE]?.let { diaryMainSpanCountLandscape = (it as? Double)?.toInt() ?: diaryMainSpanCountLandscape }
        map[SETTING_DIARY_MAIN_SPAN_COUNT_PORTRAIT]?.let { diaryMainSpanCountPortrait = (it as? Double)?.toInt() ?: diaryMainSpanCountPortrait }
        map[SETTING_ENABLE_PHOTO_HIGHLIGHT]?.let { enablePhotoHighlight = it as? Boolean ?: enablePhotoHighlight }
        map[SETTING_ENABLE_PHOTO_HIGHLIGHT_DIARY_MAIN]?.let { enablePhotoHighlightInDiaryMain = it as? Boolean ?: enablePhotoHighlightInDiaryMain }
        map[SETTING_ENABLE_PHOTO_HIGHLIGHT_DASHBOARD]?.let { enablePhotoHighlightInDashboard = it as? Boolean ?: enablePhotoHighlightInDashboard }
        map[SETTING_ENABLE_STATUSBAR_DARKEN_COLOR]?.let { enableStatusBarDarkenColor = it as? Boolean ?: enableStatusBarDarkenColor }
        map[SETTING_ENABLE_WELCOME_DASHBOARD_POPUP]?.let { enableWelcomeDashboardPopup = it as? Boolean ?: enableWelcomeDashboardPopup }
        map[SETTING_ENABLE_DDAY_FLEXBOX_LAYOUT]?.let { enableDDayFlexboxLayout = it as? Boolean ?: enableDDayFlexboxLayout }
        map[SETTING_ENABLE_DASHBOARD_CALENDAR]?.let { enableDashboardCalendar = it as? Boolean ?: enableDashboardCalendar }
        map[SETTING_ENABLE_STREAK_TWO_DAY_RULE]?.let { enableStreakTwoDayRule = it as? Boolean ?: enableStreakTwoDayRule }
        map[SETTING_DATETIME_FORMAT]?.let { settingDatetimeFormat = it as? String ?: settingDatetimeFormat }
        map[SETTING_TIME_FORMAT]?.let { settingTimeFormat = it as? String ?: settingTimeFormat }
        map[SETTING_ENABLE_ALL_DAY_DEFAULT]?.let { enableAllDayDefault = it as? Boolean ?: enableAllDayDefault }
        map[SETTING_ENABLE_MARKDOWN]?.let { enableMarkdown = it as? Boolean ?: enableMarkdown }
        map[SETTING_DEBUG_OPTION_TOAST_LOCATION]?.let { enableDebugOptionToastLocation = it as? Boolean ?: enableDebugOptionToastLocation }
        map[SETTING_DEBUG_OPTION_TOAST_ATTACHED_PHOTO]?.let { enableDebugOptionToastAttachedPhoto = it as? Boolean ?: enableDebugOptionToastAttachedPhoto }
        map[SETTING_DEBUG_OPTION_TOAST_NOTIFICATION_INFO]?.let { enableDebugOptionToastNotificationInfo = it as? Boolean ?: enableDebugOptionToastNotificationInfo }
        map[SETTING_DEBUG_OPTION_TOAST_REVIEW_FLOW_INFO]?.let { enableDebugOptionToastReviewFlowInfo = it as? Boolean ?: enableDebugOptionToastReviewFlowInfo }
        map[SETTING_DEBUG_OPTION_TOAST_PHOTO_HIGHLIGHT_UPDATE_TIME]?.let { enableDebugOptionToastPhotoHighlightUpdateTime = it as? Boolean ?: enableDebugOptionToastPhotoHighlightUpdateTime }
        map[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_DIARY_SEQUENCE]?.let { enableDebugOptionVisibleDiarySequence = it as? Boolean ?: enableDebugOptionVisibleDiarySequence }
        map[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_ALARM_SEQUENCE]?.let { enableDebugOptionVisibleAlarmSequence = it as? Boolean ?: enableDebugOptionVisibleAlarmSequence }
        map[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_TREE_STATUS]?.let { enableDebugOptionVisibleTreeStatus = it as? Boolean ?: enableDebugOptionVisibleTreeStatus }
        map[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_CHART_WEIGHT]?.let { enableDebugOptionVisibleChartWeight = it as? Boolean ?: enableDebugOptionVisibleChartWeight }
        map[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_FONT_PREVIEW_EMOJI]?.let { enableDebugOptionVisibleFontPreviewEmoji = it as? Boolean ?: enableDebugOptionVisibleFontPreviewEmoji }
        map[SETTING_DEBUG_OPTION_DISPLAY_VISIBLE_TEMPORARY_DIARY]?.let { enableDebugOptionVisibleTemporaryDiary = it as? Boolean ?: enableDebugOptionVisibleTemporaryDiary }
        map[SETTING_ENABLE_JETPACK_ROOM_DATABASE]?.let { enableJetpackRoomDatabase = it as? Boolean ?: enableJetpackRoomDatabase }
        map[SETTING_GALLERY_SPAN_COUNT_LANDSCAPE]?.let { gallerySpanCountLandscape = (it as? Double)?.toInt() ?: gallerySpanCountLandscape }
        map[SETTING_GALLERY_SPAN_COUNT_PORTRAIT]?.let { gallerySpanCountPortrait = (it as? Double)?.toInt() ?: gallerySpanCountPortrait }
        map[SETTING_VISIBLE_UNLINKED_PHOTOS]?.let { visibleUnlinkedPhotos = it as? Boolean ?: visibleUnlinkedPhotos }
        map[SETTING_DISABLE_FUTURE_DIARY]?.let { disableFutureDiary = it as? Boolean ?: disableFutureDiary }
        map[SETTING_ENABLE_SHAKE_DETECTOR]?.let { enableShakeDetector = it as? Boolean ?: enableShakeDetector }
        map[SETTING_ENABLE_KEYBOARD_INCOGNITO]?.let { enableKeyboardIncognito = it as? Boolean ?: enableKeyboardIncognito }
        map[SETTING_MAIN_BOTTOM_SHEET_COLLAPSED]?.let { isMainBottomSheetCollapsed = it as? Boolean ?: isMainBottomSheetCollapsed }
        map[SETTING_APP_LANGUAGE]?.let { settingAppLanguage = it as? String ?: settingAppLanguage }
        map[SETTING_CUSTOM_SYMBOL_PATHS]?.let {
            val json = gson.toJson(it)
            val customSymbolType = object : TypeToken<List<PhotoUriDomain>>() {}.type
            customSymbolPaths = gson.fromJson(json, customSymbolType)
        }

        updatePreference = true
    }
}

/**
 * Applies [languageCode] ([LANGUAGE_SYSTEM_DEFAULT] for the system language) as the app language.
 *
 * A backup restore only writes the language into SharedPreferences, so it is applied through this
 * function as well, the same way the language setting does it.
 *
 * [AppCompatDelegate.setApplicationLocales] keeps the requested locales in memory, hands them to the
 * activities created afterwards and recreates the attached ones, so it has to be called on the main
 * thread. Nothing happens when the requested locales are the same as the ones in use.
 */
fun Context.applyAppLanguage(languageCode: String) {
    val localeList =
        if (languageCode.isEmpty()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(languageCode)
        }
    if (AppCompatDelegate.getApplicationLocales() != localeList) {
        AppCompatDelegate.setApplicationLocales(localeList)
    }
}

fun Context.shareFile(targetFile: File) {
    val uri = getShareUriOrNull(targetFile) ?: return
    shareFile(targetFile, contentResolver.getType(uri) ?: MIME_TYPE_BINARY)
}

fun Context.shareFile(
    targetFile: File,
    mimeType: String,
) {
    val uri = getShareUriOrNull(targetFile) ?: return
    Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_STREAM, uri)
        type = mimeType
        startActivity(Intent.createChooser(this, getString(R.string.diary_card_share_info)))
    }
}

/**
 * The content URI of [targetFile] for sharing, or `null` when FileProvider has no root that contains it.
 *
 * FileProvider throws `IllegalArgumentException` for a file outside the roots declared in
 * `provider_paths.xml` - a missing photo path resolves to the Photos directory itself (v1.4.366 crash when
 * sharing a locked diary's photo). Nothing can be handed to another app then, so the user is told what
 * happened instead of the screen closing.
 */
private fun Context.getShareUriOrNull(targetFile: File): Uri? =
    try {
        getUriForFile(targetFile)
    } catch (e: IllegalArgumentException) {
        makeToast(getString(R.string.photo_view_error_info))
        null
    }

fun Context.formatTime(
    showSeconds: Boolean,
    use24HourFormat: Boolean,
    hours: Int,
    minutes: Int,
    seconds: Int,
): String {
    val hoursFormat = if (use24HourFormat) "%02d" else "%01d"
    var format = "$hoursFormat:%02d"

    return if (showSeconds) {
        format += ":%02d"
        String.format(format, hours, minutes, seconds)
    } else {
        String.format(format, hours, minutes)
    }
}

fun Context.getFormattedTime(
    passedSeconds: Int,
    showSeconds: Boolean,
    makeAmPmSmaller: Boolean,
): SpannableString {
    val use24HourFormat = config.use24HourFormat
    val hours = (passedSeconds / 3600) % 24
    val minutes = (passedSeconds / 60) % 60
    val seconds = passedSeconds % 60

    return if (!use24HourFormat) {
        val formattedTime = formatTo12HourFormat(showSeconds, hours, minutes, seconds)
        val spannableTime = SpannableString(formattedTime)
        val amPmMultiplier = if (makeAmPmSmaller) 0.4f else 1f
        spannableTime.setSpan(RelativeSizeSpan(amPmMultiplier), spannableTime.length - 5, spannableTime.length, 0)
        spannableTime
    } else {
        val formattedTime = formatTime(showSeconds, use24HourFormat, hours, minutes, seconds)
        SpannableString(formattedTime)
    }
}

fun Context.formatTo12HourFormat(
    showSeconds: Boolean,
    hours: Int,
    minutes: Int,
    seconds: Int,
): String {
    val appendable = getString(if (hours >= 12) R.string.p_m else R.string.a_m)
    val newHours = if (hours == 0 || hours == 12) 12 else hours % 12
    return "${formatTime(showSeconds, false, newHours, minutes, seconds)} $appendable"
}

fun Context.isScreenOn() = (getSystemService(Context.POWER_SERVICE) as PowerManager).isScreenOn

@ColorInt
@SuppressLint("ResourceAsColor")
fun Context.getColorResCompat(
    @AttrRes id: Int,
): Int {
    val resolvedAttr = TypedValue()
    theme.resolveAttribute(id, resolvedAttr, true)
    val colorRes = resolvedAttr.run { if (resourceId != 0) resourceId else data }
    return ContextCompat.getColor(this, colorRes)
}

fun Context.changeBitmapColor(
    drawableResourceId: Int,
    color: Int,
): Bitmap {
    val drawable = AppCompatResources.getDrawable(this, drawableResourceId)
    val bitmap = Bitmap.createBitmap(drawable!!.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            colorFilter = BlendModeColorFilter(color, BlendMode.SRC_IN)
        } else {
            setColorFilter(color, PorterDuff.Mode.SRC_IN)
        }
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
    }
    return bitmap
}

/**
 * The four counts of one folder of a Google Drive backup, under [sectionHeader].
 *
 * One call builds one section. Since issue #357 the same counts and the same `notification_msg_*` strings describe the
 * attached photos of `Photos/` and the pictures of `CustomSymbols/` as well, and the header is the only thing that tells
 * the two sections apart: the photo section is built with the default header, and a body that carries both joins the
 * two sections, photos first.
 */
fun Context.createBackupContentText(
    localDeviceFileCount: Int,
    duplicateFileCount: Int,
    successCount: Int,
    failCount: Int,
    sectionHeader: String = NOTIFICATION_SECTION_ATTACHED_PHOTOS,
): StringBuilder =
    StringBuilder()
        .append(sectionHeader)
        .append(getString(R.string.notification_msg_device_file_count, "*", localDeviceFileCount, "<br>"))
        .append(getString(R.string.notification_msg_duplicate_file_count, "*", duplicateFileCount, "<br>"))
        .append(getString(R.string.notification_msg_upload_success, "*", successCount, "<br>"))
        .append(getString(R.string.notification_msg_upload_fail, "*", failCount, "<br>"))

/**
 * The four counts of one folder of a Google Drive restore, under [sectionHeader].
 *
 * The counterpart of [createBackupContentText] for the download side; the default header is the photo section, and the
 * custom symbols of issue #357 reuse the same counts and strings under their own header.
 */
fun Context.createRecoveryContentText(
    remoteDriveFileCount: Int,
    duplicateFileCount: Int,
    successCount: Int,
    failCount: Int,
    sectionHeader: String = NOTIFICATION_SECTION_ATTACHED_PHOTOS,
): StringBuilder =
    StringBuilder()
        .append(sectionHeader)
        .append(getString(R.string.notification_msg_google_drive_file_count, "*", remoteDriveFileCount, "<br>"))
        .append(getString(R.string.notification_msg_duplicate_file_count, "*", duplicateFileCount, "<br>"))
        .append(getString(R.string.notification_msg_download_success, "*", successCount, "<br>"))
        .append(getString(R.string.notification_msg_download_fail, "*", failCount, "<br>"))

fun Context.isLocationEnabled(): Boolean {
    val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return LocationManagerCompat.isLocationEnabled(locationManager)
}

fun Context.hasGPSPermissions() = checkPermission(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) && isLocationEnabled()

fun Context.getLastKnownLocation(): Location? {
    val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return when (
        checkPermission(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) &&
            isLocationEnabled()
    ) {
        true -> {
            val gpsLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val networkLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            when {
                gpsLocation != null && networkLocation != null -> {
                    if (gpsLocation.elapsedRealtimeNanos - networkLocation.elapsedRealtimeNanos > 0) {
                        if (config.enableDebugOptionToastLocation) toast("GPS Location > Network Location")
                        gpsLocation
                    } else {
                        if (config.enableDebugOptionToastLocation) toast("Network Location > GPS Location")
                        networkLocation
                    }
                }

                gpsLocation != null -> {
                    if (config.enableDebugOptionToastLocation) toast("GPS Location")
                    gpsLocation
                }

                networkLocation != null -> {
                    if (config.enableDebugOptionToastLocation) toast("Network Location")
                    networkLocation
                }

                else -> {
                    null
                }
            }
        }

        false -> {
            null
        }
    }
}

private const val GEOCODER_LOOKUP_TIMEOUT_MS = 5_000L

/**
 * Resolves the address for [latitude]/[longitude] without blocking the calling thread (issue #492).
 *
 * Before API 33 the platform Geocoder only exposes a blocking call that waits on a service latch, so it is run in an
 * application-scoped job on [Dispatchers.IO]. On API 33+ the asynchronous [Geocoder.getFromLocation] listener overload
 * is used. Either way the caller waits at most [GEOCODER_LOOKUP_TIMEOUT_MS] and is cancelled promptly if it is
 * cancelled. Returns `null` when there is no geocoder backend, the lookup fails or it times out, and the address list
 * the geocoder produced otherwise (possibly empty).
 */
suspend fun Context.getFromLocation(
    latitude: Double,
    longitude: Double,
    maxResults: Int,
): List<Address>? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && !Geocoder.isPresent()) return null
    return try {
        val geocoder = Geocoder(applicationContext ?: this, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(GEOCODER_LOOKUP_TIMEOUT_MS) {
                geocoder.getFromLocationAsync(latitude, longitude, maxResults)
            }
        } else {
            val lookup =
                applicationScope.async(Dispatchers.IO) {
                    geocoder.getFromLocation(latitude, longitude, maxResults)
                }
            try {
                withTimeoutOrNull(GEOCODER_LOOKUP_TIMEOUT_MS) { lookup.await() }
            } finally {
                lookup.cancel()
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        makeToast(e.message ?: "Error")
        null
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private suspend fun Geocoder.getFromLocationAsync(
    latitude: Double,
    longitude: Double,
    maxResults: Int,
): List<Address> =
    suspendCancellableCoroutine { continuation ->
        getFromLocation(
            latitude,
            longitude,
            maxResults,
            object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                    if (continuation.isActive) continuation.resume(addresses)
                }

                override fun onError(errorMessage: String?) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(IllegalStateException(errorMessage))
                    }
                }
            },
        )
    }

fun Context.fullAddress(address: Address): String {
    val sb = StringBuilder()
    when (address.getAddressLine(0) != null) {
        true -> {
            sb.append(address.getAddressLine(0))
        }

        false -> {
            if (address.countryName != null) sb.append(address.countryName).append(" ")
            if (address.adminArea != null) sb.append(address.adminArea).append(" ")
            if (address.locality != null) sb.append(address.locality).append(" ")
            if (address.subLocality != null) sb.append(address.subLocality).append(" ")
            if (address.thoroughfare != null) sb.append(address.thoroughfare).append(" ")
            if (address.featureName != null) sb.append(address.featureName).append(" ")
        }
    }
    return sb.toString()
}

fun Context.isConnectedOrConnecting(): Boolean {
    val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val activeNetwork: NetworkInfo? = cm.activeNetworkInfo
    return activeNetwork?.isConnectedOrConnecting == true
}

fun Context.getLabelBackground(): GradientDrawable {
    val strokeWidth = dpToPixel(1F)
    val strokeColor: Int = config.textColor
    return GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
//        cornerRadius = dpToPixel(5F).toFloat()
        setStroke(strokeWidth, strokeColor)
    }
}

val themeItems = listOf(Launcher.EASY_DIARY, Launcher.DARK, Launcher.GREEN, Launcher.BROWN, Launcher.DEBUG)

/**
 * The launcher entry of a preset: the `<activity-alias>` the manifest declares for it. The alias keeps the name the app
 * has always had, so the icon the user picked and any shortcut pinned to it survive an app update, and it takes its
 * splash theme from the activity it targets - the only place an `android:theme` can sit (issue #441).
 *
 * The class part comes from the base activity's own class name rather than from the application id, so the `.ci.foss`
 * suffix a CI build adds to the application id never reaches it, while the package stays the id the system knows the
 * app by. The activity classes live in the namespace, which no build variant changes.
 */
fun Context.launcherEntry(launcher: Launcher): ComponentName =
    ComponentName(packageName, "${DiaryMainActivity::class.java.name}.${launcher.aliasSuffix}")

/**
 * Whether a launcher entry is the one the user is on. An entry nobody has touched keeps the manifest default, which
 * enables EasyDiary alone.
 */
fun Context.isLauncherEnabled(launcher: Launcher): Boolean =
    when (packageManager.getComponentEnabledSetting(launcherEntry(launcher))) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> launcher == Launcher.EASY_DIARY
        else -> false
    }

/** The launcher entry the user is on, or null when none of them is enabled. */
fun Context.currentLauncher(): Launcher? = themeItems.firstOrNull { isLauncherEnabled(it) }

/**
 * The main screen as the launcher opens it - the enabled alias, which resolves to the activity carrying that preset's
 * splash theme. The paths that restart the app or bring it back while it is running - [refreshApp],
 * [startMainActivityWithClearTask], the tag chip of a reading screen - start this rather than [DiaryMainActivity], so
 * they reopen the very component the icon does: an internal restart keeps the preset's splash, and the `CLEAR_TOP` of
 * the tag chip finds the running screen instead of stacking a second one on it.
 *
 * A PendingIntent that is posted now and sent later, possibly by another package, keeps opening the base
 * [DiaryMainActivity] instead: it has no `android:enabled` of its own and is therefore always startable, while an alias
 * the user switched away from is disabled by the time the tap arrives, which the send would answer with
 * ActivityNotFoundException.
 *
 * The base activity is also the fallback for the case that no alias is enabled at all, as an explicit start of a
 * disabled component would throw just the same.
 */
fun Context.mainActivityIntent(): Intent {
    val launcher = currentLauncher() ?: return Intent(this, DiaryMainActivity::class.java)
    return Intent().setComponent(launcherEntry(launcher))
}

fun Context.toggleLauncher(launcher: Launcher) {
    themeItems.forEach {
        toggleAppIconColor(it, it == launcher)
    }
}

fun Context.toggleAppIconColor(launcher: Launcher, enable: Boolean) {
    val state = if (enable) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    try {
        packageManager.setComponentEnabledSetting(
            launcherEntry(launcher),
            state,
            PackageManager.DONT_KILL_APP,
        )
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

fun Context.dpToPixelFloatValue(dp: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics)

fun Context.spToPixelFloatValue(sp: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)

fun Context.dpToPixel(
    dp: Float,
    policy: Calculation = Calculation.CEIL,
): Int {
    val px = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics)
    return when (policy) {
        Calculation.CEIL -> ceil(px).toInt()
        Calculation.ROUND -> px.roundToInt()
        Calculation.FLOOR -> px.toInt()
    }
}

fun Context.hasPermission(permId: Int) = ContextCompat.checkSelfPermission(this, getPermissionString(permId)) == PackageManager.PERMISSION_GRANTED

fun Context.getPermissionString(id: Int) =
    when (id) {
        PERMISSION_CAMERA -> Manifest.permission.CAMERA
        PERMISSION_RECORD_AUDIO -> Manifest.permission.RECORD_AUDIO
        PERMISSION_READ_CONTACTS -> Manifest.permission.READ_CONTACTS
        PERMISSION_WRITE_CONTACTS -> Manifest.permission.WRITE_CONTACTS
        PERMISSION_READ_CALENDAR -> Manifest.permission.READ_CALENDAR
        PERMISSION_WRITE_CALENDAR -> Manifest.permission.WRITE_CALENDAR
        PERMISSION_CALL_PHONE -> Manifest.permission.CALL_PHONE
        PERMISSION_ACCESS_FINE_LOCATION -> Manifest.permission.ACCESS_FINE_LOCATION
        PERMISSION_ACCESS_COARSE_LOCATION -> Manifest.permission.ACCESS_COARSE_LOCATION
        PERMISSION_POST_NOTIFICATIONS -> Manifest.permission.POST_NOTIFICATIONS
        else -> ""
    }

fun Context.dp(px: Float): Int = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, px, resources.displayMetrics).toInt()

/**
 * Loads Markdown images through Glide instead of Markwon's built-in image plugin, whose network scheme
 * handler downloads and decodes with `BitmapFactory.decodeStream` on every render without caching or
 * downsampling. Glide reuses the image loader the app already ships, keeps the decoded image in its
 * memory/disk cache, and cancels the request when Markwon detaches the [AsyncDrawable] (for example
 * when a list card is recycled or the screen closes).
 *
 * Images are decoded at most as wide as the screen, the widest a TextView can draw; Markwon already
 * scales wider images down to the TextView width. `Target.SIZE_ORIGINAL` keeps the full height so a
 * tall image keeps its aspect ratio and stays sharp when scrolled. `CENTER_INSIDE` never upscales a
 * small image, and `dontTransform` keeps the decoded bitmap's own bounds for Markwon's span layout.
 *
 * The RequestManager comes from the application context so a late load or cancellation cannot throw
 * `IllegalArgumentException: You cannot start a load for a destroyed activity` (issue #532).
 */
private fun Context.createMarkdownImagesPlugin(contentsView: TextView): GlideImagesPlugin {
    val requestManager = Glide.with(applicationContext)
    val maxWidth = contentsView.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
    return GlideImagesPlugin.create(
        object : GlideImagesPlugin.GlideStore {
            override fun load(drawable: AsyncDrawable): RequestBuilder<Drawable> =
                requestManager
                    .load(drawable.destination)
                    .override(maxWidth, Target.SIZE_ORIGINAL)
                    .downsample(DownsampleStrategy.CENTER_INSIDE)
                    .dontTransform()

            override fun cancel(target: Target<*>) {
                requestManager.clear(target)
            }
        },
    )
}

fun Context.applyMarkDownPolicy(
    contentsView: TextView,
    contents: String,
    isTimeline: Boolean = false,
    lineBreakStrings: ArrayList<String> = arrayListOf(),
    isRecyclerItem: Boolean = false,
    // Turns the URLs and phone numbers of a plain text diary into links. The reading
    // screen passes true; a card in a list keeps tapping through to the reading screen.
    applyTextLinks: Boolean = false,
    // Includes phone numbers in the markdown linkify mask. Screens whose result is captured
    // as an image (postcard) pass false so that link styling does not end up in the image.
    linkifyPhoneNumbers: Boolean = true,
) {
    when (config.enableMarkdown) {
        true -> {
            val transformLineBreak = contents.replace("\n", "  \n")
            val mergedContents =
                if (lineBreakStrings.size > 1 &&
                    lineBreakStrings[1].isNotBlank()
                ) {
                    "${lineBreakStrings[1]}  \n$transformLineBreak"
                } else {
                    transformLineBreak
                }
            val timelineTitle =
                when {
                    isTimeline && config.boldStyleEnable -> "**${lineBreakStrings[0]}**"
                    isTimeline -> lineBreakStrings[0]
                    else -> ""
                }
            val markdownContents = if (isTimeline) "$timelineTitle  \n$mergedContents" else mergedContents
            val codeTextSizePx =
                TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_SP,
                    config.settingFontSizeSp * FONT_SIZE_RATIO_S,
                    resources.displayMetrics,
                ).toInt()
            val codeBlockTheme =
                object : AbstractMarkwonPlugin() {
                    override fun configureTheme(builder: MarkwonTheme.Builder) {
                        builder
                            .headingTextSizeMultipliers(
                                floatArrayOf(
                                    FONT_SIZE_RATIO_XL,
                                    FONT_SIZE_RATIO_L,
                                    FONT_SIZE_RATIO_M,
                                    FONT_SIZE_RATIO_M,
                                    FONT_SIZE_RATIO_S,
                                    FONT_SIZE_RATIO_XS,
                                ),
                            )
                            .headingBreakHeight(0)
                            .codeBlockTextSize(codeTextSizePx)
                            .codeBlockBackgroundColor(config.backgroundColor.darkenColor())
                            .codeBlockTextColor(config.textColor)
                            .codeBackgroundColor(0x9FFFCC80.toInt())
                            .codeTypeface(FontUtils.getCommonTypeface(this@applyMarkDownPolicy)!!)
                            .codeTextColor(Color.BLACK)
                            .codeTextSize(codeTextSizePx)
                    }

//                override fun configureSpansFactory(builder: MarkwonSpansFactory.Builder) {
//                    // apply to `code` only
//                    builder.appendFactory(Code::class.java) { _, _ ->
//                        RoundedBackgroundSpan(
//                            bgColor = config.primaryColor,
//                            textColor = Color.WHITE,                     // 기본 텍스트
//                            cornerRadius = 12f,
//                            keyword = "3"
//                        )
//                    }
//                }
                }
            val tablePlugin =
                TablePlugin.create { builder: TableTheme.Builder ->
                    val dip: Dip = Dip.create(this)
                    builder
                        .tableBorderWidth(dip.toPx(1))
                        .tableBorderColor(Color.BLACK)
                        .tableCellPadding(dip.toPx(6))
                        .tableHeaderRowBackgroundColor(
                            io.noties.markwon.utils.ColorUtils.applyAlpha(
                                config.primaryColor,
                                50,
                            ),
                        ).tableEvenRowBackgroundColor(config.backgroundColor)
                        .tableOddRowBackgroundColor(config.backgroundColor)
                }
            val strikeoutPlugin = StrikethroughPlugin.create()
            val imagesPlugin = createMarkdownImagesPlugin(contentsView)

            when (isRecyclerItem) {
                true -> {
                    Markwon
                        .builder(this)
                        .usePlugin(MovementMethodPlugin.none())
                        .usePlugin(codeBlockTheme)
                        .usePlugin(imagesPlugin)
                        .usePlugin(HtmlPlugin.create())
                        .usePlugin(tablePlugin)
                        .usePlugin(strikeoutPlugin)
                        .build()
                        .apply {
                            setMarkdown(contentsView, markdownContents)
                        }
                }

                false -> {
                    val linkifyMask =
                        when (linkifyPhoneNumbers) {
                            true -> Linkify.WEB_URLS or Linkify.PHONE_NUMBERS
                            false -> Linkify.WEB_URLS
                        }
                    Markwon
                        .builder(this)
                        .usePlugin(codeBlockTheme)
                        .usePlugin(imagesPlugin)
                        .usePlugin(HtmlPlugin.create())
                        .usePlugin(tablePlugin)
                        .usePlugin(strikeoutPlugin)
                        .usePlugin(MovementMethodPlugin.link())
                        .usePlugin(LinkifyPlugin.create(linkifyMask))
                        .usePlugin(
                            object : AbstractMarkwonPlugin() {
                                override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                                    super.configureConfiguration(builder)
                                    builder.linkResolver { view, link ->
                                        when (val target = ClickableLinkUtils.resolveTarget(link)) {
                                            is DiaryLinkTarget.Diary ->
                                                this@applyMarkDownPolicy.startDiaryReadingActivity(
                                                    target.sequence,
                                                )

                                            is DiaryLinkTarget.Phone ->
                                                this@applyMarkDownPolicy.dialPhoneNumber(
                                                    target.number,
                                                )

                                            is DiaryLinkTarget.Web ->
                                                this@applyMarkDownPolicy.openWebPage(
                                                    target.url,
                                                )

                                            is DiaryLinkTarget.External ->
                                                this@applyMarkDownPolicy.openWebPage(
                                                    target.address,
                                                )

                                            null -> Unit
                                        }
                                    }
                                }
                            },
                        ).build()
                        .apply {
                            setMarkdown(contentsView, markdownContents)
                            (contentsView.text as? Spannable)?.run {
                                removeDateOrTimeLinks()
                                // A postcard is captured as an image and keeps its text plain,
                                // so a diary link written in it is not linked there.
                                if (linkifyPhoneNumbers) linkDiaryDeepLinks()
                            }
                        }
                }
            }
        }

        false -> {
            contentsView.text =
                when (isTimeline) {
                    true -> {
                        val mergedContents =
                            if (lineBreakStrings.size > 1 &&
                                lineBreakStrings[1].isNotBlank()
                            ) {
                                "${lineBreakStrings[1]}\n$contents"
                            } else {
                                contents
                            }
                        applyBoldToDate(lineBreakStrings[0], mergedContents)
                    }

                    false -> {
                        contents
                    }
                }
            if (applyTextLinks) contentsView.applyClickableLinks()
        }
    }
}

/**
 * Turns the URLs and phone numbers of a plain text diary into links that open a browser or the
 * dialer (#167). Linkify links are replaced by [DiaryLinkSpan] so that a phone number reaches
 * the dialer and a web page opens the way the markdown links do, and so that a date which only
 * looks like a phone number (2021-10-23) can be dropped. A diary without a real link keeps its
 * text untouched and stays fully selectable.
 *
 * A diary deep link (easydiary://diary/123) is not a web address to Linkify, which reads only its
 * sequence as a phone number, so those links are found first and linked whole (#268).
 */
fun TextView.applyClickableLinks() {
    val diaryLinks = DiaryLinkUtils.findDiaryLinkRanges(text)
    val linkedContents = SpannableString(text)
    // A text that holds nothing but a diary link leaves nothing for Linkify to link, so its
    // result cannot decide whether there is a link to click.
    Linkify.addLinks(linkedContents, Linkify.WEB_URLS or Linkify.PHONE_NUMBERS)
    if (linkedContents.replaceUrlSpansWithDiaryLinks(diaryLinks) == 0) return

    text = linkedContents
    // A click on a link needs the movement method Linkify would otherwise set by itself.
    movementMethod = LinkMovementMethod.getInstance()
}

/**
 * Linkify links are URLSpans, whose click opens whatever the system makes of the address. They
 * are replaced by [DiaryLinkSpan] so that a phone number reaches the dialer and a web page
 * opens the way the links of a markdown diary do.
 *
 * @return the number of links that were kept
 */
private fun Spannable.replaceUrlSpansWithDiaryLinks(diaryLinks: List<DiaryLinkRange>): Int {
    var linkCount = 0
    getSpans(0, length, URLSpan::class.java).forEach { span ->
        val start = getSpanStart(span)
        val end = getSpanEnd(span)
        val spanFlags = getSpanFlags(span)
        removeSpan(span)
        // The sequence digits of a diary link are read as a phone number, and the diary link
        // below covers them.
        if (ClickableLinkUtils.overlapsDiaryLink(start, end, diaryLinks)) return@forEach
        if (ClickableLinkUtils.isDateOrTimeLike(subSequence(start, end))) return@forEach
        setSpan(DiaryLinkSpan(span.url), start, end, spanFlags)
        linkCount++
    }
    diaryLinks.forEach { diaryLink ->
        setSpan(
            DiaryLinkSpan(diaryLink.link),
            diaryLink.start,
            diaryLink.end,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        linkCount++
    }
    return linkCount
}

/**
 * Links the diary deep links of a markdown diary (#268).
 *
 * Markwon leaves easydiary://diary/123 as plain text because it is not a web address, and its
 * linking rules then read the sequence as a phone number, which turns the last digits into a
 * number to call. Every diary link that no markdown link already covers whole gets a
 * [DiaryLinkSpan], and the phone link of its digits is dropped.
 *
 * @return the number of diary links that were added
 */
private fun Spannable.linkDiaryDeepLinks(): Int {
    val diaryLinks = DiaryLinkUtils.findDiaryLinkRanges(this)
    if (diaryLinks.isEmpty()) return 0

    getSpans(0, length, ClickableSpan::class.java).forEach { span ->
        val start = getSpanStart(span)
        val end = getSpanEnd(span)
        if (!ClickableLinkUtils.overlapsDiaryLink(start, end, diaryLinks)) return@forEach
        // A link written around the address, such as the label of [easydiary://diary/123](...),
        // is left as it is; a link that covers only a part of the address is what the digits
        // were mistaken for.
        val coversWholeLink = diaryLinks.any { link -> start <= link.start && link.end <= end }
        if (!coversWholeLink) removeSpan(span)
    }

    return diaryLinks.count { diaryLink ->
        val alreadyLinked =
            getSpans(diaryLink.start, diaryLink.end, ClickableSpan::class.java).any { span ->
                getSpanStart(span) <= diaryLink.start && diaryLink.end <= getSpanEnd(span)
            }
        if (!alreadyLinked) {
            setSpan(
                DiaryLinkSpan(diaryLink.link),
                diaryLink.start,
                diaryLink.end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        !alreadyLinked
    }
}

/**
 * Linkify counts the digits of a match, so 2021-10-23 or 05:14 is detected as a phone number.
 * Such a span is dropped so that a date of the diary does not turn into a number to call.
 */
private fun Spannable.removeDateOrTimeLinks() {
    getSpans(0, length, URLSpan::class.java)
        .filter { span -> ClickableLinkUtils.isDateOrTimeLike(subSequence(getSpanStart(span), getSpanEnd(span))) }
        .forEach { span -> removeSpan(span) }
}

fun Context.applyBoldToDate(
    dateString: String,
    summary: String,
): SpannableString {
    val spannableString = SpannableString("$dateString\n$summary")
    if (config.boldStyleEnable) spannableString.setSpan(StyleSpan(Typeface.BOLD), 0, dateString.length, 0)
    return spannableString
}

fun Context.parsedMarkdownString(markdownString: String): Spanned = Markwon.builder(this).build().toMarkdown(markdownString)

fun Context.storedDatetimeFormat() = DateTimeFormat.valueOf(config.settingDatetimeFormat)

fun Context.storedTimeFormat() = TimeFormatMode.fromName(config.settingTimeFormat)

fun Context.isColorLight(color: Int): Boolean {
    val r = Color.red(color)
    val g = Color.green(color)
    val b = Color.blue(color)

    val brightness = (0.299 * r + 0.587 * g + 0.114 * b)
    return brightness > 128
}

tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

enum class UriFileType {
    ROOM,
    UNKNOWN,
}

fun classifyUriByExtension(uriString: String): UriFileType {
    // URI 또는 파일 경로에서 마지막 파일명 및 확장자 추출
    val fileName = uriString.substringAfterLast('/')

    // 확장자 추출 (파일명 내 첫 번째 점 또는 마지막 점 기준)
    val extension =
        if (fileName.contains('.')) {
            fileName.substringAfterLast('.')
        } else {
            ""
        }

    return when {
        // 확장자가 zip이고 파일명에 db_ 문자열이 포함된 경우 (ROOM)
        extension.equals("zip", ignoreCase = true) && fileName.contains("db_", ignoreCase = true) -> UriFileType.ROOM

        else -> UriFileType.UNKNOWN
    }
}

/**
 * Writes the whole database export into `easy_diary.db_<yyyyMMdd_HHmmss>.zip`.
 *
 * A null or blank [password] keeps the plain single-entry archive this function has always produced. A password writes
 * the same single entry ([RoomConstants.EXPORT_JSON_FILE_ENTRY_NAME]) as an AES-256 archive, so a backup file that leaks
 * cannot be read without it. Callers that want no encryption simply pass nothing.
 */
suspend fun Context.exportRoomData(
    updateLocalBackupTime: Boolean = false,
    password: String? = null,
): String {
    val destFilePath = BACKUP_DB_DIRECTORY + RoomConstants.DIARY_DB_NAME + "_" + DateUtils.getCurrentDateTime("yyyyMMdd_HHmmss")
    val destFile = File(EasyDiaryUtils.getApplicationDataDirectory(this) + destFilePath + ".zip")
    val roomDataMap = generateRoomDataMap()
    withContext(Dispatchers.IO) {
        val jsonString =
            GsonBuilder().setPrettyPrinting().create().toJson(roomDataMap)
        FileOutputStream(destFile).use { outputStream ->
            if (password.isNullOrEmpty()) {
                java.util.zip.ZipOutputStream(outputStream).use { zos ->
                    val entryName = RoomConstants.EXPORT_JSON_FILE_ENTRY_NAME
                    val entry = java.util.zip.ZipEntry(entryName)
                    zos.putNextEntry(entry)
                    zos.write(jsonString.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            } else {
                ZipHelper.writeEncryptedEntry(
                    outputStream,
                    RoomConstants.EXPORT_JSON_FILE_ENTRY_NAME,
                    jsonString.toByteArray(Charsets.UTF_8),
                    password,
                )
            }
        }
    }

    if (updateLocalBackupTime) config.diaryBackupLocal = System.currentTimeMillis()
    return destFile.absolutePath
}

suspend fun Context.exportLegacyRealmFile() {
    val destFilePath = BACKUP_DB_DIRECTORY + "diary.realm_"
    withContext(Dispatchers.IO) {
        try {
            val srcFile = File(filesDir, "diary.realm")
            val destFile = File(EasyDiaryUtils.getApplicationDataDirectory(this@exportLegacyRealmFile) + destFilePath)
            if (srcFile.exists()) {
                destFile.parentFile?.let { parent ->
                    if (!parent.exists()) parent.mkdirs()
                }
                srcFile.copyTo(destFile, overwrite = true)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

suspend fun Context.generateRoomDataMap(): Map<String, Any> =
    mutableMapOf(
        "PREFERENCE" to preferenceToJsonString(),
        "META" to EasyDiaryUtils.getExportMeta(),
        "ACTION_LOG" to actionLogRepository.getAllActionLogs(),
        "ALARM" to alarmRepository.getAllAlarms(),
        "D_DAY" to dDayRepository.getAllDDays(),
        "DIARY" to diaryRepository.getDiariesWithPhotos(),
        "TAGS" to tagRepository.getAllTags(),
        "DIARY_TAG_CROSS_REF" to tagRepository.getTagLinks(),
        // The symbols the user added (issue #352). Their pictures are files of `CustomSymbols/`, which the archive of
        // a full backup packs with the rest of the working directory; this key carries the rows that name them.
        CustomSymbolBackup.KEY to customSymbolRepository.getAllCustomSymbols(),
    )

/**
 * Writes the whole database export into the document behind [uri], chosen with the SAF picker.
 *
 * A null or blank [password] streams the plain single-entry archive as before; a password writes the same entry as an
 * AES-256 archive, so the file cannot be opened without it. The file name stays the caller's concern: it has to keep
 * `db_` and `.zip` so [classifyUriByExtension] still offers the backup as a restore candidate.
 */
suspend fun Context.exportRoomDataWithSAF(
    uri: Uri?,
    password: String? = null,
) {
    uri?.let {
        val roomDataMap = generateRoomDataMap()
        withContext(Dispatchers.IO) {
            val jsonString =
                GsonBuilder().setPrettyPrinting().create().toJson(roomDataMap)
            contentResolver.openOutputStream(uri)?.use { outputStream ->
                if (password.isNullOrEmpty()) {
                    java.util.zip.ZipOutputStream(outputStream).use { zos ->
                        val entryName = RoomConstants.EXPORT_JSON_FILE_ENTRY_NAME
                        val entry = java.util.zip.ZipEntry(entryName)
                        zos.putNextEntry(entry)
                        zos.write(jsonString.toByteArray(Charsets.UTF_8))
                        zos.closeEntry()
                    }
                } else {
                    ZipHelper.writeEncryptedEntry(
                        outputStream,
                        RoomConstants.EXPORT_JSON_FILE_ENTRY_NAME,
                        jsonString.toByteArray(Charsets.UTF_8),
                        password,
                    )
                }
            }
        }
    }
}

suspend fun Context.importRoomData(
    jsonString: String,
    isMergeData: Boolean,
) {
    // The import replaces the device's own data, so the notifications left by what it replaces are dismissed first.
    // This has to run before the notices below report the restored schedules (the missing exact-alarm permission and
    // a backup password this device cannot open): the restore screens clear notifications from `refreshApp()`, which
    // runs on the success callback after this returns, and a clear-all there wiped those notices as soon as they were
    // posted.
    (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()

    // 1. Convert to Map using Gson
    // Use TypeToken to preserve data types.
    val type =
        object :
            com.google.gson.reflect.TypeToken<Map<String, Any>>() {}.type
    val dataMap: Map<String, Any> =
        Gson().fromJson(jsonString, type)

    // 2. Convert each data to domain model list and save to DB
    // Note: When Gson converts numbers to Double or uses a generic map,
    // type casting errors may occur, so a process of converting to the exact model class is required.
    val gson = Gson()

    // Save ActionLog
    dataMap["ACTION_LOG"]?.let { it ->
        val json = gson.toJson(it)
        val list: List<ActionLog> =
            gson.fromJson(
                json,
                object :
                    com.google.gson.reflect.TypeToken<List<ActionLog>>() {}.type,
            )
        actionLogRepository.deleteAllActionLogs(true)
        actionLogRepository.insertAllActionLogs(list)
    }

    // Save Alarm
    dataMap["ALARM"]?.let {
        val json = gson.toJson(it)
        val list: List<Alarm> =
            gson.fromJson(
                json,
                object :
                    com.google.gson.reflect.TypeToken<List<Alarm>>() {}.type,
            )
        // The alarms of the data being replaced are still registered in AlarmManager, which keeps them
        // by alarmId in PendingIntent and not in the database. They are cancelled before the rows go,
        // so an alarm the backup does not hold (or holds as disabled) stops waking the app up, and a
        // restored alarm that reuses an id is scheduled once below. AlarmManager and PendingIntent may
        // be used from this background thread.
        //
        // The zip password of a schedule is stored sealed with a key of the device that saved it, and a Keystore key
        // never leaves the device: a row restored from another device - or from the platform backup after the
        // Keystore was reset - carries an envelope nothing here can open. It is dropped to null before the insert, and
        // with it the schedule is turned off: a run left on would write the archive in plain form, which is exactly
        // what the password the user set was there to prevent. Those schedules are reported after the insert, below,
        // so the user knows why one they expected to run is no longer on. A row that was already off only loses the
        // value. A value this device can open is kept as it is: storing its plaintext would only put the secret back
        // into the database, and a legacy plaintext is left alone so a schedule saved before the envelope keeps
        // running.
        val passwordCipher = AlarmBackupPasswordCipher()
        val turnedOffSchedules = list.filter { alarm -> passwordCipher.repairBackupPasswordForRestore(alarm) }
        alarmRepository.getAllAlarms().forEach { cancelAlarmClock(it) }
        alarmRepository.deleteAllAlarms()
        alarmRepository.insertAllAlarms(list)
        list.forEach { if (it.isEnabled) scheduleNextAlarm(it, false) }
        // The alarms of the replaced data are gone by now, so a device without the exact alarm permission holds the
        // restored schedules on their rows and nothing registered for any of them. Said here, because the import that
        // brought them back is the only place that knows they are expected to run from now on.
        if (!canScheduleExactAlarms() && list.any { it.isEnabled }) {
            openExactAlarmPermissionRequiredNotification(
                notificationId = NOTIFICATION_EXACT_ALARM_PERMISSION_ID_BASE,
                message = getString(R.string.schedule_exact_alarm_permission_restored_message),
            )
        }
        // The ids of the restored rows are assigned by the insert, so the notifications are numbered by their order in
        // the backup rather than by an alarm id that belongs to the device the backup came from.
        turnedOffSchedules.forEachIndexed { index, alarm ->
            openBackupPasswordUnreadableNotification(
                notificationId = NOTIFICATION_BACKUP_PASSWORD_UNREADABLE_ID_BASE + index,
                scheduleLabel = alarm.label,
                message = getString(R.string.schedule_backup_password_unreadable_restored_message),
            )
        }
    }

    // Save D-Day
    dataMap["D_DAY"]?.let {
        val json = gson.toJson(it)
        val list: List<DDay> =
            gson.fromJson(
                json,
                object :
                    com.google.gson.reflect.TypeToken<List<DDay>>() {}.type,
            )
        dDayRepository.deleteAllDDays()
        dDayRepository.insertAllDDays(list)
    }

    // Save Diary (including photos)
    dataMap["DIARY"]?.let {
        val json = gson.toJson(it)
        val list: List<Diary> =
            gson.fromJson(
                json,
                object :
                    com.google.gson.reflect.TypeToken<List<Diary>>() {}.type,
            )
        diaryRepository.deleteAllDiaries()
        diaryRepository.insertAllDiaries(list)
    }

    // Save Tags (issue #270). The restored entries replaced the previous ones, so their tags are cleared
    // together with them; a backup written before tags existed holds neither key and the tables stay empty.
    tagRepository.deleteAllTags()
    dataMap["TAGS"]?.let {
        val json = gson.toJson(it)
        val list: List<TagDomain> =
            gson.fromJson(
                json,
                object :
                    com.google.gson.reflect.TypeToken<List<TagDomain>>() {}.type,
            )
        tagRepository.addAllTags(list)
    }

    // Save the tag attachments of each diary. Restored after the diaries and the tags they point at.
    dataMap["DIARY_TAG_CROSS_REF"]?.let {
        val json = gson.toJson(it)
        val list: List<DiaryTagLinkDomain> =
            gson.fromJson(
                json,
                object :
                    com.google.gson.reflect.TypeToken<List<DiaryTagLinkDomain>>() {}.type,
            )
        tagRepository.addAllTagLinks(list)
    }

    dataMap["PREFERENCE"]?.let {
        val json = gson.toJson(it)
        jsonStringToPreference(json)
    }

    // Save the custom symbols (issue #352). Restored last, after the preferences, because the flag set below is one of
    // them: a backup must not put back the switch of a migration that would then add symbols to the table it just
    // restored.
    //
    // A file written before the table existed (database version 10 or earlier) carries no key, and neither does a file
    // whose key this version cannot read. The symbols of this device are not the answer to such a file: they are the
    // ones added since it was written, with names and pictures the file never held, and a number that means one picture
    // here means the photo at that position of the easter egg diary in the backup. So the table is cleared, the one-time
    // migration is put back to "not run", and it runs right away against the diaries that were just restored - the
    // table is then exactly the pictures the diaries of the file point at, without a restart or a data clear.
    when (val customSymbolRestore = CustomSymbolBackup.plan(gson, dataMap)) {
        is CustomSymbolRestore.Replace -> {
            customSymbolRepository.restoreCustomSymbols(customSymbolRestore.symbols)
            // The restored table is the whole truth for the symbols, so the one-time migration of the easter egg photos
            // must not add a row on the next launch: a symbol the user deleted before the backup was written would
            // otherwise come back from the photo that is still attached to the easter egg diary, and keeping the flag
            // also keeps the migrated sequences of the backup as they are.
            config.customSymbolMigrationDone = true
        }

        CustomSymbolRestore.Unchanged -> {
            // Empty, because a table of a restore is what the file holds: the rows here would name a picture this file
            // never had. The files stay on disk, as they do for a restored table - the migration below answers the
            // photos of the restored diary and copies them under their own names.
            customSymbolRepository.restoreCustomSymbols(emptyList())
            config.customSymbolMigrationDone = false
            // The photo of an easter egg diary is numbered by its position in that diary, so the migration of the
            // restored file reads the restored diary (and, for a diary row that is gone, the restored preference) and
            // not the state this device was in before the import.
            customSymbolRepository.migrateLegacyCustomSymbolsIfNeeded()
        }
    }
}

/**
 * Reads the database export of an archive that is already open as [inputStream].
 *
 * A null or blank [password] walks a plain archive with the standard reader, exactly as the import always has. A
 * password reads an AES-256 archive with zip4j's reader, which is the only one that can decode an encrypted entry
 * header. Returns null when the archive holds no [RoomConstants.EXPORT_JSON_FILE_ENTRY_NAME] entry, so the caller can
 * tell a missing entry apart from an empty one.
 */
private fun readRoomExportJson(
    inputStream: InputStream,
    password: String? = null,
): String? {
    val entryName = RoomConstants.EXPORT_JSON_FILE_ENTRY_NAME
    if (password.isNullOrEmpty()) {
        java.util.zip.ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == entryName) return zis.bufferedReader().readText()
                entry = zis.nextEntry
            }
        }
        return null
    }

    Zip4jInputStream(inputStream, password.toCharArray()).use { zis ->
        var entry = zis.getNextEntry()
        while (entry != null) {
            if (entry.fileName == entryName) return zis.bufferedReader().readText()
            entry = zis.getNextEntry()
        }
    }
    return null
}

/**
 * Imports the database export of the archive behind [uri].
 *
 * A null or blank [password] imports a plain archive as before. A password reads the same entry out of an encrypted
 * one; an archive without that entry is reported as a failure instead of a success that changed nothing, because an
 * encrypted backup always holds it.
 */
suspend fun Context.importRoomDataWithSAF(
    uri: Uri?,
    isMergeData: Boolean,
    successCallback: (String) -> Unit,
    failCallback: (String) -> Unit,
    password: String? = null,
) {
    uri?.let {
        try {
            withContext(Dispatchers.IO) {
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    val jsonString = readRoomExportJson(inputStream, password)
                    when {
                        jsonString != null -> importRoomData(jsonString, isMergeData)
                        !password.isNullOrEmpty() ->
                            throw IOException(getString(R.string.recovery_full_invalid_archive))
                    }
                }
            }
            withContext(Dispatchers.Main) {
                successCallback("Import completed.")
                // A restored language only reaches SharedPreferences, so it is handed over to AppCompat
                // here for the screens created from now on, the one the callback restarts into included.
                // The main thread is required: AppCompatDelegate recreates the attached activities.
                applyAppLanguage(config.settingAppLanguage)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            withContext(Dispatchers.Main) {
                failCallback("Error: ${e.message}")
            }
        }
    }
}

/**
 * Imports the database export of [file], which is what `Restore from internal storage` hands over.
 *
 * A null or blank [password] imports a plain archive as before. A password reads the same entry out of an encrypted
 * one; an archive without that entry is reported as a failure instead of a success that changed nothing, because an
 * encrypted backup always holds it.
 */
suspend fun Context.importRoomData(
    file: File,
    deleteImportedFile: Boolean,
    isMergeData: Boolean,
    successCallback: (String) -> Unit,
    failCallback: (String) -> Unit,
    password: String? = null,
) {
    try {
        withContext(Dispatchers.IO) {
            FileInputStream(file).use { inputStream ->
                val jsonString = readRoomExportJson(inputStream, password)
                when {
                    jsonString != null -> importRoomData(jsonString, isMergeData)
                    !password.isNullOrEmpty() -> throw IOException(getString(R.string.recovery_full_invalid_archive))
                }
            }
        }
        withContext(Dispatchers.Main) {
            successCallback("Import completed.")
            // A restored language only reaches SharedPreferences, so it is handed over to AppCompat
            // here for the screens created from now on, the one the callback restarts into included.
            // The main thread is required: AppCompatDelegate recreates the attached activities.
            applyAppLanguage(config.settingAppLanguage)
        }
    } catch (e: Exception) {
        e.printStackTrace()
        withContext(Dispatchers.Main) {
            failCallback("Error: ${e.message}")
        }
    }

    if (deleteImportedFile) deleteTemporaryRoomFile(file.absolutePath)
}

suspend fun Context.deleteTemporaryRoomFile(roomPath: String) {
    actionLogRepository.insertActionLog(
        ActionLogDomain(
            className = this::class.java.name,
            signature = "deleteTemporaryRoomFile",
            key = ActionLogKey.INFO,
            value = roomPath,
        ),
    )
    File(roomPath).delete()
}
