package com.example.notediary.utils

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase

object AnalyticsUtil {
    
    private var firebaseAnalytics: FirebaseAnalytics? = null
    
    fun initialize(context: Context) {
        try {
            firebaseAnalytics = Firebase.analytics
        } catch (e: Exception) {
            // Firebase not available or not configured
            firebaseAnalytics = null
        }
    }
    
    // Screen view events
    fun logScreenView(screenName: String, screenClass: String? = null) {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                screenClass?.let { putString(FirebaseAnalytics.Param.SCREEN_CLASS, it) }
            }
            analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        }
    }
    
    // App events
    fun logAppOpen() {
        firebaseAnalytics?.logEvent(FirebaseAnalytics.Event.APP_OPEN, null)
    }
    
    // Note events
    fun logNoteCreated(noteType: String = "text") {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putString("note_type", noteType)
            }
            analytics.logEvent("note_created", bundle)
        }
    }
    
    fun logNoteOpened(noteId: Long, isFavorite: Boolean = false) {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putLong("note_id", noteId)
                putBoolean("is_favorite", isFavorite)
            }
            analytics.logEvent("note_opened", bundle)
        }
    }
    
    fun logNoteFavorited(noteId: Long, isFavorited: Boolean) {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putLong("note_id", noteId)
                putBoolean("favorited", isFavorited)
            }
            analytics.logEvent("note_favorited", bundle)
        }
    }
    
    fun logNoteDeleted(noteId: Long, deleteType: String = "soft") {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putLong("note_id", noteId)
                putString("delete_type", deleteType) // "soft", "permanent"
            }
            analytics.logEvent("note_deleted", bundle)
        }
    }
    
    // Search events
    fun logSearch(searchTerm: String, resultCount: Int = 0) {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.SEARCH_TERM, searchTerm)
                putInt("result_count", resultCount)
            }
            analytics.logEvent(FirebaseAnalytics.Event.SEARCH, bundle)
        }
    }
    
    // Feature usage events
    fun logFeatureUsed(featureName: String, details: String? = null) {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putString("feature_name", featureName)
                details?.let { putString("details", it) }
            }
            analytics.logEvent("feature_used", bundle)
        }
    }
    
    // Category events
    fun logCategoryViewed(categoryName: String, noteCount: Int = 0) {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putString("category_name", categoryName)
                putInt("note_count", noteCount)
            }
            analytics.logEvent("category_viewed", bundle)
        }
    }
    
    // Tag events
    fun logTagUsed(tagName: String) {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putString("tag_name", tagName)
            }
            analytics.logEvent("tag_used", bundle)
        }
    }
    
    // Export/Backup events
    fun logExport(exportType: String, itemCount: Int = 0) {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putString("export_type", exportType) // "pdf", "backup", etc.
                putInt("item_count", itemCount)
            }
            analytics.logEvent("export_completed", bundle)
        }
    }
    
    // Settings events
    fun logSettingChanged(settingName: String, newValue: String) {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle().apply {
                putString("setting_name", settingName)
                putString("new_value", newValue)
            }
            analytics.logEvent("setting_changed", bundle)
        }
    }
    
    // User properties (for segmentation)
    fun setUserProperty(name: String, value: String) {
        firebaseAnalytics?.setUserProperty(name, value)
    }
    
    // Custom events with flexible parameters
    fun logCustomEvent(eventName: String, parameters: Map<String, Any>? = null) {
        firebaseAnalytics?.let { analytics ->
            val bundle = Bundle()
            parameters?.forEach { (key, value) ->
                when (value) {
                    is String -> bundle.putString(key, value)
                    is Int -> bundle.putInt(key, value)
                    is Long -> bundle.putLong(key, value)
                    is Double -> bundle.putDouble(key, value)
                    is Boolean -> bundle.putBoolean(key, value)
                    else -> bundle.putString(key, value.toString())
                }
            }
            analytics.logEvent(eventName, bundle)
        }
    }
}
