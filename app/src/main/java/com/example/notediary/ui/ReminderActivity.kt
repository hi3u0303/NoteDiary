package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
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
import com.example.notediary.adapter.NoteAdapter
import com.example.notediary.adapter.OnTagsLoadListener
import com.example.notediary.utils.CalendarHelper
import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.TagViewModel
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.util.*
import android.widget.PopupMenu
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import kotlinx.coroutines.launch
import android.util.Log
import kotlin.random.Random

class ReminderActivity : AppCompatActivity(), OnTagsLoadListener {

    private lateinit var rvCalendar: RecyclerView
    private lateinit var recyclerViewNotes: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var monthYearText: TextView
    private lateinit var buttonPrevMonth: ImageButton
    private lateinit var buttonNextMonth: ImageButton
    private lateinit var fabAddNote: FloatingActionButton
    private lateinit var btnMenu: ImageButton
    private lateinit var noteViewModel: NoteViewModel
    private var tagViewModel: TagViewModel? = null
    private lateinit var noteAdapter: NoteAdapter
    private var selectedNote: Note? = null
    private lateinit var calendarAdapter: CalendarAdapter
    private lateinit var btnBack: ImageButton

    private var selectedDate: Long = System.currentTimeMillis()
    private val calendar = Calendar.getInstance()
    private var currentYear: Int = calendar.get(Calendar.YEAR)
    private var currentMonth: Int = calendar.get(Calendar.MONTH)
    private var allNotes: List<Note> = emptyList()
    private var reminderNotes: List<Note> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reminder)
        // Edge-to-edge with light icons (match MainActivity background)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)


        initViews()
        setupViewModel()
        setupCalendar()
        setupRecyclerView()
        setupFab()
        setupMonthNavigation()
        setupHeader()
        observeNotes()
        setupEmptyState()
        updateMonthYear()
        updateCalendar()
    }

    private fun initViews() {
        rvCalendar = findViewById(R.id.rv_calendar)
        recyclerViewNotes = findViewById(R.id.recyclerViewNotes)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
        monthYearText = findViewById(R.id.monthYearText)
        buttonPrevMonth = findViewById(R.id.buttonPrevMonth)
        // Apply insets to both header bars so they sit below the status bar
        com.example.notediary.utils.SystemBars.applyStatusBarInsets(findViewById(R.id.header_layoutt))

        buttonNextMonth = findViewById(R.id.buttonNextMonth)
        fabAddNote = findViewById(R.id.fabAddNote)
        btnBack = findViewById(R.id.btn_back)
        btnMenu = findViewById(R.id.btn_menu)
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
    }

    private fun setupHeader() {
        btnBack.setOnClickListener {
            finish()
        }

        btnMenu.setOnClickListener { view ->
            showPopupMenu(view)
        }
    }



    private fun setupCalendar() {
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
                observeNotesForSelectedDate()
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
    }

    private fun setupRecyclerView() {
        noteAdapter = NoteAdapter(
            onNoteClick = { note ->
                val intent = Intent(this, AddNoteActivity::class.java)
                intent.putExtra("NOTE_ID", note.id)
                startActivity(intent)
            },
            onFavoriteClick = { note ->
                noteViewModel.toggleFavorite(note)
            },
            onNoteLongClick = { note ->
                selectedNote = note
                Toast.makeText(this, "Selected: ${note.title}", Toast.LENGTH_SHORT).show()
            },
            tagViewModel = tagViewModel,
            onTagsLoadListener = this,
            coroutineScope = lifecycleScope
        )
        recyclerViewNotes.apply {
            adapter = noteAdapter
            layoutManager = LinearLayoutManager(this@ReminderActivity)
        }
    }

    private fun observeNotes() {
        // Observe all notes for calendar display
        noteViewModel.allNotes.observe(this) { notes ->
            allNotes = notes
            updateCalendar()
        }

        // Observe reminder notes for calendar indicators
        noteViewModel.getNotesWithReminders().observe(this) { reminders ->
            reminderNotes = reminders
            updateCalendar()
            // Update empty state based on whether there are any reminders
            updateGlobalEmptyState(reminders.isEmpty())
        }

        // Observe notes for selected date
        observeNotesForSelectedDate()
    }

    private fun observeNotesForSelectedDate() {
        noteViewModel.getNotesByReminderDate(selectedDate).observe(this) { notes ->
            noteAdapter.submitList(notes)
            // Don't show empty state for date-specific filtering
            // Empty state is only shown when no reminders exist globally
        }
    }

    private fun setupFab() {
        fabAddNote.setOnClickListener {
            val intent = Intent(this, AddNoteActivity::class.java)
            intent.putExtra("SELECTED_DATE", selectedDate)
            startActivity(intent)
        }
    }

    private fun setupMonthNavigation() {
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
    }

    private fun setupEmptyState() {
        // Empty state content is now defined in layout_empty_state_reminder.xml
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



    private fun goToToday() {
        selectedDate = System.currentTimeMillis()
        calendar.timeInMillis = selectedDate
        currentYear = calendar.get(Calendar.YEAR)
        currentMonth = calendar.get(Calendar.MONTH)
        updateMonthYear()
        updateCalendar()
        observeNotesForSelectedDate()
    }

    private fun showPopupMenu(view: View) {
        val wrapper = ContextThemeWrapper(this, R.style.WhitePopupMenuOverlay)
        val popup = PopupMenu(wrapper, view)
        popup.menuInflater.inflate(R.menu.menu_reminder, popup.menu)

        // Show/hide menu items based on context
        val deleteSelectedItem = popup.menu.findItem(R.id.action_delete_selected)
        deleteSelectedItem?.isVisible = selectedNote != null

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_today -> {
                    goToToday()
                    true
                }
                R.id.action_add_random_reminders -> {
                    addRandomReminders()
                    true
                }
                R.id.action_delete_selected -> {
                    selectedNote?.let { deleteSelectedNote(it) }
                    true
                }
                R.id.action_delete_all_reminders -> {
                    deleteAllReminders()
                    true
                }
                else -> false
            }
        }

        popup.show()
    }

    private fun addRandomReminders() {
        lifecycleScope.launch {
            try {
                // Generate 5 random notes with reminders always after today
                val currentTime = System.currentTimeMillis()
                val calendar = Calendar.getInstance()

                repeat(5) { index ->
                    // Random date between 1 to 30 days from now (always in the future)
                    val randomDaysOffset = Random.nextInt(1, 31) // 1 to 30 days
                    val randomHours = Random.nextInt(8, 22) // Between 8 AM and 10 PM
                    val randomMinutes = Random.nextInt(0, 60)

                    calendar.timeInMillis = currentTime + randomDaysOffset * 24 * 60 * 60 * 1000L
                    calendar.set(Calendar.HOUR_OF_DAY, randomHours)
                    calendar.set(Calendar.MINUTE, randomMinutes)
                    calendar.set(Calendar.SECOND, 0)

                    val reminderDate = Date(calendar.timeInMillis)

                    // Generate random note content
                    val titles = listOf(
                        "Meeting with team",
                        "Doctor appointment",
                        "Call mom",
                        "Buy groceries",
                        "Submit report",
                        "Exercise session",
                        "Book review",
                        "Pay bills",
                        "Clean house",
                        "Study session"
                    )

                    val contents = listOf(
                        "Don't forget to prepare the agenda",
                        "Bring insurance card and ID",
                        "Ask about weekend plans",
                        "Milk, bread, eggs, and fruits",
                        "Final review before deadline",
                        "30 minutes cardio workout",
                        "Finish reading chapter 5",
                        "Electricity and water bills due",
                        "Focus on living room and kitchen",
                        "Review notes from last week"
                    )

                    val randomIndex = Random.nextInt(titles.size)
                    val title = titles[randomIndex]
                    val content = contents[randomIndex]

                    noteViewModel.insertNote(
                        title = title,
                        content = content,
                        category = "Reminder",
                        reminderDateTime = reminderDate,
                        customCreationDate = Date(currentTime)
                    )
                }

                // Reset selected note
                selectedNote = null

                // Show success message
                Toast.makeText(
                    this@ReminderActivity,
                    "Added 5 random reminder notes",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: Exception) {
                Log.e("ReminderActivity", "Error adding random reminders: ${e.message}")
                Toast.makeText(
                    this@ReminderActivity,
                    "Error adding random reminders",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun deleteSelectedNote(note: Note) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_note_title))
            .setMessage(getString(R.string.delete_note_message, note.title))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                lifecycleScope.launch {
                    try {
                        noteViewModel.moveToRecycleBin(note.id)
                        selectedNote = null
                        Toast.makeText(
                            this@ReminderActivity,
                            "Note moved to recycle bin",
                            Toast.LENGTH_SHORT
                        ).show()
                    } catch (e: Exception) {
                        Log.e("ReminderActivity", "Error deleting note: ${e.message}")
                        Toast.makeText(
                            this@ReminderActivity,
                            "Error deleting note",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteAllReminders() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_all_reminders_title))
            .setMessage(getString(R.string.delete_all_reminders_message))
            .setPositiveButton(getString(R.string.delete_all)) { _, _ ->
                lifecycleScope.launch {
                    try {
                        // Move all reminder notes to recycle bin
                        reminderNotes.forEach { note ->
                            noteViewModel.moveToRecycleBin(note.id)
                        }
                        selectedNote = null
                        Toast.makeText(
                            this@ReminderActivity,
                            "All reminder notes moved to recycle bin",
                            Toast.LENGTH_SHORT
                        ).show()
                    } catch (e: Exception) {
                        Log.e("ReminderActivity", "Error deleting all reminders: ${e.message}")
                        Toast.makeText(
                            this@ReminderActivity,
                            "Error deleting reminder notes",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // OnTagsLoadListener
    override suspend fun getTagsForNote(noteId: Long): List<com.example.notediary.data.Tag> {
        return try {
            tagViewModel?.getTagsForNoteSync(noteId) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
