package me.blog.korn123.easydiary.presentation.dev.components

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.LifecycleCoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.blog.korn123.easydiary.BuildConfig
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.enums.Launcher
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.makeSnackBar
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.navigationBarHeight
import me.blog.korn123.easydiary.extensions.openFeelingSymbolDialog
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.startReviewFlow
import me.blog.korn123.easydiary.extensions.storedTimeFormat
import me.blog.korn123.easydiary.extensions.toast
import me.blog.korn123.easydiary.extensions.toggleLauncher
import me.blog.korn123.easydiary.extensions.updateStatusBarAppearance
import me.blog.korn123.easydiary.helper.ComposeConstants.HORIZONTAL_PADDING
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.helper.FONT_SIZE_SP_DEFAULT
import me.blog.korn123.easydiary.presentation.components.EasyDiaryOutlinedTextField
import me.blog.korn123.easydiary.presentation.dev.BaseDevViewModel
import me.blog.korn123.easydiary.presentation.dev.Demo1Activity
import me.blog.korn123.easydiary.presentation.dev.SelfDevelopmentRepoActivity
import me.blog.korn123.easydiary.presentation.dev.sample.SampleDiaryCatalog
import me.blog.korn123.easydiary.presentation.dev.sample.SampleDiaryLocale
import me.blog.korn123.easydiary.presentation.dev.sample.SampleDiarySeeder
import me.blog.korn123.easydiary.presentation.settings.components.AlarmCard
import me.blog.korn123.easydiary.presentation.settings.components.CategoryTitleCard
import me.blog.korn123.easydiary.presentation.settings.components.ScrollableCard
import me.blog.korn123.easydiary.presentation.settings.components.SimpleCard
import me.blog.korn123.easydiary.presentation.settings.components.SimpleCardWithImage
import me.blog.korn123.easydiary.presentation.settings.components.SwitchCard
import me.blog.korn123.easydiary.presentation.settings.components.SwitchCardWithImage
import me.blog.korn123.easydiary.presentation.settings.components.SymbolCard
import me.blog.korn123.easydiary.utils.BiometricUtils.Companion.startListeningBiometric
import me.blog.korn123.easydiary.utils.DateUtils
import java.net.HttpURLConnection
import java.net.URL
import kotlin.time.Duration.Companion.milliseconds
import me.blog.korn123.easydiary.presentation.main.DiaryMainActivity as PresentationDiaryMainActivity

@Composable
fun RefactoringBacklog(
    modifier: Modifier,
    maxItemsInEachRow: Int,
) {
    val currentContext = LocalContext.current
    val currentActivity = LocalActivity.current
    val search = DevSectionSearch(LocalDevSearchQuery.current, "Refactoring Backlog")
    val matchSelfDevelopment = search.matches("Self Development", "Self Development Repository")
    val matchMigDiaryMain = search.matches("Mig DiaryMain", "Migrated DiaryMain screen to Jetpack Compose")
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Refactoring Backlog", marginTop = 0)
    FlowRow(
        maxItemsInEachRow = maxItemsInEachRow,
        modifier = Modifier,
    ) {
        if (matchSelfDevelopment) {
            SimpleCard(
                "Self Development",
                "Self Development Repository",
                modifier = modifier,
            ) {
                TransitionHelper.startActivityWithTransition(
                    currentActivity,
                    Intent(currentContext, SelfDevelopmentRepoActivity::class.java),
                )
            }
        }
        if (matchMigDiaryMain) {
            SimpleCard(
                "Mig DiaryMain",
                "Migrated DiaryMain screen to Jetpack Compose",
                modifier = modifier,
            ) {
                TransitionHelper.startActivityWithTransition(
                    currentActivity,
                    Intent(currentContext, PresentationDiaryMainActivity::class.java),
                )
            }
        }
    }
}

/**
 * The `Sample Diary Data` card: writes the sample diaries the screenshots and screen recordings are taken with, and
 * removes the ones an earlier run wrote.
 *
 * The section is offered in the `lab` flavor only: the catalogs and sample photos are `lab` assets, and every other
 * flavor (`foss`, `gmsDev`, `gmsProd`) renders nothing here.
 *
 * The samples are ordinary entries of the database, so the list, the calendar, the dashboard cards and the charts
 * all show them the way they show a diary the user wrote. The seeder keeps the sequences of what it wrote, so the
 * `Delete` card removes exactly those entries and never a diary of the user: the confirm dialog says how many of
 * them are still saved before anything is touched. Every generation card asks for confirmation first, naming the
 * locale and the [SampleDiaryCatalog.ENTRY_COUNT] entries it is about to write, and an earlier run that is still
 * saved is offered as `Append` or `Replace` instead of quietly writing a second set. The sample D-Days and the sample
 * schedules (disabled, so they never fire or back up until the user switches one on) a run inserted are recorded and
 * removed the same way.
 */
@Composable
fun SampleDiaryData(
    modifier: Modifier,
    maxItemsInEachRow: Int,
    viewModel: BaseDevViewModel,
) {
    if (!BuildConfig.IS_LAB) return
    val currentContext = LocalContext.current
    val currentActivity = LocalActivity.current
    val coroutineScope = rememberCoroutineScope()
    val seeder = remember { SampleDiarySeeder(currentContext.applicationContext) }

    fun generate(
        locale: SampleDiaryLocale,
        replaceExisting: Boolean,
    ) {
        viewModel.loadingMessage = "Writing ${locale.assetName}..."
        viewModel.isLoading = true
        coroutineScope.launch {
            try {
                val seeded = withContext(Dispatchers.IO) { seeder.generate(locale, replaceExisting) }
                currentActivity?.makeToast(
                    buildString {
                        append("${seeded.inserted} sample diaries written from ${locale.assetName}")
                        append(", ${seeded.tagsCreated} tags created")
                        if (seeded.photosAttached > 0) append(", ${seeded.photosAttached} photos attached")
                        if (seeded.ddaysInserted > 0) append(", ${seeded.ddaysInserted} D-Days added")
                        if (seeded.schedulesInserted > 0) append(", ${seeded.schedulesInserted} schedules added")
                        if (seeded.removedBeforeGenerate > 0) append(", ${seeded.removedBeforeGenerate} replaced")
                        append(".")
                    },
                )
            } catch (e: CancellationException) {
                // The screen is gone; let the cancellation finish while the finally below clears the loading dim.
                throw e
            } catch (e: Exception) {
                currentActivity?.makeToast("Sample diaries failed: ${e.message}")
            } finally {
                // Runs even when the coroutine is cancelled, so the loading dim never stays over the console.
                withContext(NonCancellable) {
                    viewModel.isLoading = false
                    viewModel.loadingMessage = null
                }
            }
        }
    }

    fun requestGeneration(locale: SampleDiaryLocale) {
        coroutineScope.launch {
            val existing = runCatching { withContext(Dispatchers.IO) { seeder.recordedSampleCount() } }.getOrDefault(0)
            val existingDDays = runCatching { withContext(Dispatchers.IO) { seeder.recordedDDayCount() } }.getOrDefault(0)
            val existingSchedules = runCatching { withContext(Dispatchers.IO) { seeder.recordedAlarmCount() } }.getOrDefault(0)
            if (existing == 0 && existingDDays == 0 && existingSchedules == 0) {
                currentContext.showAlertDialog(
                    message =
                        "Write ${SampleDiaryCatalog.ENTRY_COUNT} ${locale.displayName} sample diaries, D-Days and schedules " +
                            "(assets/${locale.assetName})? They are saved like diaries you wrote and can be removed later " +
                            "with Delete Sample Diary.",
                    positiveListener = { _, _ -> generate(locale, replaceExisting = false) },
                    negativeListener = { _, _ -> },
                    dialogMode = DialogMode.WARNING,
                    cancelable = true,
                    paramTitle = "Sample Diary Data",
                    positiveButtonLabel = "Write",
                    negativeButtonLabel = "Cancel",
                )
                return@launch
            }
            currentContext.showAlertDialog(
                message =
                    buildString {
                        if (existing > 0) append("$existing sample diaries written by an earlier run are still saved. ")
                        if (existingDDays > 0) append("$existingDDays sample D-Days written by an earlier run are still saved. ")
                        if (existingSchedules > 0) append("$existingSchedules sample schedules written by an earlier run are still saved. ")
                        append(
                            "Appending writes ${SampleDiaryCatalog.ENTRY_COUNT} ${locale.displayName} sample diaries " +
                                "(assets/${locale.assetName}) beside them, replacing removes the earlier run first.",
                        )
                    },
                positiveListener = { _, _ -> generate(locale, replaceExisting = false) },
                negativeListener = { _, _ -> },
                neutralListener = { _, _ -> generate(locale, replaceExisting = true) },
                dialogMode = DialogMode.WARNING,
                cancelable = true,
                paramTitle = "Sample Diary Data",
                positiveButtonLabel = "Append",
                negativeButtonLabel = "Cancel",
                neutralButtonLabel = "Replace",
            )
        }
    }

    fun requestDeletion() {
        coroutineScope.launch {
            val existing = runCatching { withContext(Dispatchers.IO) { seeder.recordedSampleCount() } }.getOrDefault(0)
            val existingDDays = runCatching { withContext(Dispatchers.IO) { seeder.recordedDDayCount() } }.getOrDefault(0)
            val existingSchedules = runCatching { withContext(Dispatchers.IO) { seeder.recordedAlarmCount() } }.getOrDefault(0)
            if (existing == 0 && existingDDays == 0 && existingSchedules == 0) {
                currentActivity?.makeToast("There are no sample data saved by the dev console.")
                return@launch
            }
            currentContext.showAlertDialog(
                message =
                    buildString {
                        if (existing > 0) {
                            append("$existing sample diaries written by the dev console will be removed with the tags only they use and the sample photos it attached. ")
                        }
                        if (existingDDays > 0) append("$existingDDays sample D-Days written by the dev console will be removed as well. ")
                        if (existingSchedules > 0) append("$existingSchedules sample schedules written by the dev console will be removed as well. ")
                        append("Diaries, photos, D-Days and schedules you added are not touched.")
                    },
                positiveListener = { _, _ ->
                    viewModel.loadingMessage = "Removing sample diaries..."
                    viewModel.isLoading = true
                    coroutineScope.launch {
                        try {
                            val deleted = withContext(Dispatchers.IO) { seeder.deleteSamples() }
                            currentActivity?.makeToast(
                                buildString {
                                    append("${deleted.deletedDiaries} sample diaries removed")
                                    append(", ${deleted.removedTags} unused tags removed")
                                    if (deleted.removedPhotos > 0) append(", ${deleted.removedPhotos} photos removed")
                                    if (deleted.deletedDDays > 0) append(", ${deleted.deletedDDays} D-Days removed")
                                    if (deleted.deletedAlarms > 0) append(", ${deleted.deletedAlarms} schedules removed")
                                    if (deleted.keptTags > 0) append(", ${deleted.keptTags} tags kept because a diary still carries them")
                                    append(".")
                                },
                            )
                        } catch (e: CancellationException) {
                            // The screen is gone; let the cancellation finish while the finally below clears the dim.
                            throw e
                        } catch (e: Exception) {
                            currentActivity?.makeToast("Removing sample diaries failed: ${e.message}")
                        } finally {
                            // Runs even when the coroutine is cancelled, so the loading dim never stays over the console.
                            withContext(NonCancellable) {
                                viewModel.isLoading = false
                                viewModel.loadingMessage = null
                            }
                        }
                    }
                },
                negativeListener = { _, _ -> },
                dialogMode = DialogMode.WARNING,
                cancelable = true,
                paramTitle = "Sample Diary Data",
                positiveButtonLabel = "Delete",
                negativeButtonLabel = "Cancel",
            )
        }
    }

    val search = DevSectionSearch(LocalDevSearchQuery.current, "Sample Diary Data")
    val matchedLocales =
        SampleDiaryLocale.entries.filter { locale ->
            search.matches(
                "Sample Diary (${locale.shortName})",
                "Write ${SampleDiaryCatalog.ENTRY_COUNT} ${locale.displayName} sample diaries, D-Days and schedules (assets/${locale.assetName}) for screenshots.",
            )
        }
    val matchDeleteSampleDiary =
        search.matches(
            "Delete Sample Diary",
            "Remove only the diaries, D-Days, schedules and photos a sample run wrote, recorded when they were written.",
        )
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Sample Diary Data")
    FlowRow(
        modifier = Modifier,
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        matchedLocales.forEach { locale ->
            SimpleCard(
                "Sample Diary (${locale.shortName})",
                "Write ${SampleDiaryCatalog.ENTRY_COUNT} ${locale.displayName} sample diaries, D-Days and schedules (assets/${locale.assetName}) for screenshots.",
                modifier = modifier,
            ) {
                requestGeneration(locale)
            }
        }
        if (matchDeleteSampleDiary) {
            SimpleCard(
                "Delete Sample Diary",
                "Remove only the diaries, D-Days, schedules and photos a sample run wrote, recorded when they were written.",
                modifier = modifier,
            ) {
                requestDeletion()
            }
        }
    }
}

@Composable
fun Etc(
    modifier: Modifier,
    maxItemsInEachRow: Int,
    lifecycleScope: LifecycleCoroutineScope,
    actionLogHandler: () -> Unit,
    pickMediaLauncher: () -> Unit,
) {
    val currentContext = LocalContext.current
    val currentActivity = LocalActivity.current
    val search = DevSectionSearch(LocalDevSearchQuery.current, "Etc.")
    val matchStatusBarDark = search.matches("StatusBar", "Dark Icons")
    val matchStatusBarLight = search.matches("StatusBar", "Light Icons")
    val matchActionLog = search.matches("Action Log", "Open dialog about action log")
    val matchReviewFlow = search.matches("ReviewFlow", "Starts the review flow using com.google.android.play.core.review.ReviewManagerFactory.")
    val matchResetFontSize = search.matches("Reset Font Size")
    val matchCheckForceReleaseUrl =
        search.matches(
            "Check Force Release URL",
            "https://raw.githubusercontent.com/AAFactory/aafactory-commons/master/data/test.json",
        )
    val matchInAppBrowser = search.matches("InApp Browser", "CustomTabsIntent")
    val matchPickMultipleVisualMedia = search.matches("PickMultipleVisualMedia")
    val matchCheckNextAlarm = search.matches("Check Next Alarm")
    val matchNavigationBarHeight = search.matches("NavigationBar Height")
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Etc.")
    FlowRow(
        modifier = Modifier,
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        if (matchStatusBarDark) {
            SimpleCard(
                "StatusBar",
                "Dark Icons",
                modifier = modifier,
            ) { currentActivity?.updateStatusBarAppearance(android.graphics.Color.WHITE) }
        }
        if (matchStatusBarLight) {
            SimpleCard(
                "StatusBar",
                "Light Icons",
                modifier = modifier,
            ) { currentActivity?.updateStatusBarAppearance(android.graphics.Color.BLACK) }
        }
        if (matchActionLog) {
            SimpleCard(
                "Action Log",
                "Open dialog about action log",
                modifier = modifier,
            ) {
                actionLogHandler()
            }
        }
        if (matchReviewFlow) {
            SimpleCard(
                "ReviewFlow",
                "Starts the review flow using com.google.android.play.core.review.ReviewManagerFactory.",
                modifier = modifier,
            ) { currentActivity?.startReviewFlow() }
        }
        if (matchResetFontSize) {
            SimpleCard(
                "Reset Font Size",
                null,
                modifier = modifier,
            ) {
                currentContext.config.settingFontSizeSp = FONT_SIZE_SP_DEFAULT
                currentContext.makeToast("SP:${currentContext.config.settingFontSizeSp}")
            }
        }
        if (matchCheckForceReleaseUrl) {
            SimpleCard(
                "Check Force Release URL",
                "https://raw.githubusercontent.com/AAFactory/aafactory-commons/master/data/test.json",
                modifier = modifier,
            ) {
                lifecycleScope.launch(Dispatchers.IO) {
                    val url =
                        URL("https://raw.githubusercontent.com/AAFactory/aafactory-commons/master/data/test.json")
                    val httpConn = url.openConnection() as HttpURLConnection
                    val responseCode = httpConn.responseCode

                    withContext(Dispatchers.Main) {
                        currentContext.makeToast("Response Code: $responseCode")
                    }
                    if (responseCode == HttpURLConnection.HTTP_OK) {
                        val lines = httpConn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readLines() }
                        withContext(Dispatchers.Main) {
                            currentContext.makeToast(lines[0])
                        }
                    }
                    httpConn.disconnect()
                }
            }
        }
        if (matchInAppBrowser) {
            SimpleCard(
                "InApp Browser",
                "CustomTabsIntent.Builder().setUrlBarHidingEnabled(false).build().run {\n" +
                    "                        launchUrl(\n" +
                    "                            this@BaseDevActivity,\n" +
                    "                            Uri.parse(\"https://aafactory.github.io/\"),\n" +
                    "                        )           \n" +
                    "                    }",
                modifier = modifier,
            ) {
                CustomTabsIntent.Builder().setUrlBarHidingEnabled(false).build().run {
                    launchUrl(
                        currentContext,
                        "https://aafactory.github.io/".toUri(),
                    )
                }
            }
        }
        if (matchPickMultipleVisualMedia) {
            SimpleCard(
                "PickMultipleVisualMedia",
                null,
                modifier = modifier,
            ) {
                pickMediaLauncher()
            }
        }
        if (matchCheckNextAlarm) {
            SimpleCard(
                "Check Next Alarm",
                null,
                modifier = modifier,
            ) {
                val alarmManager = currentContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                alarmManager.run {
                    val alarmInfo = nextAlarmClock
                    alarmInfo?.let {
                        currentContext.makeToast(
                            "Next: ${
                                DateUtils.getDateTimeStringFromTimeMillis(
                                    alarmInfo.triggerTime,
                                    timeFormatMode = currentContext.storedTimeFormat(),
                                )
                            }",
                        )
                    } ?: currentContext.makeToast("Next schedule does not exist.")
                }
            }
        }
        if (matchNavigationBarHeight) {
            SimpleCard(
                "NavigationBar Height",
                null,
                modifier = modifier,
            ) {
                currentContext.makeToast("${currentActivity?.navigationBarHeight() ?: 0}")
            }
        }
    }
}

@Composable
fun ExportRealmToJson(
    modifier: Modifier,
    maxItemsInEachRow: Int,
    diaryViewModel: me.blog.korn123.easydiary.presentation.diary.DiaryViewModel,
    lifecycleScope: LifecycleCoroutineScope,
    onExportDiary: () -> Unit,
    onExportDiaryBySymbol: (Int) -> Unit,
    onExportAlarm: () -> Unit,
    onExportActionLog: () -> Unit,
    onExportDDay: () -> Unit,
) {
    val currentActivity = LocalActivity.current
    val search = DevSectionSearch(LocalDevSearchQuery.current, "Export Database To Json")
    val matchExportDiary =
        search.matches(
            "export diary data",
            "Export diary data to external storage using SAF in domain model json format.",
        )
    val matchExportDiaryBySymbol =
        search.matches(
            "export diary by symbol",
            "Export diary data filtered by the specified symbolSequence condition.",
        )
    val matchExportAlarm =
        search.matches(
            "export alarm data",
            "Export alarm data to external storage using SAF in domain model json format.",
        )
    val matchExportActionLog =
        search.matches(
            "export action log data",
            "Export action log data to external storage using SAF in domain model json format.",
        )
    val matchExportDDay =
        search.matches(
            "export d-day data",
            "Export d-day data to external storage using SAF in domain model json format.",
        )
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Export Database To Json")
    var symbolSequenceInput by remember { mutableStateOf("0") }
    if (matchExportDiaryBySymbol) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(HORIZONTAL_PADDING.dp, 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The app's shared outlined field (EasyDiaryOutlinedTextField). The floating label rides on the top
            // border, so the labelled field keeps the 56dp minimum height and follows the global font size and family.
            EasyDiaryOutlinedTextField(
                value = symbolSequenceInput,
                onValueChange = { symbolSequenceInput = it },
                label = "Symbol Sequence",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp),
            )
            IconButton(
                onClick = {
                    lifecycleScope.launch {
                        currentActivity?.openFeelingSymbolDialog(
                            "Select Symbol Sequence",
                            selectedSymbolSequence = symbolSequenceInput.toIntOrNull() ?: 0,
                            diaryViewModel.getSymbolUsedCountMap(true),
                        ) { selectedSequence: Int ->
                            symbolSequenceInput = selectedSequence.toString()
                        }
                    }
                },
                modifier = Modifier.padding(start = 4.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_select_symbol),
                    contentDescription = "Select Symbol",
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
    FlowRow(
        modifier = Modifier,
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        if (matchExportDiary) {
            SimpleCard(
                "export diary data",
                "Export diary data to external storage using SAF in domain model json format.",
                modifier = modifier,
            ) {
                onExportDiary()
            }
        }
        if (matchExportDiaryBySymbol) {
            SimpleCard(
                "export diary by symbol",
                "Export diary data filtered by the specified symbolSequence condition.",
                modifier = modifier,
            ) {
                val seq = symbolSequenceInput.toIntOrNull() ?: 0
                onExportDiaryBySymbol(seq)
            }
        }
        if (matchExportAlarm) {
            SimpleCard(
                "export alarm data",
                "Export alarm data to external storage using SAF in domain model json format.",
                modifier = modifier,
            ) {
                onExportAlarm()
            }
        }
        if (matchExportActionLog) {
            SimpleCard(
                "export action log data",
                "Export action log data to external storage using SAF in domain model json format.",
                modifier = modifier,
            ) {
                onExportActionLog()
            }
        }
        if (matchExportDDay) {
            SimpleCard(
                "export d-day data",
                "Export d-day data to external storage using SAF in domain model json format.",
                modifier = modifier,
            ) {
                onExportDDay()
            }
        }
    }
}

@Composable
fun DevModeSettings(
    modifier: Modifier,
    maxItemsInEachRow: Int,
    viewModel: BaseDevViewModel,
) {
    val search = DevSectionSearch(LocalDevSearchQuery.current, "DevMode Settings")
    val matchDisplayDiarySequence =
        search.matches(
            "Display Diary Sequence",
            "Turning this option on will display the diary's sequence information.",
        )
    val matchDisplayAlarmSequence =
        search.matches(
            "Display Alarm Sequence",
            "Turning this option on will display the alarm sequence information.",
        )
    val matchDisplayTreeStatus =
        search.matches(
            "Display Tree Status",
            "Turning this option on allows you to see the status information of the tree component.",
        )
    val matchWeight =
        search.matches(
            "Weight",
            "Turning this option on activates the unofficial Weight Chart on the dashboard.",
        )
    val matchDisplayTemporaryDiary =
        search.matches(
            "Display Temporary Diary",
            "Turning this option on includes temporary diaries in the list for lookup.",
        )
    val matchFontPreviewEmoji =
        search.matches(
            "Font Preview Emoji",
            "Turning this option on displays emojis together in the Font Preview Dialog.",
        )
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "DevMode Settings")
    FlowRow(
        modifier = Modifier,
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        if (matchDisplayDiarySequence) {
            SwitchCard(
                "Display Diary Sequence",
                "Turning this option on will display the diary's sequence information.",
                modifier = modifier,
                viewModel.enableDebugOptionVisibleDiarySequence,
            ) {
                viewModel.toggleDebugOptionVisibleDiarySequence()
            }
        }

        if (matchDisplayAlarmSequence) {
            SwitchCard(
                "Display Alarm Sequence",
                "Turning this option on will display the alarm sequence information.",
                modifier = modifier,
                viewModel.enableDebugOptionVisibleAlarmSequence,
            ) {
                viewModel.toggleDebugOptionVisibleAlarmSequence()
            }
        }

        if (matchDisplayTreeStatus) {
            SwitchCard(
                "Display Tree Status",
                "Turning this option on allows you to see the status information of the tree component.",
                modifier = modifier,
                viewModel.enableDebugOptionVisibleTreeStatus,
            ) {
                viewModel.toggleDebugOptionVisibleTreeStatus()
            }
        }

        if (matchWeight) {
            SwitchCard(
                "Weight",
                "Turning this option on activates the unofficial Weight Chart on the dashboard.",
                modifier = modifier,
                viewModel.enableDebugOptionVisibleChartWeight,
            ) {
                viewModel.toggleDebugOptionVisibleChartWeight()
            }
        }

        if (matchDisplayTemporaryDiary) {
            SwitchCard(
                title = "Display Temporary Diary",
                description = "Turning this option on includes temporary diaries in the list for lookup.",
                modifier = modifier,
                isOn = viewModel.enableDebugOptionVisibleTemporaryDiary,
            ) {
                viewModel.toggleDebugOptionVisibleTemporaryDiary()
            }
        }

        if (matchFontPreviewEmoji) {
            SwitchCard(
                title = "Font Preview Emoji",
                description = "Turning this option on displays emojis together in the Font Preview Dialog.",
                modifier = modifier,
                isOn = viewModel.enableDebugOptionVisibleFontPreviewEmoji,
            ) {
                viewModel.toggleDebugOptionVisibleFontPreviewEmoji()
            }
        }
    }
}

@Composable
fun ComposeDemo(
    modifier: Modifier,
    maxItemsInEachRow: Int,
    viewModel: BaseDevViewModel,
) {
    val currentContext = LocalContext.current
    val currentActivity = LocalActivity.current
    val search = DevSectionSearch(LocalDevSearchQuery.current, "ComposeDemo")
    val matchAlarmCard = search.matches("Alarm", "Google Calendar sync", "Mon, Tue, Wed, Thu, Fri")
    val matchSwitchCardWithImage = search.matches("SwitchCardWithImage", "Description...")
    val matchSimpleCardWithImage = search.matches("SimpleCardWithImage", "Description...")
    val matchSymbolCard = search.matches("SymbolCard", "Symbol", viewModel.symbol.toString())
    val matchScrollBehavior =
        search.matches(
            "scrollBehavior & contentPadding & contentWindowInsets",
            "contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)",
        )
    val matchEnableEdgeToEdge =
        search.matches(
            "enableEdgeToEdge",
            "contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)",
        )
    val matchFastScrollSimpleCard =
        search.matches(
            "FastScroll + LazyColumn + SimpleCard",
            "contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical)",
        )
    val matchFastScrollLegacyDiaryItemCard =
        search.matches(
            "FastScroll + LazyColumn + LegacyDiaryItemCard",
            "contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical)",
        )
    val matchFullSizeFastScroll =
        search.matches(
            "Full Size FastScroll + LazyColumn + LegacyDiaryItemCard",
            "contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)",
        )
    val matchLargeTopAppBar =
        search.matches(
            "LargeTopAppBar & scrollBehavior",
            "LargeTopAppBar + exitUntilCollapsedScrollBehavior",
        )
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "ComposeDemo")
    if (matchAlarmCard) {
        AlarmCard(
            alarmTime = 7 * 60,
            alarmDays = "Mon, Tue, Wed, Thu, Fri",
            alarmDescription = "Google Calendar sync",
            modifier = Modifier,
            isOn = true,
            checkedChangeCallback = {},
        ) {}
    }
    FlowRow(
        modifier = Modifier,
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        if (matchSwitchCardWithImage) {
            SwitchCardWithImage(
                title = "SwitchCardWithImage",
                description = "Description...",
                modifier = modifier,
                isOn = true,
                imageResourceId = R.drawable.ic_select_symbol,
            ) {}
        }
        if (matchSimpleCardWithImage) {
            SimpleCardWithImage(
                title = "SimpleCardWithImage",
                description = "Description...",
                modifier = modifier,
                imageResourceId = R.drawable.ic_select_symbol,
            ) {}
        }
        if (matchSymbolCard) {
            SymbolCard(
                modifier = modifier,
                viewModel,
            ) {
                viewModel.plus()
            }
        }
        if (matchScrollBehavior) {
            SimpleCard(
                "scrollBehavior & contentPadding & contentWindowInsets",
                "contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)",
                modifier = modifier,
            ) {
                TransitionHelper.startActivityWithTransition(
                    currentActivity,
                    Intent(currentContext, Demo1Activity::class.java).apply {
                        putExtra("mode", 1)
                    },
                )
            }
        }
        if (matchEnableEdgeToEdge) {
            SimpleCard(
                "enableEdgeToEdge",
                "contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)",
                modifier = modifier,
            ) {
                TransitionHelper.startActivityWithTransition(
                    currentActivity,
                    Intent(currentContext, Demo1Activity::class.java).apply {
                        putExtra("mode", 2)
                    },
                )
            }
        }
        if (matchFastScrollSimpleCard) {
            SimpleCard(
                "FastScroll + LazyColumn + SimpleCard",
                "contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical)",
                modifier = modifier,
            ) {
                TransitionHelper.startActivityWithTransition(
                    currentActivity,
                    Intent(currentContext, Demo1Activity::class.java).apply {
                        putExtra("mode", 4)
                    },
                )
            }
        }
        if (matchFastScrollLegacyDiaryItemCard) {
            SimpleCard(
                "FastScroll + LazyColumn + LegacyDiaryItemCard",
                "contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical)",
                modifier = modifier,
            ) {
                TransitionHelper.startActivityWithTransition(
                    currentActivity,
                    Intent(currentContext, Demo1Activity::class.java).apply {
                        putExtra("mode", 5)
                    },
                )
            }
        }
        if (matchFullSizeFastScroll) {
            SimpleCard(
                "Full Size FastScroll + LazyColumn + LegacyDiaryItemCard",
                "contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)",
                modifier = modifier,
            ) {
                TransitionHelper.startActivityWithTransition(
                    currentActivity,
                    Intent(currentContext, Demo1Activity::class.java).apply {
                        putExtra("mode", 6)
                    },
                )
            }
        }
        if (matchLargeTopAppBar) {
            SimpleCard(
                "LargeTopAppBar & scrollBehavior",
                "LargeTopAppBar + exitUntilCollapsedScrollBehavior",
                modifier = modifier,
            ) {
                TransitionHelper.startActivityWithTransition(
                    currentActivity,
                    Intent(currentContext, Demo1Activity::class.java).apply {
                        putExtra("mode", 7)
                    },
                )
            }
        }
    }
}

@Composable
fun Notification(
    modifier: Modifier,
    maxItemsInEachRow: Int,
    onCreateBasicNotification: () -> Unit,
    onCreateBitmapNotification: () -> Unit,
    onCreateCustomNotification: () -> Unit,
    onCreateBigTextNotification: () -> Unit,
    onOpenOverDueNotification: () -> Unit,
    onCancelAllNotifications: () -> Unit,
) {
    val search = DevSectionSearch(LocalDevSearchQuery.current, "Notification")
    val matchNotification01 = search.matches("Notification-01", "Basic")
    val matchNotification02 = search.matches("Notification-02", "Basic(Bitmap Icon)")
    val matchNotification03 = search.matches("Notification-03", "CustomContentView")
    val matchNotification04 = search.matches("Notification-04", "BigTextStyle")
    val matchNotification05OverDue = search.matches("Notification-05", "Over-Due")
    val matchNotification05CancelAll = search.matches("Notification-05", "Cancel All Notification")
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Notification")
    FlowRow(
        modifier = Modifier,
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        if (matchNotification01) {
            SimpleCard(
                "Notification-01",
                "Basic",
                modifier = modifier,
            ) {
                onCreateBasicNotification()
            }
        }
        if (matchNotification02) {
            SimpleCard(
                "Notification-02",
                "Basic(Bitmap Icon)",
                modifier = modifier,
            ) {
                onCreateBitmapNotification()
            }
        }
        if (matchNotification03) {
            SimpleCard(
                "Notification-03",
                "CustomContentView",
                modifier = modifier,
            ) {
                onCreateCustomNotification()
            }
        }
        if (matchNotification04) {
            SimpleCard(
                "Notification-04",
                "BigTextStyle",
                modifier = modifier,
            ) {
                onCreateBigTextNotification()
            }
        }
        if (matchNotification05OverDue) {
            SimpleCard(
                "Notification-05",
                "Over-Due",
                modifier = modifier,
            ) {
                onOpenOverDueNotification()
            }
        }
        if (matchNotification05CancelAll) {
            SimpleCard(
                "Notification-05",
                "Cancel All Notification",
                modifier = modifier,
            ) {
                onCancelAllNotifications()
            }
        }
    }
}

@Composable
fun LocationManager(
    modifier: Modifier,
    maxItemsInEachRow: Int,
    viewModel: BaseDevViewModel,
    onUpdateLocation: () -> Unit,
    onUpdateGps: () -> Unit,
    onUpdateNetwork: () -> Unit,
) {
    val search = DevSectionSearch(LocalDevSearchQuery.current, "Location Manager")
    val matchLocationInfo = search.matches("Location Info", viewModel.locationInfo)
    val matchToastMessage = search.matches("Toast Message", "Location Toast")
    val matchLastLocation = search.matches("Location Manager", "Last-Location")
    val matchUpdateGps = search.matches("Location Manager", "Update-GPS")
    val matchUpdateNetwork = search.matches("Location Manager", "Update-Network")
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Location Manager")
    if (matchLocationInfo) {
        SimpleCard(
            "Location Info",
            viewModel.locationInfo,
            modifier = Modifier.fillMaxWidth(),
        ) {}
    }
    FlowRow(
        modifier = Modifier,
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        if (matchToastMessage) {
            SwitchCard(
                "Toast Message",
                "Location Toast",
                modifier,
                viewModel.enableDebugOptionToastLocation,
            ) {
                viewModel.toggleDebugOptionToastLocation()
            }
        }
        if (matchLastLocation) {
            SimpleCard(
                "Location Manager",
                "Last-Location",
                modifier = modifier,
            ) { onUpdateLocation() }
        }
        if (matchUpdateGps) {
            SimpleCard(
                "Location Manager",
                "Update-GPS",
                modifier = modifier,
            ) {
                onUpdateGps()
            }
        }
        if (matchUpdateNetwork) {
            SimpleCard(
                "Location Manager",
                "Update-Network",
                modifier = modifier,
            ) {
                onUpdateNetwork()
            }
        }
    }
}

@Composable
fun AlertDialog(
    modifier: Modifier,
    maxItemsInEachRow: Int,
) {
    val currentContext = LocalContext.current
    val currentActivity = LocalActivity.current
    val search = DevSectionSearch(LocalDevSearchQuery.current, "Alert Dialog")
    val matchDialogDefault = search.matches("Dialog", "Notification (DEFAULT)")
    val matchDialogInfo = search.matches("Dialog", "Notification (INFO)")
    val matchDialogWarning = search.matches("Dialog", "Notification (WARNING)")
    val matchDialogError = search.matches("Dialog", "Notification (ERROR)")
    val matchDialogSetting = search.matches("Dialog", "Notification (SETTING)")
    val matchConfirmationInfo = search.matches("Dialog", "Confirmation (INFO)")
    val matchSnackbar = search.matches("Snackbar", "Message (SHORT)")
    val matchToast = search.matches("Toast", "Message (SHORT)")
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Alert Dialog")
    FlowRow(
        modifier = Modifier,
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        if (matchDialogDefault) {
            SimpleCard(
                "Dialog",
                "Notification (DEFAULT)",
                modifier = modifier,
            ) { currentContext.showAlertDialog("message", null, null, DialogMode.DEFAULT, false) }
        }
        if (matchDialogInfo) {
            SimpleCard(
                "Dialog",
                "Notification (INFO)",
                modifier = modifier,
            ) { currentContext.showAlertDialog("message", null, null, DialogMode.INFO, false) }
        }
        if (matchDialogWarning) {
            SimpleCard(
                "Dialog",
                "Notification (WARNING)",
                modifier = modifier,
            ) { currentContext.showAlertDialog("message", null, null, DialogMode.WARNING, false) }
        }
        if (matchDialogError) {
            SimpleCard(
                "Dialog",
                "Notification (ERROR)",
                modifier = modifier,
            ) { currentContext.showAlertDialog("message", null, null, DialogMode.ERROR, false) }
        }
        if (matchDialogSetting) {
            SimpleCard(
                "Dialog",
                "Notification (SETTING)",
                modifier = modifier,
            ) { currentContext.showAlertDialog("message", null, null, DialogMode.SETTING, false) }
        }
        if (matchConfirmationInfo) {
            SimpleCard(
                "Dialog",
                "Confirmation (INFO)",
                modifier = modifier,
            ) { currentContext.showAlertDialog("message", null, { _, _ -> }, DialogMode.INFO) }
        }
        if (matchSnackbar) {
            SimpleCard(
                "Snackbar",
                "Message (SHORT)",
                modifier = modifier,
            ) { currentActivity?.makeSnackBar("message") }
        }
        if (matchToast) {
            SimpleCard(
                "Toast",
                "Message (SHORT)",
                modifier = modifier,
            ) { currentActivity?.toast("message") }
        }
    }
}

@Composable
fun DebugToast(
    modifier: Modifier,
    maxItemsInEachRow: Int,
) {
    val currentContext = LocalContext.current
    val search = DevSectionSearch(LocalDevSearchQuery.current, "Debug Toast")
    val matchAttachedPhotoToast = search.matches("Attached Photo Toast")
    val matchNotificationInfo = search.matches("Notification Info")
    val matchReviewFlowInfo = search.matches("ReviewFlow Info")
    val matchPhotoHighlightUpdateTime = search.matches("Photo-Highlight Update Time")
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Debug Toast")
    FlowRow(
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        var enableDebugOptionToastAttachedPhoto by remember {
            mutableStateOf(
                currentContext.config.enableDebugOptionToastAttachedPhoto,
            )
        }
        if (matchAttachedPhotoToast) {
            SwitchCard(
                "Attached Photo Toast",
                null,
                modifier,
                enableDebugOptionToastAttachedPhoto,
            ) {
                enableDebugOptionToastAttachedPhoto = enableDebugOptionToastAttachedPhoto.not()
                currentContext.config.enableDebugOptionToastAttachedPhoto = enableDebugOptionToastAttachedPhoto
            }
        }
        var enableDebugOptionToastNotificationInfo by remember {
            mutableStateOf(
                currentContext.config.enableDebugOptionToastNotificationInfo,
            )
        }
        if (matchNotificationInfo) {
            SwitchCard(
                "Notification Info",
                null,
                modifier,
                enableDebugOptionToastNotificationInfo,
            ) {
                enableDebugOptionToastNotificationInfo =
                    enableDebugOptionToastNotificationInfo.not()
                currentContext.config.enableDebugOptionToastNotificationInfo =
                    enableDebugOptionToastNotificationInfo
            }
        }
        var enableDebugOptionToastReviewFlowInfo by remember {
            mutableStateOf(
                currentContext.config.enableDebugOptionToastReviewFlowInfo,
            )
        }
        if (matchReviewFlowInfo) {
            SwitchCard(
                "ReviewFlow Info",
                null,
                modifier,
                enableDebugOptionToastReviewFlowInfo,
            ) {
                enableDebugOptionToastReviewFlowInfo = enableDebugOptionToastReviewFlowInfo.not()
                currentContext.config.enableDebugOptionToastReviewFlowInfo = enableDebugOptionToastReviewFlowInfo
            }
        }
        var enableDebugOptionToastPhotoHighlightUpdateTime by remember {
            mutableStateOf(
                currentContext.config.enableDebugOptionToastPhotoHighlightUpdateTime,
            )
        }
        if (matchPhotoHighlightUpdateTime) {
            SwitchCard(
                "Photo-Highlight Update Time",
                null,
                modifier,
                enableDebugOptionToastPhotoHighlightUpdateTime,
            ) {
                enableDebugOptionToastPhotoHighlightUpdateTime =
                    enableDebugOptionToastPhotoHighlightUpdateTime.not()
                currentContext.config.enableDebugOptionToastPhotoHighlightUpdateTime =
                    enableDebugOptionToastPhotoHighlightUpdateTime
            }
        }
    }
}

@Composable
fun CustomLauncher(
    modifier: Modifier,
    maxItemsInEachRow: Int,
) {
    val currentContext = LocalContext.current
    val search = DevSectionSearch(LocalDevSearchQuery.current, "Custom Launcher")
    val matchEasyDiaryLauncher = search.matches("EasyDiary Launcher", "Basic launcher icon")
    val matchDarkLauncher = search.matches("Dark Launcher", "Dark theme launcher icon")
    val matchGreenLauncher = search.matches("Green Launcher", "Green theme launcher icon")
    val matchBrownLauncher = search.matches("Brown Launcher", "Brown theme launcher icon")
    val matchDebugLauncher = search.matches("Debug Launcher", "Debug launcher icon")
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Custom Launcher", marginTop = 0)
    FlowRow(
        maxItemsInEachRow = maxItemsInEachRow,
        modifier = Modifier,
    ) {
        if (matchEasyDiaryLauncher) {
            SimpleCardWithImage(
                "EasyDiary Launcher",
                description = "Basic launcher icon",
                modifier = modifier,
                imageResourceId = R.drawable.ic_launcher_round,
            ) { currentContext.toggleLauncher(Launcher.EASY_DIARY) }
        }

        if (matchDarkLauncher) {
            SimpleCardWithImage(
                "Dark Launcher",
                "Dark theme launcher icon",
                modifier = modifier,
                imageResourceId = R.drawable.ic_launcher_dark_round,
            ) { currentContext.toggleLauncher(Launcher.DARK) }
        }
        if (matchGreenLauncher) {
            SimpleCardWithImage(
                "Green Launcher",
                "Green theme launcher icon",
                modifier = modifier,
                imageResourceId = R.drawable.ic_launcher_green_round,
            ) { currentContext.toggleLauncher(Launcher.GREEN) }
        }
        if (matchBrownLauncher) {
            SimpleCardWithImage(
                "Brown Launcher",
                "Brown theme launcher icon",
                modifier = modifier,
                imageResourceId = R.drawable.ic_launcher_brown_round,
            ) { currentContext.toggleLauncher(Launcher.BROWN) }
        }
        if (matchDebugLauncher) {
            SimpleCardWithImage(
                "Debug Launcher",
                "Debug launcher icon",
                modifier = modifier,
                imageResourceId = R.drawable.ic_launcher_debug_round,
            ) { currentContext.toggleLauncher(Launcher.DEBUG) }
        }
    }
}

@Composable
fun Coroutine(
    modifier: Modifier,
    maxItemsInEachRow: Int,
    viewModel: BaseDevViewModel,
    lifecycleScope: LifecycleCoroutineScope,
    coroutineJobRef: Job?,
    onJobChanged: (Job?) -> Unit,
) {
    val search = DevSectionSearch(LocalDevSearchQuery.current, "Coroutine")
    val matchCoroutineInfo = search.matches("Coroutine Info")
    val matchT1Start =
        search.matches(
            "[T1] Start",
            "References Thread.currentThread().name every 0.5 seconds with Dispatchers.Default Scope and then updates the result in Dispatchers.Main Scope.",
        )
    val matchT1Stop = search.matches("[T1] Stop", "Cancels the Coroutine Job.")
    val matchT1JobStatus = search.matches("[T1] Job Status", "Checks the status of the Coroutine Job.")
    val matchT2Multiple = search.matches("[T2] Multiple", "Executes 3 Coroutines without waiting.")
    val matchT3CoroutineScope = search.matches("[T3] CoroutineScope Sync or Async", "Outputs logs before and after the CoroutineScope.")
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Coroutine")
    val state = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    fun updateConsole(
        message: String,
        tag: String = Thread.currentThread().name,
    ) {
        viewModel.coroutine1Console =
            viewModel.coroutine1Console + "$tag: $message\n"
        coroutineScope.launch {
            state.animateScrollBy(Float.MAX_VALUE)
        }
    }
    if (matchCoroutineInfo) {
        ScrollableCard(
            "Coroutine Info",
            viewModel.coroutine1Console,
            Modifier
                .fillMaxWidth(),
            state,
        )
    }
    FlowRow(
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        if (matchT1Start) {
            SimpleCard(
                title = "[T1] Start",
                description = "References Thread.currentThread().name every 0.5 seconds with Dispatchers.Default Scope and then updates the result in Dispatchers.Main Scope.",
                modifier = modifier,
            ) {
                if (coroutineJobRef?.isActive == true) {
                    updateConsole("Job has already started.")
                } else {
                    val newJob =
                        lifecycleScope.launch(Dispatchers.Default) {
                            for (i in 1..50) {
                                if (isActive) {
                                    val currentThreadName = Thread.currentThread().name
                                    withContext(Dispatchers.Main) {
                                        updateConsole(
                                            i.toString(),
                                            currentThreadName,
                                        )
                                    }
                                    delay(500.milliseconds)
                                }
                            }
                        }
                    onJobChanged(newJob)
                }
            }
        }
        if (matchT1Stop) {
            SimpleCard(
                title = "[T1] Stop",
                description = "Cancels the Coroutine Job.",
                modifier = modifier,
            ) {
                if (coroutineJobRef?.isActive == true) {
                    lifecycleScope.launch {
                        coroutineJobRef.cancelAndJoin()
                        onJobChanged(null)
                    }
                } else {
                    updateConsole("The job has been canceled")
                }
            }
        }
        if (matchT1JobStatus) {
            SimpleCard(
                title = "[T1] Job Status",
                description = "Checks the status of the Coroutine Job.",
                null,
                modifier = modifier,
            ) {
                coroutineJobRef?.let {
                    updateConsole(if (it.isActive) "On" else "Off")
                } ?: updateConsole("Coroutine is not initialized.")
            }
        }
        if (matchT2Multiple) {
            SimpleCard(
                title = "[T2] Multiple",
                description = "Executes 3 Coroutines without waiting.",
                modifier = modifier,
            ) {
                repeat(3) {
                    lifecycleScope.launch(Dispatchers.IO) {
                        for (i in 1..10) {
                            val currentThreadName = Thread.currentThread().name
                            withContext(Dispatchers.Main) {
                                updateConsole(i.toString(), currentThreadName)
                            }
                            delay(100.milliseconds)
                        }
                    }
                }
            }
        }
        if (matchT3CoroutineScope) {
            SimpleCard(
                "[T3] CoroutineScope Sync or Async",
                "Outputs logs before and after the CoroutineScope.",
                modifier = modifier,
            ) {
                updateConsole("scope before launch")
                lifecycleScope.launch {
                    updateConsole("inner scope before delay")
                    delay(2000.milliseconds)
                    updateConsole("inner scope after delay")
                }
                updateConsole("scope after launch")
            }
        }
    }
}

@Composable
fun FingerPrint(
    modifier: Modifier,
    maxItemsInEachRow: Int,
) {
    val currentActivity = LocalActivity.current
    val search = DevSectionSearch(LocalDevSearchQuery.current, "Finger Print")
    val matchStartListeningBiometric =
        search.matches(
            "StartListeningBiometric",
            "Shows the biometric prompt to the user. The prompt survives lifecycle changes by default. To cancel authentication and dismiss the prompt, use cancelAuthentication().",
        )
    if (!search.hasVisibleCard) return

    CategoryTitleCard(title = "Finger Print")
    FlowRow(
        maxItemsInEachRow = maxItemsInEachRow,
    ) {
        if (matchStartListeningBiometric) {
            SimpleCard(
                "StartListeningBiometric",
                "Shows the biometric prompt to the user. The prompt survives lifecycle changes by default. To cancel authentication and dismiss the prompt, use cancelAuthentication().",
                modifier = modifier,
            ) { (currentActivity as? AppCompatActivity)?.let { startListeningBiometric(it) } }
        }
    }
}
