# Firebase Analytics Setup Guide - NoteDiary App

## Đã hoàn thành tích hợp Firebase Analytics

### 1. Cấu hình Gradle đã được thêm

#### Root build.gradle.kts
```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.google.services) apply false // ✅ Added
}
```

#### gradle/libs.versions.toml
```toml
[versions]
# Firebase
firebaseBom = "33.5.1"
# Google Services Gradle Plugin
googleServices = "4.4.2"

[libraries]
# Firebase BoM
firebase-bom = { group = "com.google.firebase", name = "firebase-bom", version.ref = "firebaseBom" }

[plugins]
# Google Services plugin
google-services = { id = "com.google.gms.google-services", version.ref = "googleServices" }
```

#### app/build.gradle.kts
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services) // ✅ Added
}

dependencies {
    // Firebase BoM (Bill of Materials)
    implementation(platform(libs.firebase.bom))
    // Firebase Analytics
    implementation("com.google.firebase:firebase-analytics-ktx")
    // ... existing dependencies
}
```

### 2. Analytics Utility Class đã tạo

**File:** `app/src/main/java/com/example/notediary/utils/AnalyticsUtil.kt`

Các tính năng chính:
- ✅ Screen view tracking
- ✅ App open events
- ✅ Note events (created, opened, favorited, deleted)
- ✅ Search events
- ✅ Feature usage tracking
- ✅ Category and tag events
- ✅ Export/backup events
- ✅ Settings changes
- ✅ Custom events with flexible parameters

### 3. Analytics đã được tích hợp vào Activities

#### NoteDiaryApp.kt
```kotlin
override fun onCreate() {
    super.onCreate()
    
    // Initialize Firebase Analytics
    com.example.notediary.utils.AnalyticsUtil.initialize(this)
    // ... existing code
}
```

#### MainActivity.kt
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    // ... existing code
    
    // Log app open event
    com.example.notediary.utils.AnalyticsUtil.logAppOpen()
    com.example.notediary.utils.AnalyticsUtil.logScreenView("Main", "MainActivity")
    
    // ... rest of setup
}
```

#### FavoriteActivity.kt
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    // ... existing code
    
    // Log screen view
    com.example.notediary.utils.AnalyticsUtil.logScreenView("Favorites", "FavoriteActivity")
    
    // ... rest of setup
}

private fun onNoteClick(note: Note) {
    // Log note opened event
    com.example.notediary.utils.AnalyticsUtil.logNoteOpened(note.id, note.isFavorite)
    // ... existing code
}

private fun onFavoriteClick(note: Note) {
    // ... existing code
    
    // Log favorite action
    com.example.notediary.utils.AnalyticsUtil.logNoteFavorited(note.id, !note.isFavorite)
    
    // ... rest of method
}
```

## Bước tiếp theo: Tạo Firebase Project

### 1. Tạo Firebase Project
1. Truy cập [Firebase Console](https://console.firebase.google.com/)
2. Click "Add project" hoặc "Create a project"
3. Nhập tên project: `NoteDiary` (hoặc tên bạn muốn)
4. Chọn có/không Google Analytics (khuyến nghị: có)
5. Chọn Google Analytics account (nếu có)

### 2. Thêm Android App
1. Trong Firebase project, click "Add app" → Android icon
2. **Package name:** `com.example.notediary` (quan trọng: phải đúng)
3. **App nickname:** NoteDiary (tùy chọn)
4. **Debug signing certificate SHA-1:** (tùy chọn, có thể thêm sau)

### 3. Tải google-services.json
1. Sau khi tạo app, Firebase sẽ cho tải file `google-services.json`
2. **Đặt file này vào:** `notediary/app/google-services.json`
3. **Quan trọng:** File phải ở đúng thư mục `app/`, không phải `app/src/`

### 4. Cấu trúc thư mục đúng
```
notediary/
├── app/
│   ├── google-services.json  ← Đặt file ở đây
│   ├── build.gradle.kts
│   └── src/
│       └── main/
│           └── java/
└── build.gradle.kts
```

## Testing Firebase Analytics

### 1. Enable Debug Mode
Chạy lệnh sau để bật debug mode:
```bash
adb shell setprop debug.firebase.analytics.app com.example.notediary
```

### 2. Xem Events Realtime
1. Trong Firebase Console → Analytics → DebugView
2. Chọn device đang test
3. Mở app và thực hiện các hành động
4. Xem events xuất hiện realtime

### 3. Các Events đã được tích hợp
- `app_open` - Khi mở app
- `screen_view` - Khi chuyển màn hình
- `note_opened` - Khi mở note
- `note_favorited` - Khi favorite/unfavorite note
- Và nhiều events khác...

### 4. Disable Debug Mode (khi không cần)
```bash
adb shell setprop debug.firebase.analytics.app .none.
```

## Thêm Analytics vào Activities khác

### Ví dụ cho AddNoteActivity:
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    // Log screen view
    AnalyticsUtil.logScreenView("AddNote", "AddNoteActivity")
    
    // Log note creation when saving
    if (isNewNote) {
        AnalyticsUtil.logNoteCreated("text") // or "drawing", "audio", etc.
    }
}
```

### Ví dụ cho Search:
```kotlin
private fun performSearch(query: String) {
    // ... search logic
    val resultCount = searchResults.size
    AnalyticsUtil.logSearch(query, resultCount)
}
```

## Lưu ý quan trọng

1. **google-services.json:** File này chứa thông tin nhạy cảm, không commit vào Git public
2. **Package name:** Phải khớp chính xác với applicationId trong build.gradle
3. **Debug vs Release:** Analytics hoạt động khác nhau giữa debug và release build
4. **Data delay:** Analytics data có thể mất 24h để xuất hiện trong reports (không phải DebugView)

## Troubleshooting

### Lỗi "google-services.json not found"
- Kiểm tra file đặt đúng vị trí: `app/google-services.json`
- Sync project sau khi thêm file

### Lỗi "No matching client found"
- Package name trong google-services.json phải khớp với applicationId
- Tạo lại app trong Firebase với đúng package name

### Events không xuất hiện
- Kiểm tra debug mode đã bật chưa
- Kiểm tra internet connection
- Xem logcat có lỗi Firebase không

## Kết quả mong đợi

Sau khi hoàn thành setup:
- ✅ App build thành công
- ✅ Firebase Analytics khởi tạo không lỗi
- ✅ Events xuất hiện trong DebugView
- ✅ Screen views được track tự động
- ✅ User actions được log chi tiết
