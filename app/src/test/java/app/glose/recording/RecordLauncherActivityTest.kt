package app.glose.recording

import android.Manifest
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import app.glose.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class RecordLauncherActivityTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun startsServiceFromShortcutAndFinishes() {
        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        val activity = Robolectric.buildActivity(RecordLauncherActivity::class.java).setup().get()
        val started = shadowOf(app).nextStartedService
        assertEquals(RecordingService.ACTION_START, started.action)
        assertTrue(started.getBooleanExtra(RecordingService.EXTRA_FROM_SHORTCUT, false))
        assertTrue(activity.isFinishing)
    }

    @Test
    fun withoutMicPermissionOpensApp() {
        val activity = Robolectric.buildActivity(RecordLauncherActivity::class.java).setup().get()
        assertEquals(MainActivity::class.java.name, shadowOf(activity).nextStartedActivity.component?.className)
        assertNull(shadowOf(app).nextStartedService)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun pendingIntentTargetsLauncher() {
        val intent = shadowOf(RecordLauncherActivity.pendingIntent(app)).savedIntent
        assertEquals(RecordLauncherActivity::class.java.name, intent.component?.className)
    }
}
