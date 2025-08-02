package com.example.notediary.ui.dialogs

import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.example.notediary.R
import com.example.notediary.viewmodel.NoteViewModel
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class SortDialogFragment : BottomSheetDialogFragment() {

    private lateinit var radioGroupSort: RadioGroup
    
    private val noteViewModel: NoteViewModel by activityViewModels()
    private lateinit var sharedPreferences: SharedPreferences
    
    companion object {
        const val PREF_SORT_TYPE = "sort_type"
        const val PREF_SORT_ORDER = "sort_order"
        
        const val SORT_BY_HOME = "home"
        const val SORT_BY_TITLE_AZ = "title_az"
        const val SORT_BY_TITLE_ZA = "title_za"
        const val SORT_BY_DATE_MODIFIED_NEW = "date_modified_new"
        const val SORT_BY_DATE_MODIFIED_OLD = "date_modified_old"
        const val SORT_BY_DATE_CREATION_NEW = "date_creation_new"
        const val SORT_BY_DATE_CREATION_OLD = "date_creation_old"
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.dialog_sort, container, false)
        radioGroupSort = view.findViewById(R.id.radioGroupSort)
        return view
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        sharedPreferences = requireContext().getSharedPreferences("sort_prefs", Context.MODE_PRIVATE)
        
        setupSortOptions()
        loadCurrentSortSelection()
        setupClickListeners()
    }
    
    private fun setupSortOptions() {
        // Setup radio buttons for sort options
        radioGroupSort.setOnCheckedChangeListener { _, checkedId ->
            val sortType = when (checkedId) {
                R.id.radioHome -> SORT_BY_HOME
                R.id.radioTitleAZ -> SORT_BY_TITLE_AZ
                R.id.radioTitleZA -> SORT_BY_TITLE_ZA
                R.id.radioDateModifiedNew -> SORT_BY_DATE_MODIFIED_NEW
                R.id.radioDateModifiedOld -> SORT_BY_DATE_MODIFIED_OLD
                R.id.radioDateCreationNew -> SORT_BY_DATE_CREATION_NEW
                R.id.radioDateCreationOld -> SORT_BY_DATE_CREATION_OLD
                else -> SORT_BY_HOME
            }

            saveSortPreference(sortType)
            applySorting(sortType)
            dismiss()
        }
    }
    
    private fun loadCurrentSortSelection() {
        val currentSort = sharedPreferences.getString(PREF_SORT_TYPE, SORT_BY_HOME)
        
        val radioButtonId = when (currentSort) {
            SORT_BY_HOME -> R.id.radioHome
            SORT_BY_TITLE_AZ -> R.id.radioTitleAZ
            SORT_BY_TITLE_ZA -> R.id.radioTitleZA
            SORT_BY_DATE_MODIFIED_NEW -> R.id.radioDateModifiedNew
            SORT_BY_DATE_MODIFIED_OLD -> R.id.radioDateModifiedOld
            SORT_BY_DATE_CREATION_NEW -> R.id.radioDateCreationNew
            SORT_BY_DATE_CREATION_OLD -> R.id.radioDateCreationOld
            else -> R.id.radioHome
        }
        
        radioGroupSort.check(radioButtonId)
    }
    
    private fun setupClickListeners() {
        // Optional: Add any additional click listeners if needed
    }
    
    private fun saveSortPreference(sortType: String) {
        sharedPreferences.edit()
            .putString(PREF_SORT_TYPE, sortType)
            .apply()
    }
    
    private fun applySorting(sortType: String) {
        // Apply sorting through ViewModel
        noteViewModel.setSortType(sortType)
    }
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener {
            // Optional: Customize bottom sheet behavior
        }
        return dialog
    }
    

}
