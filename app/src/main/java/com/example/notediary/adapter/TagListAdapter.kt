package com.example.notediary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.Tag

class TagListAdapter(
    private val onTagClick: (Tag) -> Unit,
    private val onTagLongClick: (Tag) -> Unit = {},
    private val onSelectionChanged: (Set<Tag>) -> Unit = {}
) : RecyclerView.Adapter<TagListAdapter.TagViewHolder>() {

    private val tags = mutableListOf<Tag>()
    private val tagNoteCounts = mutableMapOf<Long, Int>()
    private var isSelectionMode = false
    private val selectedTags = mutableSetOf<Tag>()

    class TagViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tagName: TextView = itemView.findViewById(R.id.tv_tag_name)
        val noteCount: TextView = itemView.findViewById(R.id.tv_note_count)
        val selectionCheckBox: CheckBox = itemView.findViewById(R.id.cb_tag_selection)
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

        // Handle selection mode
        if (isSelectionMode) {
            holder.selectionCheckBox.visibility = View.VISIBLE
            holder.selectionCheckBox.isChecked = selectedTags.contains(tag)

            // Set click listeners for selection mode
            holder.itemView.setOnClickListener {
                toggleSelection(tag)
                notifyItemChanged(position)
            }

            holder.selectionCheckBox.setOnClickListener {
                toggleSelection(tag)
                notifyItemChanged(position)
            }
        } else {
            holder.selectionCheckBox.visibility = View.GONE
            holder.selectionCheckBox.setOnClickListener(null)

            // Set normal click listeners
            holder.itemView.setOnClickListener {
                onTagClick(tag)
            }
        }

        // Set long click listener to enter selection mode
        holder.itemView.setOnLongClickListener {
            if (!isSelectionMode) {
                onTagLongClick(tag)
            }
            true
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

    // Selection mode methods
    fun setSelectionMode(enabled: Boolean) {
        if (isSelectionMode != enabled) {
            isSelectionMode = enabled
            if (!enabled) {
                selectedTags.clear()
            }
            notifyDataSetChanged()
            onSelectionChanged(selectedTags.toSet())
        }
    }

    fun isInSelectionMode(): Boolean = isSelectionMode

    private fun toggleSelection(tag: Tag) {
        if (selectedTags.contains(tag)) {
            selectedTags.remove(tag)
        } else {
            selectedTags.add(tag)
        }
        onSelectionChanged(selectedTags.toSet())
    }

    fun getSelectedTags(): Set<Tag> = selectedTags.toSet()

    fun clearSelection() {
        selectedTags.clear()
        notifyDataSetChanged()
        onSelectionChanged(selectedTags.toSet())
    }

}
