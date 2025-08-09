package com.example.notediary.ui.adapters

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.adapter.SmallTagsAdapter
import com.example.notediary.data.Note
import com.example.notediary.data.NoteComponent
import com.example.notediary.data.Priority
import com.example.notediary.data.ThemeManager
import com.example.notediary.ui.FlowLayoutManager
import com.example.notediary.utils.ComponentsSerializer
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

class NotesAdapter(
    private val listener: OnNoteClickListener,
    private val isArchiveMode: Boolean = false,
    private val isRecycleBinMode: Boolean = false,
    private val isReminderMode: Boolean = false,
    private val isCalendarMode: Boolean = false
) : ListAdapter<Note, NotesAdapter.NoteViewHolder>(NoteDiffCallback()) {

    interface OnNoteClickListener {
        fun onNoteClick(note: Note)
        fun onNoteLongClick(note: Note)
    }

    companion object {
        const val VIEW_TYPE_LIST = 0
        const val VIEW_TYPE_GRID = 1
    }

    private var viewType = VIEW_TYPE_LIST
    private var isSelectionMode = false
    private val selectedNotes = mutableSetOf<Note>()

    fun setViewType(type: Int) {
        viewType = type
        notifyDataSetChanged()
    }

    fun setSelectionMode(enabled: Boolean) {
        isSelectionMode = enabled
        if (!enabled) {
            selectedNotes.clear()
        }
        notifyDataSetChanged()
    }

    fun selectNote(note: Note) {
        selectedNotes.add(note)
        notifyItemChanged(currentList.indexOf(note))
    }

    fun deselectNote(note: Note) {
        selectedNotes.remove(note)
        notifyItemChanged(currentList.indexOf(note))
    }

    fun clearSelection() {
        selectedNotes.clear()
        notifyDataSetChanged()
    }

    fun isNoteSelected(note: Note): Boolean {
        return selectedNotes.contains(note)
    }

    override fun getItemViewType(position: Int): Int {
        return viewType
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val layoutId = when {
            isCalendarMode -> R.layout.item_calendar_note
            viewType == VIEW_TYPE_GRID -> R.layout.item_note_grid
            else -> R.layout.item_note_list
        }
        
        val view = LayoutInflater.from(parent.context).inflate(layoutId, parent, false)
        return NoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class NoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // Handle different layouts with different IDs
        private val titleTextView: TextView = when {
            isCalendarMode -> itemView.findViewById(R.id.textViewTitle)
            else -> itemView.findViewById(R.id.tv_note_title)
        }
        private val contentTextView: TextView = when {
            isCalendarMode -> itemView.findViewById(R.id.textViewContent)
            else -> itemView.findViewById(R.id.tv_note_content)
        }
        private val dateTextView: TextView = when {
            isCalendarMode -> itemView.findViewById(R.id.textViewDate)
            else -> itemView.findViewById(R.id.tv_note_date)
        }
        private val categoryTextView: TextView = when {
            isCalendarMode -> itemView.findViewById(R.id.textViewCategory)
            else -> itemView.findViewById(R.id.tv_note_category)
        }
        private val tagsRecyclerView: RecyclerView? = itemView.findViewById(R.id.rv_note_tags)
        private val audioIndicator: ImageView? = itemView.findViewById(R.id.iv_audio_indicator)
        private val reminderIndicator: ImageView? = itemView.findViewById(R.id.iv_reminder_indicator)
        private val pinIndicator: ImageView? = itemView.findViewById(R.id.iv_pin_indicator)
        private val favoriteButton: ImageButton? = itemView.findViewById(R.id.btn_favorite)
        private val favoriteImageView: ImageView? = itemView.findViewById(R.id.imageViewFavorite)
        private val noteImageView: ImageView? = itemView.findViewById(R.id.iv_note_image)
        private val selectionCheckBox: CheckBox? = itemView.findViewById(R.id.cb_selection)

        // Tags adapter
        private val smallTagsAdapter = SmallTagsAdapter()

        init {
            // Setup tags RecyclerView
            tagsRecyclerView?.let { rv ->
                rv.adapter = smallTagsAdapter
                rv.layoutManager = FlowLayoutManager()
            }
        }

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

            // Set date
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            dateTextView.text = dateFormat.format(note.updatedAt)

            // Set category
            categoryTextView.text = note.category

            // Calendar mode specific handling
            if (isCalendarMode) {
                // Set date for calendar view
                val calendarDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                itemView.findViewById<TextView>(R.id.textViewDate)?.text = calendarDateFormat.format(note.createdAt)

                // Set category chip with # prefix
                itemView.findViewById<TextView>(R.id.textViewCategory)?.text = "#${note.category}"

                // Set favorite icon
                itemView.findViewById<ImageView>(R.id.imageViewFavorite)?.visibility =
                    if (note.isFavorite) View.VISIBLE else View.GONE

                // Set priority indicator
                val priorityIndicator = itemView.findViewById<View>(R.id.priorityIndicator)
                priorityIndicator?.setBackgroundColor(
                    when (note.priority) {
                        Priority.LOW -> ContextCompat.getColor(itemView.context, R.color.priority_low)
                        Priority.MEDIUM -> ContextCompat.getColor(itemView.context, R.color.priority_medium)
                        Priority.HIGH -> ContextCompat.getColor(itemView.context, R.color.priority_high)
                        Priority.URGENT -> ContextCompat.getColor(itemView.context, R.color.priority_urgent)
                    }
                )
            }



            // Hide tags RecyclerView for now (no tag loading logic in this adapter)
            tagsRecyclerView?.visibility = View.GONE

            // Set indicators based on note type and content
            setNoteTypeIndicators(note)

            // Set reminder indicator (only for grid view)
            reminderIndicator?.visibility = if (note.reminderDateTime != null) View.VISIBLE else View.GONE

            // Set favorite icon
            if (isCalendarMode) {
                // Calendar mode uses ImageView
                favoriteImageView?.visibility = if (note.isFavorite) View.VISIBLE else View.GONE
            } else {
                // Other modes use ImageButton
                favoriteButton?.setImageResource(
                    if (note.isFavorite) R.drawable.ic_favorite_filled
                    else R.drawable.ic_favorite_border
                )
            }

            // Set pin indicator
            pinIndicator?.let { indicator ->
                indicator.visibility = if (note.isPinned) View.VISIBLE else View.GONE
                indicator.isSelected = note.isPinned
            }

            // Apply theme background
            applyThemeBackground(note)

            // Set note image based on note type
            setNoteImage(note)

            // Handle selection mode
            if (isSelectionMode) {
                selectionCheckBox?.visibility = View.VISIBLE
                selectionCheckBox?.isChecked = isNoteSelected(note)
                selectionCheckBox?.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked && !isNoteSelected(note)) {
                        listener.onNoteClick(note) // This will trigger selection
                    } else if (!isChecked && isNoteSelected(note)) {
                        listener.onNoteClick(note) // This will trigger deselection
                    }
                }
                favoriteButton?.visibility = View.GONE
                favoriteImageView?.visibility = View.GONE

                // Highlight selected items
                if (isNoteSelected(note)) {
                    itemView.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.selection_highlight))
                } else {
                    itemView.setBackgroundColor(ContextCompat.getColor(itemView.context, android.R.color.transparent))
                }
            } else {
                selectionCheckBox?.visibility = View.GONE
                selectionCheckBox?.setOnCheckedChangeListener(null)
                favoriteButton?.visibility = if (isArchiveMode || isRecycleBinMode || isCalendarMode) View.GONE else View.VISIBLE
                // In calendar mode, favorite is handled by ImageView, not button

                // Reset background when not in selection mode
                itemView.setBackgroundColor(ContextCompat.getColor(itemView.context, android.R.color.transparent))
            }

            // Set click listeners
            itemView.setOnClickListener {
                listener.onNoteClick(note)
            }

            itemView.setOnLongClickListener {
                listener.onNoteLongClick(note)
                true
            }
        }

        private fun setNoteTypeIndicators(note: Note) {
            val noteType = determineNoteType(note)

            // Only show audio indicator for audio notes (mic icon)
            audioIndicator?.let { indicator ->
                when (noteType) {
                    "record" -> {
                        indicator.visibility = View.VISIBLE
                        indicator.setImageResource(R.drawable.ic_mic)
                    }
                    else -> {
                        indicator.visibility = View.GONE
                    }
                }
            }
        }

        private fun setNoteImage(note: Note) {
            noteImageView?.let { imageView ->
                val noteType = determineNoteType(note)

                when (noteType) {
                    "picture" -> {
                        // Try to get image path from components first (new system)
                        val imagePath = getImagePathFromNote(note)

                        if (imagePath != null && File(imagePath).exists()) {
                            try {
                                val bitmap = BitmapFactory.decodeFile(imagePath)
                                imageView.setImageBitmap(bitmap)
                                imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                                imageView.visibility = View.VISIBLE

                                // Add rounded corners
                                imageView.clipToOutline = true
                                imageView.background = ContextCompat.getDrawable(imageView.context, R.drawable.rounded_image_background)
                            } catch (e: Exception) {
                                // Hide image if can't load
                                imageView.visibility = View.GONE
                            }
                        } else {
                            // Hide image if no actual file exists
                            imageView.visibility = View.GONE
                        }
                    }
                    "drawing" -> {
                        // Try to get drawing path from components first (new system)
                        val drawingPath = getDrawingPathFromNote(note)

                        if (drawingPath != null && File(drawingPath).exists()) {
                            try {
                                val bitmap = BitmapFactory.decodeFile(drawingPath)
                                imageView.setImageBitmap(bitmap)
                                imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                                imageView.visibility = View.VISIBLE

                                // Add rounded corners
                                imageView.clipToOutline = true
                                imageView.background = ContextCompat.getDrawable(imageView.context, R.drawable.rounded_image_background)
                            } catch (e: Exception) {
                                // Hide image if can't load drawing
                                imageView.visibility = View.GONE
                            }
                        } else {
                            // Hide image if no drawing file exists
                            imageView.visibility = View.GONE
                        }
                    }
                    else -> {
                        imageView.visibility = View.GONE
                    }
                }
            }
        }

        private fun extractImagePath(content: String): String? {
            // Extract image path from content if it contains file path
            return if (content.contains("/") && (content.contains(".jpg") || content.contains(".png"))) {
                content.trim()
            } else null
        }

        private fun determineNoteType(note: Note): String {
            // First check if note has components data (new system)
            note.componentsData?.let { componentsJson ->
                try {
                    val components = ComponentsSerializer.jsonToComponents(componentsJson)
                    // Check for specific component types
                    when {
                        components.any { it is NoteComponent.PictureComponent } -> return "picture"
                        components.any { it is NoteComponent.DrawingComponent } -> return "drawing"
                        components.any { it is NoteComponent.RecordComponent } -> return "record"
                        components.any { it is NoteComponent.ChecklistComponent } -> return "checklist"
                        components.any { it is NoteComponent.IconComponent } -> return "icon"
                    }
                } catch (e: Exception) {
                    // Fall through to content-based detection if components parsing fails
                }
            }

            // Fallback to content-based detection (backward compatibility)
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
            
            if (note.themeId > 0) {
                // Get background resource from ThemeManager based on view type
                val backgroundRes = if (viewType == VIEW_TYPE_GRID) {
                    ThemeManager.getCardBackgroundResource(note.themeId)
                } else {
                    ThemeManager.getListBackgroundResource(note.themeId)
                }

                if (backgroundRes != 0) {
                    try {
                        // Create drawable from resource and set as background
                        val drawable = ContextCompat.getDrawable(itemView.context, backgroundRes)
                        contentLayout?.background = drawable
                    } catch (e: Exception) {
                        // Fallback to white background if theme resource not found
                        contentLayout?.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.white))
                    }
                }
            } else {
                // Default white background
                contentLayout?.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.white))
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

    // Helper methods to get file paths from note components
    private fun getImagePathFromNote(note: Note): String? {
        // First try to get from components data (new system)
        note.componentsData?.let { componentsJson ->
            try {
                val components = ComponentsSerializer.jsonToComponents(componentsJson)
                val pictureComponent = components.find { it is NoteComponent.PictureComponent }
                    as? NoteComponent.PictureComponent
                pictureComponent?.imagePath?.let { return it }
            } catch (e: Exception) {
                // Fall through to audioPath if components parsing fails
            }
        }

        // Fallback to audioPath for backward compatibility
        return note.audioPath
    }

    private fun getDrawingPathFromNote(note: Note): String? {
        // First try to get from components data (new system)
        note.componentsData?.let { componentsJson ->
            try {
                val components = ComponentsSerializer.jsonToComponents(componentsJson)
                val drawingComponent = components.find { it is NoteComponent.DrawingComponent }
                    as? NoteComponent.DrawingComponent
                drawingComponent?.drawingPath?.let { return it }
            } catch (e: Exception) {
                // Fall through to audioPath if components parsing fails
            }
        }

        // Fallback to audioPath for backward compatibility (for old drawing notes)
        return if (note.content == "🎨 Drawing") note.audioPath else null
    }
}
