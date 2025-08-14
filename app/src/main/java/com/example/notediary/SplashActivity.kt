package com.example.notediary

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper

import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError

class SplashActivity : AppCompatActivity() {

    private lateinit var sharedPreferences: SharedPreferences
    private var hasNavigated = false
    private val handler = Handler(Looper.getMainLooper())
    private var timeoutRunnable: Runnable? = null
    private var appOpenAd: AppOpenAd? = null
    private var isAppOpenShowing = false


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

        // Initialize AdMob SDK only if Google Play services is available
        if (isGooglePlayServicesAvailable()) {
            try {
                MobileAds.initialize(this)
            } catch (e: Exception) {
                // Ignore MobileAds init errors (e.g., measurement service not available)
            }
        }

        // Preload App Open ad now
        preloadAppOpenAd()
        // After 10 seconds, if no ad has been shown yet, proceed
        timeoutRunnable = Runnable {
            if (!isAppOpenShowing) {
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
        } else {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }
        finish()
    }

    private fun isGooglePlayServicesAvailable(): Boolean {
        val availability = GoogleApiAvailability.getInstance()
        val result = availability.isGooglePlayServicesAvailable(this)
        return result == ConnectionResult.SUCCESS
    }

    private fun preloadAppOpenAd() {
        val request = AdRequest.Builder().build()
        AppOpenAd.load(
            this,
            "ca-app-pub-3940256099942544/9257395921", // Test App Open unit
            request,
            AppOpenAd.APP_OPEN_AD_ORIENTATION_PORTRAIT,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    if (hasNavigated) return
                    appOpenAd = ad
                    // Cancel timeout and show ad; wait for user to dismiss
                    timeoutRunnable?.let { handler.removeCallbacks(it) }
                    isAppOpenShowing = true
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            isAppOpenShowing = false
                            proceedAfterSplash()
                        }
                        override fun onAdFailedToShowFullScreenContent(adError: com.google.android.gms.ads.AdError) {
                            isAppOpenShowing = false
                            proceedAfterSplash()
                        }
                    }
                    ad.show(this@SplashActivity)
                }
                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    // Fail fast: don't wait full timeout if load fails
                    proceedAfterSplash()
                }
            }
        )
    }

    private fun showAppOpenOrProceed() {
        // If an ad is loaded, we already show it in onAdLoaded. If not shown yet by 10s, proceed.
        proceedAfterSplash()
    }
}
