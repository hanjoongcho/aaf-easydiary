package me.blog.korn123.easydiary.presentation.dev

import android.app.NotificationManager
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.BuildConfig
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.ActionLog
import me.blog.korn123.easydiary.enums.ExportOption
import me.blog.korn123.easydiary.extensions.actionLogRepository
import me.blog.korn123.easydiary.extensions.applyFullScreenStatusBarTheme
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.openOverDueNotification
import me.blog.korn123.easydiary.extensions.updateNavigationBarAppearance
import me.blog.korn123.easydiary.presentation.components.LoadingScreen
import me.blog.korn123.easydiary.presentation.dev.components.*
import me.blog.korn123.easydiary.presentation.settings.components.CardContainer
import me.blog.korn123.easydiary.presentation.theme.AppTheme

class DevActivity : BaseDevActivity() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/

    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val viewModel: BaseDevViewModel by viewModels()

        // This handles the status bar and nav bar automatically
        // Android 15 now enforces edge-to-edge by default.
        // Manually setting Color.Black or Color.
        // Transparent can lead to inconsistent behavior across different OS versions (like the "scrim" appearing on older versions).
        enableEdgeToEdge()

        binding.composeView.setContent {
            AppTheme {
                // The fixed search header fills the status bar area with the primary color, so the status bar icons
                // follow that color (white on a dark primary color) instead of the screen background.
                applyFullScreenStatusBarTheme(config.primaryColor)
                updateNavigationBarAppearance()

                val configuration = LocalConfiguration.current
                val maxItemsInEachRow = if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT) 2 else 3
                val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                var devSearchQuery by rememberSaveable { mutableStateOf("") }
                var actionLogs by remember { mutableStateOf<List<ActionLog>?>(null) }
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // The search header sits outside the scroll, full-bleed behind the status bar: the primary
                        // color band tops the screen and the Build Info card is the first item below it.
                        DevSearchHeader(
                            query = devSearchQuery,
                            onQueryChange = { devSearchQuery = it },
                        )
                        CompositionLocalProvider(LocalDevSearchQuery provides devSearchQuery) {
                            // The header already takes the status bar height, so only the horizontal insets remain.
                            Scaffold(
                                modifier = Modifier.weight(1f),
                                contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
                                containerColor = Color(config.screenBackgroundColor),
                                floatingActionButton = {
                                    Box(modifier = Modifier.padding(bottom = bottomPadding)) {
                                        FloatingActionButton(
                                            onClick = { finishActivityWithPauseLock() },
                                            containerColor = Color(config.primaryColor),
                                            contentColor = Color.White,
                                            shape = CircleShape,
                                            elevation = FloatingActionButtonDefaults.elevation(8.dp),
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_cross),
                                                contentDescription = "Finish Activity",
                                            )
                                        }
                                    }
                                },
                                floatingActionButtonPosition = FabPosition.Center,
                                content = { innerPadding ->
                                    CardContainer(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .padding(innerPadding),
                                    ) {
                                        DevBuildInfoCard(
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        val settingCardModifier =
                                            Modifier
                                                .weight(1f)

                                        RefactoringBacklog(settingCardModifier, maxItemsInEachRow)
                                        // The sample diary catalogs and photos are lab assets: no other flavor offers them.
                                        if (BuildConfig.IS_LAB) {
                                            SampleDiaryData(settingCardModifier, maxItemsInEachRow, viewModel)
                                        }
                                        ExportRealmToJson(
                                            settingCardModifier,
                                            maxItemsInEachRow,
                                            diaryViewModel,
                                            lifecycleScope,
                                            onExportDiary = {
                                                val fileName = "diary_export_${me.blog.korn123.easydiary.utils.DateUtils.getCurrentDateTime(me.blog.korn123.easydiary.helper.DateUtilConstants.DATE_TIME_PATTERN_WITHOUT_DASH)}.json"
                                                launchJsonExport(ExportOption.DIARY, fileName)
                                            },
                                            onExportDiaryBySymbol = { seq ->
                                                val fileName = "diary_export_symbol_${seq}_${me.blog.korn123.easydiary.utils.DateUtils.getCurrentDateTime(me.blog.korn123.easydiary.helper.DateUtilConstants.DATE_TIME_PATTERN_WITHOUT_DASH)}.json"
                                                launchJsonExport(ExportOption.DIARY_WITH_SYMBOL_SEQUENCE, fileName, seq)
                                            },
                                            onExportAlarm = {
                                                val fileName = "alarm_export_${me.blog.korn123.easydiary.utils.DateUtils.getCurrentDateTime(me.blog.korn123.easydiary.helper.DateUtilConstants.DATE_TIME_PATTERN_WITHOUT_DASH)}.json"
                                                launchJsonExport(ExportOption.ALARM, fileName)
                                            },
                                            onExportActionLog = {
                                                val fileName = "action_log_export_${me.blog.korn123.easydiary.utils.DateUtils.getCurrentDateTime(me.blog.korn123.easydiary.helper.DateUtilConstants.DATE_TIME_PATTERN_WITHOUT_DASH)}.json"
                                                launchJsonExport(ExportOption.ACTION_LOG, fileName)
                                            },
                                            onExportDDay = {
                                                val fileName = "d-day_export_${me.blog.korn123.easydiary.utils.DateUtils.getCurrentDateTime(me.blog.korn123.easydiary.helper.DateUtilConstants.DATE_TIME_PATTERN_WITHOUT_DASH)}.json"
                                                launchJsonExport(ExportOption.D_DAY, fileName)
                                            }
                                        )
                                        CustomLauncher(settingCardModifier, maxItemsInEachRow)

                                        DevModeSettings(settingCardModifier, maxItemsInEachRow, viewModel)
                                        DebugToast(settingCardModifier, maxItemsInEachRow)

                                        Etc(
                                            settingCardModifier,
                                            maxItemsInEachRow,
                                            lifecycleScope,
                                            actionLogHandler = {
                                                lifecycleScope.launch {
                                                    actionLogs = actionLogRepository.getAllActionLogs()
                                                }
                                            },
                                            pickMediaLauncher = {
                                                pickMultipleMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            }
                                        )
                                        ComposeDemo(settingCardModifier, maxItemsInEachRow, viewModel)
                                        Notification(
                                            settingCardModifier,
                                            maxItemsInEachRow,
                                            onCreateBasicNotification = { createNotificationBasic() },
                                            onCreateBitmapNotification = { createNotificationBasicWithBitmapIcon(this@DevActivity) },
                                            onCreateCustomNotification = { createNotificationCustomView(this@DevActivity) },
                                            onCreateBigTextNotification = { createNotificationBigTextStyle() },
                                            onOpenOverDueNotification = {
                                                lifecycleScope.launch {
                                                    openOverDueNotification(
                                                        diaryViewModel
                                                            .findDiary(
                                                                null,
                                                                false,
                                                                0,
                                                                0,
                                                                0,
                                                            ).filter { item -> item.symbolSequence in 80..81 },
                                                    )
                                                }
                                            },
                                            onCancelAllNotifications = {
                                                (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancelAll()
                                            }
                                        )
                                        AlertDialog(settingCardModifier, maxItemsInEachRow)

                                        LocationManager(
                                            settingCardModifier,
                                            maxItemsInEachRow,
                                            viewModel,
                                            onUpdateLocation = { updateLocation(viewModel) },
                                            onUpdateGps = { updateGPSProvider() },
                                            onUpdateNetwork = { updateNetWorkProvider() }
                                        )
                                        var jobState by remember { mutableStateOf<Job?>(null) }
                                        Coroutine(
                                            settingCardModifier,
                                            maxItemsInEachRow,
                                            viewModel,
                                            lifecycleScope,
                                            jobState,
                                            onJobChanged = { jobState = it }
                                        )
                                        FingerPrint(settingCardModifier, maxItemsInEachRow)

                                        Spacer(
                                            modifier = Modifier.padding(0.dp, 0.dp, 0.dp, bottomPadding + 72.dp),
                                        )
                                    }
                                },
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = baseDevViewModel.isLoading,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        LoadingScreen(message = viewModel.loadingMessage)
                    }
                }

                actionLogs?.let { logs ->
                    ActionLogDialog(
                        actionLogs = logs,
                        onClear = {
                            actionLogs = null
                            lifecycleScope.launch {
                                actionLogRepository.deleteAllActionLogs()
                            }
                        },
                        onDismissRequest = { actionLogs = null },
                    )
                }
            }
        }
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
}
