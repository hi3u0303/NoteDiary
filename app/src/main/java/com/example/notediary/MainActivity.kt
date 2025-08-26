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
import android.widget.EditText
import com.example.notediary.base.BaseActivity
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

class MainActivity : BaseActivity(), OnTagsLoadListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var customNavDrawer: LinearLayout
    private lateinit var toolbar: Toolbar
    private lateinit var appBarLayout: com.google.android.material.appbar.AppBarLayout
    private lateinit var searchFilterWrapper: LinearLayout
    private lateinit var btnViewGrid: ImageButton
    private lateinit var btnViewList: ImageButton
    private lateinit var btnDeleteSelected: ImageButton
    // Removed btnPopupMenu - using toolbar overflow menu instead
    private lateinit var searchContainer: android.widget.LinearLayout
    private lateinit var searchEditText: EditText
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var fabAddNote: com.google.android.material.floatingactionbutton.FloatingActionButton

    private var adView: AdView? = null
    private lateinit var adManager: AdManager

    // Filter buttons
    private lateinit var btnFilterAll: Button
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
    private var currentFilterCriteria: FilterCriteria = FilterCriteria.getDefault() // Track advanced filter criteria
    private var isUpdatingFromActiveCategory = false // Flag to prevent infinite loops
    private var pendingCategoryHandler: android.os.Handler? = null // Track pending handlers
    private var isFirstLaunch = true // Track if this is the first launch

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
        setupAppBarTouchHelper()

        // Migrate existing "General" category to "Others" (one-time migration)
        migrateGeneralCategoryToOthers()

        // Set default filter to "All" after a short delay to ensure migration completes
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            // Ensure no active category is set to force "All" filter as default
            categoryViewModel.deactivateAllCategories()

            // Set default filter to "All" and ensure currentFilterType is synchronized
            setActiveFilter(btnFilterAll)
            filterNotesByCategory(getString(R.string.all_filter))
        }, 200)

        // Set "All notes" as selected in navigation drawer
        // This will be handled in setupCustomNavigation()

        // Handle intent from notification
        handleNotificationIntent()

    }

    private fun setupViews() {
        try {
            toolbar = findViewById(R.id.toolbar) ?: throw IllegalStateException("toolbar not found")
            appBarLayout = findViewById(R.id.app_bar_layout) ?: throw IllegalStateException("app_bar_layout not found")
            searchFilterWrapper = findViewById(R.id.search_filter_wrapper) ?: throw IllegalStateException("search_filter_wrapper not found")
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
            fabAddNote = findViewById(R.id.fab_add_note) ?: throw IllegalStateException("fab_add_note not found")
        // Apply status bar margin to toolbar so its height/content aren't distorted
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(toolbar)
            adView = findViewById(R.id.adViewBanner)

            // Initialize AdManager
            adManager = AdManager.getInstance(application)

            // Filter buttons
            btnFilterAll = findViewById(R.id.btn_filter_all) ?: throw IllegalStateException("btn_filter_all not found")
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
        setupCollapseListener()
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

    private fun setupCollapseListener() {
        // Theo dõi trạng thái scroll của RecyclerView để biết khi nào ở đầu trang
        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)

                // Kiểm tra xem có thể cuộn lên nữa không (tức là đã ở đầu trang chưa)
                val canScrollUp = recyclerView.canScrollVertically(-1)

                if (!canScrollUp) {
                    // Đã ở đầu trang - đảm bảo AppBar được expand
                    appBarLayout.setExpanded(true, true)
                    showFab()
                } else {
                    // Đang cuộn và không ở đầu trang
                    if (dy > 0) {
                        // Cuộn xuống - ẩn FAB
                        hideFab()
                    } else if (dy < 0) {
                        // Cuộn lên - hiện FAB và có thể expand AppBar
                        showFab()
                        // Nếu scroll lên đủ mạnh, expand AppBar
                        if (Math.abs(dy) > 10) {
                            appBarLayout.setExpanded(true, true)
                        }
                    }
                }
            }
        })

        // Listener cho AppBarLayout để xử lý collapse - simplified
        appBarLayout.addOnOffsetChangedListener { appBarLayout, verticalOffset ->
            val totalScrollRange = appBarLayout.totalScrollRange
            val percentage = Math.abs(verticalOffset).toFloat() / totalScrollRange.toFloat()

            // Chỉ xử lý extreme cases
            if (percentage >= 0.9f) {
                // Gần như collapse hoàn toàn
                hideFab()
            } else if (percentage <= 0.1f) {
                // Gần như expanded hoàn toàn
                showFab()
            }
        }
    }



    private fun hideFab() {
        // Ẩn FAB với hiệu ứng trôi xuống dưới
        fabAddNote.animate()
            .translationY(fabAddNote.height + 100f) // Trôi xuống dưới màn hình
            .alpha(0.7f) // Giảm độ trong suốt một chút
            .setDuration(200)
            .withEndAction {
                fabAddNote.visibility = View.GONE
            }
            .start()
    }

    private fun showFab() {
        // Hiện FAB với hiệu ứng trôi lên từ dưới
        fabAddNote.visibility = View.VISIBLE
        fabAddNote.translationY = fabAddNote.height + 100f // Bắt đầu từ dưới màn hình
        fabAddNote.alpha = 0.7f

        fabAddNote.animate()
            .translationY(0f) // Trôi lên vị trí ban đầu
            .alpha(1f) // Khôi phục độ trong suốt
            .setDuration(200)
            .start()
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

        // Setup custom item animator (choose one of the options below)
        setupRecyclerViewAnimations()

        updateRecyclerViewLayout()
    }

    private fun setupRecyclerViewAnimations() {
        // Option 1: Use SlideInItemAnimator
        recyclerView.itemAnimator = com.example.notediary.animation.SlideInItemAnimator()

        // Option 2: Use StaggeredItemAnimator (uncomment to use)
        // val staggeredAnimator = com.example.notediary.animation.StaggeredItemAnimator()
        // staggeredAnimator.setStaggerDelay(75L) // Customize delay
        // recyclerView.itemAnimator = staggeredAnimator

        // Option 3: Setup scroll-based animations (uncomment to use)
        // val scrollAnimator = com.example.notediary.animation.RecyclerViewScrollAnimator(recyclerView)
        // scrollAnimator.setAnimationEnabled(true)
    }

    /**
     * Scroll to top of RecyclerView safely
     */
    fun scrollToTop() {
        try {
            // Method 1: Instant scroll to top
            recyclerView.scrollToPosition(0)

            // Method 2: Smooth scroll (alternative)
            // recyclerView.smoothScrollToPosition(0)

            // Ensure AppBar is expanded
            appBarLayout.setExpanded(true, true)

        } catch (e: Exception) {
            // Fallback: Force scroll to top
            recyclerView.layoutManager?.scrollToPosition(0)
        }
    }

    /**
     * Check if RecyclerView can scroll up (not at top)
     */
    fun canScrollUp(): Boolean {
        return recyclerView.canScrollVertically(-1)
    }

    /**
     * Force expand AppBar (useful when it gets stuck)
     */
    fun expandAppBar() {
        appBarLayout.setExpanded(true, true)
        showFab()
    }

    /**
     * Check if AppBar is collapsed
     */
    fun isAppBarCollapsed(): Boolean {
        val totalScrollRange = appBarLayout.totalScrollRange
        val currentOffset = Math.abs(appBarLayout.totalScrollRange + appBarLayout.bottom - appBarLayout.height)
        return currentOffset >= totalScrollRange
    }

    /**
     * Setup touch helper to expand AppBar when tapping top area
     */
    private fun setupAppBarTouchHelper() {
        // Add touch listener to RecyclerView to detect taps near top
        recyclerView.setOnTouchListener { _, event ->
            if (event.action == android.view.MotionEvent.ACTION_DOWN) {
                // If tap is in top 100px and AppBar is collapsed, expand it
                if (event.y < 100 && isAppBarCollapsed()) {
                    expandAppBar()
                    return@setOnTouchListener true
                }
            }
            false
        }

        // Add double-tap to expand AppBar
        val gestureDetector = android.view.GestureDetector(this, object : android.view.GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: android.view.MotionEvent): Boolean {
                if (isAppBarCollapsed()) {
                    expandAppBar()
                    return true
                }
                return false
            }
        })

        recyclerView.setOnTouchListener { view, event ->
            gestureDetector.onTouchEvent(event)
            view.onTouchEvent(event)
        }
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
                handleSearch(s?.toString() ?: "")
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

        // Ensure default categories exist
        categoryViewModel.ensureDefaultCategories()

        // Don't set up permanent searchResults observer here to avoid double reload
        // Observer will be set up only when needed in setupAllNotesObserver()

        // Observe categories to keep the list updated and add new buttons
        categoryViewModel.allCategories.observe(this) { categories ->
            android.util.Log.d("MainActivity", "Categories updated: ${categories.size} categories")
            categories.forEach { category ->
                android.util.Log.d("MainActivity", "Category: ${category.name}, isActive: ${category.isActive}")
            }
            updateCategoryButtons(categories)
        }

        // Observe active category to automatically switch filter
        categoryViewModel.activeCategory.observe(this) { activeCategory ->
            if (isUpdatingFromActiveCategory || isFirstLaunch) return@observe // Prevent infinite loops and skip on first launch

            if (activeCategory != null) {
                // Auto-switch to the active category filter
                android.util.Log.d("MainActivity", "Active category changed to: ${activeCategory.name}")

                isUpdatingFromActiveCategory = true

                // Find the button for this category and set it as active
                dynamicCategoryButtons[activeCategory.name]?.let { button ->
                    setActiveFilter(button)
                    filterNotesByCategory(activeCategory.name)
                } ?: run {
                    // If button doesn't exist yet, it will be created by updateCategoryButtons
                    // and we'll switch to it after a short delay

                    // Cancel any pending handler to prevent multiple calls
                    pendingCategoryHandler?.removeCallbacksAndMessages(null)

                    pendingCategoryHandler = android.os.Handler(android.os.Looper.getMainLooper())
                    pendingCategoryHandler?.postDelayed({
                        dynamicCategoryButtons[activeCategory.name]?.let { button ->
                            setActiveFilter(button)
                            filterNotesByCategory(activeCategory.name)
                        }
                        isUpdatingFromActiveCategory = false
                        pendingCategoryHandler = null
                    }, 100)
                }

                // Reset flag after a short delay if not already reset
                if (pendingCategoryHandler == null) {
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        isUpdatingFromActiveCategory = false
                    }, 200)
                }
            } else {
                // No active category, switch to "All" filter
                android.util.Log.d("MainActivity", "No active category, switching to All filter")
                isUpdatingFromActiveCategory = true
                setActiveFilter(btnFilterAll)
                filterNotesByCategory(getString(R.string.all_filter))
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    isUpdatingFromActiveCategory = false
                }, 100)
            }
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
            // Deactivate all categories to show all notes
            categoryViewModel.deactivateAllCategories()
            setActiveFilter(btnFilterAll)
            filterNotesByCategory(getString(R.string.all_filter))
        }





        btnBookmark.setOnClickListener {
            showQuickAddCategoryDialog()
        }
    }

    private fun setActiveFilter(activeButton: Button?) {
        // Reset all static buttons to inactive
        btnFilterAll.setBackgroundResource(R.drawable.bg_filter_inactive)
        btnFilterAll.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))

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

        // Prevent multiple rapid calls
        if (currentFilterType == category && currentFilterObserver != null) {
            android.util.Log.d("MainActivity", "Filter already active for category: '$category', skipping")
            return
        }

        // Update current filter type
        currentFilterType = category

        // Clear existing observer
        clearCurrentFilterObserver()

        // Temporarily disable animations to prevent visual glitches during data change
        val originalAnimator = recyclerView.itemAnimator
        recyclerView.itemAnimator = null

        // Setup new observer based on category
        if (category == getString(R.string.all_filter)) {
            setupAllNotesObserver()
        } else {
            setupCategoryFilterObserver(category)
        }

        // Re-enable animations after a short delay to allow data to settle
        recyclerView.postDelayed({
            recyclerView.itemAnimator = originalAnimator
        }, 100)
    }



    /**
     * Handle search with respect to current filter
     */
    private fun handleSearch(query: String) {
        android.util.Log.d("MainActivity", "handleSearch called with query: '$query' for filter: '$currentFilterType'")

        when (currentFilterType) {
            getString(R.string.all_filter) -> {
                // Use the main search results observer for "All" filter
                noteViewModel.searchNotes(query)
            }
            else -> {
                // For category filters, trigger the observer to re-apply search
                currentFilterLiveData?.value?.let { notes ->
                    currentFilterObserver?.onChanged(notes)
                }
            }
        }
    }

    /**
     * Refresh the current view without changing filter type
     * This method directly refreshes the current filter without going through handleSearch
     */
    private fun refreshCurrentView() {
        android.util.Log.d("MainActivity", "refreshCurrentView called for currentFilterType: '$currentFilterType'")

        // Simply re-apply the current filter
        filterNotesByCategory(currentFilterType)
    }



    /**
     * Setup all notes observer specifically for "All" category
     * This uses searchResults LiveData to show all notes with search support
     */
    private fun setupAllNotesObserver() {
        android.util.Log.d("MainActivity", "setupAllNotesObserver called")

        // Get searchResults LiveData for all notes
        val allNotesLiveData = noteViewModel.searchResults

        // Create simple observer for all notes
        val allNotesObserver = androidx.lifecycle.Observer<List<Note>> { notes ->
            android.util.Log.d("MainActivity", "All notes observer triggered with ${notes.size} notes")

            // Use submitList with callback to ensure smooth transition
            noteAdapter.submitList(notes) {
                // Scroll to top after data is updated to prevent position issues
                if (notes.isNotEmpty()) {
                    recyclerView.post {
                        recyclerView.scrollToPosition(0)
                    }
                }
                updateEmptyState(notes.isEmpty())
            }
        }

        // Store references and observe
        currentFilterLiveData = allNotesLiveData
        currentFilterObserver = allNotesObserver
        allNotesLiveData.observe(this, allNotesObserver)

        // Trigger search to load data
        noteViewModel.searchNotes(searchEditText.text.toString())
    }

    /**
     * Setup category filter observer specifically for category filtering
     * This ensures only notes from the selected category are loaded and displayed
     */
    private fun setupCategoryFilterObserver(category: String) {
        android.util.Log.d("MainActivity", "setupCategoryFilterObserver called for category: '$category'")

        // Get LiveData for the specific category
        val categoryLiveData = noteViewModel.getNotesByCategory(category)

        // Create simple observer for category notes
        val categoryObserver = androidx.lifecycle.Observer<List<Note>> { notes ->
            android.util.Log.d("MainActivity", "Category observer triggered for '$category' with ${notes.size} notes")

            // Apply search filter if needed
            val filteredNotes = if (searchEditText.text.toString().isNotEmpty()) {
                val searchQuery = searchEditText.text.toString()
                notes.filter { note ->
                    note.title.contains(searchQuery, ignoreCase = true) ||
                    note.content.contains(searchQuery, ignoreCase = true)
                }
            } else {
                notes
            }

            // Use submitList with callback to ensure smooth transition
            noteAdapter.submitList(filteredNotes) {
                // Scroll to top after data is updated to prevent position issues
                if (filteredNotes.isNotEmpty()) {
                    recyclerView.post {
                        recyclerView.scrollToPosition(0)
                    }
                }
                updateEmptyState(filteredNotes.isEmpty())
            }
        }

        // Store references and observe
        currentFilterLiveData = categoryLiveData
        currentFilterObserver = categoryObserver
        categoryLiveData.observe(this, categoryObserver)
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
        adManager.setupBannerAd(this, adView)
    }

    override fun onDestroy() {
        // Destroy AdView to avoid memory leaks
        adManager.destroyBannerAd(adView)
        adView = null

        // Cancel any pending handlers
        pendingCategoryHandler?.removeCallbacksAndMessages(null)
        pendingCategoryHandler = null

        super.onDestroy()
        // Clean up filter observer to prevent memory leaks
        clearCurrentFilterObserver()
    }

    private fun migrateGeneralCategoryToOthers() {
        // One-time migration to update existing "General" notes to "Others"
        // This will only run once and won't affect performance
        lifecycleScope.launch {
            try {
                categoryViewModel.migrateGeneralToOthers()
                android.util.Log.d("MainActivity", "Successfully migrated General category to Others")
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "Error migrating General category: ${e.message}")
            }
        }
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

        if (isFirstLaunch) {
            // First launch - ensure "All" filter is active
            isFirstLaunch = false
            categoryViewModel.deactivateAllCategories()
            setActiveFilter(btnFilterAll)
            filterNotesByCategory(getString(R.string.all_filter))
        } else {
            // Subsequent resumes - refresh data while maintaining filter state
            refreshCurrentView()
        }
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
            hint = getString(R.string.enter_new_category_name)
            setPadding(32, 32, 32, 32)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_primary))
            setHintTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_secondary))
        }

        val builder = AlertDialog.Builder(this)
        builder.setTitle(getString(R.string.quick_add_category_title))
        builder.setMessage(getString(R.string.create_new_category_message))
        builder.setView(editText)

        builder.setPositiveButton(getString(R.string.add)) { _, _ ->
            val categoryName = editText.text.toString().trim()
            if (categoryName.isNotEmpty()) {
                addNewCategory(categoryName)
            } else {
                Toast.makeText(this, getString(R.string.please_enter_category_name), Toast.LENGTH_SHORT).show()
            }
        }

        builder.setNegativeButton(getString(R.string.cancel), null)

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
            Toast.makeText(this, getString(R.string.category_already_exists, categoryName), Toast.LENGTH_SHORT).show()
            // Set existing category as active
            categoryViewModel.setActiveCategory(categoryName)
        } else {
            // Add new category and set as active (this will trigger the observer)
            categoryViewModel.insertCategory(categoryName, setAsActive = true)
            Toast.makeText(this, getString(R.string.category_added_successfully, categoryName), Toast.LENGTH_SHORT).show()

            // The active category observer will handle switching to the new category automatically
        }
    }

    private fun updateCategoryButtons(categories: List<com.example.notediary.data.Category>) {
        // Find all categories that don't have buttons yet (including default categories)
        val newCategories = categories.filter { category ->
            !dynamicCategoryButtons.containsKey(category.name)
        }

        // Add buttons for new categories (including default categories)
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
                if (!isUpdatingFromActiveCategory) {
                    // Set this category as active (this will trigger the observer)
                    categoryViewModel.setActiveCategory(categoryName)
                }
            }
        }

        // Add to container and track it
        categoryButtonsContainer.addView(button)
        dynamicCategoryButtons[categoryName] = button
    }

    private fun updateRecyclerViewLayout() {
        // Temporarily disable animations during layout change
        val originalAnimator = recyclerView.itemAnimator
        recyclerView.itemAnimator = null

        recyclerView.layoutManager = if (isGridView) {
            StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL)
        } else {
            LinearLayoutManager(this)
        }

        noteAdapter.setViewType(
            if (isGridView) NoteAdapter.VIEW_TYPE_GRID
            else NoteAdapter.VIEW_TYPE_LIST
        )

        // Re-enable animations after layout change
        recyclerView.post {
            recyclerView.itemAnimator = originalAnimator
        }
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
                Toast.makeText(this, getString(R.string.refreshed), Toast.LENGTH_SHORT).show()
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
                Toast.makeText(this@MainActivity, getString(R.string.generating_test_data), Toast.LENGTH_SHORT).show()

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
                com.example.notediary.data.NoteComponent.TextComponent(
                    content = "🚀 Launch strategy: Start with core features"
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
                com.example.notediary.data.NoteComponent.TextComponent(
                    content = "⏰ Deadline: Tomorrow at 3 PM"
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
                    Toast.makeText(this, getString(R.string.incorrect_pin), Toast.LENGTH_SHORT).show()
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
            getString(R.string.added_to_favorites)
        } else {
            getString(R.string.removed_from_favorites)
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
            getString(R.string.edit),
            if (note.isPinned) getString(R.string.unpin) else getString(R.string.pin),
            getString(R.string.archive),
            getString(R.string.move_to_bin)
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
                        if (note.isPinned) getString(R.string.note_unpinned) else getString(R.string.note_pinned),
                        Toast.LENGTH_SHORT
                    ).show()
                    // Refresh current view to maintain filter state
                    refreshCurrentView()
                }
                2 -> { // Archive
                    noteViewModel.updateNoteArchiveStatus(note.id, true)
                    Toast.makeText(this, getString(R.string.note_archived), Toast.LENGTH_SHORT).show()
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
            .setMessage(getString(R.string.move_to_bin_confirm, note.title))
            .setIcon(R.drawable.ic_delete)
            .setPositiveButton(R.string.move_to_bin) { _, _ ->
                noteViewModel.moveToRecycleBin(note.id)
                showUndoSnackbar(note)
                // Refresh current view to maintain filter state
                refreshCurrentView()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun showDeleteAllConfirmationDialog() {
        // Get current note count for the dialog message
        val currentNotes = noteAdapter.currentList
        val noteCount = currentNotes.size

        if (noteCount == 0) {
            Toast.makeText(this, getString(R.string.no_notes_to_delete), Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_all_notes_title))
            .setMessage(getString(R.string.delete_all_notes_message))
            .setIcon(R.drawable.ic_delete_forever)
            .setPositiveButton(getString(R.string.delete_all)) { _, _ ->
                deleteAllNotes()
            }
            .setNegativeButton(getString(R.string.cancel), null)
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
                filterNotesByCategory(getString(R.string.all_filter))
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
                Toast.makeText(this, getString(R.string.personal_info_selected), Toast.LENGTH_SHORT).show()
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
            getString(R.string.all_filter) -> rgCategory.check(R.id.rb_all_categories)
            getString(R.string.work_category) -> rgCategory.check(R.id.rb_work)
            getString(R.string.personal_category) -> rgCategory.check(R.id.rb_personal)
            getString(R.string.other_category) -> rgCategory.check(R.id.rb_other)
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
            R.id.rb_work -> getString(R.string.work_category)
            R.id.rb_personal -> getString(R.string.personal_category)
            R.id.rb_other -> getString(R.string.other_category)
            else -> getString(R.string.all_filter)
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
    }

    private fun getFilteredLiveData(criteria: FilterCriteria): LiveData<List<Note>> {
        return when {
            // Priority-specific filters
            criteria.priority != null && criteria.category != getString(R.string.all_filter) -> {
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
            criteria.category != getString(R.string.all_filter) -> {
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
               criteria.category == getString(R.string.all_filter) && criteria.dateRange == FilterCriteria.DateRange.ALL &&
               !criteria.pinnedOnly && !criteria.withReminders && !criteria.withAudio
    }

    private fun isBasedOnPinned(criteria: FilterCriteria): Boolean {
        return criteria.pinnedOnly && criteria.priority == null &&
               criteria.category == getString(R.string.all_filter) && criteria.dateRange == FilterCriteria.DateRange.ALL &&
               !criteria.favoritesOnly && !criteria.withReminders && !criteria.withAudio
    }

    private fun isBasedOnReminders(criteria: FilterCriteria): Boolean {
        return criteria.withReminders && criteria.priority == null &&
               criteria.category == getString(R.string.all_filter) && criteria.dateRange == FilterCriteria.DateRange.ALL &&
               !criteria.favoritesOnly && !criteria.pinnedOnly && !criteria.withAudio
    }

    private fun isBasedOnAudio(criteria: FilterCriteria): Boolean {
        return criteria.withAudio && criteria.priority == null &&
               criteria.category == getString(R.string.all_filter) && criteria.dateRange == FilterCriteria.DateRange.ALL &&
               !criteria.favoritesOnly && !criteria.pinnedOnly && !criteria.withReminders
    }

    private fun updateFilterButtonStates(criteria: FilterCriteria) {
        // Update category filter buttons to reflect the current filter
        when (criteria.category) {
            getString(R.string.all_filter) -> setActiveFilter(btnFilterAll)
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
            getString(R.string.date_newest_first),
            getString(R.string.date_oldest_first),
            getString(R.string.title_a_to_z),
            getString(R.string.title_z_to_a),
            getString(R.string.priority_high_to_low),
            getString(R.string.priority_low_to_high)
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
        Toast.makeText(this, getString(R.string.notes_sorted), Toast.LENGTH_SHORT).show()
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
                        Toast.makeText(this@MainActivity, getString(R.string.opening_note, note.title), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@MainActivity, getString(R.string.note_not_found), Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, getString(R.string.error_opening_note), Toast.LENGTH_SHORT).show()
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
        Toast.makeText(this, getString(R.string.selection_mode_tip), Toast.LENGTH_SHORT).show()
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
            Toast.makeText(this, getString(R.string.no_notes_selected), Toast.LENGTH_SHORT).show()
            return
        }

        // Show confirmation dialog
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_notes_title))
            .setMessage(getString(R.string.delete_selected_notes_message, selectedNoteIds.size))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                // Delete selected notes
                lifecycleScope.launch {
                    try {
                        selectedNoteIds.forEach { noteId ->
                            noteViewModel.moveToRecycleBin(noteId)
                        }
                        Toast.makeText(this@MainActivity, "${selectedNoteIds.size} note(s) moved to recycle bin", Toast.LENGTH_SHORT).show()
                        exitSelectionMode()
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, getString(R.string.error_deleting_notes, e.message), Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

}
