package moe.derp.longtimeout

import android.widget.CompoundButton
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class EnforcementTest {
    @Test fun reopeningEnabledAppRequestsServiceRecovery() {
        val app = org.robolectric.RuntimeEnvironment.getApplication()
        org.robolectric.Shadows.shadowOf(app.getSystemService(android.app.admin.DevicePolicyManager::class.java))
            .setActiveAdmin(Enforcement.admin(app))
        app.getSharedPreferences("enforcement", 0).edit().putBoolean("enabled", true).commit()
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(org.robolectric.Shadows.shadowOf(c.get()).nextStartedService)
        c.pause().stop().destroy()
    }

    @Test fun adminRequestSurvivesActivityRecreation() {
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        c.get().findViewById<CompoundButton>(R.id.enforceSwitch).performClick()
        (org.robolectric.shadows.ShadowDialog.getLatestDialog() as androidx.appcompat.app.AlertDialog)
            .getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val launched = org.robolectric.Shadows.shadowOf(c.get()).nextStartedActivityForResult
        c.recreate()
        val a = c.get()
        org.robolectric.Shadows.shadowOf(a.getSystemService(android.app.admin.DevicePolicyManager::class.java))
            .setActiveAdmin(android.content.ComponentName(a, "${a.packageName}.ScreenOffAdmin"))
        a.activityResultRegistry.dispatchResult(launched.requestCode, android.app.Activity.RESULT_OK, null)
        assertTrue(a.findViewById<CompoundButton>(R.id.enforceSwitch).isChecked)
        c.pause().stop().destroy()
    }

    @Test fun approvalStartsServiceAndTurningOffCancelsIt() {
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        a.findViewById<CompoundButton>(R.id.enforceSwitch).performClick()
        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog() as androidx.appcompat.app.AlertDialog
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val launched = org.robolectric.Shadows.shadowOf(a).nextStartedActivityForResult
        val manager = a.getSystemService(android.app.admin.DevicePolicyManager::class.java)
        org.robolectric.Shadows.shadowOf(manager).setActiveAdmin(android.content.ComponentName(a, "${a.packageName}.ScreenOffAdmin"))
        a.activityResultRegistry.dispatchResult(launched.requestCode, android.app.Activity.RESULT_OK, null)
        assertTrue(a.findViewById<CompoundButton>(R.id.enforceSwitch).isChecked)
        assertNotNull("Ask for notification visibility after activation", org.robolectric.Shadows.shadowOf(a).lastRequestedPermission)
        assertEquals("${a.packageName}.ScreenOffService", org.robolectric.Shadows.shadowOf(a).nextStartedService.component!!.className)
        a.findViewById<CompoundButton>(R.id.enforceSwitch).performClick()
        assertFalse(a.findViewById<CompoundButton>(R.id.enforceSwitch).isChecked)
        assertNotNull(org.robolectric.Shadows.shadowOf(a).nextStoppedService)
        c.pause().stop().destroy()
    }

    @Test fun enablingExplainsHardLimitAndRequestsOnlyAdminApproval() {
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        a.findViewById<CompoundButton>(R.id.enforceSwitch).performClick()
        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog() as? androidx.appcompat.app.AlertDialog
        assertNotNull("Enabling requires explanation first", dialog)
        dialog!!.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val launched = org.robolectric.Shadows.shadowOf(a).nextStartedActivityForResult
        assertEquals(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN, launched.intent.action)
        assertFalse(a.findViewById<CompoundButton>(R.id.enforceSwitch).isChecked)
        assertNull(org.robolectric.Shadows.shadowOf(a).nextStartedService)
        a.activityResultRegistry.dispatchResult(launched.requestCode, android.app.Activity.RESULT_CANCELED, null)
        assertFalse(a.findViewById<CompoundButton>(R.id.enforceSwitch).isChecked)
        c.pause().stop().destroy()
    }

    @Test fun enforcementIsVisibleAndOffByDefault() {
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        val id = a.resources.getIdentifier("enforceSwitch", "id", a.packageName)
        assertTrue("An optional enforcement toggle must exist", id != 0)
        val toggle = a.findViewById<CompoundButton>(id)
        assertFalse(toggle.isChecked)
        assertNull(org.robolectric.Shadows.shadowOf(a).nextStartedService)
        c.pause().stop().destroy()
    }
}
