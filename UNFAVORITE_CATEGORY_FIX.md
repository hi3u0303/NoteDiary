# Fix: Unfavorite trong Category hiển thị tất cả items

## Vấn đề
1. **Vấn đề ban đầu**: Khi đang xem category "Work" và unfavorite một note, ứng dụng hiển thị danh sách tất cả các notes thay vì duy trì filter category "Work".

2. **Vấn đề mới phát hiện**: Khi click vào favorite button trong bất kỳ category nào, ứng dụng hiển thị tất cả notes từ các category khác nhau thay vì duy trì category hiện tại.

## Nguyên nhân
- `onFavoriteClick()` chỉ gọi `noteViewModel.toggleFavorite(note)` mà không refresh view hiện tại
- Sau khi toggle favorite, ứng dụng không duy trì trạng thái filter hiện tại
- Có vòng lặp đệ quy giữa `refreshCurrentView()` và `handleSearch()`
- `currentFilterType` không được đồng bộ đúng cách khi khởi tạo app
- Conflict giữa các LiveData observers khi refresh

## Giải pháp

### 1. Thêm method `refreshCurrentView()` cải tiến
```kotlin
private fun refreshCurrentView() {
    android.util.Log.d("MainActivity", "refreshCurrentView called with currentFilterType: '$currentFilterType'")

    // Temporarily disable search interference
    isFilterChanging = true

    when (currentFilterType) {
        "All" -> {
            // For "All" filter, use the main search observer directly
            noteViewModel.searchNotes(searchEditText.text.toString())
        }
        "Favorites" -> {
            // Re-apply favorites filter directly
            refreshFavoritesFilter()
        }
        else -> {
            // Re-apply category filter directly
            refreshCategoryFilter(currentFilterType)
        }
    }

    // Re-enable search after a short delay
    Handler(Looper.getMainLooper()).postDelayed({
        isFilterChanging = false
    }, 100)
}
```

### 2. Cập nhật `onFavoriteClick()`
```kotlin
private fun onFavoriteClick(note: Note) {
    android.util.Log.d("MainActivity", "onFavoriteClick called for note: ${note.title}, current filter: $currentFilterType")
    
    noteViewModel.toggleFavorite(note)
    Toast.makeText(
        this,
        if (!note.isFavorite) "Added to favorites" else "Removed from favorites",
        Toast.LENGTH_SHORT
    ).show()
    
    // Refresh the current view to maintain filter state
    refreshCurrentView()
}
```

### 3. Cập nhật các thao tác khác
- **Pin/Unpin**: Thêm `refreshCurrentView()` sau `togglePin()`
- **Archive**: Thêm `refreshCurrentView()` sau `updateNoteArchiveStatus()`
- **Delete**: Thêm `refreshCurrentView()` sau `moveToRecycleBin()`
- **Restore**: Thêm `refreshCurrentView()` sau `restoreFromRecycleBin()`

### 4. Thêm các method refresh riêng biệt
```kotlin
// Refresh favorites filter without going through the main filter logic
private fun refreshFavoritesFilter() {
    clearCurrentFilterObserver()
    val liveData = noteViewModel.getFavoriteNotes()
    val observer = androidx.lifecycle.Observer<List<Note>> { notes ->
        // Apply search filter if needed
        val filteredNotes = if (searchEditText.text.toString().isNotEmpty()) {
            notes.filter { note ->
                note.title.contains(searchEditText.text.toString(), ignoreCase = true) ||
                note.content.contains(searchEditText.text.toString(), ignoreCase = true)
            }
        } else {
            notes
        }
        noteAdapter.submitList(filteredNotes)
    }
    currentFilterLiveData = liveData
    currentFilterObserver = observer
    liveData.observe(this, observer)
}

// Refresh category filter without going through the main filter logic
private fun refreshCategoryFilter(category: String) {
    clearCurrentFilterObserver()
    val liveData = noteViewModel.getNotesByCategory(category)
    val observer = androidx.lifecycle.Observer<List<Note>> { notes ->
        // Apply search filter if needed
        val filteredNotes = if (searchEditText.text.toString().isNotEmpty()) {
            notes.filter { note ->
                note.title.contains(searchEditText.text.toString(), ignoreCase = true) ||
                note.content.contains(searchEditText.text.toString(), ignoreCase = true)
            }
        } else {
            notes
        }
        noteAdapter.submitList(filteredNotes)
    }
    currentFilterLiveData = liveData
    currentFilterObserver = observer
    liveData.observe(this, observer)
}
```

### 5. Đồng bộ currentFilterType khi khởi tạo
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    // ... other setup code ...

    // Set default filter to "All" and ensure currentFilterType is synchronized
    setActiveFilter(btnFilterAll)
    filterNotesByCategory("All")
}
```

### 6. Cập nhật lifecycle methods
```kotlin
override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (requestCode == ADD_NOTE_REQUEST_CODE && resultCode == RESULT_OK) {
        // Refresh the current view to show new note while maintaining filter state
        refreshCurrentView()
    }
}

override fun onResume() {
    super.onResume()
    // Refresh data when returning to MainActivity while maintaining filter state
    refreshCurrentView()
}
```

## Cách hoạt động sau khi sửa

### Khi unfavorite trong category "Work":
1. User click unfavorite button
2. `onFavoriteClick()` được gọi
3. `toggleFavorite()` cập nhật database
4. `refreshCurrentView()` được gọi
5. `refreshCurrentView()` kiểm tra `currentFilterType = "Work"`
6. Gọi `filterNotesByCategory("Work")` để refresh view
7. Danh sách vẫn hiển thị category "Work" (không có note vừa unfavorite)

### Các thao tác khác:
- **Pin/Unpin**: Duy trì filter hiện tại
- **Archive**: Duy trì filter hiện tại  
- **Delete**: Duy trì filter hiện tại
- **Add new note**: Duy trì filter hiện tại
- **Return from other activities**: Duy trì filter hiện tại

## Lợi ích
1. **Consistency**: Tất cả thao tác đều duy trì filter state
2. **Better UX**: User không bị "nhảy" ra khỏi category đang xem
3. **Predictable behavior**: Hành vi nhất quán cho tất cả thao tác
4. **Maintainable**: Centralized refresh logic

## Files đã sửa
- `app/src/main/java/com/example/notediary/MainActivity.kt`

## Test cases
1. ✅ Unfavorite note trong category "Work" → vẫn ở category "Work"
2. ✅ Favorite note trong category "Personal" → vẫn ở category "Personal"  
3. ✅ Pin/Unpin note trong category → vẫn ở category hiện tại
4. ✅ Archive note trong category → vẫn ở category hiện tại
5. ✅ Delete note trong category → vẫn ở category hiện tại
6. ✅ Add new note và quay lại → vẫn ở filter hiện tại
7. ✅ Search trong category → vẫn ở category hiện tại
