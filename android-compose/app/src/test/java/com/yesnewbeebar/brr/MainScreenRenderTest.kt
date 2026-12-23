package com.yesnewbeebar.brr

import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yesnewbeebar.brr.ui.BrrApp
import com.yesnewbeebar.brr.ui.BrrTheme
import com.yesnewbeebar.brr.ui.HomeScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 无真机验收（JVM + Robolectric）：真实渲染 Compose 界面并断言三个页面。
 *
 * 主页必须一屏看到「选择配方 / 压缩包」与「开始出图」；外观与出图参数在设置页；
 * 更新与许可在关于页。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xhdpi")
class MainScreenRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private fun render(dark: Boolean = false) {
        compose.setContent {
            val ctx = LocalContext.current
            val prefs = Prefs(ctx.applicationContext)
            BrrTheme(dark) {
                BrrApp(prefs, appearance = "light", onAppearanceChange = { }, autoCheckUpdate = false)
            }
        }
    }

    @Test
    fun home_page_keeps_primary_actions_on_screen() {
        render()
        compose.onNodeWithText("合成表生成器").assertIsDisplayed()
        compose.onNodeWithText("选择配方 / 压缩包").assertIsDisplayed()
        compose.onNodeWithText("输出目录").assertIsDisplayed()
        compose.onNodeWithText("开始出图").assertIsDisplayed()
        compose.onNodeWithText("主页").assertIsDisplayed()
        compose.onNodeWithText("设置").assertIsDisplayed()
        compose.onNodeWithText("关于").assertIsDisplayed()
    }

    @Test
    fun settings_page_holds_the_options() {
        render()
        compose.onNodeWithText("设置").performClick()
        compose.onNodeWithText("应用外观").assertIsDisplayed()
        compose.onNodeWithText("版式").assertIsDisplayed()
        compose.onNodeWithText("缩放").assertIsDisplayed()
        compose.onNodeWithText("只用本地（不联网）").assertIsDisplayed()
    }

    @Test
    fun about_page_has_update_and_license() {
        render()
        compose.onNodeWithText("关于").performClick()
        compose.onNodeWithText("检查更新").assertIsDisplayed()
        compose.onNodeWithText("访问 GitHub 仓库").assertIsDisplayed()
        compose.onNodeWithText("开源软件许可").assertIsDisplayed()
    }

    @Test
    fun log_ticker_expands_and_collapses_without_hiding_start() {
        compose.setContent {
            val ctx = LocalContext.current
            val prefs = Prefs(ctx.applicationContext)
            val scope = rememberCoroutineScope()
            val controller = remember {
                AppController(ctx.applicationContext, prefs, scope).apply {
                    log = (1..40).joinToString("\n") { "日志第 $it 行" }
                }
            }
            BrrTheme(dark = false) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HomeScreen(controller, onPickFiles = { }, onPickDir = { })
                }
            }
        }
        compose.onNodeWithText("开始出图").assertIsDisplayed()
        compose.onNodeWithText("展开").assertIsDisplayed()
        compose.onNodeWithTag("logTicker").performClick()
        compose.onNodeWithText("收起").assertIsDisplayed()
        compose.onNodeWithText("开始出图").assertIsDisplayed()
        compose.onNodeWithTag("logTicker").performClick()
        compose.onNodeWithText("展开").assertIsDisplayed()
        compose.onNodeWithText("开始出图").assertIsDisplayed()
    }
}
