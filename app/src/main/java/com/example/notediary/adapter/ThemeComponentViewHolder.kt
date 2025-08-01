package com.example.notediary.adapter

import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.NoteComponent
import com.example.notediary.data.NoteTheme
import com.example.notediary.data.ThemeManager

class ThemeComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    
    private val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    private val tvCurrentTheme: TextView = itemView.findViewById(R.id.tv_current_theme)
    private val ivCurrentPreview: ImageView = itemView.findViewById(R.id.iv_current_preview)
    private val rvThemes: RecyclerView = itemView.findViewById(R.id.rv_themes)
    private val btnApplyTheme: Button = itemView.findViewById(R.id.btn_apply_theme)
    
    private var themeSelectionAdapter: ThemeSelectionAdapter? = null
    private var selectedTheme: NoteTheme? = null
    private var onThemeChangedCallback: ((NoteComponent.ThemeComponent, Int) -> Unit)? = null
    
    fun bind(
        component: NoteComponent.ThemeComponent,
        onComponentDeleted: (NoteComponent) -> Unit,
        onThemeChanged: (NoteComponent.ThemeComponent, Int) -> Unit
    ) {
        // Store callback
        onThemeChangedCallback = onThemeChanged
        // Setup current theme display
        updateCurrentThemeDisplay(component.selectedThemeId)
        
        // Setup theme selection grid
        setupThemeSelection(component)
        
        // Apply theme button - now just shows current selection
        btnApplyTheme.setOnClickListener {
            // Theme is already applied when clicked, this button just shows status
            selectedTheme?.let { theme ->
                updateCurrentThemeDisplay(theme.id)
            }
        }
        
        // Delete button
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }
    }
    
    private fun updateCurrentThemeDisplay(themeId: Int) {
        val theme = ThemeManager.getThemeById(themeId)
        tvCurrentTheme.text = theme.name
        
        if (theme.id == 0) {
            // Default theme
            ivCurrentPreview.setBackgroundColor(
                itemView.context.getColor(R.color.white)
            )
            ivCurrentPreview.setImageDrawable(null)
        } else {
            // Theme with background
            try {
                ivCurrentPreview.setImageResource(theme.cardBackgroundRes)
                ivCurrentPreview.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            } catch (e: Exception) {
                ivCurrentPreview.setBackgroundColor(
                    itemView.context.getColor(R.color.white)
                )
            }
        }
    }
    
    private fun setupThemeSelection(component: NoteComponent.ThemeComponent) {
        // Setup RecyclerView
        rvThemes.layoutManager = GridLayoutManager(itemView.context, 4)
        
        // Setup adapter
        themeSelectionAdapter = ThemeSelectionAdapter(
            themes = ThemeManager.availableThemes,
            selectedThemeId = component.selectedThemeId
        ) { theme ->
            selectedTheme = theme
            // Apply theme immediately when clicked
            component.selectedThemeId = theme.id
            updateCurrentThemeDisplay(theme.id)
            onThemeChangedCallback?.invoke(component, theme.id)
            updateApplyButtonState()
        }
        
        rvThemes.adapter = themeSelectionAdapter
        
        // Initialize selected theme
        selectedTheme = ThemeManager.getThemeById(component.selectedThemeId)
        updateApplyButtonState()
    }
    
    private fun updateApplyButtonState() {
        selectedTheme?.let { theme ->
            btnApplyTheme.text = "Current: ${theme.name}"
            btnApplyTheme.isEnabled = false // Disabled since theme is auto-applied
        } ?: run {
            btnApplyTheme.text = "Select a theme"
            btnApplyTheme.isEnabled = false
        }
    }
}
