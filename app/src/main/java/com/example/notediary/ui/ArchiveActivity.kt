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
import com.example.notediary.adapter.NoteAdapter
import com.example.notediary.adapter.OnTagsLoadListener
import com.example.notediary.ui.dialogs.SortDialogFragment
import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.TagViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import androidx.core.content.ContextCompat
import android.widget.Toast

class ArchiveActivity : AppCompatActivity(), OnTagsLoadListener {
    override suspend fun getTagsForNote(noteId: Long): List<com.example.notediary.data.Tag> {
        return try {
            tagViewModel?.getTagsForNoteSync(noteId) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private lateinit var toolbar: androidx.appcompat.widget.Toolbar
    private lateinit var recyclerViewNotes: androidx.recyclerview.widget.RecyclerView
    private lateinit var emptyStateLayout: android.widget.LinearLayout
    private lateinit var noteViewModel: NoteViewModel
    private var tagViewModel: TagViewModel? = null
    private lateinit var noteAdapter: NoteAdapter
    private var isGridLayout = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_archive)

        initViews()
        setupViewModel()
        setupToolbar()
        setupRecyclerView()
        // Edge-to-edge with dark icons disabled (light icons like MainActivity)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(toolbar)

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
        // TagViewModel may be used by NoteAdapter for tags
        tagViewModel = ViewModelProvider(this)[com.example.notediary.viewmodel.TagViewModel::class.java]
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = getString(R.string.archive_activity_title)
        }
    }

    private fun setupRecyclerView() {
        noteAdapter = NoteAdapter(
            onNoteClick = { note ->
                val intent = Intent(this, AddNoteActivity::class.java)
                intent.putExtra(AddNoteActivity.EXTRA_NOTE_ID, note.id)
                startActivity(intent)
            },
            onFavoriteClick = { note -> noteViewModel.toggleFavorite(note) },
            onNoteLongClick = { _ -> /* no-op */ },
            tagViewModel = tagViewModel,
            onTagsLoadListener = this,
            coroutineScope = lifecycleScope
        )
        recyclerViewNotes.apply {
            adapter = noteAdapter
            layoutManager = LinearLayoutManager(this@ArchiveActivity)
        }
    }

    private fun observeNotes() {
        noteViewModel.archivedNotes.observe(this, Observer { notes ->
            noteAdapter.submitList(notes)
            updateEmptyState(notes.isEmpty())
        })
    }

    private fun setupEmptyState() {
        // Empty state content is now defined in layout_empty_state_archive.xml
        // No need to set content programmatically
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
            val hasNotes = noteAdapter.currentList.isNotEmpty()
            // Selection mode removed for consistency with MainActivity
            it.findItem(R.id.action_select)?.isVisible = false
            it.findItem(R.id.action_sort)?.isVisible = hasNotes
            it.findItem(R.id.action_unarchive)?.isVisible = false
            it.findItem(R.id.action_delete)?.isVisible = false
            it.findItem(R.id.action_cancel_selection)?.isVisible = false
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_sort -> {
                showSortDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // Selection mode removed in NoteAdapter-unified UI
    private fun enterSelectionMode() {}
    private fun exitSelectionMode() {
        supportActionBar?.title = getString(R.string.archive_activity_title)
        invalidateOptionsMenu()
    }

    private fun showSortDialog() {
        val sortDialog = SortDialogFragment()
        sortDialog.show(supportFragmentManager, "SortDialog")
    }



    // Note click now handled inline in NoteAdapter lambda


    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        super.onBackPressed()
    }
}
