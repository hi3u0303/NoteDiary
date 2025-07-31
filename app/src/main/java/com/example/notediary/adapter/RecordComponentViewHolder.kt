package com.example.notediary.adapter

import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.NoteComponent

class RecordComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    
    private val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    private val btnRecord: Button = itemView.findViewById(R.id.btn_record)
    private val btnPlay: Button = itemView.findViewById(R.id.btn_play)
    private val tvStatus: TextView = itemView.findViewById(R.id.tv_status)
    
    fun bind(
        component: NoteComponent.RecordComponent,
        onComponentDeleted: (NoteComponent) -> Unit,
        onRecordAction: (NoteComponent.RecordComponent, String) -> Unit
    ) {
        // Update UI based on component state
        updateUI(component)
        
        // Record button
        btnRecord.setOnClickListener {
            if (component.isRecording) {
                onRecordAction(component, "stop")
            } else {
                onRecordAction(component, "start")
            }
        }
        
        // Play button
        btnPlay.setOnClickListener {
            onRecordAction(component, "play")
        }
        
        // Delete button
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }
    }
    
    private fun updateUI(component: NoteComponent.RecordComponent) {
        if (component.isRecording) {
            btnRecord.text = "⏹️ Stop"
            tvStatus.text = "Recording..."
            btnPlay.isEnabled = false
        } else if (component.audioPath != null) {
            btnRecord.text = "🎤 Record"
            tvStatus.text = "Recording saved"
            btnPlay.isEnabled = true
        } else {
            btnRecord.text = "🎤 Record"
            tvStatus.text = "Tap to start recording"
            btnPlay.isEnabled = false
        }
    }
}
