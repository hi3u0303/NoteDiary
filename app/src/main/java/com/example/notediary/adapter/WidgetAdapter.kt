package com.example.notediary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.WidgetInfo
import com.example.notediary.data.ThemeManager

class WidgetAdapter(
    private val widgets: List<WidgetInfo>,
    private val onWidgetClick: (WidgetInfo) -> Unit,
    private val onAddToHomeScreen: (WidgetInfo) -> Unit,
    private var currentThemeId: Int = 0
) : RecyclerView.Adapter<WidgetAdapter.WidgetViewHolder>() {

    class WidgetViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivIcon: ImageView = itemView.findViewById(R.id.iv_widget_icon)
        val tvName: TextView = itemView.findViewById(R.id.tv_widget_name)
        val tvDescription: TextView = itemView.findViewById(R.id.tv_widget_description)
        val btnAdd: Button = itemView.findViewById(R.id.btn_add_widget)
        val tvStatus: TextView = itemView.findViewById(R.id.tv_widget_status)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WidgetViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_widget, parent, false)
        return WidgetViewHolder(view)
    }

    override fun onBindViewHolder(holder: WidgetViewHolder, position: Int) {
        val widget = widgets[position]

        holder.ivIcon.setImageResource(widget.iconRes)
        holder.tvName.text = widget.name
        holder.tvDescription.text = widget.description

        // Apply theme background to widget item
        applyThemeBackground(holder.itemView)

        if (widget.isAdded) {
            holder.btnAdd.text = "Added"
            holder.btnAdd.isEnabled = false
            holder.btnAdd.alpha = 0.6f
            holder.tvStatus.text = "Added to home screen"
            holder.tvStatus.visibility = View.VISIBLE
        } else {
            holder.btnAdd.text = "Add to Home"
            holder.btnAdd.isEnabled = true
            holder.btnAdd.alpha = 1.0f
            holder.tvStatus.visibility = View.GONE
        }

        holder.itemView.setOnClickListener {
            onWidgetClick(widget)
        }

        holder.btnAdd.setOnClickListener {
            if (!widget.isAdded) {
                onAddToHomeScreen(widget)
            }
        }
    }

    override fun getItemCount(): Int = widgets.size

    /**
     * Update the theme for all widget items
     */
    fun updateTheme(themeId: Int) {
        currentThemeId = themeId
        notifyDataSetChanged()
    }

    /**
     * Apply theme background to widget item
     */
    private fun applyThemeBackground(itemView: View) {
        // Find the content layout inside the CardView
        val contentLayout = itemView.findViewById<View>(R.id.widget_content_layout)

        if (currentThemeId == 0) {
            // Default theme - white background
            contentLayout?.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.white))
        } else {
            // Apply theme background - use card background for widget items
            val backgroundRes = ThemeManager.getCardBackgroundResource(currentThemeId)

            try {
                contentLayout?.setBackgroundResource(backgroundRes)
            } catch (e: Exception) {
                // Fallback to white background if theme resource not found
                contentLayout?.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.white))
            }
        }
    }
}
