package com.keepsake.app

import android.app.Activity
import android.content.pm.ApplicationInfo
import android.view.WindowManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WindowSecurityTest {
    @Test
    fun secureWindowBlocksScreenshotsAndRecentsThumbnails() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        secureWindow(activity.window)
        assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
    }

    @Test
    fun theApplicationDisablesBackup() {
        val info = RuntimeEnvironment.getApplication().applicationInfo
        assertEquals(0, info.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
