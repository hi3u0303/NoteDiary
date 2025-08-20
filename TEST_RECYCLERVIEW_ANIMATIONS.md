# Test RecyclerView Animations

Hướng dẫn test các hiệu ứng cuộn xuống cho RecyclerView trong MainActivity.

## Current Active Animations

✅ **Layout Animation**: `slide_from_bottom`
✅ **ItemAnimator**: `SlideInItemAnimator`

## Test Scenarios

### 1. Test Layout Animation (slide_from_bottom)

**Cách test:**
1. Mở app lần đầu hoặc refresh data
2. Quan sát các note items slide từ dưới lên
3. Mỗi item có delay 10% so với item trước

**Expected behavior:**
- Items xuất hiện từ dưới lên
- Fade in effect
- Slight scale animation (95% → 100%)
- Smooth staggered timing

### 2. Test SlideInItemAnimator

**Add animation test:**
1. Tạo note mới từ FAB
2. Quay lại MainActivity
3. Note mới sẽ slide từ dưới lên với scale effect

**Remove animation test:**
1. Long press một note
2. Chọn delete
3. Note sẽ slide ra bên phải với scale down

**Expected behavior:**
- Smooth slide transitions
- Scale effects (0.8 → 1.0 for add, 1.0 → 0.8 for remove)
- Proper fade effects

## Alternative Animations Testing

### Test slide_in_right Layout Animation

**Cách enable:**
1. Mở `activity_main.xml`
2. Sửa dòng 309:
```xml
android:layoutAnimation="@anim/layout_animation_slide_in_right"
```
3. Build và test

**Expected behavior:**
- Items slide từ bên phải vào
- Delay 8% giữa các items
- Scale từ 90% lên 100%

### Test fade_scale Layout Animation

**Cách enable:**
1. Sửa dòng 309 trong `activity_main.xml`:
```xml
android:layoutAnimation="@anim/layout_animation_fade_scale"
```
3. Build và test

**Expected behavior:**
- Items fade in với scale effect
- Slight rotation (-5° → 0°)
- Overshoot interpolator cho bounce effect
- Delay 12% giữa các items

### Test StaggeredItemAnimator

**Cách enable:**
1. Mở `MainActivity.kt`
2. Comment dòng SlideInItemAnimator
3. Uncomment StaggeredItemAnimator section:
```kotlin
val staggeredAnimator = com.example.notediary.animation.StaggeredItemAnimator()
staggeredAnimator.setStaggerDelay(75L)
recyclerView.itemAnimator = staggeredAnimator
```
4. Build và test

**Expected behavior:**
- Wave effect khi add items
- Rotation effects (5° → 0°)
- Staggered timing với 75ms delay
- Overshoot interpolator

### Test RecyclerViewScrollAnimator

**Cách enable:**
1. Uncomment ScrollAnimator section trong `MainActivity.kt`:
```kotlin
val scrollAnimator = com.example.notediary.animation.RecyclerViewScrollAnimator(recyclerView)
scrollAnimator.setAnimationEnabled(true)
```
2. Build và test

**Expected behavior:**
- Parallax effect khi scroll xuống
- Bounce effect khi scroll lên
- Items react to scroll direction
- Smooth transitions

## Performance Testing

### Test với Large Dataset
1. Tạo 50+ notes
2. Test scroll performance
3. Monitor frame rate
4. Check memory usage

### Test trên Different Devices
1. Low-end device (< 2GB RAM)
2. Mid-range device (2-4GB RAM)
3. High-end device (> 6GB RAM)

### Battery Impact Test
1. Enable animations
2. Scroll continuously for 5 minutes
3. Monitor battery drain
4. Compare với animations disabled

## Customization Testing

### Test Different Durations

**Layout Animation:**
Sửa trong animation XML files:
```xml
android:duration="200" <!-- Fast -->
android:duration="600" <!-- Slow -->
```

**ItemAnimator:**
```kotlin
val animator = SlideInItemAnimator()
animator.addDuration = 150L // Fast
animator.removeDuration = 500L // Slow
```

### Test Different Interpolators

**Available options:**
- `@android:anim/linear_interpolator`
- `@android:anim/accelerate_interpolator`
- `@android:anim/decelerate_interpolator`
- `@android:anim/accelerate_decelerate_interpolator`
- `@android:anim/bounce_interpolator`
- `@android:anim/overshoot_interpolator`
- `@android:anim/anticipate_interpolator`
- `@android:anim/anticipate_overshoot_interpolator`

### Test Different Delays

**Layout Animation:**
```xml
android:delay="5%" <!-- Fast stagger -->
android:delay="20%" <!-- Slow stagger -->
```

**StaggeredItemAnimator:**
```kotlin
staggeredAnimator.setStaggerDelay(25L) // Fast
staggeredAnimator.setStaggerDelay(150L) // Slow
```

## Combination Testing

### Layout + ItemAnimator
Test cả layout animation và item animator cùng lúc:
1. Layout animation cho initial load
2. ItemAnimator cho add/remove operations
3. Verify no conflicts

### Multiple Effects
Test multiple animation features:
1. Enable ScrollAnimator
2. Keep ItemAnimator active
3. Test wave effects
4. Test smooth scroll to position

## Debugging

### Animation Not Working
1. Check animation files exist
2. Verify correct paths in XML
3. Ensure ItemAnimator is set
4. Check for null references

### Performance Issues
1. Reduce animation duration
2. Simplify interpolators
3. Disable for large datasets
4. Monitor memory leaks

### Visual Glitches
1. Check z-index conflicts
2. Verify proper view recycling
3. Test on different screen densities
4. Check for overlapping animations

## Quick Switch Guide

### Switch to slide_in_right:
```xml
<!-- activity_main.xml line 309 -->
android:layoutAnimation="@anim/layout_animation_slide_in_right"
```

### Switch to StaggeredItemAnimator:
```kotlin
// MainActivity.kt setupRecyclerViewAnimations()
// Comment: recyclerView.itemAnimator = SlideInItemAnimator()
val staggeredAnimator = StaggeredItemAnimator()
staggeredAnimator.setStaggerDelay(75L)
recyclerView.itemAnimator = staggeredAnimator
```

### Switch to ScrollAnimator:
```kotlin
// MainActivity.kt setupRecyclerViewAnimations()
val scrollAnimator = RecyclerViewScrollAnimator(recyclerView)
scrollAnimator.setAnimationEnabled(true)
```

### Disable All Animations:
```kotlin
// MainActivity.kt setupRecyclerViewAnimations()
recyclerView.itemAnimator = null
// Comment out layoutAnimation in XML
```

## Recommended Combinations

### For Performance:
- Layout: `slide_from_bottom` (fast duration)
- ItemAnimator: `SlideInItemAnimator`
- No scroll animations

### For Visual Appeal:
- Layout: `fade_scale_in`
- ItemAnimator: `StaggeredItemAnimator`
- ScrollAnimator enabled

### For Battery Saving:
- Layout: None
- ItemAnimator: Default or null
- All scroll animations disabled
