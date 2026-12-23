package com.yesnewbeebar.brr.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.yesnewbeebar.brr.AppController
import com.yesnewbeebar.brr.FileAccess
import com.yesnewbeebar.brr.Prefs

/**
 * 应用外壳：底部三个页面（主页 / 设置 / 关于）、SAF 文件与目录选择器。
 * 页面本身只负责显示，共享状态与出图动作在 [AppController]。
 */
@Composable
fun BrrApp(
    prefs: Prefs,
    appearance: String,
    onAppearanceChange: (String) -> Unit,
    autoCheckUpdate: Boolean = true,
    initialTab: String = "home",
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember(prefs) { AppController(ctx.applicationContext, prefs, scope) }
    var tab by rememberSaveable { mutableStateOf(initialTab) }

    if (autoCheckUpdate) {
        LaunchedEffect(Unit) { controller.checkUpdate(true) }
    }

    var pendingSlot by remember { mutableStateOf("out") }

    // SAF 目录选择（与旧版同一套官方接口 + 可持久化授权 + tree→真实路径）
    val pickDir = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val uri: Uri? = res.data?.data
        if (res.resultCode == Activity.RESULT_OK && uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            val path = FileAccess.treeToPath(uri)
            if (path.isNotEmpty()) {
                when (pendingSlot) {
                    "bp" -> controller.bp = path
                    "rp" -> controller.rp = path
                    "vanilla" -> controller.vanilla = path
                    else -> controller.out = path
                }
                controller.persist()
                controller.say("已选目录：$path")
            } else {
                controller.say("这个目录解析不出真实路径，换一个试试")
            }
        }
    }

    // SAF 文件选择：选中的文件先复制到私有目录，再按路径列出图流程
    val pickFiles = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val data = res.data ?: return@rememberLauncherForActivityResult
        val uris = mutableListOf<Uri>()
        data.clipData?.let { c -> for (i in 0 until c.itemCount) uris += c.getItemAt(i).uri }
        if (uris.isEmpty()) data.data?.let { uris += it }
        val paths = uris.mapNotNull { u ->
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(
                    u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { FileAccess.copyToPrivate(ctx, u) }.getOrNull()
        }
        if (paths.isNotEmpty()) {
            controller.say("已选 ${paths.size} 个文件")
            controller.startRenderFiles(paths)
        }
    }

    val pickDirFor: (String) -> Unit = { slot ->
        pendingSlot = slot
        pickDir.launch(FileAccess.dirPickIntent())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavItem("home", tab, "主页", Icons.Default.Home) { tab = "home" }
                NavItem("settings", tab, "设置", Icons.Default.Settings) { tab = "settings" }
                NavItem("about", tab, "关于", Icons.Default.Info) { tab = "about" }
            }
        },
    ) { pad ->
        // Surface 同时给出背景与 LocalContentColor，深色模式下标题等默认文字才不会发黑
        Surface(
            modifier = Modifier.padding(pad).fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            when (tab) {
                "settings" -> SettingsScreen(
                    controller = controller,
                    appearance = appearance,
                    onAppearanceChange = onAppearanceChange,
                    onPickDir = pickDirFor,
                )
                "about" -> AboutScreen(controller)
                else -> HomeScreen(
                    controller = controller,
                    onPickFiles = { pickFiles.launch(FileAccess.filePickIntent()) },
                    onPickDir = pickDirFor,
                )
            }
        }
    }
}

@Composable
private fun RowScope.NavItem(
    key: String,
    current: String,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = current == key,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(label) },
    )
}
