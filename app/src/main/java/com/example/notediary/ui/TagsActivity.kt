package com.example.notediary.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.PopupMenu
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
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TagsActivity : AppCompatActivity() {

    private lateinit var rvTags: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var fabCreateTag: FloatingActionButton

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
        fabCreateTag = findViewById(R.id.fab_create_tag)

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
            },
            onTagMenuClick = { tag, view ->
                showTagContextMenu(tag, view)
            }
        )

        rvTags.apply {
            adapter = tagAdapter
            layoutManager = LinearLayoutManager(this@TagsActivity)
        }
    }

    private fun setupClickListeners() {
        fabCreateTag.setOnClickListener {
            showCreateTagDialog()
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

    private fun showCreateTagDialog() {
        // This will be implemented similar to the existing tag creation dialog
        // For now, show a simple toast
        Toast.makeText(this, "Create tag dialog will be implemented", Toast.LENGTH_SHORT).show()
    }

    private fun showTagContextMenu(tag: Tag, view: View) {
        val popup = PopupMenu(this, view)
        popup.menuInflater.inflate(R.menu.menu_tag_context, popup.menu)
        
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_edit_tag -> {
                    editTag(tag)
                    true
                }
                R.id.action_delete_tag -> {
                    showDeleteTagDialog(tag)
                    true
                }
                else -> false
            }
        }
        
        popup.show()
    }

    private fun editTag(tag: Tag) {
        // Open dialog to rename tag quickly
        val input = android.widget.EditText(this).apply {
            setText(tag.name)
            setSelection(text.length)
            hint = "Nhập tên tag"
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Sửa tên tag")
            .setView(input)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu", null)
            .create()

        dialog.setOnShowListener {
            val btn = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            btn.setOnClickListener {
                val newName = input.text.toString().trim()
                when {
                    newName.isEmpty() -> {
                        input.error = "Tên không được để trống"
                    }
                    newName == tag.name -> {
                        dialog.dismiss()
                    }
                    else -> {
                        CoroutineScope(Dispatchers.IO).launch {
                            val existing = tagViewModel.getTagByName(newName)
                            withContext(Dispatchers.Main) {
                                if (existing != null && existing.id != tag.id) {
                                    input.error = "Tag này đã tồn tại"
                                } else {
                                    tagViewModel.updateTag(tag.copy(name = newName))
                                    Toast.makeText(this@TagsActivity, "Đã cập nhật tag", Toast.LENGTH_SHORT).show()
                                    dialog.dismiss()
                                }
                            }
                        }
                    }
                }
            }
        }

        dialog.show()
    }

    private fun showDeleteTagDialog(tag: Tag) {
        AlertDialog.Builder(this)
            .setTitle("Delete Tag")
            .setMessage("Are you sure you want to delete the tag \"${tag.name}\"? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                deleteTag(tag)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteTag(tag: Tag) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                tagViewModel.deleteTag(tag)
                withContext(Dispatchers.Main) {
                    tagAdapter.removeTag(tag)
                    Toast.makeText(this@TagsActivity, "Tag deleted successfully", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@TagsActivity, "Error deleting tag", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
