package me.blog.korn123.easydiary.presentation.dev

import GoogleAuthManager
import android.app.NotificationManager
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import com.google.api.services.calendar.CalendarScopes
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.blog.korn123.easydiary.BuildConfig
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.domain.model.ActionLog
import me.blog.korn123.easydiary.enums.DialogMode
import me.blog.korn123.easydiary.enums.ExportOption
import me.blog.korn123.easydiary.extensions.actionLogRepository
import me.blog.korn123.easydiary.extensions.applyFullScreenStatusBarTheme
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.makeSnackBar
import me.blog.korn123.easydiary.extensions.makeToast
import me.blog.korn123.easydiary.extensions.openOverDueNotification
import me.blog.korn123.easydiary.extensions.showAlertDialog
import me.blog.korn123.easydiary.extensions.updateNavigationBarAppearance
import me.blog.korn123.easydiary.helper.DriveServiceHelper
import me.blog.korn123.easydiary.helper.GDriveConstants
import me.blog.korn123.easydiary.presentation.components.FloatingSearchBar
import me.blog.korn123.easydiary.presentation.components.LoadingScreen
import me.blog.korn123.easydiary.presentation.dev.components.*
import me.blog.korn123.easydiary.presentation.settings.components.CardContainer
import me.blog.korn123.easydiary.presentation.settings.components.CategoryTitleCard
import me.blog.korn123.easydiary.presentation.settings.components.SimpleCard
import me.blog.korn123.easydiary.presentation.settings.components.SimpleCardWithImage
import me.blog.korn123.easydiary.presentation.theme.AppTheme
import me.blog.korn123.easydiary.services.FullBackupService

class DevActivity : BaseDevActivity() {
    /***************************************************************************************************
     *   global properties
     *
     ***************************************************************************************************/
    private val authManager by lazy { GoogleAuthManager(this) }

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
                // The floating search bar sits over the screen background instead of a primary color header, so the
                // status bar icons follow the screen background like the other Compose screens.
                applyFullScreenStatusBarTheme()
                updateNavigationBarAppearance()

                val configuration = LocalConfiguration.current
                val maxItemsInEachRow = if (configuration.orientation == Configuration.ORIENTATION_PORTRAIT) 2 else 3
                val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                var devSearchQuery by rememberSaveable { mutableStateOf("") }
                var actionLogs by remember { mutableStateOf<List<ActionLog>?>(null) }
                Box(modifier = Modifier.fillMaxSize()) {
                    CompositionLocalProvider(LocalDevSearchQuery provides devSearchQuery) {
                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            // The content runs edge to edge behind the transparent status bar, so only the horizontal
                            // insets are excluded here. The top status bar inset is added inside the scroll together with
                            // the floating bar height, so the cards scroll continuously behind the status bar and the
                            // search bar, and the bar and the first card start below the status bar.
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
                                // The bar height is measured as the bar lays out; the state lives with the content that
                                // reads it, the same way Tree View keeps its top toolbar height.
                                var devSearchBarHeight by remember { mutableStateOf(0.dp) }
                                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .padding(innerPadding),
                                ) {
                                    CardContainer(
                                        modifier = Modifier.fillMaxSize(),
                                        // Cards scroll behind the status bar and the floating search bar; the status bar
                                        // inset plus the measured bar height keeps the Build Info card below the bar on
                                        // first render.
                                        contentPadding = PaddingValues(top = statusBarTop + devSearchBarHeight),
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
                                            },
                                        )
                                        CustomLauncher(settingCardModifier, maxItemsInEachRow)
                                        GoogleMobileService(settingCardModifier, maxItemsInEachRow)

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
                                            },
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
                                            },
                                        )
                                        AlertDialog(settingCardModifier, maxItemsInEachRow)

                                        LocationManager(
                                            settingCardModifier,
                                            maxItemsInEachRow,
                                            viewModel,
                                            onUpdateLocation = { updateLocation(viewModel) },
                                            onUpdateGps = { updateGPSProvider() },
                                            onUpdateNetwork = { updateNetWorkProvider() },
                                        )
                                        var jobState by remember { mutableStateOf<Job?>(null) }
                                        Coroutine(
                                            settingCardModifier,
                                            maxItemsInEachRow,
                                            viewModel,
                                            lifecycleScope,
                                            jobState,
                                            onJobChanged = { jobState = it },
                                        )
                                        FingerPrint(settingCardModifier, maxItemsInEachRow)

                                        Spacer(
                                            modifier = Modifier.padding(0.dp, 0.dp, 0.dp, bottomPadding + 72.dp),
                                        )
                                    }
                                    // The wrapper carries the status bar padding, so the height reported by the bar is
                                    // the bar itself (its 10dp margins included) and the content top inset adds the two.
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .zIndex(1f)
                                                .align(Alignment.TopCenter)
                                                .statusBarsPadding(),
                                    ) {
                                        FloatingSearchBar(
                                            query = devSearchQuery,
                                            onQueryChange = { devSearchQuery = it },
                                            label = "Search dev tools...",
                                            clearContentDescription = "Clear search",
                                            modifier = Modifier.fillMaxWidth(),
                                            onHeightChanged = { devSearchBarHeight = it },
                                        )
                                    }
                                }
                            },
                        )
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

    override fun onResume() {
        super.onResume()
        authManager.getProfileUri()?.let {
            baseDevViewModel.profilePicUri = if (authManager.isLoggedInLocal()) it else null
        }
    }

    /***************************************************************************************************
     *   Define Compose
     *
     ***************************************************************************************************/
    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun GoogleMobileService(
        modifier: Modifier,
        maxItemsInEachRow: Int,
    ) {
        val activity = LocalActivity.current
        val search = DevSectionSearch(LocalDevSearchQuery.current, "Google Mobile Service")
        val matchCredentialManagerSignIn = search.matches("CredentialManager", "signIn")
        val matchCredentialManagerSignOut = search.matches("CredentialManager", "signOut")
        val matchCredentialManagerTryAutoSignIn = search.matches("CredentialManager", "tryAutoSignIn")
        val matchCredentialManagerCheckCalendarApi = search.matches("CredentialManager", "checkCalendarAPI")
        val matchCheckGoogleSignAccount = search.matches("Check Google Sign Account")
        val matchFullBackup = search.matches("Full Backup")
        if (!search.hasVisibleCard) return

        CategoryTitleCard(title = "Google Mobile Service")
        FlowRow(
            modifier = Modifier,
            maxItemsInEachRow = maxItemsInEachRow,
        ) {
            if (matchCredentialManagerSignIn) {
                SimpleCardWithImage(
                    title = "CredentialManager",
                    description = "signIn",
                    imageResourceId = R.drawable.logo_google_oauth2,
                    imageUrl = baseDevViewModel.profilePicUri?.toUri(),
                    modifier = modifier,
                ) {
                    lifecycleScope.launch {
                        authManager.signIn().onSuccess { user ->
                            baseDevViewModel.profilePicUri = user.profilePicUri
                        }
                    }
                }
            }
            if (matchCredentialManagerSignOut) {
                SimpleCard(
                    "CredentialManager",
                    "signOut",
                    modifier = modifier,
                ) {
                    baseDevViewModel.isLoading = true
                    lifecycleScope.launch {
                        authManager.signOut()
                        baseDevViewModel.isLoading = false
                        baseDevViewModel.profilePicUri = null
                    }
                }
            }
            if (matchCredentialManagerTryAutoSignIn) {
                SimpleCard(
                    "CredentialManager",
                    "tryAutoSignIn",
                    modifier = modifier,
                ) {
                    lifecycleScope.launch {
                        authManager.tryAutoSignIn()
                    }
                }
            }
            if (matchCredentialManagerCheckCalendarApi) {
                SimpleCard(
                    "CredentialManager",
                    "checkCalendarAPI",
                    modifier = modifier,
                ) {
                    fun check() {
                        lifecycleScope.launch {
                            try {
                                authManager.checkCalendarAPI(
                                    listOf(CalendarScopes.CALENDAR_READONLY),
                                )
                            } catch (e: UserRecoverableAuthIOException) {
                                makeToast(e.message ?: "Drive API Error")
                            }
                        }
                    }
                    check()
                }
            }
            if (matchCheckGoogleSignAccount) {
                SimpleCard(
                    title = "Check Google Sign Account",
                    description = null,
                    modifier = modifier,
                ) {
                    if (authManager.isLoggedInLocal()) {
                        authManager.getEmail()?.let {
                            showAlertDialog(it, null, null, DialogMode.DEFAULT, false)
                        }
                    } else {
                        authManager.notifyFailedGetGoogleAccount()
                    }
                }
            }
            if (matchFullBackup) {
                SimpleCard(
                    title = "Full Backup",
                    description = null,
                    modifier = modifier,
                ) {
                    lifecycleScope.launch {
                        runCatching {
                            val googleAccount = authManager.getGoogleAccount()
                            val driveServiceHelper = DriveServiceHelper(this@DevActivity, googleAccount)
                            val photoFolderId = driveServiceHelper.initDriveWorkingDirectory(GDriveConstants.AAF_EASY_DIARY_PHOTO_FOLDER_NAME)
                            Intent(this@DevActivity, FullBackupService::class.java).apply {
                                putExtra(
                                    GDriveConstants.WORKING_FOLDER_ID,
                                    photoFolderId,
                                )
                                ContextCompat.startForegroundService(this@DevActivity, this)
                            }
                        }.apply {
                            onFailure { e ->
                                activity?.makeSnackBar(e.message ?: "An error occurred")
                            }
                        }
                    }
                }
            }
        }
    }

    /***************************************************************************************************
     *   etc functions
     *
     ***************************************************************************************************/
}
