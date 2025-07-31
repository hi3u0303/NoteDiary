package com.example.notediary.adapter

import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.NoteComponent

class IconComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    
    private val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    private val tvIcon: TextView = itemView.findViewById(R.id.tv_icon)
    private val btnSelectIcon: Button = itemView.findViewById(R.id.btn_select_icon)
    
    fun bind(
        component: NoteComponent.IconComponent,
        onComponentDeleted: (NoteComponent) -> Unit,
        onIconAction: (NoteComponent.IconComponent) -> Unit
    ) {
        // Update icon display
        updateIconDisplay(component)
        
        // Select icon button
        btnSelectIcon.setOnClickListener {
            onIconAction(component)
        }
        
        // Delete button
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }
    }
    
    private fun updateIconDisplay(component: NoteComponent.IconComponent) {
        if (component.emoji.isNotEmpty()) {
            tvIcon.text = component.emoji
            tvIcon.visibility = View.VISIBLE
            btnSelectIcon.text = "😊 Change Icon"
        } else {
            tvIcon.visibility = View.GONE
            btnSelectIcon.text = "😊 Select Icon"
        }
    }
}
