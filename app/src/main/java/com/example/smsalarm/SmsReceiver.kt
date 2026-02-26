package com.example.smsalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import java.util.Locale

class SmsReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "SmsReceiver"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        runCatching {
            if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
                return
            }

            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            if (messages.isEmpty()) {
                return
            }

            val smsBody = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
            if (smsBody.isBlank()) {
                return
            }

            val keywords = KeywordPrefs.getKeywords(context)
            if (keywords.isEmpty()) {
                return
            }

            val normalizedBody = smsBody.lowercase(Locale.ROOT)
            val hitKeyword = keywords.firstOrNull { keyword ->
                normalizedBody.contains(keyword)
            } ?: return

            val sender = messages.firstOrNull()?.originatingAddress.orEmpty()
            if (!SmsTriggerGuard.shouldTrigger(context, sender, smsBody)) {
                Log.d(TAG, "Skip duplicate SMS alert trigger")
                return
            }

            val started = AlertService.start(context, smsBody, hitKeyword, sender)
            if (!started) {
                Log.w(TAG, "Foreground service start blocked, using notification fallback")
                AlertFallbackNotifier.notify(context, smsBody, hitKeyword, sender)
            }
        }.onFailure {
            Log.e(TAG, "SMS receive handling failed", it)
        }
    }
}
