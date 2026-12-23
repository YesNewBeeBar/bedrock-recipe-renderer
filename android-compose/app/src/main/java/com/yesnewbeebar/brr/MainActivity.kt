package com.yesnewbeebar.brr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yesnewbeebar.brr.ui.BrrApp
import com.yesnewbeebar.brr.ui.BrrTheme

/**
 * 唯一的 Activity：只负责主题外观与把 [BrrApp] 挂上去。
 * 页面、状态、文件选择分别在其他文件里。
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)

        // 与旧版一致：启动即申请「所有文件访问」权限（拿不到也能用 SAF 选择器）
        FileAccess.allFilesIntent(this)?.let { runCatching { startActivity(it) } }

        setContent {
            var appearance by remember { mutableStateOf(prefs.appearance) }
            val systemDark = isSystemInDarkTheme()
            val dark = when (appearance) {
                "dark" -> true
                "light" -> false
                else -> systemDark
            }
            BrrTheme(dark) {
                BrrApp(
                    prefs = prefs,
                    appearance = appearance,
                    onAppearanceChange = { mode ->
                        prefs.appearance = mode
                        appearance = mode
                    },
                )
            }
        }
    }
}
