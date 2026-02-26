package com.example.smsalarm

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class KeywordConfigActivity : AppCompatActivity() {

    private lateinit var keywordInput: EditText
    private lateinit var savedKeywordsPreview: TextView
    private lateinit var showKeywordsButton: Button
    private var isSavedKeywordsExpanded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_keyword_config)

        val backHomeButton: Button = findViewById(R.id.backHomeButton)
        val saveButton: Button = findViewById(R.id.saveButton)
        keywordInput = findViewById(R.id.keywordInput)
        savedKeywordsPreview = findViewById(R.id.savedKeywordsPreview)
        showKeywordsButton = findViewById(R.id.showKeywordsButton)

        backHomeButton.setOnClickListener {
            finish()
        }

        saveButton.setOnClickListener {
            val rawKeywords = keywordInput.text?.toString().orEmpty()
            if (rawKeywords.isBlank()) {
                toast(R.string.keyword_input_empty)
                return@setOnClickListener
            }

            val addedCount = KeywordPrefs.appendKeywords(this, rawKeywords)
            if (addedCount == 0) {
                toast(R.string.keyword_no_new_added)
                return@setOnClickListener
            }

            keywordInput.text?.clear()
            isSavedKeywordsExpanded = false
            toast(R.string.keyword_saved)
            updateSavedKeywordsPreview()
        }

        showKeywordsButton.setOnClickListener {
            isSavedKeywordsExpanded = !isSavedKeywordsExpanded
            updateSavedKeywordsPreview()
        }

        updateSavedKeywordsPreview()
    }

    override fun onResume() {
        super.onResume()
        updateSavedKeywordsPreview()
    }

    private fun updateSavedKeywordsPreview() {
        val keywords = KeywordPrefs.getDisplayKeywords(this)
        if (keywords.isEmpty()) {
            isSavedKeywordsExpanded = false
            savedKeywordsPreview.text = getString(R.string.saved_keywords_preview_empty)
            showKeywordsButton.visibility = View.GONE
            return
        }

        val shouldCollapse = keywords.size > 2 && !isSavedKeywordsExpanded
        val visibleKeywords = if (shouldCollapse) keywords.take(2) else keywords
        val lines = visibleKeywords.mapIndexed { index, keyword ->
            "${index + 1}. $keyword"
        }.toMutableList()

        if (shouldCollapse) {
            val hiddenCount = keywords.size - visibleKeywords.size
            lines += getString(R.string.saved_keywords_collapsed_hint, hiddenCount)
        }

        savedKeywordsPreview.text = lines.joinToString(separator = "\n")

        if (keywords.size > 2) {
            showKeywordsButton.visibility = View.VISIBLE
            showKeywordsButton.setText(
                if (isSavedKeywordsExpanded) {
                    R.string.collapse_saved_keywords
                } else {
                    R.string.show_saved_keywords
                }
            )
        } else {
            showKeywordsButton.visibility = View.GONE
        }
    }

    private fun toast(messageRes: Int) {
        Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
    }
}
