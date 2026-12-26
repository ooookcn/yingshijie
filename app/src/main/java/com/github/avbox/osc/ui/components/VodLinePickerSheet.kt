package com.github.avbox.osc.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.R

data class VodLineOption(
    val name: String,
    val url: String,
)

// 长按「腾讯频道」弹出的「换仓」面板：列出全部点播订阅源，可单选切换。
// entries 由调用方用 HistoryHelper.apiLineName/apiLineUrl 解析后传入，组件只负责渲染。
@Composable
fun VodLinePickerSheet(
    entries: List<VodLineOption>,
    currentUrl: String,
    onDismissRequest: () -> Unit,
    onSelect: (String) -> Unit,
) {
    AVBoxBottomSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.config_switch_repo),
    ) {
        val dismissAnimated = LocalSheetDismiss.current
        var accepted by remember { mutableStateOf(false) }

        if (entries.isEmpty()) {
            Text(
                text = stringResource(R.string.config_empty_subscribe),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 48.dp),
            )
            return@AVBoxBottomSheet
        }

        SettingsGroup(
            title = null,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        ) {
            entries.forEachIndexed { index, line ->
                SettingsCard(
                    position = when {
                        entries.size == 1 -> SettingsCardPosition.SINGLE
                        index == 0 -> SettingsCardPosition.FIRST
                        index == entries.lastIndex -> SettingsCardPosition.LAST
                        else -> SettingsCardPosition.MIDDLE
                    },
                    color = MaterialTheme.colorScheme.surfaceBright,
                ) {
                    SettingsOptionRow(
                        title = line.name,
                        selected = line.url == currentUrl,
                        onClick = {
                            if (!accepted) {
                                accepted = true
                                onSelect(line.url)
                                dismissAnimated()
                            }
                        },
                        trailing = {
                            Text(
                                text = line.url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 180.dp),
                            )
                        },
                    )
                }
            }
        }
    }
}
