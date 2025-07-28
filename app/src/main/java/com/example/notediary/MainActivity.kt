package com.example.notediary

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.adapter.NoteAdapter
import com.example.notediary.data.Note
import com.example.notediary.viewmodel.NoteViewModel
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.navigation.NavigationView

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var toolbar: Toolbar
    private lateinit var btnViewGrid: ImageButton
    private lateinit var btnViewList: ImageButton
    private lateinit var btnPopupMenu: ImageButton
    private lateinit var searchView: SearchView
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyState: LinearLayout
    private lateinit var fabAddNote: FloatingActionButton

    // Filter buttons
    private lateinit var btnFilterAll: Button
    private lateinit var btnFilterWork: Button
    private lateinit var btnFilterPersonal: Button
    private lateinit var btnFilterImportant: Button
    private lateinit var btnBookmark: ImageButton

    private lateinit var noteViewModel: NoteViewModel
    private lateinit var noteAdapter: NoteAdapter

    private var isGridView = true // true = grid view, false = list view

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        setupViews()
        setupDrawer()
        setupToolbarButtons()
        setupRecyclerView()
        setupSearchView()
        setupViewModel()
        setupFAB()
        setupViewSwitchButtons()
        setupFilterButtons()
        setupBackPressedCallback()
    }

    private fun setupViews() {
        toolbar = findViewById(R.id.toolbar)
        drawerLayout = findViewById(R.id.drawer_layout)
        navigationView = findViewById(R.id.nav_view)
        btnViewGrid = findViewById(R.id.btn_view_grid)
        btnViewList = findViewById(R.id.btn_view_list)
        btnPopupMenu = findViewById(R.id.btn_popup_menu)
        searchView = findViewById(R.id.search_view)
        recyclerView = findViewById(R.id.recycler_view_notes)
        emptyState = findViewById(R.id.empty_state)
        fabAddNote = findViewById(R.id.fab_add_note)

        // Filter buttons
        btnFilterAll = findViewById(R.id.btn_filter_all)
        btnFilterWork = findViewById(R.id.btn_filter_work)
        btnFilterPersonal = findViewById(R.id.btn_filter_personal)
        btnFilterImportant = findViewById(R.id.btn_filter_important)
        btnBookmark = findViewById(R.id.btn_bookmark)

        setSupportActionBar(toolbar)
        navigationView.setNavigationItemSelectedListener(this)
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
            onDeleteClick = { note -> onDeleteClick(note) }
        )

        recyclerView.adapter = noteAdapter
        updateRecyclerViewLayout()
    }

    private fun setupSearchView() {
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                noteViewModel.searchNotes(newText ?: "")
                return true
            }
        })
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]

        noteViewModel.searchResults.observe(this) { notes ->
            noteAdapter.submitList(notes)
            updateEmptyState(notes.isEmpty())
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

        // Switch RecyclerView to grid layout
        recyclerView.layoutManager = GridLayoutManager(this, 2)
        noteAdapter.setViewType(NoteAdapter.VIEW_TYPE_GRID)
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
    }

    private fun setupFilterButtons() {
        btnFilterAll.setOnClickListener {
            setActiveFilter(btnFilterAll)
            // TODO: Filter all notes
        }

        btnFilterWork.setOnClickListener {
            setActiveFilter(btnFilterWork)
            // TODO: Filter work notes
        }

        btnFilterPersonal.setOnClickListener {
            setActiveFilter(btnFilterPersonal)
            // TODO: Filter personal notes
        }

        btnFilterImportant.setOnClickListener {
            setActiveFilter(btnFilterImportant)
            // TODO: Filter important notes
        }

        btnBookmark.setOnClickListener {
            // TODO: Show bookmarked notes
        }
    }

    private fun setActiveFilter(activeButton: Button) {
        // Reset all buttons to inactive
        btnFilterAll.setBackgroundResource(R.drawable.filter_tab_inactive)
        btnFilterAll.setTextColor(resources.getColor(android.R.color.darker_gray, null))

        btnFilterWork.setBackgroundResource(R.drawable.filter_tab_inactive)
        btnFilterWork.setTextColor(resources.getColor(android.R.color.darker_gray, null))

        btnFilterPersonal.setBackgroundResource(R.drawable.filter_tab_inactive)
        btnFilterPersonal.setTextColor(resources.getColor(android.R.color.darker_gray, null))

        btnFilterImportant.setBackgroundResource(R.drawable.filter_tab_inactive)
        btnFilterImportant.setTextColor(resources.getColor(android.R.color.darker_gray, null))

        // Set active button
        activeButton.setBackgroundResource(R.drawable.filter_tab_active)
        activeButton.setTextColor(resources.getColor(android.R.color.white, null))
    }

    companion object {
        private const val ADD_NOTE_REQUEST_CODE = 1001
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ADD_NOTE_REQUEST_CODE && resultCode == RESULT_OK) {
            // Refresh the search to show new note
            noteViewModel.searchNotes(searchView.query.toString())
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh data when returning to MainActivity
        noteViewModel.searchNotes(searchView.query.toString())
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

    private fun updateRecyclerViewLayout() {
        recyclerView.layoutManager = if (isGridView) {
            GridLayoutManager(this, 2)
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
        Toast.makeText(this, "Clicked: ${note.title}", Toast.LENGTH_SHORT).show()
        // TODO: Navigate to note detail/edit screen
    }

    private fun onFavoriteClick(note: Note) {
        noteViewModel.toggleFavorite(note)
        Toast.makeText(
            this,
            if (note.isFavorite) "Removed from favorites" else "Added to favorites",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun onDeleteClick(note: Note) {
        noteViewModel.deleteNote(note)
        Toast.makeText(this, "Note deleted", Toast.LENGTH_SHORT).show()
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_home -> {
                Toast.makeText(this, "Home selected", Toast.LENGTH_SHORT).show()
            }
            R.id.nav_notes -> {
                Toast.makeText(this, "My Notes selected", Toast.LENGTH_SHORT).show()
            }
            R.id.nav_diary -> {
                Toast.makeText(this, "Diary Entries selected", Toast.LENGTH_SHORT).show()
            }
            R.id.nav_categories -> {
                Toast.makeText(this, "Categories selected", Toast.LENGTH_SHORT).show()
            }
            R.id.nav_settings -> {
                Toast.makeText(this, "Settings selected", Toast.LENGTH_SHORT).show()
            }
            R.id.nav_about -> {
                Toast.makeText(this, "About selected", Toast.LENGTH_SHORT).show()
            }
            R.id.nav_logout -> {
                Toast.makeText(this, "Logout selected", Toast.LENGTH_SHORT).show()
            }
        }

        drawerLayout.closeDrawer(GravityCompat.START)
        return true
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
}
