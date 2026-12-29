package moe.derp.longtimeout

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.EditorInfo
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.color.DynamicColors
import moe.derp.longtimeout.databinding.ActivityMainBinding
import kotlin.math.roundToLong

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var selectedMillis = TimeoutValue.MIN_MILLIS
    private var pendingMillis: Long? = null
    private var syncing = false
    private var keyboardWasVisible = false
    private var pendingEnforcement = false
    private val adminLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val requested = pendingEnforcement
        pendingEnforcement = false
        if (requested && Enforcement.authorized(this)) enableEnforcement()
        else binding.feedback.setText(R.string.enforce_not_enabled)
        refreshEnforcement()
    }
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val requested = pendingMillis
        pendingMillis = null
        if (requested != null && Settings.System.canWrite(this)) writeTimeout(requested)
        else if (requested != null) binding.feedback.text = getString(R.string.access_needed)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            val visible = insets.isVisible(WindowInsetsCompat.Type.ime())
            if (keyboardWasVisible && !visible && binding.exactMinutes.hasFocus()) finishEditing()
            keyboardWasVisible = visible
            insets
        }
        selectedMillis = savedInstanceState?.getLong("selected")
            ?: TimeoutValue.fromMinutes((readTimeout() / 60_000.0).roundToLong())
        pendingMillis = savedInstanceState?.getLong("pending", -1)?.takeIf { it > 0 }
        pendingEnforcement = savedInstanceState?.getBoolean("pendingEnforcement", false) ?: false
        showSelection(selectedMillis)
        savedInstanceState?.getString("raw")?.let { binding.exactMinutes.setText(it) }
        binding.timeoutSlider.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                showSelection(TimeoutValue.fromMinutes((TimeoutValue.fromProgress(value.toInt()) / 60_000.0).roundToLong()))
                binding.feedback.text = ""
                hideKeyboard()
            }
        }
        binding.exactMinutes.doAfterTextChanged {
            if (!syncing) {
                binding.minutesInput.error = null
                binding.feedback.text = ""
            }
        }
        binding.exactMinutes.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) {
                if (finishEditing()) hideKeyboard()
                true
            } else false
        }
        binding.exactMinutes.setOnFocusChangeListener { _, focused ->
            if (!focused) commitEditor()
        }
        binding.enforceSwitch.setOnClickListener {
            if (Enforcement.enabled(this)) {
                pendingEnforcement = false
                Enforcement.stop(this)
                refreshEnforcement()
                return@setOnClickListener
            }
            binding.enforceSwitch.isChecked = false
            com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.enforce_title)
                .setMessage(R.string.enforce_consent)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.continue_label) { _, _ ->
                    if (Enforcement.authorized(this)) {
                        enableEnforcement()
                        return@setPositiveButton
                    }
                    pendingEnforcement = true
                    try {
                        adminLauncher.launch(Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                            .putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                                android.content.ComponentName(this, "$packageName.ScreenOffAdmin"))
                            .putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                getString(R.string.enforce_admin_reason)))
                    } catch (_: android.content.ActivityNotFoundException) {
                        pendingEnforcement = false
                        binding.feedback.setText(R.string.permission_unavailable)
                    }
                }.show()
        }
        binding.applyButton.setOnClickListener {
            if (commitEditor()) {
                hideKeyboard()
                binding.exactMinutes.clearFocus()
                if (Settings.System.canWrite(this)) writeTimeout(selectedMillis)
                else {
                    pendingMillis = selectedMillis
                    try {
                        permissionLauncher.launch(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            "package:$packageName".toUri()))
                    } catch (_: android.content.ActivityNotFoundException) {
                        pendingMillis = null
                        binding.feedback.text = getString(R.string.permission_unavailable)
                    }
                }
            }
        }
    }

    private fun enableEnforcement() {
        if (!Enforcement.start(this)) binding.feedback.setText(R.string.enforce_failed)
        else if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 61)
        }
        refreshEnforcement()
    }

    private fun refreshEnforcement() {
        binding.enforceSwitch.isChecked = Enforcement.enabled(this) && Enforcement.authorized(this)
    }

    override fun onResume() {
        super.onResume()
        if (Enforcement.enabled(this)) {
            if (Enforcement.authorized(this)) {
                if (!Enforcement.start(this)) binding.feedback.setText(R.string.enforce_failed)
            } else Enforcement.stop(this)
        }
        refreshEnforcement()
        binding.currentValue.text = getString(R.string.current_timeout, systemLabel(readTimeout()))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("pendingEnforcement", pendingEnforcement)
        outState.putLong("selected", selectedMillis)
        outState.putString("raw", binding.exactMinutes.text.toString())
        pendingMillis?.let { outState.putLong("pending", it) }
        super.onSaveInstanceState(outState)
    }

    private fun readTimeout() = Settings.System.getLong(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30_000L)

    private fun systemLabel(millis: Long): String = when {
        millis < 60_000L -> getString(R.string.seconds_value, millis / 1000)
        millis % 60_000L != 0L -> getString(R.string.seconds_value, millis / 1000)
        else -> TimeoutValue.label(millis)
    }

    private fun commitEditor(): Boolean {
        val minutes = binding.exactMinutes.text?.toString()?.toLongOrNull()
        if (minutes == null || minutes !in 1L..10_080L) {
            binding.minutesInput.error = getString(R.string.enter_minutes)
            return false
        }
        showSelection(minutes * 60_000L)
        return true
    }

    private fun finishEditing(): Boolean {
        if (!commitEditor()) return false
        binding.exactMinutes.clearFocus()
        return true
    }

    private fun showSelection(millis: Long) {
        syncing = true
        selectedMillis = millis
        binding.selectedValue.text = TimeoutValue.label(millis)
        binding.timeoutSlider.value = TimeoutValue.toProgress(millis).toFloat()
        val text = (millis / 60_000L).toString()
        if (binding.exactMinutes.text.toString() != text) binding.exactMinutes.setText(text)
        binding.minutesInput.error = null
        syncing = false
    }

    private fun hideKeyboard() {
        WindowCompat.getInsetsController(window, binding.root).hide(WindowInsetsCompat.Type.ime())
    }

    private fun writeTimeout(millis: Long) {
        val success = try {
            Settings.System.putLong(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, millis) && readTimeout() == millis
        } catch (_: SecurityException) { false }
        binding.currentValue.text = getString(R.string.current_timeout, systemLabel(readTimeout()))
        binding.feedback.text = if (success) getString(R.string.applied, TimeoutValue.label(millis))
            else getString(R.string.apply_failed)
    }
}
