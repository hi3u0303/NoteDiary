package com.example.notediary

import android.content.Intent
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.View
import android.widget.*
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.adapter.NoteAdapter
import com.example.notediary.adapter.OnTagsLoadListener
import com.example.notediary.data.Note
import com.example.notediary.data.Tag
import com.example.notediary.data.Priority
import com.example.notediary.data.FilterCriteria
import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.TagViewModel
import com.google.android.material.floatingactionbutton.FloatingActionButton
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*

class CategoryNotesActivity : AppCompatActivity(), OnTagsLoadListener {

    companion object {
        const val EXTRA_CATEGORY_ID = "category_id"
        const val EXTRA_CATEGORY_NAME = "category_name"
        private const val ADD_NOTE_REQUEST_CODE = 1001
    }

    private lateinit var toolbar: androidx.appcompat.widget.Toolbar
    private lateinit var btnBack: ImageButton
    private lateinit var btnViewToggle: ImageButton
    private lateinit var btnMenu: ImageButton
    private lateinit var tvCategoryName: TextView
    private lateinit var tvNoteCount: TextView
    private lateinit var searchContainer: LinearLayout
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: ImageButton
    private lateinit var rvNotes: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var fabAddNote: FloatingActionButton

    private lateinit var noteAdapter: NoteAdapter
    private val noteViewModel: NoteViewModel by viewModels()
    private val tagViewModel: TagViewModel by viewModels()

    private var categoryId: Long = 0
    private var categoryName: String = ""
    private var isGridLayout = false
    private var isSearchVisible = false

    // Filter and sort state
    private var currentFilterCriteria = FilterCriteria.getDefault()
    private var currentFilterLiveData: LiveData<List<Note>>? = null
    private var currentFilterObserver: Observer<List<Note>>? = null
    private var isFilterChanging = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_category_notes)

        // Get category data from intent
        categoryId = intent.getLongExtra(EXTRA_CATEGORY_ID, 0)
        categoryName = intent.getStringExtra(EXTRA_CATEGORY_NAME) ?: ""

        initViews()
        setupToolbar()
        setupRecyclerView()
        setupClickListeners()
        setupSearch()
        observeNotes()
    }

    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        btnBack = findViewById(R.id.btn_back)
        btnViewToggle = findViewById(R.id.btn_view_toggle)
        btnMenu = findViewById(R.id.btn_menu)
        tvCategoryName = findViewById(R.id.tv_category_name)
        tvNoteCount = findViewById(R.id.tv_note_count)
        searchContainer = findViewById(R.id.search_container)
        etSearch = findViewById(R.id.et_search)
        btnClearSearch = findViewById(R.id.btn_clear_search)
        rvNotes = findViewById(R.id.rv_notes)
        emptyStateLayout = findViewById(R.id.empty_state_layout)
        fabAddNote = findViewById(R.id.fab_add_note)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        
        tvCategoryName.text = categoryName
        updateNoteCount(0)
    }

    private fun setupRecyclerView() {
        noteAdapter = NoteAdapter(
            onNoteClick = { note -> onNoteClick(note) },
            onFavoriteClick = { note -> onFavoriteClick(note) },
            onNoteLongClick = { note -> onNoteLongClick(note) },
            tagViewModel = tagViewModel,
            onTagsLoadListener = this,
            coroutineScope = lifecycleScope
        )

        rvNotes.adapter = noteAdapter
        updateRecyclerViewLayout()
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnViewToggle.setOnClickListener {
            toggleViewLayout()
        }

        btnMenu.setOnClickListener {
            showOptionsMenu()
        }

        fabAddNote.setOnClickListener {
            val intent = Intent(this, AddNoteActivity::class.java)
            intent.putExtra("default_category", categoryName)
            startActivityForResult(intent, ADD_NOTE_REQUEST_CODE)
        }

        btnClearSearch.setOnClickListener {
            etSearch.setText("")
            hideSearch()
        }
    }

    private fun setupSearch() {
        etSearch.setOnEditorActionListener { _, _, _ ->
            performSearch()
            true
        }

        etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                performSearch()
            }
        })
    }

    private fun observeNotes() {
        // Clear any existing filter observer first
        clearCurrentFilterObserver()

        noteViewModel.getNotesByCategory(categoryName).observe(this) { notes ->
            // Don't process if we're in the middle of a filter change
            if (isFilterChanging) return@observe

            val filteredNotes = if (etSearch.text.toString().isNotEmpty()) {
                val searchQuery = etSearch.text.toString()
                notes.filter { note ->
                    note.title.contains(searchQuery, ignoreCase = true) ||
                    note.content.contains(searchQuery, ignoreCase = true)
                }
            } else {
                notes
            }

            noteAdapter.submitList(filteredNotes)
            updateNoteCount(filteredNotes.size)
            updateEmptyState(filteredNotes.isEmpty())
        }
    }

    private fun performSearch() {
        observeNotes() // Re-trigger the observer to apply search filter
    }

    private fun showSearch() {
        isSearchVisible = true
        searchContainer.visibility = View.VISIBLE
        etSearch.requestFocus()
        val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.showSoftInput(etSearch, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
    }

    private fun hideSearch() {
        isSearchVisible = false
        searchContainer.visibility = View.GONE
        etSearch.clearFocus()
        val imm = getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(etSearch.windowToken, 0)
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
        val intent = Intent(this, AddNoteActivity::class.java)
        intent.putExtra("note_id", note.id)
        intent.putExtra("is_edit_mode", true)
        startActivityForResult(intent, ADD_NOTE_REQUEST_CODE)
    }

    private fun onFavoriteClick(note: Note) {
        lifecycleScope.launch {
            noteViewModel.updateNote(note.copy(isFavorite = !note.isFavorite))
        }
    }

    private fun onNoteLongClick(note: Note) {
        // Show note options menu
        showNoteOptionsMenu(note)
    }

    private fun showOptionsMenu() {
        val wrapper = ContextThemeWrapper(this, R.style.WhitePopupMenuOverlay)
        val popupMenu = androidx.appcompat.widget.PopupMenu(wrapper, btnMenu)
        popupMenu.menuInflater.inflate(R.menu.category_notes_menu, popupMenu.menu)

        popupMenu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_search -> {
                    if (isSearchVisible) hideSearch() else showSearch()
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
                else -> false
            }
        }
        popupMenu.show()
    }

    private fun showNoteOptionsMenu(note: Note) {
        val wrapper = ContextThemeWrapper(this, R.style.WhitePopupMenuOverlay)
        val popupMenu = androidx.appcompat.widget.PopupMenu(wrapper, rvNotes)
        popupMenu.menuInflater.inflate(R.menu.note_context_menu, popupMenu.menu)

        popupMenu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.menu_edit -> {
                    onNoteClick(note)
                    true
                }
                R.id.menu_favorite -> {
                    onFavoriteClick(note)
                    true
                }
                R.id.menu_archive -> {
                    lifecycleScope.launch {
                        noteViewModel.updateNoteArchiveStatus(note.id, true)
                    }
                    true
                }
                R.id.menu_delete -> {
                    lifecycleScope.launch {
                        noteViewModel.moveToRecycleBin(note.id)
                    }
                    true
                }
                else -> false
            }
        }
        popupMenu.show()
    }

    private fun updateNoteCount(count: Int) {
        tvNoteCount.text = "$count notes"
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        rvNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    override suspend fun getTagsForNote(noteId: Long): List<Tag> {
        return withContext(Dispatchers.IO) {
            try {
                tagViewModel.getTagsForNoteSync(noteId)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    private fun showSortDialog() {
        val sortOptions = arrayOf(
            "Date (Newest first)",
            "Date (Oldest first)",
            "Title (A-Z)",
            "Title (Z-A)",
            "Priority (High to Low)",
            "Priority (Low to High)"
        )

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.sort_notes_title))
            .setItems(sortOptions) { _, which ->
                when (which) {
                    0 -> applySorting("date_desc")
                    1 -> applySorting("date_asc")
                    2 -> applySorting("title_asc")
                    3 -> applySorting("title_desc")
                    4 -> applySorting("priority_desc")
                    5 -> applySorting("priority_asc")
                }
            }
            .show()
    }

    private fun applySorting(sortType: String) {
        // Get current notes from adapter
        val currentNotes = noteAdapter.currentList.toMutableList()

        val sortedNotes = when (sortType) {
            "date_desc" -> currentNotes.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt })
            "date_asc" -> currentNotes.sortedWith(compareByDescending<Note> { it.isPinned }.thenBy { it.updatedAt })
            "title_asc" -> currentNotes.sortedWith(compareByDescending<Note> { it.isPinned }.thenBy { it.title.lowercase() })
            "title_desc" -> currentNotes.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.title.lowercase() })
            "priority_desc" -> currentNotes.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.priority.value })
            "priority_asc" -> currentNotes.sortedWith(compareByDescending<Note> { it.isPinned }.thenBy { it.priority.value })
            else -> currentNotes
        }

        noteAdapter.submitList(sortedNotes)
        updateNoteCount(sortedNotes.size)
        updateEmptyState(sortedNotes.isEmpty())
    }

    private fun showFilterDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_filter, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        // Set dialog window parameters for better display
        dialog.window?.let { window ->
            val layoutParams = window.attributes
            layoutParams.width = (resources.displayMetrics.widthPixels * 0.9).toInt()
            layoutParams.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT
            window.attributes = layoutParams
        }

        // Get dialog components
        val btnClearFilters = dialogView.findViewById<Button>(R.id.btn_clear_filters)
        val btnApplyFilters = dialogView.findViewById<Button>(R.id.btn_apply_filters)

        // Set current filter state
        setCurrentFilterState(dialogView)

        // Clear filters button
        btnClearFilters.setOnClickListener {
            currentFilterCriteria = FilterCriteria.getDefault().copy(category = categoryName)
            setCurrentFilterState(dialogView)
        }

        // Apply filters button
        btnApplyFilters.setOnClickListener {
            val newCriteria = getFilterCriteriaFromDialog(dialogView)
            currentFilterCriteria = newCriteria
            applyAdvancedFilter(newCriteria)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun setCurrentFilterState(dialogView: View) {
        val rgPriority = dialogView.findViewById<RadioGroup>(R.id.rg_priority)
        val rgDateRange = dialogView.findViewById<RadioGroup>(R.id.rg_date_range)
        val cbFavoritesOnly = dialogView.findViewById<CheckBox>(R.id.cb_favorites_only)
        val cbPinnedOnly = dialogView.findViewById<CheckBox>(R.id.cb_pinned_only)
        val cbWithReminders = dialogView.findViewById<CheckBox>(R.id.cb_with_reminders)
        val cbWithAudio = dialogView.findViewById<CheckBox>(R.id.cb_with_audio)

        // Set priority
        when (currentFilterCriteria.priority) {
            Priority.URGENT -> rgPriority.check(R.id.rb_urgent)
            Priority.HIGH -> rgPriority.check(R.id.rb_high)
            Priority.MEDIUM -> rgPriority.check(R.id.rb_medium)
            Priority.LOW -> rgPriority.check(R.id.rb_low)
            else -> rgPriority.check(R.id.rb_all_priorities)
        }

        // Set date range
        when (currentFilterCriteria.dateRange) {
            FilterCriteria.DateRange.TODAY -> rgDateRange.check(R.id.rb_today)
            FilterCriteria.DateRange.THIS_WEEK -> rgDateRange.check(R.id.rb_this_week)
            FilterCriteria.DateRange.THIS_MONTH -> rgDateRange.check(R.id.rb_this_month)
            else -> rgDateRange.check(R.id.rb_all_dates)
        }

        // Set checkboxes
        cbFavoritesOnly.isChecked = currentFilterCriteria.favoritesOnly
        cbPinnedOnly.isChecked = currentFilterCriteria.pinnedOnly
        cbWithReminders.isChecked = currentFilterCriteria.withReminders
        cbWithAudio.isChecked = currentFilterCriteria.withAudio
    }

    private fun getFilterCriteriaFromDialog(dialogView: View): FilterCriteria {
        val rgPriority = dialogView.findViewById<RadioGroup>(R.id.rg_priority)
        val rgDateRange = dialogView.findViewById<RadioGroup>(R.id.rg_date_range)
        val cbFavoritesOnly = dialogView.findViewById<CheckBox>(R.id.cb_favorites_only)
        val cbPinnedOnly = dialogView.findViewById<CheckBox>(R.id.cb_pinned_only)
        val cbWithReminders = dialogView.findViewById<CheckBox>(R.id.cb_with_reminders)
        val cbWithAudio = dialogView.findViewById<CheckBox>(R.id.cb_with_audio)

        // Get priority
        val priority = when (rgPriority.checkedRadioButtonId) {
            R.id.rb_urgent -> Priority.URGENT
            R.id.rb_high -> Priority.HIGH
            R.id.rb_medium -> Priority.MEDIUM
            R.id.rb_low -> Priority.LOW
            else -> null
        }

        // Get date range
        val dateRange = when (rgDateRange.checkedRadioButtonId) {
            R.id.rb_today -> FilterCriteria.DateRange.TODAY
            R.id.rb_this_week -> FilterCriteria.DateRange.THIS_WEEK
            R.id.rb_this_month -> FilterCriteria.DateRange.THIS_MONTH
            else -> FilterCriteria.DateRange.ALL
        }

        return FilterCriteria(
            category = categoryName, // Always filter by current category
            priority = priority,
            favoritesOnly = cbFavoritesOnly.isChecked,
            pinnedOnly = cbPinnedOnly.isChecked,
            withReminders = cbWithReminders.isChecked,
            withAudio = cbWithAudio.isChecked,
            dateRange = dateRange
        )
    }

    private fun applyAdvancedFilter(criteria: FilterCriteria) {
        // Set flag to prevent search interference
        isFilterChanging = true

        // Clear current filter observer
        clearCurrentFilterObserver()

        // Get base LiveData based on criteria
        val baseLiveData = getFilteredLiveData(criteria)

        // Create observer that applies additional filtering
        val filterObserver = Observer<List<Note>> { notes ->
            val filteredNotes = applyAdditionalFilters(notes, criteria)

            // Apply search filter if needed
            val finalNotes = if (etSearch.text.toString().isNotEmpty()) {
                val searchQuery = etSearch.text.toString()
                filteredNotes.filter { note ->
                    note.title.contains(searchQuery, ignoreCase = true) ||
                    note.content.contains(searchQuery, ignoreCase = true)
                }
            } else {
                filteredNotes
            }

            noteAdapter.submitList(finalNotes)
            updateNoteCount(finalNotes.size)
            updateEmptyState(finalNotes.isEmpty())
        }

        // Store references and observe
        currentFilterLiveData = baseLiveData
        currentFilterObserver = filterObserver
        baseLiveData.observe(this, filterObserver)

        // Reset flag after filter change is complete
        isFilterChanging = false
    }

    private fun getFilteredLiveData(criteria: FilterCriteria): LiveData<List<Note>> {
        return when {
            // Priority-specific filters for this category
            criteria.priority != null -> {
                noteViewModel.getNotesByCategoryAndPriority(categoryName, criteria.priority)
            }
            // Special filters
            criteria.pinnedOnly -> {
                noteViewModel.getPinnedNotes()
            }
            criteria.favoritesOnly -> {
                noteViewModel.getFavoriteNotes()
            }
            criteria.withReminders -> {
                noteViewModel.getNotesWithReminders()
            }
            criteria.withAudio -> {
                noteViewModel.getNotesWithAudio()
            }
            // Default: category notes
            else -> {
                noteViewModel.getNotesByCategory(categoryName)
            }
        }
    }

    private fun applyAdditionalFilters(notes: List<Note>, criteria: FilterCriteria): List<Note> {
        var filteredNotes = notes

        // Filter by category (ensure we only show notes from current category)
        filteredNotes = filteredNotes.filter { it.category == categoryName }

        // Apply date range filter
        if (criteria.dateRange != FilterCriteria.DateRange.ALL) {
            val startDate = FilterCriteria.getDateRangeStart(criteria.dateRange)
            val endDate = FilterCriteria.getDateRangeEnd(criteria.dateRange)

            if (startDate != null && endDate != null) {
                filteredNotes = filteredNotes.filter { note ->
                    val noteTime = note.createdAt.time
                    noteTime >= startDate && noteTime <= endDate
                }
            }
        }

        // Apply additional boolean filters if not already handled by LiveData
        if (criteria.favoritesOnly && currentFilterLiveData != noteViewModel.getFavoriteNotes()) {
            filteredNotes = filteredNotes.filter { it.isFavorite }
        }

        if (criteria.pinnedOnly && currentFilterLiveData != noteViewModel.getPinnedNotes()) {
            filteredNotes = filteredNotes.filter { it.isPinned }
        }

        if (criteria.withReminders && currentFilterLiveData != noteViewModel.getNotesWithReminders()) {
            filteredNotes = filteredNotes.filter { it.reminderDateTime != null }
        }

        if (criteria.withAudio && currentFilterLiveData != noteViewModel.getNotesWithAudio()) {
            filteredNotes = filteredNotes.filter { !it.audioPath.isNullOrEmpty() }
        }

        return filteredNotes.sortedWith(compareByDescending<Note> { it.isPinned }.thenByDescending { it.updatedAt })
    }

    private fun clearCurrentFilterObserver() {
        currentFilterLiveData?.let { liveData ->
            currentFilterObserver?.let { observer ->
                liveData.removeObserver(observer)
            }
        }
        currentFilterLiveData = null
        currentFilterObserver = null
    }

    private fun refreshCurrentView() {
        if (currentFilterCriteria != FilterCriteria.getDefault().copy(category = categoryName)) {
            // Apply current filter
            applyAdvancedFilter(currentFilterCriteria)
        } else {
            // Default view - just observe category notes
            observeNotes()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ADD_NOTE_REQUEST_CODE && resultCode == RESULT_OK) {
            // Refresh notes list
            refreshCurrentView()
        }
    }
}
