package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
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
import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.TagViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FavoriteActivity : AppCompatActivity(), OnTagsLoadListener {

    private lateinit var toolbar: androidx.appcompat.widget.Toolbar
    private lateinit var recyclerViewNotes: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var popupAnchor: View

    private lateinit var noteViewModel: NoteViewModel
    private lateinit var tagViewModel: TagViewModel
    private lateinit var notesAdapter: NoteAdapter

    private var isGridLayout = false

    companion object {
        private const val ADD_NOTE_REQUEST_CODE = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorite)
        // Edge-to-edge with light status bar (dark icons)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = true)
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(toolbar)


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
        popupAnchor = findViewById(R.id.popup_anchor)
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
        tagViewModel = ViewModelProvider(this)[TagViewModel::class.java]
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
        notesAdapter = NoteAdapter(
            onNoteClick = { note -> onNoteClick(note) },
            onFavoriteClick = { note -> onFavoriteClick(note) },
            onNoteLongClick = { note -> onNoteLongClick(note) },
            tagViewModel = tagViewModel,
            onTagsLoadListener = this,
            coroutineScope = lifecycleScope
        )

        recyclerViewNotes.apply {
            adapter = notesAdapter
            layoutManager = LinearLayoutManager(this@FavoriteActivity)
        }
    }



    private fun observeNotes() {
        noteViewModel.allNotes.observe(this) { notes ->
            applyCurrentFilter()
        }
    }

    private fun applyCurrentFilter() {
        noteViewModel.allNotes.value?.let { allNotes ->
            // Only show favorite notes
            val favoriteNotes = allNotes.filter {
                it.isFavorite && !it.isArchived && !it.isDeleted
            }.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt })

            notesAdapter.submitList(favoriteNotes)
            updateEmptyState(favoriteNotes.isEmpty())
            updateToolbarTitle(favoriteNotes.size)
        }
    }

    private fun updateToolbarTitle(count: Int) {
        val title = if (count == 0) "Favorite" else "Favorite"
        supportActionBar?.title = title
    }

    private fun setupEmptyState() {
        // Empty state is now handled in layout_empty_state_favorite.xml
        // No need to set default values here as they are defined in the layout
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerViewNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    private fun onNoteClick(note: Note) {
        val intent = Intent(this, AddNoteActivity::class.java)
        intent.putExtra(AddNoteActivity.EXTRA_NOTE_ID, note.id)
        startActivityForResult(intent, ADD_NOTE_REQUEST_CODE)
    }

    private fun onFavoriteClick(note: Note) {
        noteViewModel.toggleFavorite(note)
        val message = if (note.isFavorite) {
            "Added to favorites"
        } else {
            "Removed from favorites"
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

        // Refresh the list immediately to update the view
        applyCurrentFilter()
    }

    private fun onNoteLongClick(note: Note) {
        // Handle long click - could show context menu
        Toast.makeText(this, "Long clicked: ${note.title}", Toast.LENGTH_SHORT).show()
    }



    // Implementation of OnTagsLoadListener
    override suspend fun getTagsForNote(noteId: Long): List<Tag> {
        return try {
            tagViewModel?.getTagsForNoteSync(noteId) ?: emptyList()
        } catch (e: Exception) {
            emptyList<Tag>()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ADD_NOTE_REQUEST_CODE && resultCode == RESULT_OK) {
            // Refresh the list when returning from AddNoteActivity
            applyCurrentFilter()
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
        val popupMenu = PopupMenu(this, popupAnchor)
        popupMenu.menuInflater.inflate(R.menu.popup_menu_favorite, popupMenu.menu)

        // Đặt popup menu hiển thị ở góc phải
        popupMenu.gravity = android.view.Gravity.END

        popupMenu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_search -> {
                    showSearchDialog()
                    true
                }
                R.id.action_sort -> {
                    showSortDialog()
                    true
                }
                R.id.action_filter -> {
                    showFilterDialog()
                    true
                }
                R.id.action_toggle_layout -> {
                    toggleLayout()
                    true
                }
                else -> false
            }
        }

        popupMenu.show()
    }

    private fun showSearchDialog() {
        Toast.makeText(this, "Search functionality", Toast.LENGTH_SHORT).show()
        // TODO: Implement search functionality
    }

    private fun showSortDialog() {
        Toast.makeText(this, "Sort functionality", Toast.LENGTH_SHORT).show()
        // TODO: Implement sort functionality
    }

    private fun showFilterDialog() {
        Toast.makeText(this, "Filter functionality", Toast.LENGTH_SHORT).show()
        // TODO: Implement filter functionality
    }

    private fun toggleLayout() {
        isGridLayout = !isGridLayout
        if (isGridLayout) {
            notesAdapter.setViewType(NoteAdapter.VIEW_TYPE_GRID)
            recyclerViewNotes.layoutManager = StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL)
        } else {
            notesAdapter.setViewType(NoteAdapter.VIEW_TYPE_LIST)
            recyclerViewNotes.layoutManager = LinearLayoutManager(this)
        }
        Toast.makeText(this, if (isGridLayout) "Grid view" else "List view", Toast.LENGTH_SHORT).show()
    }
}
