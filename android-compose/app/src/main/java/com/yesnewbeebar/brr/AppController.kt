package com.yesnewbeebar.brr

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 界面的共享状态与动作：路径、出图参数、日志、忙闲、更新状态。
 *
 * 页面只读这里的状态并调用方法；出图仍然调用 [Py] 里的既有核心桥，
 * 生图逻辑全在 Python 侧。
 */
class AppController(
    private val ctx: Context,
    private val prefs: Prefs,
    private val scope: CoroutineScope,
) {
    var bp by mutableStateOf(prefs.bp)
    var rp by mutableStateOf(prefs.rp)
    var out by mutableStateOf(prefs.out)
    var vanilla by mutableStateOf(prefs.vanilla)
    var scale by mutableStateOf(prefs.scale.toString())
    var layout by mutableStateOf(prefs.layout)
    var shade by mutableStateOf(prefs.shade)
    var wiki by mutableStateOf(prefs.wikiIcons)
    var localOnly by mutableStateOf(prefs.localOnly)

    var log by mutableStateOf("")
    var busy by mutableStateOf(false)
    var progress by mutableStateOf(0f)

    var updateStatus by mutableStateOf("")
    var pendingUpdateUrl by mutableStateOf<String?>(null)
    private var pendingUpdateName by mutableStateOf("")
    var pendingUpdateVersion by mutableStateOf("")
    var updateChecking by mutableStateOf(false)

    fun persist() {
        prefs.bp = bp
        prefs.rp = rp
        prefs.out = out
        prefs.vanilla = vanilla
        prefs.scale = scale.toIntOrNull() ?: 4
        prefs.layout = layout
        prefs.shade = shade
        prefs.wikiIcons = wiki
        prefs.localOnly = localOnly
    }

    fun say(line: String) {
        log = (log + "\n" + line).trim()
    }

    fun clearLog() {
        log = ""
    }

    fun viewOutput() {
        val dir = File(out, "合成表")
        if (out.isNotBlank() && dir.isDirectory) say("输出目录：${dir.absolutePath}")
        else say("还没有出图结果")
    }

    // ------------------------------------------------------------------ 出图
    fun startRenderAll() {
        if (bp.isBlank()) {
            say("请先选「行为包 BP」，或点「选择配方 / 压缩包」")
            return
        }
        launchRender(listOf(bp), byFiles = false)
    }

    fun startRenderFiles(files: List<String>) {
        launchRender(files, byFiles = true)
    }

    private fun launchRender(paths: List<String>, byFiles: Boolean) {
        persist()
        if (paths.isEmpty()) return
        if (out.isBlank()) {
            say("请先选「输出目录」")
            return
        }
        if (busy) {
            say("还在出图，请等这一批完成")
            return
        }
        busy = true
        progress = 0f

        val bpPath = bp
        val rpPath = rp
        val vanillaPath = vanilla
        val outPath = out
        val scaleValue = scale.toIntOrNull() ?: 4
        val layoutValue = layout
        val shadeValue = shade
        val wikiValue = wiki
        val localOnlyValue = localOnly

        val logger = PyLogger { line -> scope.launch { say(line) } }
        val onProgress: (Int, Int) -> Unit = { done, total ->
            val fraction = if (total > 0) done.toFloat() / total else 0f
            scope.launch { progress = fraction }
        }

        scope.launch {
            try {
                val count = withContext(Dispatchers.IO) {
                    if (byFiles) {
                        Py.renderFiles(ctx, bpPath, rpPath, vanillaPath, paths, outPath,
                            scaleValue, layoutValue, shadeValue, wikiValue, localOnlyValue,
                            logger, onProgress)
                    } else {
                        Py.render(ctx, bpPath, rpPath, vanillaPath, listOf(bpPath), outPath,
                            scaleValue, layoutValue, shadeValue, wikiValue, localOnlyValue,
                            logger, onProgress)
                    }
                }
                say("本次共生成 $count 张")
            } catch (e: Throwable) {
                say("!! 出图异常：${e.message}")
            } finally {
                busy = false
            }
        }
    }

    // ------------------------------------------------------------------ 在线更新
    fun checkUpdate(silent: Boolean) {
        if (updateChecking) return
        updateChecking = true
        if (!silent) updateStatus = "正在检查更新…"
        scope.launch {
            val res = runCatching {
                withContext(Dispatchers.IO) { Updater.check(BuildConfig.VERSION_NAME) }
            }
            res.onSuccess { info ->
                if (info.newer && !info.apkUrl.isNullOrBlank()) {
                    updateStatus = "发现新版本 " + info.version
                    pendingUpdateUrl = info.apkUrl
                    pendingUpdateName = info.apkName ?: "update.apk"
                    pendingUpdateVersion = info.version
                } else {
                    updateStatus = if (silent) "" else "已是最新版本（" + BuildConfig.VERSION_NAME + "）"
                    pendingUpdateUrl = null
                }
            }.onFailure { e ->
                updateStatus = if (silent) "" else "检查失败：" + (e.message ?: "")
            }
            updateChecking = false
        }
    }

    fun installUpdate() {
        val url = pendingUpdateUrl ?: return
        val name = pendingUpdateName
        scope.launch {
            updateStatus = "正在下载更新…"
            try {
                var lastPercent = -1
                val file = withContext(Dispatchers.IO) {
                    Updater.download(url, File(ctx.cacheDir, "update/" + name)) { done, total ->
                        if (total > 0) {
                            val percent = (done * 100 / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                scope.launch { updateStatus = "下载中 $percent%" }
                            }
                        }
                    }
                }
                updateStatus = "下载完成，正在调起安装…"
                if (!Updater.install(ctx, file)) {
                    updateStatus = "请在系统设置中允许「安装未知应用」后重试"
                }
            } catch (e: Exception) {
                updateStatus = "下载失败：" + (e.message ?: "")
            }
        }
    }
}
