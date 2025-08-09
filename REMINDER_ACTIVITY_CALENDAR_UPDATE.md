# ReminderActivity Calendar Update Implementation

## Tổng quan
Đã cập nhật thành công ReminderActivity để sử dụng custom calendar thay vì CalendarView thông thường, cho phép hiển thị dấu chấm tròn màu tím khi có note được reminder vào ngày đó.

## 1. Thay đổi Layout (activity_reminder.xml)

### A. Thay thế CalendarView bằng Custom Calendar
**Trước:**
```xml
<CalendarView
    android:id="@+id/calendarView"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:background="@color/white"
    android:dateTextAppearance="@style/CalendarDateTextAppearance"
    android:weekDayTextAppearance="@style/CalendarWeekDayTextAppearance" />
```

**Sau:**
```xml
<!-- Calendar Container -->
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:background="@color/white"
    android:paddingStart="16dp"
    android:paddingEnd="16dp"
    android:paddingTop="16dp"
    android:paddingBottom="8dp">

    <!-- Day of week headers -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:layout_marginBottom="16dp">
        <!-- Sun, Mon, Tue, Wed, Thu, Fri, Sat headers -->
    </LinearLayout>

    <!-- Calendar Grid -->
    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/rv_calendar"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:nestedScrollingEnabled="false" />

</LinearLayout>
```

## 2. Thay đổi ReminderActivity.kt

### A. Cập nhật Imports
```kotlin
// Thêm imports mới
import androidx.recyclerview.widget.GridLayoutManager
import com.example.notediary.adapter.CalendarAdapter
import com.example.notediary.data.CalendarDay
import com.example.notediary.utils.CalendarHelper

// Xóa import cũ
// import android.widget.CalendarView
```

### B. Cập nhật Properties
```kotlin
// Thay đổi từ CalendarView sang RecyclerView
private lateinit var rvCalendar: RecyclerView
private lateinit var calendarAdapter: CalendarAdapter

// Thêm properties mới
private var currentYear: Int = calendar.get(Calendar.YEAR)
private var currentMonth: Int = calendar.get(Calendar.MONTH)
private var allNotes: List<Note> = emptyList()
private var reminderNotes: List<Note> = emptyList()
```

### C. Cập nhật setupCalendar()
```kotlin
private fun setupCalendar() {
    // Setup calendar adapter với click handlers
    calendarAdapter = CalendarAdapter(
        onDayClick = { calendarDay ->
            selectedDate = calendarDay.getDateInMillis()
            // Auto-select clicked day
            val position = calendarAdapter.calendarDays.indexOfFirst { 
                it.getDateInMillis() == selectedDate 
            }
            if (position != -1) {
                calendarAdapter.selectDay(position)
            }
            observeNotesForSelectedDate()
        },
        onDayLongClick = { calendarDay ->
            // Long click to add note for this day
            selectedDate = calendarDay.getDateInMillis()
            val intent = Intent(this, AddNoteActivity::class.java)
            intent.putExtra("SELECTED_DATE", selectedDate)
            startActivity(intent)
        }
    )

    // Setup RecyclerView với GridLayoutManager (7 cột cho 7 ngày trong tuần)
    rvCalendar.layoutManager = GridLayoutManager(this, 7)
    rvCalendar.adapter = calendarAdapter
}
```

### D. Cập nhật observeNotes()
```kotlin
private fun observeNotes() {
    // Observe all notes for calendar display
    noteViewModel.allNotes.observe(this) { notes ->
        allNotes = notes
        updateCalendar()
    }

    // Observe reminder notes for calendar indicators
    noteViewModel.getNotesWithReminders().observe(this) { reminders ->
        reminderNotes = reminders
        updateCalendar()
    }

    // Observe notes for selected date
    observeNotesForSelectedDate()
}
```

### E. Cập nhật Month Navigation
```kotlin
private fun setupMonthNavigation() {
    buttonPrevMonth.setOnClickListener {
        currentMonth--
        if (currentMonth < 0) {
            currentMonth = 11
            currentYear--
        }
        updateMonthYear()
        updateCalendar()
    }

    buttonNextMonth.setOnClickListener {
        currentMonth++
        if (currentMonth > 11) {
            currentMonth = 0
            currentYear++
        }
        updateMonthYear()
        updateCalendar()
    }
}
```

### F. Thêm updateCalendar() Method
```kotlin
private fun updateCalendar() {
    val calendarDays = CalendarHelper.generateCalendarDaysWithReminders(currentYear, currentMonth, allNotes, reminderNotes)
    calendarAdapter.updateCalendarDays(calendarDays)
    
    // Auto-select the current selected date if it's in the current month
    val position = calendarDays.indexOfFirst { 
        it.getDateInMillis() == selectedDate && it.isCurrentMonth
    }
    if (position != -1) {
        calendarAdapter.selectDay(position)
    }
}
```

## 3. Cập nhật CalendarAdapter.kt

### A. Expose calendarDays Property
```kotlin
private var _calendarDays = listOf<CalendarDay>()
val calendarDays: List<CalendarDay> get() = _calendarDays

fun updateCalendarDays(days: List<CalendarDay>) {
    _calendarDays = days
    notifyDataSetChanged()
}
```

## 4. Cập nhật CalendarHelper.kt

### A. Fix generateCalendarDaysWithReminders()
Đảm bảo rằng cả ngày từ tháng trước và tháng sau cũng có reminder indicators:

```kotlin
// Trong vòng lặp cho ngày tháng trước
val dayReminderNotes = getReminderNotesForDate(calendar.time, reminderNotes)
calendarDays.add(
    CalendarDay(
        date = calendar.time,
        dayNumber = dayNumber,
        isCurrentMonth = false,
        isToday = false,
        notes = dayNotes,
        reminderNotes = dayReminderNotes  // Thêm dòng này
    )
)
```

## 5. Kết quả

### A. Chức năng mới
- ✅ ReminderActivity bây giờ sử dụng custom calendar
- ✅ Hiển thị **icon đồng hồ màu tím** cho các ngày có reminder
- ✅ Click vào ngày để xem reminders của ngày đó
- ✅ Long click vào ngày để tạo note mới với reminder cho ngày đó
- ✅ Navigation tháng hoạt động bình thường
- ✅ Auto-select ngày hiện tại

### B. Visual Indicators
- **Note dots**: Blue, Green, Orange (cho notes thông thường)
- **Reminder icon**: **Icon đồng hồ màu tím (#FF6200EE)** - 8dp x 8dp
- **Layout**: [Day Number] [Note Dots] [Reminder Icon] [+More]

### C. Database Support
Sử dụng các method có sẵn:
- `noteViewModel.getNotesWithReminders()` - Lấy tất cả notes có reminder
- `noteViewModel.getNotesByReminderDate(date)` - Lấy notes có reminder cho ngày cụ thể
- `CalendarHelper.getReminderNotesForDate()` - Filter reminder notes theo ngày

## 6. Testing
Để test chức năng:
1. Tạo note với reminder cho một ngày cụ thể
2. Mở ReminderActivity
3. Kiểm tra xem ngày đó có hiển thị **icon đồng hồ màu tím** không
4. Click vào ngày đó để xem danh sách reminders
5. Test navigation tháng để đảm bảo indicators vẫn hiển thị đúng
