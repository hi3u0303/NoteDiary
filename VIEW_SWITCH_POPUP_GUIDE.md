# View Switch & Popup Menu - NoteDiary App

## Tổng quan
Đã tích hợp thành công **nút Switch chuyển đổi view** và **Popup Menu** ở góc trên bên phải của toolbar, tạo ra giao diện điều khiển hiện đại và tiện lợi.

## Các tính năng đã triển khai

### 1. View Switch Button
**Vị trí**: Góc trên bên phải toolbar (bên trái popup menu)
**Chức năng**: Chuyển đổi giữa Grid View và List View

#### Tính năng:
- **Toggle Mode**: Chuyển đổi giữa 2 chế độ xem
- **Visual Feedback**: Icon thay đổi theo mode hiện tại
- **Toast Notification**: Thông báo khi chuyển đổi
- **State Management**: Lưu trạng thái view mode

#### Icons:
- 🔲 **Grid View** - `ic_view_grid.xml`
- 📋 **List View** - `ic_view_list.xml`

### 2. Popup Menu Button
**Vị trí**: Góc trên bên phải toolbar (ngoài cùng)
**Chức năng**: Hiển thị menu với các tùy chọn bổ sung

#### Menu Items:
- 🔍 **Search** - Tìm kiếm
- 🔽 **Filter** - Lọc dữ liệu
- 📊 **Sort** - Sắp xếp
- 🔄 **Refresh** - Làm mới
- ⚙️ **Settings** - Cài đặt

#### Tính năng:
- **PopupMenu**: Sử dụng Android PopupMenu
- **Icon Support**: Mỗi item có icon riêng
- **Click Handling**: Toast feedback cho mỗi action
- **Material Design**: Tuân thủ chuẩn Material Design

## Files đã tạo/chỉnh sửa

### Layout Files
- `activity_main.xml` - Custom toolbar với LinearLayout chứa switch và popup buttons

### Menu Files
- `popup_menu.xml` - Menu cho popup với 5 items

### Drawable Resources
**View Switch Icons:**
- `ic_view_grid.xml` - Icon grid view
- `ic_view_list.xml` - Icon list view

**Popup Menu Icons:**
- `ic_more_vert.xml` - Icon 3 chấm dọc
- `ic_search.xml` - Icon tìm kiếm
- `ic_filter.xml` - Icon lọc
- `ic_sort.xml` - Icon sắp xếp
- `ic_sync.xml` - Icon refresh

### String Resources
- `strings.xml` - Thêm content descriptions

### Code Files
- `MainActivity.kt` - Logic xử lý switch và popup menu

## Cách sử dụng

### View Switch Button
1. **Tap** vào icon grid/list ở góc trên bên phải
2. Icon sẽ thay đổi để phản ánh mode hiện tại
3. Hiển thị Toast thông báo mode đã chuyển
4. State được lưu trong biến `isGridView`

### Popup Menu
1. **Tap** vào icon 3 chấm dọc (⋮) ở góc trên bên phải
2. Menu popup hiện ra với 5 options
3. **Tap** vào bất kỳ item nào để thực hiện action
4. Hiển thị Toast xác nhận action

## Implementation Details

### Custom Toolbar Layout
```xml
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="horizontal"
    android:gravity="center_vertical">

    <!-- Title -->
    <TextView ... />
    
    <!-- View Switch Button -->
    <ImageButton android:id="@+id/btn_view_switch" ... />
    
    <!-- Popup Menu Button -->
    <ImageButton android:id="@+id/btn_popup_menu" ... />

</LinearLayout>
```

### View Switch Logic
```kotlin
private fun toggleViewMode() {
    isGridView = !isGridView
    
    if (isGridView) {
        btnViewSwitch.setImageResource(R.drawable.ic_view_grid)
        Toast.makeText(this, "Switched to Grid View", Toast.LENGTH_SHORT).show()
    } else {
        btnViewSwitch.setImageResource(R.drawable.ic_view_list)
        Toast.makeText(this, "Switched to List View", Toast.LENGTH_SHORT).show()
    }
}
```

### Popup Menu Logic
```kotlin
private fun showPopupMenu(view: View) {
    val popup = PopupMenu(this, view)
    popup.menuInflater.inflate(R.menu.popup_menu, popup.menu)
    
    popup.setOnMenuItemClickListener { item ->
        when (item.itemId) {
            R.id.menu_search -> { /* Handle search */ }
            R.id.menu_filter -> { /* Handle filter */ }
            // ... other cases
        }
    }
    
    popup.show()
}
```

## Customization

### Thêm menu items mới
Chỉnh sửa `popup_menu.xml`:
```xml
<item
    android:id="@+id/menu_new_item"
    android:icon="@drawable/ic_new_icon"
    android:title="New Item" />
```

### Thay đổi view switch behavior
```kotlin
private fun toggleViewMode() {
    isGridView = !isGridView
    
    // Update RecyclerView layout manager
    if (isGridView) {
        recyclerView.layoutManager = GridLayoutManager(this, 2)
    } else {
        recyclerView.layoutManager = LinearLayoutManager(this)
    }
    
    // Update adapter if needed
    adapter.setViewType(if (isGridView) GRID_VIEW else LIST_VIEW)
}
```

### Tích hợp với RecyclerView thực tế
```kotlin
class NotesAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var viewType = GRID_VIEW
    
    fun setViewType(type: Int) {
        viewType = type
        notifyDataSetChanged()
    }
    
    override fun getItemViewType(position: Int): Int {
        return viewType
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            GRID_VIEW -> GridViewHolder(...)
            LIST_VIEW -> ListViewHolder(...)
            else -> throw IllegalArgumentException("Unknown view type")
        }
    }
}
```

## Lưu ý kỹ thuật

### Toolbar Customization
- Sử dụng LinearLayout bên trong Toolbar để custom layout
- Title được đẩy sang trái bởi drawer toggle
- Buttons được align về bên phải với margins phù hợp

### State Management
- `isGridView` boolean để track view mode hiện tại
- Icon được update real-time khi toggle
- Có thể mở rộng để lưu state vào SharedPreferences

### Material Design Compliance
- Sử dụng `selectableItemBackgroundBorderless` cho ripple effect
- Icons tuân thủ 24dp standard size
- Colors sử dụng theme attributes

### Performance
- PopupMenu được tạo on-demand
- Vector drawables cho scalability
- Efficient click handling

## Kết quả
✅ View Switch hoạt động mượt mà
✅ Popup Menu hiển thị đúng vị trí
✅ UI/UX nhất quán với Material Design
✅ Icons đẹp và rõ ràng
✅ Build và install thành công
✅ Tích hợp hoàn hảo với Drawer Navigation

## Mở rộng tương lai
- Tích hợp với RecyclerView thực tế
- Lưu view preference vào SharedPreferences
- Thêm animation cho view transitions
- Implement search functionality
- Thêm filter và sort options thực tế

Bây giờ toolbar có đầy đủ controls cần thiết cho một ứng dụng note-taking hiện đại!
