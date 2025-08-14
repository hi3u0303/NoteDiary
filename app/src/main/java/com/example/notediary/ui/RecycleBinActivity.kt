package com.example.notediary.ui

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.AddNoteActivity
import com.example.notediary.R
import com.example.notediary.data.Note
import com.example.notediary.ui.adapters.NotesAdapter
import com.example.notediary.ui.dialogs.SortDialogFragment
import com.example.notediary.viewmodel.NoteViewModel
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

class RecycleBinActivity : AppCompatActivity(), NotesAdapter.OnNoteClickListener {

    private lateinit var toolbar: androidx.appcompat.widget.Toolbar
    private lateinit var recyclerViewNotes: androidx.recyclerview.widget.RecyclerView
    private lateinit var emptyStateLayout: android.widget.LinearLayout
    private lateinit var noteViewModel: NoteViewModel
    private lateinit var notesAdapter: NotesAdapter
    private var isGridLayout = false
    private var selectedNotes = mutableSetOf<Note>()
    private var isSelectionMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recycle_bin)
        // Edge-to-edge with light status bar (dark icons)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = true)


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
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = "Recycle bin"
        }
    }

    private fun setupRecyclerView() {
        notesAdapter = NotesAdapter(this, isRecycleBinMode = true)
        recyclerViewNotes.apply {
            adapter = notesAdapter
            layoutManager = LinearLayoutManager(this@RecycleBinActivity)
        }

        // Setup swipe gestures
        val itemTouchHelper = ItemTouchHelper(SwipeToActionCallback())
        itemTouchHelper.attachToRecyclerView(recyclerViewNotes)
    }

    private fun observeNotes() {
        noteViewModel.getDeletedNotes().observe(this) { notes ->
            notesAdapter.submitList(notes)
            updateEmptyState(notes.isEmpty())
            invalidateOptionsMenu()

            // Update toolbar subtitle with count
            supportActionBar?.subtitle = if (notes.isNotEmpty()) {
                "${notes.size} ${if (notes.size == 1) "note" else "notes"}"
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
            .setTitle("Auto-cleanup")
            .setMessage("Found $count notes that have been in recycle bin for more than 30 days. Would you like to delete them permanently to free up space?")
            .setPositiveButton("Delete") { _, _ ->
                performAutoCleanup()
            }
            .setNegativeButton("Keep") { _, _ ->
                // Do nothing, keep the notes
            }
            .setNeutralButton("Don't ask again") { _, _ ->
                // Save preference to not show this dialog again
                // You can implement SharedPreferences here if needed
            }
            .show()
    }

    private fun performAutoCleanup() {
        lifecycleScope.launch {
            try {
                noteViewModel.cleanupOldDeletedNotes()
                Toast.makeText(this@RecycleBinActivity, "Old notes cleaned up successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@RecycleBinActivity, "Error during cleanup: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showEmptyRecycleBinDialog() {
        val noteCount = notesAdapter.currentList.size
        AlertDialog.Builder(this)
            .setTitle("Empty Recycle Bin")
            .setMessage("Are you sure you want to permanently delete all $noteCount notes in the recycle bin? This action cannot be undone.")
            .setIcon(R.drawable.ic_delete_sweep)
            .setPositiveButton("Empty") { _, _ ->
                emptyRecycleBin()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun emptyRecycleBin() {
        val allNotes = notesAdapter.currentList.toList()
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
            val hasNotes = notesAdapter.currentList.isNotEmpty()
            it.findItem(R.id.action_select)?.isVisible = !isSelectionMode && hasNotes
            it.findItem(R.id.action_sort)?.isVisible = !isSelectionMode && hasNotes
            it.findItem(R.id.action_empty_recycle_bin)?.isVisible = !isSelectionMode && hasNotes
            it.findItem(R.id.action_restore)?.isVisible = isSelectionMode && selectedNotes.isNotEmpty()
            it.findItem(R.id.action_delete_permanently)?.isVisible = isSelectionMode && selectedNotes.isNotEmpty()
            it.findItem(R.id.action_cancel_selection)?.isVisible = isSelectionMode
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                if (isSelectionMode) {
                    exitSelectionMode()
                } else {
                    finish()
                }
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
            R.id.action_restore -> {
                restoreSelectedNotes()
                true
            }
            R.id.action_delete_permanently -> {
                showDeletePermanentlyDialog()
                true
            }
            R.id.action_cancel_selection -> {
                exitSelectionMode()
                true
            }
            R.id.action_empty_recycle_bin -> {
                showEmptyRecycleBinDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun enterSelectionMode() {
        isSelectionMode = true
        notesAdapter.setSelectionMode(true)

        // Sync any existing selections with the adapter
        selectedNotes.forEach { note ->
            notesAdapter.selectNote(note)
        }

        supportActionBar?.title = if (selectedNotes.isEmpty()) "Select notes" else "${selectedNotes.size} selected"
        invalidateOptionsMenu()
    }

    private fun exitSelectionMode() {
        isSelectionMode = false
        selectedNotes.clear()
        notesAdapter.setSelectionMode(false)
        notesAdapter.clearSelection()
        supportActionBar?.title = "Recycle bin"
        invalidateOptionsMenu()
    }

    private fun showSortDialog() {
        val sortDialog = SortDialogFragment()
        sortDialog.show(supportFragmentManager, "SortDialog")
    }

    private fun restoreSelectedNotes() {
        val count = selectedNotes.size
        val notesToRestore = selectedNotes.toList() // Create a copy

        selectedNotes.forEach { note ->
            noteViewModel.restoreFromRecycleBin(note.id)
        }

        Snackbar.make(recyclerViewNotes, "$count notes restored", Snackbar.LENGTH_LONG)
            .setAction("UNDO") {
                notesToRestore.forEach { note ->
                    noteViewModel.moveToRecycleBin(note.id)
                }
            }
            .show()

        exitSelectionMode()
    }

    private fun showDeletePermanentlyDialog() {
        val count = selectedNotes.size
        val message = if (count == 1) {
            "Are you sure you want to permanently delete \"${selectedNotes.first().title}\"? This action cannot be undone."
        } else {
            "Are you sure you want to permanently delete $count notes? This action cannot be undone."
        }

        AlertDialog.Builder(this)
            .setTitle("Delete permanently")
            .setMessage(message)
            .setIcon(R.drawable.ic_delete_forever)
            .setPositiveButton("Delete") { _, _ ->
                deletePermanentlySelectedNotes()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deletePermanentlySelectedNotes() {
        selectedNotes.forEach { note ->
            noteViewModel.permanentlyDeleteNote(note.id)
        }
        Toast.makeText(this, "${selectedNotes.size} notes deleted permanently", Toast.LENGTH_SHORT).show()
        exitSelectionMode()
    }

    override fun onNoteClick(note: Note) {
        if (isSelectionMode) {
            if (selectedNotes.contains(note)) {
                selectedNotes.remove(note)
                notesAdapter.deselectNote(note)
            } else {
                selectedNotes.add(note)
                notesAdapter.selectNote(note)
            }
            supportActionBar?.title = if (selectedNotes.isEmpty()) "Select notes" else "${selectedNotes.size} selected"
            invalidateOptionsMenu()
        } else {
            // Open note in view mode (read-only)
            val intent = Intent(this, AddNoteActivity::class.java)
            intent.putExtra("NOTE_ID", note.id)
            intent.putExtra("IS_VIEW_MODE", true)
            startActivity(intent)
        }
    }

    override fun onNoteLongClick(note: Note) {
        if (!isSelectionMode) {
            // Haptic feedback for context menu
            performHapticFeedback()

            // Show context menu for individual note actions
            showNoteContextMenu(note)
        } else {
            // In selection mode, long click should also toggle selection
            onNoteClick(note)
        }
    }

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
        val position = notesAdapter.currentList.indexOf(note)
        if (position != -1) {
            val viewHolder = recyclerViewNotes.findViewHolderForAdapterPosition(position)
            viewHolder?.itemView?.let { anchorView ->
                val popup = PopupMenu(this, anchorView)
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
            append("Title: ${note.title}\n\n")
            append("Content: ${note.content}\n\n")
            append("Category: ${note.category}\n")
            append("Created: ${android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", note.createdAt)}\n")
            append("Updated: ${android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", note.updatedAt)}\n")
            note.deletedAt?.let {
                append("Deleted: ${android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", it)}\n")
            }
            append("Priority: ${note.priority}\n")
            if (note.isFavorite) append("⭐ Favorite\n")
            if (note.isPinned) append("📌 Pinned\n")
            note.audioPath?.let { append("🎤 Has audio recording\n") }
            note.reminderDateTime?.let {
                append("⏰ Reminder: ${android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", it)}\n")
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

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (isSelectionMode) {
            exitSelectionMode()
        } else {
            super.onBackPressed()
        }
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
            val note = notesAdapter.currentList[position]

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
                notesAdapter.notifyDataSetChanged()
            }
            .setOnCancelListener {
                // Refresh the adapter to restore the item position
                notesAdapter.notifyDataSetChanged()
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
}
