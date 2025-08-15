package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout

import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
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
            finish()
        }

        findViewById<View>(R.id.btn_menu).setOnClickListener {
            // Show menu if needed
        }
    }

    private fun setupViewModel() {
        tagViewModel = ViewModelProvider(this)[TagViewModel::class.java]
    }

    private fun setupRecyclerView() {
        tagAdapter = TagListAdapter(
            onTagClick = { tag ->
                // Navigate to TagNotesActivity to show notes with this tag
                val intent = Intent(this, TagNotesActivity::class.java)
                intent.putExtra(TagNotesActivity.EXTRA_TAG_ID, tag.id)
                intent.putExtra(TagNotesActivity.EXTRA_TAG_NAME, tag.name)
                startActivity(intent)
            }
        )

        rvTags.apply {
            adapter = tagAdapter
            layoutManager = LinearLayoutManager(this@TagsActivity)
        }
    }

    private fun setupClickListeners() {
        // No click listeners needed for now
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


}
