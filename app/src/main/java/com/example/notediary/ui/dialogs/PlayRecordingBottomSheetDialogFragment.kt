package com.example.notediary.ui.dialogs

import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.notediary.R
import com.example.notediary.data.NoteComponent
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.io.File
import java.io.IOException

class PlayRecordingBottomSheetDialogFragment : BottomSheetDialogFragment() {

    // UI Components
    private lateinit var waveformView: View
    private lateinit var currentTimeText: TextView
    private lateinit var currentPositionText: TextView
    private lateinit var totalTimeText: TextView
    private lateinit var playButton: ImageButton
    private lateinit var deleteButton: ImageButton
    private lateinit var shareButton: ImageButton
    
    // Audio playback
    private var mediaPlayer: MediaPlayer? = null
    private var recordComponent: NoteComponent.RecordComponent? = null
    private var isPlaying = false
    private var currentPosition = 0
    private var totalDuration = 0
    
    // Timer for progress update
    private var progressHandler: Handler? = null
    private var progressRunnable: Runnable? = null
    
    // Waveform animation
    private var waveformAnimator: ValueAnimator? = null
    
    // Callback interface
    interface PlayRecordingCallback {
        fun onRecordingDeleted(recordComponent: NoteComponent.RecordComponent)
    }
    
    private var callback: PlayRecordingCallback? = null
    
    companion object {
        private const val ARG_AUDIO_PATH = "audio_path"
        private const val ARG_DURATION = "duration"

        fun newInstance(
            recordComponent: NoteComponent.RecordComponent,
            callback: PlayRecordingCallback
        ): PlayRecordingBottomSheetDialogFragment {
            return PlayRecordingBottomSheetDialogFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_AUDIO_PATH, recordComponent.audioPath)
                    putLong(ARG_DURATION, recordComponent.duration)
                }
                this.callback = callback
                this.recordComponent = recordComponent
            }
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_play_recording_bottom_sheet, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupClickListeners()
        setupAudio()
        updateUI()
    }
    
    private fun initViews(view: View) {
        waveformView = view.findViewById(R.id.waveform_view)
        currentTimeText = view.findViewById(R.id.current_time)
        currentPositionText = view.findViewById(R.id.current_position)
        totalTimeText = view.findViewById(R.id.total_time)
        playButton = view.findViewById(R.id.play_button)
        deleteButton = view.findViewById(R.id.delete_button)
        shareButton = view.findViewById(R.id.share_button)
    }
    
    private fun setupClickListeners() {
        playButton.setOnClickListener {
            if (isPlaying) {
                pausePlayback()
            } else {
                startPlayback()
            }
        }
        
        deleteButton.setOnClickListener {
            deleteRecording()
        }
        
        shareButton.setOnClickListener {
            shareRecording()
        }
    }
    
    private fun setupAudio() {
        val audioPath = arguments?.getString(ARG_AUDIO_PATH)
        audioPath?.let { path ->
            try {
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(path)
                    prepare()
                    totalDuration = duration
                    
                    setOnCompletionListener {
                        this@PlayRecordingBottomSheetDialogFragment.isPlaying = false
                        this@PlayRecordingBottomSheetDialogFragment.currentPosition = 0
                        stopProgressTimer()
                        stopWaveformAnimation()
                        updateUI()
                    }
                }
                
                // Update total time display
                updateTimeDisplay()
                
            } catch (e: IOException) {
                Toast.makeText(requireContext(), "Failed to load audio: ${e.message}", Toast.LENGTH_SHORT).show()
                dismiss()
            }
        } ?: run {
            Toast.makeText(requireContext(), "Audio file not found", Toast.LENGTH_SHORT).show()
            dismiss()
        }
    }
    
    private fun startPlayback() {
        mediaPlayer?.let { player ->
            try {
                if (currentPosition > 0) {
                    player.seekTo(currentPosition)
                }
                player.start()
                isPlaying = true
                
                startProgressTimer()
                startWaveformAnimation()
                updateUI()
                
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Playback failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun pausePlayback() {
        mediaPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
                currentPosition = player.currentPosition
            }
            isPlaying = false
            
            stopProgressTimer()
            stopWaveformAnimation()
            updateUI()
        }
    }
    
    private fun deleteRecording() {
        recordComponent?.let { component ->
            // Delete audio file
            component.audioPath?.let { path ->
                File(path).delete()
            }
            
            // Notify callback
            callback?.onRecordingDeleted(component)
            dismiss()
        }
    }
    
    private fun shareRecording() {
        val audioPath = arguments?.getString(ARG_AUDIO_PATH)
        audioPath?.let { path ->
            val audioFile = File(path)
            if (audioFile.exists()) {
                try {
                    val uri = FileProvider.getUriForFile(
                        requireContext(),
                        "${requireContext().packageName}.fileprovider",
                        audioFile
                    )
                    
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "audio/*"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, "Shared from Note Diary")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    
                    startActivity(Intent.createChooser(shareIntent, "Share Recording"))
                    
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), "Failed to share recording", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(requireContext(), "Audio file not found", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun startProgressTimer() {
        progressHandler = Handler(Looper.getMainLooper())
        progressRunnable = object : Runnable {
            override fun run() {
                mediaPlayer?.let { player ->
                    if (player.isPlaying) {
                        currentPosition = player.currentPosition
                        updateTimeDisplay()
                        progressHandler?.postDelayed(this, 100)
                    }
                }
            }
        }
        progressHandler?.post(progressRunnable!!)
    }
    
    private fun stopProgressTimer() {
        progressHandler?.removeCallbacks(progressRunnable!!)
        progressHandler = null
        progressRunnable = null
    }
    
    private fun startWaveformAnimation() {
        waveformAnimator = ValueAnimator.ofFloat(0.5f, 1.0f).apply {
            duration = 300
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            
            addUpdateListener { animator ->
                val scale = animator.animatedValue as Float
                // Animate waveform bars
                for (i in 0 until (waveformView as ViewGroup).childCount) {
                    val child = (waveformView as ViewGroup).getChildAt(i)
                    val randomScale = scale + (Math.random() * 0.3f).toFloat()
                    child.scaleY = randomScale
                    child.alpha = scale
                }
            }
            
            start()
        }
    }
    
    private fun stopWaveformAnimation() {
        waveformAnimator?.cancel()
        // Reset waveform to normal state
        for (i in 0 until (waveformView as ViewGroup).childCount) {
            val child = (waveformView as ViewGroup).getChildAt(i)
            child.scaleY = 1.0f
            child.alpha = 1.0f
        }
    }
    
    private fun updateTimeDisplay() {
        // Current time (always starts at 00:00)
        currentTimeText.text = "00:00"

        // Current position in playback
        val currentMinutes = (currentPosition / 1000) / 60
        val currentSeconds = (currentPosition / 1000) % 60
        currentPositionText.text = String.format("%02d:%02d", currentMinutes, currentSeconds)

        // Total duration from arguments
        val duration = arguments?.getLong(ARG_DURATION) ?: 0
        val totalMinutes = duration / 1000 / 60
        val totalSecondsVal = duration / 1000 % 60
        totalTimeText.text = String.format("%02d:%02d", totalMinutes, totalSecondsVal)
    }
    
    private fun updateUI() {
        if (isPlaying) {
            playButton.setImageResource(R.drawable.ic_pause)
        } else {
            playButton.setImageResource(R.drawable.ic_play)
        }
    }
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.setOnShowListener {
            // Optional: Customize bottom sheet behavior
        }
        return dialog
    }
    
    override fun onDestroy() {
        super.onDestroy()
        
        // Clean up resources
        mediaPlayer?.release()
        mediaPlayer = null
        stopProgressTimer()
        stopWaveformAnimation()
    }
}
