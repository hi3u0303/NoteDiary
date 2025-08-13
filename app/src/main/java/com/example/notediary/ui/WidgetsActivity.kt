package com.example.notediary.ui

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.adapter.WidgetAdapter
import com.example.notediary.data.WidgetInfo

class WidgetsActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var btnAddWidget: Button
    private lateinit var rvWidgets: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var widgetAdapter: WidgetAdapter

    private val widgetList = mutableListOf<WidgetInfo>()

    private val widgetPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, "Widget added successfully", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Widget addition cancelled", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widgets)

        initViews()
        setupRecyclerView()
        setupClickListeners()
        loadAvailableWidgets()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btn_back)
        btnAddWidget = findViewById(R.id.btn_add_widget)
        rvWidgets = findViewById(R.id.rv_widgets)
        emptyStateLayout = findViewById(R.id.empty_state_layout)
    }

    private fun setupRecyclerView() {
        widgetAdapter = WidgetAdapter(
            widgets = widgetList,
            onWidgetClick = { widget -> onWidgetClick(widget) },
            onAddToHomeScreen = { widget -> addWidgetToHomeScreen(widget) }
        )
        
        rvWidgets.apply {
            adapter = widgetAdapter
            layoutManager = LinearLayoutManager(this@WidgetsActivity)
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnAddWidget.setOnClickListener {
            showAddWidgetDialog()
        }
    }

    private fun loadAvailableWidgets() {
        // Add available widget types
        widgetList.clear()
        widgetList.addAll(listOf(
            WidgetInfo(
                id = 1,
                name = "Quick Note Widget",
                description = "Add notes quickly from home screen",
                iconRes = R.drawable.ic_note,
                isAdded = false
            ),
            WidgetInfo(
                id = 2,
                name = "Recent Notes Widget",
                description = "View your recent notes on home screen",
                iconRes = R.drawable.ic_recent,
                isAdded = false
            ),
            WidgetInfo(
                id = 3,
                name = "Favorite Notes Widget",
                description = "Quick access to your favorite notes",
                iconRes = R.drawable.ic_favorite,
                isAdded = false
            ),
            WidgetInfo(
                id = 4,
                name = "Daily Reminder Widget",
                description = "Show today's reminders and tasks",
                iconRes = R.drawable.ic_reminder,
                isAdded = false
            )
        ))
        
        widgetAdapter.notifyDataSetChanged()
        updateEmptyState()
    }

    private fun onWidgetClick(widget: WidgetInfo) {
        // Show widget details or configuration
        Toast.makeText(this, "Configure ${widget.name}", Toast.LENGTH_SHORT).show()
    }

    private fun addWidgetToHomeScreen(widget: WidgetInfo) {
        try {
            when (widget.id) {
                1 -> {
                    // Quick Note Widget - Request to pin widget
                    requestPinWidget("com.example.notediary.widget.QuickNoteWidget", widget)
                }
                2 -> {
                    // Recent Notes Widget
                    requestPinWidget("com.example.notediary.widget.RecentNotesWidget", widget)
                }
                3 -> {
                    // Favorite Notes Widget
                    Toast.makeText(this, "Favorite Notes Widget functionality coming soon", Toast.LENGTH_SHORT).show()
                }
                4 -> {
                    // Daily Reminder Widget
                    Toast.makeText(this, "Daily Reminder Widget functionality coming soon", Toast.LENGTH_SHORT).show()
                }
            }

        } catch (e: Exception) {
            Toast.makeText(this, "Error adding widget: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestPinWidget(widgetClassName: String, widget: WidgetInfo) {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val componentName = ComponentName(this, widgetClassName)

        // Check if the launcher supports pinning widgets
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            // Create the PendingIntent object only if your app needs to be notified
            // that the user allowed the widget to be pinned. Note that, if the pinning
            // operation fails, your app isn't notified.
            val successCallback = PendingIntent.getBroadcast(
                this,
                0,
                Intent().apply {
                    putExtra("widget_added", true)
                    putExtra("widget_id", widget.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val success = appWidgetManager.requestPinAppWidget(componentName, null, successCallback)
            if (success) {
                Toast.makeText(this, "Widget pinning requested. Please confirm on your home screen.", Toast.LENGTH_LONG).show()
                // Update widget status
                widget.isAdded = true
                widgetAdapter.notifyDataSetChanged()
            } else {
                Toast.makeText(this, "Failed to request widget pinning", Toast.LENGTH_SHORT).show()
            }
        } else {
            // Fallback: Show instructions to manually add widget
            showManualWidgetInstructions()
        }
    }

    private fun showManualWidgetInstructions() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Add Widget Manually")
            .setMessage("Your launcher doesn't support automatic widget pinning. Please:\n\n1. Long press on your home screen\n2. Select 'Widgets'\n3. Find 'NoteDiary' widgets\n4. Drag the widget to your home screen")
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showAddWidgetDialog() {
        // Show instructions for adding widgets
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Add NoteDiary Widgets")
            .setMessage("Choose a widget from the list below to add to your home screen. You can also add widgets manually by:\n\n1. Long press on your home screen\n2. Select 'Widgets'\n3. Find 'NoteDiary' widgets\n4. Drag to your home screen")
            .setPositiveButton("Got it", null)
            .show()
    }

    private fun updateEmptyState() {
        if (widgetList.isEmpty()) {
            rvWidgets.visibility = android.view.View.GONE
            emptyStateLayout.visibility = android.view.View.VISIBLE
        } else {
            rvWidgets.visibility = android.view.View.VISIBLE
            emptyStateLayout.visibility = android.view.View.GONE
        }
    }

    companion object {
        private const val REQUEST_PICK_APPWIDGET = 1001
    }
}
