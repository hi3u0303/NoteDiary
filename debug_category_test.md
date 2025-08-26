# Debug Category Test

## Vấn đề hiện tại:
Khi add note và chọn 1 category gợi ý nhưng không lưu db category đó và không hiển thị ra ngoài main

## Các thay đổi đã thực hiện:

### 1. Sửa showCategorySelectionDialog() (icon dialog)
- Thay `setCategoryTag()` bằng `ensureCategoryExistsAndSet()`
- Đảm bảo category được lưu vào database

### 2. Sửa showCategorySelectionDialog(categories) (list dialog)  
- Thay `setCategoryWithBackground()` bằng `ensureCategoryExistsAndSet()`
- Đảm bảo category được kiểm tra và tạo nếu cần

### 3. Tạo method mới:
- `ensureCategoryExistsAndSet()` - Kiểm tra category tồn tại, nếu không thì tạo
- `createCategoryAndSet()` - Tạo category mới và set UI

## Test Steps:
1. Mở AddNoteActivity
2. Click vào category button
3. Chọn một category gợi ý (ví dụ: Finance, Health)
4. Kiểm tra:
   - Category có được lưu vào database không?
   - Category có hiển thị trong MainActivity không?
   - Active category có được set đúng không?

## Expected Behavior:
- Category được tạo trong database với isActive = true
- MainActivity tự động chuyển filter sang category đó
- Category button xuất hiện trong MainActivity
- UI đồng bộ giữa AddNoteActivity và MainActivity

## Debug Points:
- Kiểm tra CategoryViewModel.insertCategory() có được gọi không
- Kiểm tra activeCategory observer trong MainActivity có trigger không
- Kiểm tra updateCategoryButtons() có được gọi không
