package com.example.smsalarm

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AlertActivity : AppCompatActivity() {

    private lateinit var keywordText: TextView
    private lateinit var senderText: TextView
    private lateinit var bodyText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alert)
        configureWindowForAlert()

        keywordText = findViewById(R.id.keywordText)
        senderText = findViewById(R.id.senderText)
        bodyText = findViewById(R.id.bodyText)
        val stopButton: Button = findViewById(R.id.stopAlertButton)

        bindIntentData()

        stopButton.setOnClickListener {
            AlertService.stop(this)
            finish()
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        bindIntentData()
    }

    private fun bindIntentData() {
        val keyword = intent.getStringExtra(AlertService.EXTRA_KEYWORD).orEmpty()
        val sender = intent.getStringExtra(AlertService.EXTRA_SENDER)
            .orEmpty()
            .ifBlank { getString(R.string.unknown_sender) }
        val smsBody = intent.getStringExtra(AlertService.EXTRA_SMS_BODY).orEmpty()

        keywordText.text = getString(R.string.alert_screen_keyword, keyword.ifBlank { "-" })
        senderText.text = getString(R.string.alert_screen_sender, sender)
        bodyText.text = smsBody
    }

    private fun configureWindowForAlert() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
