package com.example.notediary.adapter

import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.NoteComponent

class RecordComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

    private val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    private val btnRecord: ImageButton = itemView.findViewById(R.id.btn_record)
    private val btnPlay: Button = itemView.findViewById(R.id.btn_play)
    private val btnStop: Button = itemView.findViewById(R.id.btn_stop)
    private val tvTimer: TextView = itemView.findViewById(R.id.tv_timer)
    private val tvStatus: TextView = itemView.findViewById(R.id.tv_status)
    private val layoutPlayback: LinearLayout = itemView.findViewById(R.id.layout_playback)
    
    fun bind(
        component: NoteComponent.RecordComponent,
        onComponentDeleted: (NoteComponent) -> Unit,
        onRecordAction: (NoteComponent.RecordComponent, String) -> Unit
    ) {
        // Update UI based on component state
        updateUI(component)

        // Record button - simple one-click toggle
        btnRecord.setOnClickListener {
            if (component.isRecording) {
                onRecordAction(component, "stop")
            } else if (component.audioPath != null) {
                // If already recorded, start new recording
                onRecordAction(component, "new")
            } else {
                onRecordAction(component, "start")
            }
        }

        // Play button
        btnPlay.setOnClickListener {
            onRecordAction(component, "play")
        }

        // Stop/Pause button
        btnStop.setOnClickListener {
            onRecordAction(component, "pause")
        }

        // Delete button
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }
    }
    
    private fun updateUI(component: NoteComponent.RecordComponent) {
        // Format duration for timer display
        val minutes = (component.duration / 1000) / 60
        val seconds = (component.duration / 1000) % 60
        tvTimer.text = String.format("%02d:%02d", minutes, seconds)

        when {
            component.isRecording -> {
                // Recording state
                tvStatus.text = "Recording..."
                btnRecord.setImageResource(R.drawable.ic_stop)
                btnDelete.visibility = View.GONE
                layoutPlayback.visibility = View.GONE

                // Animate timer color during recording
                tvTimer.setTextColor(0xFFE53E3E.toInt()) // Red color
            }

            component.audioPath != null -> {
                // Recorded state
                tvStatus.text = "Tap to record again"
                btnRecord.setImageResource(R.drawable.ic_mic)
                btnDelete.visibility = View.VISIBLE
                layoutPlayback.visibility = View.VISIBLE

                tvTimer.setTextColor(0xFF333333.toInt()) // Dark color
            }

            else -> {
                // Initial state
                tvStatus.text = "Tap to record"
                btnRecord.setImageResource(R.drawable.ic_mic)
                btnDelete.visibility = View.GONE
                layoutPlayback.visibility = View.GONE

                tvTimer.setTextColor(0xFF333333.toInt()) // Dark color
            }
        }
    }
}
