package com.chulo.kaching.util

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import java.util.Locale

/**
 * Helper class for managing app locale (language) settings.
 * Allows switching between Vietnamese and English independent of system settings.
 */
object LocaleHelper {
    
    private const val PREFS_NAME = "kaching_prefs"
    private const val KEY_LANGUAGE = "selected_language"
    
    const val LANGUAGE_VIETNAMESE = "vi"
    const val LANGUAGE_ENGLISH = "en"
    
    /**
     * Set the app locale and save preference.
     */
    fun setLocale(context: Context, languageCode: String): Context {
        saveLanguage(context, languageCode)
        return updateResources(context, languageCode)
    }
    
    /**
     * Get saved language preference.
     */
    fun getSavedLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE, LANGUAGE_VIETNAMESE) ?: LANGUAGE_VIETNAMESE
    }
    
    /**
     * Save language preference.
     */
    private fun saveLanguage(context: Context, languageCode: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE, languageCode).apply()
    }
    
    /**
     * Update app resources with new locale.
     */
    private fun updateResources(context: Context, languageCode: String): Context {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        
        return context.createConfigurationContext(config)
    }
    
    /**
     * Apply saved locale on context.
     * Call this in Activity.attachBaseContext().
     */
    fun onAttach(context: Context): Context {
        val savedLanguage = getSavedLanguage(context)
        return updateResources(context, savedLanguage)
    }
    
    /**
     * Get display name of current language.
     */
    fun getLanguageDisplayName(context: Context): String {
        return when (getSavedLanguage(context)) {
            LANGUAGE_VIETNAMESE -> "Tiếng Việt"
            LANGUAGE_ENGLISH -> "English"
            else -> "Tiếng Việt"
        }
    }
}
