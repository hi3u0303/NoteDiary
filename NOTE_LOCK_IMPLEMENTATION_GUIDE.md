# Note Lock Implementation Guide

## Tổng quan
Đã implement thành công chức năng khóa note riêng lẻ bằng PIN 4 số cho ứng dụng NoteDiary. Mỗi note có thể được bảo vệ bằng PIN riêng biệt.

## Các thành phần đã tạo

### 1. Database Schema Updates

**Note Entity Enhancement:**
- Thêm trường `isLocked: Boolean = false` - trạng thái khóa của note
- Thêm trường `lockPin: String? = null` - PIN đã hash của note
- Database version tăng từ 10 lên 11
- Migration script `MIGRATION_10_11` để thêm các trường mới

### 2. NoteLockManager.kt
**Đường dẫn:** `app/src/main/java/com/example/notediary/utils/NoteLockManager.kt`

**Chức năng:**
- `isNoteLocked(note)`: Kiểm tra note có bị khóa không
- `setNotePin(note, pin)`: Thiết lập PIN cho note
- `removeNotePin(note)`: Xóa PIN khỏi note
- `verifyNotePin(note, pin)`: Xác thực PIN của note
- `changeNotePin(note, currentPin, newPin)`: Thay đổi PIN của note
- `isValidPin(pin)`: Validate format PIN

### 3. NotePinDialog Class
**Đường dẫn:** `app/src/main/java/com/example/notediary/utils/NoteLockManager.kt` (trong cùng file)

**Chức năng:**
- Dialog với keypad số để nhập PIN
- Hỗ trợ 4 chế độ: SET_PIN, CONFIRM_PIN, VERIFY_PIN, CHANGE_PIN
- Hiển thị dots để thể hiện số ký tự đã nhập
- Xử lý lỗi và hiển thị thông báo

**Layout:** `app/src/main/res/layout/dialog_note_pin.xml`
- Keypad 3x4 với các nút số 0-9
- Nút Cancel và Delete
- 4 dots hiển thị trạng thái nhập PIN
- Error message area

### 4. AddNoteActivity Integration

**Chức năng mới:**
- `handleNoteLock()`: Xử lý click vào option_lock
- `showLockedNoteOptions()`: Hiển thị options cho note đã khóa
- `showSetNotePinDialog()`: Dialog thiết lập PIN mới
- `showConfirmNotePinDialog()`: Dialog xác nhận PIN
- `showUnlockNoteDialog()`: Dialog mở khóa note
- `showChangeNotePinDialog()`: Dialog thay đổi PIN

**Logic:**
- Chỉ cho phép khóa note đã được lưu
- Hỗ trợ unlock, change PIN cho note đã khóa
- Cập nhật note trong database sau khi thay đổi

### 5. MainActivity Integration

**Chức năng mới:**
- `onNoteClick()`: Kiểm tra note có bị khóa trước khi mở
- `showNotePinDialog()`: Hiển thị dialog nhập PIN để mở note
- `openNoteForEditing()`: Mở note để chỉnh sửa

**Logic:**
- Khi click vào note bị khóa → hiển thị dialog nhập PIN
- PIN đúng → mở note để chỉnh sửa
- PIN sai → hiển thị lỗi và cho phép thử lại

## Cách sử dụng

### Khóa note:
1. Mở note trong AddNoteActivity
2. Nhấn nút "More" (3 dots)
3. Chọn "Lock" từ popup menu
4. Nhập PIN 4 số
5. Xác nhận PIN
6. Note được khóa thành công

### Mở note bị khóa:
1. Từ MainActivity, click vào note bị khóa
2. Dialog nhập PIN xuất hiện
3. Nhập PIN 4 số đúng
4. Note được mở để chỉnh sửa

### Mở khóa note:
1. Mở note bị khóa (nhập PIN)
2. Nhấn nút "More" → "Lock"
3. Chọn "Unlock Note"
4. Nhập PIN hiện tại
5. Note được mở khóa

### Thay đổi PIN:
1. Mở note bị khóa (nhập PIN)
2. Nhấn nút "More" → "Lock"
3. Chọn "Change PIN"
4. Nhập PIN hiện tại
5. Nhập PIN mới
6. Xác nhận PIN mới

## Tính năng bảo mật

### PIN Hashing:
- Sử dụng SHA-256 để hash PIN trước khi lưu
- Không lưu trữ PIN dạng plain text trong database

### Validation:
- PIN phải đúng 4 số
- Kiểm tra format trước khi xử lý

### User Experience:
- Visual feedback với dots
- Error messages rõ ràng
- Smooth transitions giữa các dialog

## Cấu trúc Database

**Trường mới trong bảng notes:**
```sql
ALTER TABLE notes ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0
ALTER TABLE notes ADD COLUMN lockPin TEXT
```

**Ý nghĩa:**
- `isLocked`: 0 = không khóa, 1 = đã khóa
- `lockPin`: NULL = không có PIN, String = PIN đã hash

## Testing

### Test Cases cần kiểm tra:
1. **Set PIN**: Thiết lập PIN cho note mới
2. **Verify PIN**: Mở note bị khóa với PIN đúng/sai
3. **Change PIN**: Thay đổi PIN thành công
4. **Remove PIN**: Mở khóa note thành công
5. **Database Migration**: Kiểm tra migration từ v10 lên v11
6. **UI Flow**: Tất cả dialogs hoạt động mượt mà
7. **Error Handling**: Xử lý lỗi khi PIN sai

### Lưu ý khi test:
- Test với notes có và không có PIN
- Kiểm tra database migration trên device cũ
- Test performance với nhiều notes bị khóa
- Kiểm tra memory leaks với dialogs

## Files đã tạo/chỉnh sửa

### Tạo mới:
- `utils/NoteLockManager.kt` - Logic quản lý note lock
- `layout/dialog_note_pin.xml` - Layout dialog nhập PIN
- `NOTE_LOCK_IMPLEMENTATION_GUIDE.md` - Hướng dẫn này

### Chỉnh sửa:
- `data/Note.kt` - Thêm trường isLocked, lockPin
- `data/NoteDatabase.kt` - Version 11, migration script
- `AddNoteActivity.kt` - Logic khóa note trong popup options
- `MainActivity.kt` - Logic kiểm tra PIN khi mở note
- `values/strings.xml` - Thêm strings cho note lock
- `values/colors.xml` - Thêm màu text_color_secondary

## Cải tiến tương lai có thể thêm:
1. Bulk lock/unlock multiple notes
2. Master PIN để mở tất cả notes
3. Biometric authentication cho note lock
4. Auto-lock notes sau thời gian nhất định
5. Note lock history/audit log
6. Export/import locked notes với encryption
7. Different lock types (pattern, password)
8. Lock categories thay vì từng note riêng lẻ
