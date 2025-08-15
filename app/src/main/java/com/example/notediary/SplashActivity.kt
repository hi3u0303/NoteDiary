package com.example.notediary

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper

import androidx.appcompat.app.AppCompatActivity
import com.example.notediary.ads.AdManager

class SplashActivity : AppCompatActivity() {

    private lateinit var sharedPreferences: SharedPreferences
    private var hasNavigated = false
    private val handler = Handler(Looper.getMainLooper())
    private var timeoutRunnable: Runnable? = null
    private lateinit var adManager: AdManager
    private lateinit var pinManager: com.example.notediary.utils.PinManager


    companion object {
        const val PREF_NAME = "app_preferences"
        const val KEY_FIRST_TIME = "is_first_time"
        const val REQUEST_PIN_VERIFY = 2001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Hide action bar
        supportActionBar?.hide()

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        // Initialize PinManager
        pinManager = com.example.notediary.utils.PinManager.getInstance(this)

        // Initialize AdManager
        adManager = AdManager.getInstance(application)

        // Load and show App Open ad
        loadAppOpenAd()

        // After 10 seconds, if no ad has been shown yet, proceed
        timeoutRunnable = Runnable {
            if (!adManager.isAppOpenAdShowing()) {
                proceedAfterSplash()
            }
        }
        handler.postDelayed(timeoutRunnable!!, 10_000)

    }

    // Interstitial handled globally in Application (InterstitialAdManager)
    private fun loadInterstitial() { /* no-op */ }

    private fun proceedAfterSplash() {
        if (hasNavigated) return
        hasNavigated = true
        // cancel timeout if pending
        timeoutRunnable?.let { handler.removeCallbacks(it) }

        val isFirstTime = sharedPreferences.getBoolean(KEY_FIRST_TIME, true)
        navigateNext(isFirstTime)
        // mark App Open flow completed so interstitial counting can start
        (application as? NoteDiaryApp)?.appOpenCompleted = true
    }

    private fun navigateNext(isFirstTime: Boolean) {
        if (isFirstTime) {
            val intent = Intent(this, OnboardingActivity::class.java)
            startActivity(intent)
            finish()
        } else {
            // Check if PIN is enabled before going to MainActivity
            if (pinManager.isPinEnabled()) {
                showPinVerification()
            } else {
                val intent = Intent(this, MainActivity::class.java)
                startActivity(intent)
                finish()
            }
        }
    }

    private fun showPinVerification() {
        val intent = Intent(this, com.example.notediary.PinLockActivity::class.java)
        intent.putExtra(com.example.notediary.PinLockActivity.EXTRA_PIN_MODE,
                       com.example.notediary.PinLockActivity.MODE_VERIFY)
        startActivityForResult(intent, REQUEST_PIN_VERIFY)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_PIN_VERIFY) {
            if (resultCode == RESULT_OK) {
                // PIN verified successfully, proceed to MainActivity
                val intent = Intent(this, MainActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                // PIN verification failed or cancelled, close app
                finishAffinity()
            }
        }
    }

    private fun loadAppOpenAd() {
        adManager.loadAndShowAppOpenAd(
            activity = this,
            onAdShown = {
                // Cancel timeout when ad is shown
                timeoutRunnable?.let { handler.removeCallbacks(it) }
            },
            onAdDismissed = {
                proceedAfterSplash()
            },
            onAdFailedToLoad = {
                // Fail fast: don't wait full timeout if load fails
                proceedAfterSplash()
            },
            onAdFailedToShow = {
                proceedAfterSplash()
            }
        )
    }
}
