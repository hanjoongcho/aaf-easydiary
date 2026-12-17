package me.blog.korn123.easydiary.presentation.settings

import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.isGmsOrLabFlavor
import me.blog.korn123.easydiary.extensions.isLandScape
import me.blog.korn123.easydiary.extensions.isVanillaIceCreamPlus
import me.blog.korn123.easydiary.extensions.photoHighlightManager
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.helper.AlarmConstants
import me.blog.korn123.easydiary.helper.AlarmWorkExecutor
import me.blog.korn123.easydiary.presentation.base.EasyDiaryComposeBaseActivity
import me.blog.korn123.easydiary.presentation.components.EasyDiaryActionBar
import me.blog.korn123.easydiary.presentation.settings.components.SimpleCard
import me.blog.korn123.easydiary.presentation.settings.components.SwitchCard
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.domain.model.Alarm as AlarmDomain
import me.blog.korn123.easydiary.widgets.DiaryMainWidget

class QuickSettingsActivity : EasyDiaryComposeBaseActivity() {
    /***************************************************************************************************
     *   override functions
     *
     ***************************************************************************************************/
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val topAppBarState = rememberTopAppBarState()
            val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(topAppBarState)
            val bottomPadding =
                if (isVanillaIceCreamPlus()) {
                    WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding()
                } else {
                    0.dp
                }
            AppTheme {
                Scaffold(
//                    contentWindowInsets = WindowInsets(0, 0, 0, 0), // 기본 inset 제거
                    contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
                    topBar = {
                        EasyDiaryActionBar(
                            title = "\uD83D\uDCF1\uD83D\uDC4B Shake the device to open",
                            scrollBehavior = scrollBehavior,
                            useCloseIcon = true,
                        ) {
                            finishActivityWithTransition()
                        }
                    },
                    containerColor = Color(config.screenBackgroundColor),
                    content = { innerPadding ->
                        QuickSettings(
                            Modifier
                                .padding(innerPadding)
                                .nestedScroll(scrollBehavior.nestedScrollConnection),
                            state = rememberLazyGridState(),
                        )
                    },
                    floatingActionButton = {
                        Box(modifier = Modifier.padding(bottom = bottomPadding)) {
                            FloatingActionButton(
                                onClick = { finishActivityWithTransition() },
                                containerColor = Color(config.primaryColor),
                                contentColor = Color.White,
                                shape = CircleShape,
                                elevation = FloatingActionButtonDefaults.elevation(8.dp),
                                modifier = Modifier.size(40.dp),
                            ) {
//                    Icon(imageVector = Icons.Default.Favorite, contentDescription = "Favorite Icon")
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_cross),
                                    contentDescription = "Finish Activity",
                                )
                            }
                        }
                    },
                    floatingActionButtonPosition = FabPosition.Center,
                )
            }
        }
    }

    /***************************************************************************************************
     *   Define Compose
     *
     ***************************************************************************************************/
    @Composable
    fun QuickSettings(
        modifier: Modifier = Modifier,
        state: LazyGridState = rememberLazyGridState(),
    ) {
        val context = LocalContext.current
        var disableFutureDiary by remember { mutableStateOf(context.config.disableFutureDiary) }
        var enableWelcomeDashboardPopup by remember { mutableStateOf(context.config.enableWelcomeDashboardPopup) }
        var enableMarkdown by remember { mutableStateOf(context.config.enableMarkdown) }
        val settingCardModifier = Modifier.fillMaxWidth()
        val enableCardViewPolicy: Boolean by settingsViewModel.enableCardViewPolicy.collectAsState()
        val maxItemsInEachRow =
            when {
                LocalInspectionMode.current -> 1
                isLandScape() -> 2
                else -> 1
            }
        LazyVerticalGrid(
            columns = GridCells.Fixed(maxItemsInEachRow),
            modifier =
                modifier
                    .fillMaxWidth()
                    .background(Color(context.config.screenBackgroundColor)),
            state = state,
        ) {
            item {
                SwitchCard(
                    title = stringResource(R.string.markdown_setting_title),
                    description = stringResource(R.string.markdown_setting_summary),
                    modifier = settingCardModifier,
                    isOn = enableMarkdown,
                    enableCardViewPolicy = enableCardViewPolicy,
                ) {
                    context.config.enableMarkdown = !enableMarkdown
                    enableMarkdown = !enableMarkdown
                    // The widget body is drawn with this setting (`widgetItemContents`), so the widget is asked to
                    // redraw as it is for the switch below (issue #438).
                    DiaryMainWidget.requestUpdate(this@QuickSettingsActivity)
                }
            }
            item {
                var enablePhotoHighlightInDiaryMain by remember { mutableStateOf(context.config.enablePhotoHighlightInDiaryMain) }
                SwitchCard(
                    stringResource(R.string.enable_photo_highlight_diary_main_title),
                    stringResource(R.string.enable_photo_highlight_description),
                    settingCardModifier,
                    isOn = enablePhotoHighlightInDiaryMain,
                    enableCardViewPolicy = enableCardViewPolicy,
                ) {
                    enablePhotoHighlightInDiaryMain = enablePhotoHighlightInDiaryMain.not()
                    context.config.enablePhotoHighlightInDiaryMain = enablePhotoHighlightInDiaryMain
                    // A scan cached before the banner was switched on would otherwise stand until the next process.
                    context.photoHighlightManager.invalidateCache()
                }
            }
            item {
                var enablePhotoHighlightInDashboard by remember { mutableStateOf(context.config.enablePhotoHighlightInDashboard) }
                SwitchCard(
                    stringResource(R.string.enable_photo_highlight_dashboard_title),
                    stringResource(R.string.enable_photo_highlight_description),
                    settingCardModifier,
                    isOn = enablePhotoHighlightInDashboard,
                    enableCardViewPolicy = enableCardViewPolicy,
                ) {
                    enablePhotoHighlightInDashboard = enablePhotoHighlightInDashboard.not()
                    context.config.enablePhotoHighlightInDashboard = enablePhotoHighlightInDashboard
                    context.photoHighlightManager.invalidateCache()
                }
            }
            item {
                SwitchCard(
                    stringResource(R.string.enable_card_view_policy_title),
                    stringResource(R.string.enable_card_view_policy_summary),
                    settingCardModifier,
                    isOn = enableCardViewPolicy,
                    enableCardViewPolicy = enableCardViewPolicy,
                ) {
                    context.config.enableCardViewPolicy = enableCardViewPolicy.not()
                    settingsViewModel.setEnableCardViewPolicy(context.config.enableCardViewPolicy)
                }
            }
            item {
                SwitchCard(
                    stringResource(R.string.disable_future_diary_title),
                    stringResource(R.string.disable_future_diary_summary),
                    settingCardModifier,
                    disableFutureDiary,
                    enableCardViewPolicy = enableCardViewPolicy,
                ) {
                    context.config.disableFutureDiary = !disableFutureDiary
                    disableFutureDiary = !disableFutureDiary
                    // The widget draws its own list from the same setting, so it is asked to redraw here rather than
                    // left with the rows it built before the switch was moved (issue #438).
                    DiaryMainWidget.requestUpdate(context)
                }
            }
            if (config.enableDebugMode) {
                item {
                    SimpleCard(
                        "App Tasks",
                        "현재 앱 태스크에 쌓여있는 액티비티를 체크합니다.",
                        modifier = settingCardModifier,
                    )
                    {
                        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                        val appTasks = activityManager.appTasks
                        if (appTasks.isNotEmpty()) {
                            val taskInfo = appTasks[0].taskInfo
                            val topActivityName = taskInfo?.topActivity?.className ?: "알 수 없음"
                            val baseActivityName = taskInfo?.baseActivity?.className ?: "알 수 없음"
                            val backStackCount = appTasks[0].taskInfo?.numActivities
                            showAlertDialog("BackStackLog: 현재 스택에 ${backStackCount}개($baseActivityName, $topActivityName)의 화면이 있습니다.")
                        } else {
                            showAlertDialog("BackStackLog: 현재 스택에 0개의 화면이 있습니다.")
                        }
                    }
                }
            }
            if (isGmsOrLabFlavor()) {
                item {
                    val bottomPadding =
                        if (isVanillaIceCreamPlus()) {
                            WindowInsets.navigationBars
                                .asPaddingValues()
                                .calculateBottomPadding()
                        } else {
                            0.dp
                        }
                    SimpleCard(
                        stringResource(id = R.string.sync_google_calendar_event_title),
                        stringResource(id = R.string.sync_google_calendar_event_summary),
                        modifier =
                            settingCardModifier.padding(
                                0.dp,
                                0.dp,
                                0.dp,
                                bottomPadding.plus(70.dp),
                            ),
                        enableCardViewPolicy = enableCardViewPolicy,
                    ) {
                        val alarm =
                            AlarmDomain(
                                alarmId = Int.MAX_VALUE,
                                workMode = AlarmConstants.WORK_MODE_CALENDAR_SCHEDULE_SYNC,
                                label = "Quick Settings",
                            )
                        AlarmWorkExecutor(this@QuickSettingsActivity).run { executeWork(alarm) }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Preview(heightDp = 1100)
    @Composable
    private fun QuickSettingsPreview() {
        AppTheme {
            Scaffold(
                topBar = {
                    EasyDiaryActionBar(
                        title = "QuickSettings",
                        subTitle = "\uD83D\uDCF1\uD83D\uDC4B Shake the device to open",
                    ) {}
                },
                content = { innerPadding ->
                    QuickSettings(
                        Modifier.padding(innerPadding),
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { finishActivityWithTransition() },
                        containerColor = Color(LocalContext.current.config.primaryColor),
                        contentColor = Color.White,
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(8.dp),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_cross),
                            contentDescription = "액션 아이콘",
                        )
                    }
                },
                floatingActionButtonPosition = FabPosition.Center,
            )
        }
    }
}
