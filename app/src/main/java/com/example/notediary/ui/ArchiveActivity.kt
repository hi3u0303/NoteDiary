package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.ImageButton
import androidx.appcompat.widget.PopupMenu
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

    private lateinit var btnBack: ImageButton
    private lateinit var btnMenu: ImageButton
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
        setupHeader()
        setupRecyclerView()
        // Edge-to-edge with dark icons disabled (light icons like MainActivity)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(findViewById(R.id.header_layout))

        observeNotes()
        setupEmptyState()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btn_back)
        btnMenu = findViewById(R.id.btn_menu)
        recyclerViewNotes = findViewById(R.id.recyclerViewNotes)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
        // TagViewModel may be used by NoteAdapter for tags
        tagViewModel = ViewModelProvider(this)[com.example.notediary.viewmodel.TagViewModel::class.java]
    }

    private fun setupHeader() {
        btnBack.setOnClickListener {
            finish()
        }

        btnMenu.setOnClickListener { view ->
            showPopupMenu(view)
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

    private fun showPopupMenu(view: View) {
        val wrapper = ContextThemeWrapper(this, R.style.WhitePopupMenuOverlay)
        val popup = PopupMenu(wrapper, view)
        popup.menuInflater.inflate(R.menu.menu_archive, popup.menu)

        // Show/hide menu items based on context
        val hasNotes = noteAdapter.currentList.isNotEmpty()
        popup.menu.findItem(R.id.action_select)?.isVisible = false
        popup.menu.findItem(R.id.action_sort)?.isVisible = hasNotes
        popup.menu.findItem(R.id.action_unarchive)?.isVisible = false
        popup.menu.findItem(R.id.action_delete)?.isVisible = false
        popup.menu.findItem(R.id.action_cancel_selection)?.isVisible = false

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_sort -> {
                    showSortDialog()
                    true
                }
                else -> false
            }
        }

        popup.show()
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
