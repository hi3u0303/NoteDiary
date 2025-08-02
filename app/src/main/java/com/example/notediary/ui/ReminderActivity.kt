package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.CalendarView
import android.widget.ImageButton
import android.widget.LinearLayout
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
import java.util.*

class ReminderActivity : AppCompatActivity(), NotesAdapter.OnNoteClickListener {
    
    private lateinit var toolbar: androidx.appcompat.widget.Toolbar
    private lateinit var calendarView: CalendarView
    private lateinit var recyclerViewNotes: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var monthYearText: TextView
    private lateinit var buttonPrevMonth: ImageButton
    private lateinit var buttonNextMonth: ImageButton
    private lateinit var fabAddNote: FloatingActionButton
    private lateinit var noteViewModel: NoteViewModel
    private lateinit var notesAdapter: NotesAdapter

    private var selectedDate: Long = System.currentTimeMillis()
    private val calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reminder)
        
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
    }
    
    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        calendarView = findViewById(R.id.calendarView)
        recyclerViewNotes = findViewById(R.id.recyclerViewNotes)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
        monthYearText = findViewById(R.id.monthYearText)
        buttonPrevMonth = findViewById(R.id.buttonPrevMonth)
        buttonNextMonth = findViewById(R.id.buttonNextMonth)
        fabAddNote = findViewById(R.id.fabAddNote)
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
    }
    
    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = "Reminder"
        }
    }

    private fun setupCalendar() {
        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            calendar.set(year, month, dayOfMonth, 0, 0, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            selectedDate = calendar.timeInMillis
            observeNotesForSelectedDate()
        }
        
        // Set initial selected date
        calendar.timeInMillis = selectedDate
        calendarView.date = selectedDate
    }

    private fun setupRecyclerView() {
        notesAdapter = NotesAdapter(this, isReminderMode = true)
        recyclerViewNotes.apply {
            adapter = notesAdapter
            layoutManager = LinearLayoutManager(this@ReminderActivity)
        }
    }
    
    private fun observeNotes() {
        observeNotesForSelectedDate()
    }
    
    private fun observeNotesForSelectedDate() {
        noteViewModel.getNotesByReminderDate(selectedDate).observe(this) { notes ->
            notesAdapter.submitList(notes)
            updateEmptyState(notes.isEmpty())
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
            calendar.add(Calendar.MONTH, -1)
            selectedDate = calendar.timeInMillis
            calendarView.date = selectedDate
            updateMonthYear()
            observeNotesForSelectedDate()
        }

        buttonNextMonth.setOnClickListener {
            calendar.add(Calendar.MONTH, 1)
            selectedDate = calendar.timeInMillis
            calendarView.date = selectedDate
            updateMonthYear()
            observeNotesForSelectedDate()
        }
    }

    private fun setupEmptyState() {
        emptyStateLayout.apply {
            findViewById<android.widget.ImageView>(R.id.imageViewEmpty).setImageResource(R.drawable.ic_reminder_empty)
            findViewById<TextView>(R.id.textViewEmptyTitle).text = "You haven't got any Reminders yet"
            findViewById<TextView>(R.id.textViewEmptyMessage).text = "Add reminders to your notes to see them here"
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerViewNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }
    
    private fun updateMonthYear() {
        calendar.timeInMillis = selectedDate
        val monthNames = arrayOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val month = monthNames[calendar.get(Calendar.MONTH)]
        val year = calendar.get(Calendar.YEAR)
        monthYearText.text = "$month $year"
    }
    
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_reminder, menu)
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
        selectedDate = System.currentTimeMillis()
        calendar.timeInMillis = selectedDate
        calendarView.date = selectedDate
        updateMonthYear()
        observeNotesForSelectedDate()
    }

    override fun onNoteClick(note: Note) {
        val intent = Intent(this, AddNoteActivity::class.java)
        intent.putExtra("NOTE_ID", note.id)
        startActivity(intent)
    }

    override fun onNoteLongClick(note: Note) {
        // Handle long click if needed
    }
}
