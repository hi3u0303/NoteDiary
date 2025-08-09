package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.example.notediary.AddNoteActivity
import com.example.notediary.R
import com.example.notediary.data.Note
import com.example.notediary.ui.adapters.NotesAdapter
import com.example.notediary.ui.dialogs.SortDialogFragment
import com.example.notediary.viewmodel.NoteViewModel
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.snackbar.Snackbar
import androidx.core.content.ContextCompat
import android.widget.Toast

class ArchiveActivity : AppCompatActivity(), NotesAdapter.OnNoteClickListener {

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
        setContentView(R.layout.activity_archive)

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
            title = "Archive"
        }
    }
    
    private fun setupRecyclerView() {
        notesAdapter = NotesAdapter(this, isArchiveMode = true)
        recyclerViewNotes.apply {
            adapter = notesAdapter
            layoutManager = LinearLayoutManager(this@ArchiveActivity)
        }
    }
    
    private fun observeNotes() {
        noteViewModel.archivedNotes.observe(this, Observer { notes ->
            notesAdapter.submitList(notes)
            updateEmptyState(notes.isEmpty())
        })
    }
    
    private fun setupEmptyState() {
        emptyStateLayout.apply {
            findViewById<android.widget.ImageView>(R.id.imageViewEmpty).setImageResource(R.drawable.ic_archive)
            findViewById<android.widget.TextView>(R.id.textViewEmptyTitle).text = "No archive notes"
            findViewById<android.widget.TextView>(R.id.textViewEmptyMessage).text = "Your archived notes will appear here"
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerViewNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }
    
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_archive, menu)
        updateMenuVisibility(menu)
        return true
    }
    
    private fun updateMenuVisibility(menu: Menu?) {
        menu?.let {
            val hasNotes = notesAdapter.currentList.isNotEmpty()
            it.findItem(R.id.action_select)?.isVisible = !isSelectionMode && hasNotes
            it.findItem(R.id.action_sort)?.isVisible = !isSelectionMode && hasNotes
            it.findItem(R.id.action_unarchive)?.isVisible = isSelectionMode && selectedNotes.isNotEmpty()
            it.findItem(R.id.action_delete)?.isVisible = isSelectionMode && selectedNotes.isNotEmpty()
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
            R.id.action_unarchive -> {
                unarchiveSelectedNotes()
                true
            }
            R.id.action_delete -> {
                deleteSelectedNotes()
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
        supportActionBar?.title = "Archive"
        invalidateOptionsMenu()
    }
    
    private fun showSortDialog() {
        val sortDialog = SortDialogFragment()
        sortDialog.show(supportFragmentManager, "SortDialog")
    }
    
    private fun unarchiveSelectedNotes() {
        selectedNotes.forEach { note ->
            noteViewModel.updateNoteArchiveStatus(note.id, false)
        }
        exitSelectionMode()
    }
    
    private fun deleteSelectedNotes() {
        val count = selectedNotes.size
        AlertDialog.Builder(this)
            .setTitle(R.string.move_to_bin_title)
            .setMessage(getString(R.string.move_notes_to_bin_message, count))
            .setIcon(R.drawable.ic_delete)
            .setPositiveButton(R.string.move_to_bin) { _, _ ->
                selectedNotes.forEach { note ->
                    noteViewModel.moveToRecycleBin(note.id)
                }
                showUndoSnackbar(count)
                exitSelectionMode()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showUndoSnackbar(count: Int) {
        val message = if (count == 1) {
            getString(R.string.note_moved_to_bin)
        } else {
            getString(R.string.notes_moved_to_bin, count)
        }
        Snackbar.make(recyclerViewNotes, message, Snackbar.LENGTH_LONG)
            .setAction(R.string.undo) {
                // Note: We can't easily undo multiple notes here since we don't have the note objects anymore
                // But we can show a message to go to recycle bin to restore
                Toast.makeText(this, R.string.go_to_recycle_bin_to_restore, Toast.LENGTH_LONG).show()
            }
            .setActionTextColor(ContextCompat.getColor(this, R.color.primary_blue))
            .show()
    }

    override fun onNoteClick(note: Note) {
        if (isSelectionMode) {
            toggleNoteSelection(note)
        } else {
            val intent = Intent(this, AddNoteActivity::class.java)
            intent.putExtra(AddNoteActivity.EXTRA_NOTE_ID, note.id)
            startActivity(intent)
        }
    }
    
    override fun onNoteLongClick(note: Note) {
        if (!isSelectionMode) {
            enterSelectionMode()
            toggleNoteSelection(note)
        }
    }
    
    private fun toggleNoteSelection(note: Note) {
        if (selectedNotes.contains(note)) {
            selectedNotes.remove(note)
            notesAdapter.deselectNote(note)
        } else {
            selectedNotes.add(note)
            notesAdapter.selectNote(note)
        }
        
        supportActionBar?.title = if (selectedNotes.isEmpty()) {
            "Select notes"
        } else {
            "${selectedNotes.size} selected"
        }
        
        invalidateOptionsMenu()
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
