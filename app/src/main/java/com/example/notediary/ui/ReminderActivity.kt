package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle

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

class ReminderActivity : AppCompatActivity(), OnTagsLoadListener {

    private lateinit var rvCalendar: RecyclerView
    private lateinit var recyclerViewNotes: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var monthYearText: TextView
    private lateinit var buttonPrevMonth: ImageButton
    private lateinit var buttonNextMonth: ImageButton
    private lateinit var fabAddNote: FloatingActionButton
    private lateinit var noteViewModel: NoteViewModel
    private var tagViewModel: TagViewModel? = null
    private lateinit var noteAdapter: NoteAdapter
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
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
    }

    private fun setupHeader() {
        btnBack.setOnClickListener {
            finish()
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
            onNoteLongClick = { _ -> /* no-op */ },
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

    // OnTagsLoadListener
    override suspend fun getTagsForNote(noteId: Long): List<com.example.notediary.data.Tag> {
        return try {
            tagViewModel?.getTagsForNoteSync(noteId) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
