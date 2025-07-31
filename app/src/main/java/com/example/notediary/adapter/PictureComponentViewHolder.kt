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

class PictureComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    
    private val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    private val ivPicture: ImageView = itemView.findViewById(R.id.iv_picture)
    private val btnPicture: Button = itemView.findViewById(R.id.btn_picture)
    
    fun bind(
        component: NoteComponent.PictureComponent,
        onComponentDeleted: (NoteComponent) -> Unit,
        onPictureAction: (NoteComponent.PictureComponent) -> Unit
    ) {
        // Update picture display
        updatePictureDisplay(component)
        
        // Picture button
        btnPicture.setOnClickListener {
            onPictureAction(component)
        }
        
        // Delete button
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }
    }
    
    private fun updatePictureDisplay(component: NoteComponent.PictureComponent) {
        component.imagePath?.let { path ->
            if (File(path).exists()) {
                try {
                    val bitmap = BitmapFactory.decodeFile(path)
                    ivPicture.setImageBitmap(bitmap)
                    ivPicture.visibility = View.VISIBLE
                    btnPicture.text = "📷 Change Picture"
                } catch (e: Exception) {
                    ivPicture.visibility = View.GONE
                    btnPicture.text = "📷 Add Picture"
                }
            } else {
                ivPicture.visibility = View.GONE
                btnPicture.text = "📷 Add Picture"
            }
        } ?: run {
            ivPicture.visibility = View.GONE
            btnPicture.text = "📷 Add Picture"
        }
    }
}
