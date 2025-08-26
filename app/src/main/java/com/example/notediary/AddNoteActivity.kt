package com.example.notediary

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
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
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.FlexboxLayout
import com.example.notediary.adapter.NoteComponentAdapter
import com.example.notediary.adapter.TagSelectionAdapter
import com.example.notediary.adapter.TagsAdapter
import com.example.notediary.adapter.CompactTagsAdapter
import com.example.notediary.data.Category
import com.example.notediary.utils.AlarmScheduler
import com.example.notediary.utils.NotificationPermissionHelper
import com.example.notediary.data.ChecklistItem
import com.example.notediary.data.Note
import com.example.notediary.data.NoteComponent
import com.example.notediary.data.Priority
import com.example.notediary.data.Tag
import com.example.notediary.data.ThemeManager
import com.example.notediary.ui.FlowLayoutManager
import com.example.notediary.utils.ComponentsSerializer
import com.example.notediary.ui.dialogs.SimpleRecordingDialogFragment
import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.CategoryViewModel
import com.example.notediary.viewmodel.TagViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Text
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.kernel.font.PdfFontFactory
import com.itextpdf.io.font.constants.StandardFonts

class AddNoteActivity : com.example.notediary.base.BaseActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var btnUndo: ImageButton
    private lateinit var btnRedo: ImageButton
    private lateinit var btnSaveToolbar: ImageButton
    private lateinit var btnMore: ImageButton
    private lateinit var tvDateTime: TextView
    private lateinit var categoryTag: LinearLayout
    private lateinit var ivCategoryIcon: ImageView
    private lateinit var tvCategory: TextView

    private lateinit var btnRemoveCategory: ImageButton
    private lateinit var btnBookmark: ImageButton
    private lateinit var etTitle: EditText
    private lateinit var fabActions: FloatingActionButton
    private lateinit var rvComponents: RecyclerView
    private lateinit var componentAdapter: NoteComponentAdapter

    // Tags UI
    private lateinit var tagsRecyclerView: RecyclerView
    private lateinit var tagsAdapter: CompactTagsAdapter
    private lateinit var btnAddTag: ImageButton
    private val selectedTags: MutableList<Tag> = mutableListOf()

    private val noteComponents: MutableList<NoteComponent> = mutableListOf()
    private var editingNote: Note? = null
    private var isEditMode = false



    // Current components for handling actions
    private var currentDrawingComponent: NoteComponent.DrawingComponent? = null
    private var currentPictureComponent: NoteComponent.PictureComponent? = null

    private var currentPhotoPath: String? = null
    private var reminderDateTime: Date? = null
    private var customCreationDate: Date? = null

    // Alarm scheduler for reminders
    private lateinit var alarmScheduler: AlarmScheduler

    // Undo/Redo functionality
    private val undoStack = mutableListOf<List<NoteComponent>>()
    private val redoStack = mutableListOf<List<NoteComponent>>()
    private val maxHistorySize = 30

    companion object {
        private const val REQUEST_CAMERA_PERMISSION = 100
        private const val REQUEST_STORAGE_PERMISSION = 101
        private const val REQUEST_STORAGE_PERMISSION_PDF = 102

        private const val REQUEST_IMAGE_CAPTURE = 200
        private const val REQUEST_IMAGE_GALLERY = 201
        private const val REQUEST_DRAW_ACTIVITY = 300
        const val EXTRA_NOTE_ID = "extra_note_id"
    }

    private lateinit var noteViewModel: NoteViewModel
    private lateinit var categoryViewModel: CategoryViewModel
    private lateinit var tagViewModel: TagViewModel



    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveMode()
    }

    private fun enableImmersiveMode() {
        val window = window
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            // Edge-to-edge: draw behind system bars but keep them visible
            window.setDecorFitsSystemWindows(false)
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_note)

        enableImmersiveMode()

        // Initialize alarm scheduler
        alarmScheduler = AlarmScheduler(this)

        // Apply status bar margin to the custom toolbar so it sits below status bar without stretching
        val customToolbar = findViewById<View>(R.id.custom_toolbar)
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(customToolbar)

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
        // Also apply insets to main content if needed so first content block isn't hidden on some devices
        val mainAddNote = findViewById<View>(R.id.main_add_note)
        ViewCompat.setOnApplyWindowInsetsListener(mainAddNote) { v, insets ->
            val top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
            // Keep only top padding addition once; content already has 16dp padding
            v.setPadding(v.paddingLeft, v.paddingTop + 0, v.paddingRight, v.paddingBottom)
            insets
        }


            fabActions = findViewById(R.id.fab_actions) ?: throw IllegalStateException("fab_actions not found")
            rvComponents = findViewById(R.id.rv_components) ?: throw IllegalStateException("rv_components not found")

            // Tags UI
            tagsRecyclerView = findViewById(R.id.tags_recycler_view) ?: throw IllegalStateException("tags_recycler_view not found")
            btnAddTag = findViewById(R.id.btn_add_tag) ?: throw IllegalStateException("btn_add_tag not found")
        } catch (e: Exception) {
            Log.e("AddNoteActivity", "Error in setupViews: ${e.message}")
            throw e
        }

        setupRecyclerView()
        setupTagsRecyclerView()

        // Set default category placeholder
        setDefaultCategoryPlaceholder()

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

    private fun setupTagsRecyclerView() {
        tagsAdapter = CompactTagsAdapter(showRemoveButton = true)
        tagsAdapter.onTagRemove = { tag ->
            removeTagFromContainer(tag)
            updateTagsHintVisibility()
        }
        tagsRecyclerView.adapter = tagsAdapter
        tagsRecyclerView.layoutManager = FlowLayoutManager()
    }

    private fun showAddNoteOptionsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_note_options, null)
        val dialog = AlertDialog.Builder(this)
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
        saveState()
    }

    private fun addChecklistComponent() {
        val checklistComponent = NoteComponent.ChecklistComponent()
        checklistComponent.items.add(ChecklistItem("", false))
        noteComponents.add(checklistComponent)
        componentAdapter.submitList(noteComponents.toList())
        saveState()
    }

    private fun addRecordComponent() {
        val recordingDialog = SimpleRecordingDialogFragment.newInstance(
            object : SimpleRecordingDialogFragment.RecordingCallback {
                override fun onRecordingCompleted(recordComponent: NoteComponent.RecordComponent) {
                    noteComponents.add(recordComponent)
                    componentAdapter.submitList(noteComponents.toList())
                    saveState()
                }

                override fun onRecordingCancelled() {
                    // Do nothing, user cancelled recording
                }
            }
        )
        recordingDialog.show(supportFragmentManager, "SimpleRecordingDialog")
    }

    private fun addDrawingComponent() {
        val drawingComponent = NoteComponent.DrawingComponent()
        noteComponents.add(drawingComponent)
        componentAdapter.submitList(noteComponents.toList())
        saveState()
        // Immediately open drawing activity
        handleDrawingAction(drawingComponent)
    }

    private fun addPictureComponent() {
        val pictureComponent = NoteComponent.PictureComponent()
        noteComponents.add(pictureComponent)
        componentAdapter.submitList(noteComponents.toList())
        saveState()
        // Immediately open picture options
        handlePictureAction(pictureComponent)
    }



    private fun addThemeComponent() {
        val themeComponent = NoteComponent.ThemeComponent(selectedThemeId = currentThemeId)
        noteComponents.add(themeComponent)
        componentAdapter.submitList(noteComponents.toList())
        saveState()
    }

    private fun handleRecordAction(recordComponent: NoteComponent.RecordComponent, action: String) {
        // Recording functionality is now handled by SimpleRecordingDialogFragment
        // This method is kept for compatibility with existing RecordComponent items
        Toast.makeText(this, "Please use the recording dialog for new recordings", Toast.LENGTH_SHORT).show()
    }



    private fun handleDrawingAction(drawingComponent: NoteComponent.DrawingComponent) {
        val intent = Intent(this, DrawActivity::class.java)
        // If there is an existing drawing path, pass it so DrawActivity can load and edit
        drawingComponent.drawingPath?.let { path ->
            intent.putExtra("existing_drawing_path", path)
        }
        currentDrawingComponent = drawingComponent
        startActivityForResult(intent, REQUEST_DRAW_ACTIVITY)
    }

    private fun handlePictureAction(pictureComponent: NoteComponent.PictureComponent) {
        currentPictureComponent = pictureComponent
        showPictureOptionsDialog()
    }



    private fun handleThemeChanged(themeComponent: NoteComponent.ThemeComponent, themeId: Int) {
        // Update the note's theme
        currentThemeId = themeId

        // Apply theme to the main_add_note container background
        applyThemeToActivity(themeId)

        // Update component adapter to refresh all views
        componentAdapter.submitList(noteComponents.toList())
    }

    private var currentThemeId: Int = 0

    private fun applyThemeToActivity(themeId: Int) {
        try {
            // Prefer applying theme only to the main_add_note container
            val mainAddNote = findViewById<View>(R.id.main_add_note)
            if (mainAddNote != null) {
                applyThemeToView(mainAddNote, themeId)
                return
            }

            // Fallbacks: root layout or content view
            val rootLayout = findViewById<View>(R.id.root_layout)
            if (rootLayout == null) {
                val contentView = findViewById<View>(android.R.id.content)
                applyThemeToView(contentView, themeId)
                return
            }

            applyThemeToView(rootLayout, themeId)
        } catch (e: Exception) {
            // Log error and continue without applying theme
            Log.e("AddNoteActivity", "Error applying theme: ${e.message}")
        }
    }

    private fun applyThemeToView(view: View?, themeId: Int) {
        if (view == null) return

        try {
            val backgroundRes = ThemeManager.getBackgroundResource(themeId)

            // Check if it's a color resource or drawable resource
            if (backgroundRes == R.color.white || themeId == 0) {
                // Use color for default theme
                view.setBackgroundColor(getColor(R.color.white))
            } else {
                // Try to load as drawable first, fallback to color if fails
                try {
                    val drawable = ContextCompat.getDrawable(this, backgroundRes)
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



    private fun showCategorySelectionDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_category_selection, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        // Variables to track selections
        var selectedIcon: String? = null
        var selectedName: String? = null

        // Get all icon views
        val iconWork = dialogView.findViewById<ImageView>(R.id.icon_work_category)
        val iconPersonal = dialogView.findViewById<ImageView>(R.id.icon_personal_category)
        val iconFinance = dialogView.findViewById<ImageView>(R.id.icon_finance_category)
        val iconHealth = dialogView.findViewById<ImageView>(R.id.icon_health_category)
        val iconFitness = dialogView.findViewById<ImageView>(R.id.icon_fitness_category)
        val iconLearn = dialogView.findViewById<ImageView>(R.id.icon_learn_category)
        val iconProject = dialogView.findViewById<ImageView>(R.id.icon_project_category)
        val iconShopping = dialogView.findViewById<ImageView>(R.id.icon_shopping_category)
        val iconReminder = dialogView.findViewById<ImageView>(R.id.icon_reminder_category)
        val iconOther = dialogView.findViewById<ImageView>(R.id.icon_other_category)

        val allIcons = listOf(
            iconWork, iconPersonal, iconFinance, iconHealth, iconFitness,
            iconLearn, iconProject, iconShopping, iconReminder, iconOther
        )

        // Get all name views
        val nameWork = dialogView.findViewById<TextView>(R.id.name_work)
        val namePersonal = dialogView.findViewById<TextView>(R.id.name_personal)
        val nameFinance = dialogView.findViewById<TextView>(R.id.name_finance)
        val nameHealth = dialogView.findViewById<TextView>(R.id.name_health)
        val nameFitness = dialogView.findViewById<TextView>(R.id.name_fitness)
        val nameLearn = dialogView.findViewById<TextView>(R.id.name_learn)
        val nameProject = dialogView.findViewById<TextView>(R.id.name_project)
        val nameShopping = dialogView.findViewById<TextView>(R.id.name_shopping)
        val nameReminder = dialogView.findViewById<TextView>(R.id.name_reminder)
        val nameOther = dialogView.findViewById<TextView>(R.id.name_other)

        val allNames = listOf(
            nameWork, namePersonal, nameFinance, nameHealth, nameFitness,
            nameLearn, nameProject, nameShopping, nameReminder, nameOther
        )

        // Function to clear all icon selections
        fun clearIconSelections() {
            allIcons.forEach { iconView ->
                val tag = iconView.tag as String
                when (tag) {
                    "work" -> iconView.setBackgroundResource(R.drawable.category_icon_work_background)
                    "personal" -> iconView.setBackgroundResource(R.drawable.category_icon_personal_background)
                    "finance" -> iconView.setBackgroundResource(R.drawable.category_icon_finance_background)
                    "health" -> iconView.setBackgroundResource(R.drawable.category_icon_health_background)
                    "fitness" -> iconView.setBackgroundResource(R.drawable.category_icon_fitness_background)
                    "learn" -> iconView.setBackgroundResource(R.drawable.category_icon_learn_background)
                    "project" -> iconView.setBackgroundResource(R.drawable.category_icon_project_background)
                    "shopping" -> iconView.setBackgroundResource(R.drawable.category_icon_shopping_background)
                    "reminder" -> iconView.setBackgroundResource(R.drawable.category_icon_reminder_background)
                    "other" -> iconView.setBackgroundResource(R.drawable.category_icon_other_background)
                }
            }
        }

        // Function to clear all name selections
        fun clearNameSelections() {
            allNames.forEach {
                it.setBackgroundResource(android.R.color.transparent)
                it.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
            }
        }

        // Function to update confirm button state
        fun updateConfirmButton() {
            val confirmButton = dialogView.findViewById<Button>(R.id.btn_confirm)
            confirmButton.isEnabled = selectedIcon != null && selectedName != null
        }

        // Function to select name
        fun selectName(nameView: TextView, nameTag: String, updateButton: Boolean = true) {
            clearNameSelections()
            selectedName = nameTag
            nameView.setBackgroundResource(R.drawable.bg_filter_active)
            nameView.setTextColor(ContextCompat.getColor(this, android.R.color.white))
            if (updateButton) {
                updateConfirmButton()
            }
        }

        // Function to select icon
        fun selectIcon(iconView: ImageView, iconTag: String) {
            clearIconSelections()
            selectedIcon = iconTag
            when (iconTag) {
                "work" -> iconView.setBackgroundResource(R.drawable.category_icon_work_selected)
                "personal" -> iconView.setBackgroundResource(R.drawable.category_icon_personal_selected)
                "finance" -> iconView.setBackgroundResource(R.drawable.category_icon_finance_selected)
                "health" -> iconView.setBackgroundResource(R.drawable.category_icon_health_selected)
                "fitness" -> iconView.setBackgroundResource(R.drawable.category_icon_fitness_selected)
                "learn" -> iconView.setBackgroundResource(R.drawable.category_icon_learn_selected)
                "project" -> iconView.setBackgroundResource(R.drawable.category_icon_project_selected)
                "shopping" -> iconView.setBackgroundResource(R.drawable.category_icon_shopping_selected)
                "reminder" -> iconView.setBackgroundResource(R.drawable.category_icon_reminder_selected)
                "other" -> iconView.setBackgroundResource(R.drawable.category_icon_other_selected)
            }

            // Auto-select corresponding name
            val correspondingNameView = when (iconTag) {
                "work" -> nameWork
                "personal" -> namePersonal
                "finance" -> nameFinance
                "health" -> nameHealth
                "fitness" -> nameFitness
                "learn" -> nameLearn
                "project" -> nameProject
                "shopping" -> nameShopping
                "reminder" -> nameReminder
                "other" -> nameOther
                else -> null
            }

            correspondingNameView?.let { nameView ->
                selectName(nameView, iconTag, false)
            }

            updateConfirmButton()
        }

        // Set click listeners for icons
        allIcons.forEach { iconView ->
            iconView.setOnClickListener {
                val tag = iconView.tag as String
                selectIcon(iconView, tag)
            }
        }

        // Set click listeners for names
        allNames.forEach { nameView ->
            nameView.setOnClickListener {
                val tag = nameView.tag as String
                selectName(nameView, tag, true)
            }
        }

        // Cancel button click listener
        dialogView.findViewById<Button>(R.id.btn_cancel).setOnClickListener {
            dialog.dismiss()
        }

        // Confirm button click listener
        dialogView.findViewById<Button>(R.id.btn_confirm).setOnClickListener {
            if (selectedIcon != null && selectedName != null) {
                // Create category name from selected name
                val categoryName = when (selectedName) {
                    "work" -> "Work"
                    "personal" -> "Personal"
                    "finance" -> "Finance"
                    "health" -> "Health"
                    "fitness" -> "Fitness"
                    "learn" -> "Learn"
                    "project" -> "Project"
                    "shopping" -> "Shopping"
                    "reminder" -> "Reminder"
                    "other" -> "Others"
                    else -> "Others"
                }

                // Get background based on selected name
                val backgroundResource = when (selectedName) {
                    "work" -> R.drawable.category_work_background
                    "personal" -> R.drawable.category_personal_background
                    "finance" -> R.drawable.category_finance_background
                    "health" -> R.drawable.category_health_background
                    "fitness" -> R.drawable.category_fitness_background
                    "learn" -> R.drawable.category_learn_background
                    "project" -> R.drawable.category_project_background
                    "shopping" -> R.drawable.category_shopping_background
                    "reminder" -> R.drawable.category_reminder_background
                    "other" -> R.drawable.category_other_background
                    else -> R.drawable.category_other_background
                }

                // Ensure category exists in database and set it
                ensureCategoryExistsAndSet(categoryName)
                dialog.dismiss()
            }
        }

        // Show the dialog
        dialog.show()
    }

    private fun setCategoryTag(categoryName: String, backgroundResource: Int) {
        tvCategory.text = categoryName
        tvCategory.setTextColor(ContextCompat.getColor(this, R.color.white))
        categoryTag.setBackgroundResource(backgroundResource)

        // Set appropriate icon based on category
        val iconResource = when (categoryName) {
            "Work" -> R.drawable.ic_work
            "Personal" -> R.drawable.ic_personal
            "Finance" -> R.drawable.ic_finance
            "Health" -> R.drawable.ic_health
            "Fitness" -> R.drawable.ic_fitness
            "Learn" -> R.drawable.ic_learn
            "Project" -> R.drawable.ic_project
            "Shopping" -> R.drawable.ic_shopping
            "Reminder" -> R.drawable.ic_reminder
            "Others" -> R.drawable.ic_other
            "Travel" -> R.drawable.ic_calendar
            "Food" -> R.drawable.ic_favorite
            "Entertainment" -> R.drawable.ic_play
            "Home" -> R.drawable.ic_home
            "Social" -> R.drawable.ic_share
            "Goals" -> R.drawable.ic_star_filled
            "Ideas" -> R.drawable.ic_note
            "Music" -> R.drawable.ic_mic
            "Technology" -> R.drawable.ic_settings
            else -> R.drawable.ic_other // Default icon for custom categories
        }

        ivCategoryIcon.setImageResource(iconResource)
        ivCategoryIcon.clearColorFilter()
        categoryTag.visibility = View.VISIBLE
    }

    private fun setDefaultCategoryPlaceholder() {
        tvCategory.text = "Select Category"
        tvCategory.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        categoryTag.setBackgroundResource(R.drawable.category_placeholder_background)
        ivCategoryIcon.setImageResource(R.drawable.ic_category)
        ivCategoryIcon.setColorFilter(ContextCompat.getColor(this, R.color.text_secondary))
        categoryTag.visibility = View.VISIBLE
    }

    private fun clearCategorySelection() {
        setDefaultCategoryPlaceholder()
    }

    private fun showAddCategoryDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_category, null)
        val etCategoryName = dialogView.findViewById<EditText>(R.id.et_category_name)
        val btnCancel = dialogView.findViewById<Button>(R.id.btn_cancel)
        val btnConfirm = dialogView.findViewById<Button>(R.id.btn_confirm)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        // Setup suggestion chips
        setupSuggestionChips(dialogView, etCategoryName)

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirm.setOnClickListener {
            val categoryName = etCategoryName.text.toString().trim()
            if (categoryName.isNotEmpty()) {
                addNewCategoryInAddNote(categoryName)
                dialog.dismiss()
            } else {
                Toast.makeText(this, "Please enter a category name", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }

    private fun setupSuggestionChips(dialogView: View, etCategoryName: EditText) {
        val chipWork = dialogView.findViewById<TextView>(R.id.chip_work)
        val chipPersonal = dialogView.findViewById<TextView>(R.id.chip_personal)
        val chipOthers = dialogView.findViewById<TextView>(R.id.chip_others)

        chipWork.setOnClickListener {
            etCategoryName.setText("Work")
            etCategoryName.setSelection(etCategoryName.text.length)
        }

        chipPersonal.setOnClickListener {
            etCategoryName.setText("Personal")
            etCategoryName.setSelection(etCategoryName.text.length)
        }

        chipOthers.setOnClickListener {
            etCategoryName.setText("Others")
            etCategoryName.setSelection(etCategoryName.text.length)
        }
    }

    private fun showAddNewCategoryDialog() {
        val editText = EditText(this).apply {
            hint = "Enter category name"
            setPadding(32, 32, 32, 32)
            setTextColor(ContextCompat.getColor(this@AddNoteActivity, R.color.text_primary))
            setHintTextColor(ContextCompat.getColor(this@AddNoteActivity, R.color.text_secondary))
        }

        val builder = AlertDialog.Builder(this)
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
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun showCategoryListDialog() {
        // Create a one-time observer for categories
        val observer = object : Observer<List<Category>> {
            override fun onChanged(categories: List<Category>) {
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

    private fun showCategorySelectionDialog(categories: List<Category>) {
        // Sort categories: default categories first, then custom categories alphabetically
        val defaultCategories = listOf("Work", "Personal", "Others")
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

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Select Category")
        builder.setItems(sortedCategories.toTypedArray()) { _, which ->
            if (which == sortedCategories.size - 1) {
                // Last item is "Add New Category"
                showAddNewCategoryDialog()
            } else {
                // Selected category - ensure it exists in database
                val selectedCategory = sortedCategories[which]
                ensureCategoryExistsAndSet(selectedCategory)
            }
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun ensureCategoryExistsAndSet(categoryName: String) {
        // Check if category exists in database
        val currentCategories = categoryViewModel.allCategories.value
        val existingCategory = currentCategories?.find { it.name.equals(categoryName, ignoreCase = true) }

        if (existingCategory != null) {
            // Category exists, just set it
            setCategoryWithBackground(categoryName)
        } else {
            // Category doesn't exist, create it first then set it
            createCategoryAndSet(categoryName)
        }
    }

    private fun createCategoryAndSet(categoryName: String) {
        android.util.Log.d("AddNoteActivity", "Creating category: $categoryName")

        // Add new category to database and set as active
        categoryViewModel.insertCategory(categoryName, setAsActive = true)
        Toast.makeText(this, "Category '$categoryName' added successfully", Toast.LENGTH_SHORT).show()

        // Set the category tag for this note
        setCategoryWithBackground(categoryName)

        android.util.Log.d("AddNoteActivity", "Category created and UI updated: $categoryName")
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
            "Travel" -> R.drawable.category_travel_background
            "Food" -> R.drawable.category_food_background
            "Entertainment" -> R.drawable.category_entertainment_background
            "Home" -> R.drawable.category_home_background
            "Social" -> R.drawable.category_social_background
            "Goals" -> R.drawable.category_goals_background
            "Ideas" -> R.drawable.category_ideas_background
            "Music" -> R.drawable.category_music_background
            "Technology" -> R.drawable.category_technology_background
            else -> R.drawable.category_other_background // Default for custom categories
        }
        setCategoryTag(categoryName, backgroundResource)

        // Set this category as active for MainActivity synchronization
        categoryViewModel.setActiveCategory(categoryName)
    }

    private fun addNewCategoryInAddNote(categoryName: String) {
        // Check if category already exists
        val currentCategories = categoryViewModel.allCategories.value
        val existingCategory = currentCategories?.find { it.name.equals(categoryName, ignoreCase = true) }

        if (existingCategory != null) {
            Toast.makeText(this, "Category '$categoryName' already exists", Toast.LENGTH_SHORT).show()
            // Set existing category as active and update UI
            categoryViewModel.setActiveCategory(categoryName)
            setCategoryWithBackground(categoryName)
        } else {
            // Add new category to database and set as active
            categoryViewModel.insertCategory(categoryName, setAsActive = true)
            Toast.makeText(this, "Category '$categoryName' added successfully", Toast.LENGTH_SHORT).show()

            // Set the category tag for this note
            setCategoryWithBackground(categoryName)
        }
    }

    private fun showNoteOptionsPopup() {
        val popupView = layoutInflater.inflate(R.layout.popup_note_options, null)
        val popupWindow = PopupWindow(
            popupView,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            true
        )

        // Set background and elevation
        popupWindow.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        popupWindow.elevation = 8f

        // Set click listeners for popup options
        setupPopupClickListeners(popupView, popupWindow)

        // Show popup below the more button
        popupWindow.showAsDropDown(btnMore, -200, 0)
    }

    private fun setupPopupClickListeners(popupView: View, popupWindow: PopupWindow) {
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
            handleNoteLock()
        }

        // Add label option
        popupView.findViewById<LinearLayout>(R.id.option_add_label).setOnClickListener {
            popupWindow.dismiss()
            Toast.makeText(this, "Add label feature coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Insert widget option
        popupView.findViewById<LinearLayout>(R.id.option_insert_widget).setOnClickListener {
            popupWindow.dismiss()
            // Open WidgetsActivity to let user add NoteDiary widgets to the home screen
            val intent = Intent(this, com.example.notediary.ui.WidgetsActivity::class.java)
            // Pass current theme to WidgetsActivity
            intent.putExtra("theme_id", currentThemeId)
            startActivity(intent)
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
            toggleBookmarkStatus()
        }

        // Add to archive option
        popupView.findViewById<LinearLayout>(R.id.option_add_archive).setOnClickListener {
            popupWindow.dismiss()
            addToArchive()
        }

        // Remove option
        popupView.findViewById<LinearLayout>(R.id.option_remove).setOnClickListener {
            popupWindow.dismiss()
            showRemoveConfirmation()
        }
    }

    // Helper methods for popup options
    private fun togglePinNote() {
        if (isEditMode && editingNote != null) {
            // Toggle pin status for existing note
            val currentPinStatus = editingNote!!.isPinned
            val newPinStatus = !currentPinStatus

            // Update in database
            noteViewModel.togglePin(editingNote!!)

            // Update local reference
            editingNote = editingNote!!.copy(isPinned = newPinStatus)

            // Show feedback
            val message = if (newPinStatus) "Note pinned" else "Note unpinned"
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

            // Pin status updated
        } else {
            // For new notes, we'll handle pinning when saving
            val currentPinStatus = intent.getBooleanExtra("IS_PINNED", false)
            val newPinStatus = !currentPinStatus
            intent.putExtra("IS_PINNED", newPinStatus)

            val message = if (newPinStatus) "Note will be pinned when saved" else "Pin removed"
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

            // Pin status will be applied when saving
        }
    }

    private fun showReminderDialog() {
        // Check permissions first
        if (!NotificationPermissionHelper.checkAllReminderPermissions(this)) {
            Toast.makeText(this, "Please grant notification and alarm permissions to use reminders", Toast.LENGTH_LONG).show()
            return
        }

        // Check if there's already a reminder set
        if (reminderDateTime != null) {
            // Show options: Edit reminder or Remove reminder
            val options = arrayOf("Edit reminder", "Remove reminder", "Cancel")

            AlertDialog.Builder(this)
                .setTitle("Reminder Options")
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> showDateTimePicker() // Edit reminder
                        1 -> removeReminder() // Remove reminder
                        // 2 is Cancel - do nothing
                    }
                }
                .show()
        } else {
            // No reminder set, show date/time picker directly
            showDateTimePicker()
        }
    }

    private fun showDateTimePicker() {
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

                        setReminder(calendar.time)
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

    private fun setReminder(dateTime: Date) {
        reminderDateTime = dateTime

        // Update the note in database if we're editing an existing note
        if (isEditMode && editingNote != null) {
            val updatedNote = editingNote!!.copy(
                reminderDateTime = reminderDateTime,
                updatedAt = Date()
            )
            noteViewModel.updateNote(updatedNote)
            editingNote = updatedNote

            // Schedule alarm for the updated note
            alarmScheduler.scheduleReminder(updatedNote)
        }

        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
        Toast.makeText(this, "Reminder set for ${dateFormat.format(reminderDateTime!!)}", Toast.LENGTH_LONG).show()

        // Reminder set successfully
    }

    private fun removeReminder() {
        reminderDateTime = null

        // Update the note in database if we're editing an existing note
        if (isEditMode && editingNote != null) {
            // Cancel existing alarm first
            alarmScheduler.cancelReminder(editingNote!!.id)

            val updatedNote = editingNote!!.copy(
                reminderDateTime = null,
                updatedAt = Date()
            )
            noteViewModel.updateNote(updatedNote)
            editingNote = updatedNote
        }

        Toast.makeText(this, "Reminder removed", Toast.LENGTH_SHORT).show()

        // Reminder removed successfully
    }





    private fun handleNoteLock() {
        if (isEditMode && editingNote != null) {
            val note = editingNote!!

            if (com.example.notediary.utils.NoteLockManager.isNoteLocked(note)) {
                // Note is already locked, show options to unlock or change PIN
                showLockedNoteOptions(note)
            } else {
                // Note is not locked, show option to set PIN
                showSetNotePinDialog(note)
            }
        } else {
            // For new notes, we can't lock them until they're saved
            Toast.makeText(this, "Please save the note first before locking it", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showLockedNoteOptions(note: Note) {
        val options = arrayOf("Unlock Note", "Change PIN", "Cancel")

        AlertDialog.Builder(this)
            .setTitle("Note is Locked")
            .setMessage("This note is protected with a PIN")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showUnlockNoteDialog(note)
                    1 -> showChangeNotePinDialog(note)
                    // 2 is cancel, do nothing
                }
            }
            .show()
    }

    private fun showSetNotePinDialog(note: Note) {
        val setPinDialog = com.example.notediary.utils.NotePinDialog(
            context = this,
            mode = com.example.notediary.utils.NotePinDialog.PinDialogMode.SET_PIN,
            onPinEntered = { pin ->
                showConfirmNotePinDialog(note, pin)
            },
            onCancel = {
                // User cancelled
            }
        )
        setPinDialog.show()
    }

    private fun showConfirmNotePinDialog(note: Note, originalPin: String) {
        val confirmDialog = com.example.notediary.utils.NotePinDialog(
            context = this,
            mode = com.example.notediary.utils.NotePinDialog.PinDialogMode.CONFIRM_PIN,
            onPinEntered = { confirmPin ->
                if (originalPin == confirmPin) {
                    // PINs match, lock the note
                    try {
                        val lockedNote = com.example.notediary.utils.NoteLockManager.setNotePin(note, originalPin)
                        noteViewModel.updateNote(lockedNote)
                        editingNote = lockedNote
                        Toast.makeText(this, "Note locked successfully", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(this, "Failed to lock note: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "PINs don't match. Please try again.", Toast.LENGTH_SHORT).show()
                }
            }
        )
        confirmDialog.show()
    }

    private fun showUnlockNoteDialog(note: Note) {
        val unlockDialog = com.example.notediary.utils.NotePinDialog(
            context = this,
            mode = com.example.notediary.utils.NotePinDialog.PinDialogMode.VERIFY_PIN,
            onPinEntered = { pin ->
                if (com.example.notediary.utils.NoteLockManager.verifyNotePin(note, pin)) {
                    // PIN correct, unlock the note
                    val unlockedNote = com.example.notediary.utils.NoteLockManager.removeNotePin(note)
                    noteViewModel.updateNote(unlockedNote)
                    editingNote = unlockedNote
                    Toast.makeText(this, "Note unlocked successfully", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                }
            }
        )
        unlockDialog.show()
    }

    private fun showChangeNotePinDialog(note: Note) {
        // First verify current PIN
        val verifyDialog = com.example.notediary.utils.NotePinDialog(
            context = this,
            mode = com.example.notediary.utils.NotePinDialog.PinDialogMode.VERIFY_PIN,
            onPinEntered = { currentPin ->
                if (com.example.notediary.utils.NoteLockManager.verifyNotePin(note, currentPin)) {
                    // Current PIN correct, now set new PIN
                    showSetNewNotePinDialog(note)
                } else {
                    Toast.makeText(this, "Incorrect current PIN", Toast.LENGTH_SHORT).show()
                }
            }
        )
        verifyDialog.show()
    }

    private fun showSetNewNotePinDialog(note: Note) {
        val setNewPinDialog = com.example.notediary.utils.NotePinDialog(
            context = this,
            mode = com.example.notediary.utils.NotePinDialog.PinDialogMode.CHANGE_PIN,
            onPinEntered = { pin ->
                showConfirmNewNotePinDialog(note, pin)
            }
        )
        setNewPinDialog.show()
    }

    private fun showConfirmNewNotePinDialog(note: Note, newPin: String) {
        val confirmDialog = com.example.notediary.utils.NotePinDialog(
            context = this,
            mode = com.example.notediary.utils.NotePinDialog.PinDialogMode.CONFIRM_PIN,
            onPinEntered = { confirmPin ->
                if (newPin == confirmPin) {
                    // PINs match, update the note
                    try {
                        val updatedNote = com.example.notediary.utils.NoteLockManager.setNotePin(note, newPin)
                        noteViewModel.updateNote(updatedNote)
                        editingNote = updatedNote
                        Toast.makeText(this, "PIN changed successfully", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(this, "Failed to change PIN: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "PINs don't match. Please try again.", Toast.LENGTH_SHORT).show()
                }
            }
        )
        confirmDialog.show()
    }
    private fun showNoteDetailsDialog() {
        val note = editingNote
        if (note != null) {
            val tagNames = if (selectedTags.isNotEmpty()) {
                selectedTags.map { it.name }.sorted().joinToString(", ")
            } else {
                "None"
            }

            val details = buildString {
                appendLine("ID: ${note.id}")
                appendLine("Created: ${DateFormat.format("dd/MM/yyyy HH:mm", note.createdAt)}")
                appendLine("Modified: ${DateFormat.format("dd/MM/yyyy HH:mm", note.updatedAt)}")
                appendLine("Category: ${note.category}")
                appendLine("Title length: ${note.title.length}")
                appendLine("Characters: ${note.content.length}")
                appendLine("Words: ${note.content.split("\\s+".toRegex()).size}")
                appendLine("Tags: $tagNames")
            }

            AlertDialog.Builder(this)
                .setTitle("Note Details")
                .setMessage(details)
                .setPositiveButton("OK", null)
                .show()
        } else {
            Toast.makeText(this, "Save note first to view details", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveAsPDF() {
        // Check if we have storage permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                requestStoragePermissionForPDF()
                return
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                    REQUEST_STORAGE_PERMISSION_PDF)
                return
            }
        }

        // Get note content
        val title = etTitle.text.toString().trim()
        val content = buildNoteContentForPDF()

        if (title.isEmpty() && content.isEmpty()) {
            Toast.makeText(this, "Note is empty. Nothing to export.", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            generatePDF(title, content)
        } catch (e: Exception) {
            Log.e("AddNoteActivity", "Error generating PDF", e)
            Toast.makeText(this, "Error generating PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun requestStoragePermissionForPDF() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:$packageName")
                startActivity(intent)
                Toast.makeText(this, "Please grant storage permission to export PDF", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                val intent = Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                startActivity(intent)
                Toast.makeText(this, "Please grant storage permission to export PDF", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun buildNoteContentForPDF(): String {
        val content = StringBuilder()

        noteComponents.forEach { component ->
            when (component) {
                is NoteComponent.TextComponent -> {
                    if (component.content.isNotEmpty()) {
                        content.appendLine(component.content)
                        content.appendLine() // Add spacing
                    }
                }
                is NoteComponent.ChecklistComponent -> {
                    if (component.items.isNotEmpty()) {
                        content.appendLine("Checklist:")
                        component.items.forEach { item ->
                            content.appendLine("${if (item.isChecked) "☑" else "☐"} ${item.text}")
                        }
                        content.appendLine() // Add spacing
                    }
                }
                is NoteComponent.RecordComponent -> {
                    if (component.audioPath != null) {
                        content.appendLine("🎤 Audio Recording: ${File(component.audioPath!!).name}")
                        content.appendLine() // Add spacing
                    }
                }
                is NoteComponent.DrawingComponent -> {
                    if (component.drawingPath != null) {
                        content.appendLine("🎨 Drawing: ${File(component.drawingPath!!).name}")
                        content.appendLine() // Add spacing
                    }
                }
                is NoteComponent.PictureComponent -> {
                    if (component.imagePath != null) {
                        content.appendLine("📷 Image: ${File(component.imagePath!!).name}")
                        content.appendLine() // Add spacing
                    }
                }

                is NoteComponent.ThemeComponent -> {
                    // Theme component doesn't add to content
                }
            }
        }

        return content.toString().trim()
    }

    private fun generatePDF(title: String, content: String) {
        // Create PDF directory in Downloads
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val pdfDir = File(downloadsDir, "NoteDiary_PDFs")
        if (!pdfDir.exists()) {
            pdfDir.mkdirs()
        }

        // Generate filename
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val filename = if (title.isNotEmpty()) {
            "${title.replace(Regex("[^a-zA-Z0-9\\s]"), "").take(30)}_$timestamp.pdf"
        } else {
            "Note_$timestamp.pdf"
        }

        val pdfFile = File(pdfDir, filename)

        // Create PDF
        val writer = PdfWriter(pdfFile)
        val pdfDocument = PdfDocument(writer)
        val document = Document(pdfDocument)

        try {
            // Set font
            val font = PdfFontFactory.createFont(StandardFonts.HELVETICA)
            val boldFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD)

            // Add title
            if (title.isNotEmpty()) {
                val titleParagraph = Paragraph()
                    .add(Text(title).setFont(boldFont).setFontSize(18f))
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(20f)
                document.add(titleParagraph)
            }

            // Add creation date
            val dateFormat = SimpleDateFormat("MMMM dd, yyyy 'at' HH:mm", Locale.getDefault())
            val dateParagraph = Paragraph()
                .add(Text("Created: ${dateFormat.format(Date())}").setFont(font).setFontSize(10f))
                .setTextAlignment(TextAlignment.RIGHT)
                .setMarginBottom(20f)
            document.add(dateParagraph)

            // Add content
            if (content.isNotEmpty()) {
                val contentParagraph = Paragraph()
                    .add(Text(content).setFont(font).setFontSize(12f))
                    .setMarginBottom(10f)
                document.add(contentParagraph)
            } else {
                val emptyParagraph = Paragraph()
                    .add(Text("(Empty note)").setFont(font).setFontSize(12f).setItalic())
                document.add(emptyParagraph)
            }

            document.close()

            Toast.makeText(this, "PDF saved to: ${pdfFile.absolutePath}", Toast.LENGTH_LONG).show()

            // Optionally open the PDF
            openPDF(pdfFile)

        } catch (e: Exception) {
            document.close()
            throw e
        }
    }

    private fun openPDF(pdfFile: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", pdfFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            }

            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                Toast.makeText(this, "No PDF viewer app found", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e("AddNoteActivity", "Error opening PDF", e)
            Toast.makeText(this, "Error opening PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }



    private fun toggleBookmarkStatus() {
        val currentStatus = btnBookmark.tag as? Boolean ?: false
        val newStatus = !currentStatus

        // Update UI
        btnBookmark.tag = newStatus
        btnBookmark.setImageResource(R.drawable.ic_bookmark)

        // Show feedback
        Toast.makeText(
            this,
            if (newStatus) "Added to favorites" else "Removed from favorites",
            Toast.LENGTH_SHORT
        ).show()

        // If we're in edit mode, update the note immediately
        if (isEditMode && editingNote != null) {
            val updatedNote = editingNote!!.copy(
                isFavorite = newStatus,
                updatedAt = Date()
            )
            noteViewModel.updateNote(updatedNote)
        }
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



    private fun showRemoveConfirmation() {
        AlertDialog.Builder(this)
            .setTitle(R.string.move_to_bin_title)
            .setMessage(R.string.move_to_bin_message)
            .setIcon(R.drawable.ic_delete)
            .setPositiveButton(R.string.move_to_bin) { _, _ ->
                removeNote()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun removeNote() {
        if (isEditMode && editingNote != null) {
            noteViewModel.moveToRecycleBin(editingNote!!.id)
            Toast.makeText(this, R.string.note_moved_to_bin, Toast.LENGTH_SHORT).show()
            finish()
        } else {
            Toast.makeText(this, "Nothing to remove", Toast.LENGTH_SHORT).show()
        }
    }








    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        when (requestCode) {
            REQUEST_DRAW_ACTIVITY -> {
                if (resultCode == RESULT_OK) {
                    val drawingPath = data?.getStringExtra("drawing_path")
                    if (drawingPath != null && currentDrawingComponent != null) {
                        currentDrawingComponent!!.drawingPath = drawingPath
                        componentAdapter.notifyDataSetChanged()
                    }
                }
            }
            REQUEST_IMAGE_CAPTURE -> {
                if (resultCode == RESULT_OK && currentPictureComponent != null) {
                    currentPictureComponent!!.imagePath = currentPhotoPath
                    componentAdapter.notifyDataSetChanged()
                    // Image will be displayed in RecyclerView item, no need for preview
                }
            }
            REQUEST_IMAGE_GALLERY -> {
                Log.d("AddNoteActivity", "Gallery result: resultCode=$resultCode, data=$data")
                if (resultCode == RESULT_OK && data != null && currentPictureComponent != null) {
                    val selectedImageUri = data.data
                    Log.d("AddNoteActivity", "Selected image URI: $selectedImageUri")
                    selectedImageUri?.let { uri ->
                        val imagePath = copyImageToInternalStorage(uri)
                        if (imagePath != null) {
                            currentPictureComponent!!.imagePath = imagePath
                            componentAdapter.notifyDataSetChanged()
                            // Image will be displayed in RecyclerView item, no need for preview
                            Toast.makeText(this, "Image added successfully", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this, "Failed to add image", Toast.LENGTH_SHORT).show()
                        }
                    } ?: run {
                        Toast.makeText(this, "No image selected", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Log.w("AddNoteActivity", "Gallery selection failed or cancelled")
                    if (resultCode != RESULT_CANCELED) {
                        Toast.makeText(this, "Failed to select image", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun updateImagePreview(imagePath: String?) {
        // Remove the preview image display - images should only show in RecyclerView
        // Keep the method for backward compatibility but don't show preview
        // No action needed - images are handled by RecyclerView items
    }





    private fun showPictureOptionsDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_picture_options, null)
        val dialog = AlertDialog.Builder(this)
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
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(permission), REQUEST_STORAGE_PERMISSION)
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
                // Ensure the camera app has permission to read/write the FileProvider URI
                takePictureIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                takePictureIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                // Some camera apps require ClipData
                takePictureIntent.clipData = android.content.ClipData.newUri(contentResolver, "Image", photoURI)
                // Proactively grant URI permissions to all potential handlers
                val resInfoList = packageManager.queryIntentActivities(takePictureIntent, PackageManager.MATCH_DEFAULT_ONLY)
                for (resolveInfo in resInfoList) {
                    grantUriPermission(
                        resolveInfo.activityInfo.packageName,
                        photoURI,
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE)
            }
        } else {
            Toast.makeText(this, "No camera app available", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openGallery() {
        try {
            // Try ACTION_OPEN_DOCUMENT first (modern approach)
            val openDocumentIntent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/jpeg", "image/png", "image/jpg"))
                // Grant temporary read access and allow persistable permission on result
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }

            if (openDocumentIntent.resolveActivity(packageManager) != null) {
                Log.d("AddNoteActivity", "Using ACTION_OPEN_DOCUMENT")
                startActivityForResult(openDocumentIntent, REQUEST_IMAGE_GALLERY)
                return
            }

            // Fallback to ACTION_PICK
            val pickIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                type = "image/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            if (pickIntent.resolveActivity(packageManager) != null) {
                Log.d("AddNoteActivity", "Using ACTION_PICK")
                startActivityForResult(pickIntent, REQUEST_IMAGE_GALLERY)
                return
            }

            // Final fallback to ACTION_GET_CONTENT
            val getContentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            if (getContentIntent.resolveActivity(packageManager) != null) {
                Log.d("AddNoteActivity", "Using ACTION_GET_CONTENT")
                startActivityForResult(getContentIntent, REQUEST_IMAGE_GALLERY)
            } else {
                Toast.makeText(this, "No gallery app available", Toast.LENGTH_SHORT).show()
            }

        } catch (e: Exception) {
            Log.e("AddNoteActivity", "Error opening gallery", e)
            Toast.makeText(this, "Error opening gallery: ${e.message}", Toast.LENGTH_SHORT).show()
        }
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
            // Take persistent permission for the URI (for ACTION_OPEN_DOCUMENT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: SecurityException) {
                    // Permission might not be available, continue anyway
                    Log.w("AddNoteActivity", "Could not take persistent permission: ${e.message}")
                }
            }

            val inputStream = contentResolver.openInputStream(uri)
            if (inputStream == null) {
                Toast.makeText(this, "Cannot access selected image", Toast.LENGTH_SHORT).show()
                return null
            }

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = File(filesDir, "images")
            if (!storageDir.exists()) {
                storageDir.mkdirs()
            }

            val file = File(storageDir, "IMG_${timeStamp}.jpg")
            val outputStream = FileOutputStream(file)

            inputStream.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }

            Log.d("AddNoteActivity", "Image copied successfully to: ${file.absolutePath}")
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("AddNoteActivity", "Error copying image", e)
            Toast.makeText(this, "Error copying image: ${e.message}", Toast.LENGTH_SHORT).show()
            null
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener { finish() }
        btnUndo.setOnClickListener { performUndo() }
        btnRedo.setOnClickListener { performRedo() }
        btnSaveToolbar.setOnClickListener { saveNote() }
        btnMore.setOnClickListener { showNoteOptionsPopup() }
        btnRemoveCategory.setOnClickListener {
            clearCategorySelection()
        }
        categoryTag.setOnClickListener {
            showCategorySelectionDialog()
        }
        btnBookmark.setOnClickListener {
            showCategorySelectionDialog()
        }
        fabActions.setOnClickListener { showAddNoteOptionsDialog() }

        // Tags click listeners
        btnAddTag.setOnClickListener { showTagSelectionDialog() }

        // Tags hint click listener - allow clicking hint to add tags when no tags are selected
        findViewById<TextView>(R.id.tv_tags_hint).setOnClickListener {
            showTagSelectionDialog()
        }
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
        categoryViewModel = ViewModelProvider(this)[CategoryViewModel::class.java]
        tagViewModel = ViewModelProvider(this)[TagViewModel::class.java]

        // Categories will be loaded when needed in showCategoryListDialog()
        // No need for permanent observer here to avoid multi-subscription
    }

    private fun setupRecyclerView() {
        componentAdapter = NoteComponentAdapter(
            onComponentChanged = { component ->
                // Component content changed - save state for undo/redo
                saveState()
            },
            onComponentDeleted = { component ->
                noteComponents.remove(component)
                componentAdapter.submitList(noteComponents.toList())
                saveState()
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

        // Save initial state for undo/redo
        saveState()
        updateUndoRedoButtons()
    }

    private fun checkEditMode() {
        val noteId = intent.getLongExtra(EXTRA_NOTE_ID, -1L)
        if (noteId != -1L) {
            isEditMode = true
            // Update toolbar title
            supportActionBar?.title = getString(R.string.edit_note_title)

            // Load note data
            noteViewModel.getNoteById(noteId).observe(this) { note ->
                note?.let {
                    editingNote = it
                    populateNoteData(it)
                }
            }
        } else {
            isEditMode = false
            supportActionBar?.title = getString(R.string.add_note_title)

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
        if (note.category.isNullOrEmpty()) {
            setDefaultCategoryPlaceholder()
        } else {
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
                "Travel" -> R.drawable.category_travel_background
                "Food" -> R.drawable.category_food_background
                "Entertainment" -> R.drawable.category_entertainment_background
                "Home" -> R.drawable.category_home_background
                "Social" -> R.drawable.category_social_background
                "Goals" -> R.drawable.category_goals_background
                "Ideas" -> R.drawable.category_ideas_background
                "Music" -> R.drawable.category_music_background
                "Technology" -> R.drawable.category_technology_background
                else -> R.drawable.category_other_background
            }
            setCategoryTag(note.category, backgroundResource)
        }

        // Set favorite status
        btnBookmark.tag = note.isFavorite
        btnBookmark.setImageResource(R.drawable.ic_bookmark)

        // Set pin status
        intent.putExtra("IS_PINNED", note.isPinned)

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

        // Save initial state for undo/redo after loading existing note
        saveState()
        updateUndoRedoButtons()

        // Images will be displayed in RecyclerView items, no need for preview
        // Backward compatibility is handled by RecyclerView adapter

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
            "Travel" -> R.drawable.category_travel_background
            "Food" -> R.drawable.category_food_background
            "Entertainment" -> R.drawable.category_entertainment_background
            "Home" -> R.drawable.category_home_background
            "Social" -> R.drawable.category_social_background
            "Goals" -> R.drawable.category_goals_background
            "Ideas" -> R.drawable.category_ideas_background
            "Music" -> R.drawable.category_music_background
            "Technology" -> R.drawable.category_technology_background
            else -> R.drawable.category_work_background
        }
        categoryTag.setBackgroundResource(backgroundResource)
    }







    private fun saveNote() {
        val title = etTitle.text.toString().trim()
        val categoryText = tvCategory.text.toString()
        val category = if (categoryText == "Select Category") "Others" else categoryText
        val isFavorite = btnBookmark.tag as? Boolean ?: false
        val isPinned = intent.getBooleanExtra("IS_PINNED", false)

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

            // Handle alarm scheduling for updated note
            if (reminderDateTime != null) {
                Log.d("AddNote", "📅 Scheduling alarm for updated note: ${updatedNote.title}, reminder: $reminderDateTime")
                // Cancel existing alarm first, then schedule new one
                alarmScheduler.cancelReminder(updatedNote.id)
                alarmScheduler.scheduleReminder(updatedNote)
                Log.d("AddNote", "✅ Alarm rescheduled for updated note: ${updatedNote.title}")
            } else {
                Log.d("AddNote", "🚫 Canceling alarm for updated note: ${updatedNote.title}")
                // Cancel existing alarm if reminder was removed
                alarmScheduler.cancelReminder(updatedNote.id)
            }

            Toast.makeText(this, "Note updated successfully!", Toast.LENGTH_SHORT).show()
        } else {
            // Create new note
            lifecycleScope.launch {
                val noteId = noteViewModel.insertNoteAndGetId(
                    title = title,
                    content = content,
                    category = category,
                    isFavorite = isFavorite,
                    isPinned = isPinned,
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

                // Schedule alarm if reminder is set - do this AFTER note is saved
                if (reminderDateTime != null) {
                    Log.d("AddNote", "📅 Scheduling alarm for new note with reminder: $reminderDateTime")

                    // Wait a bit to ensure note is saved to database
                    lifecycleScope.launch {
                        try {
                            // Small delay to ensure database write is complete
                            kotlinx.coroutines.delay(200)

                            // Get the actual saved note from database
                            val savedNote = noteViewModel.getNoteByIdSync(noteId)
                            if (savedNote != null && savedNote.reminderDateTime != null) {
                                Log.d("AddNote", "📝 Found saved note: ${savedNote.title}, reminder: ${savedNote.reminderDateTime}")
                                alarmScheduler.scheduleReminder(savedNote)
                                Log.d("AddNote", "✅ Alarm scheduled for saved note: ${savedNote.title}")

                                runOnUiThread {
                                    val dateFormat = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                                    Toast.makeText(this@AddNoteActivity,
                                        "⏰ Reminder set for ${dateFormat.format(savedNote.reminderDateTime!!)}",
                                        Toast.LENGTH_LONG).show()
                                }
                            } else {
                                Log.w("AddNote", "❌ Could not find saved note or reminder is null")
                                Log.w("AddNote", "Note found: ${savedNote != null}, reminder: ${savedNote?.reminderDateTime}")
                            }
                        } catch (e: Exception) {
                            Log.e("AddNote", "❌ Error scheduling alarm for new note", e)
                        }
                    }
                }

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
            REQUEST_STORAGE_PERMISSION_PDF -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    saveAsPDF()
                } else {
                    Toast.makeText(this, "Storage permission denied. Cannot export PDF.", Toast.LENGTH_SHORT).show()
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
                "Others" -> R.drawable.category_other_background
                "Travel" -> R.drawable.category_travel_background
                "Food" -> R.drawable.category_food_background
                "Entertainment" -> R.drawable.category_entertainment_background
                "Home" -> R.drawable.category_home_background
                "Social" -> R.drawable.category_social_background
                "Goals" -> R.drawable.category_goals_background
                "Ideas" -> R.drawable.category_ideas_background
                "Music" -> R.drawable.category_music_background
                "Technology" -> R.drawable.category_technology_background
                else -> R.drawable.category_other_background
            }

            setCategoryTag(presetCategory, backgroundResource)

            // Show toast to inform user
            Toast.makeText(this, "Category set to: $presetCategory", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    // Tags related methods
    private fun showTagSelectionDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_tag_selection_simple, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val etTagSearch = dialogView.findViewById<EditText>(R.id.et_tag_search)
        val tvTagError = dialogView.findViewById<TextView>(R.id.tv_tag_error)
        val btnAddNewTag = dialogView.findViewById<MaterialButton>(R.id.btn_add_new_tag)
        val llTagPreview = dialogView.findViewById<LinearLayout>(R.id.ll_tag_preview)
        val tvTagPreview = dialogView.findViewById<TextView>(R.id.tv_tag_preview)
        val rvAvailableTags = dialogView.findViewById<RecyclerView>(R.id.rv_available_tags)
        val selectedTagsRecyclerView = dialogView.findViewById<RecyclerView>(R.id.selected_tags_recycler_view)
        val tvSelectedCount = dialogView.findViewById<TextView>(R.id.tv_selected_count)
        val btnCancel = dialogView.findViewById<Button>(R.id.btn_cancel)
        val btnConfirm = dialogView.findViewById<Button>(R.id.btn_confirm)

        // Setup RecyclerView for available tags
        val selectedTagIds = selectedTags.map { it.id }.toMutableSet()
        lateinit var tagAdapter: TagSelectionAdapter

        tagAdapter = TagSelectionAdapter(
            emptyList(),
            selectedTagIds,
            { tag, isSelected ->
                updateSelectedTagsInDialog(selectedTagsRecyclerView, tag, isSelected, tvSelectedCount, selectedTagIds, tagAdapter)
            },
            { selectedTagIds.size < 3 }, // Can select more tags if less than 3 are selected
            { // onMaxLimitReached callback
                Toast.makeText(this, "Mỗi note chỉ được chọn tối đa 3 tags!", Toast.LENGTH_SHORT).show()
            }
        )

        rvAvailableTags.layoutManager = LinearLayoutManager(this)
        rvAvailableTags.adapter = tagAdapter

        // Setup selected tags RecyclerView
        val selectedTagsAdapter = TagsAdapter(showRemoveButton = true)
        selectedTagsAdapter.onTagRemove = { tag ->
            selectedTagIds.remove(tag.id)
            tagAdapter.updateSelectedTags(selectedTagIds)
            selectedTagsAdapter.removeTag(tag)
            updateSelectedTagsCounter(tvSelectedCount, selectedTagIds.size)
        }
        selectedTagsRecyclerView.adapter = selectedTagsAdapter
        selectedTagsRecyclerView.layoutManager = FlowLayoutManager()

        // Observe all tags
        tagViewModel.allTags.observe(this) { tags ->
            tagAdapter.updateTags(tags)
        }

        // Initialize selected tags display
        updateSelectedTagsDisplay(selectedTagsAdapter)

        // Add existing selected tags to the display
        selectedTags.forEach { tag ->
            selectedTagsAdapter.addTag(tag)
        }

        // Update counter after adding all tags
        updateSelectedTagsCounter(tvSelectedCount, selectedTagIds.size)

        // Setup text watcher for real-time validation and preview
        etTagSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val tagName = s.toString().trim()
                validateAndPreviewTag(tagName, tvTagError, btnAddNewTag, llTagPreview, tvTagPreview, tagAdapter, selectedTagIds)
            }
        })

        // Handle Enter key press
        etTagSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                if (btnAddNewTag.isEnabled) {
                    createNewTag(etTagSearch, tvTagError, btnAddNewTag, llTagPreview, tvTagPreview, tagAdapter)
                }
                true
            } else {
                false
            }
        }

        // Add new tag button
        btnAddNewTag.setOnClickListener {
            createNewTag(etTagSearch, tvTagError, btnAddNewTag, llTagPreview, tvTagPreview, tagAdapter)
        }

        // Cancel button
        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        // Confirm button (Xong)
        btnConfirm.setOnClickListener {
            // Show loading state
            btnConfirm.isEnabled = false
            btnConfirm.text = "Đang lưu..."

            // Update selected tags from dialog
            selectedTags.clear()
            selectedTagIds.forEach { tagId ->
                tagViewModel.allTags.value?.find { it.id == tagId }?.let { tag ->
                    selectedTags.add(tag)
                }
            }
            updateTagsDisplay()

            // Show success feedback
            Toast.makeText(this, "Đã cập nhật ${selectedTags.size} tags!", Toast.LENGTH_SHORT).show()

            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateSelectedTagsInDialog(
        selectedTagsRecyclerView: RecyclerView,
        tag: Tag,
        isSelected: Boolean,
        tvSelectedCount: TextView,
        selectedTagIds: MutableSet<Long>,
        tagAdapter: TagSelectionAdapter
    ) {
        val adapter = selectedTagsRecyclerView.adapter as TagsAdapter

        // Update the selected tags display adapter
        if (isSelected) {
            adapter.addTag(tag)
        } else {
            adapter.removeTag(tag)
        }

        // Update counter with actual selectedTagIds size
        // Note: selectedTagIds is already updated in TagSelectionAdapter
        updateSelectedTagsCounter(tvSelectedCount, selectedTagIds.size)

        // Refresh the available tags adapter to update enabled/disabled state of checkboxes
        tagAdapter.notifyDataSetChanged()
    }

    private fun updateSelectedTagsDisplay(adapter: TagsAdapter) {
        adapter.updateTags(selectedTags)
    }

    private fun addTagToContainer(
        container: FlexboxLayout,
        tag: Tag,
        showRemoveButton: Boolean = false
    ) {
        val tagView = layoutInflater.inflate(R.layout.item_tag, container, false)
        val tvTagName = tagView.findViewById<TextView>(R.id.tv_tag_name)
        val btnRemoveTag = tagView.findViewById<ImageButton>(R.id.btn_remove_tag)
        val tagContainer = tagView.findViewById<LinearLayout>(R.id.tag_container)

        // Add # prefix to tag name for hashtag style
        tvTagName.text = "#${tag.name}"

        // Use simple hashtag background (already set in layout file)

        if (showRemoveButton) {
            btnRemoveTag.visibility = View.VISIBLE
            btnRemoveTag.setOnClickListener {
                removeTagFromFlexboxContainer(container, tag)
                updateTagsHintVisibility()
            }
        }

        tagView.tag = tag.id
        container.addView(tagView)

        // Add subtle animation
        tagView.alpha = 0f
        tagView.scaleX = 0.8f
        tagView.scaleY = 0.8f
        tagView.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(200)
            .setInterpolator(OvershootInterpolator())
            .start()
    }



    private fun removeTagFromContainer(tag: Tag) {
        selectedTags.remove(tag)
        tagsAdapter.removeTag(tag)
    }

    private fun removeTagFromFlexboxContainer(container: FlexboxLayout, tag: Tag) {
        for (i in 0 until container.childCount) {
            val child = container.getChildAt(i)
            if (child.tag == tag.id) {
                container.removeView(child)
                break
            }
        }
    }

    private fun updateTagsDisplay() {
        tagsAdapter.updateTags(selectedTags)
        updateTagsHintVisibility()
    }

    private fun updateTagsHintVisibility() {
        val hintTextView = findViewById<TextView>(R.id.tv_tags_hint)
        val tagsRecyclerView = findViewById<RecyclerView>(R.id.tags_recycler_view)

        if (selectedTags.isEmpty()) {
            // Show hint, hide RecyclerView
            hintTextView.visibility = View.VISIBLE
            tagsRecyclerView.visibility = View.GONE
            hintTextView.alpha = 0f
            hintTextView.animate()
                .alpha(1f)
                .setDuration(200)
                .start()
        } else {
            // Hide hint, show RecyclerView
            hintTextView.animate()
                .alpha(0f)
                .setDuration(200)
                .withEndAction {
                    hintTextView.visibility = View.GONE
                    tagsRecyclerView.visibility = View.VISIBLE
                    tagsRecyclerView.alpha = 0f
                    tagsRecyclerView.animate()
                        .alpha(1f)
                        .setDuration(200)
                        .start()
                }
                .start()
        }
    }

    private fun validateAndPreviewTag(
        tagName: String,
        tvTagError: TextView,
        btnAddNewTag: MaterialButton,
        llTagPreview: LinearLayout,
        tvTagPreview: TextView,
        tagAdapter: TagSelectionAdapter,
        selectedTagIds: MutableSet<Long>
    ) {
        // Clear previous errors
        tvTagError.visibility = View.GONE

        when {
            tagName.isEmpty() -> {
                btnAddNewTag.isEnabled = false
                llTagPreview.visibility = View.GONE
            }
            selectedTagIds.size >= 3 -> {
                tvTagError.text = "Mỗi note chỉ được chọn tối đa 3 tags. Hãy bỏ chọn một tag trước khi tạo tag mới."
                tvTagError.visibility = View.VISIBLE
                btnAddNewTag.isEnabled = false
                llTagPreview.visibility = View.GONE
            }
            tagName.length < 2 -> {
                tvTagError.text = "Tag name must be at least 2 characters"
                tvTagError.visibility = View.VISIBLE
                btnAddNewTag.isEnabled = false
                llTagPreview.visibility = View.GONE
            }
            tagName.length > 20 -> {
                tvTagError.text = "Tag name must be less than 20 characters"
                tvTagError.visibility = View.VISIBLE
                btnAddNewTag.isEnabled = false
                llTagPreview.visibility = View.GONE
            }
            tagExists(tagName, tagAdapter) -> {
                tvTagError.text = "Tag already exists"
                tvTagError.visibility = View.VISIBLE
                btnAddNewTag.isEnabled = false
                llTagPreview.visibility = View.GONE
            }
            else -> {
                btnAddNewTag.isEnabled = true
                showTagPreview(tagName, llTagPreview, tvTagPreview)
            }
        }
    }

    private fun tagExists(tagName: String, tagAdapter: TagSelectionAdapter): Boolean {
        return tagViewModel.allTags.value?.any {
            it.name.equals(tagName, ignoreCase = true)
        } ?: false
    }

    private fun showTagPreview(tagName: String, llTagPreview: LinearLayout, tvTagPreview: TextView) {
        // Add # prefix for hashtag style
        tvTagPreview.text = "#$tagName"
        llTagPreview.visibility = View.VISIBLE

        // Add subtle animation
        llTagPreview.alpha = 0f
        llTagPreview.scaleX = 0.8f
        llTagPreview.scaleY = 0.8f
        llTagPreview.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(200)
            .setInterpolator(OvershootInterpolator())
            .start()
    }

    private fun createNewTag(
        etTagSearch: EditText,
        tvTagError: TextView,
        btnAddNewTag: MaterialButton,
        llTagPreview: LinearLayout,
        tvTagPreview: TextView,
        tagAdapter: TagSelectionAdapter
    ) {
        val tagName = etTagSearch.text.toString().trim()

        if (tagName.isNotEmpty() && btnAddNewTag.isEnabled) {
            showConfirmAddTagDialog(tagName) { confirmed ->
                if (confirmed) {
                    // Show loading state
                    btnAddNewTag.isEnabled = false
                    btnAddNewTag.text = "Creating..."

                    // Create tag
                    tagViewModel.insertTag(tagName)

                    // Clear input and reset UI
                    etTagSearch.text?.clear()
                    llTagPreview.visibility = View.GONE
                    tvTagError.visibility = View.GONE

                    // Reset button state after a short delay to allow tag creation
                    Handler(Looper.getMainLooper()).postDelayed({
                        btnAddNewTag.text = "Tạo"
                        btnAddNewTag.isEnabled = false
                    }, 500)

                    // Show success feedback
                    Toast.makeText(this, "Tag '$tagName' đã được tạo thành công!", Toast.LENGTH_SHORT).show()

                    // Hide keyboard
                    val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.hideSoftInputFromWindow(etTagSearch.windowToken, 0)
                }
            }
        }
    }

    private fun showConfirmAddTagDialog(tagName: String, onResult: (Boolean) -> Unit) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_confirm_add_tag, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setCancelable(true)
            .create()

        val tvTagNameConfirm = dialogView.findViewById<TextView>(R.id.tv_tag_name_confirm)
        val btnCancelConfirm = dialogView.findViewById<MaterialButton>(R.id.btn_cancel_confirm)
        val btnCreateConfirm = dialogView.findViewById<MaterialButton>(R.id.btn_create_confirm)

        // Add # prefix for hashtag style
        tvTagNameConfirm.text = "#$tagName"

        btnCancelConfirm.setOnClickListener {
            dialog.dismiss()
            onResult(false)
        }

        btnCreateConfirm.setOnClickListener {
            dialog.dismiss()
            onResult(true)
        }

        dialog.show()
    }

    private fun updateSelectedTagsCounter(tvSelectedCount: TextView, count: Int) {
        tvSelectedCount.text = "$count/3"

        // Add animation for counter update
        tvSelectedCount.animate()
            .scaleX(1.2f)
            .scaleY(1.2f)
            .setDuration(100)
            .withEndAction {
                tvSelectedCount.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .start()
            }
            .start()

        // Update background color based on count
        val backgroundResource = when {
            count >= 3 -> R.drawable.circle_button_background_red // Red when at limit
            count > 0 -> R.drawable.circle_background_green // Green when has tags
            else -> R.drawable.circle_background_green // Green but with 0
        }
        tvSelectedCount.setBackgroundResource(backgroundResource)

        // Update visibility
        tvSelectedCount.visibility = View.VISIBLE
    }

    // Undo/Redo functionality
    private fun saveState() {
        // Create a deep copy of current components
        val currentState = noteComponents.map { component ->
            when (component) {
                is NoteComponent.TextComponent -> component.copy()
                is NoteComponent.ChecklistComponent -> component.copy(
                    items = component.items.map { it.copy() }.toMutableList()
                )
                is NoteComponent.RecordComponent -> component.copy()
                is NoteComponent.DrawingComponent -> component.copy()
                is NoteComponent.PictureComponent -> component.copy()

                is NoteComponent.ThemeComponent -> component.copy()
            }
        }

        // Add to undo stack
        undoStack.add(currentState)

        // Clear redo stack when new action is performed
        redoStack.clear()

        // Limit history size to prevent memory issues
        if (undoStack.size > maxHistorySize) {
            undoStack.removeAt(0)
        }

        updateUndoRedoButtons()
    }

    private fun performUndo() {
        if (undoStack.size > 1) { // Keep at least one state (initial state)
            // Move current state to redo stack
            val currentState = undoStack.removeAt(undoStack.size - 1)
            redoStack.add(currentState)

            // Restore previous state
            val previousState = undoStack.last()
            restoreState(previousState)

            updateUndoRedoButtons()
        }
    }

    private fun performRedo() {
        if (redoStack.isNotEmpty()) {
            // Get state from redo stack
            val nextState = redoStack.removeAt(redoStack.size - 1)

            // Add current state to undo stack
            undoStack.add(nextState)

            // Restore next state
            restoreState(nextState)

            updateUndoRedoButtons()
        }
    }

    private fun restoreState(state: List<NoteComponent>) {
        noteComponents.clear()
        noteComponents.addAll(state)
        componentAdapter.submitList(noteComponents.toList())
    }

    private fun updateUndoRedoButtons() {
        val canUndo = undoStack.size > 1
        val canRedo = redoStack.isNotEmpty()

        btnUndo.isEnabled = canUndo
        btnRedo.isEnabled = canRedo
        btnUndo.alpha = if (canUndo) 1.0f else 0.5f
        btnRedo.alpha = if (canRedo) 1.0f else 0.5f
    }

}
