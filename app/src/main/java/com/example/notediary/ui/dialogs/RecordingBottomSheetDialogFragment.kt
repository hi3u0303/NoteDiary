package com.example.notediary.ui.dialogs

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.notediary.R
import com.example.notediary.data.NoteComponent
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.io.File
import java.io.IOException

class RecordingBottomSheetDialogFragment : BottomSheetDialogFragment() {

    // UI Components
    private lateinit var micIcon: ImageView
    private lateinit var permissionTitle: TextView
    private lateinit var permissionMessage: TextView
    private lateinit var btnWhileUsingApp: Button
    private lateinit var btnOnlyThisTime: Button
    private lateinit var btnDontAllow: Button

    // Recording UI
    private lateinit var recordingContainer: View
    private lateinit var waveformView: View
    private lateinit var timerText: TextView
    private lateinit var recordButton: ImageButton
    private lateinit var cancelButton: ImageButton
    private lateinit var confirmButton: ImageButton
    private lateinit var playbackControls: View
    private lateinit var playButton: ImageButton
    private lateinit var deleteButton: ImageButton
    private lateinit var recordLabel: TextView
    
    // Recording functionality
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var recordComponent: NoteComponent.RecordComponent? = null
    private var isRecording = false
    private var isPlaying = false
    
    // Timer
    private var recordingHandler: Handler? = null
    private var recordingRunnable: Runnable? = null
    private var recordingStartTime: Long = 0
    
    // Waveform animation
    private var waveformAnimator: ValueAnimator? = null
    
    // Callback interface
    interface RecordingCallback {
        fun onRecordingCompleted(recordComponent: NoteComponent.RecordComponent)
        fun onRecordingCancelled()
    }
    
    private var callback: RecordingCallback? = null
    
    companion object {
        private const val PERMISSION_REQUEST_CODE = 200
        
        fun newInstance(callback: RecordingCallback): RecordingBottomSheetDialogFragment {
            return RecordingBottomSheetDialogFragment().apply {
                this.callback = callback
            }
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_recording_bottom_sheet, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initViews(view)
        setupClickListeners()
        checkPermissionAndShowUI()
    }
    
    private fun initViews(view: View) {
        // Permission views
        micIcon = view.findViewById(R.id.mic_icon)
        permissionTitle = view.findViewById(R.id.permission_title)
        permissionMessage = view.findViewById(R.id.permission_message)
        btnWhileUsingApp = view.findViewById(R.id.btn_while_using_app)
        btnOnlyThisTime = view.findViewById(R.id.btn_only_this_time)
        btnDontAllow = view.findViewById(R.id.btn_dont_allow)
        
        // Recording views
        recordingContainer = view.findViewById(R.id.recording_container)
        waveformView = view.findViewById(R.id.waveform_view)
        timerText = view.findViewById(R.id.timer_text)
        recordButton = view.findViewById(R.id.record_button)
        cancelButton = view.findViewById(R.id.cancel_button)
        confirmButton = view.findViewById(R.id.confirm_button)
        playbackControls = view.findViewById(R.id.playback_controls)
        playButton = view.findViewById(R.id.play_button)
        deleteButton = view.findViewById(R.id.delete_button)
        recordLabel = view.findViewById(R.id.record_label)
    }
    
    private fun setupClickListeners() {
        btnWhileUsingApp.setOnClickListener {
            requestPermission()
        }
        
        btnOnlyThisTime.setOnClickListener {
            requestPermission()
        }
        
        btnDontAllow.setOnClickListener {
            callback?.onRecordingCancelled()
            dismiss()
        }
        
        recordButton.setOnClickListener {
            if (isRecording) {
                stopRecording()
            } else {
                startRecording()
            }
        }

        cancelButton.setOnClickListener {
            if (isRecording) {
                // Cancel current recording
                cancelRecording()
            } else {
                // Cancel dialog
                callback?.onRecordingCancelled()
                dismiss()
            }
        }

        confirmButton.setOnClickListener {
            recordComponent?.let { component ->
                if (component.audioPath != null) {
                    callback?.onRecordingCompleted(component)
                    dismiss()
                }
            }
        }

        playButton.setOnClickListener {
            if (isPlaying) {
                stopPlayback()
            } else {
                startPlayback()
            }
        }

        deleteButton.setOnClickListener {
            deleteRecording()
        }
    }
    
    private fun checkPermissionAndShowUI() {
        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            showRecordingUI()
        } else {
            showPermissionUI()
        }
    }
    
    private fun showPermissionUI() {
        // Show permission request UI
        micIcon.visibility = View.VISIBLE
        permissionTitle.visibility = View.VISIBLE
        permissionMessage.visibility = View.VISIBLE
        btnWhileUsingApp.visibility = View.VISIBLE
        btnOnlyThisTime.visibility = View.VISIBLE
        btnDontAllow.visibility = View.VISIBLE
        recordingContainer.visibility = View.GONE
    }
    
    private fun showRecordingUI() {
        // Hide permission UI and show recording UI
        micIcon.visibility = View.GONE
        permissionTitle.visibility = View.GONE
        permissionMessage.visibility = View.GONE
        btnWhileUsingApp.visibility = View.GONE
        btnOnlyThisTime.visibility = View.GONE
        btnDontAllow.visibility = View.GONE
        recordingContainer.visibility = View.VISIBLE
        
        // Initialize recording component
        recordComponent = NoteComponent.RecordComponent()
        updateRecordingUI()
    }
    
    private fun requestPermission() {
        ActivityCompat.requestPermissions(
            requireActivity(),
            arrayOf(Manifest.permission.RECORD_AUDIO),
            PERMISSION_REQUEST_CODE
        )
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showRecordingUI()
            } else {
                callback?.onRecordingCancelled()
                dismiss()
            }
        }
    }
    
    private fun startRecording() {
        val audioDir = File(requireContext().filesDir, "audio")
        if (!audioDir.exists()) {
            audioDir.mkdirs()
        }
        
        val audioPath = File(audioDir, "note_${System.currentTimeMillis()}.3gp").absolutePath
        
        mediaRecorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            setOutputFile(audioPath)
            setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
            
            try {
                prepare()
                start()
                isRecording = true
                recordComponent?.apply {
                    this.isRecording = true
                    this.audioPath = audioPath
                }
                
                startRecordingTimer()
                startWaveformAnimation()
                updateRecordingUI()
                
            } catch (e: IOException) {
                Toast.makeText(requireContext(), "Recording failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun stopRecording() {
        mediaRecorder?.apply {
            stop()
            release()
        }
        mediaRecorder = null
        isRecording = false

        stopRecordingTimer()
        stopWaveformAnimation()

        val finalDuration = System.currentTimeMillis() - recordingStartTime
        recordComponent?.apply {
            this.isRecording = false
            this.duration = finalDuration
        }

        updateRecordingUI()
    }

    private fun cancelRecording() {
        mediaRecorder?.apply {
            stop()
            release()
        }
        mediaRecorder = null
        isRecording = false

        stopRecordingTimer()
        stopWaveformAnimation()

        // Delete the recording file if it exists
        recordComponent?.audioPath?.let { path ->
            File(path).delete()
        }

        // Reset component
        recordComponent = NoteComponent.RecordComponent()
        updateRecordingUI()
    }
    
    private fun startPlayback() {
        recordComponent?.audioPath?.let { path ->
            mediaPlayer = MediaPlayer().apply {
                try {
                    setDataSource(path)
                    prepare()
                    start()
                    this@RecordingBottomSheetDialogFragment.isPlaying = true

                    setOnCompletionListener {
                        this@RecordingBottomSheetDialogFragment.isPlaying = false
                        updateRecordingUI()
                        release()
                        this@RecordingBottomSheetDialogFragment.mediaPlayer = null
                    }

                    updateRecordingUI()

                } catch (e: IOException) {
                    Toast.makeText(requireContext(), "Playback failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun stopPlayback() {
        mediaPlayer?.apply {
            if (this@RecordingBottomSheetDialogFragment.isPlaying) {
                stop()
            }
            release()
        }
        mediaPlayer = null
        isPlaying = false
        updateRecordingUI()
    }
    
    private fun deleteRecording() {
        recordComponent?.audioPath?.let { path ->
            File(path).delete()
        }
        
        recordComponent = NoteComponent.RecordComponent()
        updateRecordingUI()
    }
    
    private fun startRecordingTimer() {
        recordingStartTime = System.currentTimeMillis()
        recordingHandler = Handler(Looper.getMainLooper())
        
        recordingRunnable = object : Runnable {
            override fun run() {
                val currentTime = System.currentTimeMillis()
                val duration = currentTime - recordingStartTime
                recordComponent?.duration = duration
                
                updateTimerDisplay(duration)
                recordingHandler?.postDelayed(this, 100)
            }
        }
        
        recordingHandler?.post(recordingRunnable!!)
    }
    
    private fun stopRecordingTimer() {
        recordingHandler?.removeCallbacks(recordingRunnable!!)
        recordingHandler = null
        recordingRunnable = null
    }
    
    private fun updateTimerDisplay(duration: Long) {
        val minutes = (duration / 1000) / 60
        val seconds = (duration / 1000) % 60
        timerText.text = String.format("%02d:%02d", minutes, seconds)
    }
    
    private fun startWaveformAnimation() {
        waveformAnimator = ValueAnimator.ofFloat(0.5f, 1.0f).apply {
            duration = 300
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE

            addUpdateListener { animator ->
                val scale = animator.animatedValue as Float
                // Animate each waveform bar individually for better effect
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
        waveformView.scaleY = 1.0f
        waveformView.alpha = 1.0f
    }
    
    private fun updateRecordingUI() {
        recordComponent?.let { component ->
            // Update timer
            updateTimerDisplay(component.duration)

            // Update buttons based on state
            when {
                component.isRecording -> {
                    // Recording state
                    recordButton.setImageResource(R.drawable.ic_stop)
                    recordLabel.text = "Stop"
                    cancelButton.visibility = View.VISIBLE
                    confirmButton.visibility = View.GONE
                    playbackControls.visibility = View.GONE
                    waveformView.visibility = View.VISIBLE
                }
                component.audioPath != null -> {
                    // Recorded state
                    recordButton.setImageResource(R.drawable.ic_mic)
                    recordLabel.text = "Record"
                    cancelButton.visibility = View.VISIBLE
                    confirmButton.visibility = View.VISIBLE
                    playbackControls.visibility = View.VISIBLE
                    waveformView.visibility = if (isPlaying) View.VISIBLE else View.GONE

                    if (isPlaying) {
                        playButton.setImageResource(R.drawable.ic_pause)
                    } else {
                        playButton.setImageResource(R.drawable.ic_play)
                    }
                }
                else -> {
                    // Initial state
                    recordButton.setImageResource(R.drawable.ic_mic)
                    recordLabel.text = "Record"
                    cancelButton.visibility = View.VISIBLE
                    confirmButton.visibility = View.GONE
                    playbackControls.visibility = View.GONE
                    waveformView.visibility = View.GONE
                }
            }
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
        mediaRecorder?.release()
        mediaPlayer?.release()
        stopRecordingTimer()
        stopWaveformAnimation()
    }
    
    fun getRecordingComponent(): NoteComponent.RecordComponent? {
        return recordComponent?.takeIf { it.audioPath != null }
    }
}
