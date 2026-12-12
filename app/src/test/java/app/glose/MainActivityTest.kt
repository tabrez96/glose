package app.glose

import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @Test
    fun launchesUnderHiltApplication() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        assertFalse(activity.isFinishing)
        assertTrue(activity.application is GloseApplication)
    }

    @Test
    fun backupIsDisabled() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        assertEquals(0, activity.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
