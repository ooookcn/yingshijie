@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.github.avbox.osc.ui.page

import com.github.avbox.osc.api.AppBootstrap
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.rememberLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.avbox.osc.R
import com.github.avbox.osc.server.ControlManager
import com.github.avbox.osc.ui.ConfigManageActivity
import com.github.avbox.osc.ui.LivePlayActivity
import com.github.avbox.osc.ui.SearchActivity
import com.github.avbox.osc.ui.components.AVBoxAlertDialog
import com.github.avbox.osc.ui.components.GlassActionMenu
import com.github.avbox.osc.ui.components.GlassMenuAction
import com.github.avbox.osc.ui.components.LocalTopBarGlassPauseRecording
import com.github.avbox.osc.ui.components.VodLineOption
import com.github.avbox.osc.ui.components.VodLinePickerSheet
import com.github.avbox.osc.ui.components.LocalSheetDismissThen
import com.github.avbox.osc.ui.components.LocalSheetHost
import com.github.avbox.osc.ui.components.SheetHost
import com.github.avbox.osc.ui.components.SheetHostState
import com.github.avbox.osc.ui.currentWindowWidthClass
import com.github.avbox.osc.ui.navbar.FloatingNavBar
import com.github.avbox.osc.ui.navbar.GlassTabItem
import com.github.avbox.osc.ui.navbar.NavAxis
import com.github.avbox.osc.ui.navbar.NavMetrics
import com.github.avbox.osc.ui.settings.UiSettingsState
import com.github.avbox.osc.ui.theme.LiquidGlassState
import com.github.avbox.osc.util.ActivityStack
import com.github.avbox.osc.boot.BootGuard
import com.github.avbox.osc.util.HistoryHelper
import com.github.avbox.osc.util.HomeSettings
import com.github.avbox.osc.util.KV
import com.github.avbox.osc.util.KVKeys
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import kotlinx.coroutines.launch

private enum class AppTab(@StringRes val labelRes: Int, @DrawableRes val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_tab_home),
    RECORDS(R.string.tab_records, R.drawable.ic_tab_records),
    FOLLOWING(R.string.tab_following, R.drawable.ic_tab_following),
    SETTINGS(R.string.tab_settings, R.drawable.ic_tab_mine),
}

@Composable
fun MainScreen() {
    LaunchedEffect(Unit) { AppBootstrap.start() }
    val boot by AppBootstrap.state.collectAsState()
    Box(modifier = Modifier.fillMaxSize()) {
        MainContent()
        if (boot is AppBootstrap.Boot.Error) {
            BootErrorDialog((boot as AppBootstrap.Boot.Error).msg)
        }
    }
}

@Composable
private fun BootErrorDialog(msg: String) {
    AVBoxAlertDialog(
        onDismissRequest = {},
        dismissible = false,
        title = { Text(stringResource(R.string.config_load_failed)) },
        text = { Text(msg) },
        confirmButton = {
            val dismissThen = LocalSheetDismissThen.current
            TextButton(onClick = { dismissThen { AppBootstrap.retry() } }) {
                Text(stringResource(R.string.common_retry))
            }
        },
        dismissButton = {
            val dismissThen = LocalSheetDismissThen.current
            TextButton(onClick = { dismissThen { AppBootstrap.continueOffline() } }) {
                Text(stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
private fun MainContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { AppTab.entries.size })
    val homeViewModel: HomeViewModel = viewModel()

    LaunchedEffect(Unit) {
        if (homeViewModel.defaultLiveLaunched) return@LaunchedEffect
        AppBootstrap.state.collect { boot ->
            if (boot is AppBootstrap.Boot.Ready && !homeViewModel.defaultLiveLaunched) {
                homeViewModel.markDefaultLiveLaunched()
                val disabled = BootGuard.takeSafeDisabledNotice()
                if (disabled.isNotEmpty()) {
                    Toast.makeText(context, context.getString(R.string.toast_source_auto_disabled), Toast.LENGTH_LONG).show()
                }
                if (UiSettingsState.config.defaultLoadLive) {
                    context.startActivity(Intent(context, LivePlayActivity::class.java))
                }
            }
        }
    }

    LaunchedEffect(pagerState) {
        withFrameNanos { }
        withFrameNanos { }
        pagerState.scrollBy(1f)
        pagerState.scrollBy(-1f)
    }

    BackHandler {
        if (homeViewModel.onBackPressedOnce()) {
            ActivityStack.getInstance().finishAllActivity()
            ControlManager.get().stopServer()
            (context as? Activity)?.finishAffinity()
        } else {
            Toast.makeText(context, context.getString(R.string.toast_press_again_to_exit), Toast.LENGTH_SHORT).show()
        }
    }

    val sheetHost = remember { SheetHostState() }
    // 长按托盘按钮弹出的动作菜单：0=首页 1=直播；null 表示未显示。
    var longPressTray by remember { mutableStateOf<Int?>(null) }
    // 被长按按钮在屏幕中的 x 坐标（px），用于把菜单对齐到按钮正上方。
    var longPressAnchorX by remember { mutableFloatStateOf(0f) }
    // 「切换源」从外部拉起首页站点源弹窗的递增计数。
    var openSourceSheetTick by remember { mutableIntStateOf(0) }
    // 「切换接口」拉起换仓弹窗。
    var showRepoSheet by remember { mutableStateOf(false) }
    val navConfig = UiSettingsState.config
    val navAnimationEnabled = !navConfig.navAnimationDisabled

    val selectTab: (Int) -> Unit = { index ->
        scope.launch {
            if (navAnimationEnabled) {
                pagerState.animateScrollToPage(index)
            } else {
                pagerState.scrollToPage(index)
            }
        }
    }
    val liquidGlassConfig = LiquidGlassState.config
    val liquidGlassEnabled = liquidGlassConfig.navbarEnabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val liquidBackdropBgColor = MaterialTheme.colorScheme.surfaceContainer
    val liquidBackdropOnDraw: ContentDrawScope.() -> Unit =
        remember(liquidBackdropBgColor) {
            { drawRect(liquidBackdropBgColor); drawContent() }
        }
    val liquidBackdrop = rememberLayerBackdrop(onDraw = liquidBackdropOnDraw)
    val pauseGlassRecording: () -> Boolean = remember(pagerState, sheetHost) {
        { pagerState.isScrollInProgress || sheetHost.request != null }
    }
    val pauseTopBarRecording: () -> Boolean = remember(pagerState) {
        { pagerState.isScrollInProgress }
    }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val navAxis = NavMetrics.axisFor(currentWindowWidthClass())
    val railMode = navAxis == NavAxis.Vertical
    val surfaceNavVisible = !liquidGlassEnabled
    val navBarsPadding = WindowInsets.navigationBars.asPaddingValues()
    val navBandExtent = NavMetrics.BAND_EXTENT_DP.dp
    val liquidBackdropBounds: (Size) -> Rect? = remember(density, navBandExtent, navAxis) {
        { size ->
            val extentPx = with(density) { navBandExtent.toPx() }
            if (navAxis == NavAxis.Horizontal) {
                Rect(0f, size.height - extentPx, size.width, size.height)
            } else {
                Rect(0f, 0f, extentPx, size.height)
            }
        }
    }
    val navReserve = NavMetrics.reserveDp(liquidGlassEnabled, navAxis).dp
    val pageContentPadding: PaddingValues = when {
        railMode -> PaddingValues(
            start = navReserve + navBarsPadding.calculateStartPadding(layoutDirection),
            bottom = navBarsPadding.calculateBottomPadding(),
        )

        liquidGlassEnabled -> PaddingValues(
            bottom = navBarsPadding.calculateBottomPadding() + navReserve,
        )

        else -> PaddingValues(0.dp)
    }
    // 双托盘 4+1：主托盘为首页/直播/我的/搜索，短剧为独立圆形按钮（短剧与搜索位置已交换）。
    val liveLabel = stringResource(R.string.common_live)
    val searchLabel = stringResource(R.string.common_search)
    val homeLabel = stringResource(R.string.tab_home)
    val settingsLabel = stringResource(R.string.tab_settings)
    val shortDramaLabel = stringResource(R.string.tab_short_drama)
    val glassTabsBase = remember(homeLabel, liveLabel, settingsLabel) {
        listOf(
            GlassTabItem(R.drawable.ic_tab_home, homeLabel),
            GlassTabItem(R.drawable.ic_live_fab, liveLabel),
            GlassTabItem(R.drawable.ic_tab_mine, settingsLabel),
        )
    }
    // 搜索/短剧为普通 tab：默认蓝色、选中粉红+圆形玻璃（与首页/直播/设置一致）。
    // 二者点击后跳独立页面，本身不会成为托盘选中页，故默认恒为蓝色。
    val searchGlassTab = GlassTabItem(
        iconRes = R.drawable.ic_nav_search,
        label = searchLabel,
    )
    val shortDramaGlassTab = GlassTabItem(
        iconRes = R.drawable.ic_short_drama,
        label = shortDramaLabel,
    )
    // 横屏（手机底栏）：托盘第 4 位为搜索，短剧移到右侧独立圆钮。
    val glassTabs = glassTabsBase + searchGlassTab
    // 竖屏（侧栏）：无独立圆钮，托盘第 4 位保持短剧，避免短剧入口丢失。
    val railGlassTabs = glassTabsBase + shortDramaGlassTab
    val openSearch: () -> Unit = remember(context) {
        { context.startActivity(Intent(context, SearchActivity::class.java)) }
    }
    val openLive: () -> Unit = remember(context) {
        { context.startActivity(Intent(context, LivePlayActivity::class.java)) }
    }
    // 短剧入口：在同一个 APK 内启动红果短剧主界面（红果功能已并入本应用）。
    val openShortDrama: () -> Unit = remember(context) {
        {
            val intent = Intent(context, com.hongguo.android.MainActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }
    // 长按托盘「首页」/「直播」按钮（槽位 0/1）弹出动作菜单。
    val onTrayLongClick: (Int, Float) -> Unit = { index, anchorX ->
        if (index == 0 || index == 1) {
            longPressTray = index
            longPressAnchorX = anchorX
        }
    }
    // 托盘槽位：0=首页 1=直播 2=我的
    fun pageToTrayIndex(page: Int): Int =
        if (AppTab.entries.getOrNull(page) == AppTab.SETTINGS) 2 else 0
    CompositionLocalProvider(
        LocalSheetHost provides sheetHost,
        LocalTopBarGlassPauseRecording provides pauseTopBarRecording,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (surfaceNavVisible && !railMode) {
                        ShortNavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            val homeSelected = pagerState.targetPage == AppTab.HOME.ordinal
                            ShortNavigationBarItem(
                                selected = homeSelected,
                                onClick = { selectTab(AppTab.HOME.ordinal) },
                                icon = {
                                    Icon(
                                        painterResource(R.drawable.ic_tab_home),
                                        contentDescription = stringResource(R.string.tab_home),
                                    )
                                },
                                label = if (homeSelected) {
                                    { Text(stringResource(R.string.tab_home)) }
                                } else {
                                    null
                                },
                            )
                            ShortNavigationBarItem(
                                selected = false,
                                onClick = openLive,
                                icon = {
                                    Icon(
                                        painterResource(R.drawable.ic_live_fab),
                                        contentDescription = liveLabel,
                                    )
                                },
                                label = null,
                            )
                            val mineSelected = pagerState.targetPage == AppTab.SETTINGS.ordinal
                            ShortNavigationBarItem(
                                selected = mineSelected,
                                onClick = { selectTab(AppTab.SETTINGS.ordinal) },
                                icon = {
                                    Icon(
                                        painterResource(R.drawable.ic_tab_mine),
                                        contentDescription = stringResource(R.string.tab_settings),
                                    )
                                },
                                label = if (mineSelected) {
                                    { Text(stringResource(R.string.tab_settings)) }
                                } else {
                                    null
                                },
                            )
                            ShortNavigationBarItem(
                                selected = false,
                                onClick = openSearch,
                                icon = {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.ic_nav_search),
                                            contentDescription = searchLabel,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                },
                                label = null,
                            )
                            ShortNavigationBarItem(
                                selected = false,
                                onClick = openShortDrama,
                                icon = {
                                    Icon(
                                        painterResource(R.drawable.ic_short_drama),
                                        contentDescription = shortDramaLabel,
                                    )
                                },
                                label = { Text(shortDramaLabel) },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (liquidGlassEnabled) {
                                Modifier.layerBackdrop(liquidBackdrop, liquidBackdropBounds, pauseGlassRecording)
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = navAnimationEnabled,
                        beyondViewportPageCount = 3,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (liquidGlassEnabled) Modifier else Modifier.padding(innerPadding)),
                    ) { page ->
                        val pageLifecycleOwner = rememberLifecycleOwner(
                            maxLifecycle = if (page == pagerState.targetPage) {
                                Lifecycle.State.RESUMED
                            } else {
                                Lifecycle.State.STARTED
                            }
                        )
                        CompositionLocalProvider(LocalLifecycleOwner provides pageLifecycleOwner) {
                            when (AppTab.entries[page]) {
                                AppTab.HOME -> HomePage(
                                    vm = homeViewModel,
                                    contentPadding = pageContentPadding,
                                    onOpenRecords = { selectTab(AppTab.RECORDS.ordinal) },
                                    quickActionBackdrop = liquidBackdrop,
                                    quickActionGlassConfig = liquidGlassConfig,
                                    quickActionGlassEnabled = liquidGlassEnabled,
                                    openSourceSheetTick = openSourceSheetTick,
                                )
                                AppTab.RECORDS -> RecordsPage(contentPadding = pageContentPadding)
                                AppTab.FOLLOWING -> FollowingPage(contentPadding = pageContentPadding)
                                AppTab.SETTINGS -> SettingsPage(contentPadding = pageContentPadding)
                            }
                        }
                    }
                }
            }
            if (liquidGlassEnabled) {
                val homeHorizontal = HomeSettings.layoutFlow.collectAsStateWithLifecycle().value ==
                    HomeSettings.HomeLayout.Horizontal
                if (navAxis == NavAxis.Horizontal && !homeHorizontal) {
                    val scrimColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(navBandExtent)
                            .align(Alignment.BottomCenter)
                            .background(Brush.verticalGradient(0f to Color.Transparent, 1f to scrimColor)),
                    )
                }
                Box(
                    modifier = if (navAxis == NavAxis.Horizontal) {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp)
                            .padding(bottom = NavMetrics.MARGIN_DP.dp)
                    } else {
                        Modifier
                            .align(Alignment.CenterStart)
                            .windowInsetsPadding(WindowInsets.systemBars)
                            .padding(vertical = 16.dp)
                            .padding(start = NavMetrics.MARGIN_DP.dp)
                    },
                ) {
                    // 双托盘左右靠近、整体居中：左主托盘 + 固定小间距 + 右搜索圆钮。
                    // 搜索圆背景直径与左侧托盘高度一致（均为 64dp）。
                    val trayCircleSize = 64.dp
                    val leftTrayWidth = (NavMetrics.SLOT_MAIN_DP * glassTabs.size + 8).dp
                    if (navAxis == NavAxis.Horizontal) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Box(modifier = Modifier.width(leftTrayWidth)) {
                                FloatingNavBar(
                                    backdrop = liquidBackdrop,
                                    axis = navAxis,
                                    selectedTabIndex = { pageToTrayIndex(pagerState.targetPage) },
                                    onTabSelected = { index ->
                                        when (index) {
                                            1 -> openLive()
                                            2 -> selectTab(AppTab.SETTINGS.ordinal)
                                            3 -> openSearch()
                                            else -> selectTab(AppTab.HOME.ordinal)
                                        }
                                    },
                                    onTabLongClick = onTrayLongClick,
                                    tabs = glassTabs,
                                    config = liquidGlassConfig,
                                    interactive = { true },
                                    actionItem = null,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            // 右侧托盘（短剧）：默认蓝色图标 + 淡圆底；按压时短暂高亮粉红图标 + 粉红圆形玻璃。
                            val searchIsLight = !isSystemInDarkTheme()
                            val shortDramaInteraction = remember { MutableInteractionSource() }
                            val shortDramaPressed by shortDramaInteraction.collectIsPressedAsState()
                            val shortDramaIconTint by animateColorAsState(
                                targetValue = if (shortDramaPressed) ShortDramaSelectedTint else ShortDramaDefaultTint,
                                animationSpec = tween(140),
                                label = "shortDramaIconTint",
                            )
                            val shortDramaSurfaceAlpha by animateColorAsState(
                                targetValue = if (shortDramaPressed) {
                                    ShortDramaSelectedTint.copy(0.18f)
                                } else {
                                    (if (searchIsLight) Color.Black else Color.White).copy(0.06f)
                                },
                                animationSpec = tween(140),
                                label = "shortDramaSurface",
                            )
                            Box(
                                modifier = Modifier
                                    .size(trayCircleSize)
                                    .clip(CircleShape)
                                    .drawBackdrop(
                                        backdrop = liquidBackdrop,
                                        shape = { CircleShape },
                                        effects = {
                                            colorControls(
                                                brightness = liquidGlassConfig.contentBrightness,
                                                contrast = liquidGlassConfig.contentContrast,
                                                saturation = liquidGlassConfig.contentSaturation,
                                            )
                                            blur(liquidGlassConfig.blurDp.dp.toPx())
                                            lens(
                                                liquidGlassConfig.distortionDp.dp.toPx(),
                                                liquidGlassConfig.distortionDp.dp.toPx(),
                                                chromaticAberration = liquidGlassConfig.dispersion,
                                            )
                                        },
                                        highlight = {
                                            Highlight.Default.copy(alpha = if (shortDramaPressed) 1f else 0.35f)
                                        },
                                        onDrawSurface = {
                                            drawRect(shortDramaSurfaceAlpha)
                                        },
                                    )
                                    .clickable(
                                        interactionSource = shortDramaInteraction,
                                        indication = null,
                                        onClick = openShortDrama,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_short_drama),
                                    contentDescription = shortDramaLabel,
                                    tint = shortDramaIconTint,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    } else {
                        FloatingNavBar(
                            backdrop = liquidBackdrop,
                            axis = navAxis,
                            selectedTabIndex = { pageToTrayIndex(pagerState.targetPage) },
                            onTabSelected = { index ->
                                when (index) {
                                    1 -> openLive()
                                    2 -> selectTab(AppTab.SETTINGS.ordinal)
                                    3 -> openShortDrama()
                                    else -> selectTab(AppTab.HOME.ordinal)
                                }
                            },
                            onTabLongClick = onTrayLongClick,
                            tabs = railGlassTabs,
                            config = liquidGlassConfig,
                            interactive = { true },
                            actionItem = null,
                        )
                    }
                }
            }
                if (surfaceNavVisible && railMode) {
                    NavigationRail(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.systemBars),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        NavigationRailItem(
                            selected = pagerState.currentPage == AppTab.HOME.ordinal,
                            onClick = { selectTab(AppTab.HOME.ordinal) },
                            icon = {
                                Icon(
                                    painterResource(R.drawable.ic_tab_home),
                                    contentDescription = stringResource(R.string.tab_home),
                                )
                            },
                            label = { Text(stringResource(R.string.tab_home)) },
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = openLive,
                            icon = {
                                Icon(
                                    painterResource(R.drawable.ic_live_fab),
                                    contentDescription = liveLabel,
                                )
                            },
                            label = { Text(liveLabel) },
                        )
                        NavigationRailItem(
                            selected = pagerState.currentPage == AppTab.SETTINGS.ordinal,
                            onClick = { selectTab(AppTab.SETTINGS.ordinal) },
                            icon = {
                                Icon(
                                    painterResource(R.drawable.ic_tab_mine),
                                    contentDescription = stringResource(R.string.tab_settings),
                                )
                            },
                            label = { Text(stringResource(R.string.tab_settings)) },
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = openSearch,
                            icon = {
                                Icon(
                                    painterResource(R.drawable.ic_nav_search),
                                    contentDescription = searchLabel,
                                )
                            },
                            label = { Text(searchLabel) },
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = openShortDrama,
                            icon = {
                                Icon(
                                    painterResource(R.drawable.ic_short_drama),
                                    contentDescription = shortDramaLabel,
                                )
                            },
                            label = { Text(shortDramaLabel) },
                        )
                    }
                }

            if (longPressTray != null) {
                val isHome = longPressTray == 0
                val actions = if (isHome) {
                    listOf(
                        GlassMenuAction(
                            label = stringResource(R.string.config_add_subscribe),
                            iconRes = R.drawable.ic_subscribe_add,
                        ) {
                            longPressTray = null
                            ConfigManageActivity.start(context, ConfigMode.Vod)
                        },
                        GlassMenuAction(
                            label = stringResource(R.string.home_quick_switch_source),
                            iconRes = R.drawable.ic_detail_switch_source,
                        ) {
                            longPressTray = null
                            openSourceSheetTick++
                        },
                        GlassMenuAction(
                            label = stringResource(R.string.home_quick_switch_api),
                            iconRes = R.drawable.ic_switch_repo,
                        ) {
                            longPressTray = null
                            showRepoSheet = true
                        },
                    )
                } else {
                    listOf(
                        GlassMenuAction(
                            label = stringResource(R.string.config_add_live_source),
                            iconRes = R.drawable.ic_config_live,
                        ) {
                            longPressTray = null
                            ConfigManageActivity.start(context, ConfigMode.Live)
                        },
                    )
                }
                GlassActionMenu(
                    actions = actions,
                    anchorX = longPressAnchorX,
                    onDismissRequest = { longPressTray = null },
                )
            }

            if (showRepoSheet) {
                val repoEntries = HistoryHelper.getApiLines().map { raw ->
                    VodLineOption(
                        name = HistoryHelper.apiLineName(raw),
                        url = HistoryHelper.apiLineUrl(raw),
                    )
                }
                VodLinePickerSheet(
                    entries = repoEntries,
                    currentUrl = KV.get(KVKeys.API_URL, ""),
                    onDismissRequest = { showRepoSheet = false },
                    onSelect = { url ->
                        AppBootstrap.switchVodSubscription(url)
                        showRepoSheet = false
                        Toast.makeText(context, "已切换接口", Toast.LENGTH_SHORT).show()
                    },
                )
            }
            SheetHost(sheetHost)
        }
    }
}

// 底部托盘短剧圆钮配色：默认蓝（与 NavTabItem 未选中色一致），按压/选中粉红（与选中色一致）。
private val ShortDramaDefaultTint = Color(0xFF0A77F0)
private val ShortDramaSelectedTint = Color(0xFFFE2D55)
