package com.example.notediary.adapter

import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.ChecklistItem
import com.example.notediary.data.NoteComponent

class ChecklistComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    
    private val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    private val checklistContainer: LinearLayout = itemView.findViewById(R.id.checklist_container)
    private val btnAddItem: Button = itemView.findViewById(R.id.btn_add_item)
    
    fun bind(
        component: NoteComponent.ChecklistComponent,
        onComponentChanged: (NoteComponent) -> Unit,
        onComponentDeleted: (NoteComponent) -> Unit,
        onAddChecklistItem: (NoteComponent.ChecklistComponent) -> Unit
    ) {
        // Clear existing items
        checklistContainer.removeAllViews()
        
        // Add existing checklist items
        component.items.forEachIndexed { index, item ->
            addChecklistItemView(item, index, component, onComponentChanged)
        }
        
        // Add item button
        btnAddItem.setOnClickListener {
            val newItem = ChecklistItem("", false)
            component.items.add(newItem)
            addChecklistItemView(newItem, component.items.size - 1, component, onComponentChanged)
            onComponentChanged(component)
        }
        
        // Delete component button
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }
    }
    
    private fun addChecklistItemView(
        item: ChecklistItem,
        index: Int,
        component: NoteComponent.ChecklistComponent,
        onComponentChanged: (NoteComponent) -> Unit
    ) {
        val itemLayout = LinearLayout(itemView.context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 4, 0, 4)
            }
        }
        
        val checkbox = CheckBox(itemView.context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            isChecked = item.isChecked
            setOnCheckedChangeListener { _, isChecked ->
                item.isChecked = isChecked
                onComponentChanged(component)
            }
        }
        
        val editText = EditText(itemView.context).apply {
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            hint = "Enter item"
            setText(item.text)
            background = null
            setPadding(8, 8, 8, 8)
            textSize = 14f
            setTextColor(itemView.context.getColor(android.R.color.black))
            setHintTextColor(itemView.context.getColor(android.R.color.darker_gray))
            
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    item.text = s.toString()
                    onComponentChanged(component)
                }
            })
        }
        
        val deleteButton = ImageButton(itemView.context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setImageResource(R.drawable.ic_close)
            background = null
            setOnClickListener {
                component.items.removeAt(index)
                checklistContainer.removeView(itemLayout)
                onComponentChanged(component)
            }
        }
        
        itemLayout.addView(checkbox)
        itemLayout.addView(editText)
        itemLayout.addView(deleteButton)
        
        checklistContainer.addView(itemLayout)
    }
}
