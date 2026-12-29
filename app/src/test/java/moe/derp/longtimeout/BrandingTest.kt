package moe.derp.longtimeout

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BrandingTest {
    @Test fun launcherLabelIsScreenTimeoutPlus() {
        val app = RuntimeEnvironment.getApplication()
        assertEquals("Screen Timeout+", app.applicationInfo.loadLabel(app.packageManager).toString())
    }
}
