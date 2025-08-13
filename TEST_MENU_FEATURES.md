# Test Cases - TagNotesActivity Menu Features

## Test Scenarios cho Search và Recycle Bin functionality

---

## 🔍 Test Search Functionality

### Test 1: Basic Search
```
Prerequisites: TagNotesActivity với 3+ notes có tag "work"

Steps:
1. Click menu button (⋮)
2. Select "Search"
3. Type "project" trong search box
4. Verify results

Expected:
✅ Search bar xuất hiện với animation
✅ Keyboard tự động hiện
✅ Notes chứa "project" được filter
✅ Notes không chứa "project" bị ẩn
✅ Note count không thay đổi (vẫn hiển thị tổng số)
```

### Test 2: Real-time Search
```
Steps:
1. Activate search (từ Test 1)
2. Type "w" → "wo" → "wor" → "work"
3. Observe results after each character

Expected:
✅ Results update ngay khi gõ từng ký tự
✅ Không có lag hoặc delay
✅ UI smooth, không flicker
✅ Empty state hiện khi không có kết quả
```

### Test 3: Case Insensitive Search
```
Steps:
1. Activate search
2. Type "WORK" (uppercase)
3. Type "Work" (mixed case)
4. Type "work" (lowercase)

Expected:
✅ Tất cả đều cho cùng kết quả
✅ Search không phân biệt hoa thường
✅ Results consistent across all cases
```

### Test 4: Content Search
```
Prerequisites: Note với title "Meeting" và content "Discuss project timeline"

Steps:
1. Activate search
2. Type "timeline"
3. Verify note appears in results

Expected:
✅ Note "Meeting" xuất hiện trong kết quả
✅ Search hoạt động với content, không chỉ title
✅ Highlighting hoặc indication rõ ràng
```

### Test 5: Clear Search
```
Steps:
1. Activate search với query "work"
2. Click clear button (X)
3. Verify behavior

Expected:
✅ Search text cleared
✅ Search bar ẩn đi
✅ Keyboard ẩn
✅ All notes hiển thị lại
✅ Focus trở về normal state
```

### Test 6: Back Button with Search
```
Steps:
1. Activate search
2. Type some query
3. Press back button (hardware hoặc software)

Expected:
✅ Search ẩn đi (không exit activity)
✅ Search query cleared
✅ All notes hiển thị lại
✅ Press back again → Exit activity
```

### Test 7: Empty Search Results
```
Steps:
1. Activate search
2. Type "xyz123nonexistent"
3. Verify empty state

Expected:
✅ Empty state hiển thị
✅ Message appropriate: "No notes found"
✅ Search bar vẫn visible
✅ Can clear search để return to all notes
```

---

## 🗑️ Test Recycle Bin Navigation

### Test 8: Basic Navigation
```
Steps:
1. Click menu button (⋮)
2. Select "Recycle Bin"
3. Verify navigation

Expected:
✅ RecycleBinActivity opens
✅ TagNotesActivity vẫn trong back stack
✅ Navigation smooth, không crash
✅ Menu closes after selection
```

### Test 9: Return Navigation
```
Steps:
1. Navigate to Recycle Bin (từ Test 8)
2. Press back button trong RecycleBinActivity
3. Verify return behavior

Expected:
✅ Return về TagNotesActivity
✅ TagNotesActivity state preserved
✅ Notes vẫn hiển thị đúng
✅ Tag info vẫn correct
```

### Test 10: Data Independence
```
Steps:
1. Note current notes trong TagNotesActivity
2. Navigate to Recycle Bin
3. Restore một note từ Recycle Bin
4. Return về TagNotesActivity

Expected:
✅ TagNotesActivity tự động refresh
✅ Restored note xuất hiện nếu có tag phù hợp
✅ Data sync between activities
✅ No manual refresh needed
```

---

## 📱 Test Menu Interaction

### Test 11: Menu Display
```
Steps:
1. Click menu button (⋮)
2. Observe menu appearance

Expected:
✅ PopupMenu xuất hiện
✅ 2 items: "Search" và "Recycle Bin"
✅ Icons hiển thị đúng
✅ Text clear và readable
✅ Menu positioned correctly
```

### Test 12: Menu Dismiss
```
Steps:
1. Open menu
2. Click outside menu area
3. Verify menu closes

Expected:
✅ Menu dismisses
✅ No action triggered
✅ UI returns to normal state
```

### Test 13: Multiple Menu Interactions
```
Steps:
1. Open menu → Select Search → Use search
2. Open menu again → Select Recycle Bin
3. Return và repeat

Expected:
✅ Menu hoạt động consistent
✅ Previous actions không affect menu
✅ All options vẫn available
✅ No state conflicts
```

---

## 🔄 Test State Management

### Test 14: Search State Persistence
```
Steps:
1. Activate search với query "work"
2. Rotate device
3. Verify search state

Expected:
✅ Search bar vẫn visible
✅ Search query preserved
✅ Filtered results maintained
✅ UI layout adapts correctly
```

### Test 15: Activity Lifecycle
```
Steps:
1. Activate search
2. Press home button
3. Return to app
4. Verify state

Expected:
✅ Search state preserved
✅ Results vẫn filtered
✅ No data loss
✅ UI consistent
```

---

## ⚡ Test Performance

### Test 16: Large Dataset Search
```
Prerequisites: Tag với 50+ notes

Steps:
1. Activate search
2. Type common word
3. Observe performance

Expected:
✅ Search responsive (< 100ms)
✅ No UI lag
✅ Smooth scrolling
✅ Memory usage reasonable
```

### Test 17: Rapid Search Input
```
Steps:
1. Activate search
2. Type rapidly: "abcdefghijklmnop"
3. Delete rapidly
4. Repeat several times

Expected:
✅ No crashes
✅ UI remains responsive
✅ Results update correctly
✅ No memory leaks
```

---

## 🚨 Test Edge Cases

### Test 18: Special Characters
```
Steps:
1. Create note với title "Meeting @#$%"
2. Search for "@#$%"
3. Verify results

Expected:
✅ Special characters search correctly
✅ No crashes hoặc errors
✅ Results accurate
```

### Test 19: Very Long Search Query
```
Steps:
1. Type very long search query (100+ characters)
2. Verify behavior

Expected:
✅ UI handles gracefully
✅ EditText scrolls horizontally
✅ Performance remains good
✅ Clear button still works
```

### Test 20: Network/Database Issues
```
Simulation: Disconnect database hoặc cause delay

Steps:
1. Activate search during database issue
2. Verify error handling

Expected:
✅ No crashes
✅ Graceful error handling
✅ User feedback appropriate
✅ Recovery when database available
```

---

## ✅ Success Criteria

### Search Functionality:
- ✅ Real-time filtering works
- ✅ Case insensitive search
- ✅ Content và title search
- ✅ Smooth UI interactions
- ✅ Proper state management
- ✅ Keyboard handling correct

### Recycle Bin Navigation:
- ✅ Navigation works correctly
- ✅ Data independence maintained
- ✅ Back navigation proper
- ✅ No crashes hoặc errors

### Menu System:
- ✅ PopupMenu displays correctly
- ✅ All options functional
- ✅ Proper dismiss behavior
- ✅ Consistent interactions

### Performance:
- ✅ Responsive search (< 100ms)
- ✅ Smooth animations
- ✅ No memory leaks
- ✅ Handles large datasets

**Status**: Ready for comprehensive testing! 🧪✅
