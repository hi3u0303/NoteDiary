package com.example.notediary.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.notediary.MainActivity
import com.example.notediary.R
import com.example.notediary.data.NoteDatabase
import com.example.notediary.repository.NoteRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RecentNotesWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // There may be multiple widgets active, so update all of them
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onEnabled(context: Context) {
        // Enter relevant functionality for when the first widget is created
    }

    override fun onDisabled(context: Context) {
        // Enter relevant functionality for when the last widget is disabled
    }

    companion object {
        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            // Construct the RemoteViews object
            val views = RemoteViews(context.packageName, R.layout.widget_recent_notes)

            // Set up click intent for open app
            val openAppIntent = Intent(context, MainActivity::class.java)
            openAppIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_container, openAppPendingIntent)

            // Load recent notes
            loadRecentNotes(context, views, appWidgetManager, appWidgetId)
        }

        private fun loadRecentNotes(
            context: Context,
            views: RemoteViews,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val database = NoteDatabase.getDatabase(context)
                    val noteRepository = NoteRepository(database.noteDao())
                    val recentNotes = noteRepository.getAllNotesSync().take(3)

                    CoroutineScope(Dispatchers.Main).launch {
                        if (recentNotes.isNotEmpty()) {
                            views.setTextViewText(R.id.tv_note_1, recentNotes.getOrNull(0)?.title ?: "")
                            views.setTextViewText(R.id.tv_note_2, recentNotes.getOrNull(1)?.title ?: "")
                            views.setTextViewText(R.id.tv_note_3, recentNotes.getOrNull(2)?.title ?: "")
                            
                            views.setViewVisibility(R.id.tv_note_1, if (recentNotes.size > 0) android.view.View.VISIBLE else android.view.View.GONE)
                            views.setViewVisibility(R.id.tv_note_2, if (recentNotes.size > 1) android.view.View.VISIBLE else android.view.View.GONE)
                            views.setViewVisibility(R.id.tv_note_3, if (recentNotes.size > 2) android.view.View.VISIBLE else android.view.View.GONE)
                            views.setViewVisibility(R.id.tv_empty_message, android.view.View.GONE)
                        } else {
                            views.setViewVisibility(R.id.tv_note_1, android.view.View.GONE)
                            views.setViewVisibility(R.id.tv_note_2, android.view.View.GONE)
                            views.setViewVisibility(R.id.tv_note_3, android.view.View.GONE)
                            views.setViewVisibility(R.id.tv_empty_message, android.view.View.VISIBLE)
                        }

                        // Update the widget
                        appWidgetManager.updateAppWidget(appWidgetId, views)
                    }
                } catch (e: Exception) {
                    CoroutineScope(Dispatchers.Main).launch {
                        views.setViewVisibility(R.id.tv_note_1, android.view.View.GONE)
                        views.setViewVisibility(R.id.tv_note_2, android.view.View.GONE)
                        views.setViewVisibility(R.id.tv_note_3, android.view.View.GONE)
                        views.setViewVisibility(R.id.tv_empty_message, android.view.View.VISIBLE)
                        views.setTextViewText(R.id.tv_empty_message, "Error loading notes")
                        appWidgetManager.updateAppWidget(appWidgetId, views)
                    }
                }
            }
        }
    }
}
