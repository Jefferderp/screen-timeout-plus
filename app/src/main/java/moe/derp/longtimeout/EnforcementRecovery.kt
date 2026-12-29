package moe.derp.longtimeout

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class EnforcementRecovery : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)) return
        if (Enforcement.enabled(context)) {
            if (Enforcement.authorized(context)) Enforcement.start(context)
            else Enforcement.stop(context)
        }
    }
}
