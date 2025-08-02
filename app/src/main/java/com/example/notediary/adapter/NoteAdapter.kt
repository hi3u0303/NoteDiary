package com.example.notediary.adapter

import android.graphics.BitmapFactory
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
import com.example.notediary.data.ThemeManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

interface OnNoteClickListener {
    fun onNoteClick(note: Note)
    fun onNoteLongClick(note: Note)
}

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

            // Set content based on note type
            val noteType = determineNoteType(note)
            contentTextView.text = when (noteType) {
                "picture" -> "📷 Picture attached"
                "drawing" -> "🎨 Drawing attached"
                "record" -> "🎤 Audio recording"
                "checklist" -> {
                    val lines = note.content.split("\n")
                    val itemCount = lines.size
                    val checkedCount = lines.count { it.startsWith("☑") }
                    "$checkedCount/$itemCount items completed"
                }
                "icon" -> note.content // Show the emoji
                else -> note.content // Regular text
            }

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

            // Set indicators based on note type and content
            setNoteTypeIndicators(note)

            // Set reminder indicator (only for grid view)
            reminderIndicator?.visibility = if (note.reminderDateTime != null) View.VISIBLE else View.GONE

            // Set favorite icon
            favoriteButton.setImageResource(
                if (note.isFavorite) R.drawable.ic_favorite_filled
                else R.drawable.ic_favorite_border
            )

            // Apply theme background
            applyThemeBackground(note)

            // Set note image based on note type
            setNoteImage(note)

            // Set click listeners
            itemView.setOnClickListener { onNoteClick(note) }
            favoriteButton.setOnClickListener { onFavoriteClick(note) }
            deleteButton?.setOnClickListener { onDeleteClick(note) }
        }

        private fun setNoteTypeIndicators(note: Note) {
            // Determine note type based on content and audioPath
            val noteType = determineNoteType(note)

            // Set audio indicator based on note type
            when (noteType) {
                "record" -> {
                    audioIndicator.visibility = View.VISIBLE
                    audioIndicator.setImageResource(R.drawable.ic_mic)
                }
                "drawing" -> {
                    audioIndicator.visibility = View.VISIBLE
                    audioIndicator.setImageResource(R.drawable.ic_draw)
                }
                "picture" -> {
                    audioIndicator.visibility = View.VISIBLE
                    audioIndicator.setImageResource(R.drawable.ic_camera)
                }
                "checklist" -> {
                    audioIndicator.visibility = View.VISIBLE
                    audioIndicator.setImageResource(R.drawable.ic_checklist)
                }
                "icon" -> {
                    audioIndicator.visibility = View.VISIBLE
                    audioIndicator.setImageResource(R.drawable.ic_emoji)
                }
                else -> {
                    audioIndicator.visibility = View.VISIBLE
                    audioIndicator.setImageResource(R.drawable.ic_text)
                }
            }
        }

        private fun setNoteImage(note: Note) {
            noteImageView?.let { imageView ->
                val noteType = determineNoteType(note)

                when (noteType) {
                    "picture" -> {
                        // Load actual image from file path
                        note.audioPath?.let { imagePath ->
                            if (File(imagePath).exists()) {
                                try {
                                    val bitmap = BitmapFactory.decodeFile(imagePath)
                                    imageView.setImageBitmap(bitmap)
                                    imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                                    imageView.visibility = View.VISIBLE
                                } catch (e: Exception) {
                                    imageView.setImageResource(R.drawable.ic_image_placeholder)
                                    imageView.visibility = View.VISIBLE
                                }
                            } else {
                                imageView.setImageResource(R.drawable.ic_image_placeholder)
                                imageView.visibility = View.VISIBLE
                            }
                        } ?: run {
                            imageView.setImageResource(R.drawable.ic_image_placeholder)
                            imageView.visibility = View.VISIBLE
                        }
                    }
                    "drawing" -> {
                        // Load actual drawing from file path
                        note.audioPath?.let { drawingPath ->
                            if (File(drawingPath).exists()) {
                                try {
                                    val bitmap = BitmapFactory.decodeFile(drawingPath)
                                    imageView.setImageBitmap(bitmap)
                                    imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                                    imageView.visibility = View.VISIBLE
                                } catch (e: Exception) {
                                    imageView.setImageResource(R.drawable.ic_draw)
                                    imageView.visibility = View.VISIBLE
                                }
                            } else {
                                imageView.setImageResource(R.drawable.ic_draw)
                                imageView.visibility = View.VISIBLE
                            }
                        } ?: run {
                            imageView.setImageResource(R.drawable.ic_draw)
                            imageView.visibility = View.VISIBLE
                        }
                    }
                    "icon" -> {
                        // Show the emoji icon as image
                        if (note.content.length <= 2) { // Likely an emoji
                            imageView.visibility = View.GONE // Hide image view for emoji notes
                        } else {
                            imageView.setImageResource(R.drawable.ic_emoji)
                            imageView.visibility = View.VISIBLE
                        }
                    }
                    "record" -> {
                        imageView.setImageResource(R.drawable.ic_mic)
                        imageView.visibility = View.VISIBLE
                    }
                    "checklist" -> {
                        imageView.setImageResource(R.drawable.ic_checklist)
                        imageView.visibility = View.VISIBLE
                    }
                    else -> {
                        // Text note - hide image view
                        imageView.visibility = View.GONE
                    }
                }
            }
        }

        private fun determineNoteType(note: Note): String {
            return when {
                note.content == "📷 Picture" -> "picture"
                note.content == "🎨 Drawing" -> "drawing"
                note.content == "🎤 Audio Recording" -> "record"
                note.content.startsWith("☑") || note.content.startsWith("☐") -> "checklist"
                note.content.length <= 2 && note.content.matches(Regex("[\uD83C-\uDBFF\uDC00-\uDFFF]+")) -> "icon"
                else -> "text"
            }
        }

        private fun applyThemeBackground(note: Note) {
            // Find the content layout inside the CardView
            val contentLayout = itemView.findViewById<View>(R.id.note_content_layout)

            if (note.themeId == 0) {
                // Default theme - white background
                contentLayout?.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.white))
            } else {
                // Apply theme background based on view type
                val backgroundRes = if (itemViewType == VIEW_TYPE_GRID) {
                    // Grid view uses card backgrounds
                    ThemeManager.getCardBackgroundResource(note.themeId)
                } else {
                    // List view uses list backgrounds
                    ThemeManager.getListBackgroundResource(note.themeId)
                }

                try {
                    // Create drawable from resource and set as background
                    val drawable = ContextCompat.getDrawable(itemView.context, backgroundRes)
                    contentLayout?.background = drawable
                } catch (e: Exception) {
                    // Fallback to white background if theme resource not found
                    contentLayout?.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.white))
                }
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
