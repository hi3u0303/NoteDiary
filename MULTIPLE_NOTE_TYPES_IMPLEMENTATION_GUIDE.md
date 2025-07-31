# Multiple Note Types Implementation Guide - NoteDiary App

## Triển khai 5 loại note: Text, Checklist, Record, Draw, Icon

### 1. Text Note (Default)

#### A. Functionality
- **Input**: EditText cho phép nhập text tự do
- **Features**: Multi-line, auto-resize, rich text support
- **Save**: Lưu content dưới dạng plain text

#### B. Implementation
```kotlin
private fun setupTextNote() {
    noteType = "text"
    contentContainer.removeAllViews()
    contentContainer.addView(etContent)
    etContent.visibility = View.VISIBLE
}
```

### 2. Checklist Note

#### A. Functionality
- **Dynamic Items**: Thêm/xóa checklist items
- **Checkbox**: Tick/untick cho mỗi item
- **Text Input**: Ghi chú cho mỗi checkbox
- **Add Button**: Thêm item mới

#### B. Implementation
```kotlin
private fun setupChecklistNote() {
    noteType = "checklist"
    contentContainer.removeAllViews()
    etContent.visibility = View.GONE
    
    // Add initial checklist item
    addChecklistItem("")
    
    // Add "Add item" button
    val addButton = Button(this).apply {
        text = "+ Add Item"
        setOnClickListener { addChecklistItem("") }
    }
    contentContainer.addView(addButton)
}
```

#### C. Checklist Item Structure
```kotlin
data class ChecklistItem(
    var text: String = "",
    var isChecked: Boolean = false
)
```

#### D. Dynamic Item Management
- **Add Item**: Tạo LinearLayout với CheckBox + EditText + Delete button
- **Delete Item**: Remove item khỏi container và list
- **Text Tracking**: TextWatcher để update ChecklistItem
- **State Tracking**: OnCheckedChangeListener cho checkbox

### 3. Record Note

#### A. Functionality
- **Audio Recording**: Record voice với MediaRecorder
- **Playback**: Play recorded audio với MediaPlayer
- **File Management**: Lưu audio files trong internal storage
- **Permission**: Request RECORD_AUDIO permission

#### B. Implementation
```kotlin
private fun setupRecordNote() {
    noteType = "record"
    // Check audio permission
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) 
        != PackageManager.PERMISSION_GRANTED) {
        ActivityCompat.requestPermissions(this, 
            arrayOf(Manifest.permission.RECORD_AUDIO), 200)
        return
    }
    
    // Create recording UI with buttons
}
```

#### C. Recording Functions
```kotlin
private fun startRecording() {
    audioFilePath = File(audioDir, "note_${System.currentTimeMillis()}.3gp").absolutePath
    mediaRecorder = MediaRecorder().apply {
        setAudioSource(MediaRecorder.AudioSource.MIC)
        setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
        setOutputFile(audioFilePath)
        setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
        prepare()
        start()
    }
}

private fun stopRecording() {
    mediaRecorder?.apply {
        stop()
        release()
    }
    mediaRecorder = null
}
```

### 4. Draw Note

#### A. Functionality
- **Drawing Canvas**: Custom DrawingView với touch events
- **Drawing Tools**: Pen với configurable stroke width
- **Save Drawing**: Export bitmap to PNG file
- **Clear Canvas**: Reset drawing surface

#### B. DrawActivity Implementation
```kotlin
class DrawActivity : AppCompatActivity() {
    private lateinit var drawingView: DrawingView
    
    private fun saveDrawing() {
        val bitmap = drawingView.getBitmap()
        val file = File(drawingDir, "drawing_${System.currentTimeMillis()}.png")
        
        val outputStream = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        
        // Return file path to AddNoteActivity
        val resultIntent = Intent().apply {
            putExtra("drawing_path", file.absolutePath)
        }
        setResult(Activity.RESULT_OK, resultIntent)
        finish()
    }
}
```

#### C. Custom DrawingView
```kotlin
class DrawingView : View {
    private var path = Path()
    private var paint = Paint().apply {
        color = Color.BLACK
        strokeWidth = 8f
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }
    
    override fun onTouchEvent(event: MotionEvent?): Boolean {
        when (event?.action) {
            MotionEvent.ACTION_DOWN -> path.moveTo(x, y)
            MotionEvent.ACTION_MOVE -> path.lineTo(x, y)
            MotionEvent.ACTION_UP -> {
                canvas?.drawPath(path, paint)
                path.reset()
            }
        }
        invalidate()
        return true
    }
}
```

### 5. Icon Note

#### A. Functionality
- **Icon Selection**: Grid layout với 12 emoji icons
- **Large Display**: Hiển thị icon được chọn với size lớn
- **Change Option**: Button để thay đổi icon
- **Emoji Support**: Unicode emoji characters

#### B. Implementation
```kotlin
private fun showIconSelectionDialog() {
    val icons = mapOf(
        R.id.icon_heart to "❤️",
        R.id.icon_star to "⭐",
        R.id.icon_smile to "😊",
        R.id.icon_thumbs_up to "👍",
        R.id.icon_fire to "🔥",
        R.id.icon_lightning to "⚡",
        R.id.icon_rocket to "🚀",
        R.id.icon_trophy to "🏆",
        R.id.icon_idea to "💡",
        R.id.icon_target to "🎯",
        R.id.icon_gift to "🎁",
        R.id.icon_music to "🎵"
    )
    
    icons.forEach { (id, emoji) ->
        dialogView.findViewById<TextView>(id).setOnClickListener {
            dialog.dismiss()
            setupIconNote(emoji)
        }
    }
}
```

#### C. Icon Display
```kotlin
private fun setupIconNote(selectedIcon: String) {
    noteType = "icon"
    
    val iconView = TextView(this).apply {
        text = selectedIcon
        textSize = 120f
        gravity = Gravity.CENTER
    }
    
    val changeButton = Button(this).apply {
        text = "Change Icon"
        setOnClickListener { showIconSelectionDialog() }
    }
    
    iconLayout.addView(iconView)
    iconLayout.addView(changeButton)
}
```

### 6. Data Management

#### A. Note Type Tracking
```kotlin
private var noteType: String = "text"
private var checklistItems: MutableList<ChecklistItem> = mutableListOf()
private var audioFilePath: String? = null
```

#### B. Save Method Updates
```kotlin
private fun saveNote() {
    val content = when (noteType) {
        "text" -> etContent.text.toString().trim()
        "checklist" -> {
            checklistItems.joinToString("\n") { item ->
                "${if (item.isChecked) "☑" else "☐"} ${item.text}"
            }
        }
        "record" -> "🎤 Audio Recording"
        "drawing" -> "🎨 Drawing"
        "icon" -> etContent.text.toString() // Icon emoji
        else -> etContent.text.toString().trim()
    }
    
    noteViewModel.insertNote(
        title = title,
        content = content,
        category = category,
        isFavorite = isFavorite,
        priority = Priority.MEDIUM,
        audioPath = audioFilePath, // Used for audio/drawing files
        reminderDateTime = null
    )
}
```

### 7. UI Layout Updates

#### A. Content Container
```xml
<LinearLayout
    android:id="@+id/content_container"
    android:layout_width="match_parent"
    android:layout_height="0dp"
    android:layout_weight="1"
    android:orientation="vertical">

    <!-- Dynamic content based on note type -->
    <EditText
        android:id="@+id/et_content"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:hint="Content" />

</LinearLayout>
```

#### B. Dynamic Content Switching
- **Text**: Show EditText
- **Checklist**: Hide EditText, add checklist items dynamically
- **Record**: Hide EditText, show recording controls
- **Drawing**: Hide EditText, show ImageView with drawing
- **Icon**: Hide EditText, show large icon with change button

### 8. File Management

#### A. Directory Structure
```
/data/data/com.example.notediary/files/
├── audio/
│   ├── note_1234567890.3gp
│   └── note_1234567891.3gp
└── drawings/
    ├── drawing_1234567890.png
    └── drawing_1234567891.png
```

#### B. File Operations
- **Audio**: Save as .3gp format (compressed)
- **Drawing**: Save as .png format (lossless)
- **Cleanup**: Files linked to audioPath in database
- **Storage**: Internal storage (private to app)

### 9. Permission Management

#### A. Required Permissions
```xml
<uses-permission android:name="android.permission.RECORD_AUDIO" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE"
    android:maxSdkVersion="28" />
```

#### B. Runtime Permission Handling
```kotlin
if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) 
    != PackageManager.PERMISSION_GRANTED) {
    ActivityCompat.requestPermissions(this, 
        arrayOf(Manifest.permission.RECORD_AUDIO), 200)
}
```

### 10. User Experience

#### A. Seamless Switching
- **Option Selection**: FAB menu → Choose note type
- **Content Adaptation**: UI adapts to selected type
- **Data Preservation**: Content saved appropriately
- **Visual Feedback**: Clear indication of note type

#### B. Intuitive Controls
- **Text**: Standard text editing
- **Checklist**: Add/remove items easily
- **Record**: Simple record/stop/play controls
- **Draw**: Natural touch drawing
- **Icon**: Visual icon selection grid

### 11. Technical Benefits

#### A. Modular Design
- **Type-Specific Logic**: Each note type has dedicated methods
- **Reusable Components**: Common UI elements shared
- **Extensible**: Easy to add new note types
- **Maintainable**: Clear separation of concerns

#### B. Performance
- **Lazy Loading**: Content loaded only when needed
- **Memory Efficient**: Resources released properly
- **File Optimization**: Compressed formats for storage
- **Smooth UI**: Responsive interactions

### 12. Implementation Status

#### ✅ Completed Features
- **Text Note**: Full text editing capability
- **Checklist Note**: Dynamic checklist with add/remove
- **Record Note**: Audio recording and playback
- **Draw Note**: Custom drawing with save functionality
- **Icon Note**: Emoji selection with large display
- **File Management**: Audio and drawing file storage
- **Permission Handling**: Runtime permission requests
- **Data Persistence**: All note types save correctly

#### 🔄 Current Capabilities
- **5 Note Types**: Text, Checklist, Record, Draw, Icon
- **Dynamic UI**: Content area adapts to note type
- **File Storage**: Audio (.3gp) and drawing (.png) files
- **Permission Management**: Audio recording permissions
- **Data Integration**: All types save to database

#### 📋 Future Enhancements
- **Rich Text**: Formatting options for text notes
- **Drawing Tools**: Colors, brush sizes, shapes
- **Audio Enhancement**: Noise reduction, compression
- **Checklist Features**: Categories, due dates, priorities
- **Icon Expansion**: More emoji categories, custom icons

### 13. Conclusion

Multiple Note Types successfully implemented:
- ✅ **5 Note Types**: Text, Checklist, Record, Draw, Icon
- ✅ **Dynamic UI**: Content adapts to selected type
- ✅ **File Management**: Audio and drawing storage
- ✅ **User Experience**: Intuitive type selection and editing
- ✅ **Data Persistence**: All types save and load correctly
- ✅ **Permission Handling**: Runtime permissions for audio
- ✅ **Professional Design**: Clean, modern interface

The app now supports diverse note-taking scenarios:
- **Text Notes**: Traditional text-based notes
- **Checklists**: Todo lists and task management
- **Voice Notes**: Audio recordings for quick capture
- **Drawings**: Visual sketches and diagrams
- **Icon Notes**: Quick visual markers and reminders

This implementation provides users with flexible note-taking options while maintaining a consistent, professional interface across all note types.
