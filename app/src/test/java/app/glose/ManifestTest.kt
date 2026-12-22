package app.glose

import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import app.glose.recording.RecordingService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ManifestTest {
    private val app = RuntimeEnvironment.getApplication()

    @Test
    @Config(sdk = [34])
    fun declaresForegroundMicrophoneService() {
        val info = app.packageManager.getServiceInfo(ComponentName(app, RecordingService::class.java), 0)
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE, info.foregroundServiceType)
    }

    @Test
    fun requestsForegroundServicePermissions() {
        val requested =
            app.packageManager
                .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions!!
                .toList()
        assertTrue("android.permission.FOREGROUND_SERVICE" in requested)
        assertTrue("android.permission.FOREGROUND_SERVICE_MICROPHONE" in requested)
        assertTrue("android.permission.RECORD_AUDIO" in requested)
    }

    @Test
    fun doesNotRequestPhoneState() {
        val requested =
            app.packageManager
                .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions!!
                .toList()
        assertFalse("android.permission.READ_PHONE_STATE" in requested)
    }

    @Test
    @Config(sdk = [34])
    fun declaresDataSyncForegroundService() {
        val requested =
            app.packageManager
                .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions!!
                .toList()
        assertTrue("android.permission.FOREGROUND_SERVICE_DATA_SYNC" in requested)
        val info =
            app.packageManager.getServiceInfo(
                ComponentName(app, "androidx.work.impl.foreground.SystemForegroundService"),
                0,
            )
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC, info.foregroundServiceType)
    }
}
