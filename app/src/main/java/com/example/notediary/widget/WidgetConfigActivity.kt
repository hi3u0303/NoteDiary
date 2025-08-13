package com.example.notediary.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.notediary.R

class WidgetConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var tvWidgetInfo: TextView
    private lateinit var btnConfirm: Button
    private lateinit var btnCancel: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widget_config)

        // Set the result to CANCELED. This will cause the widget host to cancel
        // out of the widget placement if the user presses the back button.
        setResult(RESULT_CANCELED)

        initViews()
        setupClickListeners()

        // Find the widget id from the intent
        val intent = intent
        val extras = intent.extras
        if (extras != null) {
            appWidgetId = extras.getInt(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
        }

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        updateWidgetInfo()
    }

    private fun initViews() {
        tvWidgetInfo = findViewById(R.id.tv_widget_info)
        btnConfirm = findViewById(R.id.btn_confirm)
        btnCancel = findViewById(R.id.btn_cancel)
    }

    private fun setupClickListeners() {
        btnConfirm.setOnClickListener {
            createWidget()
        }

        btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun updateWidgetInfo() {
        tvWidgetInfo.text = "Widget will be added to your home screen.\n\nYou can customize widget settings here in future updates."
    }

    private fun createWidget() {
        val context = this@WidgetConfigActivity

        // When the configuration is complete, get an instance of the AppWidgetManager
        val appWidgetManager = AppWidgetManager.getInstance(context)

        // Update the widget
        QuickNoteWidget.updateAppWidget(context, appWidgetManager, appWidgetId)

        // Make sure we pass back the original appWidgetId
        val resultValue = Intent()
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_OK, resultValue)
        finish()
    }

    companion object {
        fun createConfigIntent(context: Context, appWidgetId: Int): Intent {
            return Intent(context, WidgetConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
        }
    }
}
