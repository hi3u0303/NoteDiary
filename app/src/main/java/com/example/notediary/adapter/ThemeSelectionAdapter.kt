package com.example.notediary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.NoteTheme

class ThemeSelectionAdapter(
    private val themes: List<NoteTheme>,
    private var selectedThemeId: Int = 0,
    private val onThemeSelected: (NoteTheme) -> Unit
) : RecyclerView.Adapter<ThemeSelectionAdapter.ThemeViewHolder>() {

    class ThemeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivThemePreview: ImageView = itemView.findViewById(R.id.iv_theme_preview)
        val tvThemeName: TextView = itemView.findViewById(R.id.tv_theme_name)
        val ivSelectedIndicator: ImageView = itemView.findViewById(R.id.iv_selected_indicator)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ThemeViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_theme_selection, parent, false)
        return ThemeViewHolder(view)
    }

    override fun onBindViewHolder(holder: ThemeViewHolder, position: Int) {
        val theme = themes[position]
        
        // Set theme name
        holder.tvThemeName.text = theme.name
        
        // Set theme preview
        if (theme.id == 0) {
            // Default theme - show white color
            holder.ivThemePreview.setBackgroundColor(
                holder.itemView.context.getColor(R.color.white)
            )
            holder.ivThemePreview.setImageDrawable(null)
        } else {
            // Theme with background image - use card background for preview
            try {
                holder.ivThemePreview.setImageResource(theme.cardBackgroundRes)
                holder.ivThemePreview.scaleType = ImageView.ScaleType.CENTER_CROP
            } catch (e: Exception) {
                // Fallback to white background
                holder.ivThemePreview.setBackgroundColor(
                    holder.itemView.context.getColor(R.color.white)
                )
            }
        }
        
        // Show/hide selection indicator
        holder.ivSelectedIndicator.visibility = 
            if (theme.id == selectedThemeId) View.VISIBLE else View.GONE
        
        // Handle click
        holder.itemView.setOnClickListener {
            val oldSelectedId = selectedThemeId
            selectedThemeId = theme.id
            
            // Update UI
            notifyItemChanged(themes.indexOfFirst { it.id == oldSelectedId })
            notifyItemChanged(position)
            
            // Notify callback
            onThemeSelected(theme)
        }
    }

    override fun getItemCount(): Int = themes.size
    
    fun updateSelectedTheme(themeId: Int) {
        val oldSelectedId = selectedThemeId
        selectedThemeId = themeId
        
        // Update UI
        notifyItemChanged(themes.indexOfFirst { it.id == oldSelectedId })
        notifyItemChanged(themes.indexOfFirst { it.id == themeId })
    }
}
