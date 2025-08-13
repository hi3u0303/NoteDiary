# 🔧 Hướng Dẫn Debug Reminder Không Hoạt Động

## 🎯 Vấn Đề Hiện Tại
- ✅ Test notification hoạt động (immediate notification)
- ❌ Reminder thực tế không hoạt động (scheduled alarm)

## 🔍 Các Bước Debug Từng Bước

### Bước 1: Kiểm tra Permissions
1. Mở app → Menu → "Debug Notification"
2. Nhấn "Check Permissions"
3. Đảm bảo tất cả permissions được grant:
   - ✅ Notification Permission
   - ✅ Exact Alarm Permission

### Bước 2: Test Alarm System
1. Mở app → Menu → "Debug Alarm"
2. Nhấn "1. Check Existing Reminders" → Xem có reminders nào trong DB
3. Nhấn "3. Test Alarm Direct (5 sec)" → Test alarm ngắn
4. Nhấn "4. Test Broadcast Receiver" → Test receiver trực tiếp

### Bước 3: Test Real Reminder Flow
1. Mở app → Tạo note mới
2. Set reminder 1-2 phút từ bây giờ
3. Save note
4. Kiểm tra logs:
   ```bash
   adb logcat | grep -E "(AddNote|AlarmScheduler|ReminderReceiver)"
   ```

### Bước 4: Kiểm tra Device Settings

#### A. Battery Optimization (Quan trọng nhất!)
```
Settings → Battery → Battery Optimization
→ Find "Note Diary" → Select "Don't optimize"
```

#### B. Notification Settings
```
Settings → Apps → Note Diary → Notifications
→ Ensure "Allow notifications" is ON
→ Check "Note Reminders" channel is enabled
```

#### C. Exact Alarm Permission (Android 12+)
```
Settings → Apps → Special app access → Alarms & reminders
→ Find "Note Diary" → Enable
```

## 🚨 Các Vấn Đề Có Thể Gặp

### 1. Alarm Được Schedule Nhưng Không Trigger
**Nguyên nhân:** Battery optimization hoặc Doze mode
**Giải pháp:**
- Tắt battery optimization cho app
- Sử dụng `setExactAndAllowWhileIdle()` (đã implement)

### 2. Alarm Trigger Nhưng Không Có Notification
**Nguyên nhân:** Notification permission hoặc channel bị disable
**Giải pháp:**
- Check notification permissions
- Recreate notification channel

### 3. Note Không Tồn Tại Khi Alarm Trigger
**Nguyên nhân:** Timing issue khi save note
**Giải pháp:**
- Đã fix bằng cách thêm delay và get note từ database

### 4. Broadcast Receiver Không Nhận Intent
**Nguyên nhân:** Receiver không được register đúng
**Giải pháp:**
- Check AndroidManifest registration
- Test receiver trực tiếp

## 🔧 Debug Commands

### Kiểm tra Scheduled Alarms
```bash
adb shell dumpsys alarm | grep "com.example.notediary"
```

### Kiểm tra Logs Real-time
```bash
adb logcat -c && adb logcat | grep -E "(AlarmScheduler|ReminderReceiver|NotificationService|AddNote)"
```

### Kiểm tra Notification Channels
```bash
adb shell cmd notification list_channels com.example.notediary
```

### Force Trigger Alarm (for testing)
```bash
adb shell am broadcast -a com.example.notediary.REMINDER --el note_id 1
```

## 📋 Test Checklist

### Test 1: Debug Notification
- [ ] Mở Debug Notification Activity
- [ ] Check permissions → All green?
- [ ] Show test notification → Appears immediately?

### Test 2: Debug Alarm
- [ ] Mở Debug Alarm Activity  
- [ ] Check existing reminders → Any in database?
- [ ] Test alarm direct (5 sec) → Notification after 5 seconds?
- [ ] Test broadcast receiver → Notification appears?

### Test 3: Real Reminder
- [ ] Create new note with 1-minute reminder
- [ ] Save note
- [ ] Check logs for "Alarm scheduled successfully"
- [ ] Wait 1 minute → Notification appears?

### Test 4: Device Settings
- [ ] Battery optimization disabled?
- [ ] Notification permission granted?
- [ ] Exact alarm permission granted?
- [ ] Do Not Disturb mode off?

## 🎯 Expected Log Flow

### When Setting Reminder:
```
AddNote: ✅ Alarm scheduled for saved note: [Note Title]
AlarmScheduler: Attempting to schedule reminder for note [ID]
AlarmScheduler: ✅ Reminder scheduled successfully for note [ID] at [Time]
```

### When Alarm Triggers:
```
ReminderReceiver: Received broadcast: com.example.notediary.REMINDER
ReminderReceiver: Processing reminder for note ID: [ID]
ReminderReceiver: Showing notification for note: [Title]
NotificationService: ✅ Notification shown successfully with ID: [ID]
```

## 🚀 Quick Fix Commands

### If alarm not triggering:
```bash
# Check if alarm is scheduled
adb shell dumpsys alarm | grep notediary

# Force trigger for testing
adb shell am broadcast -a com.example.notediary.REMINDER --el note_id [NOTE_ID]
```

### If notification not showing:
```bash
# Check notification settings
adb shell cmd notification list_channels com.example.notediary

# Test notification directly
adb shell cmd notification post -S bigtext -t "Test" "Tag" "Test notification"
```

## 🎯 Kết Luận

Với debug tools đã tạo, bạn có thể:
1. **Isolate vấn đề** - Test từng component riêng biệt
2. **Check permissions** - Đảm bảo tất cả permissions OK
3. **Monitor logs** - Theo dõi flow hoàn chỉnh
4. **Test end-to-end** - Từ create note đến nhận notification

**Hãy chạy debug tools theo thứ tự và báo kết quả để tôi có thể fix chính xác vấn đề!**
