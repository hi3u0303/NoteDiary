package com.example.notediary.adapter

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
import com.example.notediary.data.Note
import com.example.notediary.data.Priority
import java.text.SimpleDateFormat
import java.util.Locale

class NoteAdapter(
    private val onNoteClick: (Note) -> Unit,
    private val onFavoriteClick: (Note) -> Unit,
    private val onDeleteClick: (Note) -> Unit
) : ListAdapter<Note, NoteAdapter.NoteViewHolder>(NoteDiffCallback()) {

    companion object {
        const val VIEW_TYPE_LIST = 0
        const val VIEW_TYPE_GRID = 1
    }

    private var viewType = VIEW_TYPE_LIST

    fun setViewType(type: Int) {
        viewType = type
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int {
        return viewType
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val layoutId = when (viewType) {
            VIEW_TYPE_GRID -> R.layout.item_note_grid
            else -> R.layout.item_note_list
        }
        
        val view = LayoutInflater.from(parent.context).inflate(layoutId, parent, false)
        return NoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class NoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.tv_note_title)
        private val contentTextView: TextView = itemView.findViewById(R.id.tv_note_content)
        private val dateTextView: TextView = itemView.findViewById(R.id.tv_note_date)
        private val categoryTextView: TextView = itemView.findViewById(R.id.tv_note_category)
        private val priorityTextView: TextView? = itemView.findViewById(R.id.tv_note_priority)
        private val tagTextView: TextView? = itemView.findViewById(R.id.tv_note_tag)
        private val audioIndicator: ImageView = itemView.findViewById(R.id.iv_audio_indicator)
        private val reminderIndicator: ImageView? = itemView.findViewById(R.id.iv_reminder_indicator)
        private val favoriteButton: ImageButton = itemView.findViewById(R.id.btn_favorite)
        private val deleteButton: ImageButton? = itemView.findViewById(R.id.btn_delete)
        private val noteImageView: ImageView? = itemView.findViewById(R.id.iv_note_image)

        fun bind(note: Note) {
            titleTextView.text = note.title
            contentTextView.text = note.content
            categoryTextView.text = note.category

            val dateFormat = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
            dateTextView.text = dateFormat.format(note.updatedAt)

            // Set priority (only for grid view)
            priorityTextView?.let {
                it.text = note.priority.displayName.uppercase()
                val priorityColor = when (note.priority) {
                    Priority.LOW -> ContextCompat.getColor(itemView.context, android.R.color.holo_green_dark)
                    Priority.MEDIUM -> ContextCompat.getColor(itemView.context, android.R.color.holo_orange_dark)
                    Priority.HIGH -> ContextCompat.getColor(itemView.context, android.R.color.holo_red_dark)
                    Priority.URGENT -> ContextCompat.getColor(itemView.context, android.R.color.holo_red_light)
                }
                it.setBackgroundColor(priorityColor)
            }

            // Set tag (only for list view)
            tagTextView?.text = "#Tag..."

            // Set audio indicator - always visible in list view
            audioIndicator.visibility = View.VISIBLE

            // Set reminder indicator (only for grid view)
            reminderIndicator?.visibility = if (note.reminderDateTime != null) View.VISIBLE else View.GONE

            // Set favorite icon
            favoriteButton.setImageResource(
                if (note.isFavorite) R.drawable.ic_favorite_filled
                else R.drawable.ic_favorite_border
            )

            // Set note image (placeholder for now)
            noteImageView?.setImageResource(R.drawable.ic_image_placeholder)

            // Set click listeners
            itemView.setOnClickListener { onNoteClick(note) }
            favoriteButton.setOnClickListener { onFavoriteClick(note) }
            deleteButton?.setOnClickListener { onDeleteClick(note) }
        }
    }

    class NoteDiffCallback : DiffUtil.ItemCallback<Note>() {
        override fun areItemsTheSame(oldItem: Note, newItem: Note): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Note, newItem: Note): Boolean {
            return oldItem == newItem
        }
    }
}
