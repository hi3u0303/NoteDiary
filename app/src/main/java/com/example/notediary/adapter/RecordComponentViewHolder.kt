package com.example.notediary.adapter

import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.NoteComponent
import com.example.notediary.ui.dialogs.PlayRecordingBottomSheetDialogFragment

class RecordComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

    // Recorded audio display (new UI)
    private val recordedAudioLayout: LinearLayout = itemView.findViewById(R.id.recorded_audio_layout)
    private val btnPlayRecorded: ImageButton = itemView.findViewById(R.id.btn_play_recorded)
    private val tvDuration: TextView = itemView.findViewById(R.id.tv_duration)
    private val btnDeleteRecorded: ImageButton = itemView.findViewById(R.id.btn_delete_recorded)

    // Recording interface (old UI for empty state)
    private val recordingInterface: LinearLayout = itemView.findViewById(R.id.recording_interface)
    private val btnRecord: ImageButton = itemView.findViewById(R.id.btn_record)
    private val btnPlay: Button = itemView.findViewById(R.id.btn_play)
    private val btnStop: Button = itemView.findViewById(R.id.btn_stop)
    private val tvTimer: TextView = itemView.findViewById(R.id.tv_timer)
    private val tvStatus: TextView = itemView.findViewById(R.id.tv_status)
    private val layoutPlayback: LinearLayout = itemView.findViewById(R.id.layout_playback)
    private val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    
    fun bind(
        component: NoteComponent.RecordComponent,
        onComponentDeleted: (NoteComponent) -> Unit,
        onRecordAction: (NoteComponent.RecordComponent, String) -> Unit
    ) {
        // Update UI based on component state
        updateUI(component)

        // Recorded audio UI click listeners
        btnPlayRecorded.setOnClickListener {
            // Open play recording bottom sheet
            if (component.audioPath != null) {
                val playDialog = PlayRecordingBottomSheetDialogFragment.newInstance(
                    component,
                    object : PlayRecordingBottomSheetDialogFragment.PlayRecordingCallback {
                        override fun onRecordingDeleted(recordComponent: NoteComponent.RecordComponent) {
                            onComponentDeleted(recordComponent)
                        }
                    }
                )

                val activity = itemView.context as? FragmentActivity
                activity?.let {
                    playDialog.show(it.supportFragmentManager, "PlayRecordingDialog")
                }
            }
        }

        btnDeleteRecorded.setOnClickListener {
            onComponentDeleted(component)
        }

        // Delete button for recording interface
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }

        // Recording interface click listeners (for empty state)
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

        // Play button (old interface)
        btnPlay.setOnClickListener {
            onRecordAction(component, "play")
        }

        // Stop/Pause button (old interface)
        btnStop.setOnClickListener {
            onRecordAction(component, "pause")
        }
    }
    
    private fun updateUI(component: NoteComponent.RecordComponent) {
        // Format duration for display
        val minutes = (component.duration / 1000) / 60
        val seconds = (component.duration / 1000) % 60
        val durationText = String.format("%02d:%02d", minutes, seconds)

        when {
            component.audioPath != null -> {
                // Show recorded audio UI (giống ảnh)
                recordedAudioLayout.visibility = View.VISIBLE
                recordingInterface.visibility = View.GONE
                layoutPlayback.visibility = View.GONE

                // Update duration display
                tvDuration.text = durationText

                // Update play button icon based on playing state
                // Note: Bạn có thể thêm isPlaying state vào component nếu cần
                btnPlayRecorded.setImageResource(R.drawable.ic_play)
            }

            component.isRecording -> {
                // Show recording interface
                recordedAudioLayout.visibility = View.GONE
                recordingInterface.visibility = View.VISIBLE
                layoutPlayback.visibility = View.GONE

                // Recording state
                tvStatus.text = "Recording..."
                tvTimer.text = durationText
                btnRecord.setImageResource(R.drawable.ic_stop)

                // Animate timer color during recording
                tvTimer.setTextColor(0xFFE53E3E.toInt()) // Red color
            }

            else -> {
                // Show recording interface for initial state
                recordedAudioLayout.visibility = View.GONE
                recordingInterface.visibility = View.VISIBLE
                layoutPlayback.visibility = View.GONE

                // Initial state
                tvStatus.text = "Tap to record"
                tvTimer.text = "00:00"
                btnRecord.setImageResource(R.drawable.ic_mic)

                tvTimer.setTextColor(0xFF333333.toInt()) // Dark color
            }
        }
    }
}
