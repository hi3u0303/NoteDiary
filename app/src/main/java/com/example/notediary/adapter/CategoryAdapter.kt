package com.example.notediary.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.Category

class CategoryAdapter(
    private val onCategoryClick: (Category) -> Unit,
    private val onCategoryMenuClick: (Category, View) -> Unit,
    private val noteViewModel: com.example.notediary.viewmodel.NoteViewModel
) : ListAdapter<Category, CategoryAdapter.CategoryViewHolder>(CategoryDiffCallback()) {

    class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val categoryIcon: ImageView = itemView.findViewById(R.id.iv_category_icon)
        val categoryName: TextView = itemView.findViewById(R.id.tv_category_name)
        val noteCount: TextView = itemView.findViewById(R.id.tv_note_count)
        val menuButton: ImageButton = itemView.findViewById(R.id.btn_category_menu)
        val lockIcon: ImageView = itemView.findViewById(R.id.iv_lock_icon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_category, parent, false)
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val category = getItem(position)
        
        // Set category name
        holder.categoryName.text = category.name
        
        // Set note count - use database value for now, will be updated by activity
        val countText = when (category.noteCount) {
            0 -> "No notes"
            1 -> "1 note"
            else -> "${category.noteCount} notes"
        }
        holder.noteCount.text = countText
        
        // Set uniform color for all category icons
        val uniformColor = ContextCompat.getColor(holder.itemView.context, R.color.primary_blue)
        holder.categoryIcon.setColorFilter(uniformColor)

        // Set uniform background for all category icons
        val background = ContextCompat.getDrawable(holder.itemView.context, R.drawable.category_icon_background)
        if (background is GradientDrawable) {
            // Use light blue background for all categories
            val lightBlue = Color.parseColor("#E3F2FD") // Light blue color
            background.setColor(lightBlue)
        }
        holder.categoryIcon.background = background
        
        // Show/hide lock icon for default categories
        holder.lockIcon.visibility = if (category.isDefault) View.VISIBLE else View.GONE
        
        // Set click listeners
        holder.itemView.setOnClickListener {
            onCategoryClick(category)
        }
        
        holder.menuButton.setOnClickListener {
            onCategoryMenuClick(category, it)
        }
    }

    class CategoryDiffCallback : DiffUtil.ItemCallback<Category>() {
        override fun areItemsTheSame(oldItem: Category, newItem: Category): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Category, newItem: Category): Boolean {
            return oldItem == newItem
        }
    }
}
