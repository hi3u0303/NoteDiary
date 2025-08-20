package com.example.notediary.base

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.notediary.utils.LanguageManager

/**
 * Base Activity that handles locale changes for all activities in the app
 * All activities should extend this class to support language switching
 */
abstract class BaseActivity : AppCompatActivity() {
    
    private lateinit var languageManager: LanguageManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize LanguageManager
        languageManager = LanguageManager.getInstance()
        languageManager.initialize(this)
    }
    
    override fun attachBaseContext(newBase: Context?) {
        if (newBase == null) {
            super.attachBaseContext(newBase)
            return
        }
        
        // Initialize LanguageManager if not already initialized
        val languageManager = LanguageManager.getInstance()
        languageManager.initialize(newBase)
        
        // Apply the saved locale to the context
        val contextWithLocale = languageManager.setLocale(newBase)
        super.attachBaseContext(contextWithLocale)
    }
    
    /**
     * Method to change language and recreate activity
     * Call this when user selects a new language
     */
    protected fun changeLanguage(languageCode: String) {
        if (::languageManager.isInitialized) {
            // Save the new language
            languageManager.saveLanguage(languageCode)
            
            // Recreate the activity to apply the new language
            recreate()
        }
    }
    
    /**
     * Get current language code
     */
    protected fun getCurrentLanguage(): String {
        return if (::languageManager.isInitialized) {
            languageManager.getCurrentLanguage()
        } else {
            LanguageManager.LANGUAGE_VIETNAMESE // Default
        }
    }
    
    /**
     * Check if language is supported
     */
    protected fun isLanguageSupported(languageCode: String): Boolean {
        return if (::languageManager.isInitialized) {
            languageManager.isLanguageSupported(languageCode)
        } else {
            false
        }
    }
}
