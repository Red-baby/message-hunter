package com.example.smsalarm

import android.Manifest
import android.app.ActivityManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class SystemCheckActivity : AppCompatActivity() {

    private lateinit var permissionStatus: TextView
    private lateinit var systemCheckReminder: TextView
    private lateinit var systemCheckSummary: TextView
    private lateinit var systemCheckVendorHint: TextView

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            updatePermissionStatus()
            updateSystemConfigCard()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_system_check)

        permissionStatus = findViewById(R.id.permissionStatus)
        systemCheckReminder = findViewById(R.id.systemCheckReminder)
        systemCheckSummary = findViewById(R.id.systemCheckSummary)
        systemCheckVendorHint = findViewById(R.id.systemCheckVendorHint)

        val backHomeButton: Button = findViewById(R.id.backHomeButton)
        val permissionButton: Button = findViewById(R.id.permissionButton)
        val openNotificationSettingsButton: Button = findViewById(R.id.openNotificationSettingsButton)
        val openAppDetailsSettingsButton: Button = findViewById(R.id.openAppDetailsSettingsButton)

        backHomeButton.setOnClickListener {
            finish()
        }
        permissionButton.setOnClickListener {
            requestMissingPermissions()
        }
        openNotificationSettingsButton.setOnClickListener {
            openNotificationSettings()
        }
        openAppDetailsSettingsButton.setOnClickListener {
            openAppDetailsSettings()
        }

        updatePermissionStatus()
        updateSystemConfigCard()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionStatus()
        updateSystemConfigCard()
    }

    private fun requestMissingPermissions() {
        val missing = mutableListOf<String>()
        if (!isGranted(Manifest.permission.RECEIVE_SMS)) {
            missing += Manifest.permission.RECEIVE_SMS
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !isGranted(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            missing += Manifest.permission.POST_NOTIFICATIONS
        }

        if (missing.isEmpty()) {
            toast(R.string.all_permissions_granted)
            updatePermissionStatus()
            updateSystemConfigCard()
            return
        }

        permissionLauncher.launch(missing.toTypedArray())
    }

    private fun updatePermissionStatus() {
        val smsGranted = isGranted(Manifest.permission.RECEIVE_SMS)
        val notificationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            NotificationManagerCompat.from(this).areNotificationsEnabled()
        }

        val keywordsText = KeywordPrefs.rawKeywords(this).ifBlank { getString(R.string.none) }
        val statusText = buildString {
            append(getString(R.string.permission_status)).append('\n')
            append(getString(R.string.permission_sms))
            append(':')
            append(if (smsGranted) getString(R.string.granted) else getString(R.string.denied))
            append('\n')
            append(getString(R.string.permission_notification))
            append(':')
            append(
                if (notificationGranted) {
                    getString(R.string.granted)
                } else {
                    getString(R.string.denied)
                }
            )
            append('\n')
            append(getString(R.string.current_keywords, keywordsText))
        }
        permissionStatus.text = statusText
    }

    private fun updateSystemConfigCard() {
        val smsGranted = isGranted(Manifest.permission.RECEIVE_SMS)
        val notificationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isGranted(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            NotificationManagerCompat.from(this).areNotificationsEnabled()
        }

        val batteryOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = getSystemService(PowerManager::class.java)
            pm?.isIgnoringBatteryOptimizations(packageName) == true
        } else {
            true
        }

        val backgroundRestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val am = getSystemService(ActivityManager::class.java)
            am?.isBackgroundRestricted == true
        } else {
            false
        }

        val summary = buildString {
            appendCheckLine(
                index = 1,
                label = getString(R.string.check_item_sms_permission),
                status = if (smsGranted) getString(R.string.check_status_ok)
                else getString(R.string.check_status_need_action),
                detail = if (smsGranted) getString(R.string.granted) else getString(R.string.denied)
            )
            append('\n')
            appendCheckLine(
                index = 2,
                label = getString(R.string.check_item_notification_permission),
                status = if (notificationGranted) getString(R.string.check_status_ok)
                else getString(R.string.check_status_need_action),
                detail = if (notificationGranted) getString(R.string.granted) else getString(R.string.denied)
            )
            append('\n')
            appendCheckLine(
                index = 3,
                label = getString(R.string.check_item_battery_optimization),
                status = if (batteryOk) getString(R.string.check_status_ok)
                else getString(R.string.check_status_need_action),
                detail = if (batteryOk) {
                    getString(R.string.battery_optimization_ok_detail)
                } else {
                    getString(R.string.battery_optimization_risk_detail)
                }
            )
            append('\n')
            appendCheckLine(
                index = 4,
                label = getString(R.string.check_item_background_restricted),
                status = if (backgroundRestricted) {
                    getString(R.string.check_status_need_action)
                } else {
                    getString(R.string.check_status_ok)
                },
                detail = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                    getString(R.string.background_restriction_legacy_detail)
                } else if (backgroundRestricted) {
                    getString(R.string.background_restriction_risk_detail)
                } else {
                    getString(R.string.background_restriction_ok_detail)
                }
            )
            append('\n')
            appendCheckLine(
                index = 5,
                label = getString(R.string.check_item_autostart),
                status = getString(R.string.check_status_manual),
                detail = getString(R.string.autostart_manual_detail)
            )
            append('\n')
            appendCheckLine(
                index = 6,
                label = getString(R.string.check_item_task_lock),
                status = getString(R.string.check_status_manual),
                detail = getString(R.string.task_lock_manual_detail)
            )
        }
        systemCheckSummary.text = summary

        val hasRisk = !smsGranted || !notificationGranted || !batteryOk || backgroundRestricted
        if (hasRisk) {
            systemCheckReminder.setBackgroundResource(R.drawable.bg_system_hint_warning)
            systemCheckReminder.setTextColor(ContextCompat.getColor(this, R.color.ink_700))
            systemCheckReminder.text = getString(R.string.system_check_reminder_attention)
        } else {
            systemCheckReminder.setBackgroundResource(R.drawable.bg_system_hint_ok)
            systemCheckReminder.setTextColor(ContextCompat.getColor(this, R.color.ink_700))
            systemCheckReminder.text = getString(R.string.system_check_reminder_ok)
        }

        systemCheckVendorHint.text = buildVendorHint()
    }

    private fun StringBuilder.appendCheckLine(
        index: Int,
        label: String,
        status: String,
        detail: String
    ) {
        append(index).append(". ").append(label).append(": ").append(status)
        append('\n').append("   ").append(detail)
    }

    private fun buildVendorHint(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val normalized = manufacturer.lowercase(Locale.ROOT)
        return when {
            normalized.contains("xiaomi") || normalized.contains("redmi") ->
                getString(R.string.vendor_hint_xiaomi)

            normalized.contains("oppo") ||
                normalized.contains("oneplus") ||
                normalized.contains("realme") -> getString(R.string.vendor_hint_oppo)

            normalized.contains("vivo") || normalized.contains("iqoo") ->
                getString(R.string.vendor_hint_vivo)

            normalized.contains("huawei") || normalized.contains("honor") ->
                getString(R.string.vendor_hint_huawei)

            else -> getString(
                R.string.vendor_hint_generic,
                if (manufacturer.isBlank()) "Unknown" else manufacturer
            )
        }
    }

    private fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        openSettingsSafely(intent)
    }

    private fun openAppDetailsSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        openSettingsSafely(intent)
    }

    private fun openSettingsSafely(intent: Intent) {
        runCatching {
            startActivity(intent)
        }.onFailure {
            toast(R.string.open_settings_failed)
        }
    }

    private fun isGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(this, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun toast(messageRes: Int) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
    }
}
