package com.example.data.repository

import android.content.SharedPreferences
import android.util.Log

class SettingsRepository(private val sharedPreferences: SharedPreferences) {

    fun isShowcaseModeEnabled(): Boolean {
        return try {
            sharedPreferences.getBoolean("showcase_mode_enabled", false)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading showcase_mode_enabled", e)
            false
        }
    }

    fun setShowcaseModeEnabled(enabled: Boolean) {
        try {
            sharedPreferences.edit().putBoolean("showcase_mode_enabled", enabled).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving showcase_mode_enabled", e)
        }
    }

    fun isBackupPrivacySafeEnabled(): Boolean {
        return try {
            sharedPreferences.getBoolean("backup_privacy_safe_enabled", true)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading backup_privacy_safe_enabled", e)
            true
        }
    }

    fun setBackupPrivacySafeEnabled(enabled: Boolean) {
        try {
            sharedPreferences.edit().putBoolean("backup_privacy_safe_enabled", enabled).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving backup_privacy_safe_enabled", e)
        }
    }

    fun getLastBackupTime(): Long {
        return try {
            sharedPreferences.getLong("last_backup_time", 0L)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading last_backup_time", e)
            0L
        }
    }

    fun setLastBackupTime(time: Long) {
        try {
            sharedPreferences.edit().putLong("last_backup_time", time).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving last_backup_time", e)
        }
    }

    fun getLastBackupType(): String? {
        return try {
            sharedPreferences.getString("last_backup_type", null)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading last_backup_type", e)
            null
        }
    }

    fun setLastBackupType(type: String) {
        try {
            sharedPreferences.edit().putString("last_backup_type", type).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving last_backup_type", e)
        }
    }

    fun getLastBackupItemCount(): Int {
        return try {
            sharedPreferences.getInt("last_backup_item_count", 0)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading last_backup_item_count", e)
            0
        }
    }

    fun setLastBackupItemCount(count: Int) {
        try {
            sharedPreferences.edit().putInt("last_backup_item_count", count).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving last_backup_item_count", e)
        }
    }

    fun getLastValidationStatus(): String? {
        return try {
            sharedPreferences.getString("last_validation_status", null)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading last_validation_status", e)
            null
        }
    }

    fun setLastValidationStatus(status: String) {
        try {
            sharedPreferences.edit().putString("last_validation_status", status).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving last_validation_status", e)
        }
    }

    fun hasCompletedOnboarding(): Boolean {
        return try {
            sharedPreferences.getBoolean("has_completed_onboarding", false)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading has_completed_onboarding", e)
            false
        }
    }

    fun setCompletedOnboarding(completed: Boolean) {
        try {
            sharedPreferences.edit().putBoolean("has_completed_onboarding", completed).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving has_completed_onboarding", e)
        }
    }

    fun isDemoWalkthroughEnabled(): Boolean {
        return try {
            sharedPreferences.getBoolean("demo_walkthrough_enabled", false)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading demo_walkthrough_enabled", e)
            false
        }
    }

    fun setDemoWalkthroughEnabled(enabled: Boolean) {
        try {
            sharedPreferences.edit().putBoolean("demo_walkthrough_enabled", enabled).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving demo_walkthrough_enabled", e)
        }
    }

    fun normalizeAppLanguage(language: String?): String {
        return if (language != null && setOf("system", "en", "zh", "ms").contains(language)) {
            language
        } else {
            "system"
        }
    }

    fun normalizeGeneratedContentLanguage(language: String?): String {
        return if (language != null && setOf("follow_app", "en", "zh", "ms").contains(language)) {
            language
        } else {
            "follow_app"
        }
    }

    fun getAppLanguage(): String {
        return try {
            val stored = sharedPreferences.getString("app_language", "system")
            normalizeAppLanguage(stored)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading app_language", e)
            "system"
        }
    }

    fun setAppLanguage(language: String) {
        try {
            val normalized = normalizeAppLanguage(language)
            sharedPreferences.edit().putString("app_language", normalized).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving app_language", e)
        }
    }

    fun getGeneratedContentLanguage(): String {
        return try {
            val stored = sharedPreferences.getString("generated_content_language", "follow_app")
            normalizeGeneratedContentLanguage(stored)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading generated_content_language", e)
            "follow_app"
        }
    }

    fun setGeneratedContentLanguage(language: String) {
        try {
            val normalized = normalizeGeneratedContentLanguage(language)
            sharedPreferences.edit().putString("generated_content_language", normalized).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving generated_content_language", e)
        }
    }

    fun getGeminiDisclosureVersion(): Int {
        return try {
            sharedPreferences.getInt("gemini_disclosure_version", 0)
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error reading gemini_disclosure_version", e)
            0
        }
    }

    fun setGeminiDisclosureVersion(version: Int) {
        try {
            sharedPreferences.edit().putInt("gemini_disclosure_version", version).apply()
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Error saving gemini_disclosure_version", e)
        }
    }

    fun isGeminiDisclosureAccepted(): Boolean {
        return getGeminiDisclosureVersion() == CURRENT_DISCLOSURE_VERSION
    }

    fun setGeminiDisclosureAccepted(accepted: Boolean) {
        setGeminiDisclosureVersion(if (accepted) CURRENT_DISCLOSURE_VERSION else 0)
    }

    companion object {
        const val CURRENT_DISCLOSURE_VERSION = 1
    }
}
