# SearchView + RecyclerView + Room Database - NoteDiary App

## Tổng quan
Đã tích hợp thành công **SearchView**, **RecyclerView** và **Room Database** để tạo ra một hệ thống quản lý ghi chú hoàn chỉnh với khả năng tìm kiếm, hiển thị danh sách và lưu trữ dữ liệu bền vững.

## Các tính năng đã triển khai

### 1. Room Database
**Chức năng**: Lưu trữ dữ liệu ghi chú cục bộ

#### Components:
- **Note Entity**: Model dữ liệu với các trường id, title, content, dates, category, favorite
- **NoteDao**: Interface định nghĩa các query operations
- **NoteDatabase**: Room database với TypeConverters cho Date
- **Converters**: Chuyển đổi Date thành timestamp và ngược lại

#### Sample Data:
- Welcome note với category "Welcome"
- Shopping list với category "Personal"  
- Meeting notes với category "Work"

### 2. SearchView
**Vị trí**: Phía trên RecyclerView
**Chức năng**: Tìm kiếm real-time trong title và content

#### Features:
- **Real-time Search**: Tìm kiếm ngay khi gõ
- **Query Hint**: "Search notes..." placeholder
- **Custom Background**: Border với corner radius
- **Search Logic**: Tìm trong cả title và content

### 3. RecyclerView với Dual Layout
**Chức năng**: Hiển thị danh sách ghi chú với 2 chế độ view

#### View Modes:
- **List View**: Layout dạng danh sách với thông tin đầy đủ
- **Grid View**: Layout dạng lưới 2 cột, compact hơn

#### Note Item Features:
- **Title & Content**: Hiển thị với ellipsize
- **Category Badge**: Label màu sắc cho category
- **Date**: Format "MMM dd, yyyy"
- **Favorite Button**: Toggle favorite status
- **Delete Button**: Xóa note
- **Click to View**: Tap để xem chi tiết

### 4. MVVM Architecture
**Pattern**: Model-View-ViewModel với Repository

#### Components:
- **NoteRepository**: Abstraction layer cho data access
- **NoteViewModel**: Business logic và state management
- **LiveData**: Reactive data binding
- **Coroutines**: Async operations

## Files đã tạo/chỉnh sửa

### Database Layer
- `data/Note.kt` - Entity model
- `data/NoteDao.kt` - Data access object
- `data/NoteDatabase.kt` - Room database
- `data/Converters.kt` - Type converters

### Repository & ViewModel
- `repository/NoteRepository.kt` - Data repository
- `viewmodel/NoteViewModel.kt` - ViewModel with LiveData

### UI Layer
- `adapter/NoteAdapter.kt` - RecyclerView adapter với dual layout
- `layout/item_note_list.xml` - List view item layout
- `layout/item_note_grid.xml` - Grid view item layout
- `layout/activity_main.xml` - Updated với SearchView và RecyclerView

### Resources
- `drawable/ic_favorite_*.xml` - Favorite icons
- `drawable/ic_delete.xml` - Delete icon
- `drawable/search_background.xml` - SearchView background
- `drawable/category_background.xml` - Category badge background
- `colors.xml` - Additional colors

### Dependencies
- `build.gradle.kts` - Room, RecyclerView, ViewModel, Coroutines

## Cách sử dụng

### Tìm kiếm Notes
1. **Tap** vào SearchView ở đầu màn hình
2. **Gõ** từ khóa cần tìm
3. Kết quả hiển thị **real-time** khi gõ
4. Tìm kiếm trong cả **title** và **content**

### Chuyển đổi View Mode
1. **Tap** nút switch ở toolbar (grid/list icon)
2. **Grid View**: 2 cột, compact layout
3. **List View**: 1 cột, detailed layout

### Tương tác với Notes
- **Tap note**: Xem chi tiết (hiện tại chỉ Toast)
- **Tap heart**: Toggle favorite status
- **Tap delete**: Xóa note
- **Empty state**: Hiển thị khi không có notes

## Database Schema

### Note Table
```sql
CREATE TABLE notes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    content TEXT NOT NULL,
    createdAt INTEGER NOT NULL,
    updatedAt INTEGER NOT NULL,
    category TEXT DEFAULT 'General',
    isFavorite INTEGER DEFAULT 0
);
```

### Key Queries
- `getAllNotes()`: Lấy tất cả notes, sắp xếp theo updatedAt
- `searchNotes(query)`: Tìm kiếm với LIKE pattern
- `getNotesByCategory(category)`: Lọc theo category
- `getFavoriteNotes()`: Chỉ lấy favorite notes

## Architecture Flow

### Data Flow
```
Database -> Repository -> ViewModel -> UI
```

### Search Flow
```
SearchView -> ViewModel.searchNotes() -> Repository.searchNotes() -> DAO.searchNotes() -> LiveData -> UI Update
```

### CRUD Operations
```
UI Action -> ViewModel -> Repository -> DAO -> Database
```

## Customization

### Thêm Note mới
```kotlin
noteViewModel.insertNote(
    title = "New Note",
    content = "Note content",
    category = "Personal"
)
```

### Custom Search Logic
```kotlin
@Query("SELECT * FROM notes WHERE title LIKE :query OR content LIKE :query OR category LIKE :query ORDER BY updatedAt DESC")
fun searchNotes(query: String): LiveData<List<Note>>
```

### Thêm Category mới
```kotlin
// Categories được tự động tạo khi insert note
val note = Note(
    title = "Title",
    content = "Content",
    category = "New Category" // Sẽ xuất hiện trong getAllCategories()
)
```

## Performance Optimizations

### Database
- **Indexing**: Primary key auto-generated
- **Type Converters**: Efficient Date <-> Long conversion
- **Background Operations**: Tất cả DB operations chạy trên IO thread

### RecyclerView
- **DiffUtil**: Efficient list updates
- **ViewHolder Pattern**: View recycling
- **ListAdapter**: Automatic diffing

### Search
- **Debouncing**: Có thể thêm để giảm queries
- **LIKE Optimization**: Sử dụng % wildcards
- **LiveData**: Automatic UI updates

## Lưu ý kỹ thuật

### Room Database
- **Migration**: Version 1, có thể upgrade sau
- **Type Safety**: Compile-time verification
- **Coroutines**: Suspend functions cho async ops

### MVVM Benefits
- **Separation of Concerns**: UI logic tách biệt
- **Testability**: ViewModel có thể test độc lập
- **Lifecycle Aware**: LiveData tự động cleanup

### Memory Management
- **LiveData**: Tự động unsubscribe khi lifecycle ends
- **ViewBinding**: Null-safe view references
- **Coroutines**: Structured concurrency

## Kết quả
✅ SearchView hoạt động real-time
✅ RecyclerView hiển thị notes với dual layout
✅ Room Database lưu trữ dữ liệu bền vững
✅ MVVM architecture clean và maintainable
✅ Sample data được tạo tự động
✅ Build và install thành công
✅ UI/UX responsive và smooth

## Mở rộng tương lai
- Thêm màn hình tạo/chỉnh sửa note
- Implement note categories management
- Thêm sort options (date, title, category)
- Export/import functionality
- Cloud sync với Firebase
- Rich text editing
- Image attachments
- Note sharing

Bây giờ ứng dụng có hệ thống quản lý ghi chú hoàn chỉnh với database, search và UI hiện đại!
