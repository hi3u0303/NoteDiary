package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.example.notediary.AddNoteActivity
import com.example.notediary.R
import com.example.notediary.adapter.NoteAdapter
import com.example.notediary.adapter.OnTagsLoadListener
import com.example.notediary.data.Note
import com.example.notediary.data.Tag
import com.example.notediary.ui.dialogs.SortDialogFragment
import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.TagViewModel


class FavoriteActivity : AppCompatActivity(), OnTagsLoadListener {

    private lateinit var toolbar: androidx.appcompat.widget.Toolbar
    private lateinit var recyclerViewNotes: androidx.recyclerview.widget.RecyclerView
    private lateinit var emptyStateLayout: android.widget.LinearLayout
    private lateinit var noteViewModel: NoteViewModel
    private var tagViewModel: TagViewModel? = null
    private lateinit var noteAdapter: NoteAdapter
    private var isGridLayout = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorite)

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
            title = "Favorites"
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
            layoutManager = LinearLayoutManager(this@FavoriteActivity)
        }
    }



    private fun observeNotes() {
        noteViewModel.getFavoriteNotes().observe(this, Observer { notes ->
            noteAdapter.submitList(notes)
            updateEmptyState(notes.isEmpty())
        })
    }


    private fun setupEmptyState() {
        // Empty state content is now defined in layout_empty_state_favorite.xml
        // No need to set content programmatically
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerViewNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }



    // Implementation of OnTagsLoadListener
    override suspend fun getTagsForNote(noteId: Long): List<Tag> {
        return try {
            tagViewModel?.getTagsForNoteSync(noteId) ?: emptyList()
        } catch (e: Exception) {
            emptyList<Tag>()
        }
    }



    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_favorite, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressed()
                true
            }
            R.id.action_more -> {
                showPopupMenu()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showPopupMenu() {
        val popupMenu = PopupMenu(this, toolbar)
        popupMenu.menuInflater.inflate(R.menu.popup_menu_favorite, popupMenu.menu)

        // Đặt popup menu hiển thị ở góc phải
        popupMenu.gravity = android.view.Gravity.END

        popupMenu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_sort -> {
                    showSortDialog()
                    true
                }
                else -> false
            }
        }

        popupMenu.show()
    }

    // Selection mode removed in NoteAdapter-unified UI
    private fun enterSelectionMode() {}
    private fun exitSelectionMode() {
        supportActionBar?.title = "Favorites"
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
