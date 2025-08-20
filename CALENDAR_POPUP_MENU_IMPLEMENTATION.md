# Calendar Activity Popup Menu Implementation

## Overview
Đã thêm popup menu cho CalendarActivity với 3 chức năng chính:
1. **Thêm 5 notes ngẫu nhiên** vào các ngày khác nhau
2. **Xóa từng item** (note được chọn)
3. **Xóa tất cả item** (tất cả notes)

## Changes Made

### 1. Menu Resource (menu_calendar.xml)
```xml
<item
    android:id="@+id/action_add_random_notes"
    android:title="Add 5 Random Notes"
    android:icon="@drawable/ic_add"
    app:showAsAction="never" />

<item
    android:id="@+id/action_delete_selected"
    android:title="Delete Selected Note"
    android:icon="@drawable/ic_delete"
    app:showAsAction="never" />

<item
    android:id="@+id/action_delete_all"
    android:title="Delete All Notes"
    android:icon="@drawable/ic_delete"
    app:showAsAction="never" />
```

### 2. CalendarActivity Updates

#### A. New Imports
- `androidx.appcompat.widget.PopupMenu`
- `com.example.notediary.utils.RandomTestDataGenerator`
- `kotlinx.coroutines.launch`
- `kotlin.random.Random`

#### B. New Variables
```kotlin
private var selectedNote: Note? = null
```

#### C. Updated setupHeader()
```kotlin
btnMenu.setOnClickListener {
    showPopupMenu(it)
}
```

#### D. Updated setupRecyclerView()
```kotlin
onNoteLongClick = { note -> 
    selectedNote = note
    showPopupMenu(btnMenu)
}
```

### 3. New Methods

#### A. showPopupMenu()
- Hiển thị popup menu với các tùy chọn
- Ẩn/hiện menu items dựa trên context
- Xử lý click events cho từng menu item

#### B. addRandomNotes()
- Sử dụng `RandomTestDataGenerator.generateRandomTestNotes()`
- Tạo 5 notes với ngày ngẫu nhiên (trong khoảng -15 đến +15 ngày từ hiện tại)
- Hiển thị thông báo thành công/lỗi

#### C. deleteSelectedNote()
- Hiển thị dialog xác nhận trước khi xóa
- Chuyển note vào recycle bin thay vì xóa vĩnh viễn
- Reset selectedNote sau khi xóa

#### D. deleteAllNotes()
- Hiển thị dialog cảnh báo nghiêm trọng
- Chuyển tất cả notes vào recycle bin
- Hiển thị thông báo kết quả

## User Experience

### 1. Accessing Menu
- Click vào nút menu (3 dots) ở header
- Long press vào bất kỳ note nào trong danh sách

### 2. Menu Options
- **Today**: Chuyển về ngày hôm nay (existing feature)
- **Add 5 Random Notes**: Thêm 5 notes mẫu vào các ngày khác nhau
- **Delete Selected Note**: Chỉ hiện khi đã chọn note (via long press)
- **Delete All Notes**: Xóa tất cả notes (với dialog xác nhận)

### 3. Safety Features
- Confirmation dialogs cho tất cả delete operations
- Notes được chuyển vào recycle bin thay vì xóa vĩnh viễn
- Toast messages để thông báo kết quả operations
- Error handling với try-catch blocks

## Technical Details

### 1. Random Notes Generation
- Sử dụng existing `RandomTestDataGenerator`
- Random dates trong khoảng ±15 ngày từ hiện tại
- Đa dạng categories, priorities, và themes
- Realistic content cho từng category

### 2. Note Selection
- `selectedNote` variable để track note được chọn
- Long press trên note để select
- Menu item visibility dựa trên selection state

### 3. Delete Operations
- Sử dụng `noteViewModel.moveToRecycleBin()` thay vì permanent delete
- Batch operation cho delete all
- Proper error handling và user feedback

## Testing Checklist

- [ ] Menu button hiển thị popup menu
- [ ] Long press note để select và hiện menu
- [ ] Add random notes tạo 5 notes với dates khác nhau
- [ ] Delete selected note hoạt động với confirmation
- [ ] Delete all notes hoạt động với confirmation
- [ ] Error handling hiển thị toast messages
- [ ] Notes được restore từ recycle bin
- [ ] Calendar cập nhật sau khi thêm/xóa notes

## Future Enhancements

1. **Multi-select mode**: Cho phép chọn nhiều notes để xóa
2. **Export notes**: Xuất notes ra file
3. **Import notes**: Nhập notes từ file
4. **Bulk operations**: Copy, move, archive nhiều notes
5. **Custom date range**: Cho phép chọn khoảng thời gian cho random notes
