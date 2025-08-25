package com.example.notediary.ui

import android.content.Context
import android.content.Intent
import android.view.ContextThemeWrapper
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.AddNoteActivity
import com.example.notediary.R
import com.example.notediary.adapter.NoteAdapter
import com.example.notediary.adapter.OnTagsLoadListener
import com.example.notediary.data.Note
import com.example.notediary.data.Tag

import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.TagViewModel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TagNotesActivity : AppCompatActivity(), OnTagsLoadListener {

    private lateinit var tvTagName: TextView
    private lateinit var tvNoteCount: TextView
    private lateinit var btnBack: ImageButton
    private lateinit var btnViewToggle: ImageButton
    private lateinit var btnMenu: ImageButton
    private lateinit var searchContainer: LinearLayout
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: ImageButton
    private lateinit var rvNotes: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout

    // Selection action bar components
    private lateinit var selectionActionBar: LinearLayout
    private lateinit var tvSelectionCount: TextView
    private lateinit var btnDeleteSelected: ImageButton
    private lateinit var btnSelectAll: ImageButton
    private lateinit var btnCancelSelection: Button

    private lateinit var noteViewModel: NoteViewModel
    private lateinit var tagViewModel: TagViewModel
    private lateinit var noteAdapter: NoteAdapter

    private var currentTag: Tag? = null
    private var isGridLayout = false
    private var allNotes = listOf<Note>()
    private var isSearchVisible = false
    private var currentSearchQuery = ""
    private var isSelectionMode = false
    private val selectedNotes = mutableSetOf<Long>()

    companion object {
        const val EXTRA_TAG_ID = "tag_id"
        const val EXTRA_TAG_NAME = "tag_name"
        private const val ADD_NOTE_REQUEST_CODE = 1001
        private const val TAG = "TagNotesActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tag_notes)

        initViews()
        setupViewModels()
        setupRecyclerView()
        setupClickListeners()
        setupSearchFunctionality()
        loadTagData()
    }

    private fun initViews() {
        tvTagName = findViewById(R.id.tv_tag_name)
        tvNoteCount = findViewById(R.id.tv_note_count)
        btnBack = findViewById(R.id.btn_back)
        btnViewToggle = findViewById(R.id.btn_view_toggle)
        btnMenu = findViewById(R.id.btn_menu)
        searchContainer = findViewById(R.id.search_container)
        etSearch = findViewById(R.id.et_search)
        btnClearSearch = findViewById(R.id.btn_clear_search)
        rvNotes = findViewById(R.id.rv_notes)
        emptyStateLayout = findViewById(R.id.empty_state_layout)

        // Initialize selection action bar components
        selectionActionBar = findViewById(R.id.selection_action_bar)
        tvSelectionCount = findViewById(R.id.tv_selection_count)
        btnDeleteSelected = findViewById(R.id.btn_delete_selected)
        btnSelectAll = findViewById(R.id.btn_select_all)
        btnCancelSelection = findViewById(R.id.btn_cancel_selection)
    }

    private fun setupViewModels() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
        tagViewModel = ViewModelProvider(this)[TagViewModel::class.java]
    }

    private fun setupRecyclerView() {
        noteAdapter = NoteAdapter(
            onNoteClick = { note -> onNoteClick(note) },
            onFavoriteClick = { note -> onFavoriteClick(note) },
            onNoteLongClick = { note -> onNoteLongClick(note) },
            tagViewModel = tagViewModel,
            onTagsLoadListener = this,
            coroutineScope = CoroutineScope(Dispatchers.Main),
            onSelectionChanged = { count -> onSelectionChanged(count) }
        )

        rvNotes.adapter = noteAdapter
        updateRecyclerViewLayout()
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            if (isSelectionMode) {
                exitSelectionMode()
            } else if (isSearchVisible) {
                hideSearch()
            } else {
                finish()
            }
        }

        btnViewToggle.setOnClickListener {
            toggleViewLayout()
        }

        btnMenu.setOnClickListener { view ->
            showMenuOptions(view)
        }

        // Setup selection action bar click listeners
        btnDeleteSelected.setOnClickListener {
            deleteSelectedItems()
        }

        btnSelectAll.setOnClickListener {
            selectAllNotes()
        }

        btnCancelSelection.setOnClickListener {
            exitSelectionMode()
        }
    }

    private fun setupSearchFunctionality() {
        // Search text watcher
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                currentSearchQuery = s?.toString() ?: ""
                filterNotes()
            }
        })

        // Clear search button
        btnClearSearch.setOnClickListener {
            etSearch.text.clear()
            hideSearch()
        }

        // Search action on keyboard
        etSearch.setOnEditorActionListener { _, _, _ ->
            filterNotes()
            true
        }
    }

    private fun showMenuOptions(view: View) {
        val wrapper = ContextThemeWrapper(this, R.style.WhitePopupMenuOverlay)
        val popup = PopupMenu(wrapper, view)

        if (isSelectionMode && selectedNotes.isNotEmpty()) {
            // Show delete option when items are selected
            popup.menu.add(0, R.id.action_delete_selected, 0, "Delete selected")
                .setIcon(R.drawable.ic_delete)
        } else {
            // Show normal menu
            popup.menuInflater.inflate(R.menu.menu_tag_notes, popup.menu)
        }

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_search -> {
                    toggleSearch()
                    true
                }
                R.id.action_select_delete -> {
                    toggleSelectionMode()
                    true
                }
                R.id.action_delete_selected -> {
                    deleteSelectedItems()
                    true
                }
                else -> false
            }
        }

        popup.show()
    }

    private fun toggleSearch() {
        if (isSearchVisible) {
            hideSearch()
        } else {
            showSearch()
        }
    }

    private fun showSearch() {
        isSearchVisible = true
        searchContainer.visibility = View.VISIBLE
        etSearch.requestFocus()

        // Show keyboard
        val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.showSoftInput(etSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
    }

    private fun hideSearch() {
        isSearchVisible = false
        searchContainer.visibility = View.GONE
        currentSearchQuery = ""
        etSearch.text.clear()

        // Hide keyboard
        val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(etSearch.windowToken, 0)

        // Show all notes
        filterNotes()
    }

    private fun filterNotes() {
        if (currentSearchQuery.isEmpty()) {
            // Show all notes
            noteAdapter.submitList(allNotes)
            updateEmptyState(allNotes.isEmpty())
        } else {
            // Filter notes by search query
            val filteredNotes = allNotes.filter { note ->
                note.title.contains(currentSearchQuery, ignoreCase = true) ||
                note.content.contains(currentSearchQuery, ignoreCase = true)
            }
            noteAdapter.submitList(filteredNotes)
            updateEmptyState(filteredNotes.isEmpty())
        }
    }













    private fun toggleSelectionMode() {
        if (isSelectionMode) {
            exitSelectionMode()
        } else {
            enterSelectionMode()
        }
    }

    private fun enterSelectionMode() {
        isSelectionMode = true
        selectedNotes.clear()

        // Show selection action bar
        selectionActionBar.visibility = View.VISIBLE

        // Update adapter to show checkboxes
        noteAdapter.setSelectionMode(true)
        noteAdapter.notifyDataSetChanged()

        // Update UI
        updateSelectionUI()
        Toast.makeText(this, "Selection mode: Tap items to select", Toast.LENGTH_SHORT).show()
    }

    private fun exitSelectionMode() {
        isSelectionMode = false
        selectedNotes.clear()

        // Hide selection action bar
        selectionActionBar.visibility = View.GONE

        // Update adapter to hide checkboxes
        noteAdapter.setSelectionMode(false)
        noteAdapter.notifyDataSetChanged()

        // Restore original title
        updateTitle()
    }



    private fun updateTitle() {
        if (!isSelectionMode) {
            currentTag?.let { tag ->
                tvTagName.text = "#${tag.name}"
            }
        }
    }

    private fun updateSelectionUI() {
        val count = selectedNotes.size
        tvSelectionCount.text = if (count == 1) "1 selected" else "$count selected"
        btnDeleteSelected.isEnabled = count > 0
    }

    private fun selectAllNotes() {
        // Get all visible notes and select them
        val allNotes = noteAdapter.currentList
        allNotes.forEach { note ->
            if (!noteAdapter.isNoteSelected(note.id)) {
                noteAdapter.toggleNoteSelection(note.id)
            }
        }
        noteAdapter.notifyDataSetChanged()

        // Update selectedNotes set
        selectedNotes.clear()
        selectedNotes.addAll(noteAdapter.getSelectedNotes())
        updateSelectionUI()
    }

    private fun onSelectionChanged(count: Int) {
        // Sync selectedNotes with adapter's selection
        selectedNotes.clear()
        selectedNotes.addAll(noteAdapter.getSelectedNotes())

        // Update UI
        updateSelectionUI()
    }

    private fun deleteSelectedItems() {
        val selectedNoteIds = noteAdapter.getSelectedNotes()
        if (selectedNoteIds.isEmpty()) {
            Toast.makeText(this, "No items selected", Toast.LENGTH_SHORT).show()
            return
        }

        // Show confirmation dialog
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Delete Selected Items")
            .setMessage("Are you sure you want to delete ${selectedNoteIds.size} selected items?")
            .setPositiveButton("Delete") { _, _ ->
                // Delete selected notes
                lifecycleScope.launch {
                    try {
                        selectedNoteIds.forEach { noteId ->
                            noteViewModel.moveToRecycleBin(noteId)
                        }
                        Toast.makeText(this@TagNotesActivity, "${selectedNoteIds.size} items deleted", Toast.LENGTH_SHORT).show()

                        // Exit selection mode and refresh
                        exitSelectionMode()
                        loadTagData()
                    } catch (e: Exception) {
                        Toast.makeText(this@TagNotesActivity, "Error deleting items: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadTagData() {
        val tagId = intent.getLongExtra(EXTRA_TAG_ID, -1L)
        val tagName = intent.getStringExtra(EXTRA_TAG_NAME)

        Log.d(TAG, "Loading tag data - ID: $tagId, Name: $tagName")

        if (tagId != -1L && !tagName.isNullOrEmpty()) {
            // Load tag from database
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val tag = tagViewModel.getTagById(tagId)
                    withContext(Dispatchers.Main) {
                        if (tag != null) {
                            currentTag = tag
                            updateTagInfo(tag)
                            observeNotes() // Start observing notes after tag is loaded
                        } else {
                            // Fallback to passed tag name
                            tvTagName.text = "#$tagName"
                            updateNoteCount(0)
                            // Try to observe notes with fallback approach
                            observeNotesWithFallback(tagId)
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        tvTagName.text = "#$tagName"
                        updateNoteCount(0)
                        // Try to observe notes with fallback approach
                        observeNotesWithFallback(tagId)
                    }
                }
            }
        } else {
            finish() // Invalid data, close activity
        }
    }

    private fun updateTagInfo(tag: Tag) {
        tvTagName.text = "#${tag.name}"
        
        // Load note count for this tag
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val count = tagViewModel.getNoteCountForTagSync(tag.id)
                withContext(Dispatchers.Main) {
                    updateNoteCount(count)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    updateNoteCount(0)
                }
            }
        }
    }

    private fun updateNoteCount(count: Int) {
        val countText = when (count) {
            0 -> "No notes"
            1 -> "1 note"
            else -> "$count notes"
        }
        tvNoteCount.text = countText
    }

    private fun observeNotes() {
        currentTag?.let { tag ->
            Log.d(TAG, "Starting to observe notes for tag: ${tag.name} (ID: ${tag.id})")
            tagViewModel.getNotesForTag(tag.id).observe(this) { notes ->
                Log.d(TAG, "Received ${notes.size} notes for tag ${tag.name}")
                val filteredNotes = notes.filter { !it.isDeleted }
                Log.d(TAG, "After filtering: ${filteredNotes.size} notes")

                // Store all notes for search functionality
                allNotes = filteredNotes

                // Apply current search filter
                filterNotes()
                updateNoteCount(filteredNotes.size)
            }
        }
    }

    private fun observeNotesWithFallback(tagId: Long) {
        // Fallback method when tag object is not available but we have tagId
        tagViewModel.getNotesForTag(tagId).observe(this) { notes ->
            val filteredNotes = notes.filter { !it.isDeleted }

            // Store all notes for search functionality
            allNotes = filteredNotes

            // Apply current search filter
            filterNotes()
            updateNoteCount(filteredNotes.size)
        }
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        rvNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    private fun toggleViewLayout() {
        isGridLayout = !isGridLayout
        updateRecyclerViewLayout()
        
        // Update button icon
        val iconRes = if (isGridLayout) R.drawable.ic_view_list else R.drawable.ic_view_grid
        btnViewToggle.setImageResource(iconRes)
    }

    private fun updateRecyclerViewLayout() {
        rvNotes.layoutManager = if (isGridLayout) {
            GridLayoutManager(this, 2)
        } else {
            LinearLayoutManager(this)
        }
        noteAdapter.setViewType(if (isGridLayout) NoteAdapter.VIEW_TYPE_GRID else NoteAdapter.VIEW_TYPE_LIST)
    }

    private fun onNoteClick(note: Note) {
        if (isSelectionMode) {
            // Toggle selection
            if (selectedNotes.contains(note.id)) {
                selectedNotes.remove(note.id)
            } else {
                selectedNotes.add(note.id)
            }
            updateTitle()
            noteAdapter.notifyDataSetChanged()
        } else {
            // Normal click - open note for editing
            val intent = Intent(this, AddNoteActivity::class.java)
            intent.putExtra("note_id", note.id)
            intent.putExtra("is_edit_mode", true)
            startActivityForResult(intent, ADD_NOTE_REQUEST_CODE)
        }
    }

    private fun onFavoriteClick(note: Note) {
        noteViewModel.toggleFavorite(note)
    }

    private fun onNoteLongClick(note: Note) {
        // Handle long click - could show context menu
        Toast.makeText(this, "Long clicked: ${note.title}", Toast.LENGTH_SHORT).show()
    }

    // Implementation of OnTagsLoadListener
    override suspend fun getTagsForNote(noteId: Long): List<Tag> {
        return withContext(Dispatchers.IO) {
            try {
                tagViewModel.getTagsForNoteSync(noteId)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ADD_NOTE_REQUEST_CODE && resultCode == RESULT_OK) {
            // Refresh the list when returning from AddNoteActivity
            // The LiveData will automatically update, but we can also refresh tag info
            currentTag?.let { tag ->
                updateTagInfo(tag)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh data when returning to this activity
        currentTag?.let { tag ->
            updateTagInfo(tag)
        }
    }

    override fun onPause() {
        super.onPause()
        // Automatically exit selection mode when leaving TagNotesActivity
        if (isSelectionMode) {
            exitSelectionMode()
        }
    }

    override fun onBackPressed() {
        if (isSelectionMode) {
            exitSelectionMode()
        } else if (isSearchVisible) {
            hideSearch()
        } else {
            super.onBackPressed()
        }
    }
}
