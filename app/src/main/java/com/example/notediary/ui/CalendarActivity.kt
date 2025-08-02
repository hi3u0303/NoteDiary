package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.CalendarView
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.AddNoteActivity
import com.example.notediary.R
import com.example.notediary.data.Note
import com.example.notediary.ui.adapters.NotesAdapter
import com.example.notediary.viewmodel.NoteViewModel
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.text.SimpleDateFormat
import java.util.*

class CalendarActivity : AppCompatActivity(), NotesAdapter.OnNoteClickListener {
    
    private lateinit var toolbar: androidx.appcompat.widget.Toolbar
    private lateinit var calendarView: CalendarView
    private lateinit var recyclerViewNotes: RecyclerView
    private lateinit var emptyStateLayout: android.widget.LinearLayout
    private lateinit var monthYearText: TextView
    private lateinit var buttonPrevMonth: ImageButton
    private lateinit var buttonNextMonth: ImageButton
    private lateinit var fabAddNote: FloatingActionButton
    private lateinit var noteViewModel: NoteViewModel
    private lateinit var notesAdapter: NotesAdapter
    
    private var selectedDate: Long = System.currentTimeMillis()
    private val calendar = Calendar.getInstance()
    private val monthNames = arrayOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)
        
        initViews()
        setupViewModel()
        setupToolbar()
        setupCalendar()
        setupRecyclerView()
        setupFab()
        setupMonthNavigation()
        observeNotes()
        setupEmptyState()
        updateMonthYear()

        // Load notes for today initially
        loadNotesForDate(selectedDate)
    }
    
    private fun initViews() {
        toolbar = findViewById(R.id.toolbar) ?: throw IllegalStateException("Toolbar not found")
        calendarView = findViewById(R.id.calendarView) ?: throw IllegalStateException("CalendarView not found")
        recyclerViewNotes = findViewById(R.id.recyclerViewNotes) ?: throw IllegalStateException("RecyclerView not found")
        emptyStateLayout = findViewById(R.id.emptyStateLayout) ?: throw IllegalStateException("EmptyStateLayout not found")
        monthYearText = findViewById(R.id.monthYearText) ?: throw IllegalStateException("MonthYearText not found")
        buttonPrevMonth = findViewById(R.id.buttonPrevMonth) ?: throw IllegalStateException("ButtonPrevMonth not found")
        buttonNextMonth = findViewById(R.id.buttonNextMonth) ?: throw IllegalStateException("ButtonNextMonth not found")
        fabAddNote = findViewById(R.id.fabAddNote) ?: throw IllegalStateException("FAB not found")
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
    }
    
    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = "Calendar"
        }
    }

    private fun setupCalendar() {
        try {
            // Set calendar to current date
            calendar.timeInMillis = selectedDate
            calendarView.date = selectedDate

            calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth, 0, 0, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                selectedDate = calendar.timeInMillis

                // Update month/year display if needed
                updateMonthYear()

                // Load notes for the selected date
                loadNotesForDate(selectedDate)
            }
        } catch (e: Exception) {
            Log.e("CalendarActivity", "Error setting up calendar: ${e.message}")
        }
    }

    private fun setupRecyclerView() {
        try {
            notesAdapter = NotesAdapter(this, isCalendarMode = true)
            recyclerViewNotes.apply {
                adapter = notesAdapter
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
                calendar.timeInMillis = calendarView.date
                calendar.add(Calendar.MONTH, -1)
                calendarView.date = calendar.timeInMillis
                updateMonthYear()
                // Don't automatically load notes, let user select a date
            }

            buttonNextMonth.setOnClickListener {
                calendar.timeInMillis = calendarView.date
                calendar.add(Calendar.MONTH, 1)
                calendarView.date = calendar.timeInMillis
                updateMonthYear()
                // Don't automatically load notes, let user select a date
            }
        } catch (e: Exception) {
            Log.e("CalendarActivity", "Error setting up month navigation: ${e.message}")
        }
    }
    
    private fun observeNotes() {
        noteViewModel.allNotes.observe(this) { allNotes ->
            // Filter notes for the selected date
            loadNotesForDate(selectedDate)
        }
    }

    private fun loadNotesForSelectedDate() {
        noteViewModel.allNotes.value?.let { allNotes ->
            val notesForDate = filterNotesForDate(allNotes, selectedDate)
            Log.d("CalendarActivity", "Selected date: ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate)}")
            Log.d("CalendarActivity", "Total notes: ${allNotes.size}, Filtered notes: ${notesForDate.size}")
            notesAdapter.submitList(notesForDate)
            updateEmptyState(notesForDate.isEmpty())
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
        calendar.timeInMillis = calendarView.date
        val month = monthNames[calendar.get(Calendar.MONTH)]
        val year = calendar.get(Calendar.YEAR)
        monthYearText.text = "$month $year"
    }
    
    private fun setupEmptyState() {
        try {
            emptyStateLayout.apply {
                findViewById<android.widget.ImageView>(R.id.imageViewEmpty)?.setImageResource(R.drawable.ic_calendar_empty)
                findViewById<android.widget.TextView>(R.id.textViewEmptyTitle)?.apply {
                    text = "No notes for this date"
                }
                findViewById<android.widget.TextView>(R.id.textViewEmptyMessage)?.apply {
                    text = "Select a different date or create a new note"
                }
            }
        } catch (e: Exception) {
            Log.e("CalendarActivity", "Error setting up empty state: ${e.message}")
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerViewNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE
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
        val today = System.currentTimeMillis()
        calendarView.date = today
        selectedDate = today
        updateMonthYear()
        loadNotesForDate(selectedDate)
    }

    override fun onNoteClick(note: Note) {
        // Open note for editing
        val intent = Intent(this, AddNoteActivity::class.java)
        intent.putExtra("NOTE_ID", note.id)
        startActivity(intent)
    }

    override fun onNoteLongClick(note: Note) {
        // Handle long click if needed
    }
    
    override fun onResume() {
        super.onResume()
        // Refresh notes when returning from AddNoteActivity
        loadNotesForSelectedDate()
    }
}
