# Reminder Calendar Indicator Implementation Guide

## Tổng quan
Đã implement thành công chức năng hiển thị dấu chấm tròn nhỏ màu tím ở lịch khi có reminder được đặt cho ngày đó.

## 1. Cập nhật Layout

### A. item_calendar_day.xml
```xml
<!-- Thêm reminder indicator dot sau dot_3 -->
<View
    android:id="@+id/dot_reminder"
    android:layout_width="5dp"
    android:layout_height="5dp"
    android:layout_margin="1dp"
    android:background="@drawable/circle_background_purple"
    android:visibility="gone" />
```

**Đặc điểm:**
- Kích thước 5dp x 5dp (lớn hơn note dots một chút)
- Màu tím (#9C27B0) để phân biệt với note indicators
- Mặc định ẩn (visibility="gone")

## 2. Cập nhật Data Model

### A. CalendarDay.kt
```kotlin
data class CalendarDay(
    val date: Date,
    val dayNumber: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val isSelected: Boolean = false,
    val notes: List<Note> = emptyList(),
    val reminderNotes: List<Note> = emptyList()  // NEW
) {
    val noteCount: Int get() = notes.size
    val reminderCount: Int get() = reminderNotes.size  // NEW
    
    fun hasNotes(): Boolean = notes.isNotEmpty()
    fun hasReminders(): Boolean = reminderNotes.isNotEmpty()  // NEW
    
    fun getDateInMillis(): Long = date.time
}
```

## 3. Cập nhật CalendarHelper

### A. Thêm method mới
```kotlin
fun generateCalendarDaysWithReminders(
    year: Int, 
    month: Int, 
    notes: List<Note>, 
    reminderNotes: List<Note>
): List<CalendarDay>

private fun getReminderNotesForDate(date: Date, reminderNotes: List<Note>): List<Note> {
    val calendar = Calendar.getInstance()
    calendar.time = date
    val startOfDay = calendar.timeInMillis
    
    calendar.add(Calendar.DAY_OF_MONTH, 1)
    val endOfDay = calendar.timeInMillis - 1
    
    return reminderNotes.filter { note ->
        note.reminderDateTime?.let { reminderTime ->
            val reminderTimeMillis = reminderTime.time
            reminderTimeMillis >= startOfDay && reminderTimeMillis <= endOfDay && 
            !note.isDeleted && !note.isArchived
        } ?: false
    }
}
```

### B. Cập nhật generateCalendarDays
```kotlin
// Trong vòng lặp tạo calendar days
val dayNotes = getNotesForDate(calendar.time, notes)
val dayReminderNotes = getReminderNotesForDate(calendar.time, reminderNotes)
calendarDays.add(
    CalendarDay(
        date = calendar.time,
        dayNumber = day,
        isCurrentMonth = true,
        isToday = isToday,
        notes = dayNotes,
        reminderNotes = dayReminderNotes  // NEW
    )
)
```

## 4. Cập nhật CalendarAdapter

### A. Thêm reminder dot reference
```kotlin
inner class CalendarDayViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    private val dayNumber: TextView = itemView.findViewById(R.id.tv_day_number)
    private val dayContainer: View = itemView.findViewById(R.id.day_container)
    private val noteIndicators: LinearLayout = itemView.findViewById(R.id.ll_note_indicators)
    private val dot1: View = itemView.findViewById(R.id.dot_1)
    private val dot2: View = itemView.findViewById(R.id.dot_2)
    private val dot3: View = itemView.findViewById(R.id.dot_3)
    private val dotReminder: View = itemView.findViewById(R.id.dot_reminder)  // NEW
    private val moreIndicator: TextView = itemView.findViewById(R.id.tv_more_indicator)
}
```

### B. Cập nhật setupNoteIndicators
```kotlin
private fun setupNoteIndicators(calendarDay: CalendarDay) {
    // Hide all indicators first
    dot1.visibility = View.GONE
    dot2.visibility = View.GONE
    dot3.visibility = View.GONE
    dotReminder.visibility = View.GONE  // NEW
    moreIndicator.visibility = View.GONE

    val noteCount = calendarDay.noteCount
    val hasReminders = calendarDay.hasReminders()  // NEW
    
    // Show reminder indicator if there are reminders
    if (hasReminders) {
        dotReminder.visibility = View.VISIBLE
    }
    
    // Show note indicators (existing logic)
    when {
        noteCount == 0 -> {
            // No notes, all indicators hidden (except reminder if exists)
        }
        noteCount == 1 -> {
            dot1.visibility = View.VISIBLE
        }
        // ... rest of the logic
    }
}
```

## 5. Cập nhật CalendarActivity

### A. Thêm reminderNotes property
```kotlin
private var allNotes: List<Note> = emptyList()
private var reminderNotes: List<Note> = emptyList()  // NEW
```

### B. Observe reminder notes
```kotlin
private fun observeNotes() {
    noteViewModel.allNotes.observe(this) { notes ->
        allNotes = notes
        updateCalendar()
        loadNotesForDate(selectedDate)
    }
    
    // Observe reminder notes
    noteViewModel.getNotesWithReminders().observe(this) { reminders ->
        reminderNotes = reminders
        updateCalendar()
    }
}
```

### C. Cập nhật updateCalendar
```kotlin
private fun updateCalendar() {
    val calendarDays = CalendarHelper.generateCalendarDaysWithReminders(
        currentYear, 
        currentMonth, 
        allNotes, 
        reminderNotes
    )
    calendarAdapter.updateCalendarDays(calendarDays)
}
```

## 6. Database Support

Sử dụng method có sẵn trong NoteViewModel:
```kotlin
fun getNotesWithReminders(): LiveData<List<Note>>
```

Method này đã được implement trong NoteDao:
```sql
@Query("SELECT * FROM notes WHERE reminderDateTime IS NOT NULL AND isDeleted = 0 AND isArchived = 0 ORDER BY reminderDateTime ASC")
fun getNotesWithReminders(): LiveData<List<Note>>
```

## 7. Visual Design

### A. Indicator Colors
- **Note dots**: Blue (#2196F3), Green (#4CAF50), Orange (#FF9800)
- **Reminder dot**: Purple (#9C27B0) - để phân biệt rõ ràng
- **Size**: 5dp x 5dp (lớn hơn note dots một chút)

### B. Layout Logic
```
[Day Number]
[Note Dot 1] [Note Dot 2] [Note Dot 3] [Reminder Dot] [+More]
```

- Reminder dot luôn hiển thị cuối cùng trước "+More" indicator
- Reminder dot độc lập với note dots
- Có thể hiển thị cả reminder dot và note dots cùng lúc

## 8. Tính năng đã hoàn thành

✅ **Calendar Reminder Indicator:**
- Hiển thị dấu chấm tím khi có reminder
- Tự động cập nhật khi thêm/xóa reminder
- Phân biệt rõ ràng với note indicators
- Hoạt động với cả note mới và note đã có

✅ **Real-time Updates:**
- Tự động refresh khi có thay đổi reminder
- Observe changes từ database
- Cập nhật UI ngay lập tức

✅ **Performance:**
- Sử dụng LiveData để observe changes
- Efficient filtering theo ngày
- Không ảnh hưởng đến performance hiện tại

## 9. Cách hoạt động

1. **Khi user set reminder:**
   - Reminder được lưu vào database
   - `getNotesWithReminders()` tự động update
   - CalendarActivity observe và refresh calendar
   - Dấu chấm tím xuất hiện ở ngày đó

2. **Khi user remove reminder:**
   - Reminder bị xóa khỏi database
   - LiveData tự động update
   - Dấu chấm tím biến mất

3. **Khi navigate calendar:**
   - Mỗi tháng được generate với reminder data
   - Hiển thị đúng các ngày có reminder
   - Maintain performance tốt

## 10. Testing

Để test chức năng:
1. Tạo note mới
2. Set reminder cho ngày bất kỳ
3. Mở CalendarActivity
4. Kiểm tra dấu chấm tím ở ngày đó
5. Remove reminder và kiểm tra dấu chấm biến mất

Chức năng đã hoàn thành và ready để sử dụng! 🎯
