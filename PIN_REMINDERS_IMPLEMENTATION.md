# Pin và Reminders Implementation Guide

## Tổng quan
Đã implement thành công chức năng Pin và Reminders trong popup_note_options của ứng dụng NoteDiary.

## 1. Chức năng Pin Note

### A. Cập nhật NoteViewModel
```kotlin
// Thêm isPinned parameter vào insertNote và insertNoteAndGetId methods
fun insertNote(
    title: String,
    content: String,
    category: String = "General",
    isFavorite: Boolean = false,
    isPinned: Boolean = false,  // NEW
    priority: Priority = Priority.MEDIUM,
    audioPath: String? = null,
    reminderDateTime: Date? = null,
    componentsData: String? = null,
    themeId: Int = 0,
    customCreationDate: Date? = null
)

suspend fun insertNoteAndGetId(
    // Same parameters with isPinned: Boolean = false
): Long
```

### B. Cập nhật AddNoteActivity
```kotlin
private fun togglePinNote() {
    if (isEditMode && editingNote != null) {
        // Toggle pin status for existing note
        val currentPinStatus = editingNote!!.isPinned
        val newPinStatus = !currentPinStatus
        
        // Update in database
        noteViewModel.togglePin(editingNote!!)
        
        // Update local reference
        editingNote = editingNote!!.copy(isPinned = newPinStatus)
        
        // Show feedback
        val message = if (newPinStatus) "Note pinned" else "Note unpinned"
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        
        updatePinIndicator(newPinStatus)
    } else {
        // For new notes, handle pinning when saving
        val currentPinStatus = intent.getBooleanExtra("IS_PINNED", false)
        val newPinStatus = !currentPinStatus
        intent.putExtra("IS_PINNED", newPinStatus)
        
        val message = if (newPinStatus) "Note will be pinned when saved" else "Pin removed"
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        
        updatePinIndicator(newPinStatus)
    }
}
```

### C. Cập nhật saveNote method
```kotlin
private fun saveNote() {
    val title = etTitle.text.toString().trim()
    val categoryText = tvCategory.text.toString()
    val category = if (categoryText == "Select Category") "" else categoryText
    val isFavorite = btnBookmark.tag as? Boolean ?: false
    val isPinned = intent.getBooleanExtra("IS_PINNED", false)  // NEW
    
    // ... existing code ...
    
    // Create new note
    lifecycleScope.launch {
        val noteId = noteViewModel.insertNoteAndGetId(
            title = title,
            content = content,
            category = category,
            isFavorite = isFavorite,
            isPinned = isPinned,  // NEW
            priority = Priority.MEDIUM,
            audioPath = filePath,
            reminderDateTime = reminderDateTime,
            componentsData = componentsJson,
            themeId = currentThemeId,
            customCreationDate = customCreationDate
        )
        // ... rest of the code
    }
}
```

## 2. Chức năng Reminders

### A. Enhanced showReminderDialog
```kotlin
private fun showReminderDialog() {
    // Check if there's already a reminder set
    if (reminderDateTime != null) {
        // Show options: Edit reminder or Remove reminder
        val options = arrayOf("Edit reminder", "Remove reminder", "Cancel")
        
        AlertDialog.Builder(this)
            .setTitle("Reminder Options")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showDateTimePicker() // Edit reminder
                    1 -> removeReminder() // Remove reminder
                    // 2 is Cancel - do nothing
                }
            }
            .show()
    } else {
        // No reminder set, show date/time picker directly
        showDateTimePicker()
    }
}
```

### B. Separate Date/Time Picker
```kotlin
private fun showDateTimePicker() {
    val calendar = Calendar.getInstance()

    // If there's already a reminder set, use that date/time
    reminderDateTime?.let {
        calendar.time = it
    }

    // Show date picker first
    val datePickerDialog = DatePickerDialog(
        this,
        { _, year, month, dayOfMonth ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)

            // Then show time picker
            val timePickerDialog = TimePickerDialog(
                this,
                { _, hourOfDay, minute ->
                    calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                    calendar.set(Calendar.MINUTE, minute)
                    calendar.set(Calendar.SECOND, 0)

                    setReminder(calendar.time)
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
            )
            timePickerDialog.show()
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    // Set minimum date to today
    datePickerDialog.datePicker.minDate = System.currentTimeMillis()
    datePickerDialog.show()
}
```

### C. Set và Remove Reminder
```kotlin
private fun setReminder(dateTime: Date) {
    reminderDateTime = dateTime
    
    // Update the note in database if we're editing an existing note
    if (isEditMode && editingNote != null) {
        val updatedNote = editingNote!!.copy(
            reminderDateTime = reminderDateTime,
            updatedAt = Date()
        )
        noteViewModel.updateNote(updatedNote)
        editingNote = updatedNote
    }
    
    val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
    Toast.makeText(this, "Reminder set for ${dateFormat.format(reminderDateTime!!)}", Toast.LENGTH_LONG).show()
    
    updateReminderIndicator(true)
}

private fun removeReminder() {
    reminderDateTime = null
    
    // Update the note in database if we're editing an existing note
    if (isEditMode && editingNote != null) {
        val updatedNote = editingNote!!.copy(
            reminderDateTime = null,
            updatedAt = Date()
        )
        noteViewModel.updateNote(updatedNote)
        editingNote = updatedNote
    }
    
    Toast.makeText(this, "Reminder removed", Toast.LENGTH_SHORT).show()
    updateReminderIndicator(false)
}
```

## 3. UI Indicators (Optional Enhancement)

### A. Helper Methods
```kotlin
private fun updatePinIndicator(isPinned: Boolean) {
    // You can add visual indicators here, for example:
    // - Change title bar color
    // - Show/hide pin icon
    // - Update status text
    Log.d("AddNoteActivity", "Pin status updated: $isPinned")
}

private fun updateReminderIndicator(hasReminder: Boolean) {
    // You can add visual indicators here, for example:
    // - Show/hide reminder icon in toolbar
    // - Update status text
    // - Change background color
    Log.d("AddNoteActivity", "Reminder status updated: $hasReminder")
}
```

### B. Restore Status in populateNoteData
```kotlin
private fun populateNoteData(note: Note) {
    // ... existing code ...
    
    // Set pin status
    intent.putExtra("IS_PINNED", note.isPinned)
    updatePinIndicator(note.isPinned)

    // Set reminder
    reminderDateTime = note.reminderDateTime
    updateReminderIndicator(note.reminderDateTime != null)
    
    // ... rest of the code ...
}
```

## 4. Tính năng đã hoàn thành

✅ **Pin Note:**
- Toggle pin status cho note hiện có
- Set pin status cho note mới
- Lưu pin status vào database
- Khôi phục pin status khi edit note

✅ **Reminders:**
- Set reminder với date/time picker
- Edit reminder hiện có
- Remove reminder
- Lưu reminder vào database
- Khôi phục reminder khi edit note
- UI feedback với Toast messages

## 5. Cách sử dụng

1. **Pin Note:**
   - Mở popup options (3 dots menu)
   - Click "Pin" để toggle pin status
   - Note sẽ được pin/unpin ngay lập tức

2. **Set Reminder:**
   - Mở popup options (3 dots menu)
   - Click "Reminders"
   - Chọn ngày và giờ
   - Reminder được set thành công

3. **Edit/Remove Reminder:**
   - Mở popup options khi note đã có reminder
   - Click "Reminders"
   - Chọn "Edit reminder" hoặc "Remove reminder"

## 6. Database Support

Tất cả chức năng đều được hỗ trợ bởi database hiện có:
- `Note.isPinned: Boolean` - đã có sẵn
- `Note.reminderDateTime: Date?` - đã có sẵn
- `NoteDao.updateNotePinStatus()` - đã có sẵn
- `NoteViewModel.togglePin()` - đã có sẵn
