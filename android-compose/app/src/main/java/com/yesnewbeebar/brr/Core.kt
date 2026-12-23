package com.yesnewbeebar.brr

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import java.io.File

/** 外观模式：跟随系统 / 浅色 / 深色（写入 Prefs 的 appearance 键）。 */
val APPEARANCE_MODES = listOf("system", "light", "dark")

// ---------------------------------------------------------------- 记忆（与旧版同一份语义）
/**
 * 记住用户的选择：出图目录、BP/RP、原版包、参数、主题。
 * 外观默认跟随系统；用户选过浅色 / 深色后按选择来。
 */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("brr", Context.MODE_PRIVATE)

    var out: String
        get() = sp.getString("out", "") ?: ""
        set(v) = sp.edit().putString("out", v).apply()
    var bp: String
        get() = sp.getString("bp", "") ?: ""
        set(v) = sp.edit().putString("bp", v).apply()
    var rp: String
        get() = sp.getString("rp", "") ?: ""
        set(v) = sp.edit().putString("rp", v).apply()
    var vanilla: String
        get() = sp.getString("vanilla", "") ?: ""
        set(v) = sp.edit().putString("vanilla", v).apply()

    var scale: Int
        get() = sp.getInt("scale", 4)
        set(v) = sp.edit().putInt("scale", v).apply()
    var layout: String
        get() = sp.getString("layout", "modern") ?: "modern"
        set(v) = sp.edit().putString("layout", v).apply()
    var shade: String
        get() = sp.getString("shade", "vanilla") ?: "vanilla"
        set(v) = sp.edit().putString("shade", v).apply()
    var wikiIcons: String
        get() = sp.getString("wiki", "auto") ?: "auto"
        set(v) = sp.edit().putString("wiki", v).apply()
    var localOnly: Boolean
        get() = sp.getBoolean("local_only", true)
        set(v) = sp.edit().putBoolean("local_only", v).apply()

    /**
     * 外观模式。旧版本只存 theme_dark（布尔），读到就迁移成对应的固定外观；
     * 都没有时默认跟随系统。
     */
    var appearance: String
        get() {
            val saved = sp.getString("appearance", "")
            if (saved != null && saved in APPEARANCE_MODES) return saved
            val legacy = if (sp.contains("theme_dark")) {
                if (sp.getBoolean("theme_dark", false)) "dark" else "light"
            } else {
                "system"
            }
            sp.edit().putString("appearance", legacy).apply()
            return legacy
        }
        set(v) = sp.edit().putString("appearance", if (v in APPEARANCE_MODES) v else "system").apply()
}

// ---------------------------------------------------------------- 文件访问（沿用旧版机制）
/**
 * SAF 文件/目录选择：与 Kivy 版用的是同一套官方接口与同一条路径解析逻辑
 * （ACTION_OPEN_DOCUMENT / ACTION_OPEN_DOCUMENT_TREE + 可持久化授权 + tree→真实路径）。
 * 核心只认普通文件路径，所以选中的 URI 会先复制进应用私有目录。
 */
object FileAccess {

    fun filePickIntent(multiple: Boolean = true): Intent {
        val i = Intent(if (multiple) Intent.ACTION_OPEN_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "*/*"
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, multiple)
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        return i
    }

    fun dirPickIntent(): Intent {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        return i
    }

    /** tree URI → 真实路径（primary:Download → /storage/emulated/0/Download）。 */
    fun treeToPath(uri: Uri): String {
        val doc = uri.lastPathSegment ?: return ""
        val idx = doc.indexOf(':')
        if (idx < 0) return ""
        val volume = doc.substring(0, idx)
        val rel = doc.substring(idx + 1)
        val base = if (volume.equals("primary", true)) {
            Environment.getExternalStorageDirectory().absolutePath
        } else {
            "/storage/$volume"
        }
        return if (rel.isEmpty()) base else "$base/$rel"
    }

    /** 把 content:// 复制到私有目录，返回真实路径（核心只吃真实路径）。 */
    fun copyToPrivate(ctx: Context, uri: Uri): String {
        val name = displayName(ctx, uri) ?: "picked"
        val dest = File(ctx.filesDir, "picked").apply { mkdirs() }
        val target = File(dest, name)
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        return target.absolutePath
    }

    fun displayName(ctx: Context, uri: Uri): String? {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0) return c.getString(i)
            }
        }
        return uri.lastPathSegment
    }

    /** 申请「所有文件访问」权限页（与旧版一致：启动时自动弹）。 */
    fun allFilesIntent(ctx: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        if (Environment.isExternalStorageManager()) return null
        return Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${ctx.packageName}"))
    }
}
