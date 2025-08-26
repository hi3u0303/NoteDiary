package com.example.notediary

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.widget.PopupMenu
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.adapter.CategoryAdapter
import com.example.notediary.data.Category
import com.example.notediary.viewmodel.CategoryViewModel
import com.example.notediary.viewmodel.NoteViewModel
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class CategoriesActivity : AppCompatActivity() {

    private lateinit var rvCategories: RecyclerView
    private lateinit var btnCreateCategory: Button
    private lateinit var btnBack: ImageButton
    private lateinit var btnMenu: ImageButton
    
    private lateinit var categoryAdapter: CategoryAdapter
    private val categoryViewModel: CategoryViewModel by viewModels()
    private val noteViewModel: NoteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_categories)

        // Enable edge-to-edge with dark icons disabled (light icons like MainActivity)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)

        initViews()
        setupRecyclerView()
        setupClickListeners()
        observeCategories()
    }

    private fun initViews() {
        rvCategories = findViewById(R.id.rv_categories)
        btnCreateCategory = findViewById(R.id.btn_create_category)
        btnBack = findViewById(R.id.btn_back)
        btnMenu = findViewById(R.id.btn_menu)

        // Apply status bar margin to the custom toolbar so it sits below status bar
        val customToolbar = findViewById<View>(R.id.custom_toolbar)
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(customToolbar)
    }

    private fun setupRecyclerView() {
        categoryAdapter = CategoryAdapter(
            onCategoryClick = { category ->
                // Navigate to CategoryNotesActivity to show notes with this category
                val intent = Intent(this, CategoryNotesActivity::class.java)
                intent.putExtra(CategoryNotesActivity.EXTRA_CATEGORY_ID, category.id)
                intent.putExtra(CategoryNotesActivity.EXTRA_CATEGORY_NAME, category.name)
                startActivity(intent)
            },
            onCategoryMenuClick = { category, view ->
                showCategoryContextMenu(category, view)
            },
            noteViewModel = noteViewModel
        )
        
        rvCategories.apply {
            adapter = categoryAdapter
            layoutManager = GridLayoutManager(this@CategoriesActivity, 2)
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnCreateCategory.setOnClickListener {
            showAddCategoryDialog()
        }

        btnMenu.setOnClickListener {
            // Show main menu if needed
        }
    }

    private fun observeCategories() {
        categoryViewModel.allCategories.observe(this) { categories ->
            categoryAdapter.submitList(categories)
        }
        
        // Recreate default categories to ensure clean state
        categoryViewModel.recreateDefaultCategories()
    }

    private fun showAddCategoryDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_category, null)
        val etCategoryName = dialogView.findViewById<EditText>(R.id.et_category_name)
        val btnCancel = dialogView.findViewById<Button>(R.id.btn_cancel)
        val btnConfirm = dialogView.findViewById<Button>(R.id.btn_confirm)

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        // Setup suggestion chips
        setupSuggestionChips(dialogView, etCategoryName)

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        btnConfirm.setOnClickListener {
            val categoryName = etCategoryName.text.toString().trim()
            if (categoryName.isNotEmpty()) {
                lifecycleScope.launch {
                    val success = categoryViewModel.insertCategoryAsync(categoryName)
                    if (success) {
                        Toast.makeText(this@CategoriesActivity, "Category '$categoryName' added successfully", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                    } else {
                        Toast.makeText(this@CategoriesActivity, "Category '$categoryName' already exists", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(this, "Please enter a category name", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }

    private fun setupSuggestionChips(dialogView: View, etCategoryName: EditText) {
        // First row chips
        val chipWork = dialogView.findViewById<TextView>(R.id.chip_work)
        val chipPersonal = dialogView.findViewById<TextView>(R.id.chip_personal)
        val chipOthers = dialogView.findViewById<TextView>(R.id.chip_others)

        // Set click listeners for the 3 default categories
        chipWork?.setOnClickListener { etCategoryName.setText("Work") }
        chipPersonal?.setOnClickListener { etCategoryName.setText("Personal") }
        chipOthers?.setOnClickListener { etCategoryName.setText("Others") }
    }

    private fun showCategoryContextMenu(category: Category, anchorView: View) {
        val wrapper = ContextThemeWrapper(this, R.style.WhitePopupMenuOverlay)
        val popup = PopupMenu(wrapper, anchorView)
        popup.menuInflater.inflate(R.menu.category_context_menu, popup.menu)

        // Debug: Log menu items
        android.util.Log.d("CategoryMenu", "Menu size: ${popup.menu.size()}")
        for (i in 0 until popup.menu.size()) {
            val item = popup.menu.getItem(i)
            android.util.Log.d("CategoryMenu", "Item $i: ${item.title} (ID: ${item.itemId})")
        }

        // Temporarily allow delete for all categories to test
        // val protectedCategories = listOf("Work", "Personal", "Others")
        // android.util.Log.d("CategoryMenu", "Category: ${category.name}, isProtected: ${category.name in protectedCategories}")
        // if (category.name in protectedCategories) {
        //     popup.menu.findItem(R.id.action_delete)?.isVisible = false
        //     android.util.Log.d("CategoryMenu", "Delete option hidden for ${category.name}")
        // }

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_rename -> {
                    showRenameCategoryDialog(category)
                    true
                }
                R.id.action_delete -> {
                    showDeleteCategoryDialog(category)
                    true
                }
                else -> false
            }
        }
        
        popup.show()
    }

    private fun showRenameCategoryDialog(category: Category) {
        val input = EditText(this)
        input.setText(category.name)
        
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.rename_category_title))
            .setMessage(getString(R.string.rename_category_message))
            .setView(input)
            .setPositiveButton(getString(R.string.rename)) { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty() && newName != category.name) {
                    categoryViewModel.renameCategory(category.name, newName)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteCategoryDialog(category: Category) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_category_title))
            .setMessage(getString(R.string.delete_category_message, category.name))
            .setPositiveButton(getString(R.string.delete)) { _, _ ->
                categoryViewModel.deleteCategory(category)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
