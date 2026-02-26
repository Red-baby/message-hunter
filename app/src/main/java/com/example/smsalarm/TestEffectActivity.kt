package com.example.smsalarm

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class TestEffectActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_test_effect)

        val backHomeButton: Button = findViewById(R.id.backHomeButton)
        val testButton: Button = findViewById(R.id.testButton)
        val stopButton: Button = findViewById(R.id.stopButtonMain)

        backHomeButton.setOnClickListener {
            finish()
        }

        testButton.setOnClickListener {
            runTestAlert()
        }

        stopButton.setOnClickListener {
            AlertService.stop(this)
            toast(R.string.stop_alert_sent)
        }
    }

    private fun runTestAlert() {
        val keywords = KeywordPrefs.getKeywords(this)
        if (keywords.isEmpty()) {
            toast(R.string.keyword_required_for_test)
            return
        }

        val started = AlertService.start(
            context = this,
            smsBody = getString(R.string.test_sms_body),
            keyword = keywords.first(),
            sender = "10086"
        )
        if (!started) {
            AlertFallbackNotifier.notify(
                context = this,
                smsBody = getString(R.string.test_sms_body),
                keyword = keywords.first(),
                sender = "10086"
            )
        }
    }

    private fun toast(messageRes: Int) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
    }
}
