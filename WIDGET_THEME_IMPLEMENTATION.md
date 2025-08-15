# Widget Theme Implementation Guide

## Overview
This implementation adds theme support to widget items using the existing theme system in the NoteDiary app. Widget items now inherit and display themes consistently with note items.

## Features Implemented

### 1. Theme Support for Widget Items
- **WidgetAdapter Enhanced**: Added theme support to apply backgrounds to widget items
- **Theme Parameter**: Added `currentThemeId` parameter to WidgetAdapter constructor
- **Dynamic Theme Updates**: Added `updateTheme()` method to refresh all widget items when theme changes

### 2. WidgetsActivity Theme Integration
- **Theme Inheritance**: WidgetsActivity receives theme ID from launching activities
- **Activity Background**: Applies theme background to the entire activity
- **Theme Propagation**: Passes theme to WidgetAdapter for consistent styling

### 3. Layout Updates
- **Widget Item Layout**: Added `widget_content_layout` ID to `item_widget.xml` for targeted theme application
- **Theme Application**: Themes are applied to the content layout inside CardView to maintain card styling

## Implementation Details

### Files Modified

#### 1. WidgetAdapter.kt
```kotlin
class WidgetAdapter(
    private val widgets: List<WidgetInfo>,
    private val onWidgetClick: (WidgetInfo) -> Unit,
    private val onAddToHomeScreen: (WidgetInfo) -> Unit,
    private var currentThemeId: Int = 0  // Added theme parameter
) : RecyclerView.Adapter<WidgetAdapter.WidgetViewHolder>() {

    // Added theme update method
    fun updateTheme(themeId: Int) {
        currentThemeId = themeId
        notifyDataSetChanged()
    }
    
    // Added theme application method
    private fun applyThemeBackground(itemView: View) {
        val contentLayout = itemView.findViewById<View>(R.id.widget_content_layout)
        
        if (currentThemeId == 0) {
            // Default theme - white background
            contentLayout?.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.white))
        } else {
            // Apply theme background - use card background for widget items
            val backgroundRes = ThemeManager.getCardBackgroundResource(currentThemeId)
            
            try {
                contentLayout?.setBackgroundResource(backgroundRes)
            } catch (e: Exception) {
                // Fallback to white background if theme resource not found
                contentLayout?.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.white))
            }
        }
    }
}
```

#### 2. WidgetsActivity.kt
```kotlin
class WidgetsActivity : AppCompatActivity() {
    private var currentThemeId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widgets)

        // Get current theme from intent or use default
        currentThemeId = intent.getIntExtra("theme_id", 0)
        
        // ... other initialization
        
        // Apply theme to activity
        applyThemeToActivity()
    }
    
    private fun setupRecyclerView() {
        widgetAdapter = WidgetAdapter(
            widgets = widgetList,
            onWidgetClick = { widget -> onWidgetClick(widget) },
            onAddToHomeScreen = { widget -> addWidgetToHomeScreen(widget) },
            currentThemeId = currentThemeId  // Pass theme to adapter
        )
        
        rvWidgets.apply {
            adapter = widgetAdapter
            layoutManager = LinearLayoutManager(this@WidgetsActivity)
        }
    }
    
    // Apply theme to activity background
    private fun applyThemeToActivity() {
        try {
            val rootLayout = findViewById<View>(android.R.id.content)
            
            if (currentThemeId == 0) {
                // Default theme - white background
                rootLayout.setBackgroundColor(getColor(R.color.white))
            } else {
                // Theme with background image
                val backgroundRes = ThemeManager.getBackgroundResource(currentThemeId)
                try {
                    rootLayout.setBackgroundResource(backgroundRes)
                } catch (e: Exception) {
                    // Fallback to white background if theme resource not found
                    rootLayout.setBackgroundColor(getColor(R.color.white))
                }
            }
        } catch (e: Exception) {
            // Log error and continue without applying theme
            android.util.Log.e("WidgetsActivity", "Error applying theme: ${e.message}")
        }
    }
    
    // Update theme for activity and all widget items
    fun updateTheme(themeId: Int) {
        currentThemeId = themeId
        applyThemeToActivity()
        
        // Update theme for all widget items
        if (::widgetAdapter.isInitialized) {
            widgetAdapter.updateTheme(themeId)
        }
    }
}
```

#### 3. item_widget.xml
```xml
<androidx.cardview.widget.CardView xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_margin="8dp"
    app:cardCornerRadius="12dp"
    app:cardElevation="4dp"
    android:background="@android:color/white">

    <LinearLayout
        android:id="@+id/widget_content_layout"  <!-- Added ID for theme targeting -->
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="horizontal"
        android:padding="16dp"
        android:gravity="center_vertical">
        
        <!-- Widget content remains the same -->
        
    </LinearLayout>
</androidx.cardview.widget.CardView>
```

#### 4. MainActivity.kt & AddNoteActivity.kt
Updated to pass theme information when launching WidgetsActivity:

```kotlin
// MainActivity.kt - passes default theme
"nav_widgets" -> {
    val intent = Intent(this, com.example.notediary.ui.WidgetsActivity::class.java)
    intent.putExtra("theme_id", 0)  // Default theme
    startActivity(intent)
}

// AddNoteActivity.kt - passes current theme
val intent = Intent(this, com.example.notediary.ui.WidgetsActivity::class.java)
intent.putExtra("theme_id", currentThemeId)  // Current note theme
startActivity(intent)
```

## How It Works

### Theme Application Flow
1. **Launch**: When WidgetsActivity is launched, it receives theme ID via intent extras
2. **Activity Theme**: Activity applies theme to its background using `ThemeManager.getBackgroundResource()`
3. **Adapter Theme**: WidgetAdapter receives theme ID and applies it to each widget item
4. **Item Theme**: Each widget item's content layout gets themed background using `ThemeManager.getCardBackgroundResource()`

### Theme Resources Used
- **Activity Background**: Uses `ThemeManager.getBackgroundResource()` for full activity theming
- **Widget Items**: Uses `ThemeManager.getCardBackgroundResource()` for consistent card-style theming
- **Fallback**: White background if theme resources are not found

### Integration with Existing System
- **Consistent with Notes**: Uses same ThemeManager and theme resources as note items
- **Card Styling Preserved**: Themes are applied to content layout, maintaining CardView elevation and corners
- **Dynamic Updates**: Supports runtime theme changes through `updateTheme()` method

## Usage

### From MainActivity
- Navigate to Widgets via drawer menu
- Uses default theme (ID: 0)

### From AddNoteActivity  
- Access via three-dots menu → Insert Widget
- Inherits current note's theme

### Theme Changes
- Widget items automatically reflect the theme passed from launching activity
- Consistent with note item theming throughout the app

## Benefits

1. **Visual Consistency**: Widget items now match the overall app theming
2. **User Experience**: Seamless theme experience across all screens
3. **Maintainable**: Uses existing theme system and resources
4. **Flexible**: Supports all available themes (0-10) from ThemeManager
5. **Robust**: Includes error handling and fallback mechanisms
