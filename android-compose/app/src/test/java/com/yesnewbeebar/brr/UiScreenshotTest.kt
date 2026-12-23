package com.yesnewbeebar.brr

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.ComposeView
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yesnewbeebar.brr.ui.BrrApp
import com.yesnewbeebar.brr.ui.BrrTheme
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
 * app/build/ui-<page>-<light|dark>.png
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xhdpi")
class UiScreenshotTest {

    private fun capture(page: String, dark: Boolean) {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val prefs = Prefs(activity.applicationContext)
        val view = ComposeView(activity).apply {
            setContent {
                // 用真实初始页渲染整张应用（含底部导航栏）；不触发联网检查更新
                BrrTheme(dark) {
                    BrrApp(
                        prefs = prefs,
                        appearance = if (dark) "dark" else "light",
                        onAppearanceChange = { },
                        autoCheckUpdate = false,
                        initialTab = page,
                    )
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

        val name = "ui-${page}-${if (dark) "dark" else "light"}.png"
        val f = File("build", name)
        f.parentFile?.mkdirs()
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT ${f.absolutePath} ${w}x${h}")
    }

    @Test fun home_light() = capture("home", false)
    @Test fun home_dark() = capture("home", true)
    @Test fun settings_light() = capture("settings", false)
    @Test fun settings_dark() = capture("settings", true)
    @Test fun about_light() = capture("about", false)
    @Test fun about_dark() = capture("about", true)
}
