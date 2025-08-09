package com.example.notediary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.Tag

class SmallTagsAdapter : RecyclerView.Adapter<SmallTagsAdapter.SmallTagViewHolder>() {

    private val tags = mutableListOf<Tag>()

    class SmallTagViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tagName: TextView = itemView.findViewById(R.id.tv_tag_name)
        val tagContainer: LinearLayout = itemView.findViewById(R.id.tag_container)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SmallTagViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tag_small, parent, false)
        return SmallTagViewHolder(view)
    }

    override fun onBindViewHolder(holder: SmallTagViewHolder, position: Int) {
        val tag = tags[position]

        // Add # prefix to tag name
        holder.tagName.text = "#${tag.name}"

        // Use default background (rounded_background.xml already set in layout)
        // No need to change background resource as we want uniform appearance
    }

    override fun getItemCount(): Int = tags.size

    fun updateTags(newTags: List<Tag>) {
        tags.clear()
        tags.addAll(newTags)
        notifyDataSetChanged()
    }


}
