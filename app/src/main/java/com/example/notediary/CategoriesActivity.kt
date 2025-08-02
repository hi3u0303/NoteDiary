package com.example.notediary

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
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

class CategoriesActivity : AppCompatActivity() {

    private lateinit var rvCategories: RecyclerView
    private lateinit var btnCreateCategory: Button
    private lateinit var btnBack: ImageButton
    private lateinit var btnMenu: ImageButton
    
    private lateinit var categoryAdapter: CategoryAdapter
    private val categoryViewModel: CategoryViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_categories)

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
    }

    private fun setupRecyclerView() {
        categoryAdapter = CategoryAdapter(
            onCategoryClick = { category ->
                // Navigate to notes with this category
                val intent = Intent(this, MainActivity::class.java)
                intent.putExtra("category_filter", category.name)
                startActivity(intent)
            },
            onCategoryMenuClick = { category, view ->
                showCategoryContextMenu(category, view)
            }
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
        
        // Update note counts when activity starts
        categoryViewModel.updateAllCategoryNoteCounts()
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
                categoryViewModel.insertCategory(categoryName)
                dialog.dismiss()
            } else {
                Toast.makeText(this, "Please enter a category name", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }

    private fun setupSuggestionChips(dialogView: View, etCategoryName: EditText) {
        // First row chips
        val chipAll = dialogView.findViewById<TextView>(R.id.chip_all)
        val chipSchool = dialogView.findViewById<TextView>(R.id.chip_school)
        val chipHome = dialogView.findViewById<TextView>(R.id.chip_home)
        val chipTest = dialogView.findViewById<TextView>(R.id.chip_test)

        // Second row chips
        val chipPersonal = dialogView.findViewById<TextView>(R.id.chip_personal)
        val chipHome2 = dialogView.findViewById<TextView>(R.id.chip_home2)
        val chipSchool2 = dialogView.findViewById<TextView>(R.id.chip_school2)
        val chipClass = dialogView.findViewById<TextView>(R.id.chip_class)

        // Set click listeners
        chipAll.setOnClickListener { etCategoryName.setText("All") }
        chipSchool.setOnClickListener { etCategoryName.setText("School") }
        chipHome.setOnClickListener { etCategoryName.setText("Home") }
        chipTest.setOnClickListener { etCategoryName.setText("Test") }
        chipPersonal.setOnClickListener { etCategoryName.setText("Personal") }
        chipHome2.setOnClickListener { etCategoryName.setText("Home") }
        chipSchool2.setOnClickListener { etCategoryName.setText("School") }
        chipClass.setOnClickListener { etCategoryName.setText("Class") }
    }

    private fun showCategoryContextMenu(category: Category, anchorView: View) {
        val popup = PopupMenu(this, anchorView)
        popup.menuInflater.inflate(R.menu.category_context_menu, popup.menu)
        
        // Hide delete option for default categories
        if (category.isDefault) {
            popup.menu.findItem(R.id.action_delete)?.isVisible = false
        }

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
            .setTitle("Rename Category")
            .setMessage("Enter new name for category")
            .setView(input)
            .setPositiveButton("Rename") { _, _ ->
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
            .setTitle("Delete Category")
            .setMessage("Are you sure you want to delete '${category.name}'? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                categoryViewModel.deleteCategory(category)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
