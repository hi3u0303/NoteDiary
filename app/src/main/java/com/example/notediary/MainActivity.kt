package com.example.notediary

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper

import android.view.Menu
import android.view.MenuItem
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
import com.example.notediary.data.FilterCriteria
import com.example.notediary.data.Priority
import com.example.notediary.data.Tag
import java.util.Date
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
import kotlinx.coroutines.launch
import com.google.android.gms.ads.AdView
import com.example.notediary.ads.AdManager

import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity(), OnTagsLoadListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var customNavDrawer: LinearLayout
    private lateinit var toolbar: Toolbar
    private lateinit var appBarLayout: com.google.android.material.appbar.AppBarLayout
    private lateinit var collapsingToolbar: com.google.android.material.appbar.CollapsingToolbarLayout
    private lateinit var btnViewGrid: ImageButton
    private lateinit var btnViewList: ImageButton
    private lateinit var btnDeleteSelected: ImageButton
    // Removed btnPopupMenu - using toolbar overflow menu instead
    private lateinit var searchContainer: android.widget.LinearLayout
    private lateinit var searchEditText: EditText
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var fabAddNote: FloatingActionButton

    private var adView: AdView? = null
    private lateinit var adManager: AdManager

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
    private var isSelectionMode = false // Track selection mode state

    // Keep track of current filter observer to avoid multiple subscriptions
    private var currentFilterObserver: androidx.lifecycle.Observer<List<Note>>? = null
    private var currentFilterLiveData: LiveData<List<Note>>? = null
    private var currentFilterType: String = "All" // Track current filter: "All" or category name
    private var isFilterChanging: Boolean = false // Flag to prevent search interference during filter changes
    private var currentFilterCriteria: FilterCriteria = FilterCriteria.getDefault() // Track advanced filter criteria

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Log app open event
        com.example.notediary.utils.AnalyticsUtil.logAppOpen()
        com.example.notediary.utils.AnalyticsUtil.logScreenView("Main", "MainActivity")

        enableImmersiveMode()

        setupViews()
        setupDrawer()
        setupToolbarButtons()
        setupViewModel()
        setupRecyclerView()
        setupSearchView()
        setupFAB()
        setupAds()
        setupViewSwitchButtons()
        setupFilterButtons()
        setupBackPressedCallback()

        // Set default filter to "All" and ensure currentFilterType is synchronized
        setActiveFilter(btnFilterAll)
        filterNotesByCategory("All")

        // Set "All notes" as selected in navigation drawer
        // This will be handled in setupCustomNavigation()

        // Handle intent from notification
        handleNotificationIntent()

    }

    private fun setupViews() {
        try {
            toolbar = findViewById(R.id.toolbar) ?: throw IllegalStateException("toolbar not found")
            appBarLayout = findViewById(R.id.app_bar_layout) ?: throw IllegalStateException("app_bar_layout not found")
            collapsingToolbar = findViewById(R.id.collapsing_toolbar) ?: throw IllegalStateException("collapsing_toolbar not found")
            drawerLayout = findViewById(R.id.drawer_layout) ?: throw IllegalStateException("drawer_layout not found")
            customNavDrawer = findViewById(R.id.nav_view) ?: throw IllegalStateException("nav_view not found")
            btnViewGrid = findViewById(R.id.btn_view_grid) ?: throw IllegalStateException("btn_view_grid not found")
            btnViewList = findViewById(R.id.btn_view_list) ?: throw IllegalStateException("btn_view_list not found")
            btnDeleteSelected = findViewById(R.id.btn_delete_selected) ?: throw IllegalStateException("btn_delete_selected not found")
            // Removed btnPopupMenu initialization - using toolbar overflow menu instead
            searchContainer = findViewById(R.id.search_container) ?: throw IllegalStateException("search_container not found")
            searchEditText = findViewById(R.id.search_edit_text) ?: throw IllegalStateException("search_edit_text not found")
            recyclerView = findViewById(R.id.recycler_view_notes) ?: throw IllegalStateException("recycler_view_notes not found")
            emptyState = findViewById(R.id.empty_state) ?: throw IllegalStateException("empty_state not found")
        // Apply status bar margin to toolbar so its height/content aren't distorted
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(toolbar)

            fabAddNote = findViewById(R.id.fab_add_note) ?: throw IllegalStateException("fab_add_note not found")
            adView = findViewById(R.id.adViewBanner)

            // Initialize AdManager
            adManager = AdManager.getInstance(application)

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
        // Setup delete button
        btnDeleteSelected.setOnClickListener {
            deleteSelectedNotes()
        }
    }

    private fun setupRecyclerView() {
        noteAdapter = NoteAdapter(
            onNoteClick = { note -> onNoteClick(note) },
            onFavoriteClick = { note -> onFavoriteClick(note) },
            onNoteLongClick = { note -> onNoteLongClick(note) },
            tagViewModel = tagViewModel,
            onTagsLoadListener = this,
            coroutineScope = lifecycleScope,
            onSelectionChanged = { count -> updateSelectionUI(count) }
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

        // Don't set up permanent searchResults observer here to avoid double reload
        // Observer will be set up only when needed in setupAllNotesObserver()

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
        android.util.Log.d("MainActivity", "filterNotesByCategory called with category: '$category'")

        // Set flag to prevent search interference
        isFilterChanging = true

        // Always clear current filter observer first to ensure clean state
        clearCurrentFilterObserver()

        // Update current filter type
        currentFilterType = category
        android.util.Log.d("MainActivity", "Updated currentFilterType to: '$currentFilterType'")

        if (category == "All") {
            // Show all notes using dedicated all notes observer
            android.util.Log.d("MainActivity", "Setting up all notes observer for 'All' category")
            setupAllNotesObserver()
        } else {
            // Filter by specific category using common observer setup
            android.util.Log.d("MainActivity", "Setting up category filter observer for: '$category'")
            setupCategoryFilterObserver(category)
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
        android.util.Log.d("MainActivity", "refreshCurrentView called for currentFilterType: '$currentFilterType'")

        // Temporarily disable search interference
        isFilterChanging = true

        when (currentFilterType) {
            "All" -> {
                // For "All" filter, refresh all notes observer
                android.util.Log.d("MainActivity", "Refreshing all notes observer")
                setupAllNotesObserver()
            }
            else -> {
                // Re-apply category filter directly
                android.util.Log.d("MainActivity", "Refreshing category filter for: '$currentFilterType'")
                refreshCategoryFilter(currentFilterType)
            }
        }

        // Re-enable search after a short delay
        Handler(Looper.getMainLooper()).postDelayed({
            isFilterChanging = false
        }, 100)
    }



    /**
     * Setup all notes observer specifically for "All" category
     * This uses searchResults LiveData to show all notes with search support
     */
    private fun setupAllNotesObserver() {
        android.util.Log.d("MainActivity", "setupAllNotesObserver called")

        // Clear any existing observer first
        clearCurrentFilterObserver()

        // Get searchResults LiveData for all notes
        val allNotesLiveData = noteViewModel.searchResults
        android.util.Log.d("MainActivity", "Created searchResults LiveData for all notes")

        // Create observer for all notes
        val allNotesObserver = androidx.lifecycle.Observer<List<Note>> { notes ->
            android.util.Log.d("MainActivity", "All notes observer triggered with ${notes.size} notes")

            // No additional filtering needed as searchResults already handles search
            noteAdapter.submitList(notes)
            updateEmptyState(notes.isEmpty())
            android.util.Log.d("MainActivity", "Updated adapter with ${notes.size} notes for 'All' category")
        }

        // Store references and observe
        currentFilterLiveData = allNotesLiveData
        currentFilterObserver = allNotesObserver
        allNotesLiveData.observe(this, allNotesObserver)

        // Trigger search to load data
        noteViewModel.searchNotes(searchEditText.text.toString())

        android.util.Log.d("MainActivity", "All notes observer setup complete")
    }

    /**
     * Setup category filter observer specifically for category filtering
     * This ensures only notes from the selected category are loaded and displayed
     */
    private fun setupCategoryFilterObserver(category: String) {
        android.util.Log.d("MainActivity", "setupCategoryFilterObserver called for category: '$category'")

        // Clear any existing observer first
        clearCurrentFilterObserver()

        // Get LiveData for the specific category
        val categoryLiveData = noteViewModel.getNotesByCategory(category)
        android.util.Log.d("MainActivity", "Created LiveData for category: '$category'")

        // Create observer that only handles notes from this category
        val categoryObserver = androidx.lifecycle.Observer<List<Note>> { notes ->
            android.util.Log.d("MainActivity", "Category observer triggered for '$category' with ${notes.size} notes")

            // Apply search filter if needed
            val filteredNotes = if (searchEditText.text.toString().isNotEmpty()) {
                val searchQuery = searchEditText.text.toString()
                notes.filter { note ->
                    note.title.contains(searchQuery, ignoreCase = true) ||
                    note.content.contains(searchQuery, ignoreCase = true)
                }.also { filtered ->
                    android.util.Log.d("MainActivity", "Applied search filter '$searchQuery': ${filtered.size} notes remain")
                }
            } else {
                notes
            }

            // Update adapter with filtered notes from this category only
            noteAdapter.submitList(filteredNotes)
            updateEmptyState(filteredNotes.isEmpty())
            android.util.Log.d("MainActivity", "Updated adapter with ${filteredNotes.size} notes for category '$category'")
        }

        // Store references and observe
        currentFilterLiveData = categoryLiveData
        currentFilterObserver = categoryObserver
        categoryLiveData.observe(this, categoryObserver)

        android.util.Log.d("MainActivity", "Category filter observer setup complete for: '$category'")
    }

    /**
     * Refresh category filter without going through the main filter logic
     */
    private fun refreshCategoryFilter(category: String) {
        android.util.Log.d("MainActivity", "refreshCategoryFilter called for category: '$category'")
        setupCategoryFilterObserver(category)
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
        android.util.Log.d("MainActivity", "clearCurrentFilterObserver called")

        currentFilterObserver?.let { observer ->
            currentFilterLiveData?.let { liveData ->
                liveData.removeObserver(observer)
                android.util.Log.d("MainActivity", "Removed existing filter observer")
            }
        }
        currentFilterObserver = null
        currentFilterLiveData = null
        android.util.Log.d("MainActivity", "Cleared filter observer references")
    }



    private fun setupAds() {
        // Setup banner ad with navigation bar insets
        adManager.setupBannerAdWithInsets(adView)

        // Setup banner ad with FAB adjustment
        adManager.setupBannerAd(this, adView, fabAddNote)
    }

    override fun onDestroy() {
        // Destroy AdView to avoid memory leaks
        adManager.destroyBannerAd(adView)
        adView = null

        super.onDestroy()
        // Clean up filter observer to prevent memory leaks
        clearCurrentFilterObserver()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveMode()
    }

    private fun enableImmersiveMode() {
        // Use SystemBars utility for consistent edge-to-edge experience
        // lightStatusBar = false means white icons/text on status bar (good for dark/image backgrounds)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)

        // Ensure status bar remains transparent even when CollapsingToolbar collapses
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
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
        // Resume AdView
        adManager.resumeBannerAd(adView)
        // Refresh data when returning to MainActivity while maintaining filter state
        refreshCurrentView()
    }

    override fun onPause() {
        super.onPause()
        // Automatically exit selection mode when leaving MainActivity
        if (isSelectionMode) {
            android.util.Log.d("MainActivity", "onPause: Automatically exiting selection mode")
            exitSelectionMode()
        }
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



    // Removed showPopupMenu method - now using toolbar overflow menu

    // Add overflow menu methods
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.popup_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_search -> {
                toggleSearchVisibility()
                true
            }
            R.id.menu_select -> {
                enterSelectionMode()
                true
            }
            R.id.menu_filter -> {
                showFilterDialog()
                true
            }
            R.id.menu_sort -> {
                showSortDialog()
                true
            }
            R.id.menu_refresh -> {
                refreshCurrentView()
                Toast.makeText(this, "Refreshed", Toast.LENGTH_SHORT).show()
                true
            }
            R.id.menu_settings -> {
                val intent = Intent(this, com.example.notediary.ui.SettingsActivity::class.java)
                startActivity(intent)
                true
            }
            R.id.menu_generate_test_data -> {
                generateTestData()
                true
            }
            R.id.menu_delete_all -> {
                showDeleteAllConfirmationDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun generateTestData() {
        lifecycleScope.launch {
            try {
                // Show loading message
                Toast.makeText(this@MainActivity, "Generating test data...", Toast.LENGTH_SHORT).show()

                // Create 5 comprehensive test notes
                val testNotes = createTestNotes()

                // Insert notes one by one
                testNotes.forEach { noteData ->
                    val noteId = noteViewModel.insertNoteAndGetId(
                        title = noteData.title,
                        content = noteData.content,
                        category = noteData.category,
                        isFavorite = noteData.isFavorite,
                        isPinned = noteData.isPinned,
                        priority = noteData.priority,
                        reminderDateTime = noteData.reminderDateTime,
                        componentsData = noteData.componentsData,
                        themeId = noteData.themeId,
                        customCreationDate = noteData.createdAt
                    )

                    // Add tags to the note if any (only if those tags actually exist to avoid FK errors)
                    if (noteData.tagIds.isNotEmpty()) {
                        val existingTagIds = mutableListOf<Long>()
                        for (tagId in noteData.tagIds) {
                            val tag = tagViewModel.getTagById(tagId)
                            if (tag != null) existingTagIds.add(tag.id)
                        }
                        if (existingTagIds.isNotEmpty()) {
                            tagViewModel.setTagsForNote(noteId, existingTagIds)
                        }
                    }
                }

                // Show success message
                Toast.makeText(this@MainActivity, "✅ Generated 5 random test notes successfully!", Toast.LENGTH_LONG).show()

                // Refresh the current view
                refreshCurrentView()

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "❌ Error generating test data: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private data class TestNoteData(
        val title: String,
        val content: String,
        val category: String,
        val isFavorite: Boolean,
        val isPinned: Boolean,
        val priority: com.example.notediary.data.Priority,
        val reminderDateTime: Date?,
        val componentsData: String?,
        val themeId: Int,
        val createdAt: Date,
        val tagIds: List<Long>
    )

    private fun createTestNotes(): List<TestNoteData> {
        // Use RandomTestDataGenerator to create 5 different test notes each time
        return com.example.notediary.utils.RandomTestDataGenerator.generateRandomTestNotes().map { randomNote ->
            TestNoteData(
                title = randomNote.title,
                content = randomNote.content,
                category = randomNote.category,
                isFavorite = randomNote.isFavorite,
                isPinned = randomNote.isPinned,
                priority = randomNote.priority,
                reminderDateTime = randomNote.reminderDateTime,
                componentsData = randomNote.componentsData,
                themeId = randomNote.themeId,
                createdAt = randomNote.createdAt,
                tagIds = randomNote.tagIds
            )
        }
    }

    private fun createSampleComponentsData(type: String): String {
        // Create sample components based on note type using proper NoteComponent classes
        val components = when (type) {
            "meeting" -> listOf(
                com.example.notediary.data.NoteComponent.TextComponent(
                    content = "📋 Meeting started at 10:00 AM"
                ),
                com.example.notediary.data.NoteComponent.ChecklistComponent(
                    items = mutableListOf(
                        com.example.notediary.data.ChecklistItem("Review quarterly reports", true),
                        com.example.notediary.data.ChecklistItem("Discuss budget allocation", true),
                        com.example.notediary.data.ChecklistItem("Plan next sprint", false),
                        com.example.notediary.data.ChecklistItem("Schedule follow-up meeting", false)
                    )
                )
            )
            "shopping" -> listOf(
                com.example.notediary.data.NoteComponent.TextComponent(
                    content = "🛒 Shopping list for this weekend"
                ),
                com.example.notediary.data.NoteComponent.ChecklistComponent(
                    items = mutableListOf(
                        com.example.notediary.data.ChecklistItem("Fresh milk (2L)", false),
                        com.example.notediary.data.ChecklistItem("Whole grain bread", false),
                        com.example.notediary.data.ChecklistItem("Free-range eggs (12 pack)", true),
                        com.example.notediary.data.ChecklistItem("Organic apples (1kg)", false),
                        com.example.notediary.data.ChecklistItem("Greek yogurt", false)
                    )
                )
            )
            "ideas" -> listOf(
                com.example.notediary.data.NoteComponent.TextComponent(
                    content = "💡 Key insight: Focus on user experience and intuitive design"
                ),
                com.example.notediary.data.NoteComponent.IconComponent(
                    emoji = "🚀"
                ),
                com.example.notediary.data.NoteComponent.TextComponent(
                    content = "Remember: Simplicity is the ultimate sophistication"
                )
            )
            "fitness" -> listOf(
                com.example.notediary.data.NoteComponent.TextComponent(
                    content = "🏃‍♂️ Today's workout plan"
                ),
                com.example.notediary.data.NoteComponent.ChecklistComponent(
                    items = mutableListOf(
                        com.example.notediary.data.ChecklistItem("Morning run - 5km", true),
                        com.example.notediary.data.ChecklistItem("Strength training (45 min)", false),
                        com.example.notediary.data.ChecklistItem("Drink 8 glasses of water", false),
                        com.example.notediary.data.ChecklistItem("Protein shake after workout", false)
                    )
                )
            )
            "urgent" -> listOf(
                com.example.notediary.data.NoteComponent.TextComponent(
                    content = "⚠️ CRITICAL: Must complete by tomorrow 3:00 PM!"
                ),
                com.example.notediary.data.NoteComponent.ChecklistComponent(
                    items = mutableListOf(
                        com.example.notediary.data.ChecklistItem("Finalize presentation slides", true),
                        com.example.notediary.data.ChecklistItem("Prepare live demo", false),
                        com.example.notediary.data.ChecklistItem("Print handouts (20 copies)", false),
                        com.example.notediary.data.ChecklistItem("Test projector setup", false)
                    )
                ),
                com.example.notediary.data.NoteComponent.IconComponent(
                    emoji = "⏰"
                )
            )
            else -> listOf(
                com.example.notediary.data.NoteComponent.TextComponent(
                    content = "📝 Sample note content with rich formatting"
                )
            )
        }

        // Use the proper ComponentsSerializer to convert to JSON
        return com.example.notediary.utils.ComponentsSerializer.componentsToJson(components)
    }

    private fun onNoteClick(note: Note) {
        // Check if note is locked
        if (com.example.notediary.utils.NoteLockManager.isNoteLocked(note)) {
            // Note is locked, show PIN dialog
            showNotePinDialog(note)
        } else {
            // Note is not locked, open directly
            openNoteForEditing(note)
        }
    }

    private fun showNotePinDialog(note: Note) {
        val pinDialog = com.example.notediary.utils.NotePinDialog(
            context = this,
            mode = com.example.notediary.utils.NotePinDialog.PinDialogMode.VERIFY_PIN,
            onPinEntered = { pin ->
                if (com.example.notediary.utils.NoteLockManager.verifyNotePin(note, pin)) {
                    // PIN correct, open the note
                    openNoteForEditing(note)
                } else {
                    // PIN incorrect, show error and try again
                    Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show()
                    showNotePinDialog(note) // Show dialog again
                }
            },
            onCancel = {
                // User cancelled, do nothing
            }
        )
        pinDialog.show()
    }

    private fun openNoteForEditing(note: Note) {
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

        // Refresh current view immediately to maintain filter state
        refreshCurrentView()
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

    private fun showDeleteAllConfirmationDialog() {
        // Get current note count for the dialog message
        val currentNotes = noteAdapter.currentList
        val noteCount = currentNotes.size

        if (noteCount == 0) {
            Toast.makeText(this, "No notes to delete", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Delete All Notes")
            .setMessage("Are you sure you want to move all $noteCount notes to recycle bin?\n\nThis action will move all notes to the recycle bin where they can be restored or permanently deleted.")
            .setIcon(R.drawable.ic_delete_forever)
            .setPositiveButton("Delete All") { _, _ ->
                deleteAllNotes()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteAllNotes() {
        val currentNotes = noteAdapter.currentList.toList()
        val noteCount = currentNotes.size

        // Move all notes to recycle bin using coroutines for better performance
        lifecycleScope.launch {
            currentNotes.forEach { note ->
                noteViewModel.moveToRecycleBin(note.id)
            }

            // Show success message on main thread
            Toast.makeText(this@MainActivity, "$noteCount notes moved to recycle bin", Toast.LENGTH_LONG).show()

            // Refresh current view to show empty state
            refreshCurrentView()
        }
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
                // Navigate to Tags Activity
                val intent = Intent(this, com.example.notediary.ui.TagsActivity::class.java)
                startActivity(intent)
            }
            "nav_widgets" -> {
                // Navigate to Widgets Activity
                val intent = Intent(this, com.example.notediary.ui.WidgetsActivity::class.java)
                // Pass default theme (MainActivity doesn't track themes currently)
                intent.putExtra("theme_id", 0)
                startActivity(intent)
            }
            "nav_backup" -> {
                // Navigate to Backup Activity
                val intent = Intent(this, com.example.notediary.ui.BackupActivity::class.java)
                startActivity(intent)
            }
            "nav_settings" -> {
                // Navigate to Settings Activity
                val intent = Intent(this, com.example.notediary.ui.SettingsActivity::class.java)
                startActivity(intent)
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
                if (isSelectionMode) {
                    // Exit selection mode when back is pressed
                    exitSelectionMode()
                } else if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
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

    private fun showFilterDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_filter, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        // Set dialog window parameters for better display
        dialog.window?.let { window ->
            val layoutParams = window.attributes
            layoutParams.width = (resources.displayMetrics.widthPixels * 0.9).toInt()
            // Set maximum height to 80% of screen height to ensure scrolling works
            val maxHeight = (resources.displayMetrics.heightPixels * 0.8).toInt()
            layoutParams.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT
            window.attributes = layoutParams
        }

        // Initialize UI elements
        val rgCategory = dialogView.findViewById<android.widget.RadioGroup>(R.id.rg_category)
        val rgPriority = dialogView.findViewById<android.widget.RadioGroup>(R.id.rg_priority)
        val rgDateRange = dialogView.findViewById<android.widget.RadioGroup>(R.id.rg_date_range)
        val cbFavoritesOnly = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_favorites_only)
        val cbPinnedOnly = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_pinned_only)
        val cbWithReminders = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_with_reminders)
        val cbWithAudio = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_with_audio)
        val btnClearFilters = dialogView.findViewById<Button>(R.id.btn_clear_filters)
        val btnApplyFilters = dialogView.findViewById<Button>(R.id.btn_apply_filters)

        // Set current filter state
        setCurrentFilterState(dialogView)

        // Clear filters button
        btnClearFilters.setOnClickListener {
            currentFilterCriteria = FilterCriteria.getDefault()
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
        val rgCategory = dialogView.findViewById<android.widget.RadioGroup>(R.id.rg_category)
        val rgPriority = dialogView.findViewById<android.widget.RadioGroup>(R.id.rg_priority)
        val rgDateRange = dialogView.findViewById<android.widget.RadioGroup>(R.id.rg_date_range)
        val cbFavoritesOnly = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_favorites_only)
        val cbPinnedOnly = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_pinned_only)
        val cbWithReminders = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_with_reminders)
        val cbWithAudio = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_with_audio)

        // Set category
        when (currentFilterCriteria.category) {
            "All" -> rgCategory.check(R.id.rb_all_categories)
            "Work" -> rgCategory.check(R.id.rb_work)
            "Personal" -> rgCategory.check(R.id.rb_personal)
            "Other" -> rgCategory.check(R.id.rb_other)
        }

        // Set priority
        when (currentFilterCriteria.priority) {
            null -> rgPriority.check(R.id.rb_all_priorities)
            Priority.URGENT -> rgPriority.check(R.id.rb_urgent)
            Priority.HIGH -> rgPriority.check(R.id.rb_high)
            Priority.MEDIUM -> rgPriority.check(R.id.rb_medium)
            Priority.LOW -> rgPriority.check(R.id.rb_low)
        }

        // Set date range
        when (currentFilterCriteria.dateRange) {
            FilterCriteria.DateRange.ALL -> rgDateRange.check(R.id.rb_all_dates)
            FilterCriteria.DateRange.TODAY -> rgDateRange.check(R.id.rb_today)
            FilterCriteria.DateRange.THIS_WEEK -> rgDateRange.check(R.id.rb_this_week)
            FilterCriteria.DateRange.THIS_MONTH -> rgDateRange.check(R.id.rb_this_month)
        }

        // Set checkboxes
        cbFavoritesOnly.isChecked = currentFilterCriteria.favoritesOnly
        cbPinnedOnly.isChecked = currentFilterCriteria.pinnedOnly
        cbWithReminders.isChecked = currentFilterCriteria.withReminders
        cbWithAudio.isChecked = currentFilterCriteria.withAudio
    }

    private fun getFilterCriteriaFromDialog(dialogView: View): FilterCriteria {
        val rgCategory = dialogView.findViewById<android.widget.RadioGroup>(R.id.rg_category)
        val rgPriority = dialogView.findViewById<android.widget.RadioGroup>(R.id.rg_priority)
        val rgDateRange = dialogView.findViewById<android.widget.RadioGroup>(R.id.rg_date_range)
        val cbFavoritesOnly = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_favorites_only)
        val cbPinnedOnly = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_pinned_only)
        val cbWithReminders = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_with_reminders)
        val cbWithAudio = dialogView.findViewById<android.widget.CheckBox>(R.id.cb_with_audio)

        // Get category
        val category = when (rgCategory.checkedRadioButtonId) {
            R.id.rb_work -> "Work"
            R.id.rb_personal -> "Personal"
            R.id.rb_other -> "Other"
            else -> "All"
        }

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
            category = category,
            priority = priority,
            favoritesOnly = cbFavoritesOnly.isChecked,
            pinnedOnly = cbPinnedOnly.isChecked,
            withReminders = cbWithReminders.isChecked,
            withAudio = cbWithAudio.isChecked,
            dateRange = dateRange
        )
    }

    private fun applyAdvancedFilter(criteria: FilterCriteria) {
        android.util.Log.d("MainActivity", "Applying advanced filter: $criteria")

        // Set flag to prevent search interference
        isFilterChanging = true

        // Clear current filter observer
        clearCurrentFilterObserver()

        // Update current filter type for compatibility with existing search
        currentFilterType = criteria.category

        // Get base LiveData based on criteria
        val baseLiveData = getFilteredLiveData(criteria)

        // Create observer that applies additional filtering
        val filterObserver = androidx.lifecycle.Observer<List<Note>> { notes ->
            val filteredNotes = applyAdditionalFilters(notes, criteria)

            // Apply search filter if needed
            val finalNotes = if (searchEditText.text.toString().isNotEmpty()) {
                val searchQuery = searchEditText.text.toString()
                filteredNotes.filter { note ->
                    note.title.contains(searchQuery, ignoreCase = true) ||
                    note.content.contains(searchQuery, ignoreCase = true)
                }
            } else {
                filteredNotes
            }

            noteAdapter.submitList(finalNotes)
            updateEmptyState(finalNotes.isEmpty())
            android.util.Log.d("MainActivity", "Applied advanced filter: ${finalNotes.size} notes")
        }

        // Store references and observe
        currentFilterLiveData = baseLiveData
        currentFilterObserver = filterObserver
        baseLiveData.observe(this, filterObserver)

        // Update filter button states
        updateFilterButtonStates(criteria)

        // Reset flag
        isFilterChanging = false
    }

    private fun getFilteredLiveData(criteria: FilterCriteria): LiveData<List<Note>> {
        return when {
            // Priority-specific filters
            criteria.priority != null && criteria.category != "All" -> {
                noteViewModel.getNotesByCategoryAndPriority(criteria.category, criteria.priority)
            }
            criteria.priority != null -> {
                noteViewModel.getNotesByPriority(criteria.priority)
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
            // Date range filters
            criteria.dateRange != FilterCriteria.DateRange.ALL -> {
                val startDate = FilterCriteria.getDateRangeStart(criteria.dateRange)!!
                val endDate = FilterCriteria.getDateRangeEnd(criteria.dateRange)!!
                noteViewModel.getNotesByDateRange(startDate, endDate)
            }
            // Category filters
            criteria.category != "All" -> {
                noteViewModel.getNotesByCategory(criteria.category)
            }
            // Default: all notes
            else -> {
                noteViewModel.allNotes
            }
        }
    }

    private fun applyAdditionalFilters(notes: List<Note>, criteria: FilterCriteria): List<Note> {
        var filteredNotes = notes

        // Apply additional filters that weren't handled by the base query
        if (criteria.favoritesOnly && !isBasedOnFavorites(criteria)) {
            filteredNotes = filteredNotes.filter { it.isFavorite }
        }

        if (criteria.pinnedOnly && !isBasedOnPinned(criteria)) {
            filteredNotes = filteredNotes.filter { it.isPinned }
        }

        if (criteria.withReminders && !isBasedOnReminders(criteria)) {
            filteredNotes = filteredNotes.filter { it.reminderDateTime != null }
        }

        if (criteria.withAudio && !isBasedOnAudio(criteria)) {
            filteredNotes = filteredNotes.filter { !it.audioPath.isNullOrEmpty() }
        }

        return filteredNotes
    }

    private fun isBasedOnFavorites(criteria: FilterCriteria): Boolean {
        return criteria.favoritesOnly && criteria.priority == null &&
               criteria.category == "All" && criteria.dateRange == FilterCriteria.DateRange.ALL &&
               !criteria.pinnedOnly && !criteria.withReminders && !criteria.withAudio
    }

    private fun isBasedOnPinned(criteria: FilterCriteria): Boolean {
        return criteria.pinnedOnly && criteria.priority == null &&
               criteria.category == "All" && criteria.dateRange == FilterCriteria.DateRange.ALL &&
               !criteria.favoritesOnly && !criteria.withReminders && !criteria.withAudio
    }

    private fun isBasedOnReminders(criteria: FilterCriteria): Boolean {
        return criteria.withReminders && criteria.priority == null &&
               criteria.category == "All" && criteria.dateRange == FilterCriteria.DateRange.ALL &&
               !criteria.favoritesOnly && !criteria.pinnedOnly && !criteria.withAudio
    }

    private fun isBasedOnAudio(criteria: FilterCriteria): Boolean {
        return criteria.withAudio && criteria.priority == null &&
               criteria.category == "All" && criteria.dateRange == FilterCriteria.DateRange.ALL &&
               !criteria.favoritesOnly && !criteria.pinnedOnly && !criteria.withReminders
    }

    private fun updateFilterButtonStates(criteria: FilterCriteria) {
        // Update category filter buttons to reflect the current filter
        when (criteria.category) {
            "All" -> setActiveFilter(btnFilterAll)
            "Work" -> setActiveFilter(btnFilterWork)
            "Personal" -> setActiveFilter(btnFilterPersonal)
            "Other" -> setActiveFilter(btnFilterOther)
            else -> {
                // For dynamic categories, find the button
                dynamicCategoryButtons[criteria.category]?.let { button ->
                    setActiveFilter(button)
                } ?: setActiveFilter(null)
            }
        }
    }

    private fun toggleSearchVisibility() {
        if (searchContainer.visibility == View.VISIBLE) {
            // Hide search
            searchContainer.visibility = View.GONE
            searchEditText.setText("")
            // Hide keyboard
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(searchEditText.windowToken, 0)
        } else {
            // Show search
            searchContainer.visibility = View.VISIBLE
            searchEditText.requestFocus()
            // Show keyboard
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(searchEditText, InputMethodManager.SHOW_IMPLICIT)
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
            .setTitle("Sort Notes")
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
        Toast.makeText(this, "Notes sorted", Toast.LENGTH_SHORT).show()
    }



    private fun handleNotificationIntent() {
        val openNote = intent.getBooleanExtra("open_note", false)
        val noteId = intent.getLongExtra("note_id", -1L)

        if (openNote && noteId != -1L) {
            // Open the specific note for editing
            lifecycleScope.launch {
                try {
                    val note = noteViewModel.getNoteByIdSync(noteId)
                    if (note != null && !note.isDeleted && !note.isArchived) {
                        val editIntent = Intent(this@MainActivity, AddNoteActivity::class.java).apply {
                            putExtra("EDIT_MODE", true)
                            putExtra("NOTE_ID", noteId)
                        }
                        startActivity(editIntent)
                        Toast.makeText(this@MainActivity, "Opening note: ${note.title}", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@MainActivity, "Note not found or has been deleted", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, "Error opening note", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Selection mode methods
    private fun updateSelectionUI(selectedCount: Int) {
        // This method will be called when selection changes
        // You can add UI updates here if needed (like showing selection count in toolbar)
        android.util.Log.d("MainActivity", "Selection changed: $selectedCount notes selected")
    }

    fun enterSelectionMode() {
        isSelectionMode = true
        noteAdapter.setSelectionMode(true)
        updateViewToggleButtons()
        Toast.makeText(this, "Selection mode: Tap notes to select", Toast.LENGTH_SHORT).show()
    }

    fun exitSelectionMode() {
        isSelectionMode = false
        noteAdapter.setSelectionMode(false)
        noteAdapter.clearSelection()
        updateViewToggleButtons()
    }

    fun getSelectedNotes(): Set<Long> {
        return noteAdapter.getSelectedNotes()
    }

    private fun updateViewToggleButtons() {
        if (isSelectionMode) {
            // Show delete button in selection mode
            btnDeleteSelected.visibility = View.VISIBLE
        } else {
            // Hide delete button in normal mode
            btnDeleteSelected.visibility = View.GONE
        }
    }

    private fun deleteSelectedNotes() {
        val selectedNoteIds = noteAdapter.getSelectedNotes()
        if (selectedNoteIds.isEmpty()) {
            Toast.makeText(this, "No notes selected", Toast.LENGTH_SHORT).show()
            return
        }

        // Show confirmation dialog
        AlertDialog.Builder(this)
            .setTitle("Delete Notes")
            .setMessage("Are you sure you want to delete ${selectedNoteIds.size} selected note(s)?")
            .setPositiveButton("Delete") { _, _ ->
                // Delete selected notes
                lifecycleScope.launch {
                    try {
                        selectedNoteIds.forEach { noteId ->
                            noteViewModel.moveToRecycleBin(noteId)
                        }
                        Toast.makeText(this@MainActivity, "${selectedNoteIds.size} note(s) moved to recycle bin", Toast.LENGTH_SHORT).show()
                        exitSelectionMode()
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "Error deleting notes: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

}
