package com.example.notediary

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper

import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import android.widget.EditText
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager
import com.example.notediary.adapter.NoteAdapter
import com.example.notediary.adapter.OnTagsLoadListener
import com.example.notediary.data.Note
import com.example.notediary.data.Tag
import com.example.notediary.ui.ArchiveActivity
import com.example.notediary.ui.CalendarActivity
import com.example.notediary.ui.FavoriteActivity
import com.example.notediary.ui.RecycleBinActivity
import com.example.notediary.ui.ReminderActivity
import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.CategoryViewModel
import com.example.notediary.viewmodel.TagViewModel
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.google.android.material.floatingactionbutton.FloatingActionButton
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.LiveData
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity(), OnTagsLoadListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var customNavDrawer: LinearLayout
    private lateinit var toolbar: Toolbar
    private lateinit var btnViewGrid: ImageButton
    private lateinit var btnViewList: ImageButton
    private lateinit var btnPopupMenu: ImageButton
    private lateinit var searchContainer: android.widget.LinearLayout
    private lateinit var searchEditText: EditText
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var fabAddNote: FloatingActionButton

    // Filter buttons
    private lateinit var btnFilterAll: Button
    private lateinit var btnFilterWork: Button
    private lateinit var btnFilterPersonal: Button
    private lateinit var btnFilterOther: Button
    private lateinit var btnBookmark: ImageButton
    private lateinit var categoryButtonsContainer: LinearLayout

    // Keep track of dynamic category buttons
    private val dynamicCategoryButtons = mutableMapOf<String, Button>()

    private lateinit var noteViewModel: NoteViewModel
    private lateinit var categoryViewModel: CategoryViewModel
    private lateinit var tagViewModel: TagViewModel
    private lateinit var noteAdapter: NoteAdapter

    private var isGridView = true // true = grid view, false = list view

    // Keep track of current filter observer to avoid multiple subscriptions
    private var currentFilterObserver: androidx.lifecycle.Observer<List<Note>>? = null
    private var currentFilterLiveData: LiveData<List<Note>>? = null
    private var currentFilterType: String = "All" // Track current filter: "All" or category name
    private var isFilterChanging: Boolean = false // Flag to prevent search interference during filter changes

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        setupViews()
        setupDrawer()
        setupToolbarButtons()
        setupViewModel()
        setupRecyclerView()
        setupSearchView()
        setupFAB()
        setupViewSwitchButtons()
        setupFilterButtons()
        setupBackPressedCallback()

        // Set default filter to "All" and ensure currentFilterType is synchronized
        setActiveFilter(btnFilterAll)
        filterNotesByCategory("All")

        // Set "All notes" as selected in navigation drawer
        // This will be handled in setupCustomNavigation()


    }

    private fun setupViews() {
        try {
            toolbar = findViewById(R.id.toolbar) ?: throw IllegalStateException("toolbar not found")
            drawerLayout = findViewById(R.id.drawer_layout) ?: throw IllegalStateException("drawer_layout not found")
            customNavDrawer = findViewById(R.id.nav_view) ?: throw IllegalStateException("nav_view not found")
            btnViewGrid = findViewById(R.id.btn_view_grid) ?: throw IllegalStateException("btn_view_grid not found")
            btnViewList = findViewById(R.id.btn_view_list) ?: throw IllegalStateException("btn_view_list not found")
            btnPopupMenu = findViewById(R.id.btn_popup_menu) ?: throw IllegalStateException("btn_popup_menu not found")
            searchContainer = findViewById(R.id.search_container) ?: throw IllegalStateException("search_container not found")
            searchEditText = findViewById(R.id.search_edit_text) ?: throw IllegalStateException("search_edit_text not found")
            recyclerView = findViewById(R.id.recycler_view_notes) ?: throw IllegalStateException("recycler_view_notes not found")
            emptyState = findViewById(R.id.empty_state) ?: throw IllegalStateException("empty_state not found")
            fabAddNote = findViewById(R.id.fab_add_note) ?: throw IllegalStateException("fab_add_note not found")

            // Filter buttons
            btnFilterAll = findViewById(R.id.btn_filter_all) ?: throw IllegalStateException("btn_filter_all not found")
            btnFilterWork = findViewById(R.id.btn_filter_work) ?: throw IllegalStateException("btn_filter_work not found")
            btnFilterPersonal = findViewById(R.id.btn_filter_personal) ?: throw IllegalStateException("btn_filter_personal not found")
            btnFilterOther = findViewById(R.id.btn_filter_other) ?: throw IllegalStateException("btn_filter_other not found")
            btnBookmark = findViewById(R.id.btn_bookmark) ?: throw IllegalStateException("btn_bookmark not found")

            // Category buttons container - find the LinearLayout inside HorizontalScrollView
            val horizontalScrollView = findViewById<android.widget.HorizontalScrollView>(R.id.horizontal_scroll_view)
            categoryButtonsContainer = horizontalScrollView?.findViewById(R.id.category_buttons_container)
                ?: throw IllegalStateException("category_buttons_container not found")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error in setupViews: ${e.message}")
            throw e
        }

        setSupportActionBar(toolbar)
        setupCustomNavigation()
    }

    private fun setupDrawer() {
        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
    }

    private fun setupCustomNavigation() {
        // Setup click listeners for navigation items
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_all_notes).setOnClickListener {
            onNavigationItemSelected("nav_all_notes")
        }
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_calendar).setOnClickListener {
            onNavigationItemSelected("nav_calendar")
        }
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_reminder).setOnClickListener {
            onNavigationItemSelected("nav_reminder")
        }
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_archive).setOnClickListener {
            onNavigationItemSelected("nav_archive")
        }
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_recycle_bin).setOnClickListener {
            onNavigationItemSelected("nav_recycle_bin")
        }
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_favorite).setOnClickListener {
            onNavigationItemSelected("nav_favorite")
        }

        customNavDrawer.findViewById<LinearLayout>(R.id.nav_categorite).setOnClickListener {
            onNavigationItemSelected("nav_categorite")
        }
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_tags).setOnClickListener {
            onNavigationItemSelected("nav_tags")
        }
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_widgets).setOnClickListener {
            onNavigationItemSelected("nav_widgets")
        }
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_backup).setOnClickListener {
            onNavigationItemSelected("nav_backup")
        }
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_settings).setOnClickListener {
            onNavigationItemSelected("nav_settings")
        }
        customNavDrawer.findViewById<LinearLayout>(R.id.nav_personal_info).setOnClickListener {
            onNavigationItemSelected("nav_personal_info")
        }
    }

    private fun setupToolbarButtons() {
        // Setup popup menu button
        btnPopupMenu.setOnClickListener { view ->
            showPopupMenu(view)
        }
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

        recyclerView.adapter = noteAdapter
        updateRecyclerViewLayout()
    }

    private fun setupSearchView() {
        // Clear focus initially to prevent auto-focus
        searchEditText.clearFocus()

        // Make the entire search container clickable
        searchContainer.setOnClickListener {
            searchEditText.requestFocus()
            // Show keyboard with delay to ensure proper layout
            searchEditText.postDelayed({
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.showSoftInput(searchEditText, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            }, 100)
        }

        // Handle text changes in EditText
        searchEditText.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Only handle search if we're not in the middle of changing filters
                if (!isFilterChanging) {
                    handleSearch(s?.toString() ?: "")
                }
            }

            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        // Handle search action on keyboard
        searchEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                // Clear focus and hide keyboard
                searchEditText.clearFocus()
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.hideSoftInputFromWindow(searchEditText.windowToken, 0)
                true
            } else {
                false
            }
        }

        // Handle focus changes
        searchEditText.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                // Hide keyboard when losing focus
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.hideSoftInputFromWindow(searchEditText.windowToken, 0)
            }
        }
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
        categoryViewModel = ViewModelProvider(this)[CategoryViewModel::class.java]
        tagViewModel = ViewModelProvider(this)[TagViewModel::class.java]

        noteViewModel.searchResults.observe(this) { notes ->
            noteAdapter.submitList(notes)
            updateEmptyState(notes.isEmpty())
        }

        // Observe categories to keep the list updated and add new buttons
        categoryViewModel.allCategories.observe(this) { categories ->
            updateCategoryButtons(categories)
        }
    }

    private fun setupFAB() {
        fabAddNote.setOnClickListener {
            val intent = Intent(this, AddNoteActivity::class.java)
            startActivityForResult(intent, ADD_NOTE_REQUEST_CODE)
        }
    }

    private fun setupViewSwitchButtons() {
        btnViewGrid.setOnClickListener {
            switchToGridView()
        }

        btnViewList.setOnClickListener {
            switchToListView()
        }
    }

    private fun switchToGridView() {
        // Update button backgrounds and icons
        btnViewGrid.setBackgroundResource(R.drawable.view_switch_active)
        btnViewGrid.setImageResource(R.drawable.ic_view_grid)
        btnViewList.setBackgroundResource(R.drawable.view_switch_inactive)
        btnViewList.setImageResource(R.drawable.ic_view_list)

        // Switch RecyclerView to staggered grid layout
        recyclerView.layoutManager = StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL)
        noteAdapter.setViewType(NoteAdapter.VIEW_TYPE_GRID)

        // Update isGridView state
        isGridView = true
    }

    private fun switchToListView() {
        // Update button backgrounds and icons
        btnViewGrid.setBackgroundResource(R.drawable.view_switch_inactive)
        btnViewGrid.setImageResource(R.drawable.ic_view_grid_inactive)
        btnViewList.setBackgroundResource(R.drawable.view_switch_active)
        btnViewList.setImageResource(R.drawable.ic_view_list_active)

        // Switch RecyclerView to linear layout
        recyclerView.layoutManager = LinearLayoutManager(this)
        noteAdapter.setViewType(NoteAdapter.VIEW_TYPE_LIST)

        // Update isGridView state
        isGridView = false
    }

    private fun setupFilterButtons() {
        btnFilterAll.setOnClickListener {
            setActiveFilter(btnFilterAll)
            filterNotesByCategory("All")
        }

        btnFilterWork.setOnClickListener {
            setActiveFilter(btnFilterWork)
            filterNotesByCategory("Work")
        }

        btnFilterPersonal.setOnClickListener {
            setActiveFilter(btnFilterPersonal)
            filterNotesByCategory("Personal")
        }

        btnFilterOther.setOnClickListener {
            setActiveFilter(btnFilterOther)
            filterNotesByCategory("Other")
        }



        btnBookmark.setOnClickListener {
            showQuickAddCategoryDialog()
        }
    }

    private fun setActiveFilter(activeButton: Button?) {
        // List of all static filter buttons
        val staticFilterButtons = listOf(
            btnFilterAll, btnFilterWork, btnFilterPersonal, btnFilterOther
        )

        // Reset all static buttons to inactive
        staticFilterButtons.forEach { button ->
            button.setBackgroundResource(R.drawable.bg_filter_inactive)
            button.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        }

        // Reset all dynamic buttons to inactive
        dynamicCategoryButtons.values.forEach { button ->
            button.setBackgroundResource(R.drawable.bg_filter_inactive)
            button.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        }

        // Set active button if provided
        activeButton?.let {
            it.setBackgroundResource(R.drawable.bg_filter_active)
            it.setTextColor(ContextCompat.getColor(this, R.color.white))
        }
    }

    private fun filterNotesByCategory(category: String) {
        // Set flag to prevent search interference
        isFilterChanging = true

        // Always clear current filter observer first to ensure clean state
        clearCurrentFilterObserver()

        // Update current filter type
        currentFilterType = category

        if (category == "All") {
            // Show all notes using the main search results observer
            noteViewModel.searchNotes(searchEditText.text.toString())
        } else {
            // Filter by specific category using common observer setup
            setupFilterObserver(noteViewModel.getNotesByCategory(category), category)
        }

        // Reset flag after filter change is complete
        isFilterChanging = false
    }



    /**
     * Handle search with respect to current filter
     */
    private fun handleSearch(query: String) {
        when (currentFilterType) {
            "All" -> {
                // Use the main search results observer for "All" filter
                noteViewModel.searchNotes(query)
            }
            else -> {
                // Re-apply category filter directly
                refreshCategoryFilter(currentFilterType)
            }
        }
    }

    /**
     * Refresh the current view without changing filter type
     * This method directly refreshes the current filter without going through handleSearch
     */
    private fun refreshCurrentView() {
        // Temporarily disable search interference
        isFilterChanging = true

        when (currentFilterType) {
            "All" -> {
                // For "All" filter, use the main search observer directly
                noteViewModel.searchNotes(searchEditText.text.toString())
            }
            else -> {
                // Re-apply category filter directly
                refreshCategoryFilter(currentFilterType)
            }
        }

        // Re-enable search after a short delay
        Handler(Looper.getMainLooper()).postDelayed({
            isFilterChanging = false
        }, 100)
    }



    /**
     * Refresh category filter without going through the main filter logic
     */
    private fun refreshCategoryFilter(category: String) {
        setupFilterObserver(noteViewModel.getNotesByCategory(category), category)
    }

    /**
     * Common method to setup filter observer with search support
     */
    private fun setupFilterObserver(liveData: LiveData<List<Note>>, filterName: String) {
        // Clear existing observer
        clearCurrentFilterObserver()

        // Create new observer
        val observer = androidx.lifecycle.Observer<List<Note>> { notes ->
            val filteredNotes = if (searchEditText.text.toString().isNotEmpty()) {
                notes.filter { note ->
                    note.title.contains(searchEditText.text.toString(), ignoreCase = true) ||
                    note.content.contains(searchEditText.text.toString(), ignoreCase = true)
                }
            } else {
                notes
            }
            noteAdapter.submitList(filteredNotes)
        }

        // Store references and observe
        currentFilterLiveData = liveData
        currentFilterObserver = observer
        liveData.observe(this, observer)
    }

    /**
     * Helper method to clear current filter observer to prevent multiple subscriptions
     */
    private fun clearCurrentFilterObserver() {
        currentFilterObserver?.let { observer ->
            currentFilterLiveData?.removeObserver(observer)
        }
        currentFilterObserver = null
        currentFilterLiveData = null
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up filter observer to prevent memory leaks
        clearCurrentFilterObserver()
    }

    companion object {
        private const val ADD_NOTE_REQUEST_CODE = 1001
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ADD_NOTE_REQUEST_CODE && resultCode == RESULT_OK) {
            // Refresh the current view to show new note while maintaining filter state
            refreshCurrentView()
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh data when returning to MainActivity while maintaining filter state
        refreshCurrentView()
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean {
        if (ev?.action == android.view.MotionEvent.ACTION_DOWN) {
            val v = currentFocus
            if (v is EditText) {
                val outRect = android.graphics.Rect()
                v.getGlobalVisibleRect(outRect)
                if (!outRect.contains(ev.rawX.toInt(), ev.rawY.toInt())) {
                    v.clearFocus()
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                    imm.hideSoftInputFromWindow(v.windowToken, 0)
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        if (isEmpty) {
            recyclerView.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
        }
    }

    private fun showQuickAddCategoryDialog() {
        val editText = EditText(this).apply {
            hint = "Enter new category name"
            setPadding(32, 32, 32, 32)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_primary))
            setHintTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_secondary))
        }

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Quick Add Category")
        builder.setMessage("Create a new category:")
        builder.setView(editText)

        builder.setPositiveButton("Add") { _, _ ->
            val categoryName = editText.text.toString().trim()
            if (categoryName.isNotEmpty()) {
                addNewCategory(categoryName)
            } else {
                Toast.makeText(this, "Please enter a category name", Toast.LENGTH_SHORT).show()
            }
        }

        builder.setNegativeButton("Cancel", null)

        val dialog = builder.show()

        // Show keyboard automatically
        editText.requestFocus()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun addNewCategory(categoryName: String) {
        // Check if category already exists by getting current value
        val currentCategories = categoryViewModel.allCategories.value
        val existingCategory = currentCategories?.find { it.name.equals(categoryName, ignoreCase = true) }

        if (existingCategory != null) {
            Toast.makeText(this, "Category '$categoryName' already exists", Toast.LENGTH_SHORT).show()
        } else {
            // Add new category
            categoryViewModel.insertCategory(categoryName)
            Toast.makeText(this, "Category '$categoryName' added successfully", Toast.LENGTH_SHORT).show()

            // Switch to the new category filter after a short delay to ensure the button is created
            Handler(Looper.getMainLooper()).postDelayed({
                dynamicCategoryButtons[categoryName]?.let { button ->
                    setActiveFilter(button)
                    filterNotesByCategory(categoryName)
                }
            }, 100) // Small delay to ensure the button is created
        }
    }

    private fun updateCategoryButtons(categories: List<com.example.notediary.data.Category>) {
        // Get list of default categories that should always be present
        val defaultCategories = listOf("Work", "Personal", "Others")

        // Find new categories that don't have buttons yet
        val newCategories = categories.filter { category ->
            !defaultCategories.contains(category.name) &&
            !dynamicCategoryButtons.containsKey(category.name)
        }

        // Add buttons for new categories
        newCategories.forEach { category ->
            createCategoryButton(category.name)
        }

        // Remove buttons for categories that no longer exist
        val existingCategoryNames = categories.map { it.name }
        val buttonsToRemove = dynamicCategoryButtons.keys.filter { categoryName ->
            !existingCategoryNames.contains(categoryName)
        }

        buttonsToRemove.forEach { categoryName ->
            dynamicCategoryButtons[categoryName]?.let { button ->
                categoryButtonsContainer.removeView(button)
                dynamicCategoryButtons.remove(categoryName)
            }
        }
    }

    private fun createCategoryButton(categoryName: String) {
        val button = androidx.appcompat.widget.AppCompatButton(this).apply {
            id = View.generateViewId()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                resources.getDimensionPixelSize(R.dimen.category_button_height) // 32dp
            ).apply {
                marginEnd = resources.getDimensionPixelSize(R.dimen.category_button_margin) // 8dp
            }

            text = categoryName
            textSize = 10f
            minWidth = 0
            setPadding(
                resources.getDimensionPixelSize(R.dimen.category_button_padding_horizontal), // 16dp
                0,
                resources.getDimensionPixelSize(R.dimen.category_button_padding_horizontal), // 16dp
                0
            )

            // Set inactive style initially
            setBackgroundResource(R.drawable.bg_filter_inactive)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_secondary))

            // Set click listener
            setOnClickListener {
                setActiveFilter(this)
                filterNotesByCategory(categoryName)
            }
        }

        // Add to container and track it
        categoryButtonsContainer.addView(button)
        dynamicCategoryButtons[categoryName] = button
    }

    private fun updateRecyclerViewLayout() {
        recyclerView.layoutManager = if (isGridView) {
            StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL)
        } else {
            LinearLayoutManager(this)
        }

        noteAdapter.setViewType(
            if (isGridView) NoteAdapter.VIEW_TYPE_GRID
            else NoteAdapter.VIEW_TYPE_LIST
        )
    }



    private fun showPopupMenu(view: View) {
        val popup = PopupMenu(this, view)
        popup.menuInflater.inflate(R.menu.popup_menu, popup.menu)

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.menu_search -> {
                    Toast.makeText(this, "Search clicked", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.menu_filter -> {
                    Toast.makeText(this, "Filter clicked", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.menu_sort -> {
                    Toast.makeText(this, "Sort clicked", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.menu_refresh -> {
                    Toast.makeText(this, "Refresh clicked", Toast.LENGTH_SHORT).show()
                    true
                }

                R.id.menu_settings -> {
                    Toast.makeText(this, "Settings clicked", Toast.LENGTH_SHORT).show()
                    true
                }
                else -> false
            }
        }

        popup.show()
    }

    private fun onNoteClick(note: Note) {
        // Navigate to AddNoteActivity in edit mode
        val intent = Intent(this, AddNoteActivity::class.java)
        intent.putExtra(AddNoteActivity.EXTRA_NOTE_ID, note.id)
        startActivityForResult(intent, ADD_NOTE_REQUEST_CODE)
    }

    private fun onFavoriteClick(note: Note) {
        // Toggle favorite status using ViewModel
        noteViewModel.toggleFavorite(note)

        // Show toast message to provide user feedback
        val message = if (note.isFavorite) {
            "Added to favorites"
        } else {
            "Removed from favorites"
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun onNoteLongClick(note: Note) {
        showNoteContextMenu(note)
    }

    private fun showNoteContextMenu(note: Note) {
        // Use AlertDialog with custom layout for better UX
        val options = arrayOf(
            "Edit",
            if (note.isPinned) "Unpin" else "Pin",
            "Archive",
            "Move to Bin"
        )

        val builder = AlertDialog.Builder(this)
        builder.setTitle(note.title)
        builder.setItems(options) { _, which ->
            when (which) {
                0 -> { // Edit
                    onNoteClick(note)
                }
                1 -> { // Pin/Unpin
                    noteViewModel.togglePin(note)
                    Toast.makeText(
                        this,
                        if (note.isPinned) "Note unpinned" else "Note pinned",
                        Toast.LENGTH_SHORT
                    ).show()
                    // Refresh current view to maintain filter state
                    refreshCurrentView()
                }
                2 -> { // Archive
                    noteViewModel.updateNoteArchiveStatus(note.id, true)
                    Toast.makeText(this, "Note archived", Toast.LENGTH_SHORT).show()
                    // Refresh current view to maintain filter state
                    refreshCurrentView()
                }
                3 -> { // Delete
                    showDeleteConfirmationDialog(note)
                }
            }
        }
        builder.show()
    }

    private fun showDeleteConfirmationDialog(note: Note) {
        AlertDialog.Builder(this)
            .setTitle(R.string.move_to_bin_title)
            .setMessage("Are you sure you want to move \"${note.title}\" to recycle bin?")
            .setIcon(R.drawable.ic_delete)
            .setPositiveButton(R.string.move_to_bin) { _, _ ->
                noteViewModel.moveToRecycleBin(note.id)
                showUndoSnackbar(note)
                // Refresh current view to maintain filter state
                refreshCurrentView()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showUndoSnackbar(note: Note) {
        Snackbar.make(recyclerView, getString(R.string.note_moved_to_bin), Snackbar.LENGTH_LONG)
            .setAction(R.string.undo) {
                noteViewModel.restoreFromRecycleBin(note.id)
                Toast.makeText(this, R.string.note_restored, Toast.LENGTH_SHORT).show()
                // Refresh current view to maintain filter state
                refreshCurrentView()
            }
            .setActionTextColor(ContextCompat.getColor(this, R.color.primary_blue))
            .show()
    }



    private fun onNavigationItemSelected(itemId: String) {
        when (itemId) {
            "nav_all_notes" -> {
                // Show all notes (default view)
                setActiveFilter(btnFilterAll)
                filterNotesByCategory("All")
            }
            "nav_calendar" -> {
                // Navigate to Calendar Activity
                val intent = Intent(this, CalendarActivity::class.java)
                startActivity(intent)
            }
            "nav_reminder" -> {
                // Navigate to Reminder Activity
                val intent = Intent(this, ReminderActivity::class.java)
                startActivity(intent)
            }
            "nav_archive" -> {
                // Navigate to Archive Activity
                val intent = Intent(this, ArchiveActivity::class.java)
                startActivity(intent)
            }
            "nav_recycle_bin" -> {
                // Navigate to Recycle Bin Activity
                val intent = Intent(this, RecycleBinActivity::class.java)
                startActivity(intent)
            }
            "nav_favorite" -> {
                // Navigate to Favorite Activity
                val intent = Intent(this, FavoriteActivity::class.java)
                startActivity(intent)
            }

            "nav_categorite" -> {
                // Navigate to Categories Activity
                val intent = Intent(this, CategoriesActivity::class.java)
                startActivity(intent)
            }
            "nav_tags" -> {
                Toast.makeText(this, "Tags selected", Toast.LENGTH_SHORT).show()
            }
            "nav_widgets" -> {
                Toast.makeText(this, "Widgets selected", Toast.LENGTH_SHORT).show()
            }
            "nav_backup" -> {
                Toast.makeText(this, "Back up & Restore selected", Toast.LENGTH_SHORT).show()
            }
            "nav_settings" -> {
                Toast.makeText(this, "Setting selected", Toast.LENGTH_SHORT).show()
            }
            "nav_personal_info" -> {
                Toast.makeText(this, "Thông tin cá nhân selected", Toast.LENGTH_SHORT).show()
            }
        }

        drawerLayout.closeDrawer(GravityCompat.START)
    }

    private fun setupBackPressedCallback() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    finish()
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, callback)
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
}
