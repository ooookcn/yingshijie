package com.github.avbox.osc.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.ui.theme.LiquidGlassConfig
import com.kyant.backdrop.Backdrop
import kotlin.math.cos
import kotlin.math.sin

data class QuickAction(
    val label: String,
    @DrawableRes val icon: Int,
    val onClick: () -> Unit,
)

// + 按钮、展开的图标钮与文字标签由紫色改为蓝色系（参考图蓝 #0A77F0）
private val QuickAccentStart = Color(0xFF0A77F0)
private val QuickAccentEnd = Color(0xFF0064D8)
private val QuickGradient = Brush.linearGradient(listOf(QuickAccentStart, QuickAccentEnd))

// + 钮缩小一点（40dp），三个旋转点放大一点并改为三色搭配
private val PlusButtonSize = 40.dp
private val LabelBoxWidth = 64.dp
private val OrbitRadius = 29f
private val OrbitDotSize = 7.dp
private val OrbitDotColors = listOf(
    Color(0xFFC54BD8), // 紫色（原浅蓝改为紫色）
    Color(0xFFFE2D55), // 参考图玫粉
    Color.White, // 白色（原金色改为白色）
)

@Composable
fun HomeQuickActions(
    expanded: Boolean,
    onToggle: () -> Unit,
    onDismiss: () -> Unit,
    bottomPadding: Dp,
    items: List<QuickAction>,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    glassConfig: LiquidGlassConfig? = null,
    glassEnabled: Boolean = false,
) {
    val useGlass = glassEnabled && glassConfig != null
    val isLightTheme = !isSystemInDarkTheme()
    // 与底部托盘统一的磨砂玻璃观感：半透明底色 + 高光描边 + 轻微阴影。
    // 注意：这里不复用 liquidBackdrop 做嵌套 drawBackdrop——快捷菜单位于录制层内部，
    // 对同一 backdrop 二次采样会在 RenderThread 触发原生 SIGSEGV（雷电模拟器复现）。
    // 半透明方案能透出背后海报、视觉与托盘一致，且不触发 GPU 原生崩溃。
    val glassSurfaceAlpha = if (isLightTheme) 0.30f else 0.22f
    val glassSurfaceColor = if (isLightTheme) Color.White else Color.Black
    val glassBorderColor = if (isLightTheme) Color.White.copy(0.55f) else Color.White.copy(0.20f)
    fun Modifier.quickGlassShape(): Modifier =
        if (useGlass) {
            this
                .shadow(4.dp, CircleShape, spotColor = Color.Black.copy(0.18f))
                .background(glassSurfaceColor.copy(glassSurfaceAlpha), CircleShape)
                .border(1.dp, glassBorderColor, CircleShape)
        } else {
            this.background(QuickGradient)
        }
    // + 钮只保留圆形描边，不绘制半透明填充底，直接透出后面的海报画面。
    fun Modifier.quickGlassOutlineOnly(): Modifier =
        this.border(
            width = 1.dp,
            color = if (useGlass) glassBorderColor else QuickAccentStart.copy(0.65f),
            shape = CircleShape,
        )
    val quickIconTint = if (useGlass) Color(0xFF0A77F0) else Color.White
    val progress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f),
        label = "homeQuickActionsProgress",
    )
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f),
        label = "homeQuickActionsRotation",
    )
    val orbitTransition = rememberInfiniteTransition(label = "homeQuickActionsOrbit")
    val orbitRotation by orbitTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "homeQuickActionsOrbitRotation",
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (progress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(progress * 0.14f)
                    .background(Color.Black)
                    .clickable { onDismiss() },
            )
        }

        // 统一锚点：+ 与 5 个按钮都用 BottomEnd 对齐到同一父容器角落。
        // 图标钮、文字、+ 钮各自独立定位，图标钮带 clip（圆形底色），文字在其外不被裁剪。
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomPadding),
        ) {
            items.forEachIndexed { index, action ->
                // + 为圆心：5 个按钮在向左的 180° 半圆上均匀分布，间隔 45°
                // （正上 -90° → 左上 -135° → 正左 -180° → 左下 -225° → 正下 -270°）。
                val angleRad = Math.toRadians((-90f - index * 45f).toDouble())
                val radius = 96f
                val dx = (cos(angleRad) * radius * progress).dp
                val dy = (sin(angleRad) * radius * progress).dp
                // 图标钮与 + 钮同为 BottomEnd 锚点、同为 PlusButtonSize，故 offset(dx,dy) 即两圆心真实位移。
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = dx, y = dy)
                        .alpha(progress)
                        .graphicsLayer {
                            val scale = 0.55f + 0.45f * progress
                            scaleX = scale
                            scaleY = scale
                        }
                        .size(PlusButtonSize)
                        .clip(CircleShape)
                        .quickGlassShape()
                        .clickable(enabled = expanded) {
                            action.onClick()
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(action.icon),
                        contentDescription = action.label,
                        tint = quickIconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                // 文字独立放置、不被图标的 clip 裁剪，紫色无背景。
                // 居中：文字中心须对齐图标钮圆心（圆心 x = 父右 - 半径 + dx）。
                // 文字框宽 LabelBox=64dp，BottomEnd 锚点右边缘在「父右 + offsetX」，
                // 故 offsetX = dx + LabelBox/2 - 半径，配合 textAlign=Center 即水平居中。
                Text(
                    text = action.label,
                    color = QuickAccentStart,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .width(LabelBoxWidth)
                        .offset(x = dx + LabelBoxWidth / 2 - PlusButtonSize / 2, y = dy + 26.dp)
                        .alpha(progress)
                        .graphicsLayer {
                            val scale = 0.55f + 0.45f * progress
                            scaleX = scale
                            scaleY = scale
                        },
                )
            }

            // 收起态：+ 外围的旋转小点。
            // 关键点：轨道容器必须与 + 按钮同为 BottomEnd 锚点、同尺寸、无额外 offset，
            // 这样容器圆心才与 + 圆心重合，三个点才是真正"围绕 +"旋转，而不是围绕自身偏移后的假圆心。
            if (progress < 0.99f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(PlusButtonSize)
                        .graphicsLayer {
                            rotationZ = orbitRotation
                            alpha = 1f - progress
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    OrbitDotColors.forEachIndexed { index, color ->
                        val rad = Math.toRadians((index * 120f).toDouble())
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(
                                    x = (cos(rad) * OrbitRadius).dp,
                                    y = (sin(rad) * OrbitRadius).dp,
                                )
                                .size(OrbitDotSize)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }
            }
            // + 钮：BottomEnd 锚点、与图标钮同基准，精确为半圆圆心。
            // 内圈不画填充背景，仅保留白色圆形描边 + 蓝色加号，海报可完整透出。
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(PlusButtonSize)
                    .clip(CircleShape)
                    .quickGlassOutlineOnly()
                    .clickable { onToggle() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = quickIconTint,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = rotation },
                )
            }
        }
    }
}
