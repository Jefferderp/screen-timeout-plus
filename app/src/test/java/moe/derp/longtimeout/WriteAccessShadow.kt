package moe.derp.longtimeout

import android.content.Context
import android.provider.Settings
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowSettings

@Implements(Settings.System::class)
class WriteAccessShadow : ShadowSettings.ShadowSystem() {
    companion object {
        var allowed = true
        @Implementation @JvmStatic fun canWrite(context: Context): Boolean = allowed
    }
}
