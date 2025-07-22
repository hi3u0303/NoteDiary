package com.example.notediary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.Note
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
        private val favoriteButton: ImageButton = itemView.findViewById(R.id.btn_favorite)
        private val deleteButton: ImageButton = itemView.findViewById(R.id.btn_delete)

        fun bind(note: Note) {
            titleTextView.text = note.title
            contentTextView.text = note.content
            categoryTextView.text = note.category
            
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            dateTextView.text = dateFormat.format(note.updatedAt)
            
            // Set favorite icon
            favoriteButton.setImageResource(
                if (note.isFavorite) R.drawable.ic_favorite_filled 
                else R.drawable.ic_favorite_border
            )
            
            // Set click listeners
            itemView.setOnClickListener { onNoteClick(note) }
            favoriteButton.setOnClickListener { onFavoriteClick(note) }
            deleteButton.setOnClickListener { onDeleteClick(note) }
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
