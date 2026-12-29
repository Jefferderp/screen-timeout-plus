package moe.derp.longtimeout

import android.provider.Settings
import android.widget.EditText
import android.widget.Button
import android.widget.TextView
import android.view.inputmethod.EditorInfo
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], shadows = [WriteAccessShadow::class])
class EditorFlowTest {
    @org.junit.Before fun setupAccess() { WriteAccessShadow.allowed = true }

    @Test fun oneTapAppliesCurrentFieldWithoutDone() {
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        a.findViewById<EditText>(R.id.exactMinutes).setText("91")
        a.findViewById<Button>(R.id.applyButton).performClick()
        assertEquals(5_460_000L, Settings.System.getLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT))
        assertEquals("Timeout set to 1 hour 31 minutes", a.findViewById<TextView>(R.id.feedback).text.toString())
        c.pause().stop().destroy()
    }

    @Test fun invalidInputNeverWritesOldSelection() {
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        Settings.System.putLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30_000L)
        for (raw in listOf("", "0", "10081", "999999999")) {
            a.findViewById<EditText>(R.id.exactMinutes).setText(raw)
            a.findViewById<Button>(R.id.applyButton).performClick()
            assertEquals(30_000L, Settings.System.getLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT))
            assertNotNull(a.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.minutesInput).error)
        }
        a.findViewById<EditText>(R.id.exactMinutes).setText("10080")
        a.findViewById<Button>(R.id.applyButton).performClick()
        assertEquals(604_800_000L, Settings.System.getLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT))
        c.pause().stop().destroy()
    }

    @Test fun permissionReturnAppliesOnceWithoutSecondTap() {
        WriteAccessShadow.allowed = false
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        a.findViewById<EditText>(R.id.exactMinutes).setText("77")
        a.findViewById<Button>(R.id.applyButton).performClick()
        val launched = org.robolectric.Shadows.shadowOf(a).nextStartedActivityForResult
        assertEquals(Settings.ACTION_MANAGE_WRITE_SETTINGS, launched.intent.action)
        WriteAccessShadow.allowed = true
        a.activityResultRegistry.dispatchResult(launched.requestCode, android.app.Activity.RESULT_OK, null)
        assertEquals(4_620_000L, Settings.System.getLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT))
        Settings.System.putLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30_000L)
        c.pause().resume()
        assertEquals(30_000L, Settings.System.getLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT))
        c.pause().stop().destroy()
    }

    @Test fun deniedPermissionDoesNotApply() {
        WriteAccessShadow.allowed = false
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        Settings.System.putLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30_000L)
        a.findViewById<Button>(R.id.applyButton).performClick()
        val launched = org.robolectric.Shadows.shadowOf(a).nextStartedActivityForResult
        a.activityResultRegistry.dispatchResult(launched.requestCode, android.app.Activity.RESULT_CANCELED, null)
        assertEquals(30_000L, Settings.System.getLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT))
        assertTrue(a.findViewById<TextView>(R.id.feedback).text.contains("not granted"))
        c.pause().stop().destroy()
    }

    @Test fun invalidRawTextSurvivesRecreation() {
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        c.get().findViewById<EditText>(R.id.exactMinutes).setText("0")
        c.recreate()
        assertEquals("0", c.get().findViewById<EditText>(R.id.exactMinutes).text.toString())
        c.pause().stop().destroy()
    }

    @Test fun losingFocusUpdatesWithoutApplyingSystem() {
        val c = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = c.get()
        Settings.System.putLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30_000L)
        val editor = a.findViewById<EditText>(R.id.exactMinutes)
        editor.requestFocus()
        editor.setText("91")
        editor.clearFocus()
        assertEquals("1 hour 31 minutes", a.findViewById<TextView>(R.id.selectedValue).text.toString())
        assertEquals(30_000L, Settings.System.getLong(a.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT))
        c.pause().stop().destroy()
    }

    @Test fun doneUpdatesSelectionWithoutSeparateSetButton() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val editor = activity.findViewById<EditText>(R.id.exactMinutes)
        editor.requestFocus()
        editor.setText("91")
        editor.onEditorAction(EditorInfo.IME_ACTION_DONE)
        assertEquals("1 hour 31 minutes", activity.findViewById<TextView>(R.id.selectedValue).text.toString())
        assertFalse(editor.hasFocus())
        controller.pause().stop().destroy()
    }
}
