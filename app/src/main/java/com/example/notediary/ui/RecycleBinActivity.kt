package com.example.notediary.ui

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.notediary.AddNoteActivity
import com.example.notediary.R
import com.example.notediary.data.Note
import com.example.notediary.ui.adapters.NotesAdapter
import com.example.notediary.ui.dialogs.SortDialogFragment
import com.example.notediary.viewmodel.NoteViewModel
import android.content.Intent

class RecycleBinActivity : AppCompatActivity(), NotesAdapter.OnNoteClickListener {
    
    private lateinit var toolbar: androidx.appcompat.widget.Toolbar
    private lateinit var recyclerViewNotes: androidx.recyclerview.widget.RecyclerView
    private lateinit var emptyStateLayout: android.widget.LinearLayout
    private lateinit var noteViewModel: NoteViewModel
    private lateinit var notesAdapter: NotesAdapter
    private var isGridLayout = false
    private var selectedNotes = mutableSetOf<Note>()
    private var isSelectionMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recycle_bin)
        
        initViews()
        setupViewModel()
        setupToolbar()
        setupRecyclerView()
        observeNotes()
        setupEmptyState()
    }
    
    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        recyclerViewNotes = findViewById(R.id.recyclerViewNotes)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
    }
    
    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = "Recycle bin"
        }
    }

    private fun setupRecyclerView() {
        notesAdapter = NotesAdapter(this, isRecycleBinMode = true)
        recyclerViewNotes.apply {
            adapter = notesAdapter
            layoutManager = LinearLayoutManager(this@RecycleBinActivity)
        }
    }
    
    private fun observeNotes() {
        noteViewModel.getDeletedNotes().observe(this) { notes ->
            notesAdapter.submitList(notes)
            updateEmptyState(notes.isEmpty())
            invalidateOptionsMenu()
        }
    }
    
    private fun setupEmptyState() {
        emptyStateLayout.apply {
            findViewById<android.widget.ImageView>(R.id.imageViewEmpty).setImageResource(R.drawable.ic_delete)
            findViewById<android.widget.TextView>(R.id.textViewEmptyTitle).text = "Your Recycle bin is empty!"
            findViewById<android.widget.TextView>(R.id.textViewEmptyMessage).text = "Deleted notes will appear here"
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerViewNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }
    
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_recycle_bin, menu)
        updateMenuVisibility(menu)
        return true
    }
    
    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        updateMenuVisibility(menu)
        return super.onPrepareOptionsMenu(menu)
    }
    
    private fun updateMenuVisibility(menu: Menu?) {
        menu?.let {
            val hasNotes = notesAdapter.currentList.isNotEmpty()
            it.findItem(R.id.action_select)?.isVisible = !isSelectionMode && hasNotes
            it.findItem(R.id.action_sort)?.isVisible = !isSelectionMode && hasNotes
            it.findItem(R.id.action_restore)?.isVisible = isSelectionMode && selectedNotes.isNotEmpty()
            it.findItem(R.id.action_delete_permanently)?.isVisible = isSelectionMode && selectedNotes.isNotEmpty()
            it.findItem(R.id.action_cancel_selection)?.isVisible = isSelectionMode
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                if (isSelectionMode) {
                    exitSelectionMode()
                } else {
                    finish()
                }
                true
            }
            R.id.action_select -> {
                enterSelectionMode()
                true
            }
            R.id.action_sort -> {
                showSortDialog()
                true
            }
            R.id.action_restore -> {
                restoreSelectedNotes()
                true
            }
            R.id.action_delete_permanently -> {
                showDeletePermanentlyDialog()
                true
            }
            R.id.action_cancel_selection -> {
                exitSelectionMode()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun enterSelectionMode() {
        isSelectionMode = true
        notesAdapter.setSelectionMode(true)
        supportActionBar?.title = "Select notes"
        invalidateOptionsMenu()
    }

    private fun exitSelectionMode() {
        isSelectionMode = false
        selectedNotes.clear()
        notesAdapter.setSelectionMode(false)
        notesAdapter.clearSelection()
        supportActionBar?.title = "Recycle bin"
        invalidateOptionsMenu()
    }

    private fun showSortDialog() {
        val sortDialog = SortDialogFragment()
        sortDialog.show(supportFragmentManager, "SortDialog")
    }

    private fun restoreSelectedNotes() {
        selectedNotes.forEach { note ->
            noteViewModel.restoreFromRecycleBin(note.id)
        }
        Toast.makeText(this, "${selectedNotes.size} notes restored", Toast.LENGTH_SHORT).show()
        exitSelectionMode()
    }

    private fun showDeletePermanentlyDialog() {
        AlertDialog.Builder(this)
            .setTitle("Delete permanently")
            .setMessage("Are you sure you want to permanently delete ${selectedNotes.size} notes? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                deletePermanentlySelectedNotes()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deletePermanentlySelectedNotes() {
        selectedNotes.forEach { note ->
            noteViewModel.permanentlyDeleteNote(note.id)
        }
        Toast.makeText(this, "${selectedNotes.size} notes deleted permanently", Toast.LENGTH_SHORT).show()
        exitSelectionMode()
    }

    override fun onNoteClick(note: Note) {
        if (isSelectionMode) {
            if (selectedNotes.contains(note)) {
                selectedNotes.remove(note)
            } else {
                selectedNotes.add(note)
            }
            notesAdapter.notifyDataSetChanged()
            supportActionBar?.title = if (selectedNotes.isEmpty()) "Select notes" else "${selectedNotes.size} selected"
            invalidateOptionsMenu()
        } else {
            // Open note in view mode (read-only)
            val intent = Intent(this, AddNoteActivity::class.java)
            intent.putExtra("NOTE_ID", note.id)
            intent.putExtra("IS_VIEW_MODE", true)
            startActivity(intent)
        }
    }

    override fun onNoteLongClick(note: Note) {
        if (!isSelectionMode) {
            enterSelectionMode()
            selectedNotes.add(note)
            notesAdapter.notifyDataSetChanged()
            supportActionBar?.title = "${selectedNotes.size} selected"
            invalidateOptionsMenu()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isSelectionMode) {
            exitSelectionMode()
        } else {
            super.onBackPressed()
        }
    }
}
