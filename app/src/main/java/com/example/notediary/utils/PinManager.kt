package com.example.notediary.utils

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

class PinManager private constructor(context: Context) {
    
    private val sharedPreferences: SharedPreferences = 
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    
    companion object {
        private const val PREF_NAME = "pin_preferences"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_ENABLED = "pin_enabled"
        private const val KEY_PIN_ATTEMPTS = "pin_attempts"
        private const val KEY_LAST_ATTEMPT_TIME = "last_attempt_time"
        private const val MAX_ATTEMPTS = 5
        private const val LOCKOUT_DURATION = 30 * 1000L // 30 seconds
        
        @Volatile
        private var INSTANCE: PinManager? = null
        
        fun getInstance(context: Context): PinManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PinManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    /**
     * Check if PIN lock is enabled
     */
    fun isPinEnabled(): Boolean {
        return sharedPreferences.getBoolean(KEY_PIN_ENABLED, false)
    }
    
    /**
     * Enable or disable PIN lock
     */
    fun setPinEnabled(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean(KEY_PIN_ENABLED, enabled)
            .apply()
    }
    
    /**
     * Set up a new PIN
     */
    fun setupPin(pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            return false
        }
        
        val hashedPin = hashPin(pin)
        sharedPreferences.edit()
            .putString(KEY_PIN_HASH, hashedPin)
            .putBoolean(KEY_PIN_ENABLED, true)
            .putInt(KEY_PIN_ATTEMPTS, 0)
            .apply()
        
        return true
    }
    
    /**
     * Verify PIN
     */
    fun verifyPin(pin: String): Boolean {
        if (!isPinEnabled()) return true
        
        if (isLockedOut()) {
            return false
        }
        
        val storedHash = sharedPreferences.getString(KEY_PIN_HASH, null) ?: return false
        val inputHash = hashPin(pin)
        
        if (storedHash == inputHash) {
            // Reset attempts on successful verification
            sharedPreferences.edit()
                .putInt(KEY_PIN_ATTEMPTS, 0)
                .apply()
            return true
        } else {
            // Increment failed attempts
            val attempts = sharedPreferences.getInt(KEY_PIN_ATTEMPTS, 0) + 1
            sharedPreferences.edit()
                .putInt(KEY_PIN_ATTEMPTS, attempts)
                .putLong(KEY_LAST_ATTEMPT_TIME, System.currentTimeMillis())
                .apply()
            return false
        }
    }
    
    /**
     * Change existing PIN
     */
    fun changePin(currentPin: String, newPin: String): Boolean {
        if (!verifyPin(currentPin)) {
            return false
        }
        
        return setupPin(newPin)
    }
    
    /**
     * Remove PIN (requires current PIN verification)
     */
    fun removePin(currentPin: String): Boolean {
        if (!verifyPin(currentPin)) {
            return false
        }
        
        sharedPreferences.edit()
            .remove(KEY_PIN_HASH)
            .putBoolean(KEY_PIN_ENABLED, false)
            .putInt(KEY_PIN_ATTEMPTS, 0)
            .apply()
        
        return true
    }
    
    /**
     * Check if user is locked out due to too many failed attempts
     */
    fun isLockedOut(): Boolean {
        val attempts = sharedPreferences.getInt(KEY_PIN_ATTEMPTS, 0)
        if (attempts < MAX_ATTEMPTS) return false
        
        val lastAttemptTime = sharedPreferences.getLong(KEY_LAST_ATTEMPT_TIME, 0)
        val currentTime = System.currentTimeMillis()
        
        return (currentTime - lastAttemptTime) < LOCKOUT_DURATION
    }
    
    /**
     * Get remaining lockout time in seconds
     */
    fun getRemainingLockoutTime(): Long {
        if (!isLockedOut()) return 0
        
        val lastAttemptTime = sharedPreferences.getLong(KEY_LAST_ATTEMPT_TIME, 0)
        val currentTime = System.currentTimeMillis()
        val elapsed = currentTime - lastAttemptTime
        
        return (LOCKOUT_DURATION - elapsed) / 1000
    }
    
    /**
     * Get number of failed attempts
     */
    fun getFailedAttempts(): Int {
        return sharedPreferences.getInt(KEY_PIN_ATTEMPTS, 0)
    }
    
    /**
     * Reset PIN (emergency function - should be used carefully)
     */
    fun resetPin() {
        sharedPreferences.edit()
            .remove(KEY_PIN_HASH)
            .putBoolean(KEY_PIN_ENABLED, false)
            .putInt(KEY_PIN_ATTEMPTS, 0)
            .apply()
    }
    
    /**
     * Hash PIN using SHA-256
     */
    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(pin.toByteArray())
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}
