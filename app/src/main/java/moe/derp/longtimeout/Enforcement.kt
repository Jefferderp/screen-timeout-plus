package moe.derp.longtimeout

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/** Only the persisted explicit opt-in authorizes the service. Admin access alone does not. */
object Enforcement {
    fun admin(context: Context) = ComponentName(context, "${context.packageName}.ScreenOffAdmin")
    fun authorized(context: Context): Boolean = context.getSystemService(DevicePolicyManager::class.java).isAdminActive(admin(context))
    fun enabled(context: Context): Boolean = context.getSharedPreferences("enforcement", Context.MODE_PRIVATE).getBoolean("enabled", false)
    private fun save(context: Context, value: Boolean) = context.getSharedPreferences("enforcement", Context.MODE_PRIVATE).edit().putBoolean("enabled", value).commit()
    fun serviceIntent(context: Context) = Intent().setComponent(ComponentName(context, "${context.packageName}.ScreenOffService"))
    fun start(context: Context): Boolean {
        if (!authorized(context) || !save(context, true)) return false
        return try {
            ContextCompat.startForegroundService(context, serviceIntent(context))
            true
        } catch (_: RuntimeException) {
            stop(context)
            false
        }
    }
    fun stop(context: Context) {
        save(context, false)
        context.stopService(serviceIntent(context))
    }
}
