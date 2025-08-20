package com.example.notediary

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.example.notediary.ads.AdManager
import com.example.notediary.utils.LanguageManager

class NoteDiaryApp : Application(), Application.ActivityLifecycleCallbacks {

    lateinit var adManager: AdManager

    private var currentActivity: Activity? = null
    // Becomes true after App Open ad flow completes in Splash
    var appOpenCompleted: Boolean = false

    override fun onCreate() {
        super.onCreate()

        // Initialize LanguageManager
        LanguageManager.getInstance().initialize(this)

        // Initialize Firebase Analytics
        com.example.notediary.utils.AnalyticsUtil.initialize(this)

        // Initialize AdManager (it handles AdMob initialization internally)
        adManager = AdManager.getInstance(this)

        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {
        currentActivity = activity
        // Don't count SplashActivity starts
        if (activity !is SplashActivity) {
            adManager.onActivityStarted(activity, appOpenCompleted)
        }
    }
    override fun onActivityResumed(activity: Activity) { currentActivity = activity }
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) {}

}

