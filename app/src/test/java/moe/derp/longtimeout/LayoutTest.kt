package moe.derp.longtimeout

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-mdpi", shadows = [WriteAccessShadow::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LayoutTest {
    @Test fun portraitAndKeyboardSizedViewportKeepPrimaryActionVisible() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val a = controller.get()
        a.findViewById<EditText>(R.id.exactMinutes).setText("91")
        a.findViewById<EditText>(R.id.exactMinutes).onEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_DONE)
        val root = a.findViewById<FrameLayout>(android.R.id.content).getChildAt(0)
        for (height in listOf(640, 340)) {
            root.measure(View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            root.layout(0, 0, 360, height)
            val button = a.findViewById<View>(R.id.applyButton)
            val location = IntArray(2)
            button.getLocationInWindow(location)
            val rootLocation = IntArray(2)
            root.getLocationInWindow(rootLocation)
            assertTrue(button.height >= 48)
            assertTrue(location[1] - rootLocation[1] + button.height <= height)
            val bitmap = Bitmap.createBitmap(360, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(com.google.android.material.color.MaterialColors.getColor(root, com.google.android.material.R.attr.colorSurface))
            root.draw(canvas)
            val output = File("build/reports/ui/portrait-${height}.png")
            output.parentFile.mkdirs()
            output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        controller.pause().stop().destroy()
    }
}
