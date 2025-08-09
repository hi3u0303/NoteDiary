package com.example.notediary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.Tag

class TagListAdapter(
    private val onTagClick: (Tag) -> Unit,
    private val onTagMenuClick: (Tag, View) -> Unit
) : RecyclerView.Adapter<TagListAdapter.TagViewHolder>() {

    private val tags = mutableListOf<Tag>()
    private val tagNoteCounts = mutableMapOf<Long, Int>()

    class TagViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tagName: TextView = itemView.findViewById(R.id.tv_tag_name)
        val noteCount: TextView = itemView.findViewById(R.id.tv_note_count)
        val menuButton: ImageButton = itemView.findViewById(R.id.btn_tag_menu)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TagViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tag_list, parent, false)
        return TagViewHolder(view)
    }

    override fun onBindViewHolder(holder: TagViewHolder, position: Int) {
        val tag = tags[position]
        val noteCount = tagNoteCounts[tag.id] ?: 0

        // Set tag name with # prefix
        holder.tagName.text = "#${tag.name}"

        // Set note count
        val countText = when (noteCount) {
            0 -> "No notes"
            1 -> "1 note"
            else -> "$noteCount notes"
        }
        holder.noteCount.text = countText

        // Set click listeners
        holder.itemView.setOnClickListener {
            onTagClick(tag)
        }

        holder.menuButton.setOnClickListener {
            onTagMenuClick(tag, it)
        }
    }

    override fun getItemCount(): Int = tags.size

    fun updateTags(newTags: List<Tag>) {
        tags.clear()
        tags.addAll(newTags)
        notifyDataSetChanged()
    }

    fun updateTagNoteCounts(counts: Map<Long, Int>) {
        tagNoteCounts.clear()
        tagNoteCounts.putAll(counts)
        notifyDataSetChanged()
    }

    fun removeTag(tag: Tag) {
        val position = tags.indexOf(tag)
        if (position != -1) {
            tags.removeAt(position)
            tagNoteCounts.remove(tag.id)
            notifyItemRemoved(position)
        }
    }
}
