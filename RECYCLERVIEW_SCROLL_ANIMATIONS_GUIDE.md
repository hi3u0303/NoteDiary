# RecyclerView Scroll Animations Guide

Hướng dẫn sử dụng các hiệu ứng cuộn xuống cho RecyclerView trong MainActivity.

## Tổng quan

Ứng dụng hiện có **5 cách khác nhau** để tạo hiệu ứng cuộn xuống cho RecyclerView:

1. **Layout Animation** - Animation cho toàn bộ layout
2. **SlideInItemAnimator** - Custom ItemAnimator với slide effect
3. **StaggeredItemAnimator** - Staggered animation với wave effect
4. **RecyclerViewScrollAnimator** - Scroll-based animations
5. **Multiple Layout Animation Options** - Các animation resources khác nhau

## Cách sử dụng

### 1. Layout Animation (Hiện tại đang active)

**Trong activity_main.xml:**
```xml
android:layoutAnimation="@anim/layout_animation_slide_from_bottom"
```

**Các options khác:**
- `@anim/layout_animation_slide_in_right` - Slide từ bên phải
- `@anim/layout_animation_fade_scale` - Fade + scale với rotation

**Cách thay đổi:**
Sửa dòng 309 trong `activity_main.xml`:
```xml
android:layoutAnimation="@anim/layout_animation_slide_in_right"
```

### 2. SlideInItemAnimator (Hiện tại đang active)

**Hiệu ứng:**
- Add: Slide từ dưới lên với scale và fade
- Remove: Slide ra bên phải với scale down
- Move: Smooth position transition

**Trong MainActivity.kt:**
```kotlin
recyclerView.itemAnimator = com.example.notediary.animation.SlideInItemAnimator()
```

### 3. StaggeredItemAnimator

**Hiệu ứng:**
- Wave effect với delay giữa các items
- Rotation và scale effects
- Customizable stagger delay

**Cách enable:**
Uncomment trong `setupRecyclerViewAnimations()`:
```kotlin
val staggeredAnimator = com.example.notediary.animation.StaggeredItemAnimator()
staggeredAnimator.setStaggerDelay(75L) // Customize delay
recyclerView.itemAnimator = staggeredAnimator
```

### 4. RecyclerViewScrollAnimator

**Hiệu ứng:**
- Parallax effect khi scroll
- Bounce effect khi scroll lên
- Wave animation cho tất cả items
- Smooth scroll to position

**Cách enable:**
Uncomment trong `setupRecyclerViewAnimations()`:
```kotlin
val scrollAnimator = com.example.notediary.animation.RecyclerViewScrollAnimator(recyclerView)
scrollAnimator.setAnimationEnabled(true)
```

**Các method có sẵn:**
```kotlin
scrollAnimator.animateWaveEffect() // Wave effect cho tất cả items
scrollAnimator.animateItemsFromBottom() // Items xuất hiện từ dưới
scrollAnimator.smoothScrollToPosition(position, true) // Smooth scroll với animation
```

### 5. Multiple Layout Animations

**slide_from_bottom.xml** (mặc định):
- Slide từ dưới lên
- Fade in
- Scale từ 95% lên 100%

**slide_in_right.xml**:
- Slide từ bên phải
- Fade in
- Scale từ 90% lên 100%

**fade_scale_in.xml**:
- Fade in với scale
- Slight rotation effect
- Overshoot interpolator

## Customization

### Thay đổi Animation Duration

**Layout Animation:**
Sửa trong file XML animation:
```xml
android:duration="400" <!-- Milliseconds -->
```

**ItemAnimator:**
```kotlin
val animator = SlideInItemAnimator()
animator.addDuration = 300L
animator.removeDuration = 250L
animator.moveDuration = 200L
```

### Thay đổi Interpolator

**Layout Animation:**
```xml
android:interpolator="@android:anim/overshoot_interpolator"
```

**Các options:**
- `@android:anim/decelerate_interpolator`
- `@android:anim/accelerate_decelerate_interpolator`
- `@android:anim/bounce_interpolator`
- `@android:anim/overshoot_interpolator`

### Thay đổi Stagger Delay

**Layout Animation:**
```xml
android:delay="12%" <!-- Percentage delay between items -->
```

**StaggeredItemAnimator:**
```kotlin
staggeredAnimator.setStaggerDelay(100L) // Milliseconds
```

## Combining Animations

### Layout + ItemAnimator
```kotlin
// Layout animation cho initial load
android:layoutAnimation="@anim/layout_animation_slide_from_bottom"

// ItemAnimator cho add/remove operations
recyclerView.itemAnimator = SlideInItemAnimator()
```

### Multiple Effects
```kotlin
// Setup multiple animators
val scrollAnimator = RecyclerViewScrollAnimator(recyclerView)
recyclerView.itemAnimator = StaggeredItemAnimator()

// Trigger wave effect on data load
scrollAnimator.animateWaveEffect()
```

## Performance Tips

### Optimize for Large Lists
```kotlin
// Disable animations for large datasets
if (itemCount > 100) {
    recyclerView.itemAnimator = null
    scrollAnimator.setAnimationEnabled(false)
}
```

### Battery Optimization
```kotlin
// Disable scroll animations when battery is low
if (batteryLevel < 20) {
    scrollAnimator.setAnimationEnabled(false)
}
```

### Memory Management
```kotlin
// Reset animations when activity pauses
override fun onPause() {
    super.onPause()
    scrollAnimator.resetAllAnimations()
}
```

## Testing Scenarios

### Test Animation Performance
1. Load large dataset (100+ items)
2. Scroll rapidly up and down
3. Add/remove items frequently
4. Monitor frame rate and memory usage

### Test Different Devices
1. Low-end devices (< 2GB RAM)
2. High-end devices (> 6GB RAM)
3. Different screen sizes
4. Different Android versions

### Test User Experience
1. Animation feels natural
2. No lag or stuttering
3. Smooth transitions
4. Appropriate timing

## Troubleshooting

### Animations not working
- Check if ItemAnimator is set
- Verify animation files exist
- Ensure proper interpolators

### Performance issues
- Reduce animation duration
- Simplify interpolators
- Disable for large datasets

### Conflicting animations
- Use only one ItemAnimator at a time
- Don't mix layout animations with scroll animations
- Reset animations before switching

## Current Configuration

**Active animations:**
- ✅ Layout Animation: `slide_from_bottom`
- ✅ ItemAnimator: `SlideInItemAnimator`
- ❌ StaggeredItemAnimator: Commented out
- ❌ ScrollAnimator: Commented out

**To change configuration:**
1. Edit `activity_main.xml` line 309 for layout animation
2. Edit `MainActivity.kt` `setupRecyclerViewAnimations()` method for ItemAnimator
3. Uncomment desired options and comment current ones
