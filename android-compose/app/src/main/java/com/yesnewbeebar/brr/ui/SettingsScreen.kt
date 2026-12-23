package com.yesnewbeebar.brr.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yesnewbeebar.brr.APPEARANCE_MODES
import com.yesnewbeebar.brr.AppController

/**
 * 设置页：外观与出图参数都单独放这一页，改完立即生效并写进偏好。
 */
@Composable
fun SettingsScreen(
    controller: AppController,
    appearance: String,
    onAppearanceChange: (String) -> Unit,
    onPickDir: (String) -> Unit,
) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 20.dp),
    ) {
        Text("设置", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(
            "改动立即生效，并会记住你的选择",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))

        GroupLabel("外观")
        SectionCard {
            SettingRow("应用外观", "跟随系统 / 浅色 / 深色") {
                OptionPicker(
                    options = APPEARANCE_MODES,
                    selected = appearance,
                    labels = APPEARANCE_LABELS,
                    onChange = onAppearanceChange,
                )
            }
        }

        GroupLabel("出图")
        SectionCard {
            SettingRow("版式", "modern：标题居中；classic：标题靠左（游戏原生比例）") {
                OptionPicker(listOf("modern", "classic"), controller.layout) {
                    controller.layout = it
                    controller.persist()
                }
            }
            RowDivider()
            SettingRow("缩放", "每个 GUI 单位输出多少像素；默认 4") {
                OptionPicker(listOf("2", "3", "4", "6", "8"), controller.scale) {
                    controller.scale = it
                    controller.persist()
                }
            }
            RowDivider()
            SettingRow("方块阴影", "vanilla：游戏原版明暗；reference：按参考截图调校") {
                OptionPicker(listOf("vanilla", "reference"), controller.shade) {
                    controller.shade = it
                    controller.persist()
                }
            }
            RowDivider()
            SettingRow("Wiki 图标", "auto：只对特殊渲染的方块用 wiki 图；always；never") {
                OptionPicker(listOf("auto", "always", "never"), controller.wiki) {
                    controller.wiki = it
                    controller.persist()
                }
            }
            RowDivider()
            SettingRow("只用本地（不联网）", "只查本地包与缓存，不发任何网络请求") {
                Switch(
                    checked = controller.localOnly,
                    onCheckedChange = {
                        controller.localOnly = it
                        controller.persist()
                    },
                )
            }
        }

        GroupLabel("原版包")
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("原版包目录", fontSize = 14.sp)
                    Text(
                        "可留空使用内置素材；指定后优先用它的贴图",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { onPickDir("vanilla") }) { Text("选择") }
                if (controller.vanilla.isNotBlank()) {
                    Spacer(Modifier.width(2.dp))
                    TextButton(onClick = {
                        controller.vanilla = ""
                        controller.persist()
                    }) { Text("清除") }
                }
            }
            Text(
                controller.vanilla.ifBlank { "（未指定）" },
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 2.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    )
}
