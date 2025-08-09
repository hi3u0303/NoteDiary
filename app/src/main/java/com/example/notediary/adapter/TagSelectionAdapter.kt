package com.example.notediary.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.Tag

class TagSelectionAdapter(
    private var tags: List<Tag>,
    private var selectedTagIds: MutableSet<Long>,
    private val onTagSelectionChanged: (Tag, Boolean) -> Unit,
    private val canSelectMoreTags: () -> Boolean = { true },
    private val onMaxLimitReached: (() -> Unit)? = null
) : RecyclerView.Adapter<TagSelectionAdapter.TagViewHolder>() {

    class TagViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val checkBox: CheckBox = itemView.findViewById(R.id.cb_tag)
        val tagName: TextView = itemView.findViewById(R.id.tv_tag_name)
        val tagPreview: TextView = itemView.findViewById(R.id.tv_tag_preview)
        val tagContainer: View = itemView.findViewById(R.id.tag_container)
        val tagPreviewContainer: LinearLayout? = try {
            itemView.findViewById<LinearLayout>(R.id.tag_container)?.getChildAt(1) as? LinearLayout
        } catch (e: Exception) {
            null
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TagViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tag_selection, parent, false)
        return TagViewHolder(view)
    }

    override fun onBindViewHolder(holder: TagViewHolder, position: Int) {
        val tag = tags[position]

        holder.tagName.text = tag.name
        // Add # prefix to tag preview for hashtag style
        holder.tagPreview.text = "#${tag.name}"
        val isTagSelected = selectedTagIds.contains(tag.id)
        holder.checkBox.isChecked = isTagSelected

        // Use simple hashtag background (already set in layout file)
        // No need for complex background logic

        // Enable/disable checkbox based on selection limit
        val canSelectMore = canSelectMoreTags()
        val isCheckboxEnabled = isTagSelected || canSelectMore

        holder.checkBox.isEnabled = isCheckboxEnabled
        holder.itemView.isEnabled = isCheckboxEnabled
        holder.itemView.isClickable = isCheckboxEnabled

        // Update visual appearance based on enabled state
        holder.checkBox.alpha = if (isCheckboxEnabled) 1.0f else 0.5f
        holder.tagName.alpha = if (isCheckboxEnabled) 1.0f else 0.5f
        holder.tagPreview.alpha = if (isCheckboxEnabled) 1.0f else 0.5f

        // Set up click listener for the entire item
        holder.itemView.setOnClickListener {
            // Double check if the item is enabled
            if (!isCheckboxEnabled) {
                onMaxLimitReached?.invoke()
                return@setOnClickListener
            }

            val isSelected = !holder.checkBox.isChecked

            // Check if we can select more tags when trying to select
            if (isSelected && !canSelectMoreTags()) {
                onMaxLimitReached?.invoke()
                return@setOnClickListener
            }

            holder.checkBox.isChecked = isSelected

            // Update selectedTagIds and call callback
            if (isSelected) {
                selectedTagIds.add(tag.id)
            } else {
                selectedTagIds.remove(tag.id)
            }

            onTagSelectionChanged(tag, isSelected)
        }

        // Disable checkbox click to prevent double triggering
        // Only allow clicking on the entire item view
        holder.checkBox.setOnCheckedChangeListener(null)
        holder.checkBox.isClickable = false
        holder.checkBox.isFocusable = false
    }

    override fun getItemCount(): Int = tags.size

    fun updateTags(newTags: List<Tag>) {
        tags = newTags
        notifyDataSetChanged()
    }

    fun updateSelectedTags(newSelectedTagIds: Set<Long>) {
        selectedTagIds.clear()
        selectedTagIds.addAll(newSelectedTagIds)
        notifyDataSetChanged() // This will refresh all items and update their enabled/disabled state
    }


}
