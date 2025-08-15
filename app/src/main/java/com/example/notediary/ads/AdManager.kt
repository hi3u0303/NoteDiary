package com.example.notediary.ads

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.ads.*
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.example.notediary.utils.LoadingDialog

/**
 * Centralized advertising manager that handles all ad types:
 * - Banner ads
 * - Interstitial ads  
 * - App Open ads
 * - Ad utilities and Google Play Services checks
 */
class AdManager private constructor(private val application: Application) {
    
    companion object {
        @Volatile
        private var INSTANCE: AdManager? = null
        
        fun getInstance(application: Application): AdManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AdManager(application).also { INSTANCE = it }
            }
        }
        
        // Ad Unit IDs (Test IDs)
        private const val APP_OPEN_AD_UNIT_ID = "ca-app-pub-3940256099942544/9257395921"
        private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
        private const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
        
        // Interstitial ad configuration
        private const val INTERSTITIAL_THRESHOLD = 5
        private const val AD_PREFS_NAME = "ad_prefs"
    }
    
    // Interstitial Ad Management
    private var interstitialAd: InterstitialAd? = null
    private var isInterstitialLoading = false
    private var isInterstitialShowing = false
    private var suppressNextStartIncrement = false
    private var navCount = 0 // In-memory counter that resets when app is closed
    
    // App Open Ad Management
    private var appOpenAd: AppOpenAd? = null
    private var isAppOpenShowing = false
    
    // Shared Preferences for ad counting
    private val adPrefs: SharedPreferences = application.getSharedPreferences(AD_PREFS_NAME, Context.MODE_PRIVATE)
    
    init {
        // Initialize AdMob SDK if Google Play Services are available
        if (isGooglePlayServicesAvailable(application)) {
            try {
                MobileAds.initialize(application)
            } catch (e: Exception) {
                // Ignore initialization errors
            }
        }
    }
    
    // ========== UTILITY METHODS ==========
    
    /**
     * Check if Google Play Services are available
     */
    fun isGooglePlayServicesAvailable(context: Context): Boolean {
        val availability = GoogleApiAvailability.getInstance()
        val result = availability.isGooglePlayServicesAvailable(context)
        return result == ConnectionResult.SUCCESS
    }
    
    // ========== BANNER AD METHODS ==========
    
    /**
     * Setup and load banner ad for the given AdView
     */
    fun setupBannerAd(
        activity: Activity,
        adView: AdView?,
        fab: FloatingActionButton? = null,
        onAdLoaded: (() -> Unit)? = null,
        onAdFailedToLoad: (() -> Unit)? = null
    ) {
        if (!isGooglePlayServicesAvailable(activity)) {
            onAdFailedToLoad?.invoke()
            return
        }
        
        adView?.let { banner ->
            // Set up ad listener
            banner.adListener = object : AdListener() {
                override fun onAdLoaded() {
                    fab?.let { adjustFabForAd(it, banner) }
                    onAdLoaded?.invoke()
                }
                
                override fun onAdFailedToLoad(error: LoadAdError) {
                    fab?.let { resetFabMargin(it) }
                    onAdFailedToLoad?.invoke()
                }
            }
            
            // Set up layout change listener for FAB adjustment
            fab?.let { floatingActionButton ->
                banner.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                    adjustFabForAd(floatingActionButton, banner)
                }
            }
            
            // Load the ad
            try {
                banner.loadAd(AdRequest.Builder().build())
            } catch (e: Exception) {
                fab?.let { resetFabMargin(it) }
                onAdFailedToLoad?.invoke()
            }
        }
    }
    
    /**
     * Adjust FAB position based on banner ad height
     */
    private fun adjustFabForAd(fab: FloatingActionButton, adView: AdView) {
        val params = fab.layoutParams as? CoordinatorLayout.LayoutParams ?: return
        val density = fab.resources.displayMetrics.density
        val adHeightPx = if (adView.height > 0) adView.height else (50 * density).toInt()
        val adLp = adView.layoutParams as? android.view.ViewGroup.MarginLayoutParams
        val adBottomMargin = adLp?.bottomMargin ?: 0
        val spacingPx = (16 * density).toInt()
        
        // Include navigation bar inset if available
        val navBottom = ViewCompat.getRootWindowInsets(fab)
            ?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
        
        params.bottomMargin = adHeightPx + adBottomMargin + spacingPx + navBottom
        fab.layoutParams = params
    }
    
    /**
     * Reset FAB margin to default
     */
    private fun resetFabMargin(fab: FloatingActionButton) {
        val params = fab.layoutParams as? CoordinatorLayout.LayoutParams ?: return
        val density = fab.resources.displayMetrics.density
        params.bottomMargin = (16 * density).toInt()
        fab.layoutParams = params
    }
    
    /**
     * Setup banner ad with navigation bar insets
     */
    fun setupBannerAdWithInsets(adView: AdView?) {
        adView?.let { banner ->
            val baseBottomMargin = (banner.layoutParams as? android.view.ViewGroup.MarginLayoutParams)?.bottomMargin ?: 0
            ViewCompat.setOnApplyWindowInsetsListener(banner) { v, insets ->
                val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                val lp = v.layoutParams as? android.view.ViewGroup.MarginLayoutParams
                if (lp != null) {
                    val newMargin = baseBottomMargin + navBottom
                    if (lp.bottomMargin != newMargin) {
                        lp.bottomMargin = newMargin
                        v.layoutParams = lp
                    }
                }
                insets
            }
            ViewCompat.requestApplyInsets(banner)
        }
    }
    
    /**
     * Destroy banner ad to prevent memory leaks
     */
    fun destroyBannerAd(adView: AdView?) {
        adView?.destroy()
    }
    
    /**
     * Resume banner ad
     */
    fun resumeBannerAd(adView: AdView?) {
        adView?.resume()
    }
    
    // ========== APP OPEN AD METHODS ==========
    
    /**
     * Load and show app open ad
     */
    fun loadAndShowAppOpenAd(
        activity: Activity,
        onAdShown: (() -> Unit)? = null,
        onAdDismissed: (() -> Unit)? = null,
        onAdFailedToLoad: (() -> Unit)? = null,
        onAdFailedToShow: (() -> Unit)? = null
    ) {
        if (!isGooglePlayServicesAvailable(activity)) {
            onAdFailedToLoad?.invoke()
            return
        }
        
        val request = AdRequest.Builder().build()
        AppOpenAd.load(
            activity,
            APP_OPEN_AD_UNIT_ID,
            request,
            AppOpenAd.APP_OPEN_AD_ORIENTATION_PORTRAIT,
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    isAppOpenShowing = true
                    onAdShown?.invoke()
                    
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() {
                            isAppOpenShowing = false
                            appOpenAd = null
                            onAdDismissed?.invoke()
                        }
                        
                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            isAppOpenShowing = false
                            appOpenAd = null
                            onAdFailedToShow?.invoke()
                        }
                    }
                    
                    try {
                        ad.show(activity)
                    } catch (e: Exception) {
                        isAppOpenShowing = false
                        appOpenAd = null
                        onAdFailedToShow?.invoke()
                    }
                }
                
                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    appOpenAd = null
                    onAdFailedToLoad?.invoke()
                }
            }
        )
    }
    
    /**
     * Check if app open ad is currently showing
     */
    fun isAppOpenAdShowing(): Boolean = isAppOpenShowing

    // ========== INTERSTITIAL AD METHODS ==========

    /**
     * Handle activity start for interstitial ad counting
     */
    fun onActivityStarted(activity: Activity, appOpenCompleted: Boolean) {
        // Don't count starts until App Open ad has finished
        if (!appOpenCompleted) return
        if (isInterstitialShowing) {
            suppressNextStartIncrement = true
            return
        }
        if (suppressNextStartIncrement) {
            suppressNextStartIncrement = false
            return
        }

        navCount++

        if (navCount >= INTERSTITIAL_THRESHOLD) {
            maybeShowInterstitial(activity)
        }
    }

    /**
     * Try to show interstitial ad
     */
    private fun maybeShowInterstitial(activity: Activity) {
        if (isInterstitialShowing) return

        // Guard: only attempt to load if Google Play services are available
        if (!isGooglePlayServicesAvailable(activity)) {
            interstitialAd = null
            isInterstitialLoading = false
            resetInterstitialCount()
            return
        }

        if (interstitialAd != null) {
            // Show loading dialog then show ad
            LoadingDialog.show(activity, durationMs = 1000L) { showInterstitial(activity) }
            return
        }

        if (isInterstitialLoading) return
        loadInterstitialAd(activity)
    }

    /**
     * Load interstitial ad
     */
    private fun loadInterstitialAd(activity: Activity) {
        isInterstitialLoading = true
        try {
            InterstitialAd.load(
                activity,
                INTERSTITIAL_AD_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isInterstitialLoading = false
                        LoadingDialog.show(activity, durationMs = 1000L) { showInterstitial(activity) }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        interstitialAd = null
                        isInterstitialLoading = false
                        resetInterstitialCount()
                    }
                }
            )
        } catch (e: Exception) {
            interstitialAd = null
            isInterstitialLoading = false
            resetInterstitialCount()
        }
    }

    /**
     * Show interstitial ad
     */
    private fun showInterstitial(activity: Activity) {
        val ad = interstitialAd ?: return

        // Guard: only show if Google Play services are available
        if (!isGooglePlayServicesAvailable(activity)) {
            interstitialAd = null
            isInterstitialShowing = false
            resetInterstitialCount()
            return
        }

        isInterstitialShowing = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                isInterstitialShowing = false
                resetInterstitialCount()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                interstitialAd = null
                isInterstitialShowing = false
                resetInterstitialCount()
            }
        }

        try {
            ad.show(activity)
        } catch (e: Exception) {
            interstitialAd = null
            isInterstitialShowing = false
            resetInterstitialCount()
        }
    }

    /**
     * Reset interstitial ad count
     */
    private fun resetInterstitialCount() {
        navCount = 0
    }

    /**
     * Check if interstitial ad is currently showing
     */
    fun isInterstitialAdShowing(): Boolean = isInterstitialShowing
}
