# Page Indicator Implementation Guide

## Tổng quan
Tôi đã tạo một page indicator giống như trong ảnh bạn cung cấp, sử dụng các ảnh có sẵn: `sc_img1`, `sc_img2`, `sc_img3`, `sc_bt1`, `sc_bt2`, `sc_bt3`.

## Các file đã tạo

### 1. Layout Files
- `activity_onboarding.xml` - Layout cơ bản với dots tĩnh
- `activity_onboarding_improved.xml` - Layout cải tiến với PageIndicatorView tùy chỉnh
- `fragment_onboarding.xml` - Layout cho từng trang onboarding

### 2. Drawable Resources
- `page_indicator_active.xml` - Dot màu xanh cho trang hiện tại
- `page_indicator_inactive.xml` - Dot màu xám cho trang không hoạt động
- `onboarding_button_background.xml` - Background cho button Next/Start

### 3. Activity Classes
- `OnboardingActivity.kt` - Activity chính cho onboarding
- `OnboardingDemoActivity.kt` - Activity demo để test
- `OnboardingFragment.kt` - Fragment cho từng trang

### 4. Custom View
- `PageIndicatorView.kt` - Custom view cho page indicator với animation mượt

### 5. Colors
Đã thêm vào `colors.xml`:
```xml
<color name="indicator_active">#4285F4</color>
<color name="indicator_inactive">#E0E0E0</color>
```

## Cách sử dụng

### 1. Sử dụng Layout cơ bản
```xml
<LinearLayout
    android:id="@+id/pageIndicator"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="center_horizontal"
    android:orientation="horizontal">

    <View
        android:id="@+id/dot1"
        android:layout_width="12dp"
        android:layout_height="12dp"
        android:background="@drawable/page_indicator_active" />
    <!-- Thêm các dots khác -->
</LinearLayout>
```

### 2. Sử dụng PageIndicatorView tùy chỉnh
```xml
<com.example.notediary.ui.PageIndicatorView
    android:id="@+id/pageIndicator"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="center_horizontal" />
```

### 3. Trong Activity
```kotlin
// Setup page indicator
pageIndicator.setPageCount(3)
pageIndicator.setCurrentPage(0)

// Update khi ViewPager thay đổi
viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
    override fun onPageSelected(position: Int) {
        pageIndicator.setCurrentPage(position)
    }
})
```

## Tính năng

### 1. OnboardingActivity
- Sử dụng ViewPager2 với 3 trang
- Page indicator với dots
- Button Next/Start tự động thay đổi
- Navigation đến MainActivity khi hoàn thành

### 2. PageIndicatorView
- Custom view vẽ dots bằng Canvas
- Animation mượt khi chuyển trang
- Có thể tùy chỉnh số lượng dots
- Responsive với màn hình khác nhau

### 3. Onboarding Content
- Trang 1: sc_img1 - "Organize notes easily"
- Trang 2: sc_img2 - "Organize notes easily" 
- Trang 3: sc_img3 - "Never lose a note"

## Test

### Cách 1: Sử dụng menu trong MainActivity
Tôi đã thêm menu item "Show Onboarding" vào MainActivity:
1. Chạy app bình thường
2. Trong MainActivity, nhấn menu (3 dots) ở góc trên bên phải
3. Chọn "Show Onboarding"
4. Page indicator sẽ hiển thị với 3 trang

### Cách 2: Thay đổi launcher activity
Trong `AndroidManifest.xml`, thay đổi intent-filter từ `SplashActivity` sang `OnboardingDemoActivity`:

```xml
<activity
    android:name=".OnboardingDemoActivity"
    android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>
```

### Cách 3: Từ code
```kotlin
startActivity(Intent(this, OnboardingDemoActivity::class.java))
```

## Tùy chỉnh

### Thay đổi màu sắc
Sửa trong `colors.xml`:
```xml
<color name="indicator_active">#YOUR_COLOR</color>
<color name="indicator_inactive">#YOUR_COLOR</color>
```

### Thay đổi kích thước dots
Trong `PageIndicatorView.kt`:
```kotlin
private var dotRadius = 6f * density  // Thay đổi giá trị này
private var dotSpacing = 24f * density // Khoảng cách giữa dots
```

### Thêm animation
PageIndicatorView đã hỗ trợ animation cơ bản. Có thể mở rộng thêm:
- Scale animation
- Color transition
- Slide animation

## Kết luận
Page indicator đã được implement hoàn chỉnh với 2 phiên bản:
1. **Cơ bản**: Sử dụng View với background drawable
2. **Nâng cao**: Custom PageIndicatorView với Canvas drawing

Cả hai đều hoạt động tốt và có thể tùy chỉnh dễ dàng theo yêu cầu thiết kế.
