package com.example.notediary.adapter

import android.graphics.BitmapFactory
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.NoteComponent
import java.io.File

class DrawingComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    
    private val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    private val ivDrawing: ImageView = itemView.findViewById(R.id.iv_drawing)
    private val btnDraw: Button = itemView.findViewById(R.id.btn_draw)
    
    fun bind(
        component: NoteComponent.DrawingComponent,
        onComponentDeleted: (NoteComponent) -> Unit,
        onDrawingAction: (NoteComponent.DrawingComponent) -> Unit
    ) {
        // Update drawing display
        updateDrawingDisplay(component)
        
        // Draw button
        btnDraw.setOnClickListener {
            onDrawingAction(component)
        }
        
        // Delete button
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }
    }
    
    private fun updateDrawingDisplay(component: NoteComponent.DrawingComponent) {
        component.drawingPath?.let { path ->
            if (File(path).exists()) {
                try {
                    val bitmap = BitmapFactory.decodeFile(path)
                    ivDrawing.setImageBitmap(bitmap)
                    ivDrawing.visibility = View.VISIBLE
                    btnDraw.text = "✏️ Edit Drawing"
                } catch (e: Exception) {
                    ivDrawing.visibility = View.GONE
                    btnDraw.text = "✏️ Draw"
                }
            } else {
                ivDrawing.visibility = View.GONE
                btnDraw.text = "✏️ Draw"
            }
        } ?: run {
            ivDrawing.visibility = View.GONE
            btnDraw.text = "✏️ Draw"
        }
    }
}
