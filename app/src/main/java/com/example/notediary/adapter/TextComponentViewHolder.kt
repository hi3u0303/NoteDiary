package com.example.notediary.adapter

import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.NoteComponent

class TextComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    
    private val etContent: EditText = itemView.findViewById(R.id.et_content)
    private val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    
    private var textWatcher: TextWatcher? = null
    
    fun bind(
        component: NoteComponent.TextComponent,
        onComponentChanged: (NoteComponent) -> Unit,
        onComponentDeleted: (NoteComponent) -> Unit
    ) {
        // Remove previous text watcher
        textWatcher?.let { etContent.removeTextChangedListener(it) }
        
        // Set content
        etContent.setText(component.content)
        
        // Create new text watcher
        textWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                component.content = s.toString()
                onComponentChanged(component)
            }
        }
        
        // Add text watcher
        etContent.addTextChangedListener(textWatcher)
        
        // Delete button
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }
    }
}
