package com.example.notediary

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.app.Dialog
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds

import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.LoadAdError

class NoteDiaryApp : Application(), Application.ActivityLifecycleCallbacks {

    lateinit var interstitialAdManager: InterstitialAdManager

    private var currentActivity: Activity? = null
    // Becomes true after App Open ad flow completes in Splash
    var appOpenCompleted: Boolean = false

    override fun onCreate() {
        super.onCreate()
        try {
            MobileAds.initialize(this)
        } catch (_: Exception) { }
        registerActivityLifecycleCallbacks(this)
        interstitialAdManager = InterstitialAdManager(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {
        currentActivity = activity
        interstitialAdManager.onActivityStarted(activity)
    }
    override fun onActivityResumed(activity: Activity) { currentActivity = activity }
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}



    class InterstitialAdManager(private val app: NoteDiaryApp) {
        private var interstitialAd: InterstitialAd? = null
        private var isLoading = false
        private var isShowing = false
        private var suppressNextStartIncrement = false

        private val prefs: SharedPreferences = app.getSharedPreferences("ad_prefs", Context.MODE_PRIVATE)
        private val KEY_COUNT = "nav_count"
        private val THRESHOLD = 5
        // Test interstitial ad unit ID
        private val AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"

        fun onActivityStarted(activity: Activity) {
            // Don't count SplashActivity starts
            if (activity is SplashActivity) return
            // Don't start counting until App Open ad has finished
            if (!app.appOpenCompleted) return
            if (isShowing) { suppressNextStartIncrement = true; return }
            if (suppressNextStartIncrement) { suppressNextStartIncrement = false; return }

            val newCount = prefs.getInt(KEY_COUNT, 0) + 1
            prefs.edit().putInt(KEY_COUNT, newCount).apply()
            if (newCount >= THRESHOLD) {
                maybeShowInterstitial(activity)
            }
        }

        private fun maybeShowInterstitial(activity: Activity) {
            if (isShowing) return
            if (interstitialAd != null) {
                // Show 1s dialog then show it
                com.example.notediary.utils.LoadingDialog.show(activity, durationMs = 1000L) { show(activity) }
                return
            }
            if (isLoading) return
            isLoading = true
            InterstitialAd.load(
                activity,
                AD_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoading = false
                        com.example.notediary.utils.LoadingDialog.show(activity, durationMs = 1000L) { show(activity) }
                    }
                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        interstitialAd = null
                        isLoading = false
                        resetCount()
                    }
                }
            )
        }

        private fun show(activity: Activity) {
            val ad = interstitialAd ?: return
            isShowing = true
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    interstitialAd = null
                    isShowing = false
                    resetCount()

                }
                override fun onAdFailedToShowFullScreenContent(adError: com.google.android.gms.ads.AdError) {
                    interstitialAd = null
                    isShowing = false
                    resetCount()
                }
            }
            ad.show(activity)
        }

        private fun resetCount() {
            prefs.edit().putInt(KEY_COUNT, 0).apply()
        }
    }
}

