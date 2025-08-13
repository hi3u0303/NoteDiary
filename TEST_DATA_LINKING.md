# Test Case - Data Linking TagNotesActivity

## Test Scenario: Verify data linking between MainActivity and TagNotesActivity

### Prerequisites:
- App đã được build và install
- Database có ít nhất 1 tag và 1 note với tag đó

### Test Steps:

## 1. Test Basic Data Display
```
Step 1: Mở MainActivity
Step 2: Tạo note mới với title "Test Note 1"
Step 3: Add tag "work" vào note
Step 4: Save note
Step 5: Mở drawer → Click "Tags"
Step 6: Click vào tag "work"

Expected Result:
✅ TagNotesActivity mở ra
✅ Toolbar hiển thị "#work" và "1 note"
✅ RecyclerView hiển thị "Test Note 1"
✅ Note content preview hiển thị đúng
✅ Tag "#work" hiển thị trong note item
```

## 2. Test Real-time Data Sync
```
Step 1: Từ TagNotesActivity, click vào "Test Note 1"
Step 2: Edit note → Add thêm tag "project"
Step 3: Save và back về TagNotesActivity

Expected Result:
✅ Note vẫn hiển thị trong danh sách
✅ Note item hiển thị cả 2 tags: "#work #project"
✅ Note count vẫn là "1 note"
```

## 3. Test Tag Removal
```
Step 1: Từ TagNotesActivity, click vào note
Step 2: Edit note → Remove tag "work"
Step 3: Save và back về TagNotesActivity

Expected Result:
✅ Note biến mất khỏi danh sách
✅ Empty state hiển thị: "No notes with this tag"
✅ Note count hiển thị "No notes"
```

## 4. Test Note Creation with Pre-selected Tag
```
Step 1: Trong TagNotesActivity (empty state)
Step 2: Click FAB (+)
Step 3: Verify tag "work" đã được pre-select
Step 4: Nhập title "Test Note 2"
Step 5: Save note

Expected Result:
✅ AddNoteActivity mở với tag "work" đã được chọn
✅ Sau khi save, back về TagNotesActivity
✅ "Test Note 2" xuất hiện trong danh sách
✅ Note count cập nhật thành "1 note"
```

## 5. Test Multiple Notes
```
Step 1: Tạo thêm 2 notes nữa với tag "work"
Step 2: Back về TagNotesActivity

Expected Result:
✅ Hiển thị 3 notes trong danh sách
✅ Note count hiển thị "3 notes"
✅ Notes sắp xếp theo thời gian cập nhật (mới nhất trên đầu)
```

## 6. Test View Toggle
```
Step 1: Trong TagNotesActivity với 3 notes
Step 2: Click view toggle button (grid icon)
Step 3: Click lại để chuyển về list view

Expected Result:
✅ Grid view: Notes hiển thị 2 cột
✅ List view: Notes hiển thị 1 cột
✅ Data không bị mất khi chuyển view
✅ Button icon thay đổi đúng
```

## 7. Test Navigation Flow
```
Step 1: MainActivity → Drawer → Tags → TagsActivity
Step 2: Click tag → TagNotesActivity
Step 3: Click note → AddNoteActivity (edit mode)
Step 4: Back → TagNotesActivity
Step 5: Back → TagsActivity
Step 6: Back → MainActivity

Expected Result:
✅ Navigation flow mượt mà
✅ Data consistent qua tất cả màn hình
✅ Back button hoạt động đúng
✅ Không có crash hoặc data loss
```

## 8. Test Edge Cases

### 8.1 Empty Tag
```
Step 1: Tạo tag mới "empty_tag" (không có notes)
Step 2: Navigate đến TagNotesActivity cho tag này

Expected Result:
✅ Empty state hiển thị đúng
✅ "No notes with this tag" message
✅ FAB vẫn hoạt động để tạo note mới
```

### 8.2 Deleted Notes
```
Step 1: Có note với tag "work"
Step 2: Delete note từ MainActivity
Step 3: Navigate đến TagNotesActivity cho tag "work"

Expected Result:
✅ Deleted note không hiển thị
✅ Note count không tính deleted notes
✅ Empty state nếu tất cả notes đã bị xóa
```

### 8.3 Large Dataset
```
Step 1: Tạo 20+ notes với cùng tag
Step 2: Navigate đến TagNotesActivity

Expected Result:
✅ RecyclerView scroll mượt mà
✅ Performance tốt
✅ Memory usage hợp lý
✅ All notes hiển thị đúng
```

## Debug Information

### Logs để check:
```
adb logcat | grep TagNotesActivity
```

### Expected logs:
```
D/TagNotesActivity: Loading tag data - ID: 1, Name: work
D/TagNotesActivity: Starting to observe notes for tag: work (ID: 1)
D/TagNotesActivity: Received 3 notes for tag work
D/TagNotesActivity: After filtering: 3 notes
```

### Database queries để verify:
```sql
-- Check notes with specific tag
SELECT n.*, t.name as tag_name 
FROM notes n 
INNER JOIN note_tags nt ON n.id = nt.noteId 
INNER JOIN tags t ON nt.tagId = t.id 
WHERE t.name = 'work' AND n.isDeleted = 0;

-- Check tag note count
SELECT t.name, COUNT(n.id) as note_count
FROM tags t
LEFT JOIN note_tags nt ON t.id = nt.tagId
LEFT JOIN notes n ON nt.noteId = n.id AND n.isDeleted = 0
WHERE t.name = 'work'
GROUP BY t.id, t.name;
```

## Success Criteria

### ✅ All tests pass means:
1. **Data consistency**: Same data across all screens
2. **Real-time sync**: Changes reflect immediately
3. **Proper filtering**: Only relevant notes shown
4. **Smooth navigation**: No crashes or data loss
5. **Performance**: Fast loading and smooth scrolling
6. **UI responsiveness**: All interactions work correctly

### 🚨 Red flags to watch for:
- Notes not appearing/disappearing when expected
- Wrong note counts
- Crashes during navigation
- Memory leaks
- Slow performance with large datasets
- UI not updating after data changes

**Status**: Ready for testing! 🚀
