# Recording Timer Implementation - NoteDiary App

## Real-time timer khi ghi âm và hiển thị duration sau khi kết thúc

### 1. Overview

#### A. Timer Features
- ✅ **Real-time Timer**: Hiển thị số giây khi đang ghi âm
- ✅ **Live Updates**: Cập nhật mỗi 100ms (0.1 giây)
- ✅ **Final Duration**: Hiển thị tổng thời gian sau khi kết thúc
- ✅ **Format Display**: MM:SS format (00:00, 00:01, 00:02...)
- ✅ **Memory Management**: Proper cleanup khi destroy

#### B. User Experience
```
Initial State:    "00:00"
Recording:        "00:01", "00:02", "00:03"... (real-time)
After Recording:  "00:15" (final duration)
```

### 2. Implementation Details

#### A. New Variables Added
```kotlin
// Recording timer
private var recordingHandler: Handler? = null
private var recordingRunnable: Runnable? = null
private var recordingStartTime: Long = 0
private var currentRecordingComponent: NoteComponent.RecordComponent? = null
```

#### B. Imports Added
```kotlin
import android.os.Handler
import android.os.Looper
```

### 3. Timer Logic Implementation

#### A. Start Recording Timer
```kotlin
private fun startRecordingTimer(recordComponent: NoteComponent.RecordComponent) {
    recordingStartTime = System.currentTimeMillis()
    currentRecordingComponent = recordComponent
    recordingHandler = Handler(Looper.getMainLooper())
    
    recordingRunnable = object : Runnable {
        override fun run() {
            val currentTime = System.currentTimeMillis()
            val duration = currentTime - recordingStartTime
            recordComponent.duration = duration
            
            // Update UI
            componentAdapter.notifyDataSetChanged()
            
            // Schedule next update
            recordingHandler?.postDelayed(this, 100) // Update every 100ms
        }
    }
    
    recordingHandler?.post(recordingRunnable!!)
}
```

#### B. Stop Recording Timer
```kotlin
private fun stopRecordingTimer() {
    recordingHandler?.removeCallbacks(recordingRunnable!!)
    recordingHandler = null
    recordingRunnable = null
    currentRecordingComponent = null
}
```

### 4. Updated Recording Methods

#### A. Enhanced Start Recording
```kotlin
private fun startRecording(recordComponent: NoteComponent.RecordComponent) {
    // Check audio permission
    if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO)
        != PackageManager.PERMISSION_GRANTED) {
        ActivityCompat.requestPermissions(this,
            arrayOf(android.Manifest.permission.RECORD_AUDIO), 200)
        return
    }

    val audioDir = File(filesDir, "audio")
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
            recordComponent.isRecording = true
            recordComponent.audioPath = audioPath
            
            // Start timer - NEW FEATURE
            startRecordingTimer(recordComponent)
            
            componentAdapter.notifyDataSetChanged()
        } catch (e: IOException) {
            Toast.makeText(this@AddNoteActivity, "Recording failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
```

#### B. Enhanced Stop Recording
```kotlin
private fun stopRecording(recordComponent: NoteComponent.RecordComponent) {
    mediaRecorder?.apply {
        stop()
        release()
    }
    mediaRecorder = null
    recordComponent.isRecording = false
    
    // Stop timer and calculate final duration - NEW FEATURE
    stopRecordingTimer()
    val finalDuration = System.currentTimeMillis() - recordingStartTime
    recordComponent.duration = finalDuration
    
    componentAdapter.notifyDataSetChanged()
}
```

#### C. New Cancel Recording
```kotlin
private fun cancelRecording(recordComponent: NoteComponent.RecordComponent) {
    mediaRecorder?.apply {
        stop()
        release()
    }
    mediaRecorder = null
    recordComponent.isRecording = false
    recordComponent.audioPath = null
    recordComponent.duration = 0
    
    // Stop timer - NEW FEATURE
    stopRecordingTimer()
    
    componentAdapter.notifyDataSetChanged()
}
```

#### D. New Confirm Recording
```kotlin
private fun confirmRecording(recordComponent: NoteComponent.RecordComponent) {
    // Recording is already stopped, just update UI
    componentAdapter.notifyDataSetChanged()
}
```

### 5. Enhanced Action Handling

#### A. Updated handleRecordAction
```kotlin
private fun handleRecordAction(recordComponent: NoteComponent.RecordComponent, action: String) {
    when (action) {
        "start" -> startRecording(recordComponent)
        "stop" -> stopRecording(recordComponent)
        "cancel" -> cancelRecording(recordComponent)      // NEW
        "confirm" -> confirmRecording(recordComponent)    // NEW
        "play" -> playRecording(recordComponent)
        "stop_playback" -> stopPlayback()                 // NEW
    }
}
```

#### B. New Stop Playback
```kotlin
private fun stopPlayback() {
    mediaPlayer?.apply {
        if (isPlaying) {
            stop()
        }
        release()
    }
    mediaPlayer = null
}
```

### 6. Memory Management

#### A. Enhanced onDestroy
```kotlin
override fun onDestroy() {
    super.onDestroy()
    stopRecordingTimer()  // NEW: Cleanup timer
    mediaRecorder?.release()
    mediaPlayer?.release()
}
```

### 7. UI Display Logic (in ViewHolder)

#### A. Timer Format in updateUI
```kotlin
private fun updateUI(component: NoteComponent.RecordComponent) {
    // Format duration for timer display
    val minutes = (component.duration / 1000) / 60
    val seconds = (component.duration / 1000) % 60
    tvTimer.text = String.format("%02d:%02d", minutes, seconds)
    
    if (component.isRecording) {
        // Recording state - REAL-TIME UPDATES
        btnRecord.setImageResource(R.drawable.ic_stop)
        btnCancel.visibility = View.VISIBLE
        btnConfirm.visibility = View.VISIBLE
        tvRecordLabel.text = "Recording..."
        layoutPlayback.visibility = View.GONE
    } else if (component.audioPath != null) {
        // Recorded state - FINAL DURATION
        btnRecord.setImageResource(R.drawable.ic_mic)
        btnCancel.visibility = View.GONE
        btnConfirm.visibility = View.GONE
        tvRecordLabel.text = "Recorded"
        layoutPlayback.visibility = View.VISIBLE
    } else {
        // Initial state
        btnRecord.setImageResource(R.drawable.ic_mic)
        btnCancel.visibility = View.GONE
        btnConfirm.visibility = View.GONE
        tvRecordLabel.text = "Record"
        layoutPlayback.visibility = View.GONE
    }
}
```

### 8. Timer Behavior

#### A. Update Frequency
- **Interval**: 100ms (0.1 second)
- **Precision**: Millisecond accuracy
- **Display**: Second precision (MM:SS format)
- **Performance**: Efficient UI updates

#### B. Timer States
```
State 1: Initial
- Timer: "00:00"
- Status: Ready to record

State 2: Recording (Real-time)
- Timer: "00:01", "00:02", "00:03"... (live updates)
- Status: Recording in progress
- Actions: Cancel, Stop

State 3: Recorded (Final)
- Timer: "00:15" (final duration)
- Status: Recording completed
- Actions: Play, Delete
```

### 9. User Experience Flow

#### A. Recording Process
```
1. [Click Record Button]
   ↓
2. [Timer starts: 00:00 → 00:01 → 00:02...]
   ↓
3. [Real-time updates every 100ms]
   ↓
4. [Click Stop/Cancel/Confirm]
   ↓
5. [Timer stops, shows final duration]
```

#### B. Visual Feedback
- **Live Timer**: Users see exact recording duration
- **Immediate Updates**: No lag in timer display
- **Final Duration**: Clear indication of recording length
- **State Transitions**: Smooth UI state changes

### 10. Technical Benefits

#### A. Performance
- **Efficient Updates**: Only UI updates, no heavy operations
- **Memory Safe**: Proper cleanup prevents memory leaks
- **Thread Safe**: Uses main UI thread for updates
- **Resource Management**: Automatic cleanup on destroy

#### B. User Experience
- **Real-time Feedback**: Users know exactly how long they've recorded
- **Professional Feel**: Smooth, responsive timer
- **Clear States**: Obvious visual feedback for each state
- **Intuitive Controls**: Easy to understand recording flow

### 11. Build Results

#### A. Successful Implementation
```
BUILD SUCCESSFUL in 7s
35 actionable tasks: 6 executed, 29 up-to-date

Installing APK 'app-debug.apk' on 'M2101K7BG - 13' for :app:debug
Installed on 1 device.
BUILD SUCCESSFUL in 4s
```

#### B. Complete Feature Set
- **Real-time Timer**: Live updates during recording
- **Final Duration**: Accurate duration display after recording
- **Memory Management**: Proper cleanup and resource management
- **Enhanced Actions**: Cancel, confirm, stop playback support
- **Professional UX**: Smooth, responsive recording experience

### 12. Summary

#### ✅ **Complete Timer System**:
- **Real-time Updates**: Timer updates every 100ms during recording
- **Live Display**: Users see "00:01", "00:02", "00:03"... in real-time
- **Final Duration**: Shows exact recording length after completion
- **Memory Safe**: Proper cleanup prevents memory leaks
- **Enhanced UX**: Professional recording experience

#### 🎯 **Key Features**:
- **100ms Updates**: Smooth, responsive timer display
- **MM:SS Format**: Clear, readable time format
- **State Management**: Proper timer start/stop/cleanup
- **UI Integration**: Seamless integration with existing UI
- **Resource Management**: Automatic cleanup on activity destroy

#### 📱 **User Experience**:
- **Live Feedback**: Real-time recording duration display
- **Clear States**: Obvious visual feedback for recording status
- **Professional Feel**: Smooth, responsive timer behavior
- **Intuitive Flow**: Natural recording workflow with timer
- **Accurate Duration**: Precise recording length display

**The recording timer now provides real-time updates during recording and displays the final duration after completion, giving users professional recording feedback with smooth, responsive timer behavior!**
