# TagNotesActivity - Trang hiển thị notes theo tag

## ✅ Đã sửa lỗi: Click vào tag trong TagsActivity

**Trước đây**: Click vào tag → Navigate về MainActivity (sai)
**Bây giờ**: Click vào tag → Mở TagNotesActivity hiển thị chỉ notes có tag đó (đúng)

## Layout Structure

### Toolbar
```
┌─────────────────────────────────────┐
│ [←] #work_tag        [⊞] [⋮]       │
│     5 notes                         │
└─────────────────────────────────────┘
```
- **Back button**: Quay về TagsActivity
- **Tag name**: Hiển thị với # prefix
- **Note count**: Số lượng notes có tag này
- **View toggle**: Chuyển đổi grid/list view
- **Menu**: Các tùy chọn khác

### Main Content

#### Khi có notes:
```
┌─────────────────────────────────────┐
│ ┌─────────────────────────────────┐ │
│ │ Note Title 1                    │ │
│ │ Content preview...              │ │
│ │ #work_tag                       │ │
│ └─────────────────────────────────┘ │
│ ┌─────────────────────────────────┐ │
│ │ Note Title 2                    │ │
│ │ Content preview...              │ │
│ │ #work_tag #project              │ │
│ └─────────────────────────────────┘ │
│                              [+]    │
└─────────────────────────────────────┘
```

#### Khi không có notes:
```
┌─────────────────────────────────────┐
│                                     │
│          [Note Icon]                │
│                                     │
│      "No notes with this tag"       │
│                                     │
│  "Create a note and add this tag    │
│       to see it here"               │
│                                     │
│                              [+]    │
└─────────────────────────────────────┘
```

## Tính năng chính

### 1. Hiển thị notes theo tag
- Chỉ hiển thị notes có tag được chọn
- Lọc ra notes đã bị xóa (isDeleted = false)
- Sử dụng LiveData để tự động cập nhật

### 2. View modes
- **List view**: Hiển thị dạng danh sách
- **Grid view**: Hiển thị dạng lưới 2 cột
- Toggle button để chuyển đổi

### 3. Navigation
- **From**: TagsActivity với tag ID và name
- **To**: AddNoteActivity (khi click note hoặc FAB)
- **Back**: Quay về TagsActivity

### 4. Empty State
- Icon: Note icon với alpha 0.3
- Title: "No notes with this tag"
- Subtitle: "Create a note and add this tag to see it here"

### 5. FAB (Create Note)
- Pre-select tag hiện tại khi tạo note mới
- Pass tag ID và name qua Intent extras

## Technical Implementation

### Data Flow
1. **Receive data**: Tag ID và name từ TagsActivity
2. **Load tag**: Query database để lấy thông tin tag
3. **Observe notes**: LiveData từ `tagViewModel.getNotesForTag(tagId)`
4. **Filter notes**: Loại bỏ notes đã xóa
5. **Update UI**: Hiển thị danh sách hoặc empty state

### Key Methods
- `loadTagData()`: Load thông tin tag từ database
- `updateTagInfo()`: Cập nhật UI với thông tin tag
- `observeNotes()`: Observe notes có tag này
- `updateEmptyState()`: Hiển thị/ẩn empty state
- `toggleViewLayout()`: Chuyển đổi grid/list view

### Intent Extras
- `EXTRA_TAG_ID`: Long - ID của tag
- `EXTRA_TAG_NAME`: String - Tên tag
- `preselected_tag_id`: Long - Pre-select tag khi tạo note
- `preselected_tag_name`: String - Tên tag pre-select

## Database Queries

### Sử dụng existing methods:
- `tagViewModel.getTagById(id)`: Lấy thông tin tag
- `tagViewModel.getNotesForTag(tagId)`: Lấy notes có tag
- `tagViewModel.getNoteCountForTagSync(tagId)`: Đếm số notes

### Query trong TagDao:
```sql
SELECT n.* FROM notes n
INNER JOIN note_tags nt ON n.id = nt.noteId
WHERE nt.tagId = :tagId AND n.isDeleted = 0
ORDER BY n.updatedAt DESC
```

## User Experience

### Navigation Flow:
1. MainActivity → Drawer → "Tags"
2. TagsActivity → Click tag
3. **TagNotesActivity** → Hiển thị notes của tag đó
4. Click note → AddNoteActivity (edit mode)
5. Click FAB → AddNoteActivity (create mode với tag pre-select)

### Benefits:
- ✅ Focused view: Chỉ hiển thị notes liên quan
- ✅ Consistent UI: Sử dụng NoteAdapter như các màn hình khác
- ✅ Easy creation: FAB pre-select tag hiện tại
- ✅ Proper navigation: Back về TagsActivity
- ✅ Real-time updates: LiveData tự động cập nhật

## Files Created/Updated:

### New Files:
- `activity_tag_notes.xml` - Layout
- `TagNotesActivity.kt` - Activity class

### Updated Files:
- `TagsActivity.kt` - Navigation to TagNotesActivity
- `TagViewModel.kt` - Added getTagById() and getNotesForTag()
- `AndroidManifest.xml` - Registered new activity

**Status**: ✅ Build successful, ready for testing!
