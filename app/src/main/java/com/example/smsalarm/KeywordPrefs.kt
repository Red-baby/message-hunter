package com.example.smsalarm

import android.content.Context
import java.util.Locale

object KeywordPrefs {
    private const val PREFS_NAME = "sms_alarm_prefs"
    private const val KEY_KEYWORDS = "keywords"

    fun saveKeywords(context: Context, rawKeywords: String) {
        val canonical = parseKeywords(rawKeywords, lowercase = false)
            .joinToString(separator = ", ")
        prefs(context).edit().putString(KEY_KEYWORDS, canonical).apply()
    }

    fun rawKeywords(context: Context): String {
        return prefs(context).getString(KEY_KEYWORDS, "").orEmpty()
    }

    fun getDisplayKeywords(context: Context): List<String> {
        return parseKeywords(rawKeywords(context), lowercase = false)
    }

    fun getKeywords(context: Context): List<String> {
        return getDisplayKeywords(context).map { it.lowercase(Locale.ROOT) }
    }

    fun appendKeywords(context: Context, rawKeywords: String): Int {
        val existing = LinkedHashMap<String, String>()
        getDisplayKeywords(context).forEach { keyword ->
            existing[keyword.lowercase(Locale.ROOT)] = keyword
        }

        var addedCount = 0
        parseKeywords(rawKeywords, lowercase = false).forEach { keyword ->
            val key = keyword.lowercase(Locale.ROOT)
            if (existing.containsKey(key).not()) {
                existing[key] = keyword
                addedCount++
            }
        }

        if (addedCount > 0) {
            val canonical = existing.values.joinToString(separator = ", ")
            prefs(context).edit().putString(KEY_KEYWORDS, canonical).apply()
        }
        return addedCount
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun parseKeywords(rawKeywords: String, lowercase: Boolean): List<String> {
        val normalized = rawKeywords
            .replace('\uFF0C', ',')
            .replace('\uFF1B', ';')

        return normalized
            .split(",", ";", "\n", "\r")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { if (lowercase) it.lowercase(Locale.ROOT) else it }
            .distinct()
    }
}
