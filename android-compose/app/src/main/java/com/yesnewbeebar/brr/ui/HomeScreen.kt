package com.yesnewbeebar.brr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yesnewbeebar.brr.AppController
import com.yesnewbeebar.brr.BuildConfig

/**
 * 主页：一屏内放完 选文件 / 输出目录 / 可选路径 / 开始出图 / 日志。
 * 外观与出图参数都在「设置」页，不再堆在这一页把按钮挤到屏幕外。
 */
@Composable
fun HomeScreen(
    controller: AppController,
    onPickFiles: () -> Unit,
    onPickDir: (String) -> Unit,
) {
    var logExpanded by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 10.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 标题 + 版本
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("合成表生成器", fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(
                    "基岩版配方 → 游戏内界面 PNG",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    "v${BuildConfig.VERSION_NAME}",
                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }

        // 选文件 / 压缩包：手机上没有拖放，这就是最显眼的入口
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(onClick = onPickFiles)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(26.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "选择配方 / 压缩包",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    "JSON · .mcaddon · .mcpack · .zip",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }

        // 输出目录
        SectionCard(contentPadding = 12) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "输出目录",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        controller.out.ifBlank { "未选择（必须）" },
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (controller.out.isBlank())
                            MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
                TextButton(onClick = { onPickDir("out") }) { Text("选择") }
            }
        }

        // 行为包 / 资源包：手动指定时用，也可直接用压缩包
        SectionCard(contentPadding = 6) {
            CompactPathRow("行为包", controller.bp) { onPickDir("bp") }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            CompactPathRow("资源包", controller.rp) { onPickDir("rp") }
        }

        // 开始出图：固定在主屏、始终可见
        Button(
            onClick = { controller.startRenderAll() },
            enabled = !controller.busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            if (controller.busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
            }
            Spacer(Modifier.width(6.dp))
            Text(
                if (controller.busy) "正在出图…" else "开始出图",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        if (controller.busy || controller.progress > 0f) {
            LinearProgressIndicator(
                progress = { controller.progress },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // 日志区：占满剩余高度但不参与页面滚动，所以上面的按钮永远不用往上滑
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "日志",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = { logExpanded = !logExpanded },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) { Text(if (logExpanded) "收起" else "展开", fontSize = 12.sp) }
                TextButton(
                    onClick = { controller.viewOutput() },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) { Text("输出位置", fontSize = 12.sp) }
                TextButton(
                    onClick = { controller.clearLog() },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) { Text("清空", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(4.dp))
            LogTicker(
                log = controller.log,
                expanded = logExpanded,
                onToggle = { logExpanded = !logExpanded },
                modifier = if (logExpanded) Modifier.fillMaxWidth().weight(1f)
                else Modifier.fillMaxWidth().height(32.dp),
            )
        }
    }
}

/**
 * 日志只在一小块视口里显示：默认 32dp 高，底部对齐最新一行、上面露出上一行的下半截；
 * 点一下展开到日志区的剩余高度（仍受主页高度约束，不撑长页面），再点收起。
 */
@Composable
internal fun LogTicker(
    log: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .testTag("logTicker")
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape)
            .clickable(onClick = onToggle),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val viewportHeight = maxHeight
            Box(Modifier.fillMaxSize().verticalScroll(scroll, enabled = expanded)) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = viewportHeight)
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Text(
                        text = log.ifBlank { "日志会显示在这里" },
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = if (log.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
    // 新的一行到来后等布局算出新的最大滚动值，再贴到底部
    LaunchedEffect(log, expanded) {
        withFrameNanos { }
        scroll.scrollTo(scroll.maxValue)
    }
}
