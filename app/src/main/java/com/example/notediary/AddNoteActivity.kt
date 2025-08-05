package com.example.notediary

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.adapter.NoteComponentAdapter
import com.example.notediary.data.ChecklistItem
import com.example.notediary.data.Note
import com.example.notediary.data.NoteComponent
import com.example.notediary.data.Priority
import com.example.notediary.utils.ComponentsSerializer
import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.CategoryViewModel
import com.example.notediary.viewmodel.TagViewModel
import com.example.notediary.ui.dialogs.RecordingBottomSheetDialogFragment
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class AddNoteActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var btnUndo: ImageButton
    private lateinit var btnRedo: ImageButton
    private lateinit var btnSaveToolbar: ImageButton
    private lateinit var btnMore: ImageButton
    private lateinit var tvDateTime: TextView
    private lateinit var categoryTag: LinearLayout
    private lateinit var ivCategoryIcon: ImageView
    private lateinit var tvCategory: TextView
    private lateinit var ivNoteImagePreview: ImageView
    private lateinit var btnRemoveCategory: ImageButton
    private lateinit var btnBookmark: ImageButton
    private lateinit var etTitle: EditText
    private lateinit var fabActions: com.google.android.material.floatingactionbutton.FloatingActionButton
    private lateinit var rvComponents: RecyclerView
    private lateinit var componentAdapter: NoteComponentAdapter

    // Tags UI
    private lateinit var tagsContainer: com.google.android.flexbox.FlexboxLayout
    private lateinit var btnAddTag: ImageButton
    private val selectedTags: MutableList<com.example.notediary.data.Tag> = mutableListOf()

    private val noteComponents: MutableList<NoteComponent> = mutableListOf()
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var editingNote: Note? = null
    private var isEditMode = false

    // Recording timer
    private var recordingHandler: Handler? = null
    private var recordingRunnable: Runnable? = null
    private var recordingStartTime: Long = 0
    private var currentRecordingComponent: NoteComponent.RecordComponent? = null

    // Current components for handling actions
    private var currentDrawingComponent: NoteComponent.DrawingComponent? = null
    private var currentPictureComponent: NoteComponent.PictureComponent? = null
    private var currentIconComponent: NoteComponent.IconComponent? = null
    private var currentPhotoPath: String? = null
    private var reminderDateTime: Date? = null
    private var customCreationDate: Date? = null

    companion object {
        private const val REQUEST_CAMERA_PERMISSION = 100
        private const val REQUEST_STORAGE_PERMISSION = 101
        private const val REQUEST_IMAGE_CAPTURE = 200
        private const val REQUEST_IMAGE_GALLERY = 201
        private const val REQUEST_DRAW_ACTIVITY = 300
        const val EXTRA_NOTE_ID = "extra_note_id"
    }

    private lateinit var noteViewModel: NoteViewModel
    private lateinit var categoryViewModel: CategoryViewModel
    private lateinit var tagViewModel: TagViewModel
    


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_note)

        setupViews()
        setupClickListeners()
        setupViewModel()
        checkEditMode()
        handlePresetCategory()
    }

    private fun setupViews() {
        try {
            btnBack = findViewById(R.id.btn_back) ?: throw IllegalStateException("btn_back not found")
            btnUndo = findViewById(R.id.btn_undo) ?: throw IllegalStateException("btn_undo not found")
            btnRedo = findViewById(R.id.btn_redo) ?: throw IllegalStateException("btn_redo not found")
            btnSaveToolbar = findViewById(R.id.btn_save_toolbar) ?: throw IllegalStateException("btn_save_toolbar not found")
            btnMore = findViewById(R.id.btn_more) ?: throw IllegalStateException("btn_more not found")
            tvDateTime = findViewById(R.id.tv_datetime) ?: throw IllegalStateException("tv_datetime not found")
            categoryTag = findViewById(R.id.category_tag) ?: throw IllegalStateException("category_tag not found")
            ivCategoryIcon = findViewById(R.id.iv_category_icon) ?: throw IllegalStateException("iv_category_icon not found")
            tvCategory = findViewById(R.id.tv_category) ?: throw IllegalStateException("tv_category not found")
            btnRemoveCategory = findViewById(R.id.btn_remove_category) ?: throw IllegalStateException("btn_remove_category not found")
            btnBookmark = findViewById(R.id.btn_bookmark) ?: throw IllegalStateException("btn_bookmark not found")
            etTitle = findViewById(R.id.et_title) ?: throw IllegalStateException("et_title not found")
            ivNoteImagePreview = findViewById(R.id.iv_note_image_preview) ?: throw IllegalStateException("iv_note_image_preview not found")
            fabActions = findViewById(R.id.fab_actions) ?: throw IllegalStateException("fab_actions not found")
            rvComponents = findViewById(R.id.rv_components) ?: throw IllegalStateException("rv_components not found")

            // Tags UI
            tagsContainer = findViewById(R.id.tags_container) ?: throw IllegalStateException("tags_container not found")
            btnAddTag = findViewById(R.id.btn_add_tag) ?: throw IllegalStateException("btn_add_tag not found")
        } catch (e: Exception) {
            Log.e("AddNoteActivity", "Error in setupViews: ${e.message}")
            throw e
        }

        setupRecyclerView()

        // Set current date/time
        updateDateTime()
    }

    private fun updateDateTime() {
        val currentTime = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("dd/MM, hh:mm a", Locale.getDefault())
        tvDateTime.text = dateFormat.format(currentTime.time)
    }

    private fun updateDateTime(date: Date) {
        val dateFormat = SimpleDateFormat("dd/MM, hh:mm a", Locale.getDefault())
        tvDateTime.text = dateFormat.format(date)
    }

    private fun showAddNoteOptionsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_note_options, null)
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        // Set dialog window properties
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // Set click listeners for each option
        dialogView.findViewById<LinearLayout>(R.id.option_text).setOnClickListener {
            dialog.dismiss()
            addTextComponent()
        }

        dialogView.findViewById<LinearLayout>(R.id.option_checklist).setOnClickListener {
            dialog.dismiss()
            addChecklistComponent()
        }

        dialogView.findViewById<LinearLayout>(R.id.option_record).setOnClickListener {
            dialog.dismiss()
            addRecordComponent()
        }

        dialogView.findViewById<LinearLayout>(R.id.option_draw).setOnClickListener {
            dialog.dismiss()
            addDrawingComponent()
        }

        dialogView.findViewById<LinearLayout>(R.id.option_picture).setOnClickListener {
            dialog.dismiss()
            addPictureComponent()
        }

        dialogView.findViewById<LinearLayout>(R.id.option_icon).setOnClickListener {
            dialog.dismiss()
            addIconComponent()
        }

        dialogView.findViewById<LinearLayout>(R.id.option_theme).setOnClickListener {
            dialog.dismiss()
            addThemeComponent()
        }

        dialogView.findViewById<LinearLayout>(R.id.option_search).setOnClickListener {
            dialog.dismiss()
            Toast.makeText(this, "Search feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun addTextComponent() {
        val textComponent = NoteComponent.TextComponent()
        noteComponents.add(textComponent)
        componentAdapter.submitList(noteComponents.toList())
    }

    private fun addChecklistComponent() {
        val checklistComponent = NoteComponent.ChecklistComponent()
        checklistComponent.items.add(ChecklistItem("", false))
        noteComponents.add(checklistComponent)
        componentAdapter.submitList(noteComponents.toList())
    }

    private fun addRecordComponent() {
        val recordingDialog = RecordingBottomSheetDialogFragment.newInstance(
            object : RecordingBottomSheetDialogFragment.RecordingCallback {
                override fun onRecordingCompleted(recordComponent: NoteComponent.RecordComponent) {
                    noteComponents.add(recordComponent)
                    componentAdapter.submitList(noteComponents.toList())
                }

                override fun onRecordingCancelled() {
                    // Do nothing, user cancelled recording
                }
            }
        )
        recordingDialog.show(supportFragmentManager, "RecordingDialog")
    }

    private fun addDrawingComponent() {
        val drawingComponent = NoteComponent.DrawingComponent()
        noteComponents.add(drawingComponent)
        componentAdapter.submitList(noteComponents.toList())
        // Immediately open drawing activity
        handleDrawingAction(drawingComponent)
    }

    private fun addPictureComponent() {
        val pictureComponent = NoteComponent.PictureComponent()
        noteComponents.add(pictureComponent)
        componentAdapter.submitList(noteComponents.toList())
        // Immediately open picture options
        handlePictureAction(pictureComponent)
    }

    private fun addIconComponent() {
        val iconComponent = NoteComponent.IconComponent()
        noteComponents.add(iconComponent)
        componentAdapter.submitList(noteComponents.toList())
        // Immediately open icon selection
        handleIconAction(iconComponent)
    }

    private fun addThemeComponent() {
        val themeComponent = NoteComponent.ThemeComponent(selectedThemeId = currentThemeId)
        noteComponents.add(themeComponent)
        componentAdapter.submitList(noteComponents.toList())
    }

    // Recording is now handled by RecordingBottomSheetDialogFragment
    private fun handleRecordAction(recordComponent: NoteComponent.RecordComponent, action: String) {
        // This method is kept for compatibility with existing RecordComponent items
        // but new recordings should use the BottomSheetDialogFragment
    }

    private fun handleDrawingAction(drawingComponent: NoteComponent.DrawingComponent) {
        val intent = Intent(this, DrawActivity::class.java)
        currentDrawingComponent = drawingComponent
        startActivityForResult(intent, REQUEST_DRAW_ACTIVITY)
    }

    private fun handlePictureAction(pictureComponent: NoteComponent.PictureComponent) {
        currentPictureComponent = pictureComponent
        showPictureOptionsDialog()
    }

    private fun handleIconAction(iconComponent: NoteComponent.IconComponent) {
        currentIconComponent = iconComponent
        showIconSelectionDialog()
    }

    private fun handleThemeChanged(themeComponent: NoteComponent.ThemeComponent, themeId: Int) {
        // Update the note's theme
        currentThemeId = themeId

        // Apply theme to the activity background
        applyThemeToActivity(themeId)

        // Update component adapter to refresh all views
        componentAdapter.submitList(noteComponents.toList())
    }

    private var currentThemeId: Int = 0

    private fun applyThemeToActivity(themeId: Int) {
        try {
            val rootLayout = findViewById<View>(R.id.root_layout)
            if (rootLayout == null) {
                // If root_layout not found, try to get the content view
                val contentView = findViewById<View>(android.R.id.content)
                applyThemeToView(contentView, themeId)
                return
            }

            applyThemeToView(rootLayout, themeId)
        } catch (e: Exception) {
            // Log error and continue without applying theme
            android.util.Log.e("AddNoteActivity", "Error applying theme: ${e.message}")
        }
    }

    private fun applyThemeToView(view: View?, themeId: Int) {
        if (view == null) return

        try {
            val backgroundRes = com.example.notediary.data.ThemeManager.getBackgroundResource(themeId)

            // Check if it's a color resource or drawable resource
            if (backgroundRes == R.color.white || themeId == 0) {
                // Use color for default theme
                view.setBackgroundColor(getColor(R.color.white))
            } else {
                // Try to load as drawable first, fallback to color if fails
                try {
                    val drawable = androidx.core.content.ContextCompat.getDrawable(this, backgroundRes)
                    if (drawable != null) {
                        view.background = drawable
                    } else {
                        // Fallback to white background
                        view.setBackgroundColor(getColor(R.color.white))
                    }
                } catch (e: Exception) {
                    // If drawable fails, try as color
                    try {
                        view.setBackgroundColor(getColor(backgroundRes))
                    } catch (e2: Exception) {
                        // Final fallback to white
                        view.setBackgroundColor(getColor(R.color.white))
                    }
                }
            }
        } catch (e: Exception) {
            // Fallback to white background if theme resource not found
            view.setBackgroundColor(getColor(R.color.white))
        }
    }

    private fun startRecording(recordComponent: NoteComponent.RecordComponent) {
        // Check audio permission
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                arrayOf(android.Manifest.permission.RECORD_AUDIO), 200)
            return
        }

        val audioDir = File(filesDir, "audio")
        if (!audioDir.exists()) {
            audioDir.mkdirs()
        }

        val audioPath = File(audioDir, "note_${System.currentTimeMillis()}.3gp").absolutePath

        mediaRecorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            setOutputFile(audioPath)
            setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)

            try {
                prepare()
                start()
                recordComponent.isRecording = true
                recordComponent.audioPath = audioPath

                // Start timer
                startRecordingTimer(recordComponent)

                componentAdapter.notifyDataSetChanged()
            } catch (e: IOException) {
                Toast.makeText(this@AddNoteActivity, "Recording failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun stopRecording(recordComponent: NoteComponent.RecordComponent) {
        mediaRecorder?.apply {
            stop()
            release()
        }
        mediaRecorder = null
        recordComponent.isRecording = false

        // Stop timer and calculate final duration
        stopRecordingTimer()
        val finalDuration = System.currentTimeMillis() - recordingStartTime
        recordComponent.duration = finalDuration

        componentAdapter.notifyDataSetChanged()
    }

    private fun startNewRecording(recordComponent: NoteComponent.RecordComponent) {
        // Clear previous recording and start new one
        recordComponent.audioPath = null
        recordComponent.duration = 0
        startRecording(recordComponent)
    }

    private fun pausePlayback() {
        mediaPlayer?.apply {
            if (isPlaying) {
                pause()
            } else {
                release()
                mediaPlayer = null
            }
        }
    }

    private fun startRecordingTimer(recordComponent: NoteComponent.RecordComponent) {
        recordingStartTime = System.currentTimeMillis()
        currentRecordingComponent = recordComponent
        recordingHandler = Handler(Looper.getMainLooper())

        recordingRunnable = object : Runnable {
            override fun run() {
                val currentTime = System.currentTimeMillis()
                val duration = currentTime - recordingStartTime
                recordComponent.duration = duration

                // Update UI
                componentAdapter.notifyDataSetChanged()

                // Schedule next update
                recordingHandler?.postDelayed(this, 100) // Update every 100ms
            }
        }

        recordingHandler?.post(recordingRunnable!!)
    }

    private fun stopRecordingTimer() {
        recordingHandler?.removeCallbacks(recordingRunnable!!)
        recordingHandler = null
        recordingRunnable = null
        currentRecordingComponent = null
    }

    private fun playRecording(recordComponent: NoteComponent.RecordComponent) {
        recordComponent.audioPath?.let { path ->
            mediaPlayer = MediaPlayer().apply {
                try {
                    setDataSource(path)
                    prepare()
                    start()

                    setOnCompletionListener {
                        release()
                        mediaPlayer = null
                    }
                } catch (e: IOException) {
                    Toast.makeText(this@AddNoteActivity, "Playback failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showCategorySelectionDialog() {
        val popupView = layoutInflater.inflate(R.layout.dialog_category_selection, null)
        val popupWindow = android.widget.PopupWindow(
            popupView,
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
            true
        )

        // Set popup properties
        popupWindow.elevation = 8f
        popupWindow.setBackgroundDrawable(null)

        // Set click listeners for each category
        popupView.findViewById<LinearLayout>(R.id.category_work).setOnClickListener {
            popupWindow.dismiss()
            setCategoryTag("Work", R.drawable.category_work_background)
        }

        popupView.findViewById<LinearLayout>(R.id.category_personal).setOnClickListener {
            popupWindow.dismiss()
            setCategoryTag("Personal", R.drawable.category_personal_background)
        }

        popupView.findViewById<LinearLayout>(R.id.category_other).setOnClickListener {
            popupWindow.dismiss()
            setCategoryTag("Other", R.drawable.category_other_background)
        }

        popupView.findViewById<LinearLayout>(R.id.category_add_new).setOnClickListener {
            popupWindow.dismiss()
            showCategoryListDialog()
        }

        // Show popup to the right of category tag
        val location = IntArray(2)
        categoryTag.getLocationOnScreen(location)
        val x = location[0] + categoryTag.width + 16 // 16dp offset to the right
        val y = location[1] + categoryTag.height / 2 - 80 // Center vertically with offset

        popupWindow.showAtLocation(categoryTag, android.view.Gravity.NO_GRAVITY, x, y)
    }

    private fun setCategoryTag(categoryName: String, backgroundResource: Int) {
        tvCategory.text = categoryName
        categoryTag.setBackgroundResource(backgroundResource)

        // Set appropriate icon based on category
        val iconResource = when (categoryName) {
            "Work" -> R.drawable.ic_work
            "Personal" -> R.drawable.ic_personal
//            "Finance" -> R.drawable.ic_finance
//            "Health" -> R.drawable.ic_health
//            "Fitness" -> R.drawable.ic_fitness
//            "Learn" -> R.drawable.ic_learn
//            "Project" -> R.drawable.ic_project
//            "Shopping" -> R.drawable.ic_shopping
//            "Reminder" -> R.drawable.ic_reminder
            "Other" -> R.drawable.ic_other
            else -> R.drawable.ic_other // Default icon for custom categories
        }

        ivCategoryIcon.setImageResource(iconResource)
        categoryTag.visibility = View.VISIBLE
    }

    private fun showAddNewCategoryDialog() {
        val editText = EditText(this).apply {
            hint = "Enter category name"
            setPadding(32, 32, 32, 32)
            setTextColor(ContextCompat.getColor(this@AddNoteActivity, R.color.text_primary))
            setHintTextColor(ContextCompat.getColor(this@AddNoteActivity, R.color.text_secondary))
        }

        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
        builder.setTitle("Add New Category")
        builder.setView(editText)
        builder.setPositiveButton("Add") { _, _ ->
            val categoryName = editText.text.toString().trim()
            if (categoryName.isNotEmpty()) {
                addNewCategoryInAddNote(categoryName)
            } else {
                Toast.makeText(this, "Please enter a category name", Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("Cancel", null)

        val dialog = builder.show()

        // Show keyboard automatically
        editText.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.showSoftInput(editText, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
    }

    private fun showCategoryListDialog() {
        // Create a one-time observer for categories
        val observer = object : androidx.lifecycle.Observer<List<com.example.notediary.data.Category>> {
            override fun onChanged(categories: List<com.example.notediary.data.Category>) {
                // Remove this observer immediately to prevent multiple calls
                categoryViewModel.allCategories.removeObserver(this)

                if (categories.isEmpty()) {
                    // If no categories, show add new dialog directly
                    showAddNewCategoryDialog()
                    return
                }

                // Create custom dialog with category list
                showCategorySelectionDialog(categories)
            }
        }

        // Observe categories with the one-time observer
        categoryViewModel.allCategories.observe(this, observer)
    }

    private fun showCategorySelectionDialog(categories: List<com.example.notediary.data.Category>) {
        // Sort categories: default categories first, then custom categories alphabetically
        val defaultCategories = listOf("Work", "Personal", "Other")
        val sortedCategories = mutableListOf<String>()

        // Add default categories first (if they exist)
        defaultCategories.forEach { defaultCat ->
            categories.find { it.name == defaultCat }?.let {
                sortedCategories.add(it.name)
            }
        }

        // Add remaining categories alphabetically
        val remainingCategories = categories
            .filter { !defaultCategories.contains(it.name) }
            .sortedBy { it.name }
            .map { it.name }

        sortedCategories.addAll(remainingCategories)

        // Add "Add New Category" option at the end
        sortedCategories.add("+ Add New Category")

        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
        builder.setTitle("Select Category")
        builder.setItems(sortedCategories.toTypedArray()) { _, which ->
            if (which == sortedCategories.size - 1) {
                // Last item is "Add New Category"
                showAddNewCategoryDialog()
            } else {
                // Selected existing category
                val selectedCategory = sortedCategories[which]
                setCategoryWithBackground(selectedCategory)
            }
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun setCategoryWithBackground(categoryName: String) {
        // Set appropriate background based on category
        val backgroundResource = when (categoryName) {
            "Work" -> R.drawable.category_work_background
            "Personal" -> R.drawable.category_personal_background
            "Finance" -> R.drawable.category_finance_background
            "Health" -> R.drawable.category_health_background
            "Fitness" -> R.drawable.category_fitness_background
            "Learn" -> R.drawable.category_learn_background
            "Project" -> R.drawable.category_project_background
            "Shopping" -> R.drawable.category_shopping_background
            "Reminder" -> R.drawable.category_reminder_background
            "Other" -> R.drawable.category_other_background
            else -> R.drawable.category_other_background // Default for custom categories
        }
        setCategoryTag(categoryName, backgroundResource)
    }

    private fun addNewCategoryInAddNote(categoryName: String) {
        // Check if category already exists
        val currentCategories = categoryViewModel.allCategories.value
        val existingCategory = currentCategories?.find { it.name.equals(categoryName, ignoreCase = true) }

        if (existingCategory != null) {
            Toast.makeText(this, "Category '$categoryName' already exists", Toast.LENGTH_SHORT).show()
            // Still set the category tag even if it exists
            setCategoryWithBackground(categoryName)
        } else {
            // Add new category to database
            categoryViewModel.insertCategory(categoryName)
            Toast.makeText(this, "Category '$categoryName' added successfully", Toast.LENGTH_SHORT).show()

            // Set the category tag for this note
            setCategoryWithBackground(categoryName)
        }
    }

    private fun showNoteOptionsPopup() {
        val popupView = layoutInflater.inflate(R.layout.popup_note_options, null)
        val popupWindow = android.widget.PopupWindow(
            popupView,
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
            android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
            true
        )

        // Set background and elevation
        popupWindow.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        popupWindow.elevation = 8f

        // Set click listeners for popup options
        setupPopupClickListeners(popupView, popupWindow)

        // Show popup below the more button
        popupWindow.showAsDropDown(btnMore, -200, 0)
    }

    private fun setupPopupClickListeners(popupView: android.view.View, popupWindow: android.widget.PopupWindow) {
        // Pin option
        popupView.findViewById<LinearLayout>(R.id.option_pin).setOnClickListener {
            popupWindow.dismiss()
            togglePinNote()
        }

        // Reminders option
        popupView.findViewById<LinearLayout>(R.id.option_reminders).setOnClickListener {
            popupWindow.dismiss()
            showReminderDialog()
        }

        // Lock option
        popupView.findViewById<LinearLayout>(R.id.option_lock).setOnClickListener {
            popupWindow.dismiss()
            toggleLockNote()
        }

        // Add label option
        popupView.findViewById<LinearLayout>(R.id.option_add_label).setOnClickListener {
            popupWindow.dismiss()
            showAddLabelDialog()
        }

        // Insert widget option
        popupView.findViewById<LinearLayout>(R.id.option_insert_widget).setOnClickListener {
            popupWindow.dismiss()
            showInsertWidgetDialog()
        }

        // View note details option
        popupView.findViewById<LinearLayout>(R.id.option_view_details).setOnClickListener {
            popupWindow.dismiss()
            showNoteDetailsDialog()
        }

        // Save as PDF option
        popupView.findViewById<LinearLayout>(R.id.option_save_pdf).setOnClickListener {
            popupWindow.dismiss()
            saveAsPDF()
        }

        // Add to favorite option
        popupView.findViewById<LinearLayout>(R.id.option_add_favorite).setOnClickListener {
            popupWindow.dismiss()
            toggleFavorite()
        }

        // Add to archive option
        popupView.findViewById<LinearLayout>(R.id.option_add_archive).setOnClickListener {
            popupWindow.dismiss()
            addToArchive()
        }

        // Search option
        popupView.findViewById<LinearLayout>(R.id.option_search).setOnClickListener {
            popupWindow.dismiss()
            openSearch()
        }

        // Remove option
        popupView.findViewById<LinearLayout>(R.id.option_remove).setOnClickListener {
            popupWindow.dismiss()
            showRemoveConfirmation()
        }
    }

    // Helper methods for popup options
    private fun togglePinNote() {
        Toast.makeText(this, "Pin note feature", Toast.LENGTH_SHORT).show()
        // TODO: Implement pin note functionality
    }

    private fun showReminderDialog() {
        val calendar = Calendar.getInstance()

        // If there's already a reminder set, use that date/time
        reminderDateTime?.let {
            calendar.time = it
        }

        // Show date picker first
        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)

                // Then show time picker
                val timePickerDialog = TimePickerDialog(
                    this,
                    { _, hourOfDay, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        calendar.set(Calendar.MINUTE, minute)
                        calendar.set(Calendar.SECOND, 0)

                        reminderDateTime = calendar.time

                        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
                        Toast.makeText(this, "Reminder set for ${dateFormat.format(reminderDateTime!!)}", Toast.LENGTH_LONG).show()
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    true
                )
                timePickerDialog.show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        // Set minimum date to today
        datePickerDialog.datePicker.minDate = System.currentTimeMillis()
        datePickerDialog.show()
    }

    private fun toggleLockNote() {
        Toast.makeText(this, "Lock note feature", Toast.LENGTH_SHORT).show()
        // TODO: Implement lock note functionality
    }

    private fun showAddLabelDialog() {
        Toast.makeText(this, "Add label feature", Toast.LENGTH_SHORT).show()
        // TODO: Implement add label functionality
    }

    private fun showInsertWidgetDialog() {
        Toast.makeText(this, "Insert widget feature", Toast.LENGTH_SHORT).show()
        // TODO: Implement insert widget functionality
    }

    private fun showNoteDetailsDialog() {
        val note = editingNote
        if (note != null) {
            val details = buildString {
                appendLine("Created: ${android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", note.createdAt)}")
                appendLine("Modified: ${android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", note.updatedAt)}")
                appendLine("Category: ${note.category}")
                appendLine("Characters: ${note.content.length}")
                appendLine("Words: ${note.content.split("\\s+".toRegex()).size}")
            }

            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Note Details")
                .setMessage(details)
                .setPositiveButton("OK", null)
                .show()
        } else {
            Toast.makeText(this, "Save note first to view details", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveAsPDF() {
        Toast.makeText(this, "Save as PDF feature", Toast.LENGTH_SHORT).show()
        // TODO: Implement PDF export functionality
    }

    private fun toggleFavorite() {
        // This will be handled by the existing bookmark functionality
        Toast.makeText(this, "Use bookmark button to toggle favorite", Toast.LENGTH_SHORT).show()
    }

    private fun addToArchive() {
        if (isEditMode && editingNote != null) {
            // Archive the current note
            noteViewModel.updateNoteArchiveStatus(editingNote!!.id, true)
            Toast.makeText(this, "Note archived", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            Toast.makeText(this, "Save note first to archive", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSearch() {
        Toast.makeText(this, "Search feature", Toast.LENGTH_SHORT).show()
        // TODO: Implement search functionality
    }

    private fun showRemoveConfirmation() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Remove Note")
            .setMessage("Are you sure you want to remove this note?")
            .setPositiveButton("Remove") { _, _ ->
                removeNote()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun removeNote() {
        if (isEditMode && editingNote != null) {
            noteViewModel.moveToRecycleBin(editingNote!!.id)
            Toast.makeText(this, "Note moved to recycle bin", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            Toast.makeText(this, "Nothing to remove", Toast.LENGTH_SHORT).show()
        }
    }






    private fun openDrawActivity() {
        val intent = Intent(this, DrawActivity::class.java)
        startActivityForResult(intent, REQUEST_DRAW_ACTIVITY)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        when (requestCode) {
            REQUEST_DRAW_ACTIVITY -> {
                if (resultCode == Activity.RESULT_OK) {
                    val drawingPath = data?.getStringExtra("drawing_path")
                    if (drawingPath != null && currentDrawingComponent != null) {
                        currentDrawingComponent!!.drawingPath = drawingPath
                        componentAdapter.notifyDataSetChanged()
                    }
                }
            }
            REQUEST_IMAGE_CAPTURE -> {
                if (resultCode == Activity.RESULT_OK && currentPictureComponent != null) {
                    currentPictureComponent!!.imagePath = currentPhotoPath
                    componentAdapter.notifyDataSetChanged()
                    updateImagePreview(currentPhotoPath)
                }
            }
            REQUEST_IMAGE_GALLERY -> {
                if (resultCode == Activity.RESULT_OK && data != null && currentPictureComponent != null) {
                    val selectedImageUri = data.data
                    selectedImageUri?.let { uri ->
                        val imagePath = copyImageToInternalStorage(uri)
                        if (imagePath != null) {
                            currentPictureComponent!!.imagePath = imagePath
                            componentAdapter.notifyDataSetChanged()
                            updateImagePreview(imagePath)
                        }
                    }
                }
            }
        }
    }

    private fun updateImagePreview(imagePath: String?) {
        if (imagePath != null && File(imagePath).exists()) {
            try {
                val bitmap = BitmapFactory.decodeFile(imagePath)
                ivNoteImagePreview.setImageBitmap(bitmap)
                ivNoteImagePreview.visibility = View.VISIBLE
            } catch (e: Exception) {
                ivNoteImagePreview.visibility = View.GONE
            }
        } else {
            ivNoteImagePreview.visibility = View.GONE
        }
    }

    private fun showIconSelectionDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_icon_selection, null)
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        // Set dialog window properties
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // Icon click listeners
        val icons = mapOf(
            R.id.icon_heart to "❤️",
            R.id.icon_star to "⭐",
            R.id.icon_smile to "😊",
            R.id.icon_thumbs_up to "👍",
            R.id.icon_fire to "🔥",
            R.id.icon_lightning to "⚡",
            R.id.icon_rocket to "🚀",
            R.id.icon_trophy to "🏆",
            R.id.icon_idea to "💡",
            R.id.icon_target to "🎯",
            R.id.icon_gift to "🎁",
            R.id.icon_music to "🎵"
        )

        icons.forEach { (id, emoji) ->
            dialogView.findViewById<TextView>(id).setOnClickListener {
                dialog.dismiss()
                currentIconComponent?.let { component ->
                    component.emoji = emoji
                    componentAdapter.notifyDataSetChanged()
                }
            }
        }

        dialog.show()
    }



    private fun showPictureOptionsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_picture_options, null)
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        // Set dialog window properties
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // Camera option
        dialogView.findViewById<LinearLayout>(R.id.option_camera).setOnClickListener {
            dialog.dismiss()
            checkCameraPermissionAndCapture()
        }

        // Gallery option
        dialogView.findViewById<LinearLayout>(R.id.option_gallery).setOnClickListener {
            dialog.dismiss()
            checkStoragePermissionAndOpenGallery()
        }

        dialog.show()
    }

    private fun checkCameraPermissionAndCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA_PERMISSION)
        } else {
            openCamera()
        }
    }

    private fun checkStoragePermissionAndOpenGallery() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), REQUEST_STORAGE_PERMISSION)
        } else {
            openGallery()
        }
    }

    private fun openCamera() {
        val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (takePictureIntent.resolveActivity(packageManager) != null) {
            // Create the File where the photo should go
            val photoFile: File? = try {
                createImageFile()
            } catch (ex: IOException) {
                Toast.makeText(this, "Error creating image file", Toast.LENGTH_SHORT).show()
                null
            }

            // Continue only if the File was successfully created
            photoFile?.also {
                val photoURI: Uri = FileProvider.getUriForFile(
                    this,
                    "${packageName}.fileprovider",
                    it
                )
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE)
            }
        } else {
            Toast.makeText(this, "No camera app available", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        intent.type = "image/*"
        startActivityForResult(intent, REQUEST_IMAGE_GALLERY)
    }

    @Throws(IOException::class)
    private fun createImageFile(): File {
        // Create an image file name
        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir: File = File(filesDir, "images")
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }

        return File.createTempFile(
            "JPEG_${timeStamp}_", /* prefix */
            ".jpg", /* suffix */
            storageDir /* directory */
        ).apply {
            // Save a file: path for use with ACTION_VIEW intents
            currentPhotoPath = absolutePath
        }
    }



    private fun copyImageToInternalStorage(uri: Uri): String? {
        return try {
            val inputStream = contentResolver.openInputStream(uri)
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = File(filesDir, "images")
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }

            val file = File(storageDir, "IMG_${timeStamp}.jpg")
            val outputStream = FileOutputStream(file)

            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }

            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error copying image: ${e.message}", Toast.LENGTH_SHORT).show()
            null
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener { finish() }
        btnUndo.setOnClickListener { /* TODO: Implement undo */ }
        btnRedo.setOnClickListener { /* TODO: Implement redo */ }
        btnSaveToolbar.setOnClickListener { saveNote() }
        btnMore.setOnClickListener { showNoteOptionsPopup() }
        btnRemoveCategory.setOnClickListener {
            categoryTag.visibility = View.GONE
        }
        categoryTag.setOnClickListener {
            showCategorySelectionDialog()
        }
        btnBookmark.setOnClickListener {
            // Show category selection dialog
            showCategorySelectionDialog()
        }
        fabActions.setOnClickListener { showAddNoteOptionsDialog() }

        // Tags click listeners
        btnAddTag.setOnClickListener { showTagSelectionDialog() }
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
        categoryViewModel = ViewModelProvider(this)[CategoryViewModel::class.java]
        tagViewModel = ViewModelProvider(this)[TagViewModel::class.java]

        // Observe categories to ensure they are loaded
        categoryViewModel.allCategories.observe(this) { categories ->
            // Categories are loaded and available for use
        }
    }

    private fun setupRecyclerView() {
        componentAdapter = NoteComponentAdapter(
            onComponentChanged = { component ->
                // Component content changed - no action needed as it's already updated
            },
            onComponentDeleted = { component ->
                noteComponents.remove(component)
                componentAdapter.submitList(noteComponents.toList())
            },
            onAddChecklistItem = { checklistComponent ->
                // Handled in ChecklistComponentViewHolder
            },
            onRecordAction = { recordComponent, action ->
                handleRecordAction(recordComponent, action)
            },
            onDrawingAction = { drawingComponent ->
                handleDrawingAction(drawingComponent)
            },
            onPictureAction = { pictureComponent ->
                handlePictureAction(pictureComponent)
            },
            onIconAction = { iconComponent ->
                handleIconAction(iconComponent)
            },
            onThemeChanged = { themeComponent, themeId ->
                handleThemeChanged(themeComponent, themeId)
            }
        )

        rvComponents.layoutManager = LinearLayoutManager(this)
        rvComponents.adapter = componentAdapter

        // Add initial text component
        if (noteComponents.isEmpty()) {
            noteComponents.add(NoteComponent.TextComponent())
            componentAdapter.submitList(noteComponents.toList())
        }
    }

    private fun checkEditMode() {
        val noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1L)
        if (noteId != -1L) {
            isEditMode = true
            // Update toolbar title
            supportActionBar?.title = "Edit Note"

            // Load note data
            noteViewModel.getNoteById(noteId).observe(this) { note ->
                note?.let {
                    editingNote = it
                    populateNoteData(it)
                }
            }
        } else {
            isEditMode = false
            supportActionBar?.title = "Add Note"

            // Check if a specific date was selected from Calendar
            val selectedDate = intent.getLongExtra("SELECTED_DATE", -1L)
            if (selectedDate != -1L) {
                // Set the creation date to the selected date
                val calendar = Calendar.getInstance()
                calendar.timeInMillis = selectedDate
                // Keep current time but set the date
                val now = Calendar.getInstance()
                calendar.set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
                calendar.set(Calendar.MINUTE, now.get(Calendar.MINUTE))
                calendar.set(Calendar.SECOND, now.get(Calendar.SECOND))

                // Store the custom creation date
                customCreationDate = calendar.time

                // Update the datetime display
                updateDateTime(calendar.time)
            }
        }
    }

    private fun populateNoteData(note: Note) {
        // Set basic data
        etTitle.setText(note.title)

        // Set category with icon
        val backgroundResource = when (note.category) {
            "Work" -> R.drawable.category_work_background
            "Personal" -> R.drawable.category_personal_background
            "Finance" -> R.drawable.category_finance_background
            "Health" -> R.drawable.category_health_background
            "Fitness" -> R.drawable.category_fitness_background
            "Learn" -> R.drawable.category_learn_background
            "Project" -> R.drawable.category_project_background
            "Shopping" -> R.drawable.category_shopping_background
            "Reminder" -> R.drawable.category_reminder_background
            "Other" -> R.drawable.category_other_background
            else -> R.drawable.category_other_background
        }
        setCategoryTag(note.category, backgroundResource)

        // Set favorite status
        btnBookmark.tag = note.isFavorite
        btnBookmark.setImageResource(
            if (note.isFavorite) R.drawable.ic_bookmark_filled
            else R.drawable.ic_bookmark
        )

        // Set reminder
        reminderDateTime = note.reminderDateTime

        // Restore components from saved data
        noteComponents.clear()

        if (!note.componentsData.isNullOrEmpty()) {
            // Load components from JSON data
            val restoredComponents = ComponentsSerializer.jsonToComponents(note.componentsData)
            noteComponents.addAll(restoredComponents)
        } else {
            // Fallback: create a text component with the note content
            noteComponents.add(NoteComponent.TextComponent(content = note.content))
        }

        componentAdapter.submitList(noteComponents.toList())

        // Check if note has picture and show preview
        val pictureComponent = noteComponents.find { it is NoteComponent.PictureComponent } as? NoteComponent.PictureComponent
        if (pictureComponent != null && !pictureComponent.imagePath.isNullOrEmpty()) {
            updateImagePreview(pictureComponent.imagePath)
        } else {
            // Check if note has audioPath (for backward compatibility with old picture notes)
            if (note.content == "📷 Picture" && !note.audioPath.isNullOrEmpty()) {
                updateImagePreview(note.audioPath)
            }
        }

        // Apply theme from note
        currentThemeId = note.themeId
        applyThemeToActivity(note.themeId)

        // Load tags for this note
        tagViewModel.getTagsForNote(note.id).observe(this) { tags ->
            selectedTags.clear()
            selectedTags.addAll(tags)
            updateTagsDisplay()
        }
    }



    private fun setCategoryBackground(category: String) {
        val backgroundResource = when (category) {
            "Work" -> R.drawable.category_work_background
            "Learn" -> R.drawable.category_learn_background
            "Personal" -> R.drawable.category_personal_background
            "Fitness" -> R.drawable.category_fitness_background
            "Finance" -> R.drawable.category_finance_background
            "Shopping" -> R.drawable.category_shopping_background
            "Project" -> R.drawable.category_project_background
            "Reminder" -> R.drawable.category_reminder_background
            "Health" -> R.drawable.category_health_background
            "Other" -> R.drawable.category_other_background
            else -> R.drawable.category_work_background
        }
        categoryTag.setBackgroundResource(backgroundResource)
    }







    private fun saveNote() {
        val title = etTitle.text.toString().trim()
        val category = tvCategory.text.toString()
        val isFavorite = btnBookmark.tag as? Boolean ?: false

        if (title.isEmpty()) {
            etTitle.error = "Title is required"
            return
        }

        // Convert components to content string
        val content = buildString {
            noteComponents.forEach { component ->
                when (component) {
                    is NoteComponent.TextComponent -> {
                        if (component.content.isNotEmpty()) {
                            appendLine(component.content)
                        }
                    }
                    is NoteComponent.ChecklistComponent -> {
                        component.items.forEach { item ->
                            appendLine("${if (item.isChecked) "☑" else "☐"} ${item.text}")
                        }
                    }
                    is NoteComponent.RecordComponent -> {
                        if (component.audioPath != null) {
                            appendLine("🎤")
                        }
                    }
                    is NoteComponent.DrawingComponent -> {
                        if (component.drawingPath != null) {
                            appendLine("🎨")
                        }
                    }
                    is NoteComponent.PictureComponent -> {
                        if (component.imagePath != null) {
                            appendLine("📷")
                        }
                    }
                    is NoteComponent.IconComponent -> {
                        if (component.emoji.isNotEmpty()) {
                            appendLine(component.emoji)
                        }
                    }
                    is NoteComponent.ThemeComponent -> {
                        // Theme component doesn't add to content
                    }
                }
            }
        }.trim()

        if (content.isEmpty()) {
            Toast.makeText(this, "Please add some content", Toast.LENGTH_SHORT).show()
            return
        }

        // For now, use first audio/drawing/picture path found
        val filePath = noteComponents.firstNotNullOfOrNull { component ->
            when (component) {
                is NoteComponent.RecordComponent -> component.audioPath
                is NoteComponent.DrawingComponent -> component.drawingPath
                is NoteComponent.PictureComponent -> component.imagePath
                else -> null
            }
        }

        // Serialize components to JSON
        val componentsJson = ComponentsSerializer.componentsToJson(noteComponents)

        if (isEditMode && editingNote != null) {
            // Update existing note
            val updatedNote = editingNote!!.copy(
                title = title,
                content = content,
                category = category,
                isFavorite = isFavorite,
                priority = Priority.MEDIUM,
                audioPath = filePath,
                reminderDateTime = reminderDateTime,
                updatedAt = Date(),
                componentsData = componentsJson,
                themeId = currentThemeId
            )
            noteViewModel.updateNote(updatedNote)

            // Update tags for the note
            val tagIds = selectedTags.map { it.id }
            tagViewModel.setTagsForNote(updatedNote.id, tagIds)

            Toast.makeText(this, "Note updated successfully!", Toast.LENGTH_SHORT).show()
        } else {
            // Create new note
            lifecycleScope.launch {
                val noteId = noteViewModel.insertNoteAndGetId(
                    title = title,
                    content = content,
                    category = category,
                    isFavorite = isFavorite,
                    priority = Priority.MEDIUM,
                    audioPath = filePath,
                    reminderDateTime = reminderDateTime,
                    componentsData = componentsJson,
                    themeId = currentThemeId,
                    customCreationDate = customCreationDate
                )

                // Save tags for the new note
                val tagIds = selectedTags.map { it.id }
                tagViewModel.setTagsForNote(noteId, tagIds)

                Toast.makeText(this@AddNoteActivity, "Note saved successfully!", Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
            }
            return // Early return to avoid duplicate finish() call
        }

        setResult(RESULT_OK)
        finish()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_CAMERA_PERMISSION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    openCamera()
                } else {
                    Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_STORAGE_PERMISSION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    openGallery()
                } else {
                    Toast.makeText(this, "Storage permission denied", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun handlePresetCategory() {
        val presetCategory = intent.getStringExtra("PRESET_CATEGORY")
        if (!presetCategory.isNullOrEmpty()) {
            // Set the category automatically
            val backgroundResource = when (presetCategory) {
                "Work" -> R.drawable.category_work_background
                "Personal" -> R.drawable.category_personal_background
                "Finance" -> R.drawable.category_finance_background
                "Health" -> R.drawable.category_health_background
                "Fitness" -> R.drawable.category_fitness_background
                "Learn" -> R.drawable.category_learn_background
                "Project" -> R.drawable.category_project_background
                "Shopping" -> R.drawable.category_shopping_background
                "Reminder" -> R.drawable.category_reminder_background
                "Other" -> R.drawable.category_other_background
                else -> R.drawable.category_other_background
            }

            setCategoryTag(presetCategory, backgroundResource)

            // Show toast to inform user
            Toast.makeText(this, "Category set to: $presetCategory", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRecordingTimer()
        mediaRecorder?.release()
        mediaPlayer?.release()
    }

    // Tags related methods
    private fun showTagSelectionDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_tag_selection, null)
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val etTagSearch = dialogView.findViewById<EditText>(R.id.et_tag_search)
        val btnAddNewTag = dialogView.findViewById<Button>(R.id.btn_add_new_tag)
        val rvAvailableTags = dialogView.findViewById<RecyclerView>(R.id.rv_available_tags)
        val selectedTagsContainer = dialogView.findViewById<com.google.android.flexbox.FlexboxLayout>(R.id.selected_tags_container)
        val btnCancel = dialogView.findViewById<Button>(R.id.btn_cancel)
        val btnConfirm = dialogView.findViewById<Button>(R.id.btn_confirm)

        // Setup RecyclerView for available tags
        val selectedTagIds = selectedTags.map { it.id }.toMutableSet()
        val tagAdapter = com.example.notediary.adapter.TagSelectionAdapter(
            emptyList(),
            selectedTagIds
        ) { tag, isSelected ->
            updateSelectedTagsInDialog(selectedTagsContainer, tag, isSelected)
        }

        rvAvailableTags.layoutManager = LinearLayoutManager(this)
        rvAvailableTags.adapter = tagAdapter

        // Observe all tags
        tagViewModel.allTags.observe(this) { tags ->
            tagAdapter.updateTags(tags)
        }

        // Initialize selected tags display
        updateSelectedTagsDisplay(selectedTagsContainer)

        // Add new tag button
        btnAddNewTag.setOnClickListener {
            val tagName = etTagSearch.text.toString().trim()
            if (tagName.isNotEmpty()) {
                tagViewModel.insertTag(tagName)
                etTagSearch.text.clear()
            }
        }

        // Cancel button
        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        // Confirm button
        btnConfirm.setOnClickListener {
            // Update selected tags from dialog
            selectedTags.clear()
            selectedTagIds.forEach { tagId ->
                tagViewModel.allTags.value?.find { it.id == tagId }?.let { tag ->
                    selectedTags.add(tag)
                }
            }
            updateTagsDisplay()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateSelectedTagsInDialog(
        container: com.google.android.flexbox.FlexboxLayout,
        tag: com.example.notediary.data.Tag,
        isSelected: Boolean
    ) {
        if (isSelected) {
            addTagToContainer(container, tag, true)
        } else {
            removeTagFromContainer(container, tag)
        }
    }

    private fun updateSelectedTagsDisplay(container: com.google.android.flexbox.FlexboxLayout) {
        container.removeAllViews()
        selectedTags.forEach { tag ->
            addTagToContainer(container, tag, true)
        }
    }

    private fun addTagToContainer(
        container: com.google.android.flexbox.FlexboxLayout,
        tag: com.example.notediary.data.Tag,
        showRemoveButton: Boolean = false
    ) {
        val tagView = layoutInflater.inflate(R.layout.item_tag, container, false)
        val tvTagName = tagView.findViewById<TextView>(R.id.tv_tag_name)
        val btnRemoveTag = tagView.findViewById<ImageButton>(R.id.btn_remove_tag)
        val tagContainer = tagView.findViewById<LinearLayout>(R.id.tag_container)

        tvTagName.text = tag.name

        // Set tag color
        try {
            val color = android.graphics.Color.parseColor(tag.color)
            tagContainer.setBackgroundColor(color)
        } catch (e: IllegalArgumentException) {
            // Fallback to default color
            tagContainer.setBackgroundColor(android.graphics.Color.parseColor("#2196F3"))
        }

        if (showRemoveButton) {
            btnRemoveTag.visibility = View.VISIBLE
            btnRemoveTag.setOnClickListener {
                removeTagFromContainer(container, tag)
            }
        }

        tagView.tag = tag.id
        container.addView(tagView)
    }

    private fun removeTagFromContainer(container: com.google.android.flexbox.FlexboxLayout, tag: com.example.notediary.data.Tag) {
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            if (child.tag == tag.id) {
                container.removeView(child)
                break
            }
        }
    }

    private fun updateTagsDisplay() {
        tagsContainer.removeAllViews()
        selectedTags.forEach { tag ->
            addTagToContainer(tagsContainer, tag, true)
        }
    }


}
