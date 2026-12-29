package moe.derp.longtimeout

import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.Intent
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RecoveryTest {
    @Test fun bootRestoresOnlyExplicitAuthorizedOptIn() {
        val app = RuntimeEnvironment.getApplication()
        val receiver = Class.forName("moe.derp.longtimeout.EnforcementRecovery").getDeclaredConstructor().newInstance() as BroadcastReceiver
        receiver.onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertNull(shadowOf(app).nextStartedService)
        shadowOf(app.getSystemService(DevicePolicyManager::class.java)).setActiveAdmin(Enforcement.admin(app))
        receiver.onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertNull(shadowOf(app).nextStartedService)
        app.getSharedPreferences("enforcement", 0).edit().putBoolean("enabled", true).commit()
        receiver.onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals("${app.packageName}.ScreenOffService", shadowOf(app).nextStartedService.component!!.className)
        receiver.onReceive(app, Intent("unrelated"))
        assertNull(shadowOf(app).nextStartedService)
    }
}
