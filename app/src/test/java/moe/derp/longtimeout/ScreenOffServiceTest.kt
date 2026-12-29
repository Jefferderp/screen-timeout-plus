package moe.derp.longtimeout

import android.app.Service
import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.time.Duration

@Implements(DevicePolicyManager::class)
class LockPolicyShadow : org.robolectric.shadows.ShadowDevicePolicyManager() {
    companion object { var locks = 0 }
    @Implementation override fun lockNow() { locks++ }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], shadows = [LockPolicyShadow::class])
class ScreenOffServiceTest {
    private val app get() = RuntimeEnvironment.getApplication()
    @Before fun setup() {
        LockPolicyShadow.locks = 0
        shadowOf(app.getSystemService(DevicePolicyManager::class.java)).setActiveAdmin(Enforcement.admin(app))
        shadowOf(app.getSystemService(PowerManager::class.java)).setIsInteractive(true)
        Settings.System.putLong(app.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 60_000L)
        app.getSharedPreferences("enforcement", 0).edit().putBoolean("enabled", true).commit()
    }
    @Suppress("UNCHECKED_CAST")
    private fun start() = Robolectric.buildService(Class.forName("moe.derp.longtimeout.ScreenOffService") as Class<Service>)
        .create().also { it.get().onStartCommand(Intent(), 0, 1) }

    @Test fun repeatedStartDoesNotPostponeDeadline() {
        val c = start()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(30))
        c.get().onStartCommand(Intent(), 0, 2)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(30))
        assertEquals(1, LockPolicyShadow.locks)
        c.destroy()
    }

    @Test fun notificationStopCancelsPendingLockAndPreference() {
        val c = start()
        c.get().onStartCommand(Intent().setAction("moe.derp.longtimeout.STOP_ENFORCEMENT"), 0, 2)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(2))
        assertFalse(Enforcement.enabled(app))
        assertEquals(0, LockPolicyShadow.locks)
        c.destroy()
    }

    @Test fun adminRevocationClearsPreferenceAndStopsService() {
        val c = start()
        val receiver = Class.forName("moe.derp.longtimeout.ScreenOffAdmin").getDeclaredConstructor().newInstance() as android.app.admin.DeviceAdminReceiver
        receiver.onDisabled(app, Intent())
        assertFalse(Enforcement.enabled(app))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(2))
        assertEquals(0, LockPolicyShadow.locks)
        c.destroy()
    }

    @Test fun revokedPermissionNeverLocks() {
        val c = start()
        app.getSystemService(DevicePolicyManager::class.java).removeActiveAdmin(Enforcement.admin(app))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(2))
        assertEquals(0, LockPolicyShadow.locks)
        c.destroy()
    }

    @Test fun disabledServiceNeverArms() {
        Enforcement.stop(app)
        val c = start()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(2))
        assertEquals(0, LockPolicyShadow.locks)
        c.destroy()
    }

    @Test fun destroyedServiceCancelsPendingLock() {
        val c = start()
        c.destroy()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(2))
        assertEquals(0, LockPolicyShadow.locks)
    }

    @Test fun systemTimeoutChangeReplacesPendingDeadline() {
        val c = start()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(30))
        Settings.System.putLong(app.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 120_000L)
        app.contentResolver.notifyChange(Settings.System.getUriFor(Settings.System.SCREEN_OFF_TIMEOUT), null)
        shadowOf(Looper.getMainLooper()).idle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(119))
        assertEquals(0, LockPolicyShadow.locks)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        assertEquals(1, LockPolicyShadow.locks)
        c.destroy()
    }

    @Test fun screenOffCancelsAndNextWakeStartsFreshTimer() {
        val c = start()
        val power = shadowOf(app.getSystemService(PowerManager::class.java))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(30))
        power.setIsInteractive(false)
        app.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
        shadowOf(Looper.getMainLooper()).idle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(2))
        assertEquals(0, LockPolicyShadow.locks)
        power.setIsInteractive(true)
        app.sendBroadcast(Intent(Intent.ACTION_SCREEN_ON))
        shadowOf(Looper.getMainLooper()).idle()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(59))
        assertEquals(0, LockPolicyShadow.locks)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        assertEquals(1, LockPolicyShadow.locks)
        c.destroy()
    }

    @Test fun serviceForcesLockAtTimeoutNotBefore() {
        val c = start()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(59_999))
        assertEquals(0, LockPolicyShadow.locks)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1))
        assertEquals(1, LockPolicyShadow.locks)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(2))
        assertEquals("Only one lock per wake", 1, LockPolicyShadow.locks)
        c.destroy()
    }
}
