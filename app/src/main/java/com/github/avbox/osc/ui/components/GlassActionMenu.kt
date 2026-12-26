package com.github.avbox.osc.ui.components

import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastRoundToInt
import com.github.avbox.osc.ui.theme.ContinuousDialog

data class GlassMenuAction(
    val label: String,
    @DrawableRes val iconRes: Int,
    val onClick: () -> Unit,
)

/**
 * 长按托盘按钮弹出的动作菜单（独立浮层，不走 SheetHost，避免与「换仓」等弹窗抢占单槽位）。
 *
 * 视觉与底部托盘的透明玻璃一致：半透明底色 + 高光描边 + 圆角。
 * 不使用 drawBackdrop —— 本浮层可能位于 layerBackdrop 录制子树附近，对同一 backdrop 二次采样
 * 会触发 RenderThread 原生 SIGSEGV（项目铁律）。
 */
@Composable
fun GlassActionMenu(
    actions: List<GlassMenuAction>,
    anchorX: Float,
    onDismissRequest: () -> Unit,
) {
    BackHandler(enabled = true) { onDismissRequest() }
    val isLight = !isSystemInDarkTheme()
    // 与 HomeQuickActions 的磨砂玻璃一致：浅色偏白、深色偏黑，高光描边。
    val surface = if (isLight) Color.White.copy(0.90f) else Color(0xFF1B1B1F).copy(0.90f)
    val borderColor = if (isLight) Color.White.copy(0.7f) else Color.White.copy(0.22f)
    val scrimColor = Color.Black.copy(0.32f)
    val iconTint = Color(0xFF0A77F0) // 与托盘未选中图标同色（蓝）
    val textColor = MaterialTheme.colorScheme.onSurface

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(scrimColor)
            .clickable(interactionSource = null, indication = null) { onDismissRequest() },
        // 紧贴底部托盘上方（托盘 64dp + 底部外边距 12dp + 留白 8dp）
        contentAlignment = Alignment.BottomCenter,
    ) {
        // 菜单中心水平对齐到被长按的托盘按钮；夹紧到屏幕内避免左右溢出。
        val screenWidthPx = constraints.maxWidth.toFloat()
        val menuHalfPx = with(LocalDensity.current) { 76.dp.toPx() }
        val clampedAnchorX = anchorX.coerceIn(menuHalfPx, screenWidthPx - menuHalfPx)
        val horizontalOffsetPx = (clampedAnchorX - screenWidthPx / 2f).fastRoundToInt()
        Column(
            modifier = Modifier
                .offset { IntOffset(x = horizontalOffsetPx, y = 0) }
                .padding(bottom = 84.dp)
                .widthIn(min = 132.dp, max = 152.dp)
                .clip(ContinuousDialog)
                .background(surface)
                .border(1.dp, borderColor, ContinuousDialog)
                .clickable(interactionSource = null, indication = null) {}
                .padding(vertical = 8.dp),
        ) {
            actions.forEach { action ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { action.onClick() }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(action.iconRes),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = textColor,
                    )
                }
            }
        }
    }
}
