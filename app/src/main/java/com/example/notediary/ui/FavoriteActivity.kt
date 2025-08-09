package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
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
    private lateinit var filterButtonsContainer: LinearLayout
    private lateinit var btnFilterFavorites: Button
    private lateinit var btnFilterNonFavorites: Button
    private lateinit var btnFilterAll: Button
    
    private lateinit var noteViewModel: NoteViewModel
    private lateinit var tagViewModel: TagViewModel
    private lateinit var notesAdapter: NoteAdapter
    
    private var isGridLayout = false
    private var currentFilter = "all" // "all", "favorites", "non_favorites"
    
    companion object {
        private const val ADD_NOTE_REQUEST_CODE = 1001
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorite)

        initViews()
        setupViewModel()
        setupToolbar()
        setupRecyclerView()
        setupFilterButtons()
        observeNotes()
        setupEmptyState()
        
        // Set default filter to show all notes
        setActiveFilter("all")
    }

    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        recyclerViewNotes = findViewById(R.id.recyclerViewNotes)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
        filterButtonsContainer = findViewById(R.id.filterButtonsContainer)
        btnFilterAll = findViewById(R.id.btnFilterAll)
        btnFilterFavorites = findViewById(R.id.btnFilterFavorites)
        btnFilterNonFavorites = findViewById(R.id.btnFilterNonFavorites)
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
    
    private fun setupFilterButtons() {
        btnFilterAll.setOnClickListener {
            setActiveFilter("all")
        }
        
        btnFilterFavorites.setOnClickListener {
            setActiveFilter("favorites")
        }
        
        btnFilterNonFavorites.setOnClickListener {
            setActiveFilter("non_favorites")
        }
    }
    
    private fun setActiveFilter(filter: String) {
        currentFilter = filter
        
        // Reset all button styles
        resetButtonStyles()
        
        // Set active button style
        when (filter) {
            "all" -> {
                btnFilterAll.setBackgroundResource(R.drawable.bg_filter_active)
                btnFilterAll.setTextColor(getColor(android.R.color.white))
            }
            "favorites" -> {
                btnFilterFavorites.setBackgroundResource(R.drawable.bg_filter_active)
                btnFilterFavorites.setTextColor(getColor(android.R.color.white))
            }
            "non_favorites" -> {
                btnFilterNonFavorites.setBackgroundResource(R.drawable.bg_filter_active)
                btnFilterNonFavorites.setTextColor(getColor(android.R.color.white))
            }
        }
        
        // Apply filter
        applyCurrentFilter()
    }
    
    private fun resetButtonStyles() {
        val buttons = listOf(btnFilterAll, btnFilterFavorites, btnFilterNonFavorites)
        buttons.forEach { button ->
            button.setBackgroundResource(R.drawable.bg_filter_inactive)
            button.setTextColor(getColor(R.color.text_secondary))
        }
    }
    
    private fun observeNotes() {
        noteViewModel.allNotes.observe(this) { notes ->
            applyCurrentFilter()
        }
    }
    
    private fun applyCurrentFilter() {
        noteViewModel.allNotes.value?.let { allNotes ->
            val filteredNotes = when (currentFilter) {
                "favorites" -> allNotes.filter {
                    it.isFavorite && !it.isArchived && !it.isDeleted
                }.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt })

                "non_favorites" -> allNotes.filter {
                    !it.isFavorite && !it.isArchived && !it.isDeleted
                }.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt })

                else -> allNotes.filter {
                    !it.isArchived && !it.isDeleted
                }.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt }) // "all"
            }

            notesAdapter.submitList(filteredNotes)
            updateEmptyState(filteredNotes.isEmpty())
            updateToolbarTitle(filteredNotes.size)
        }
    }

    private fun updateToolbarTitle(count: Int) {
        val title = when (currentFilter) {
            "favorites" -> "Favorites ($count)"
            "non_favorites" -> "Non-Favorites ($count)"
            else -> "All Notes ($count)"
        }
        supportActionBar?.title = title
    }
    
    private fun setupEmptyState() {
        emptyStateLayout.apply {
            findViewById<ImageView>(R.id.imageViewEmpty).setImageResource(R.drawable.ic_favorite)
            findViewById<TextView>(R.id.textViewEmptyTitle).text = "No notes found"
            findViewById<TextView>(R.id.textViewEmptyMessage).text = "Notes will appear here based on your filter"
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerViewNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE

        if (isEmpty) {
            // Update empty state content based on current filter
            val titleTextView = emptyStateLayout.findViewById<TextView>(R.id.textViewEmptyTitle)
            val messageTextView = emptyStateLayout.findViewById<TextView>(R.id.textViewEmptyMessage)
            val imageView = emptyStateLayout.findViewById<ImageView>(R.id.imageViewEmpty)

            when (currentFilter) {
                "favorites" -> {
                    titleTextView.text = "No Favorite Notes"
                    messageTextView.text = "Tap the heart icon on any note to add it to favorites"
                    imageView.setImageResource(R.drawable.ic_favorite_border)
                }
                "non_favorites" -> {
                    titleTextView.text = "No Non-Favorite Notes"
                    messageTextView.text = "All your notes are marked as favorites!"
                    imageView.setImageResource(R.drawable.ic_note)
                }
                else -> {
                    titleTextView.text = "No Notes Found"
                    messageTextView.text = "Create your first note to get started"
                    imageView.setImageResource(R.drawable.ic_note)
                }
            }
        }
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

        // Refresh the list after a short delay to ensure database update is complete
        recyclerViewNotes.postDelayed({
            applyCurrentFilter()
        }, 100)
    }
    
    private fun onNoteLongClick(note: Note) {
        // Handle long click - could show context menu
        Toast.makeText(this, "Long clicked: ${note.title}", Toast.LENGTH_SHORT).show()
    }
    
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_favorite, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_toggle_layout -> {
                toggleLayout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private fun toggleLayout() {
        isGridLayout = !isGridLayout
        recyclerViewNotes.layoutManager = if (isGridLayout) {
            StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL)
        } else {
            LinearLayoutManager(this)
        }
        
        notesAdapter.setViewType(
            if (isGridLayout) NoteAdapter.VIEW_TYPE_GRID
            else NoteAdapter.VIEW_TYPE_LIST
        )
    }
    
    // Implementation of OnTagsLoadListener
    override suspend fun getTagsForNote(noteId: Long): List<Tag> {
        return withContext(Dispatchers.IO) {
            try {
                tagViewModel.getTagsForNoteSync(noteId)
            } catch (e: Exception) {
                emptyList<Tag>()
            }
        }
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ADD_NOTE_REQUEST_CODE && resultCode == RESULT_OK) {
            // Refresh the list when returning from AddNoteActivity
            applyCurrentFilter()
        }
    }
}
