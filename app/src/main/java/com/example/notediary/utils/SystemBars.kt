package com.example.notediary.utils

import android.app.Activity
import android.os.Build
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

object SystemBars {
    /**
     * Enable edge-to-edge content while optionally setting light status bar (dark icons/text).
     * Makes status bar completely transparent to show background content.
     *
     * @param lightStatusBar true => dark status bar icons/text (good for light backgrounds)
     */
    fun enableEdgeToEdge(activity: Activity, lightStatusBar: Boolean = true) {
        val window = activity.window

        // Make status bar and navigation bar completely transparent and keep them transparent
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        // Disable status bar scrim to prevent any color overlay
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Enable edge-to-edge for Android 11+
            window.setDecorFitsSystemWindows(false)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
        }

        // Control status bar icon appearance using compat controller
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = lightStatusBar

        // Ensure navigation bar icons are also properly styled
        controller.isAppearanceLightNavigationBars = lightStatusBar
    }

    /**
     * Apply top padding equal to the status bar height to the given view.
     * Useful for scrolling content containers; for toolbars prefer applyStatusBarMargin.
     */
    fun applyStatusBarInsets(targetView: View) {
        ViewCompat.setOnApplyWindowInsetsListener(targetView) { v, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            v.setPadding(v.paddingLeft, top, v.paddingRight, v.paddingBottom)
            insets
        }
        ViewCompat.requestApplyInsets(targetView)
    }

    /**
     * Apply top margin equal to the status bar height to the given view (e.g., Toolbar),
     * so its measured height remains unchanged and content isn't clipped.
     */
    fun applyStatusBarMargin(targetView: View) {
        ViewCompat.setOnApplyWindowInsetsListener(targetView) { v, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            val lp = v.layoutParams
            if (lp is android.view.ViewGroup.MarginLayoutParams) {
                if (lp.topMargin != top) {
                    lp.topMargin = top
                    v.layoutParams = lp
                }
            } else {
                // Fallback to padding if margins not supported
                v.setPadding(v.paddingLeft, top, v.paddingRight, v.paddingBottom)
            }
            insets
        }
        ViewCompat.requestApplyInsets(targetView)
    }
}

