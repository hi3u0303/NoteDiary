package com.example.notediary.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.Tag

class TagSelectionAdapter(
    private var tags: List<Tag>,
    private var selectedTagIds: MutableSet<Long>,
    private val onTagSelectionChanged: (Tag, Boolean) -> Unit
) : RecyclerView.Adapter<TagSelectionAdapter.TagViewHolder>() {

    class TagViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val checkBox: CheckBox = itemView.findViewById(R.id.cb_tag)
        val tagName: TextView = itemView.findViewById(R.id.tv_tag_name)
        val tagContainer: View = itemView.findViewById(R.id.tag_container)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TagViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tag_selection, parent, false)
        return TagViewHolder(view)
    }

    override fun onBindViewHolder(holder: TagViewHolder, position: Int) {
        val tag = tags[position]
        
        holder.tagName.text = tag.name
        holder.checkBox.isChecked = selectedTagIds.contains(tag.id)
        
        // Set tag color
        try {
            val color = Color.parseColor(tag.color)
            holder.tagContainer.setBackgroundColor(color)
        } catch (e: IllegalArgumentException) {
            // Fallback to default color if parsing fails
            holder.tagContainer.setBackgroundColor(Color.parseColor("#2196F3"))
        }
        
        holder.itemView.setOnClickListener {
            val isSelected = !holder.checkBox.isChecked
            holder.checkBox.isChecked = isSelected
            
            if (isSelected) {
                selectedTagIds.add(tag.id)
            } else {
                selectedTagIds.remove(tag.id)
            }
            
            onTagSelectionChanged(tag, isSelected)
        }
        
        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                selectedTagIds.add(tag.id)
            } else {
                selectedTagIds.remove(tag.id)
            }
            onTagSelectionChanged(tag, isChecked)
        }
    }

    override fun getItemCount(): Int = tags.size

    fun updateTags(newTags: List<Tag>) {
        tags = newTags
        notifyDataSetChanged()
    }

    fun updateSelectedTags(newSelectedTagIds: Set<Long>) {
        selectedTagIds.clear()
        selectedTagIds.addAll(newSelectedTagIds)
        notifyDataSetChanged()
    }
}
