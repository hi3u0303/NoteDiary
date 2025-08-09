package com.example.notediary.ui.dialogs

import android.Manifest
import android.app.Dialog
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import com.example.notediary.R
import com.example.notediary.data.NoteComponent
import java.io.File
import java.io.IOException

class SimpleRecordingDialogFragment : DialogFragment() {

    // UI Components
    private lateinit var tvTimer: TextView
    private lateinit var btnCancel: ImageButton
    private lateinit var btnRecord: ImageButton
    private lateinit var btnConfirm: ImageButton

    // Recording functionality
    private var mediaRecorder: MediaRecorder? = null
    private var recordComponent: NoteComponent.RecordComponent? = null
    private var isRecording = false
    private var recordingStartTime: Long = 0

    // Timer
    private var timerHandler: Handler? = null
    private var timerRunnable: Runnable? = null

    // Callback interface
    interface RecordingCallback {
        fun onRecordingCompleted(recordComponent: NoteComponent.RecordComponent)
        fun onRecordingCancelled()
    }

    private var callback: RecordingCallback? = null

    companion object {
        private const val PERMISSION_REQUEST_CODE = 200

        fun newInstance(callback: RecordingCallback): SimpleRecordingDialogFragment {
            return SimpleRecordingDialogFragment().apply {
                this.callback = callback
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_simple_recording, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupClickListeners()
        checkPermissionAndInit()
    }

    private fun initViews(view: View) {
        tvTimer = view.findViewById(R.id.tv_recording_timer)
        btnCancel = view.findViewById(R.id.btn_cancel_recording)
        btnRecord = view.findViewById(R.id.btn_record_toggle)
        btnConfirm = view.findViewById(R.id.btn_confirm_recording)
    }

    private fun setupClickListeners() {
        btnCancel.setOnClickListener {
            if (isRecording) {
                stopRecording()
            }
            callback?.onRecordingCancelled()
            dismiss()
        }

        btnRecord.setOnClickListener {
            if (isRecording) {
                stopRecording()
            } else {
                startRecording()
            }
        }

        btnConfirm.setOnClickListener {
            recordComponent?.let { component ->
                if (component.audioPath != null) {
                    callback?.onRecordingCompleted(component)
                    dismiss()
                }
            }
        }
    }

    private fun checkPermissionAndInit() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            // Request permission
            ActivityCompat.requestPermissions(
                requireActivity(),
                arrayOf(Manifest.permission.RECORD_AUDIO),
                PERMISSION_REQUEST_CODE
            )
        } else {
            // Permission already granted, initialize recording component
            initializeRecordingComponent()
        }
    }

    private fun initializeRecordingComponent() {
        recordComponent = NoteComponent.RecordComponent()
        updateUI()
    }

    private fun startRecording() {
        try {
            // Create audio directory if it doesn't exist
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

                    recordingStartTime = System.currentTimeMillis()
                    startTimer()
                    updateUI()

                } catch (e: IOException) {
                    Toast.makeText(requireContext(), "Recording failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }

        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Failed to start recording: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopRecording() {
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null
            isRecording = false

            recordComponent?.apply {
                this.isRecording = false
                this.duration = System.currentTimeMillis() - recordingStartTime
            }

            stopTimer()
            updateUI()

        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Failed to stop recording: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startTimer() {
        timerHandler = Handler(Looper.getMainLooper())
        timerRunnable = object : Runnable {
            override fun run() {
                if (isRecording) {
                    val elapsed = System.currentTimeMillis() - recordingStartTime
                    val minutes = (elapsed / 1000) / 60
                    val seconds = (elapsed / 1000) % 60
                    tvTimer.text = String.format("%02d:%02d", minutes, seconds)

                    timerHandler?.postDelayed(this, 1000)
                }
            }
        }
        timerHandler?.post(timerRunnable!!)
    }

    private fun stopTimer() {
        timerHandler?.removeCallbacks(timerRunnable!!)
        timerHandler = null
        timerRunnable = null
    }

    private fun updateUI() {
        when {
            isRecording -> {
                // Recording state - show red square
                btnRecord.setImageResource(R.drawable.ic_stop)
                btnRecord.setBackgroundResource(R.drawable.circle_button_background_red)
                btnConfirm.visibility = View.GONE
            }
            recordComponent?.audioPath != null -> {
                // Recorded state - show mic and confirm button
                btnRecord.setImageResource(R.drawable.ic_mic)
                btnRecord.setBackgroundResource(R.drawable.circle_button_background_blue)
                btnConfirm.visibility = View.VISIBLE
            }
            else -> {
                // Initial state - show mic
                btnRecord.setImageResource(R.drawable.ic_mic)
                btnRecord.setBackgroundResource(R.drawable.circle_button_background_blue)
                btnConfirm.visibility = View.GONE
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    initializeRecordingComponent()
                } else {
                    Toast.makeText(requireContext(), "Recording permission denied", Toast.LENGTH_SHORT).show()
                    callback?.onRecordingCancelled()
                    dismiss()
                }
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        return dialog
    }

    override fun onDestroy() {
        super.onDestroy()

        // Clean up resources
        mediaRecorder?.release()
        stopTimer()
    }
}
