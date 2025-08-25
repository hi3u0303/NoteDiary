package com.example.notediary.ui

import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.AddNoteActivity
import com.example.notediary.R
import com.example.notediary.data.Note
import com.example.notediary.adapter.NoteAdapter
import com.example.notediary.adapter.OnTagsLoadListener
import com.example.notediary.ui.dialogs.SortDialogFragment
import com.example.notediary.viewmodel.NoteViewModel
import com.example.notediary.viewmodel.TagViewModel
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar
import android.widget.PopupMenu
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.animation.ObjectAnimator
import android.view.animation.DecelerateInterpolator
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.Build

class RecycleBinActivity : AppCompatActivity(), OnTagsLoadListener {
    override suspend fun getTagsForNote(noteId: Long): List<com.example.notediary.data.Tag> {
        return try {
            tagViewModel?.getTagsForNoteSync(noteId) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private lateinit var toolbar: androidx.appcompat.widget.Toolbar
    private lateinit var recyclerViewNotes: androidx.recyclerview.widget.RecyclerView
    private lateinit var emptyStateLayout: android.widget.LinearLayout
    private lateinit var noteViewModel: NoteViewModel
    private var tagViewModel: TagViewModel? = null
    private lateinit var noteAdapter: NoteAdapter
    private var isGridLayout = false
    private var isSelectionMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recycle_bin)
        // Edge-to-edge with light icons (match MainActivity background)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)


        initViews()
        setupViewModel()
        setupToolbar()
        setupRecyclerView()
        observeNotes()
        setupEmptyState()
        checkAndCleanupOldNotes()
    }

    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        // Apply margin inset to toolbar now that it's initialized
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(toolbar)

        recyclerViewNotes = findViewById(R.id.recyclerViewNotes)
        emptyStateLayout = findViewById(R.id.emptyStateLayout)
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
        tagViewModel = ViewModelProvider(this)[com.example.notediary.viewmodel.TagViewModel::class.java]
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = getString(R.string.recycle_bin_activity_title)
        }
    }

    private fun setupRecyclerView() {
        noteAdapter = NoteAdapter(
            onNoteClick = { note ->
                if (isSelectionMode) {
                    // In selection mode, clicking toggles selection
                    noteAdapter.toggleNoteSelection(note.id)
                    updateSelectionUI(noteAdapter.getSelectedCount())
                } else {
                    // Open in view mode
                    val intent = Intent(this, AddNoteActivity::class.java)
                    intent.putExtra(getString(R.string.note_id_extra), note.id)
                    intent.putExtra(getString(R.string.is_view_mode), true)
                    startActivity(intent)
                }
            },
            onFavoriteClick = { note -> /* probably not used in bin */ },
            onNoteLongClick = { note -> showNoteContextMenu(note) },
            tagViewModel = tagViewModel,
            onTagsLoadListener = this,
            coroutineScope = lifecycleScope,
            onSelectionChanged = { count -> updateSelectionUI(count) }
        )
        recyclerViewNotes.apply {
            adapter = noteAdapter
            layoutManager = LinearLayoutManager(this@RecycleBinActivity)
        }

        // Setup swipe gestures
        val itemTouchHelper = ItemTouchHelper(SwipeToActionCallback())
        itemTouchHelper.attachToRecyclerView(recyclerViewNotes)
    }

    private fun observeNotes() {
        noteViewModel.getDeletedNotes().observe(this) { notes ->
            noteAdapter.submitList(notes)
            updateEmptyState(notes.isEmpty())
            invalidateOptionsMenu()

            // Update toolbar subtitle with count
            supportActionBar?.subtitle = if (notes.isNotEmpty()) {
                "${notes.size} ${if (notes.size == 1) getString(R.string.note_singular) else getString(R.string.notes_plural)}"
            } else null

            // Show hint about long-press functionality when there are notes
            if (notes.isNotEmpty() && !hasShownLongPressHint()) {
                showLongPressHint()
            }
        }
    }

    private fun setupEmptyState() {
        // Empty state content is now defined in layout_empty_state_recycle_bin.xml
        // No need to set content programmatically
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerViewNotes.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    private fun checkAndCleanupOldNotes() {
        lifecycleScope.launch {
            try {
                val oldNotesCount = noteViewModel.getOldDeletedNotesCount()
                if (oldNotesCount > 0) {
                    showAutoDeleteDialog(oldNotesCount)
                }
            } catch (e: Exception) {
                android.util.Log.e("RecycleBinActivity", "Error checking old notes: ${e.message}")
            }
        }
    }

    private fun showAutoDeleteDialog(count: Int) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.auto_cleanup))
            .setMessage(getString(R.string.auto_cleanup_message, count))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                performAutoCleanup()
            }
            .setNegativeButton(getString(R.string.keep)) { _, _ ->
                // Do nothing, keep the notes
            }
            .setNeutralButton(getString(R.string.dont_ask_again)) { _, _ ->
                // Save preference to not show this dialog again
                // You can implement SharedPreferences here if needed
            }
            .show()
    }

    private fun performAutoCleanup() {
        lifecycleScope.launch {
            try {
                noteViewModel.cleanupOldDeletedNotes()
                Toast.makeText(this@RecycleBinActivity, getString(R.string.old_notes_cleaned_up), Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@RecycleBinActivity, getString(R.string.error_during_cleanup, e.message), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showEmptyRecycleBinDialog() {
        val noteCount = noteAdapter.currentList.size
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.empty_recycle_bin))
            .setMessage(getString(R.string.empty_recycle_bin_confirm, noteCount))
            .setIcon(R.drawable.ic_delete_sweep)
            .setPositiveButton(getString(R.string.empty)) { _, _ ->
                emptyRecycleBin()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun emptyRecycleBin() {
        val allNotes = noteAdapter.currentList.toList()
        allNotes.forEach { note ->
            noteViewModel.permanentlyDeleteNote(note.id)
        }
        Toast.makeText(this, "${allNotes.size} notes deleted permanently", Toast.LENGTH_SHORT).show()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_recycle_bin, menu)
        updateMenuVisibility(menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu?): Boolean {
        updateMenuVisibility(menu)
        return super.onPrepareOptionsMenu(menu)
    }

    private fun updateMenuVisibility(menu: Menu?) {
        menu?.let {
            val hasNotes = (noteAdapter.currentList?.isNotEmpty() ?: false)
            val selectedCount = if (isSelectionMode) noteAdapter.getSelectedCount() else 0

            if (isSelectionMode) {
                // Selection mode: show selection-related items
                it.findItem(R.id.action_select)?.isVisible = false
                it.findItem(R.id.action_sort)?.isVisible = false
                it.findItem(R.id.action_restore_all)?.isVisible = false
                it.findItem(R.id.action_empty_recycle_bin)?.isVisible = false
                it.findItem(R.id.action_restore)?.isVisible = selectedCount > 0
                it.findItem(R.id.action_delete_permanently)?.isVisible = selectedCount > 0
                it.findItem(R.id.action_cancel_selection)?.isVisible = true
            } else {
                // Normal mode: show normal items
                it.findItem(R.id.action_select)?.isVisible = hasNotes
                it.findItem(R.id.action_sort)?.isVisible = hasNotes
                it.findItem(R.id.action_restore_all)?.isVisible = hasNotes
                it.findItem(R.id.action_empty_recycle_bin)?.isVisible = hasNotes
                it.findItem(R.id.action_restore)?.isVisible = false
                it.findItem(R.id.action_delete_permanently)?.isVisible = false
                it.findItem(R.id.action_cancel_selection)?.isVisible = false
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_select -> {
                enterSelectionMode()
                true
            }
            R.id.action_sort -> {
                showSortDialog()
                true
            }
            R.id.action_restore_all -> {
                showRestoreAllDialog()
                true
            }
            R.id.action_empty_recycle_bin -> {
                showEmptyRecycleBinDialog()
                true
            }
            R.id.action_restore -> {
                restoreSelectedNotes()
                true
            }
            R.id.action_delete_permanently -> {
                deleteSelectedNotes()
                true
            }
            R.id.action_cancel_selection -> {
                exitSelectionMode()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }



    private fun showSortDialog() {
        val sortDialog = SortDialogFragment()
        sortDialog.show(supportFragmentManager, "SortDialog")
    }

    // Selection-related actions removed


    private fun performHapticFeedback() {
        try {
            val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(50)
            }
        } catch (e: Exception) {
            // Ignore if vibration is not available
        }
    }

    private fun showNoteContextMenu(note: Note) {
        // Find the view holder for this note to anchor the popup menu
        val position = noteAdapter.currentList.indexOf(note)
        if (position != -1) {
            val viewHolder = recyclerViewNotes.findViewHolderForAdapterPosition(position)
            viewHolder?.itemView?.let { anchorView ->
                val wrapper = ContextThemeWrapper(this, R.style.WhitePopupMenuOverlay)
                val popup = PopupMenu(wrapper, anchorView)
                popup.menuInflater.inflate(R.menu.recycle_bin_context_menu, popup.menu)

                // Add visual feedback - highlight the item temporarily
                anchorView.alpha = 0.7f
                val fadeInAnimator = ObjectAnimator.ofFloat(anchorView, "alpha", 0.7f, 1.0f)
                fadeInAnimator.duration = 200
                fadeInAnimator.interpolator = DecelerateInterpolator()

                popup.setOnMenuItemClickListener { item ->
                    when (item.itemId) {
                        R.id.action_restore_single -> {
                            restoreNoteWithUndo(note)
                            true
                        }
                        R.id.action_view_details -> {
                            showNoteDetails(note)
                            true
                        }
                        R.id.action_delete_permanently_single -> {
                            showDeleteConfirmationDialog(note)
                            true
                        }
                        else -> false
                    }
                }

                popup.setOnDismissListener {
                    // Restore normal appearance when menu is dismissed
                    fadeInAnimator.start()
                }

                popup.show()
            }
        }
    }

    private fun showNoteDetails(note: Note) {
        val details = buildString {
            append("Title: "); append(note.title); append("\n\n")
            append("Content: "); append(note.content); append("\n\n")
            append("Category: "); append(note.category); append("\n")
            append("Created: "); append(android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", note.createdAt)); append("\n")
            append("Updated: "); append(android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", note.updatedAt)); append("\n")
            note.deletedAt?.let {
                append("Deleted: "); append(android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", it)); append("\n")
            }
            append("Priority: "); append(note.priority.toString()); append("\n")
            if (note.isFavorite) append("⭐ Favorite\n")
            if (note.isPinned) append("📌 Pinned\n")
            note.audioPath?.let { append("🎤 Has audio recording\n") }
            note.reminderDateTime?.let {
                append("⏰ Reminder: "); append(android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", it)); append("\n")
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Note Details")
            .setMessage(details)
            .setPositiveButton("Close", null)
            .setNeutralButton("Restore") { _, _ ->
                restoreNoteWithUndo(note)
            }
            .show()
    }



    // Swipe gesture callback for restore and delete actions
    private inner class SwipeToActionCallback : ItemTouchHelper.SimpleCallback(
        0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
    ) {
        private val restoreIcon = ContextCompat.getDrawable(this@RecycleBinActivity, R.drawable.ic_restore)
        private val deleteIcon = ContextCompat.getDrawable(this@RecycleBinActivity, R.drawable.ic_delete_forever)
        private val restoreBackground = ColorDrawable(ContextCompat.getColor(this@RecycleBinActivity, R.color.green_500))
        private val deleteBackground = ColorDrawable(ContextCompat.getColor(this@RecycleBinActivity, R.color.red_500))

        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ): Boolean = false

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
            val position = viewHolder.adapterPosition
            val note = noteAdapter.currentList[position]

            when (direction) {
                ItemTouchHelper.LEFT -> {
                    // Swipe left to restore
                    restoreNoteWithUndo(note)
                }
                ItemTouchHelper.RIGHT -> {
                    // Swipe right to delete permanently
                    showDeleteConfirmationDialog(note)
                }
            }
        }

        override fun onChildDraw(
            c: Canvas,
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            dX: Float,
            dY: Float,
            actionState: Int,
            isCurrentlyActive: Boolean
        ) {
            val itemView = viewHolder.itemView
            val iconMargin = (itemView.height - (restoreIcon?.intrinsicHeight ?: 0)) / 2

            if (dX > 0) {
                // Swiping right - Delete action
                deleteBackground.setBounds(
                    itemView.left,
                    itemView.top,
                    itemView.left + dX.toInt(),
                    itemView.bottom
                )
                deleteBackground.draw(c)

                deleteIcon?.let { icon ->
                    val iconTop = itemView.top + iconMargin
                    val iconLeft = itemView.left + iconMargin
                    val iconRight = iconLeft + icon.intrinsicWidth
                    val iconBottom = iconTop + icon.intrinsicHeight

                    if (dX > iconMargin + icon.intrinsicWidth) {
                        icon.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                        icon.draw(c)
                    }
                }
            } else if (dX < 0) {
                // Swiping left - Restore action
                restoreBackground.setBounds(
                    itemView.right + dX.toInt(),
                    itemView.top,
                    itemView.right,
                    itemView.bottom
                )
                restoreBackground.draw(c)

                restoreIcon?.let { icon ->
                    val iconTop = itemView.top + iconMargin
                    val iconRight = itemView.right - iconMargin
                    val iconLeft = iconRight - icon.intrinsicWidth
                    val iconBottom = iconTop + icon.intrinsicHeight

                    if (-dX > iconMargin + icon.intrinsicWidth) {
                        icon.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                        icon.draw(c)
                    }
                }
            }

            super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
        }
    }

    private fun restoreNoteWithUndo(note: Note) {
        noteViewModel.restoreFromRecycleBin(note.id)

        Snackbar.make(recyclerViewNotes, "\"${note.title}\" restored", Snackbar.LENGTH_LONG)
            .setAction("UNDO") {
                noteViewModel.moveToRecycleBin(note.id)
            }
            .setActionTextColor(ContextCompat.getColor(this, R.color.primary_color))
            .show()
    }

    private fun showDeleteConfirmationDialog(note: Note) {
        AlertDialog.Builder(this)
            .setTitle("Delete permanently")
            .setMessage("Are you sure you want to permanently delete \"${note.title}\"?\n\nThis action cannot be undone and the note will be lost forever.")
            .setIcon(R.drawable.ic_delete_forever)
            .setPositiveButton("Delete") { _, _ ->
                noteViewModel.permanentlyDeleteNote(note.id)
                Toast.makeText(this, "\"${note.title}\" deleted permanently", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel") { _, _ ->
                // Refresh the adapter to restore the item position
                noteAdapter.notifyDataSetChanged()
            }
            .setOnCancelListener {
                // Refresh the adapter to restore the item position
                noteAdapter.notifyDataSetChanged()
            }
            .show()
    }

    private fun hasShownLongPressHint(): Boolean {
        val prefs = getSharedPreferences("recycle_bin_prefs", MODE_PRIVATE)
        return prefs.getBoolean("has_shown_long_press_hint", false)
    }

    private fun showLongPressHint() {
        val prefs = getSharedPreferences("recycle_bin_prefs", MODE_PRIVATE)
        prefs.edit().putBoolean("has_shown_long_press_hint", true).apply()

        Snackbar.make(recyclerViewNotes, "💡 Tip: Long press any note for quick actions", Snackbar.LENGTH_LONG)
            .setAction("GOT IT") { /* Dismiss */ }
            .setActionTextColor(ContextCompat.getColor(this, R.color.primary_color))
            .show()
    }



    // Selection mode methods
    private fun updateSelectionUI(selectedCount: Int) {
        android.util.Log.d("RecycleBinActivity", "Selection changed: $selectedCount notes selected")
        invalidateOptionsMenu()
    }

    private fun enterSelectionMode() {
        isSelectionMode = true
        noteAdapter.setSelectionMode(true)
        invalidateOptionsMenu()
        Toast.makeText(this, "Selection mode: Tap notes to select", Toast.LENGTH_SHORT).show()
    }

    private fun exitSelectionMode() {
        isSelectionMode = false
        noteAdapter.setSelectionMode(false)
        noteAdapter.clearSelection()
        invalidateOptionsMenu()
    }

    private fun restoreSelectedNotes() {
        val selectedNoteIds = noteAdapter.getSelectedNotes()
        if (selectedNoteIds.isEmpty()) {
            Toast.makeText(this, "No notes selected", Toast.LENGTH_SHORT).show()
            return
        }

        // Show confirmation dialog
        AlertDialog.Builder(this)
            .setTitle("Restore Notes")
            .setMessage("Are you sure you want to restore ${selectedNoteIds.size} selected note(s)?")
            .setIcon(R.drawable.ic_restore)
            .setPositiveButton("Restore") { _, _ ->
                // Restore selected notes
                lifecycleScope.launch {
                    try {
                        selectedNoteIds.forEach { noteId ->
                            noteViewModel.restoreFromRecycleBin(noteId)
                        }
                        Toast.makeText(this@RecycleBinActivity, "${selectedNoteIds.size} note(s) restored", Toast.LENGTH_SHORT).show()
                        exitSelectionMode()
                    } catch (e: Exception) {
                        Toast.makeText(this@RecycleBinActivity, "Error restoring notes: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteSelectedNotes() {
        val selectedNoteIds = noteAdapter.getSelectedNotes()
        if (selectedNoteIds.isEmpty()) {
            Toast.makeText(this, "No notes selected", Toast.LENGTH_SHORT).show()
            return
        }

        // Show confirmation dialog
        AlertDialog.Builder(this)
            .setTitle("Delete Notes Permanently")
            .setMessage("Are you sure you want to permanently delete ${selectedNoteIds.size} selected note(s)? This action cannot be undone.")
            .setIcon(R.drawable.ic_delete_forever)
            .setPositiveButton("Delete") { _, _ ->
                // Delete selected notes permanently
                lifecycleScope.launch {
                    try {
                        selectedNoteIds.forEach { noteId ->
                            noteViewModel.permanentlyDeleteNote(noteId)
                        }
                        Toast.makeText(this@RecycleBinActivity, "${selectedNoteIds.size} note(s) deleted permanently", Toast.LENGTH_SHORT).show()
                        exitSelectionMode()
                    } catch (e: Exception) {
                        Toast.makeText(this@RecycleBinActivity, "Error deleting notes: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showRestoreAllDialog() {
        val noteCount = noteAdapter.currentList.size
        if (noteCount == 0) {
            Toast.makeText(this, "No notes to restore", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Restore All Notes")
            .setMessage("Are you sure you want to restore all $noteCount notes from the recycle bin?")
            .setIcon(R.drawable.ic_restore)
            .setPositiveButton("Restore") { _, _ ->
                restoreAllNotes()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun restoreAllNotes() {
        val allNotes = noteAdapter.currentList.toList()
        lifecycleScope.launch {
            try {
                allNotes.forEach { note ->
                    noteViewModel.restoreFromRecycleBin(note.id)
                }
                Toast.makeText(this@RecycleBinActivity, "${allNotes.size} notes restored", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@RecycleBinActivity, "Error restoring notes: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isSelectionMode) {
            exitSelectionMode()
        } else {
            super.onBackPressed()
        }
    }
}
