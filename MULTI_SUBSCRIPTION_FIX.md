# Fix Multi Note Subscription Issue in MainActivity

## Problem Description
When toggling favorites in MainActivity, multiple LiveData observers were being created without removing previous ones, leading to:
- Memory leaks
- Multiple subscription callbacks
- Inconsistent UI behavior
- Performance degradation

## Root Cause
The `filterFavoriteNotes()` and `filterNotesByCategory()` methods were calling `.observe()` on LiveData objects every time they were invoked, without removing previous observers.

```kotlin
// BEFORE (Problematic code)
private fun filterFavoriteNotes() {
    noteViewModel.getFavoriteNotes().observe(this) { notes ->
        // This creates a new observer every time, without removing the old one
        noteAdapter.submitList(filteredNotes)
    }
}
```

## Solution Implemented

### 1. Added Subscription Management Variables
```kotlin
// Keep track of current filter observer to avoid multiple subscriptions
private var currentFilterObserver: androidx.lifecycle.Observer<List<Note>>? = null
private var currentFilterLiveData: LiveData<List<Note>>? = null
private var currentFilterType: String = "All" // Track current filter type
```

### 2. Created Helper Method to Clear Observers
```kotlin
private fun clearCurrentFilterObserver() {
    currentFilterObserver?.let { observer ->
        currentFilterLiveData?.removeObserver(observer)
    }
    currentFilterObserver = null
    currentFilterLiveData = null
}
```

### 3. Updated Filter Methods with Proper Subscription Management
```kotlin
private fun filterFavoriteNotes() {
    // Remove any existing filter observer
    clearCurrentFilterObserver()
    
    // Update current filter type
    currentFilterType = "Favorites"
    
    // Filter by favorites with proper subscription management
    val liveData = noteViewModel.getFavoriteNotes()
    val observer = androidx.lifecycle.Observer<List<Note>> { notes ->
        // Filter logic here
        noteAdapter.submitList(filteredNotes)
    }
    
    // Store references and observe
    currentFilterLiveData = liveData
    currentFilterObserver = observer
    liveData.observe(this, observer)
}
```

### 4. Added Smart Search Handling
```kotlin
private fun handleSearch(query: String) {
    when (currentFilterType) {
        "All" -> {
            // Use the main search results observer for "All" filter
            noteViewModel.searchNotes(query)
        }
        "Favorites" -> {
            // Re-apply favorites filter which will handle search internally
            filterFavoriteNotes()
        }
        else -> {
            // Re-apply category filter which will handle search internally
            filterNotesByCategory(currentFilterType)
        }
    }
}
```

### 5. Added Cleanup in onDestroy()
```kotlin
override fun onDestroy() {
    super.onDestroy()
    // Clean up filter observer to prevent memory leaks
    clearCurrentFilterObserver()
}
```

## Benefits of the Fix

1. **No More Memory Leaks**: Observers are properly removed before creating new ones
2. **Single Subscription**: Only one observer is active at a time for filters
3. **Consistent Behavior**: UI updates are predictable and consistent
4. **Better Performance**: No redundant observer callbacks
5. **Proper State Management**: Current filter type is tracked and respected
6. **Search Integration**: Search works correctly with all filter types

## Files Modified
- `app/src/main/java/com/example/notediary/MainActivity.kt`

## Additional Improvements for Category Selection

### 6. Added Race Condition Prevention
```kotlin
private var isFilterChanging: Boolean = false // Flag to prevent search interference during filter changes
```

### 7. Enhanced Search Text Watcher
```kotlin
override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
    // Only handle search if we're not in the middle of changing filters
    if (!isFilterChanging) {
        handleSearch(s?.toString() ?: "")
    }
}
```

### 8. Improved Filter Methods with Synchronization
```kotlin
private fun filterNotesByCategory(category: String) {
    // Set flag to prevent search interference
    isFilterChanging = true

    // Remove any existing filter observer
    clearCurrentFilterObserver()

    // ... filter logic ...

    // Reset flag after filter change is complete
    isFilterChanging = false
}
```

### 9. Added Debug Logging
- Added comprehensive logging to track observer creation/removal
- Helps identify any remaining subscription issues
- Can be removed in production builds

### 10. Fixed Navigation Drawer Favorites
```kotlin
"nav_favorite" -> {
    // Show favorite notes
    setActiveFilter(null) // Clear all filter button states since favorites is not a filter button
    filterFavoriteNotes()
}
```

## Testing Recommendations
1. Toggle favorites multiple times in MainActivity
2. Switch between different category filters rapidly
3. Search while different filters are active
4. Navigate away and back to MainActivity
5. Monitor memory usage to confirm no leaks
6. **NEW**: Test rapid category switching to ensure no race conditions
7. **NEW**: Test search while switching categories
8. **NEW**: Check logcat for subscription debug messages

## How It Works Now
1. When a filter is applied, any existing filter observer is removed first
2. A new observer is created and stored with references
3. Search respects the current filter and re-applies it with the search query
4. When the activity is destroyed, all observers are cleaned up
5. Only one filter observer is active at any time
6. **NEW**: Race conditions between search and filter changes are prevented
7. **NEW**: Filter button states are properly managed for all navigation paths
