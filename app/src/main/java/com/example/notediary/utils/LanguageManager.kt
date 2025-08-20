package com.example.notediary.utils

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import java.util.*

/**
 * Manager class for handling language/locale changes in the app
 */
class LanguageManager private constructor() {
    
    companion object {
        @Volatile
        private var INSTANCE: LanguageManager? = null
        
        private const val PREF_NAME = "language_prefs"
        private const val KEY_LANGUAGE = "selected_language"
        private const val DEFAULT_LANGUAGE = "vi" // Vietnamese as default
        
        // Supported languages
        const val LANGUAGE_VIETNAMESE = "vi"
        const val LANGUAGE_ENGLISH = "en"
        
        fun getInstance(): LanguageManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: LanguageManager().also { INSTANCE = it }
            }
        }
    }
    
    private lateinit var sharedPreferences: SharedPreferences
    
    /**
     * Initialize the LanguageManager with context
     */
    fun initialize(context: Context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }
    
    /**
     * Get the currently selected language
     */
    fun getCurrentLanguage(): String {
        return if (::sharedPreferences.isInitialized) {
            sharedPreferences.getString(KEY_LANGUAGE, DEFAULT_LANGUAGE) ?: DEFAULT_LANGUAGE
        } else {
            DEFAULT_LANGUAGE
        }
    }
    
    /**
     * Save the selected language to SharedPreferences
     */
    fun saveLanguage(languageCode: String) {
        if (::sharedPreferences.isInitialized) {
            sharedPreferences.edit()
                .putString(KEY_LANGUAGE, languageCode)
                .apply()
        }
    }
    
    /**
     * Apply locale to the given context
     */
    fun setLocale(context: Context, languageCode: String = getCurrentLanguage()): Context {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            updateResourcesLocale(context, locale)
        } else {
            updateResourcesLocaleLegacy(context, locale)
        }
    }
    
    /**
     * Update locale for Android N and above
     */
    private fun updateResourcesLocale(context: Context, locale: Locale): Context {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        return context.createConfigurationContext(configuration)
    }
    
    /**
     * Update locale for Android versions below N
     */
    @Suppress("DEPRECATION")
    private fun updateResourcesLocaleLegacy(context: Context, locale: Locale): Context {
        val resources = context.resources
        val configuration = resources.configuration
        configuration.locale = locale
        resources.updateConfiguration(configuration, resources.displayMetrics)
        return context
    }
    
    /**
     * Get display name for language code
     */
    fun getLanguageDisplayName(languageCode: String): String {
        return when (languageCode) {
            LANGUAGE_VIETNAMESE -> "Tiếng Việt"
            LANGUAGE_ENGLISH -> "English"
            else -> "Unknown"
        }
    }
    
    /**
     * Get all supported languages
     */
    fun getSupportedLanguages(): List<Pair<String, String>> {
        return listOf(
            Pair(LANGUAGE_VIETNAMESE, getLanguageDisplayName(LANGUAGE_VIETNAMESE)),
            Pair(LANGUAGE_ENGLISH, getLanguageDisplayName(LANGUAGE_ENGLISH))
        )
    }
    
    /**
     * Check if the given language code is supported
     */
    fun isLanguageSupported(languageCode: String): Boolean {
        return languageCode in listOf(LANGUAGE_VIETNAMESE, LANGUAGE_ENGLISH)
    }
}
