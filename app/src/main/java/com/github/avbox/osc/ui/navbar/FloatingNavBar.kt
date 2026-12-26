package com.github.avbox.osc.ui.navbar

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.github.avbox.osc.ui.theme.LiquidGlassConfig
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.capsule.ContinuousCapsule
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

enum class NavAxis { Horizontal, Vertical }

data class GlassTabItem(
    val iconRes: Int,
    val label: String,
    val standalone: Boolean = false,
    /** 保留图标原始颜色（如红果品牌 SVG），不做主题着色。 */
    val preserveTint: Boolean = false,
    /** 外部跳转类条目始终显示文字标签。 */
    val alwaysShowLabel: Boolean = false,
)

private val LocalNavTabScale = staticCompositionLocalOf { { 1f } }

private fun Modifier.crossAxisSize(axis: NavAxis, length: Dp): Modifier =
    if (axis == NavAxis.Horizontal) height(length) else width(length)

private fun Modifier.mainAxisLength(axis: NavAxis, length: Dp): Modifier =
    if (axis == NavAxis.Horizontal) width(length) else height(length)

private fun Modifier.mainAxisStretch(axis: NavAxis): Modifier =
    if (axis == NavAxis.Horizontal) fillMaxWidth() else this

private fun Modifier.mainAxisPadding(axis: NavAxis, value: Dp): Modifier =
    if (axis == NavAxis.Horizontal) padding(horizontal = value) else padding(vertical = value)

private fun GraphicsLayerScope.setMainAxisTranslation(axis: NavAxis, value: Float) {
    if (axis == NavAxis.Horizontal) translationX = value else translationY = value
}

@Composable
private fun NavContainer(
    axis: NavAxis,
    modifier: Modifier,
    horizontalContent: @Composable RowScope.() -> Unit,
    verticalContent: @Composable ColumnScope.() -> Unit,
) {
    if (axis == NavAxis.Horizontal) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            content = horizontalContent,
        )
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            content = verticalContent,
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FloatingNavBar(
    modifier: Modifier = Modifier,
    backdrop: Backdrop,
    axis: NavAxis,
    selectedTabIndex: () -> Int,
    onTabSelected: (Int) -> Unit,
    onTabLongClick: (Int, Float) -> Unit = { _, _ -> },
    onReselected: (Int) -> Unit = {},
    tabs: List<GlassTabItem>,
    config: LiquidGlassConfig,
    interactive: () -> Boolean = { true },
    actionItem: GlassTabItem? = null,
    onActionClick: () -> Unit = {},
) {
    val tabsCount = tabs.size
    val actionSlot = actionItem?.let { NavMetrics.actionSlotFor(tabsCount) }
    val slotCount = tabsCount + if (actionItem != null) 1 else 0
    val isLightTheme = !isSystemInDarkTheme()
    val isBlurEnabled = config.navbarEnabled
    val isHorizontal = axis == NavAxis.Horizontal

    // 选中圆形高亮层会通过 tabsBackdrop 采样并把图标 tint 成此色；
    // 选中态为玫粉，故高亮圆着色固定为玫粉 #FE2D55，与 NavTabItem 选中色一致。
    val accentColor = Color(0xFFFE2D55)
    val containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(
        alpha = if (isBlurEnabled) 0.4f * config.containerAlphaScale else 1f
    )

    val tabsBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val animationScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = if (isHorizontal) Alignment.CenterStart else Alignment.TopCenter
    ) {
        val totalStridePx = if (isHorizontal) {
            if (constraints.maxWidth == Constraints.Infinity) 0f else constraints.maxWidth.toFloat()
        } else {
            with(density) { (NavMetrics.SLOT_MAIN_DP * slotCount + 8).dp.toPx() }
        }
        val slotStridePx =
            if (totalStridePx > 0f) (totalStridePx - with(density) { 8f.dp.toPx() }) / slotCount else 0f
        val maxSlotPosition = (slotCount - 1).toFloat()

        val offsetAnimation = remember { Animatable(0f) }
        val panelOffset by remember(density, totalStridePx) {
            derivedStateOf {
                if (totalStridePx == 0f) {
                    0f
                } else {
                    val fraction = (offsetAnimation.value / totalStridePx).fastCoerceIn(-1f, 1f)
                    with(density) {
                        4f.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                    }
                }
            }
        }

        var currentIndex by remember(selectedTabIndex) { mutableIntStateOf(selectedTabIndex()) }

        // 命中层在 root 中的左边缘 x，用于把长按槽位的屏幕中心坐标传给菜单做水平对齐。
        var layerLeftPx by remember { mutableFloatStateOf(0f) }

        val currentOnTabSelected by rememberUpdatedState(onTabSelected)
        val currentOnTabLongClick by rememberUpdatedState(onTabLongClick)
        val currentOnReselected by rememberUpdatedState(onReselected)
        val currentOnActionClick by rememberUpdatedState(onActionClick)
        val currentInteractive by rememberUpdatedState(interactive)

        class DampedDragAnimationHolder {
            var instance: DampedDragAnimation? = null
        }
        val dampedDragAnimationHolder = remember { DampedDragAnimationHolder() }

        val dampedDragAnimation = remember(
            animationScope, tabsCount, slotCount, density, slotStridePx, isHorizontal, isLtr
        ) {
            DampedDragAnimation(
                animationScope = animationScope,
                initialValue = NavMetrics.slotIndexOfTab(selectedTabIndex(), actionSlot).toFloat(),
                valueRange = 0f..maxOf(slotCount - 1, 0).toFloat(),
                visibilityThreshold = 0.001f,
                initialScale = 1f,
                pressedScale = 78f / 56f,
                canDrag = { layerOffset ->
                    val animation = dampedDragAnimationHolder.instance
                        ?: return@DampedDragAnimation true
                    if (slotStridePx <= 0f) return@DampedDragAnimation false
                    val posInLayer = if (isHorizontal) layerOffset.x else layerOffset.y
                    val contentExtent = slotStridePx * slotCount
                    val rtl = isHorizontal && !isLtr
                    val base = if (rtl) contentExtent - slotStridePx else 0f
                    val translation =
                        animation.value.coerceIn(0f, maxSlotPosition) * slotStridePx *
                            (if (rtl) -1f else 1f)
                    base + translation + posInLayer in 0f..contentExtent
                },
                onDragStarted = {},
                onDragStopped = {
                    val slot = targetValue.fastRoundToInt().fastCoerceIn(0, slotCount - 1)
                    val page = NavMetrics.tabIndexOfSlot(slot, actionSlot)
                    currentIndex = page
                    animateToValue(NavMetrics.slotIndexOfTab(page, actionSlot).toFloat())
                    if (page != selectedTabIndex()) {
                        currentOnTabSelected(page)
                    } else {
                        currentOnReselected(page)
                    }
                    animationScope.launch {
                        offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f))
                    }
                },
                onDrag = { _, dragAmount ->
                    if (slotStridePx > 0f) {
                        val dragAlongAxis = if (isHorizontal) dragAmount.x else dragAmount.y
                        val direction = if (isHorizontal && !isLtr) -1f else 1f
                        updateValue(
                            (targetValue + dragAlongAxis / slotStridePx * direction)
                                .fastCoerceIn(0f, (slotCount - 1).toFloat())
                        )
                        animationScope.launch {
                            offsetAnimation.snapTo(offsetAnimation.value + dragAlongAxis)
                        }
                    }
                },
                enabled = { currentInteractive() }
            ).also { dampedDragAnimationHolder.instance = it }
        }

        LaunchedEffect(selectedTabIndex, dampedDragAnimation) {
            snapshotFlow { selectedTabIndex() }.collectLatest { index ->
                currentIndex = index
                dampedDragAnimation.animateToValue(
                    NavMetrics.slotIndexOfTab(index, actionSlot).toFloat()
                )
            }
        }

        val interactiveHighlight =
            if (isBlurEnabled &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                slotStridePx > 0f
            ) {
                remember(animationScope, slotStridePx) {
                    InteractiveHighlight(
                        animationScope = animationScope,
                        enabled = { currentInteractive() },
                        position = { size, _ ->
                            val stride =
                                (dampedDragAnimation.value.coerceIn(0f, maxSlotPosition) + 0.5f) *
                                    slotStridePx + panelOffset
                            if (isHorizontal) {
                                Offset(
                                    if (isLtr) stride else size.width - stride,
                                    size.height / 2f
                                )
                            } else {
                                Offset(size.width / 2f, stride)
                            }
                        }
                    )
                }
            } else {
                null
            }

        NavContainer(
            axis = axis,
            modifier = Modifier
                .graphicsLayer { setMainAxisTranslation(axis, panelOffset) }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { ContinuousCapsule },
                    effects = {
                        if (isBlurEnabled) {
                            colorControls(
                                brightness = config.contentBrightness,
                                contrast = config.contentContrast,
                                saturation = config.contentSaturation,
                            )
                            blur(config.blurDp.dp.toPx())
                            lens(
                                config.distortionDp.dp.toPx(),
                                config.distortionDp.dp.toPx(),
                                chromaticAberration = config.dispersion,
                            )
                        }
                    },
                    highlight = {
                        Highlight.Default.copy(alpha = if (isBlurEnabled) 1f else 0f)
                    },
                    shadow = {
                        Shadow.Default.copy(
                            color = Color.Black.copy(if (isLightTheme) 0.1f else 0.2f)
                        )
                    },
                    layerBlock = {
                        if (isBlurEnabled) {
                            val progress = dampedDragAnimation.pressProgress
                            val mainAxisExtent = if (isHorizontal) size.width else size.height
                            val scale = lerp(1f, 1f + 16f.dp.toPx() / mainAxisExtent, progress)
                            scaleX = scale
                            scaleY = scale
                        }
                    },
                    onDrawSurface = { drawRect(containerColor) }
                )
                .then(interactiveHighlight?.modifier ?: Modifier)
                .crossAxisSize(axis, 64.dp)
                .mainAxisStretch(axis)
                .padding(4.dp),
            horizontalContent = {
                NavSlotsRow(
                    tabs = tabs,
                    actionItem = actionItem,
                    actionSlot = actionSlot,
                    selectedTabIndex = selectedTabIndex,
                    onTabSelected = onTabSelected,
                    onTabLongClick = currentOnTabLongClick,
                    onActionClick = onActionClick,
                    interactive = interactive,
                )
            },
            verticalContent = {
                NavSlotsColumn(
                    tabs = tabs,
                    actionItem = actionItem,
                    actionSlot = actionSlot,
                    selectedTabIndex = selectedTabIndex,
                    onTabSelected = onTabSelected,
                    onTabLongClick = currentOnTabLongClick,
                    onActionClick = onActionClick,
                    interactive = interactive,
                )
            },
        )

        CompositionLocalProvider(
            LocalNavTabScale provides {
                if (isBlurEnabled) {
                    lerp(1f, 1.2f, dampedDragAnimation.pressProgress)
                } else {
                    1f
                }
            }
        ) {
            NavContainer(
                axis = axis,
                modifier = Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer { setMainAxisTranslation(axis, panelOffset) }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { ContinuousCapsule },
                        effects = {
                            if (isBlurEnabled) {
                                val progress = dampedDragAnimation.pressProgress
                                colorControls(
                                    brightness = config.contentBrightness,
                                    contrast = config.contentContrast,
                                    saturation = config.contentSaturation,
                                )
                                blur(config.blurDp.dp.toPx())
                                lens(
                                    config.distortionDp.dp.toPx() * progress,
                                    config.distortionDp.dp.toPx() * progress
                                )
                            }
                        },
                        highlight = {
                            val progress = dampedDragAnimation.pressProgress
                            Highlight.Default.copy(alpha = if (isBlurEnabled) progress else 0f)
                        },
                        onDrawSurface = { drawRect(containerColor) }
                    )
                    .then(interactiveHighlight?.modifier ?: Modifier)
                    .crossAxisSize(axis, 56.dp)
                    .mainAxisStretch(axis)
                    .mainAxisPadding(axis, 4.dp)
                    .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                horizontalContent = {
                NavSlotsRow(
                    tabs = tabs,
                    actionItem = actionItem,
                    actionSlot = actionSlot,
                    selectedTabIndex = selectedTabIndex,
                    onTabSelected = onTabSelected,
                    onTabLongClick = currentOnTabLongClick,
                    onActionClick = onActionClick,
                    interactive = interactive,
                )
            },
            verticalContent = {
                NavSlotsColumn(
                    tabs = tabs,
                    actionItem = actionItem,
                    actionSlot = actionSlot,
                    selectedTabIndex = selectedTabIndex,
                    onTabSelected = onTabSelected,
                    onTabLongClick = currentOnTabLongClick,
                    onActionClick = onActionClick,
                    interactive = interactive,
                )
            },
        )
        }

        if (slotStridePx > 0f) {
        Box(
            Modifier
                .mainAxisPadding(axis, 4.dp)
                .graphicsLayer {
                    val contentStride = totalStridePx - with(density) { 8f.dp.toPx() }
                    val singleTabStride = contentStride / slotCount
                    val circlePx = with(density) { 52f.dp.toPx() }
                    // 选中高亮为正圆，需在槽位内水平/垂直居中；缩小到 52dp 让四周留白相等且略大
                    val centerOffset = (singleTabStride - circlePx) / 2f
                    val progressOffset =
                        dampedDragAnimation.value.coerceIn(0f, maxSlotPosition) * singleTabStride + centerOffset
                    val rtlFlipped = isHorizontal && !isLtr
                    setMainAxisTranslation(
                        axis,
                        if (rtlFlipped) -progressOffset + panelOffset else progressOffset + panelOffset
                    )
                }
                .then(interactiveHighlight?.gestureModifier ?: Modifier)
                .then(dampedDragAnimation.modifier)
                .drawBackdrop(
                    backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                    shape = { CircleShape },
                    effects = {
                        if (isBlurEnabled) {
                            val progress = dampedDragAnimation.pressProgress
                            lens(10f.dp.toPx() * progress, 14f.dp.toPx() * progress, true)
                        }
                    },
                    highlight = {
                        val progress = dampedDragAnimation.pressProgress
                        Highlight.Default.copy(alpha = if (isBlurEnabled) progress else 0f)
                    },
                    shadow = {
                        val progress = dampedDragAnimation.pressProgress
                        Shadow(alpha = if (isBlurEnabled) progress else 0f)
                    },
                    innerShadow = {
                        val progress = dampedDragAnimation.pressProgress
                        InnerShadow(
                            radius = 8f.dp * progress,
                            alpha = if (isBlurEnabled) progress else 0f
                        )
                    },
                    layerBlock = {
                        scaleX = dampedDragAnimation.scaleX
                        scaleY = dampedDragAnimation.scaleY
                        val velocity = dampedDragAnimation.velocity / 10f
                        val stretch = 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                        val squash = 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        if (isHorizontal) {
                            scaleX /= stretch
                            scaleY *= squash
                        } else {
                            scaleY /= stretch
                            scaleX *= squash
                        }
                    },
                    onDrawSurface = {
                        val progress = if (isBlurEnabled) dampedDragAnimation.pressProgress else 0f
                        drawRect(
                            if (isLightTheme) Color.Black.copy(0.1f)
                            else Color.White.copy(0.1f),
                            alpha = 1f - progress
                        )
                        drawRect(Color.Black.copy(alpha = 0.03f * progress))
                    }
                )
                .crossAxisSize(axis, 52.dp)
                .mainAxisLength(axis, 52.dp)
        )
        }

        // 透明命中层：置于最上方，独立用 detectTapGestures 检测长按。
        // 底层 DampedDragAnimation 的 pointerInput 与双层 backdrop 录制层会抢先接收触摸序列，
        // 导致 NavTabItem 内的 combinedClickable 收不到完整的长按事件。
        // 普通点击不消费事件，仍交给下方 NavTabItem.clickable 正常处理。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(NavMetrics.BAR_CROSS_DP.dp)
                .onGloballyPositioned { layerLeftPx = it.positionInRoot().x }
                .pointerInput(slotCount, actionSlot, isLtr) {
                    val paddingPx = with(density) { 4.dp.toPx() }
                    val usable = size.width.toFloat() - paddingPx * 2f
                    val slotWidth = if (slotCount > 0) usable / slotCount else usable
                    fun slotAt(offset: Offset): Int {
                        if (usable <= 0f) return 0
                        return ((offset.x - paddingPx) / slotWidth)
                            .toInt()
                            .coerceIn(0, slotCount - 1)
                    }
                    detectTapGestures(
                        onLongPress = { offset ->
                            if (!currentInteractive()) return@detectTapGestures
                            val slot = slotAt(offset)
                            val index = NavMetrics.tabIndexOfSlot(slot, actionSlot)
                            // 槽位中心相对命中层的 x，加上命中层在 root 中的左边缘即为屏幕坐标。
                            val slotCenterPx =
                                layerLeftPx + paddingPx + (slot + 0.5f) * slotWidth
                            currentOnTabLongClick(index, slotCenterPx)
                        },
                        // 命中层会消费普通点击，这里手动分发，保持与普通 clickable 一致的行为。
                        onTap = { offset ->
                            if (!currentInteractive()) return@detectTapGestures
                            val slot = slotAt(offset)
                            if (actionItem != null && slot == actionSlot) {
                                currentOnActionClick()
                            } else {
                                currentOnTabSelected(
                                    NavMetrics.tabIndexOfSlot(slot, actionSlot)
                                )
                            }
                        },
                    )
                }
        )
    }
}

@Composable
private fun RowScope.NavSlotsRow(
    tabs: List<GlassTabItem>,
    actionItem: GlassTabItem?,
    actionSlot: Int?,
    selectedTabIndex: () -> Int,
    onTabSelected: (Int) -> Unit,
    onTabLongClick: (Int, Float) -> Unit,
    onActionClick: () -> Unit,
    interactive: () -> Boolean,
) {
    val currentIndex = selectedTabIndex()
    val enabled = interactive()
    repeat(tabs.size + if (actionItem != null) 1 else 0) { slot ->
        if (actionItem != null && slot == actionSlot) {
            NavTabItem(
                tab = actionItem,
                selected = false,
                enabled = enabled,
                onClick = onActionClick,
                role = Role.Button,
                modifier = Modifier.fillMaxHeight().weight(1f),
            )
        } else {
            val index = NavMetrics.tabIndexOfSlot(slot, actionSlot)
            NavTabItem(
                tab = tabs[index],
                selected = index == currentIndex,
                enabled = enabled,
                onClick = { onTabSelected(index) },
                onLongClick = { onTabLongClick(index, 0f) },
                modifier = Modifier.fillMaxHeight().weight(1f),
            )
        }
    }
}

@Composable
private fun ColumnScope.NavSlotsColumn(
    tabs: List<GlassTabItem>,
    actionItem: GlassTabItem?,
    actionSlot: Int?,
    selectedTabIndex: () -> Int,
    onTabSelected: (Int) -> Unit,
    onTabLongClick: (Int, Float) -> Unit,
    onActionClick: () -> Unit,
    interactive: () -> Boolean,
) {
    val currentIndex = selectedTabIndex()
    val enabled = interactive()
    repeat(tabs.size + if (actionItem != null) 1 else 0) { slot ->
        if (actionItem != null && slot == actionSlot) {
            NavTabItem(
                tab = actionItem,
                selected = false,
                enabled = enabled,
                onClick = onActionClick,
                role = Role.Button,
                modifier = Modifier.fillMaxWidth().height(NavMetrics.SLOT_MAIN_DP.dp),
            )
        } else {
            val index = NavMetrics.tabIndexOfSlot(slot, actionSlot)
            NavTabItem(
                tab = tabs[index],
                selected = index == currentIndex,
                enabled = enabled,
                onClick = { onTabSelected(index) },
                onLongClick = { onTabLongClick(index, 0f) },
                modifier = Modifier.fillMaxWidth().height(NavMetrics.SLOT_MAIN_DP.dp),
            )
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun NavTabItem(
    tab: GlassTabItem,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier,
    role: Role = Role.Tab,
) {
    val scale = LocalNavTabScale.current
    // 选中：玫粉 #FE2D55；未选中：参考图浅蓝 #0A77F0
    val unselectedTint = Color(0xFF0A77F0)
    val selectedTint = Color(0xFFFE2D55)
    val iconColor = if (selected) selectedTint else unselectedTint
    val textColor = iconColor
    Column(
        modifier = modifier
            .clip(ContinuousCapsule)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        enabled = enabled,
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                } else {
                    Modifier.clickable(
                        enabled = enabled,
                        interactionSource = null,
                        indication = null,
                        role = role,
                        onClick = onClick,
                    )
                }
            )
            .graphicsLayer {
                val currentScale = scale()
                scaleX = currentScale
                scaleY = currentScale
            },
        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (tab.standalone) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(tab.iconRes),
                    contentDescription = tab.label,
                    tint = if (tab.preserveTint) Color.Unspecified else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp),
                )
            }
        } else {
            Icon(
                painter = painterResource(tab.iconRes),
                contentDescription = null,
                tint = if (tab.preserveTint) Color.Unspecified else iconColor,
                modifier = Modifier.size(24.dp)
            )
        }
        if (selected || tab.alwaysShowLabel) {
            Text(
                text = tab.label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                maxLines = 1
            )
        }
    }
}
