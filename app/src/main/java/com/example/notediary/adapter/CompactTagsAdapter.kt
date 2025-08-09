package com.example.notediary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.Tag

class CompactTagsAdapter(
    private val showRemoveButton: Boolean = false
) : RecyclerView.Adapter<CompactTagsAdapter.TagViewHolder>() {

    private val tags = mutableListOf<Tag>()
    var onTagRemove: ((Tag) -> Unit)? = null

    class TagViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tagName: TextView = itemView.findViewById(R.id.tv_tag_name)
        val removeButton: ImageButton = itemView.findViewById(R.id.btn_remove_tag)
        val tagContainer: LinearLayout = itemView.findViewById(R.id.tag_container)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TagViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tag_compact, parent, false)
        return TagViewHolder(view)
    }

    override fun onBindViewHolder(holder: TagViewHolder, position: Int) {
        val tag = tags[position]

        // Add # prefix to tag name for hashtag style
        holder.tagName.text = "#${tag.name}"

        // Use simple hashtag background (no complex gradients)
        // Background is already set in layout file

        if (showRemoveButton) {
            holder.removeButton.visibility = View.VISIBLE
            holder.removeButton.setOnClickListener {
                onTagRemove?.invoke(tag)
            }
        } else {
            holder.removeButton.visibility = View.GONE
        }

        // Add subtle animation only for new items
        if (holder.itemView.alpha == 0f) {
            holder.itemView.alpha = 0f
            holder.itemView.scaleX = 0.8f
            holder.itemView.scaleY = 0.8f
            holder.itemView.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(150)
                .setInterpolator(android.view.animation.OvershootInterpolator())
                .start()
        } else {
            // Reset to normal state for recycled views
            holder.itemView.alpha = 1f
            holder.itemView.scaleX = 1f
            holder.itemView.scaleY = 1f
        }
    }

    override fun getItemCount(): Int = tags.size

    fun updateTags(newTags: List<Tag>) {
        tags.clear()
        tags.addAll(newTags)
        notifyDataSetChanged()
    }

    fun addTag(tag: Tag) {
        tags.add(tag)
        notifyItemInserted(tags.size - 1)
    }

    fun removeTag(tag: Tag) {
        val index = tags.indexOf(tag)
        if (index != -1) {
            tags.removeAt(index)
            notifyItemRemoved(index)
        }
    }


}
