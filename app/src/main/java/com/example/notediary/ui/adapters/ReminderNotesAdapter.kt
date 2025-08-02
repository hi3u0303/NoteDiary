package com.example.notediary.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.Note
import java.text.SimpleDateFormat
import java.util.*

class ReminderNotesAdapter(
    private val listener: OnNoteClickListener
) : ListAdapter<Note, ReminderNotesAdapter.ReminderNoteViewHolder>(NoteDiffCallback()) {

    interface OnNoteClickListener {
        fun onNoteClick(note: Note)
        fun onNoteLongClick(note: Note)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReminderNoteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_reminder_note, parent, false)
        return ReminderNoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReminderNoteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ReminderNoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.textViewTitle)
        private val contentTextView: TextView = itemView.findViewById(R.id.textViewContent)
        private val timeTextView: TextView = itemView.findViewById(R.id.textViewTime)
        private val priorityIndicator: View = itemView.findViewById(R.id.priorityIndicator)
        private val favoriteIcon: ImageView = itemView.findViewById(R.id.imageViewFavorite)

        fun bind(note: Note) {
            titleTextView.text = note.title.ifEmpty { "Untitled" }
            contentTextView.text = note.content
            
            // Format reminder time
            note.reminderDateTime?.let { reminderDate ->
                val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                timeTextView.text = timeFormat.format(reminderDate)
                timeTextView.visibility = View.VISIBLE
            } ?: run {
                timeTextView.visibility = View.GONE
            }
            
            // Set priority indicator color
            val priorityColor = when (note.priority) {
                com.example.notediary.data.Priority.LOW -> R.color.priority_low
                com.example.notediary.data.Priority.MEDIUM -> R.color.priority_medium
                com.example.notediary.data.Priority.HIGH -> R.color.priority_high
                com.example.notediary.data.Priority.URGENT -> R.color.priority_urgent
            }
            priorityIndicator.setBackgroundResource(priorityColor)
            
            // Set favorite icon
            favoriteIcon.visibility = if (note.isFavorite) View.VISIBLE else View.GONE
            
            // Set click listeners
            itemView.setOnClickListener {
                listener.onNoteClick(note)
            }
            
            itemView.setOnLongClickListener {
                listener.onNoteLongClick(note)
                true
            }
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
