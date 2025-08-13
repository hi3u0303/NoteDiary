# Data Linking - TagNotesActivity với MainActivity

## ✅ Liên kết dữ liệu đã được triển khai hoàn chỉnh

### Cách dữ liệu được liên kết:

## 1. Database Structure
```
┌─────────────┐    ┌─────────────┐    ┌─────────────┐
│    Notes    │    │  note_tags  │    │    Tags     │
├─────────────┤    ├─────────────┤    ├─────────────┤
│ id (PK)     │◄──►│ noteId (FK) │◄──►│ id (PK)     │
│ title       │    │ tagId (FK)  │    │ name        │
│ content     │    └─────────────┘    │ color       │
│ isDeleted   │                       └─────────────┘
│ ...         │
└─────────────┘
```

## 2. Data Flow trong TagNotesActivity

### Step 1: Nhận dữ liệu từ TagsActivity
```kotlin
// TagsActivity gửi:
intent.putExtra(TagNotesActivity.EXTRA_TAG_ID, tag.id)
intent.putExtra(TagNotesActivity.EXTRA_TAG_NAME, tag.name)

// TagNotesActivity nhận:
val tagId = intent.getLongExtra(EXTRA_TAG_ID, -1L)
val tagName = intent.getStringExtra(EXTRA_TAG_NAME)
```

### Step 2: Load tag từ database
```kotlin
val tag = tagViewModel.getTagById(tagId)
currentTag = tag
```

### Step 3: Observe notes có tag đó
```kotlin
tagViewModel.getNotesForTag(tag.id).observe(this) { notes ->
    val filteredNotes = notes.filter { !it.isDeleted }
    noteAdapter.submitList(filteredNotes)
    updateEmptyState(filteredNotes.isEmpty())
    updateNoteCount(filteredNotes.size)
}
```

## 3. SQL Query được sử dụng

### Trong TagDao.getNotesForTag():
```sql
SELECT n.* FROM notes n
INNER JOIN note_tags nt ON n.id = nt.noteId
WHERE nt.tagId = :tagId AND n.isDeleted = 0
ORDER BY n.updatedAt DESC
```

### Giải thích:
- **JOIN**: Kết nối bảng notes với note_tags
- **WHERE**: Lọc notes có tagId cụ thể và chưa bị xóa
- **ORDER BY**: Sắp xếp theo thời gian cập nhật mới nhất

## 4. Real-time Data Sync

### LiveData Observer:
- **Automatic updates**: Khi có thay đổi trong database → UI tự động cập nhật
- **Lifecycle aware**: Chỉ update khi Activity đang active
- **Memory efficient**: Tự động cleanup khi Activity destroyed

### Các trường hợp tự động cập nhật:
1. **Thêm tag vào note** → Note xuất hiện trong danh sách
2. **Xóa tag khỏi note** → Note biến mất khỏi danh sách  
3. **Xóa note** → Note biến mất (filter isDeleted = false)
4. **Sửa note** → Note cập nhật nội dung
5. **Khôi phục note** → Note xuất hiện lại

## 5. Shared Data với MainActivity

### Cùng sử dụng:
- **NoteViewModel**: Quản lý notes data
- **TagViewModel**: Quản lý tags data
- **NoteAdapter**: Hiển thị notes (cùng logic)
- **Database**: Cùng Room database instance

### Consistency:
- **Single source of truth**: Database là nguồn dữ liệu duy nhất
- **Shared ViewModels**: Cùng logic xử lý dữ liệu
- **LiveData**: Đảm bảo sync real-time

## 6. User Actions & Data Updates

### Trong TagNotesActivity:
```
User Action                 → Database Change        → UI Update
─────────────────────────────────────────────────────────────────
Click note → Edit           → Update note           → Note updated
Click FAB → Create note     → Insert note + tag     → Note added
Delete note                 → Set isDeleted = true  → Note removed
Add tag to note            → Insert note_tag        → Note appears
Remove tag from note       → Delete note_tag        → Note disappears
```

### Trong MainActivity:
```
User Action                 → Database Change        → TagNotesActivity
─────────────────────────────────────────────────────────────────
Edit note tags             → Update note_tags       → Auto refresh
Delete note                → Set isDeleted = true   → Auto refresh
Create note with tag       → Insert note + tag      → Auto refresh
```

## 7. Error Handling & Fallbacks

### Robust data loading:
```kotlin
try {
    val tag = tagViewModel.getTagById(tagId)
    if (tag != null) {
        currentTag = tag
        observeNotes() // Primary path
    } else {
        observeNotesWithFallback(tagId) // Fallback path
    }
} catch (e: Exception) {
    observeNotesWithFallback(tagId) // Error fallback
}
```

## 8. Performance Optimizations

### Efficient queries:
- **Indexed joins**: note_tags table có index trên noteId và tagId
- **Filtered results**: Chỉ load notes chưa xóa
- **Lazy loading**: Chỉ load khi cần thiết

### Memory management:
- **ListAdapter**: Efficient RecyclerView updates với DiffUtil
- **ViewHolder pattern**: Reuse views
- **Lifecycle aware**: Auto cleanup observers

## 9. Testing Data Flow

### Để test liên kết dữ liệu:
1. **Tạo note với tag** trong MainActivity
2. **Mở TagsActivity** → Click tag
3. **Verify**: Note xuất hiện trong TagNotesActivity
4. **Edit note** → Remove tag
5. **Verify**: Note biến mất khỏi TagNotesActivity
6. **Add tag lại** → Note xuất hiện trở lại

### Debug logs:
```
D/TagNotesActivity: Loading tag data - ID: 1, Name: work
D/TagNotesActivity: Starting to observe notes for tag: work (ID: 1)
D/TagNotesActivity: Received 5 notes for tag work
D/TagNotesActivity: After filtering: 5 notes
```

## ✅ Kết luận

**TagNotesActivity đã được liên kết hoàn chỉnh với MainActivity:**

- ✅ **Shared database**: Cùng Room database instance
- ✅ **Real-time sync**: LiveData observers tự động cập nhật
- ✅ **Consistent UI**: Sử dụng cùng NoteAdapter
- ✅ **Proper filtering**: Chỉ hiển thị notes có tag cụ thể
- ✅ **Error handling**: Fallback mechanisms
- ✅ **Performance**: Optimized queries và memory usage

**Dữ liệu sẽ tự động sync giữa các màn hình!**
