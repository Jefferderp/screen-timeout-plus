package moe.derp.longtimeout

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class ScreenOffAdmin : DeviceAdminReceiver() {
    override fun onDisabled(context: Context, intent: Intent) { Enforcement.stop(context) }
}
