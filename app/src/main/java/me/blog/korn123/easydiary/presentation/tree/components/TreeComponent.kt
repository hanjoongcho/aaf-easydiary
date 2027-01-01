package me.blog.korn123.easydiary.presentation.tree.components

import android.content.Intent
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.blog.korn123.commons.utils.FlavorUtils
import me.blog.korn123.easydiary.BuildConfig
import me.blog.korn123.easydiary.R
import me.blog.korn123.easydiary.activities.DiaryReadingActivity
import me.blog.korn123.easydiary.activities.DiaryWritingActivity
import me.blog.korn123.easydiary.extensions.MarkDownSyncResult
import me.blog.korn123.easydiary.extensions.config
import me.blog.korn123.easydiary.extensions.isVanillaIceCreamPlus
import me.blog.korn123.easydiary.extensions.syncMarkDown
import me.blog.korn123.easydiary.helper.ColorConstants.HIGHLIGHT_COLOR
import me.blog.korn123.easydiary.helper.ComposeConstants.CARD_ELEVATION_DP
import me.blog.korn123.easydiary.helper.ComposeConstants.ROUNDED_CORNER_SHAPE_SIZE
import me.blog.korn123.easydiary.helper.DIARY_SEQUENCE
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_M
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_S
import me.blog.korn123.easydiary.helper.FONT_SIZE_RATIO_XS
import me.blog.korn123.easydiary.helper.SELECTED_SEARCH_QUERY
import me.blog.korn123.easydiary.helper.TransitionHelper
import me.blog.korn123.easydiary.helper.TransitionHelper.Companion.finishActivityWithTransition
import me.blog.korn123.easydiary.presentation.components.CustomElevatedSquareButton
import me.blog.korn123.easydiary.presentation.components.EasyDiaryAlertDialog
import me.blog.korn123.easydiary.presentation.components.EasyDiaryDialogButton
import me.blog.korn123.easydiary.presentation.components.FastScroll
import me.blog.korn123.easydiary.presentation.components.SimpleText
import me.blog.korn123.easydiary.presentation.tree.FileNode
import me.blog.korn123.easydiary.utils.EasyDiaryUtils
import me.blog.korn123.easydiary.utils.FontUtils
import java.util.Calendar

@Composable
fun TreeContent(
    innerPadding: PaddingValues,
    enableCardViewPolicy: Boolean = LocalContext.current.config.enableCardViewPolicy,
    showDebugCard: Boolean = false,
    total: Int,
    treeData: List<Pair<FileNode, Int>>,
    currentQuery: String,
    isResultAPI: Boolean = false,
    fetchDiary: () -> Unit,
    updateQuery: (String) -> Unit,
    toggleWholeTree: (Boolean) -> Unit,
    folderOnClick: (FileNode) -> Unit,
    resultAPICallback: (Long) -> Unit,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val density = LocalDensity.current
    val config = context.config
    val isLabBuild = BuildConfig.IS_LAB

    val bottomPadding =
        if (isVanillaIceCreamPlus()) {
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        } else {
            0.dp
        }

    var showOptionDialog by remember { mutableStateOf(false) }
    var visibleSubTitle by remember { mutableStateOf(true) }
    var stretchCard by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var syncResult by remember { mutableStateOf<MarkDownSyncResult?>(null) }

    var bottomToolbarHeight by remember { mutableStateOf(0.dp) }
    var topToolbarHeight by remember { mutableStateOf(0.dp) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val filteredTreeData =
        remember(treeData) {
            treeData.filter { it.first.isParentFolderOpen && it.first.isShow }
        }

    val moveToTodayEntryAction = {
        scrollToToday(treeData, listState, toggleWholeTree, coroutineScope)
    }

    LaunchedEffect(topToolbarHeight) {
        if (topToolbarHeight > 0.dp) {
            scrollToToday(treeData, listState, toggleWholeTree, coroutineScope)
        }
    }

    var thumbVisible by remember { mutableStateOf(false) }
    var isDraggingThumb by remember { mutableStateOf(false) }
    var hideJob: Job? by remember { mutableStateOf(null) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { isScrolling ->
            if (isScrolling) {
                hideJob?.cancel()
                thumbVisible = true
            } else if (!isDraggingThumb) {
                hideJob?.cancel()
                hideJob =
                    launch {
                        delay(300L)
                        thumbVisible = false
                    }
            }
        }
    }

    OptionDialog(
        showDialog = showOptionDialog,
        visibleSubTitle = visibleSubTitle,
        visibleSubTitleChaneCallback = { visibleSubTitle = it },
        stretchCard = stretchCard,
        stretchCardChaneCallback = { stretchCard = it },
        onDismiss = { showOptionDialog = false },
    )

    Box(
        modifier =
            Modifier
                .padding(innerPadding)
                .fillMaxSize(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                // 검색창은 목록 위에 겹쳐 뜨므로 contentPadding으로 높이를 확보한다.
                // 높이 0인 Spacer를 첫 아이템으로 두면 LazyColumn이 그 아이템을 건너뛰고 첫 카드를 첫 가시 항목으로 고정해,
                // 측정된 검색창 높이가 반영된 뒤에도 첫 카드가 검색창 아래에 겹친다.
                contentPadding = PaddingValues(top = topToolbarHeight),
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(config.screenBackgroundColor)),
            ) {
                if (filteredTreeData.isEmpty()) {
                    item {
                        Box(
                            modifier =
                                Modifier
                                    .fillParentMaxHeight()
                                    .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(id = R.string.no_written_diary),
                                style =
                                    TextStyle(
                                        fontFamily = if (LocalInspectionMode.current) null else FontUtils.getComposeFontFamily(context),
                                        color = Color(config.textColor),
                                        fontSize = (config.settingFontSizeSp * FONT_SIZE_RATIO_M).sp,
                                    ),
                            )
                        }
                    }
                } else {
                    items(
                        items = filteredTreeData,
                        key = { "${it.first.sequence}-${it.first.fullPath}" },
                    ) { (node, level) ->
                        TreeCard(
                            sequence = node.sequence,
                            weather = node.weather,
                            title = node.name,
                            subTitle = node.fullPath,
                            level = level,
                            currentTimeMillis = node.currentTimeMillis,
                            isFile = node.isFile,
                            currentQuery = currentQuery,
                            isFolderOpen = node.isFolderOpen,
                            visibleSubTitle = visibleSubTitle,
                            stretchCard = stretchCard,
                            onClick = {
                                handleNodeClick(
                                    node,
                                    isResultAPI,
                                    context,
                                    activity,
                                    currentQuery,
                                    resultAPICallback,
                                    folderOnClick,
                                )
                            },
                            onLongClick =
                                if (isLabBuild && !node.isFile) {
                                    {
                                        val componentActivity = activity as? ComponentActivity
                                        if (componentActivity != null && !isLoading) {
                                            isLoading = true
                                            componentActivity.syncMarkDown(null, node.fullPath) { result ->
                                                coroutineScope.launch {
                                                    isLoading = false
                                                    syncResult = result
                                                    fetchDiary()
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    null
                                },
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(bottomToolbarHeight + 5.dp)) }
            }
        }

        AnimatedVisibility(
            visible = !thumbVisible,
            enter = fadeIn(tween(1000)),
            exit = fadeOut(tween(1000)),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                TreeToolbar(
                    title = stringResource(R.string.tree_search_hint, total),
                    currentQuery = currentQuery,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                            .zIndex(1f)
                            .align(Alignment.TopCenter)
                            .onGloballyPositioned {
                                topToolbarHeight =
                                    with(density) {
                                        it.size.height
                                            .toDp()
                                            .plus(20.dp)
                                    }
                            },
                    callback = { query ->
                        updateQuery(query)
                        fetchDiary()
                    },
                )

                BottomToolBar(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .onGloballyPositioned {
                                bottomToolbarHeight = with(density) { it.size.height.toDp() }
                            },
                    bottomPadding = bottomPadding,
                    showOptionDialog = { showOptionDialog = true },
                    closeCallback = { finishActivityWithTransition(activity) },
                    writeDiaryCallback = {
                        TransitionHelper.startActivityWithTransition(activity, Intent(context, DiaryWritingActivity::class.java))
                    },
                    expandTreeCallback = { toggleWholeTree(true) },
                    collapseTreeCallback = { toggleWholeTree(false) },
                    scrollTop = { coroutineScope.launch { listState.animateScrollToItem(0) } },
                    scrollEnd = { coroutineScope.launch { if (filteredTreeData.isNotEmpty()) listState.animateScrollToItem(filteredTreeData.size.minus(1)) } },
                    moveToTodayEntry = { moveToTodayEntryAction() },
                )
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }

        FastScroll(
            items = filteredTreeData,
            listState = listState,
            isDraggingThumb = isDraggingThumb,
            thumbVisible = thumbVisible,
            modifier = Modifier.align(Alignment.TopEnd),
            showDebugCard = showDebugCard,
            updateThumbVisible = { thumbVisible = it },
            updateDraggingThumb = { isDraggingThumb = it },
            dragEndCallback = {
                hideJob?.cancel()
                coroutineScope.launch {
                    hideJob =
                        launch {
                            delay(300L)
                            if (!isDraggingThumb) thumbVisible = false
                        }
                }
            },
        )

        syncResult?.let { result ->
            MarkDownSyncResultDialog(result = result, onDismiss = { syncResult = null })
        }
    }
}

@Composable
fun TreeToolbar(
    title: String,
    currentQuery: String = "",
    modifier: Modifier,
    callback: (String) -> Unit,
) {
    val context = LocalContext.current
    val config = context.config
    var isFocused by remember { mutableStateOf(false) }
    var text by remember(currentQuery) { mutableStateOf(currentQuery) }
    val focusRequester = remember { FocusRequester() }
    val textUnit = config.settingFontSizeSp.sp
    val fontFamily = if (LocalInspectionMode.current) null else FontUtils.getComposeFontFamily(context)

    Box(
        modifier =
            modifier
                .shadow(elevation = 15.dp, shape = RoundedCornerShape(15.dp))
                .background(
                    color = if (isFocused) Color(config.primaryColor) else Color(config.backgroundColor),
                    shape = RoundedCornerShape(15.dp),
                ),
    ) {
        TextField(
            value = text,
            onValueChange = {
                text = it
                callback(it)
            },
            label = {
                Text(
                    text = title,
                    style =
                        TextStyle(
                            fontFamily = fontFamily,
                            color = if (isFocused) Color.White else Color(config.textColor),
                            fontSize = textUnit,
                        ),
                )
            },
            colors =
                TextFieldDefaults.colors(
                    cursorColor = Color.White,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                ),
            textStyle =
                TextStyle(
                    fontFamily = fontFamily,
                    color = if (isFocused) Color.White else Color(config.textColor),
                    fontSize = textUnit,
                ),
            singleLine = true,
            trailingIcon = {
                if (text.isNotEmpty()) {
                    IconButton(onClick = {
                        text = ""
                        callback("")
                    }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.tree_search_clear), tint = Color.White)
                    }
                }
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { isFocused = it.isFocused },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TreeCard(
    sequence: Long,
    weather: Int,
    title: String,
    subTitle: String,
    level: Int,
    currentTimeMillis: Long,
    isFile: Boolean,
    currentQuery: String,
    isFolderOpen: Boolean,
    visibleSubTitle: Boolean,
    stretchCard: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val config = context.config
    val fontSize = config.settingFontSizeSp
    val fontFamily = if (LocalInspectionMode.current) null else FontUtils.getComposeFontFamily(context)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val indentSpacing = (level.minus(1) * 20).dp

        if (!isFile) {
            IconButton(
                onClick = onClick,
                modifier =
                    Modifier
                        .padding(start = indentSpacing)
                        .size(32.dp),
            ) {
                Icon(
                    painter = painterResource(if (isFolderOpen) R.drawable.arrow_drop_down_24px else R.drawable.arrow_right_24px),
                    contentDescription = null,
                    tint = Color(config.primaryColor),
                )
            }
        }

        val cardModifier =
            Modifier
                .padding(1.dp)
                .then(if (isFile) Modifier.padding(start = indentSpacing + 32.dp) else Modifier)
                .then(if (stretchCard) Modifier.fillMaxWidth() else Modifier)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)

        Card(
            shape = RoundedCornerShape(ROUNDED_CORNER_SHAPE_SIZE.dp),
            colors = CardDefaults.cardColors(containerColor = Color(config.backgroundColor)),
            modifier = cardModifier,
            elevation = CardDefaults.cardElevation(defaultElevation = CARD_ELEVATION_DP.dp),
        ) {
            Column(modifier = Modifier.padding(10.dp, 7.dp)) {
                NodeHeaderRow(
                    isFile = isFile,
                    sequence = sequence,
                    title = title,
                    weather = weather,
                    currentQuery = currentQuery,
                    fontSize = fontSize,
                    fontFamily = fontFamily,
                )

                if (visibleSubTitle) {
                    val displaySubTitle = if (config.enableDebugOptionVisibleDiarySequence) "[level: $level] $subTitle" else subTitle
                    SimpleText(
                        modifier = Modifier.padding(top = 2.dp),
                        text = displaySubTitle,
                        fontSize = fontSize * FONT_SIZE_RATIO_S,
                        fontFamily = fontFamily,
                        maxLines = 1,
                    )
                }

                if (config.enableDebugOptionVisibleTreeStatus) {
                    SimpleText(
                        modifier = Modifier.padding(top = 2.dp),
                        text = "[isFolderOpen: $isFolderOpen][level: $level][time: $currentTimeMillis]",
                        fontSize = fontSize * FONT_SIZE_RATIO_XS,
                        fontFamily = fontFamily,
                    )
                }
            }
        }
    }
}

@Composable
private fun NodeHeaderRow(
    isFile: Boolean,
    sequence: Long,
    title: String,
    weather: Int,
    currentQuery: String,
    fontSize: Float,
    fontFamily: FontFamily?,
) {
    val config = LocalContext.current.config
    Row(verticalAlignment = Alignment.CenterVertically) {
        val displayTitle =
            buildString {
                if (config.enableDebugOptionVisibleDiarySequence) append("[$sequence] ")
                if (!isFile) append("📂 ")
                append(title)
            }

        val annotatedText =
            remember(displayTitle, currentQuery) {
                getAnnotatedTitle(displayTitle, currentQuery, HIGHLIGHT_COLOR)
            }

        if (isFile) {
            AndroidView(
                modifier = Modifier.size(20.dp),
                factory = { ctx -> ImageView(ctx) },
                update = { FlavorUtils.initWeatherView(it.context, it, weather) },
            )
            Spacer(modifier = Modifier.width(5.dp))
        }

        SimpleText(
            text = annotatedText,
            fontSize = fontSize,
            fontFamily = fontFamily,
            maxLines = 1,
        )
    }
}

@Composable
fun OptionDialog(
    showDialog: Boolean,
    visibleSubTitle: Boolean,
    visibleSubTitleChaneCallback: (Boolean) -> Unit,
    stretchCard: Boolean,
    stretchCardChaneCallback: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!showDialog) return

    EasyDiaryAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.tree_option_title),
        titleIconResId = R.drawable.ic_easydiary,
        buttons = {
            EasyDiaryDialogButton(text = stringResource(R.string.ok), onClick = onDismiss)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OptionSwitchRow(stringResource(R.string.tree_option_node_full_path), visibleSubTitle, visibleSubTitleChaneCallback)
            OptionSwitchRow(stringResource(R.string.tree_option_stretch_card), stretchCard, stretchCardChaneCallback)
        }
    }
}

@Composable
private fun OptionSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SimpleText(modifier = Modifier.weight(1f), text = label)
        Switch(
            modifier = Modifier.padding(start = 10.dp),
            checked = checked,
            onCheckedChange = onCheckedChange,
            thumbContent =
                if (checked) {
                    { Icon(Icons.Filled.Check, null, Modifier.size(SwitchDefaults.IconSize)) }
                } else {
                    null
                },
        )
    }
}

@Composable
fun BottomToolBar(
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? =
        if (LocalInspectionMode.current) {
            null
        } else {
            FontUtils.getComposeFontFamily(LocalContext.current)
        },
    showOptionDialog: (Boolean) -> Unit,
    closeCallback: () -> Unit,
    writeDiaryCallback: () -> Unit,
    expandTreeCallback: () -> Unit,
    collapseTreeCallback: () -> Unit,
    scrollTop: () -> Unit,
    scrollEnd: () -> Unit,
    moveToTodayEntry: () -> Unit,
) {
    Box(
        modifier =
            modifier
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 5.dp),
    ) {
        val focusManager = LocalFocusManager.current
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.width(5.dp))
            CustomElevatedSquareButton(stringResource(R.string.tree_action_close), R.drawable.ic_cross, fontFamily = fontFamily) { closeCallback() }
            CustomElevatedSquareButton(stringResource(R.string.tree_action_new_entry), R.drawable.ic_outline_list_alt_add, fontFamily = fontFamily) { writeDiaryCallback() }
            CustomElevatedSquareButton(stringResource(R.string.tree_action_today), R.drawable.ic_time_8_w, fontFamily = fontFamily) { moveToTodayEntry() }
            CustomElevatedSquareButton(stringResource(R.string.tree_action_expand_all), R.drawable.ic_expand, fontFamily = fontFamily) { expandTreeCallback() }
            CustomElevatedSquareButton(stringResource(R.string.tree_action_collapse_all), R.drawable.ic_collapse, fontFamily = fontFamily) { collapseTreeCallback() }
            CustomElevatedSquareButton(stringResource(R.string.tree_action_top), R.drawable.ic_arrow_top, fontFamily = fontFamily) { scrollTop() }
            CustomElevatedSquareButton(stringResource(R.string.tree_action_bottom), R.drawable.ic_arrow_bottom, fontFamily = fontFamily) { scrollEnd() }
            CustomElevatedSquareButton(stringResource(R.string.tree_action_clear_focus), R.drawable.ic_update, fontFamily = fontFamily) { focusManager.clearFocus() }
            CustomElevatedSquareButton(stringResource(R.string.settings), R.drawable.ic_settings_7, fontFamily = fontFamily) { showOptionDialog(true) }
            Spacer(modifier = Modifier.width(5.dp))
        }
    }
}

private fun scrollToToday(
    treeData: List<Pair<FileNode, Int>>,
    listState: LazyListState,
    toggleWholeTree: (Boolean) -> Unit,
    scope: CoroutineScope,
) {
    val tomorrowTimeMillis = EasyDiaryUtils.getCalendarInstance(false, Calendar.DAY_OF_MONTH, 1).timeInMillis
    val target =
        treeData
            .filter { it.first.currentTimeMillis < tomorrowTimeMillis }
            .maxByOrNull { it.first.currentTimeMillis }

    target?.let {
        val position = getIndexBySequence(treeData, it.first.sequence)
        if (position != -1) {
            toggleWholeTree(true)
            scope.launch {
                // 상단 검색창 높이는 contentPadding으로 확보되므로 해당 항목을 0 오프셋으로 맨 위에 맞춘다
                listState.scrollToItem(position)
            }
        }
    }
}

private fun handleNodeClick(
    node: FileNode,
    isResultAPI: Boolean,
    context: android.content.Context,
    activity: android.app.Activity?,
    currentQuery: String,
    resultAPICallback: (Long) -> Unit,
    folderOnClick: (FileNode) -> Unit,
) {
    if (node.isFile) {
        if (isResultAPI) {
            resultAPICallback(node.sequence)
        } else {
            val detailIntent =
                Intent(context, DiaryReadingActivity::class.java).apply {
                    putExtra(DIARY_SEQUENCE, node.sequence)
                    putExtra(SELECTED_SEARCH_QUERY, currentQuery)
                }
            TransitionHelper.startActivityWithTransition(activity, detailIntent)
        }
    } else {
        folderOnClick(node)
    }
}

private fun getAnnotatedTitle(
    title: String,
    query: String,
    highlightColor: Int,
): AnnotatedString =
    buildAnnotatedString {
        append(title)
        if (query.isNotBlank()) {
            var startIndex = title.indexOf(query, 0, ignoreCase = true)
            while (startIndex >= 0) {
                addStyle(
                    style = SpanStyle(background = Color(highlightColor), color = Color.Black),
                    start = startIndex,
                    end = startIndex + query.length,
                )
                startIndex = title.indexOf(query, startIndex + query.length, ignoreCase = true)
            }
        }
    }

private fun getIndexBySequence(
    treeData: List<Pair<FileNode, Int>>,
    sequence: Long,
): Int = treeData.indexOfFirst { it.first.sequence == sequence }

/**
 * Summary dialog shown in the lab build after a long-press markdown sync ends, so the GitHub API result
 * (status, created/updated/unchanged/skipped/failed counts and failed request reasons) can be read at once.
 */
@Composable
private fun MarkDownSyncResultDialog(
    result: MarkDownSyncResult,
    onDismiss: () -> Unit,
) {
    EasyDiaryAlertDialog(
        onDismissRequest = onDismiss,
        title = "Markdown Sync",
        titleIconResId = R.drawable.ic_easydiary,
        buttons = {
            EasyDiaryDialogButton(text = stringResource(R.string.ok), onClick = onDismiss)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SimpleText(text = "Path: ${result.targetPath}")
            SimpleText(
                text = "Status: ${result.status.name.replace('_', ' ')}",
                fontWeight = FontWeight.Bold,
            )
            if (result.status != MarkDownSyncResult.Status.TOKEN_MISSING) {
                SimpleText(
                    text =
                        "Created ${result.createdCount} · Updated ${result.updatedCount} · " +
                            "Unchanged ${result.unchangedCount} · Skipped ${result.skippedCount} · " +
                            "Failed ${result.failedCount}",
                )
            }
            if (result.errors.isNotEmpty()) {
                SimpleText(
                    modifier = Modifier.padding(top = 4.dp),
                    text = "Errors",
                    fontWeight = FontWeight.Bold,
                )
                result.errors.take(MAX_SYNC_ERROR_LINES).forEach { error ->
                    SimpleText(text = "• $error", alpha = 0.8f)
                }
                val remainingErrorCount = result.errors.size - MAX_SYNC_ERROR_LINES
                if (remainingErrorCount > 0) {
                    SimpleText(text = "… and $remainingErrorCount more", alpha = 0.8f)
                }
            }
        }
    }
}

private const val MAX_SYNC_ERROR_LINES = 5
