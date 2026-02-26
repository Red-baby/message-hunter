package com.example.smsalarm

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val stepKeywordButton: Button = findViewById(R.id.stepKeywordButton)
        val stepTestButton: Button = findViewById(R.id.stepTestButton)
        val stepSystemCheckButton: Button = findViewById(R.id.stepSystemCheckButton)

        stepKeywordButton.setOnClickListener {
            startActivity(Intent(this, KeywordConfigActivity::class.java))
        }

        stepTestButton.setOnClickListener {
            startActivity(Intent(this, TestEffectActivity::class.java))
        }

        stepSystemCheckButton.setOnClickListener {
            startActivity(Intent(this, SystemCheckActivity::class.java))
        }
    }
}
