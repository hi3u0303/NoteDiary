# Fix Double Click Issue - CB_TAG Checkbox

## Vấn đề đã được sửa

### **Lỗi**: Click vào checkbox và click vào tag item đều gửi dữ liệu đến "Tag đã chọn"

**Triệu chứng**: 
- Khi user click vào checkbox `cb_tag` → tag được thêm vào "Tag đã chọn"
- Khi user click vào tag item (ngoài checkbox) → tag lại được thêm vào "Tag đã chọn" lần nữa
- Kết quả: Dữ liệu bị duplicate hoặc logic bị trigger 2 lần

## Nguyên nhân gốc rễ

### **Conflict giữa hai event listeners**

```kotlin
// TRƯỚC (SAI)
holder.itemView.setOnClickListener { 
    // Logic xử lý selection
    onTagSelectionChanged(tag, isSelected) // ← Gọi lần 1
}

holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
    // Logic xử lý selection  
    onTagSelectionChanged(tag, isChecked) // ← Gọi lần 2
}
```

**Vấn đề**: 
- Khi click vào checkbox → cả `itemView.onClick` và `checkBox.onCheckedChange` đều được trigger
- Khi click vào tag item → chỉ `itemView.onClick` được trigger
- Dẫn đến inconsistent behavior

## Giải pháp đã áp dụng

### 1. **Chỉ sử dụng itemView.setOnClickListener**

```kotlin
// SAU (ĐÚNG)
holder.itemView.setOnClickListener {
    if (!isCheckboxEnabled) {
        onMaxLimitReached?.invoke()
        return@setOnClickListener
    }
    
    val isSelected = !holder.checkBox.isChecked
    
    if (isSelected && !canSelectMoreTags()) {
        onMaxLimitReached?.invoke()
        return@setOnClickListener
    }

    holder.checkBox.isChecked = isSelected
    
    if (isSelected) {
        selectedTagIds.add(tag.id)
    } else {
        selectedTagIds.remove(tag.id)
    }

    onTagSelectionChanged(tag, isSelected) // ← Chỉ gọi 1 lần
}
```

### 2. **Vô hiệu hóa hoàn toàn checkbox click**

```kotlin
// Disable checkbox click to prevent double triggering
holder.checkBox.setOnCheckedChangeListener(null)
holder.checkBox.isClickable = false
holder.checkBox.isFocusable = false
```

### 3. **Cải thiện itemView state management**

```kotlin
holder.checkBox.isEnabled = isCheckboxEnabled
holder.itemView.isEnabled = isCheckboxEnabled
holder.itemView.isClickable = isCheckboxEnabled // ← Thêm dòng này
```

## Luồng hoạt động sau khi sửa

### **Khi user click vào bất kỳ đâu trong tag item:**

1. **Chỉ có `itemView.setOnClickListener` được trigger**
2. Kiểm tra `isCheckboxEnabled` → nếu disabled thì return sớm
3. Kiểm tra `canSelectMoreTags()` → nếu không thể chọn thêm thì return sớm  
4. Cập nhật `holder.checkBox.isChecked`
5. Cập nhật `selectedTagIds`
6. **Gọi `onTagSelectionChanged()` đúng 1 lần duy nhất**

### **Khi user click trực tiếp vào checkbox:**

1. **Checkbox không thể click được** vì `isClickable = false`
2. Click event được delegate lên `itemView`
3. Xử lý giống như click vào tag item
4. **Không có double triggering**

### **Khi checkbox bị disabled:**

1. `itemView.isClickable = false` → không thể click
2. `checkBox.isClickable = false` → không thể click trực tiếp
3. Visual feedback: `alpha = 0.5f` → mờ đi
4. **Hoàn toàn không có interaction nào**

## Kết quả

✅ **Không còn double click**: Mỗi lần tương tác chỉ gửi dữ liệu 1 lần duy nhất
✅ **Consistent behavior**: Click vào checkbox hay tag item đều có cùng kết quả  
✅ **Proper disabled state**: Khi disabled, hoàn toàn không thể tương tác
✅ **Clean event handling**: Chỉ có 1 event listener duy nhất
✅ **Better UX**: User có thể click vào bất kỳ đâu trong tag item để select/deselect

## So sánh trước và sau

| Trước | Sau |
|-------|-----|
| Click checkbox → 2 events | Click anywhere → 1 event |
| Click tag item → 1 event | Click anywhere → 1 event |
| Inconsistent behavior | Consistent behavior |
| Có thể double trigger | Không bao giờ double trigger |
| Checkbox có thể click riêng | Checkbox không thể click riêng |

## Technical Details

- **Event delegation**: Tất cả click events được delegate lên `itemView`
- **Single source of truth**: Chỉ có 1 nơi xử lý selection logic
- **Proper state management**: Checkbox state được control hoàn toàn bởi code
- **Accessibility**: Vẫn đảm bảo accessibility vì toàn bộ item clickable
