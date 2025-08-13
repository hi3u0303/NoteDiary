# TagNotesActivity - Menu Features

## ✅ Đã thêm 2 chức năng cho btn_menu:

### 1. 🔍 Tìm kiếm (Search)
### 2. 🗑️ Chuyển tới thùng rác (Recycle Bin)

---

## 🔍 Search Functionality

### UI Components:
```
┌─────────────────────────────────────┐
│ [←] #work_tag        [⊞] [⋮]       │ ← Toolbar
│     5 notes                         │
├─────────────────────────────────────┤
│ [🔍] Search notes...        [✕]    │ ← Search bar (ẩn/hiện)
├─────────────────────────────────────┤
│ ┌─────────────────────────────────┐ │
│ │ Filtered Note 1                 │ │ ← Filtered results
│ │ Content matching search...      │ │
│ └─────────────────────────────────┘ │
└─────────────────────────────────────┘
```

### Features:
- **Toggle search**: Click menu → Search để hiện/ẩn search bar
- **Real-time search**: Tìm kiếm ngay khi gõ
- **Search scope**: Tìm trong title và content của notes
- **Case insensitive**: Không phân biệt hoa thường
- **Clear search**: Button X để xóa và ẩn search
- **Keyboard support**: Enter để search, Back để ẩn

### Search Logic:
```kotlin
private fun filterNotes() {
    if (currentSearchQuery.isEmpty()) {
        // Show all notes
        noteAdapter.submitList(allNotes)
    } else {
        // Filter notes by search query
        val filteredNotes = allNotes.filter { note ->
            note.title.contains(currentSearchQuery, ignoreCase = true) ||
            note.content.contains(currentSearchQuery, ignoreCase = true)
        }
        noteAdapter.submitList(filteredNotes)
    }
}
```

### User Experience:
1. **Activate search**: Menu → Search
2. **Search bar appears**: Focus tự động, keyboard hiện
3. **Type to search**: Kết quả filter real-time
4. **Clear search**: Click X hoặc back button
5. **Search persists**: Giữ search khi rotate màn hình

---

## 🗑️ Recycle Bin Navigation

### Functionality:
- **Direct navigation**: Click menu → Recycle Bin
- **Opens RecycleBinActivity**: Hiển thị notes đã xóa
- **Independent activity**: Không ảnh hưởng đến TagNotesActivity

### Navigation Flow:
```
TagNotesActivity → Menu → Recycle Bin → RecycleBinActivity
                                    ↓
                              [Back] ← TagNotesActivity
```

### Implementation:
```kotlin
private fun navigateToRecycleBin() {
    val intent = Intent(this, RecycleBinActivity::class.java)
    startActivity(intent)
}
```

---

## 📱 Menu Implementation

### Menu Resource (menu_tag_notes.xml):
```xml
<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item
        android:id="@+id/action_search"
        android:title="Search"
        android:icon="@drawable/ic_search" />
    
    <item
        android:id="@+id/action_recycle_bin"
        android:title="Recycle Bin"
        android:icon="@drawable/ic_delete" />
</menu>
```

### Menu Handler:
```kotlin
private fun showMenuOptions(view: View) {
    val popup = PopupMenu(this, view)
    popup.menuInflater.inflate(R.menu.menu_tag_notes, popup.menu)
    
    popup.setOnMenuItemClickListener { item ->
        when (item.itemId) {
            R.id.action_search -> {
                toggleSearch()
                true
            }
            R.id.action_recycle_bin -> {
                navigateToRecycleBin()
                true
            }
            else -> false
        }
    }
    
    popup.show()
}
```

---

## 🎯 User Interaction Flow

### Search Flow:
```
1. Click menu button (⋮)
2. Select "Search"
3. Search bar slides down
4. Type search query
5. Results filter in real-time
6. Click X or Back to clear
```

### Recycle Bin Flow:
```
1. Click menu button (⋮)
2. Select "Recycle Bin"
3. Navigate to RecycleBinActivity
4. View deleted notes
5. Back to TagNotesActivity
```

---

## 🔧 Technical Details

### State Management:
```kotlin
private var allNotes = listOf<Note>()           // All notes for this tag
private var isSearchVisible = false             // Search bar visibility
private var currentSearchQuery = ""             // Current search text
```

### Search Bar Layout:
- **Container**: LinearLayout với elevation
- **EditText**: Search input với hint và icon
- **Clear button**: ImageButton để xóa search
- **Visibility**: GONE by default, VISIBLE khi search

### Keyboard Management:
- **Show**: InputMethodManager.showSoftInput()
- **Hide**: InputMethodManager.hideSoftInputFromWindow()
- **Auto focus**: requestFocus() khi hiện search

### Back Button Handling:
```kotlin
override fun onBackPressed() {
    if (isSearchVisible) {
        hideSearch()  // Hide search first
    } else {
        super.onBackPressed()  // Normal back behavior
    }
}
```

---

## 🧪 Testing Scenarios

### Search Testing:
1. **Basic search**: Type "work" → Filter notes containing "work"
2. **Case insensitive**: Type "WORK" → Same results as "work"
3. **Content search**: Search text in note content
4. **Empty search**: Clear search → Show all notes
5. **No results**: Search non-existent text → Empty state
6. **Real-time**: Results update as you type

### Navigation Testing:
1. **Menu access**: Click ⋮ → Menu appears
2. **Search toggle**: Click Search → Search bar appears
3. **Recycle bin**: Click Recycle Bin → Navigate to RecycleBinActivity
4. **Back navigation**: Back from RecycleBinActivity → Return to TagNotesActivity

### Edge Cases:
1. **Rotate device**: Search state persists
2. **Long search query**: UI handles gracefully
3. **Special characters**: Search works with symbols
4. **Empty tag**: Search works even with no notes

---

## ✅ Features Summary

### ✅ Implemented:
- **Search functionality** với real-time filtering
- **Recycle Bin navigation** đến RecycleBinActivity
- **PopupMenu** với 2 options
- **Keyboard management** cho search
- **State management** cho search visibility
- **Back button handling** cho search
- **Responsive UI** với smooth animations

### 🎯 User Benefits:
- **Quick search**: Tìm notes nhanh chóng trong tag
- **Easy access**: Menu dễ sử dụng
- **Consistent UX**: Giống với các màn hình khác
- **Efficient workflow**: Không cần quay về MainActivity

**Status**: ✅ Build successful, ready for testing! 🚀
