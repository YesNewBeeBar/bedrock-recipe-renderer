package com.yesnewbeebar.brr

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** 更新检查统一以 release tag 为最新版本（与桌面端同一规则、同一版本号）。 */
@RunWith(AndroidJUnit4::class)
class UpdaterTest {

    @Test
    fun release_tag_is_compared_the_same_way_as_desktop() {
        assertFalse(Updater.isNewer("v" + BuildConfig.VERSION_NAME, BuildConfig.VERSION_NAME))
        assertFalse(Updater.isNewer(BuildConfig.VERSION_NAME, "v" + BuildConfig.VERSION_NAME))
        assertTrue(Updater.isNewer("v99.0.0", BuildConfig.VERSION_NAME))
        assertTrue(Updater.isNewer("v1.2.0", "1.1.1"))
        assertFalse(Updater.isNewer("v1.1.0", "1.1.1"))
    }
}
