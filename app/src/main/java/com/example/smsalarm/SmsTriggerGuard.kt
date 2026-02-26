package com.example.smsalarm

import android.content.Context

object SmsTriggerGuard {
    private const val PREFS_NAME = "sms_trigger_guard"
    private const val KEY_LAST_SIGNATURE = "last_signature"
    private const val KEY_LAST_TS = "last_ts"
    private const val DUPLICATE_WINDOW_MS = 90_000L

    fun shouldTrigger(context: Context, sender: String, body: String): Boolean {
        val now = System.currentTimeMillis()
        val signature = buildSignature(sender, body)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSignature = prefs.getString(KEY_LAST_SIGNATURE, null)
        val lastTs = prefs.getLong(KEY_LAST_TS, 0L)

        val isDuplicate = signature == lastSignature && (now - lastTs) in 0 until DUPLICATE_WINDOW_MS
        if (isDuplicate) {
            return false
        }

        prefs.edit()
            .putString(KEY_LAST_SIGNATURE, signature)
            .putLong(KEY_LAST_TS, now)
            .apply()
        return true
    }

    private fun buildSignature(sender: String, body: String): String {
        return "${sender.trim()}|${body.trim()}".hashCode().toString()
    }
}
