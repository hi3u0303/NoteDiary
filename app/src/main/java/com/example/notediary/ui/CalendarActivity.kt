package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import com.example.notediary.base.BaseActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.AddNoteActivity
import com.example.notediary.R
import com.example.notediary.adapter.CalendarAdapter
import com.example.notediary.data.CalendarDay
import com.example.notediary.data.Note
import com.example.notediary.data.Priority
import com.example.notediary.adapter.NoteAdapter
import com.example.notediary.adapter.OnTagsLoadListener
import com.example.notediary.utils.CalendarHelper
import com.example.notediary.utils.RandomTestDataGenerator
import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.TagViewModel
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

class CalendarActivity : BaseActivity(), OnTagsLoadListener {

    private lateinit var rvCalendar: RecyclerView
    private lateinit var recyclerViewNotes: RecyclerView
    private lateinit var emptyStateLayout: android.widget.LinearLayout
    private lateinit var monthYearText: TextView
    private lateinit var buttonPrevMonth: ImageButton
    private lateinit var buttonNextMonth: ImageButton
    private lateinit var btnBack: ImageButton
    private lateinit var btnMenu: ImageButton
    private lateinit var fabAddNote: FloatingActionButton
    private lateinit var noteViewModel: NoteViewModel
    private var tagViewModel: TagViewModel? = null
    private lateinit var noteAdapter: NoteAdapter
    private lateinit var calendarAdapter: CalendarAdapter

    private var selectedDate: Long = System.currentTimeMillis()
    private val calendar = Calendar.getInstance()
    private var currentYear: Int = calendar.get(Calendar.YEAR)
    private var currentMonth: Int = calendar.get(Calendar.MONTH)
    private var allNotes: List<Note> = emptyList()
    private var reminderNotes: List<Note> = emptyList()
    private var selectedNote: Note? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)
        // Edge-to-edge with light icons (same as MainActivity)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)

        initViews()
        setupViewModel()
        setupHeader()
        setupCalendar()
        setupRecyclerView()
        setupFab()
        setupMonthNavigation()
        observeNotes()
        setupEmptyState()
        updateMonthYear()
        updateCalendar()
    }
    
    private fun initViews() {
        rvCalendar = findViewById(R.id.rv_calendar) ?: throw IllegalStateException("Calendar RecyclerView not found")
        recyclerViewNotes = findViewById(R.id.recyclerViewNotes) ?: throw IllegalStateException("RecyclerView not found")
        emptyStateLayout = findViewById(R.id.emptyStateLayout) ?: throw IllegalStateException("EmptyStateLayout not found")
        monthYearText = findViewById(R.id.monthYearText) ?: throw IllegalStateException("MonthYearText not found")
        buttonPrevMonth = findViewById(R.id.buttonPrevMonth) ?: throw IllegalStateException("ButtonPrevMonth not found")
        buttonNextMonth = findViewById(R.id.buttonNextMonth) ?: throw IllegalStateException("ButtonNextMonth not found")
        btnBack = findViewById(R.id.btn_back) ?: throw IllegalStateException("Back button not found")
        btnMenu = findViewById(R.id.btn_menu) ?: throw IllegalStateException("Menu button not found")
        fabAddNote = findViewById(R.id.fabAddNote) ?: throw IllegalStateException("FAB not found")

        // Apply status bar margin to the custom header
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(findViewById(R.id.header_layout))
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
    }
    
    private fun setupHeader() {
        btnBack.setOnClickListener {
            finish()
        }

        btnMenu.setOnClickListener {
            showPopupMenu(it)
        }
    }

    private fun setupCalendar() {
        try {
            // Setup calendar adapter
            calendarAdapter = CalendarAdapter(
                onDayClick = { calendarDay ->
                    selectedDate = calendarDay.getDateInMillis()
                    // Find and select the clicked day
                    val position = calendarAdapter.calendarDays.indexOfFirst {
                        it.getDateInMillis() == selectedDate
                    }
                    if (position != -1) {
                        calendarAdapter.selectDay(position)
                    }
                    loadNotesForDate(selectedDate)
                },
                onDayLongClick = { calendarDay ->
                    // Long click to add note for this day
                    selectedDate = calendarDay.getDateInMillis()
                    val intent = Intent(this, AddNoteActivity::class.java)
                    intent.putExtra("SELECTED_DATE", selectedDate)
                    startActivity(intent)
                }
            )

            // Setup RecyclerView with GridLayoutManager (7 columns for days of week)
            rvCalendar.layoutManager = GridLayoutManager(this, 7)
            rvCalendar.adapter = calendarAdapter

            // Set initial date
            calendar.timeInMillis = selectedDate
            currentYear = calendar.get(Calendar.YEAR)
            currentMonth = calendar.get(Calendar.MONTH)

        } catch (e: Exception) {
            Log.e("CalendarActivity", "Error setting up calendar: ${e.message}")
        }
    }

    private fun setupRecyclerView() {
        try {
            noteAdapter = NoteAdapter(
                onNoteClick = { note ->
                    val intent = Intent(this, AddNoteActivity::class.java)
                    intent.putExtra(AddNoteActivity.EXTRA_NOTE_ID, note.id)
                    startActivity(intent)
                },
                onFavoriteClick = { note -> noteViewModel.toggleFavorite(note) },
                onNoteLongClick = { note ->
                    selectedNote = note
                    showPopupMenu(btnMenu)
                },
                tagViewModel = tagViewModel,
                onTagsLoadListener = this,
                coroutineScope = lifecycleScope
            )
            recyclerViewNotes.apply {
                adapter = noteAdapter
                layoutManager = LinearLayoutManager(this@CalendarActivity)
            }
        } catch (e: Exception) {
            Log.e("CalendarActivity", "Error setting up RecyclerView: ${e.message}")
        }
    }
    
    private fun setupFab() {
        try {
            fabAddNote.setOnClickListener {
                val intent = Intent(this, AddNoteActivity::class.java)
                // Pass the selected date so the note will be created for this date
                intent.putExtra("SELECTED_DATE", selectedDate)
                startActivity(intent)
            }
        } catch (e: Exception) {
            Log.e("CalendarActivity", "Error setting up FAB: ${e.message}")
        }
    }
    
    private fun setupMonthNavigation() {
        try {
            buttonPrevMonth.setOnClickListener {
                currentMonth--
                if (currentMonth < 0) {
                    currentMonth = 11
                    currentYear--
                }
                updateMonthYear()
                updateCalendar()
            }

            buttonNextMonth.setOnClickListener {
                currentMonth++
                if (currentMonth > 11) {
                    currentMonth = 0
                    currentYear++
                }
                updateMonthYear()
                updateCalendar()
            }
        } catch (e: Exception) {
            Log.e("CalendarActivity", "Error setting up month navigation: ${e.message}")
        }
    }
    
    private fun observeNotes() {
        noteViewModel.allNotes.observe(this) { notes ->
            allNotes = notes
            updateCalendar()
            loadNotesForDate(selectedDate)
            // Update empty state based on whether there are any notes at all
            updateGlobalEmptyState(notes.isEmpty())
        }

        // Observe reminder notes for calendar indicators
        noteViewModel.getNotesWithReminders().observe(this) { reminders ->
            reminderNotes = reminders
            updateCalendar()
        }
    }

    private fun loadNotesForSelectedDate() {
        noteViewModel.allNotes.value?.let { allNotes ->
            val notesForDate = filterNotesForDate(allNotes, selectedDate)
            Log.d("CalendarActivity", "Selected date: ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate)}")
            Log.d("CalendarActivity", "Total notes: ${allNotes.size}, Filtered notes: ${notesForDate.size}")
            noteAdapter.submitList(notesForDate)
            // Don't show empty state for date-specific filtering
            // Empty state is only shown when no reminders exist globally
        }
    }
    
    private fun filterNotesForDate(notes: List<Note>, date: Long): List<Note> {
        val targetCalendar = Calendar.getInstance()
        targetCalendar.timeInMillis = date

        // Set to start of day (00:00:00)
        targetCalendar.set(Calendar.HOUR_OF_DAY, 0)
        targetCalendar.set(Calendar.MINUTE, 0)
        targetCalendar.set(Calendar.SECOND, 0)
        targetCalendar.set(Calendar.MILLISECOND, 0)
        val startOfDay = targetCalendar.timeInMillis

        // Set to end of day (23:59:59)
        targetCalendar.set(Calendar.HOUR_OF_DAY, 23)
        targetCalendar.set(Calendar.MINUTE, 59)
        targetCalendar.set(Calendar.SECOND, 59)
        targetCalendar.set(Calendar.MILLISECOND, 999)
        val endOfDay = targetCalendar.timeInMillis

        return notes.filter { note ->
            // Filter by creation date and exclude deleted/archived notes
            val noteTime = note.createdAt.time
            noteTime >= startOfDay && noteTime <= endOfDay && !note.isDeleted && !note.isArchived
        }.sortedByDescending { it.createdAt }
    }
    
    private fun loadNotesForDate(date: Long) {
        selectedDate = date
        loadNotesForSelectedDate()
    }
    
    private fun updateMonthYear() {
        val month = CalendarHelper.getMonthName(currentMonth)
        monthYearText.text = "$month $currentYear"
    }

    private fun updateCalendar() {
        val calendarDays = CalendarHelper.generateCalendarDaysWithReminders(currentYear, currentMonth, allNotes, reminderNotes)
        calendarAdapter.updateCalendarDays(calendarDays)

        // Auto-select the current selected date if it's in the current month
        val position = calendarDays.indexOfFirst {
            it.getDateInMillis() == selectedDate && it.isCurrentMonth
        }
        if (position != -1) {
            calendarAdapter.selectDay(position)
        }
    }
    
    private fun setupEmptyState() {
        // Empty state content is now defined in layout_empty_state_calendar.xml
        // No need to set content programmatically
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        // This method is for date-specific empty state (when no notes for selected date)
        // We don't show empty state here anymore, only when no reminders exist globally
    }

    private fun updateGlobalEmptyState(noReminders: Boolean) {
        // Show empty state only when there are no reminders in the entire calendar
        emptyStateLayout.visibility = if (noReminders) View.VISIBLE else View.GONE
        recyclerViewNotes.visibility = if (noReminders) View.GONE else View.VISIBLE
    }
    
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_calendar, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_today -> {
                goToToday()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun goToToday() {
        val today = Calendar.getInstance()
        currentYear = today.get(Calendar.YEAR)
        currentMonth = today.get(Calendar.MONTH)
        selectedDate = today.timeInMillis
        updateMonthYear()
        updateCalendar()
        loadNotesForDate(selectedDate)

        // Auto-select today's date in the calendar
        val position = calendarAdapter.calendarDays.indexOfFirst {
            it.getDateInMillis() == selectedDate && it.isCurrentMonth
        }
        if (position != -1) {
            calendarAdapter.selectDay(position)
        }
    }

    // OnTagsLoadListener
    override suspend fun getTagsForNote(noteId: Long): List<com.example.notediary.data.Tag> {
        return try {
            tagViewModel?.getTagsForNoteSync(noteId) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun showPopupMenu(view: View) {
        val wrapper = ContextThemeWrapper(this, R.style.WhitePopupMenuOverlay)
        val popup = PopupMenu(wrapper, view)
        popup.menuInflater.inflate(R.menu.menu_calendar, popup.menu)

        // Show/hide menu items based on context
        val deleteSelectedItem = popup.menu.findItem(R.id.action_delete_selected)
        deleteSelectedItem?.isVisible = selectedNote != null

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_today -> {
                    goToToday()
                    true
                }
                R.id.action_add_random_notes -> {
                    addRandomNotes()
                    true
                }
                R.id.action_delete_selected -> {
                    selectedNote?.let { deleteSelectedNote(it) }
                    true
                }
                R.id.action_delete_all -> {
                    deleteAllNotes()
                    true
                }
                else -> false
            }
        }

        popup.show()
    }

    private fun addRandomNotes() {
        lifecycleScope.launch {
            try {
                val randomNotes = RandomTestDataGenerator.generateRandomTestNotes()

                // Generate random dates for the notes (within current month and next month)
                val calendar = Calendar.getInstance()
                val currentTime = calendar.timeInMillis

                randomNotes.forEachIndexed { index, testNote ->
                    // Random date within 30 days from now
                    val randomDaysOffset = Random.nextInt(-15, 16) // -15 to +15 days
                    val randomDate = Date(currentTime + randomDaysOffset * 24 * 60 * 60 * 1000)

                    noteViewModel.insertNote(
                        title = testNote.title,
                        content = testNote.content,
                        category = testNote.category,
                        isFavorite = testNote.isFavorite,
                        isPinned = testNote.isPinned,
                        priority = testNote.priority,
                        reminderDateTime = testNote.reminderDateTime,
                        componentsData = testNote.componentsData,
                        themeId = testNote.themeId,
                        customCreationDate = randomDate
                    )
                }

                // Reset selected note
                selectedNote = null

                // Show success message
                android.widget.Toast.makeText(
                    this@CalendarActivity,
                    "Added 5 random notes to different dates",
                    android.widget.Toast.LENGTH_SHORT
                ).show()

            } catch (e: Exception) {
                Log.e("CalendarActivity", "Error adding random notes: ${e.message}")
                android.widget.Toast.makeText(
                    this@CalendarActivity,
                    "Error adding random notes",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun deleteSelectedNote(note: Note) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_note_title))
            .setMessage(getString(R.string.delete_note_message, note.title))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                lifecycleScope.launch {
                    try {
                        noteViewModel.moveToRecycleBin(note.id)
                        selectedNote = null
                        android.widget.Toast.makeText(
                            this@CalendarActivity,
                            "Note moved to recycle bin",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    } catch (e: Exception) {
                        Log.e("CalendarActivity", "Error deleting note: ${e.message}")
                        android.widget.Toast.makeText(
                            this@CalendarActivity,
                            "Error deleting note",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteAllNotes() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_all_notes_title))
            .setMessage(getString(R.string.delete_all_notes_message))
            .setPositiveButton(getString(R.string.delete_all)) { _, _ ->
                lifecycleScope.launch {
                    try {
                        // Move all notes to recycle bin instead of permanent deletion
                        allNotes.forEach { note ->
                            noteViewModel.moveToRecycleBin(note.id)
                        }
                        selectedNote = null
                        android.widget.Toast.makeText(
                            this@CalendarActivity,
                            "All notes moved to recycle bin",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    } catch (e: Exception) {
                        Log.e("CalendarActivity", "Error deleting all notes: ${e.message}")
                        android.widget.Toast.makeText(
                            this@CalendarActivity,
                            "Error deleting notes",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        // Refresh notes when returning from AddNoteActivity
        loadNotesForSelectedDate()
    }
}
