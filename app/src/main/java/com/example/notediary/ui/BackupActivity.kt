package com.example.notediary.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.adapter.BackupAdapter
import com.example.notediary.data.NoteDatabase
import com.example.notediary.repository.CategoryRepository
import com.example.notediary.repository.NoteRepository
import com.example.notediary.repository.TagRepository
import com.example.notediary.utils.BackupManager

import kotlinx.coroutines.launch
import java.io.File

class BackupActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageButton
    private lateinit var btnCreateBackup: Button
    private lateinit var btnRestoreBackup: Button
    private lateinit var rvBackups: RecyclerView
    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var tvBackupInfo: TextView

    private lateinit var backupManager: BackupManager
    private lateinit var backupAdapter: BackupAdapter
    private val backupFiles = mutableListOf<File>()

    private val selectBackupFileLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                restoreFromUri(uri)
            }
        }
    }

    private val shareBackupLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        // Handle share result if needed
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_backup)

        // Enable edge-to-edge with dark icons disabled (light icons like MainActivity)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)

        initViews()
        setupBackupManager()
        setupRecyclerView()
        setupClickListeners()
        loadBackupFiles()
        updateBackupInfo()
    }

    private fun initViews() {
        btnBack = findViewById(R.id.btn_back)
        btnCreateBackup = findViewById(R.id.btn_create_backup)
        btnRestoreBackup = findViewById(R.id.btn_restore_backup)
        rvBackups = findViewById(R.id.rv_backups)
        emptyStateLayout = findViewById(R.id.empty_state_layout)
        tvBackupInfo = findViewById(R.id.tv_backup_info)

        // Apply status bar margin to the custom toolbar so it sits below status bar
        val customToolbar = findViewById<View>(R.id.custom_toolbar)
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(customToolbar)
    }

    private fun setupBackupManager() {
        val database = NoteDatabase.getDatabase(this)
        val noteRepository = NoteRepository(database.noteDao())
        val categoryRepository = CategoryRepository(database.categoryDao())
        val tagRepository = TagRepository(database.tagDao())

        backupManager = BackupManager(this, noteRepository, categoryRepository, tagRepository)
    }

    private fun setupRecyclerView() {
        backupAdapter = BackupAdapter(
            backups = backupFiles,
            onRestoreClick = { file -> restoreFromFile(file) },
            onShareClick = { file -> shareBackupFile(file) },
            onDeleteClick = { file -> deleteBackupFile(file) },
            backupManager = backupManager
        )

        rvBackups.apply {
            adapter = backupAdapter
            layoutManager = LinearLayoutManager(this@BackupActivity)
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnCreateBackup.setOnClickListener {
            createBackup()
        }

        btnRestoreBackup.setOnClickListener {
            selectBackupFile()
        }
    }

    private fun createBackup() {
        btnCreateBackup.isEnabled = false
        btnCreateBackup.text = "Creating..."

        lifecycleScope.launch {
            val result = backupManager.createBackup()
            
            result.onSuccess { file ->
                Toast.makeText(this@BackupActivity, "Backup created successfully", Toast.LENGTH_SHORT).show()
                loadBackupFiles()
                updateBackupInfo()
            }.onFailure { exception ->
                Toast.makeText(this@BackupActivity, "Error creating backup: ${exception.message}", Toast.LENGTH_LONG).show()
            }

            btnCreateBackup.isEnabled = true
            btnCreateBackup.text = "Create Backup"
        }
    }

    private fun selectBackupFile() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "application/json"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        selectBackupFileLauncher.launch(Intent.createChooser(intent, "Select backup file"))
    }

    private fun restoreFromFile(file: File) {
        showRestoreConfirmationDialog {
            lifecycleScope.launch {
                val result = backupManager.restoreFromFile(file)
                
                result.onSuccess { backupData ->
                    val message = "Backup restored successfully!\n" +
                            "Notes: ${backupData.notes.size}\n" +
                            "Categories: ${backupData.categories.size}\n" +
                            "Tags: ${backupData.tags.size}"
                    
                    AlertDialog.Builder(this@BackupActivity)
                        .setTitle(getString(R.string.restore_complete_title))
                        .setMessage(message)
                        .setPositiveButton(getString(R.string.ok)) { _, _ ->
                            // Optionally restart the app or refresh data
                        }
                        .show()
                        
                }.onFailure { exception ->
                    Toast.makeText(this@BackupActivity, "Error restoring backup: ${exception.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun restoreFromUri(uri: Uri) {
        showRestoreConfirmationDialog {
            lifecycleScope.launch {
                val result = backupManager.restoreFromUri(uri)
                
                result.onSuccess { backupData ->
                    val message = "Backup restored successfully!\n" +
                            "Notes: ${backupData.notes.size}\n" +
                            "Categories: ${backupData.categories.size}\n" +
                            "Tags: ${backupData.tags.size}"
                    
                    AlertDialog.Builder(this@BackupActivity)
                        .setTitle(getString(R.string.restore_complete_title))
                        .setMessage(message)
                        .setPositiveButton(getString(R.string.ok)) { _, _ ->
                            // Optionally restart the app or refresh data
                        }
                        .show()
                        
                }.onFailure { exception ->
                    Toast.makeText(this@BackupActivity, "Error restoring backup: ${exception.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun shareBackupFile(file: File) {
        val uri = androidx.core.content.FileProvider.getUriForFile(
            this,
            "${packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "NoteDiary Backup")
            putExtra(Intent.EXTRA_TEXT, "NoteDiary backup file created on ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(file.lastModified()))}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        startActivity(Intent.createChooser(shareIntent, "Share backup file"))
    }

    private fun deleteBackupFile(file: File) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_backup_title))
            .setMessage(getString(R.string.delete_backup_message))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                if (backupManager.deleteBackupFile(file)) {
                    Toast.makeText(this, "Backup file deleted", Toast.LENGTH_SHORT).show()
                    loadBackupFiles()
                    updateBackupInfo()
                } else {
                    Toast.makeText(this, "Error deleting backup file", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showRestoreConfirmationDialog(onConfirm: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.restore_backup_title))
            .setMessage(getString(R.string.restore_backup_message))
            .setPositiveButton(getString(R.string.restore)) { _, _ -> onConfirm() }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun loadBackupFiles() {
        backupFiles.clear()
        backupFiles.addAll(backupManager.getBackupFiles())
        backupAdapter.notifyDataSetChanged()
        updateEmptyState()
    }

    private fun updateBackupInfo() {
        val totalBackups = backupFiles.size
        val totalSize = backupFiles.sumOf { it.length() }
        val sizeText = when {
            totalSize < 1024 -> "$totalSize B"
            totalSize < 1024 * 1024 -> "${totalSize / 1024} KB"
            else -> "${totalSize / (1024 * 1024)} MB"
        }
        
        tvBackupInfo.text = "Total backups: $totalBackups • Total size: $sizeText"
    }

    private fun updateEmptyState() {
        if (backupFiles.isEmpty()) {
            rvBackups.visibility = android.view.View.GONE
            emptyStateLayout.visibility = android.view.View.VISIBLE
        } else {
            rvBackups.visibility = android.view.View.VISIBLE
            emptyStateLayout.visibility = android.view.View.GONE
        }
    }
}
