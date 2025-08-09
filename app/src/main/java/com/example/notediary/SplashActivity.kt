package com.example.notediary

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {

    private val splashTimeOut: Long = 3000 // 3 seconds
    private lateinit var sharedPreferences: SharedPreferences

    companion object {
        const val PREF_NAME = "app_preferences"
        const val KEY_FIRST_TIME = "is_first_time"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Hide action bar
        supportActionBar?.hide()

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        // Handler to check first-time user after splash timeout
        Handler(Looper.getMainLooper()).postDelayed({
            checkFirstTimeUser()
        }, splashTimeOut)
    }

    private fun checkFirstTimeUser() {
        val isFirstTime = sharedPreferences.getBoolean(KEY_FIRST_TIME, true)

        if (isFirstTime) {
            // First time user - show onboarding
            val intent = Intent(this, OnboardingActivity::class.java)
            startActivity(intent)
        } else {
            // Returning user - go directly to main activity
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }

        // Close this activity
        finish()
    }
}
