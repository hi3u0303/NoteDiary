# Onboarding First-Time User Implementation

## Tổng quan
Đã sửa đổi app để onboarding chỉ hiển thị sau màn splash và chỉ khi lần đầu sử dụng app.

## Thay đổi thực hiện

### 1. SplashActivity.kt
**Thêm logic kiểm tra first-time user:**

```kotlin
// Thêm imports
import android.content.Context
import android.content.SharedPreferences

// Thêm companion object
companion object {
    const val PREF_NAME = "app_preferences"
    const val KEY_FIRST_TIME = "is_first_time"
}

// Thêm SharedPreferences
private lateinit var sharedPreferences: SharedPreferences

// Sửa logic trong onCreate
private fun checkFirstTimeUser() {
    val isFirstTime = sharedPreferences.getBoolean(KEY_FIRST_TIME, true)
    
    if (isFirstTime) {
        // First time user - show onboarding
        val intent = Intent(this, OnboardingActivity::class.java)
        startActivity(intent)
    } else {
        // Returning user - go directly to main activity
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
    }
    
    finish()
}
```

### 2. OnboardingActivity.kt
**Sửa layout và thêm logic lưu trạng thái hoàn thành onboarding:**

```kotlin
// Thêm imports
import android.content.Context
import android.content.SharedPreferences

// Thêm companion object
companion object {
    const val PREF_NAME = "app_preferences"
    const val KEY_FIRST_TIME = "is_first_time"
}

// Thêm SharedPreferences
private lateinit var sharedPreferences: SharedPreferences

// Sử dụng layout có PageIndicatorView
setContentView(R.layout.activity_onboarding_improved)

// Khởi tạo trong onCreate
sharedPreferences = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

// Sửa setupActionButton để lưu trạng thái
private fun setupActionButton() {
    actionButton.setOnClickListener {
        val currentPosition = viewPager.currentItem
        if (currentPosition < onboardingData.size - 1) {
            viewPager.currentItem = currentPosition + 1
        } else {
            // Mark onboarding as completed
            sharedPreferences.edit()
                .putBoolean(KEY_FIRST_TIME, false)
                .apply()
            
            // Navigate to main activity
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
}

// Thêm ImageView cho bottom images
private lateinit var bottomImage: ImageView

// Cập nhật initViews
bottomImage = findViewById(R.id.bottomImage)

// Cập nhật ảnh trong updateActionButton
private fun updateActionButton(position: Int) {
    if (position == onboardingData.size - 1) {
        actionButton.text = "Start"
    } else {
        actionButton.text = "Next"
    }

    // Update bottom image based on current position
    val bottomImageRes = when (position) {
        0 -> R.drawable.sc_bt1
        1 -> R.drawable.sc_bt2
        2 -> R.drawable.sc_bt3
        else -> R.drawable.sc_bt1
    }
    bottomImage.setImageResource(bottomImageRes)
}
```

## Flow hoạt động

### Lần đầu sử dụng app:
1. **SplashActivity** hiển thị 3 giây
2. Kiểm tra `is_first_time = true` (default)
3. Chuyển đến **OnboardingActivity**
4. User xem onboarding và nhấn "Start"
5. Lưu `is_first_time = false`
6. Chuyển đến **MainActivity**

### Lần sử dụng tiếp theo:
1. **SplashActivity** hiển thị 3 giây
2. Kiểm tra `is_first_time = false`
3. Chuyển trực tiếp đến **MainActivity**

## Tính năng

### ✅ Đã hoàn thành:
- [x] Onboarding chỉ hiển thị sau splash screen
- [x] Onboarding chỉ hiển thị lần đầu sử dụng app
- [x] Lưu trạng thái hoàn thành onboarding
- [x] Flow navigation chính xác
- [x] Build thành công
- [x] Thêm menu để reset first-time status (cho testing)
- [x] Tích hợp hoàn chỉnh với SharedPreferences
- [x] Sửa lỗi ClassCastException (sử dụng đúng layout)
- [x] Thêm ảnh sc_bt1, sc_bt2, sc_bt3 ngay bên trên button
- [x] Sửa Custom Page Indicator: di chuyển xuống dưới button, nhỏ hơn
- [x] Loại bỏ text onboarding và phóng to ảnh sc_img1, sc_img2, sc_img3
- [x] Tái cấu trúc layout: sc_img làm background, sc_bt đè lên 1/2
- [x] Tạo 3-layer system: bg_onboard → sc_img → sc_bt + button
- [x] Sử dụng sc_onboard làm background + ViewPager cho sc_img & sc_bt
- [x] Chuyển sang sử dụng bg_onboard1/2/3.png làm background thật

### 🔧 Cách test:

#### Test lần đầu:
1. Uninstall app (nếu đã cài)
2. Install app mới
3. Mở app → Splash → Onboarding → MainActivity

#### Test lần thứ hai:
1. Đóng app
2. Mở lại app → Splash → MainActivity (bỏ qua onboarding)

#### Reset để test lại:
**Cách 1: Sử dụng menu trong app**
1. Mở app → MainActivity
2. Nhấn menu (3 dots) ở góc trên bên phải
3. Chọn "Reset First Time (Test)"
4. Restart app → sẽ thấy onboarding lại

**Cách 2: Uninstall và install lại app**

**Cách 3: Clear app data trong Settings**

## Troubleshooting

### ❌ Lỗi ClassCastException
**Vấn đề:** `LinearLayout cannot be cast to PageIndicatorView`

**Nguyên nhân:** OnboardingActivity sử dụng layout `activity_onboarding.xml` có LinearLayout làm pageIndicator, nhưng code expect PageIndicatorView.

**Giải pháp:** Thay đổi layout thành `activity_onboarding_improved.xml`:
```kotlin
setContentView(R.layout.activity_onboarding_improved)
```

### ✅ Layout files:
- `activity_onboarding.xml` - Sử dụng LinearLayout với dots tĩnh
- `activity_onboarding_improved.xml` - Sử dụng PageIndicatorView custom + bottom images

## Thêm Bottom Images

### activity_onboarding_improved.xml
```xml
<!-- Bottom Image (sc_bt1, sc_bt2, sc_bt3) -->
<ImageView
    android:id="@+id/bottomImage"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="center_horizontal"
    android:layout_marginBottom="16dp"
    android:src="@drawable/sc_bt1"
    android:adjustViewBounds="true"
    android:scaleType="centerInside" />
```

### Drawable resources:
- `sc_bt1.png` - Ảnh cho trang 1 (Organize notes easily)
- `sc_bt2.png` - Ảnh cho trang 2 (Categorize and search)
- `sc_bt3.png` - Ảnh cho trang 3 (Never lose a note)

## Sửa Custom Page Indicator

### Layout Changes (activity_onboarding_improved.xml):
```xml
<!-- Di chuyển Page Indicator xuống dưới button -->
<!-- Action Button -->
<Button
    android:id="@+id/actionButton"
    android:layout_width="match_parent"
    android:layout_height="56dp"
    android:layout_marginBottom="16dp"
    android:background="@drawable/onboarding_button_background"
    android:text="Next"
    android:textColor="@android:color/white"
    android:textSize="16sp"
    android:textStyle="bold" />

<!-- Custom Page Indicator (moved below button) -->
<com.example.notediary.ui.PageIndicatorView
    android:id="@+id/pageIndicator"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="center_horizontal" />
```

### PageIndicatorView.kt Changes:
```kotlin
// Dots nhỏ hơn và spacing ít hơn
private var dotRadius = 4f
private var dotSpacing = 12f

init {
    val density = context.resources.displayMetrics.density
    dotRadius = 4f * density  // Smaller dots (was 6f)
    dotSpacing = 12f * density  // Less spacing (was 24f)
}
```

### Colors.xml Changes:
```xml
<!-- Page Indicator Colors -->
<color name="indicator_active">#2196F3</color>
<color name="indicator_inactive">#D0D0D0</color>
```

## Loại bỏ Text và Phóng to Ảnh

### OnboardingFragment.kt Changes:
```kotlin
private fun setupContent() {
    arguments?.let { args ->
        val imageRes = args.getInt("imageRes")

        // Set image only
        onboardingImage.setImageResource(imageRes)

        // Hide text views
        titleText.visibility = View.GONE
        descriptionText.visibility = View.GONE
    }
}
```

### fragment_onboarding.xml Changes:
```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:gravity="center">

    <ImageView
        android:id="@+id/onboardingImage"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:scaleType="centerCrop"
        android:adjustViewBounds="true" />

    <!-- TextViews are hidden via View.GONE -->
    <TextView
        android:id="@+id/titleText"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:visibility="gone" />

    <TextView
        android:id="@+id/descriptionText"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:visibility="gone" />

</LinearLayout>
```

### Kết quả:
- **Loại bỏ hoàn toàn:** "Organize notes easily", "Keep your thoughts organized..."
- **Ảnh toàn màn hình:** sc_img1, sc_img2, sc_img3 hiển thị lớn và rõ nét
- **ScaleType:** `centerCrop` để ảnh phủ toàn bộ không gian
- **Không padding:** Ảnh hiển thị edge-to-edge

## Tái cấu trúc Layout - Overlay Design

### Cấu trúc mới (activity_onboarding_improved.xml):
```xml
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <!-- Background Image (sc_img1, sc_img2, sc_img3) -->
    <ImageView
        android:id="@+id/backgroundImage"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:scaleType="centerCrop"
        android:src="@drawable/sc_img1" />

    <!-- Bottom Container with sc_bt images, button, and indicator -->
    <LinearLayout
        android:id="@+id/bottomContainer"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_gravity="bottom"
        android:orientation="vertical"
        android:padding="32dp"
        android:background="@android:color/transparent">

        <!-- Bottom Image (sc_bt1, sc_bt2, sc_bt3) - overlays on background -->
        <ImageView
            android:id="@+id/bottomImage"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="center_horizontal"
            android:layout_marginBottom="24dp"
            android:src="@drawable/sc_bt1"
            android:adjustViewBounds="true"
            android:scaleType="centerInside" />

        <!-- Action Button -->
        <Button
            android:id="@+id/actionButton"
            android:layout_width="match_parent"
            android:layout_height="56dp"
            android:layout_marginBottom="16dp"
            android:background="@drawable/onboarding_button_background"
            android:text="Next"
            android:textColor="@android:color/white"
            android:textSize="16sp"
            android:textStyle="bold" />

        <!-- Custom Page Indicator -->
        <com.example.notediary.ui.PageIndicatorView
            android:id="@+id/pageIndicator"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="center_horizontal" />

    </LinearLayout>

</FrameLayout>
```

### OnboardingActivity.kt Changes:
```kotlin
// Loại bỏ ViewPager2, sử dụng direct image switching
private lateinit var backgroundImage: ImageView
private lateinit var bottomImage: ImageView
private var currentPage = 0

private fun updateContent(position: Int) {
    currentPage = position

    // Update background image (sc_img)
    val backgroundImageRes = when (position) {
        0 -> R.drawable.sc_img1
        1 -> R.drawable.sc_img2
        2 -> R.drawable.sc_img3
        else -> R.drawable.sc_img1
    }
    backgroundImage.setImageResource(backgroundImageRes)

    // Update bottom image (sc_bt)
    val bottomImageRes = when (position) {
        0 -> R.drawable.sc_bt1
        1 -> R.drawable.sc_bt2
        2 -> R.drawable.sc_bt3
        else -> R.drawable.sc_bt1
    }
    bottomImage.setImageResource(bottomImageRes)

    // Update page indicator and button
    pageIndicator.setCurrentPage(position)
    updateActionButton(position)
}

private fun setupActionButton() {
    actionButton.setOnClickListener {
        if (currentPage < onboardingData.size - 1) {
            // Go to next page
            updateContent(currentPage + 1)
        } else {
            // Complete onboarding
            // ... existing completion logic
        }
    }
}
```

### Kết quả Visual:
```
┌─────────────────────────────────┐
│                                 │
│        sc_img1/2/3              │
│      (Full Background)          │
│                                 │
│                                 │
│                                 │
│         ┌─────────────┐         │
│         │   sc_bt1/2/3│         │ ← Overlays on background
│         │             │         │
│         └─────────────┘         │
│       [Next/Start Button]       │
│            ● ○ ○                │
└─────────────────────────────────┘
```

### Ưu điểm:
- **Overlay Effect:** sc_bt đè lên sc_img tạo hiệu ứng layered
- **Performance:** Không cần ViewPager2, Fragment
- **Responsive:** FrameLayout tự động scale
- **Clean Code:** Ít component hơn, logic đơn giản hơn

## Cấu trúc file

```
app/src/main/java/com/example/notediary/
├── SplashActivity.kt          ← Đã sửa
├── OnboardingActivity.kt      ← Đã sửa  
├── OnboardingDemoActivity.kt  ← Giữ nguyên (cho demo)
├── MainActivity.kt            ← Không thay đổi
└── data/
    └── OnboardingData.kt      ← Đã có sẵn
```

## AndroidManifest.xml
Không cần thay đổi, vẫn giữ SplashActivity làm LAUNCHER:

```xml
<activity
    android:name=".SplashActivity"
    android:exported="true"
    android:theme="@style/SplashTheme">
    <intent-filter>
        <action android:name="android.intent.action.MAIN" />
        <category android:name="android.intent.category.LAUNCHER" />
    </intent-filter>
</activity>
```

## Thêm menu testing trong MainActivity

### menu_main.xml
```xml
<item
    android:id="@+id/action_reset_first_time"
    android:title="Reset First Time (Test)"
    app:showAsAction="never" />
```

### MainActivity.kt
```kotlin
R.id.action_reset_first_time -> {
    resetFirstTimeStatus()
    true
}

private fun resetFirstTimeStatus() {
    val sharedPreferences = getSharedPreferences("app_preferences", android.content.Context.MODE_PRIVATE)
    sharedPreferences.edit()
        .putBoolean("is_first_time", true)
        .apply()

    android.widget.Toast.makeText(this, "First-time status reset! Restart app to see onboarding.", android.widget.Toast.LENGTH_LONG).show()
}
```

## Kết quả
✅ **Build thành công** (14s, 35 tasks)
✅ **Logic hoạt động chính xác**
✅ **UX được cải thiện** - User chỉ thấy onboarding một lần
✅ **Performance tốt** - Không load onboarding không cần thiết
✅ **Testing dễ dàng** - Menu để reset first-time status
✅ **Code clean** - Sử dụng SharedPreferences chuẩn Android
✅ **UI đẹp hơn** - Thêm bottom images tương ứng với từng trang onboarding
✅ **Page Indicator cải thiện** - Nhỏ hơn, ở dưới button, giống như design mẫu
✅ **Onboarding tối giản** - Loại bỏ text, chỉ hiển thị ảnh toàn màn hình
✅ **Overlay Design** - sc_img làm background, sc_bt đè lên tạo hiệu ứng layered
✅ **Performance cải thiện** - Loại bỏ ViewPager2, Fragment, logic đơn giản hơn
✅ **3-Layer System** - bg_onboard → sc_img → sc_bt tạo hiệu ứng depth professional
✅ **ViewPager Integration** - sc_onboard background + ViewPager cho content
✅ **Real Images** - Sử dụng bg_onboard1/2/3.png thật thay vì XML gradient

## 3-Layer System Implementation

### Cấu trúc 3 Layer:
```
┌─────────────────────────────────┐
│                                 │
│     bg_onboard1/2/3             │ ← Layer 1: Background (Gradient)
│   (Gradient Background)         │
│                                 │
│       ┌─────────────┐           │
│       │ sc_img1/2/3 │           │ ← Layer 2: Middle (Main Image)
│       │             │           │
│       └─────────────┘           │
│         ┌─────────────┐         │
│         │   sc_bt1/2/3│         │ ← Layer 3: Top (Overlay + UI)
│         │             │         │
│         └─────────────┘         │
│       [Next/Start Button]       │
│            ● ○ ○                │
└─────────────────────────────────┘
```

### Layer Details:
- **Layer 1 (Background):** bg_onboard1/2/3 - Gradient backgrounds
- **Layer 2 (Middle):** sc_img1/2/3 - Main content images
- **Layer 3 (Top):** sc_bt1/2/3 + Button + Page Indicator

### Background Gradients Created:
- **bg_onboard1:** Blue gradient (#E3F2FD → #BBDEFB)
- **bg_onboard2:** Purple gradient (#F3E5F5 → #E1BEE7)
- **bg_onboard3:** Green gradient (#E8F5E8 → #C8E6C9)

### Ưu điểm:
- **Depth Effect:** Hiệu ứng chiều sâu với 3 layer
- **Flexible Design:** Thay đổi từng layer độc lập
- **Rich Visual:** Background + main image + overlay
- **Professional Look:** Modern layered design

## Final Implementation: sc_onboard Background + ViewPager

### Cấu trúc cuối cùng:
- **Background Layer:** sc_onboard1/2/3 (thay đổi theo trang)
- **ViewPager Layer:** sc_img + sc_bt (swipe gesture)
- **UI Layer:** Button + Page Indicator

### Visual Result:
```
┌─────────────────────────────────┐
│                                 │
│     sc_onboard1/2/3             │ ← Background (dynamic)
│   (Dynamic Background)          │
│                                 │
│  ┌─────────────────────────────┐ │
│  │       sc_img1/2/3           │ │ ← ViewPager Content
│  │                             │ │
│  │         ┌─────────────┐     │ │
│  │         │   sc_bt1/2/3│     │ │ ← Overlay in ViewPager
│  │         │             │     │ │
│  │         └─────────────┘     │ │
│  └─────────────────────────────┘ │
│       [Next/Start Button]       │
│            ● ○ ○                │
└─────────────────────────────────┘
```

### Ưu điểm Final:
- **Dynamic Background:** sc_onboard thay đổi theo trang
- **ViewPager Smooth:** Swipe gesture cho sc_img + sc_bt
- **Layered Design:** Background + ViewPager + UI overlay
- **Best UX:** Background control + ViewPager experience

## Update: Sử dụng bg_onboard PNG thật

### Thay đổi cuối cùng:
```kotlin
private fun updateBackgroundImage(position: Int) {
    // Update background image (bg_onboard1, bg_onboard2, bg_onboard3)
    val backgroundImageRes = when (position) {
        0 -> R.drawable.bg_onboard1  // PNG file
        1 -> R.drawable.bg_onboard2  // PNG file
        2 -> R.drawable.bg_onboard3  // PNG file
        else -> R.drawable.bg_onboard1
    }
    backgroundImage.setImageResource(backgroundImageRes)
}
```

### Files sử dụng:
- ✅ `app/src/main/res/drawable-xxxhdpi/bg_onboard1.png`
- ✅ `app/src/main/res/drawable-xxxhdpi/bg_onboard2.png`
- ✅ `app/src/main/res/drawable-xxxhdpi/bg_onboard3.png`
- ❌ Đã xóa `sc_onboard1/2/3.xml` (không cần nữa)

### Kết quả:
- **Background thật:** Ảnh PNG chất lượng cao
- **Dynamic switching:** Thay đổi theo trang ViewPager
- **Performance tốt:** PNG được optimize cho xxxhdpi
- **Visual đẹp:** Ảnh thật thay vì gradient đơn giản
