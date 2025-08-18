package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.MainActivity
import com.example.notediary.R
import com.example.notediary.adapter.TagListAdapter
import com.example.notediary.data.Tag
import com.example.notediary.viewmodel.TagViewModel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TagsActivity : AppCompatActivity() {

    private lateinit var rvTags: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout

    private lateinit var tagViewModel: TagViewModel
    private lateinit var tagAdapter: TagListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tags)

        // Enable edge-to-edge with light icons (match MainActivity background)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)

        initViews()
        setupToolbar()
        setupViewModel()
        setupRecyclerView()
        setupClickListeners()
        observeTags()
    }

    private fun initViews() {
        rvTags = findViewById(R.id.rv_tags)
        emptyStateLayout = findViewById(R.id.empty_state_layout)

        // Apply status bar margin to toolbar so it sits below status bar
        val toolbar = findViewById<View>(R.id.toolbar)
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(toolbar)

        // Setup toolbar
        findViewById<View>(R.id.btn_back).setOnClickListener {
            if (tagAdapter.isInSelectionMode()) {
                exitSelectionMode()
            } else {
                finish()
            }
        }

        // Removed custom menu button - using toolbar overflow menu instead
    }

    private fun setupToolbar() {
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
    }

    private fun setupViewModel() {
        tagViewModel = ViewModelProvider(this)[TagViewModel::class.java]
    }

    private fun setupRecyclerView() {
        tagAdapter = TagListAdapter(
            onTagClick = { tag ->
                if (!tagAdapter.isInSelectionMode()) {
                    // Navigate to TagNotesActivity to show notes with this tag
                    val intent = Intent(this, TagNotesActivity::class.java)
                    intent.putExtra(TagNotesActivity.EXTRA_TAG_ID, tag.id)
                    intent.putExtra(TagNotesActivity.EXTRA_TAG_NAME, tag.name)
                    startActivity(intent)
                }
            },
            onTagLongClick = { tag ->
                enterSelectionMode()
            },
            onSelectionChanged = { selectedTags ->
                updateSelectionUI(selectedTags)
            }
        )

        rvTags.apply {
            adapter = tagAdapter
            layoutManager = LinearLayoutManager(this@TagsActivity)
        }
    }

    private fun setupClickListeners() {
        // Setup selection action bar buttons
        findViewById<ImageButton>(R.id.btn_delete_selected)?.setOnClickListener {
            deleteSelectedTags()
        }

        findViewById<Button>(R.id.btn_cancel_selection)?.setOnClickListener {
            exitSelectionMode()
        }
    }

    private fun observeTags() {
        tagViewModel.allTags.observe(this) { tags ->
            tagAdapter.updateTags(tags)
            updateEmptyState(tags.isEmpty())
            
            // Load note counts for each tag
            loadTagNoteCounts(tags)
        }
    }

    private fun loadTagNoteCounts(tags: List<Tag>) {
        CoroutineScope(Dispatchers.IO).launch {
            val counts = mutableMapOf<Long, Int>()
            
            for (tag in tags) {
                val count = tagViewModel.getNoteCountForTagSync(tag.id)
                counts[tag.id] = count
            }
            
            withContext(Dispatchers.Main) {
                tagAdapter.updateTagNoteCounts(counts)
            }
        }
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        rvTags.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    // Overflow menu methods
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_tags, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                if (tagAdapter.isInSelectionMode()) {
                    exitSelectionMode()
                } else {
                    finish()
                }
                true
            }
            R.id.action_select_delete -> {
                enterSelectionMode()
                true
            }
            R.id.action_add_tag -> {
                // TODO: Implement add tag functionality
                Toast.makeText(this, "Add tag feature coming soon", Toast.LENGTH_SHORT).show()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // Removed showMenuOptions method - now using toolbar overflow menu

    // Selection mode methods (these were missing)
    private fun enterSelectionMode() {
        tagAdapter.setSelectionMode(true)
        findViewById<LinearLayout>(R.id.selection_action_bar)?.visibility = View.VISIBLE
        Toast.makeText(this, "Selection mode: Tap tags to select", Toast.LENGTH_SHORT).show()
    }

    private fun exitSelectionMode() {
        tagAdapter.setSelectionMode(false)
        findViewById<LinearLayout>(R.id.selection_action_bar)?.visibility = View.GONE
    }

    private fun updateSelectionUI(selectedTags: Set<Tag>) {
        val count = selectedTags.size
        findViewById<TextView>(R.id.tv_selection_count)?.text = if (count == 1) "1 tag selected" else "$count tags selected"
        findViewById<ImageButton>(R.id.btn_delete_selected)?.isEnabled = count > 0
    }

    private fun deleteSelectedTags() {
        val selectedTags = tagAdapter.getSelectedTags()
        if (selectedTags.isEmpty()) {
            Toast.makeText(this, "No tags selected", Toast.LENGTH_SHORT).show()
            return
        }

        // Show confirmation dialog
        AlertDialog.Builder(this)
            .setTitle("Delete Tags")
            .setMessage("Are you sure you want to delete ${selectedTags.size} selected tag(s)? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                // Delete selected tags
                lifecycleScope.launch {
                    try {
                        for (tag in selectedTags) {
                            tagViewModel.deleteTag(tag)
                        }
                        Toast.makeText(this@TagsActivity, "${selectedTags.size} tag(s) deleted", Toast.LENGTH_SHORT).show()
                        exitSelectionMode()
                    } catch (e: Exception) {
                        Toast.makeText(this@TagsActivity, "Error deleting tags: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onPause() {
        super.onPause()
        // Automatically exit selection mode when leaving TagsActivity
        if (tagAdapter.isInSelectionMode()) {
            exitSelectionMode()
        }
    }

    override fun onBackPressed() {
        if (tagAdapter.isInSelectionMode()) {
            exitSelectionMode()
        } else {
            super.onBackPressed()
        }
    }

}
