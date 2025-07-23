package com.example.notediary

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.notediary.data.Priority
import com.example.notediary.viewmodel.NoteViewModel
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class AddNoteActivity : AppCompatActivity() {

    private lateinit var toolbar: Toolbar
    private lateinit var etTitle: TextInputEditText
    private lateinit var etContent: TextInputEditText
    private lateinit var etCategory: TextInputEditText
    private lateinit var switchFavorite: SwitchMaterial
    private lateinit var spinnerPriority: Spinner
    private lateinit var btnRecord: Button
    private lateinit var btnPlay: Button
    private lateinit var tvRecordingStatus: TextView
    private lateinit var switchReminder: SwitchMaterial
    private lateinit var layoutDateTime: LinearLayout
    private lateinit var btnDate: Button
    private lateinit var btnTime: Button
    private lateinit var tvSelectedDateTime: TextView
    private lateinit var btnSave: Button

    private lateinit var noteViewModel: NoteViewModel
    
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioFilePath: String? = null
    private var isRecording = false
    private var isPlayingAudio = false
    
    private var selectedDate: Calendar? = null
    private var selectedTime: Calendar? = null
    private var reminderDateTime: Date? = null
    
    private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    
    companion object {
        private const val REQUEST_RECORD_AUDIO_PERMISSION = 200
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_note)

        setupViews()
        setupToolbar()
        setupPrioritySpinner()
        setupClickListeners()
        setupViewModel()
        
        requestAudioPermission()
    }

    private fun setupViews() {
        toolbar = findViewById(R.id.toolbar)
        etTitle = findViewById(R.id.et_title)
        etContent = findViewById(R.id.et_content)
        etCategory = findViewById(R.id.et_category)
        switchFavorite = findViewById(R.id.switch_favorite)
        spinnerPriority = findViewById(R.id.spinner_priority)
        btnRecord = findViewById(R.id.btn_record)
        btnPlay = findViewById(R.id.btn_play)
        tvRecordingStatus = findViewById(R.id.tv_recording_status)
        switchReminder = findViewById(R.id.switch_reminder)
        layoutDateTime = findViewById(R.id.layout_datetime)
        btnDate = findViewById(R.id.btn_date)
        btnTime = findViewById(R.id.btn_time)
        tvSelectedDateTime = findViewById(R.id.tv_selected_datetime)
        btnSave = findViewById(R.id.btn_save)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupPrioritySpinner() {
        val priorities = Priority.values().map { it.displayName }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, priorities)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPriority.adapter = adapter
        spinnerPriority.setSelection(Priority.MEDIUM.ordinal) // Default to Medium
    }

    private fun setupClickListeners() {
        btnRecord.setOnClickListener { toggleRecording() }
        btnPlay.setOnClickListener { togglePlayback() }
        
        switchReminder.setOnCheckedChangeListener { _, isChecked ->
            layoutDateTime.visibility = if (isChecked) View.VISIBLE else View.GONE
            tvSelectedDateTime.visibility = if (isChecked) View.VISIBLE else View.GONE
            if (!isChecked) {
                reminderDateTime = null
                tvSelectedDateTime.text = "No reminder set"
            }
        }
        
        btnDate.setOnClickListener { showDatePicker() }
        btnTime.setOnClickListener { showTimePicker() }
        btnSave.setOnClickListener { saveNote() }
    }

    private fun setupViewModel() {
        noteViewModel = ViewModelProvider(this)[NoteViewModel::class.java]
    }

    private fun requestAudioPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) 
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_RECORD_AUDIO_PERMISSION
            )
        }
    }

    private fun toggleRecording() {
        if (isRecording) {
            stopRecording()
        } else {
            startRecording()
        }
    }

    private fun startRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) 
            != PackageManager.PERMISSION_GRANTED) {
            requestAudioPermission()
            return
        }

        val audioDir = File(filesDir, "audio")
        if (!audioDir.exists()) {
            audioDir.mkdirs()
        }
        
        audioFilePath = File(audioDir, "note_${System.currentTimeMillis()}.3gp").absolutePath
        
        mediaRecorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            setOutputFile(audioFilePath)
            setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
            
            try {
                prepare()
                start()
                isRecording = true
                btnRecord.text = "Stop Recording"
                tvRecordingStatus.text = "Recording..."
            } catch (e: IOException) {
                Toast.makeText(this@AddNoteActivity, "Recording failed: ${e.message}", Toast.LENGTH_SHORT).show()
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
        btnRecord.text = "Start Recording"
        btnPlay.isEnabled = true
        tvRecordingStatus.text = "Recording saved"
    }

    private fun togglePlayback() {
        if (isPlayingAudio) {
            stopPlayback()
        } else {
            startPlayback()
        }
    }

    private fun startPlayback() {
        audioFilePath?.let { path ->
            mediaPlayer = MediaPlayer().apply {
                try {
                    setDataSource(path)
                    prepare()
                    start()
                    isPlayingAudio = true
                    btnPlay.text = "Stop"
                    
                    setOnCompletionListener {
                        stopPlayback()
                    }
                } catch (e: IOException) {
                    Toast.makeText(this@AddNoteActivity, "Playback failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun stopPlayback() {
        mediaPlayer?.apply {
            stop()
            release()
        }
        mediaPlayer = null
        isPlayingAudio = false
        btnPlay.text = "Play"
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(this, { _, selectedYear, selectedMonth, selectedDay ->
            selectedDate = Calendar.getInstance().apply {
                set(selectedYear, selectedMonth, selectedDay)
            }
            btnDate.text = dateFormat.format(selectedDate!!.time)
            updateReminderDateTime()
        }, year, month, day).show()
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        TimePickerDialog(this, { _, selectedHour, selectedMinute ->
            selectedTime = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, selectedHour)
                set(Calendar.MINUTE, selectedMinute)
            }
            btnTime.text = timeFormat.format(selectedTime!!.time)
            updateReminderDateTime()
        }, hour, minute, true).show()
    }

    private fun updateReminderDateTime() {
        if (selectedDate != null && selectedTime != null) {
            val combinedCalendar = Calendar.getInstance().apply {
                set(Calendar.YEAR, selectedDate!!.get(Calendar.YEAR))
                set(Calendar.MONTH, selectedDate!!.get(Calendar.MONTH))
                set(Calendar.DAY_OF_MONTH, selectedDate!!.get(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, selectedTime!!.get(Calendar.HOUR_OF_DAY))
                set(Calendar.MINUTE, selectedTime!!.get(Calendar.MINUTE))
                set(Calendar.SECOND, 0)
            }
            
            reminderDateTime = combinedCalendar.time
            val dateTimeFormat = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
            tvSelectedDateTime.text = "Reminder: ${dateTimeFormat.format(reminderDateTime!!)}"
        }
    }

    private fun saveNote() {
        val title = etTitle.text.toString().trim()
        val content = etContent.text.toString().trim()
        val category = etCategory.text.toString().trim()
        val isFavorite = switchFavorite.isChecked
        val priority = Priority.values()[spinnerPriority.selectedItemPosition]

        if (title.isEmpty()) {
            etTitle.error = "Title is required"
            return
        }

        if (content.isEmpty()) {
            etContent.error = "Content is required"
            return
        }

        noteViewModel.insertNote(
            title = title,
            content = content,
            category = category.ifEmpty { "General" },
            isFavorite = isFavorite,
            priority = priority,
            audioPath = audioFilePath,
            reminderDateTime = reminderDateTime
        )

        Toast.makeText(this, "Note saved successfully!", Toast.LENGTH_SHORT).show()
        setResult(RESULT_OK)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaRecorder?.release()
        mediaPlayer?.release()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_RECORD_AUDIO_PERMISSION -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Audio permission granted", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Audio permission denied", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
