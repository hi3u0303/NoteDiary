# Hệ Thống Thông Báo Reminder - Implementation Guide

## Tổng Quan
Đã implement hoàn chỉnh hệ thống thông báo reminder cho ứng dụng Note Diary. Khi đến giờ người dùng đã đặt reminder, hệ thống sẽ hiển thị thông báo trên điện thoại với tiêu đề note.

## Các Component Đã Tạo

### 1. NotificationService
**File:** `app/src/main/java/com/example/notediary/service/NotificationService.kt`

**Chức năng:**
- Tạo notification channel cho Android 8.0+
- Hiển thị thông báo reminder với tiêu đề note
- Xử lý click notification để mở app và note tương ứng
- Hỗ trợ BigTextStyle để hiển thị nội dung note

**Key Features:**
- 📝 Tiêu đề: "📝 Note Reminder"
- 🔔 Nội dung: Tên tiêu đề note
- 📱 Click để mở note trong app
- 🔊 Âm thanh và rung khi nhận thông báo

### 2. ReminderBroadcastReceiver
**File:** `app/src/main/java/com/example/notediary/receiver/ReminderBroadcastReceiver.kt`

**Chức năng:**
- Nhận alarm từ AlarmManager
- Fetch note từ database
- Trigger notification thông qua NotificationService
- Xử lý BOOT_COMPLETED để reschedule alarms sau reboot

### 3. AlarmScheduler
**File:** `app/src/main/java/com/example/notediary/utils/AlarmScheduler.kt`

**Chức năng:**
- Schedule exact alarm cho reminder
- Cancel alarm khi reminder bị xóa
- Reschedule tất cả reminders sau reboot
- Hỗ trợ Android 12+ exact alarm permissions

**Key Methods:**
- `scheduleReminder(note: Note)` - Lên lịch alarm
- `cancelReminder(noteId: Long)` - Hủy alarm
- `rescheduleAllReminders()` - Lên lịch lại tất cả
- `canScheduleExactAlarms()` - Kiểm tra permission

### 4. Cập Nhật AddNoteActivity
**Modifications:**
- Tích hợp AlarmScheduler
- Schedule alarm khi set reminder
- Cancel alarm khi remove reminder
- Handle cả create và update note

### 5. Cập Nhật Database
**NoteDao.kt:**
- Thêm `getNotesWithRemindersSync()` method
- Hỗ trợ sync access cho background operations

### 6. AndroidManifest Updates
**Permissions đã thêm:**
- `POST_NOTIFICATIONS` - Hiển thị thông báo
- `SCHEDULE_EXACT_ALARM` - Lên lịch alarm chính xác
- `USE_EXACT_ALARM` - Sử dụng exact alarm
- `WAKE_LOCK` - Đánh thức device
- `RECEIVE_BOOT_COMPLETED` - Nhận boot event

**Receiver đã register:**
- `ReminderBroadcastReceiver` với actions:
  - `com.example.notediary.REMINDER`
  - `android.intent.action.BOOT_COMPLETED`

## Cách Sử Dụng

### 1. Đặt Reminder cho Note
1. Mở AddNoteActivity (tạo mới hoặc edit note)
2. Nhấn nút Reminder
3. Chọn ngày và giờ
4. Save note
5. ✅ Alarm được schedule tự động

### 2. Nhận Thông Báo
1. Khi đến giờ reminder:
2. 🔔 Thông báo xuất hiện với tiêu đề note
3. 📱 Nhấn thông báo để mở app và note
4. ✅ Note được mở trong AddNoteActivity

### 3. Test Chức Năng
**Sử dụng TestReminderActivity:**
1. Mở MainActivity
2. Nhấn menu (3 dots) → "Test Reminder"
3. Test các chức năng:
   - **Test Immediate Notification** - Hiển thị thông báo ngay
   - **Test Scheduled Reminder (1 min)** - Thông báo sau 1 phút
   - **Create Note with Reminder (2 min)** - Tạo note với reminder 2 phút

## Luồng Hoạt Động

### Khi Set Reminder:
```
User sets reminder → AddNoteActivity.setReminder() 
→ Save to database → AlarmScheduler.scheduleReminder() 
→ AlarmManager schedules exact alarm
```

### Khi Đến Giờ Reminder:
```
AlarmManager triggers → ReminderBroadcastReceiver.onReceive() 
→ Fetch note from database → NotificationService.showReminderNotification() 
→ User sees notification
```

### Khi Click Notification:
```
User clicks notification → MainActivity opens 
→ handleNotificationIntent() → Open specific note in AddNoteActivity
```

## Tính Năng Đặc Biệt

### 1. Auto-Reschedule After Reboot
- Khi device khởi động lại, tất cả reminders được schedule lại tự động
- Không mất reminder sau reboot

### 2. Smart Notification Content
- Hiển thị tiêu đề note
- Nếu note không có tiêu đề → "Untitled Note"
- BigTextStyle hiển thị preview nội dung

### 3. Exact Alarm Support
- Sử dụng `setExactAndAllowWhileIdle()` cho Android 6.0+
- Hoạt động ngay cả khi device ở chế độ Doze
- Hỗ trợ Android 12+ exact alarm permissions

### 4. Error Handling
- Kiểm tra note còn tồn tại trước khi hiển thị notification
- Không hiển thị notification cho note đã xóa/archive
- Log chi tiết để debug

## Testing

### Manual Testing:
1. Tạo note mới với reminder 1-2 phút
2. Đợi đến giờ reminder
3. Kiểm tra thông báo xuất hiện
4. Click thông báo để mở note

### Using TestReminderActivity:
1. Mở MainActivity → Menu → "Test Reminder"
2. Test từng chức năng một cách có hệ thống
3. Kiểm tra logs trong Logcat

## Troubleshooting

### Nếu không nhận được thông báo:
1. Kiểm tra notification permission trong Settings
2. Kiểm tra exact alarm permission (Android 12+)
3. Kiểm tra battery optimization settings
4. Xem logs trong Logcat với tag "AlarmScheduler" và "ReminderReceiver"

### Nếu notification không mở đúng note:
1. Kiểm tra intent extras trong notification
2. Kiểm tra handleNotificationIntent() trong MainActivity
3. Đảm bảo note ID được truyền đúng

## Kết Luận
Hệ thống reminder notification đã hoàn chỉnh và ready để sử dụng! 🎯

**Tính năng chính:**
- ✅ Thông báo đúng giờ với tiêu đề note
- ✅ Click để mở note
- ✅ Auto-reschedule sau reboot
- ✅ Hỗ trợ tất cả Android versions
- ✅ Error handling và logging
- ✅ Test activity để kiểm tra
