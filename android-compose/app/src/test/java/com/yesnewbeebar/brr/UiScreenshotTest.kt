package com.yesnewbeebar.brr

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yesnewbeebar.brr.ui.BrrApp
import com.yesnewbeebar.brr.ui.BrrTheme
import com.yesnewbeebar.brr.ui.HomeScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/**
 * 界面截图：手动创建 ComposeView、挂到 Activity 上，再把 View 直接画进 Bitmap 存成 PNG
 * （绕开 Robolectric 下 compose-test 的等待超时）。
 *
 * 每页都是完整的 BrrApp（含底部导航栏），输出：
 * app/build/ui-<page>-<light|dark>.png；另附带示例日志的 ui-ticker-*.png。
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xhdpi")
class UiScreenshotTest {

    private fun shoot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val view = ComposeView(activity).apply {
            setContent {
                BrrTheme(dark) {
                    content()
                }
            }
        }
        activity.setContentView(view)

        val dm = activity.resources.displayMetrics
        val w = dm.widthPixels
        val h = dm.heightPixels
        view.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        ShadowLooper.idleMainLooper()

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(if (dark) 0xFF14161A.toInt() else 0xFFFFFFFF.toInt())
        view.draw(Canvas(bmp))

        val f = File("build", "$name.png")
        f.parentFile?.mkdirs()
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT ${f.absolutePath} ${w}x${h}")
    }

    private fun capture(page: String, dark: Boolean) = shoot(
        "ui-$page-${if (dark) "dark" else "light"}", dark,
    ) {
        val ctx = LocalContext.current
        val prefs = Prefs(ctx.applicationContext)
        // 用真实初始页渲染整张应用（含底部导航栏）；不触发联网检查更新
        BrrApp(
            prefs = prefs,
            appearance = if (dark) "dark" else "light",
            onAppearanceChange = { },
            autoCheckUpdate = false,
            initialTab = page,
        )
    }

    private fun captureTicker(dark: Boolean) = shoot(
        "ui-ticker-${if (dark) "dark" else "light"}", dark,
    ) {
        val ctx = LocalContext.current
        val prefs = Prefs(ctx.applicationContext)
        val scope = rememberCoroutineScope()
        val controller = remember {
            AppController(ctx.applicationContext, prefs, scope).apply {
                log = listOf(
                    "合成表生成器 v1.1.2 就绪。",
                    "原版资源：本地包 3 个，缓存 2140 个文件（只用本地，不联网）",
                    "✓ test:stick  →  合成表/TestPack[BP]/stick.png",
                    "✓ test:torch  →  合成表/TestPack[BP]/torch.png",
                ).joinToString("\n")
            }
        }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            HomeScreen(controller, onPickFiles = { }, onPickDir = { })
        }
    }

    @Test fun home_light() = capture("home", false)
    @Test fun home_dark() = capture("home", true)
    @Test fun settings_light() = capture("settings", false)
    @Test fun settings_dark() = capture("settings", true)
    @Test fun about_light() = capture("about", false)
    @Test fun about_dark() = capture("about", true)
    @Test fun ticker_light() = captureTicker(false)
    @Test fun ticker_dark() = captureTicker(true)
}
