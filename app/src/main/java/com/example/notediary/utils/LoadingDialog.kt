package com.example.notediary.utils

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

object LoadingDialog {
    /**
     * Show a prettier spinner dialog (rounded card, dimmed background) with [message]
     * for [durationMs], then invoke [afterDelay]. Default duration is 1000 ms.
     */
    fun show(activity: Activity, message: String = "Load Ad", durationMs: Long = 1000L, afterDelay: () -> Unit) {
        val dialog = Dialog(activity, android.R.style.Theme_DeviceDefault_Dialog)
        val density = activity.resources.displayMetrics.density
        val padH = (24 * density).toInt()
        val padV = (20 * density).toInt()
        val spacing = (12 * density).toInt()

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(padH, padV, padH, padV)
            setBackgroundResource(com.example.notediary.R.drawable.bg_loading_dialog)
        }
        val progress = ProgressBar(activity).apply {
            isIndeterminate = true
        }
        val text = TextView(activity).apply {
            this.text = message
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.BLACK)
            setPadding(0, spacing, 0, 0)
        }
        container.addView(progress)
        container.addView(text)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            attributes = attributes.apply { dimAmount = 0.35f }
        }
        dialog.setContentView(container)
        dialog.setCancelable(false)
        dialog.show()

        Handler(Looper.getMainLooper()).postDelayed({
            if (dialog.isShowing) dialog.dismiss()
            afterDelay()
        }, durationMs)
    }
}

