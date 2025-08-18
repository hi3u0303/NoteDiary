package com.example.notediary.adapter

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
import com.example.notediary.data.Note
import com.example.notediary.data.NoteComponent
import com.example.notediary.data.Priority
import com.example.notediary.data.ThemeManager
import com.example.notediary.utils.ComponentsSerializer
import com.example.notediary.viewmodel.TagViewModel
import com.example.notediary.ui.FlowLayoutManager
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

interface OnNoteClickListener {
    fun onNoteClick(note: Note)
    fun onNoteLongClick(note: Note)
}

interface OnTagsLoadListener {
    suspend fun getTagsForNote(noteId: Long): List<com.example.notediary.data.Tag>
}

class NoteAdapter(
    private val onNoteClick: (Note) -> Unit,
    private val onFavoriteClick: (Note) -> Unit,
    private val onNoteLongClick: (Note) -> Unit,
    private val tagViewModel: TagViewModel? = null,
    private val onTagsLoadListener: OnTagsLoadListener? = null,
    private val coroutineScope: CoroutineScope,
    private val onSelectionChanged: ((Int) -> Unit)? = null
) : ListAdapter<Note, NoteAdapter.NoteViewHolder>(NoteDiffCallback()) {

    companion object {
        const val VIEW_TYPE_LIST = 0
        const val VIEW_TYPE_GRID = 1
    }

    private var viewType = VIEW_TYPE_LIST
    private var isSelectionMode = false
    private val selectedNotes = mutableSetOf<Long>()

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

    fun isNoteSelected(noteId: Long): Boolean {
        return selectedNotes.contains(noteId)
    }

    fun toggleNoteSelection(noteId: Long) {
        if (selectedNotes.contains(noteId)) {
            selectedNotes.remove(noteId)
        } else {
            selectedNotes.add(noteId)
        }
    }

    fun getSelectedCount(): Int = selectedNotes.size

    fun getSelectedNotes(): Set<Long> = selectedNotes.toSet()

    fun clearSelection() {
        selectedNotes.clear()
        notifyDataSetChanged()
        onSelectionChanged?.invoke(0)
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

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty() && payloads.contains("favorite_changed")) {
            // Only update favorite button without full rebind to maintain position
            holder.updateFavoriteButton(getItem(position))
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    inner class NoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.tv_note_title)
        private val contentTextView: TextView = itemView.findViewById(R.id.tv_note_content)
        private val dateTextView: TextView = itemView.findViewById(R.id.tv_note_date)
        private val categoryTextView: TextView = itemView.findViewById(R.id.tv_note_category)

        private val tagsRecyclerView: RecyclerView? = itemView.findViewById(R.id.rv_note_tags)
        private val audioIndicator: ImageView = itemView.findViewById(R.id.iv_audio_indicator)
        private val drawingIndicator: ImageView? = itemView.findViewById(R.id.iv_drawing_indicator)
        private val checklistIndicator: ImageView? = itemView.findViewById(R.id.iv_checklist_indicator)
        private val iconDisplay: TextView? = itemView.findViewById(R.id.tv_icon_display)
        private val reminderIndicator: ImageView? = itemView.findViewById(R.id.iv_reminder_indicator)
        private val pinIndicator: ImageView? = itemView.findViewById(R.id.iv_pin_indicator)
        private val favoriteButton: ImageButton = itemView.findViewById(R.id.btn_favorite)
        private val noteImageView: ImageView? = itemView.findViewById(R.id.iv_note_image)
        private val categoryIconView: ImageView? = itemView.findViewById(R.id.iv_category_icon)
        private val selectionCheckBox: CheckBox? = itemView.findViewById(R.id.cb_selection)

        // Tags adapter for both grid and list view
        private val smallTagsAdapter = SmallTagsAdapter()

        init {
            // Setup tags RecyclerView for both view types
            tagsRecyclerView?.let { rv ->
                rv.adapter = smallTagsAdapter
                rv.layoutManager = FlowLayoutManager()
            }

            // Set click listeners once in init to avoid multiple listeners
            setupClickListeners()
        }

        private fun setupClickListeners() {
            favoriteButton.setOnClickListener {
                val position = adapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val note = getItem(position)

                    // Toggle favorite status
                    val newFavoriteStatus = !note.isFavorite
                    android.util.Log.d("NoteAdapter", "Favorite clicked: ${note.title} -> $newFavoriteStatus")

                    // Update UI immediately for better user experience
                    favoriteButton.setImageResource(
                        if (newFavoriteStatus) R.drawable.ic_favorite_filled
                        else R.drawable.ic_favorite_border
                    )

                    // Update the note object with new favorite status
                    val updatedNote = note.copy(isFavorite = newFavoriteStatus)

                    // Call the callback to update database
                    onFavoriteClick(updatedNote)
                }
            }
        }

        fun bind(note: Note) {
            titleTextView.text = note.title

            // Set content based on note type and view type
            val noteType = determineNoteType(note)

            // Always show content text for all note types
            contentTextView.visibility = View.VISIBLE

            // Get the actual text content to display
            val displayText = getDisplayTextForNote(note, noteType)
            contentTextView.text = displayText

            // Set max lines based on view type
            if (itemViewType == VIEW_TYPE_GRID) {
                contentTextView.maxLines = 2
            } else {
                contentTextView.maxLines = 3
            }

            categoryTextView.text = note.category
            setCategoryIcon(note.category)
            setCategoryBackground(note.category)

            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            dateTextView.text = timeFormat.format(note.createdAt)



            // Load and display tags
            loadAndDisplayTags(note)

            // Set indicators based on note type and content
            setNoteTypeIndicators(note)

            // Set reminder indicator (only for grid view)
            reminderIndicator?.visibility = if (note.reminderDateTime != null) View.VISIBLE else View.GONE

            // Set favorite icon
            favoriteButton.setImageResource(
                if (note.isFavorite) R.drawable.ic_favorite_filled
                else R.drawable.ic_favorite_border
            )

            // Set pin indicator
            pinIndicator?.let { indicator ->
                indicator.visibility = if (note.isPinned) View.VISIBLE else View.GONE
                indicator.isSelected = note.isPinned
            }

            // Apply theme background
            applyThemeBackground(note)

            // Apply pinned note styling
            if (note.isPinned) {
                // Add subtle highlight for pinned notes
                itemView.alpha = 1.0f
                itemView.elevation = 4f
            } else {
                itemView.alpha = 1.0f
                itemView.elevation = 2f
            }

            // Set note image based on note type
            setNoteImage(note)

            // Handle selection mode and checkbox
            handleSelectionMode(note)

            // Set click listeners for item view (these need to be set in bind to get current note)
            setupItemClickListeners(note)
        }

        fun updateFavoriteButton(note: Note) {
            // Update only the favorite button icon without full rebind
            favoriteButton.setImageResource(
                if (note.isFavorite) R.drawable.ic_favorite_filled
                else R.drawable.ic_favorite_border
            )
        }

        private fun handleSelectionMode(note: Note) {
            selectionCheckBox?.let { checkbox ->
                if (isSelectionMode) {
                    // Show checkbox in selection mode
                    checkbox.visibility = View.VISIBLE
                    checkbox.isChecked = isNoteSelected(note.id)

                    // Set checkbox click listener
                    checkbox.setOnClickListener {
                        toggleNoteSelection(note.id)
                        onSelectionChanged?.invoke(selectedNotes.size)
                    }
                } else {
                    // Hide checkbox in normal mode
                    checkbox.visibility = View.GONE
                    checkbox.setOnClickListener(null)
                }
            }
        }

        private fun setupItemClickListeners(note: Note) {
            if (isSelectionMode) {
                // In selection mode: clicking item toggles selection
                itemView.setOnClickListener {
                    toggleNoteSelection(note.id)
                    selectionCheckBox?.isChecked = isNoteSelected(note.id)
                    onSelectionChanged?.invoke(selectedNotes.size)
                }

                // Long click still works for additional actions
                itemView.setOnLongClickListener {
                    onNoteLongClick(note)
                    true
                }
            } else {
                // Normal mode: clicking item opens note
                itemView.setOnClickListener { onNoteClick(note) }
                itemView.setOnLongClickListener {
                    onNoteLongClick(note)
                    true
                }
            }
        }

        private fun setNoteTypeIndicators(note: Note) {
            // Hide all indicators first
            audioIndicator.visibility = View.GONE
            drawingIndicator?.visibility = View.GONE
            checklistIndicator?.visibility = View.GONE
            iconDisplay?.visibility = View.GONE

            // Check for all component types in the note and show corresponding indicators
            note.componentsData?.let { componentsJson ->
                try {
                    val components = ComponentsSerializer.jsonToComponents(componentsJson)

                    // Check for each component type and show corresponding indicator
                    components.forEach { component ->
                        when (component) {
                            is NoteComponent.RecordComponent -> {
                                audioIndicator.visibility = View.VISIBLE
                            }
                            is NoteComponent.DrawingComponent -> {
                                drawingIndicator?.visibility = View.VISIBLE
                            }
                            is NoteComponent.ChecklistComponent -> {
                                checklistIndicator?.visibility = View.VISIBLE
                            }
                            is NoteComponent.IconComponent -> {
                                iconDisplay?.let { display ->
                                    display.visibility = View.VISIBLE
                                    display.text = component.emoji.takeIf { it.isNotBlank() } ?: "😊"
                                }
                            }
                            else -> {
                                // PictureComponent is handled by setNoteImage method
                                // TextComponent and ThemeComponent don't need indicators
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Fallback to old logic if components parsing fails
                    setNoteTypeIndicatorsFallback(note)
                }
            } ?: run {
                // Fallback to old logic if no components data
                setNoteTypeIndicatorsFallback(note)
            }
        }

        private fun setNoteTypeIndicatorsFallback(note: Note) {
            // Fallback logic for backward compatibility
            val noteType = determineNoteType(note)

            when (noteType) {
                "record" -> {
                    audioIndicator.visibility = View.VISIBLE
                }
                "drawing" -> {
                    drawingIndicator?.visibility = View.VISIBLE
                }
                "checklist" -> {
                    checklistIndicator?.visibility = View.VISIBLE
                }
                "icon" -> {
                    iconDisplay?.let { display ->
                        display.visibility = View.VISIBLE
                        val iconText = getIconFromNote(note)
                        display.text = iconText
                    }
                }
                // Picture and text don't need special indicators in fallback
            }
        }

        private fun getEarliestVisualComponent(note: Note): Pair<String, Any?>? {
            // Try to get components and find the earliest visual component
            note.componentsData?.let { componentsJson ->
                try {
                    val components = ComponentsSerializer.jsonToComponents(componentsJson)

                    // Filter visual components (picture, drawing, icon) and sort by timestamp
                    val visualComponents = components.mapNotNull { component ->
                        when (component) {
                            is NoteComponent.PictureComponent -> {
                                component.imagePath?.let { path ->
                                    Triple("picture", path, component.timestamp)
                                }
                            }
                            is NoteComponent.DrawingComponent -> {
                                component.drawingPath?.let { path ->
                                    Triple("drawing", path, component.timestamp)
                                }
                            }
                            is NoteComponent.IconComponent -> {
                                if (component.emoji.isNotBlank()) {
                                    Triple("icon", component.emoji, component.timestamp)
                                } else null
                            }
                            else -> null
                        }
                    }.sortedBy { it.third } // Sort by timestamp (earliest first)

                    // Return the earliest visual component
                    return visualComponents.firstOrNull()?.let { (type, data, _) ->
                        Pair(type, data)
                    }
                } catch (e: Exception) {
                    // Fall through to fallback logic
                }
            }

            // Fallback logic for backward compatibility
            return getVisualComponentFallback(note)
        }

        private fun getVisualComponentFallback(note: Note): Pair<String, Any?>? {
            val noteType = determineNoteType(note)
            return when (noteType) {
                "picture" -> {
                    val imagePath = getImagePathFromNote(note)
                    if (imagePath != null) Pair("picture", imagePath) else null
                }
                "drawing" -> {
                    val drawingPath = getDrawingPathFromNote(note)
                    if (drawingPath != null) Pair("drawing", drawingPath) else null
                }
                "icon" -> {
                    val iconText = getIconFromNote(note)
                    Pair("icon", iconText)
                }
                else -> null
            }
        }

        private fun getIconFromNote(note: Note): String {
            // Try to get icon from components first
            note.componentsData?.let { componentsJson ->
                try {
                    val components = ComponentsSerializer.jsonToComponents(componentsJson)
                    val iconComponent = components.find { it is NoteComponent.IconComponent } as? NoteComponent.IconComponent
                    iconComponent?.let { component ->
                        // Return the emoji from the component
                        return component.emoji.takeIf { it.isNotBlank() } ?: "😊"
                    }
                } catch (e: Exception) {
                    // Fall through to content-based detection
                }
            }

            // Fallback to content if it looks like an emoji
            return if (note.content.length <= 2 && note.content.matches(Regex("[\uD83C-\uDBFF\uDC00-\uDFFF]+"))) {
                note.content
            } else {
                "😊" // Default emoji if can't determine
            }
        }

        private fun setNoteImage(note: Note) {
            noteImageView?.let { imageView ->
                // Try to get the earliest visual component (picture, drawing, or icon)
                val earliestVisualComponent = getEarliestVisualComponent(note)

                when (earliestVisualComponent?.first) {
                    "picture" -> {
                        val imagePath = earliestVisualComponent.second as? String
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
                                imageView.visibility = View.GONE
                            }
                        } else {
                            imageView.visibility = View.GONE
                        }
                    }
                    "drawing" -> {
                        val drawingPath = earliestVisualComponent.second as? String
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
                                imageView.visibility = View.GONE
                            }
                        } else {
                            imageView.visibility = View.GONE
                        }
                    }
                    "icon" -> {
                        // For icon, we could show a large version of the emoji
                        // But for now, hide image view as emoji is shown in iconDisplay
                        imageView.visibility = View.GONE
                    }
                    else -> {
                        // No visual component or other types
                        imageView.visibility = View.GONE
                    }
                }
            }
        }

        private fun setCategoryIcon(category: String) {
            categoryIconView?.let { iconView ->
                val iconRes = when (category.lowercase()) {
                    "work" -> R.drawable.ic_work
                    "personal" -> R.drawable.ic_personal
                    "finance" -> R.drawable.ic_finance
                    "health" -> R.drawable.ic_health
                    "fitness" -> R.drawable.ic_fitness
                    "learn" -> R.drawable.ic_learn
                    "project" -> R.drawable.ic_project
                    "shopping" -> R.drawable.ic_shopping
                    "reminder" -> R.drawable.ic_reminder
                    else -> R.drawable.ic_other
                }
                iconView.setImageResource(iconRes)
            }
        }

        private fun setCategoryBackground(category: String) {
            // Find the category container (LinearLayout containing icon and text)
            val categoryContainer = categoryIconView?.parent as? android.view.ViewGroup
            categoryContainer?.let { container ->
                val backgroundRes = when (category.lowercase()) {
                    "work" -> R.drawable.category_work_background
                    "personal" -> R.drawable.category_personal_background
                    "finance" -> R.drawable.category_finance_background
                    "health" -> R.drawable.category_health_background
                    "fitness" -> R.drawable.category_fitness_background
                    "learn" -> R.drawable.category_learn_background
                    "project" -> R.drawable.category_project_background
                    "shopping" -> R.drawable.category_shopping_background
                    "reminder" -> R.drawable.category_reminder_background
                    else -> R.drawable.category_other_background
                }
                container.setBackgroundResource(backgroundRes)
            }
        }

        private fun getDisplayTextForNote(note: Note, noteType: String): String {
            // First try to get text content from components (new system)
            note.componentsData?.let { componentsJson ->
                try {
                    val components = ComponentsSerializer.jsonToComponents(componentsJson)
                    val textComponent = components.find { it is NoteComponent.TextComponent } as? NoteComponent.TextComponent
                    textComponent?.content?.takeIf { it.isNotBlank() }?.let { return it }

                    // If no text component but has checklist, show checklist content
                    val checklistComponent = components.find { it is NoteComponent.ChecklistComponent } as? NoteComponent.ChecklistComponent
                    checklistComponent?.let { return note.content }

                } catch (e: Exception) {
                    // Fall through to fallback logic
                }
            }

            // Fallback logic
            return when (noteType) {
                "checklist" -> {
                    // For checklist, show the actual checklist content
                    note.content
                }
                else -> {
                    // For all other notes, show content or default text
                    note.content.takeIf { it.isNotBlank() }
                        ?: "Lorem ipsum dolor sit amet consectetur. Sollicitudin enim risus ut vestibulum morbi tellus sit ac. Fames auctor quisque et aliquam maecenas sed at v..."
                }
            }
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

        private fun loadAndDisplayTags(note: Note) {
            onTagsLoadListener?.let { listener ->
                coroutineScope.launch {
                    try {
                        val tags = listener.getTagsForNote(note.id)
                        withContext(Dispatchers.Main) {
                            // For both grid and list view, show tags in RecyclerView
                            tagsRecyclerView?.let { rv ->
                                if (tags.isNotEmpty()) {
                                    smallTagsAdapter.updateTags(tags)
                                    rv.visibility = View.VISIBLE
                                } else {
                                    rv.visibility = View.GONE
                                }
                            }
                        }
                    } catch (e: Exception) {
                        // Handle error - hide tags
                        withContext(Dispatchers.Main) {
                            tagsRecyclerView?.visibility = View.GONE
                        }
                    }
                }
            } ?: run {
                // No callback available, hide tags
                tagsRecyclerView?.visibility = View.GONE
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

        override fun getChangePayload(oldItem: Note, newItem: Note): Any? {
            // If only favorite status changed, return a payload to avoid full rebind
            if (oldItem.id == newItem.id &&
                oldItem.title == newItem.title &&
                oldItem.content == newItem.content &&
                oldItem.category == newItem.category &&
                oldItem.isPinned == newItem.isPinned &&
                oldItem.isArchived == newItem.isArchived &&
                oldItem.isDeleted == newItem.isDeleted &&
                oldItem.isFavorite != newItem.isFavorite) {
                return "favorite_changed"
            }
            return null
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
