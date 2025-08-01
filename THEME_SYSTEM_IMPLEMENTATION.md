# Theme System Implementation - NoteDiary App

## Hệ thống theme cho phép đổi nền của các ghi chú theo ảnh background

### 1. Overview

#### A. Theme Features
- ✅ **10 Background Themes**: Sử dụng ảnh từ mipmap-xxhdpi
- ✅ **3 Background Types**: Main background, card background, list background
- ✅ **Theme Component**: Component để chọn theme trong AddNoteActivity
- ✅ **Real-time Preview**: Xem trước theme ngay khi chọn
- ✅ **Theme Persistence**: Lưu theme ID vào database
- ✅ **Dynamic Application**: Áp dụng theme cho activity background

#### B. Background Resources
```
mipmap-xxhdpi/
├── bg_theme1.png - bg_theme10.png          (Main backgrounds)
├── bg_theme_card_1.png - bg_theme_card_10.png    (Card backgrounds)
└── bg_theme_list_1.png - bg_theme_list_10.png    (List backgrounds)
```

### 2. Data Structure

#### A. Note Entity Enhancement
```kotlin
@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val content: String,
    val createdAt: Date,
    val updatedAt: Date,
    val category: String = "General",
    val isFavorite: Boolean = false,
    val priority: Priority = Priority.MEDIUM,
    val audioPath: String? = null,
    val reminderDateTime: Date? = null,
    val componentsData: String? = null,
    val themeId: Int = 0 // NEW: Theme background ID (0 = default, 1-10 = themes)
)
```

#### B. Theme Data Classes
```kotlin
data class NoteTheme(
    val id: Int,
    val name: String,
    val backgroundRes: Int,
    val cardBackgroundRes: Int,
    val listBackgroundRes: Int
)

object ThemeManager {
    val availableThemes = listOf(
        NoteTheme(
            id = 0,
            name = "Default",
            backgroundRes = R.color.white,
            cardBackgroundRes = R.color.white,
            listBackgroundRes = R.color.white
        ),
        NoteTheme(
            id = 1,
            name = "Theme 1",
            backgroundRes = R.mipmap.bg_theme1,
            cardBackgroundRes = R.mipmap.bg_theme_card_1,
            listBackgroundRes = R.mipmap.bg_theme_list_1
        ),
        // ... themes 2-10
    )
    
    fun getThemeById(id: Int): NoteTheme
    fun getCardBackgroundResource(themeId: Int): Int
    fun getListBackgroundResource(themeId: Int): Int
    fun getBackgroundResource(themeId: Int): Int
}
```

#### C. Theme Component
```kotlin
data class ThemeComponent(
    override val id: String = UUID.randomUUID().toString(),
    override val timestamp: Long = System.currentTimeMillis(),
    var selectedThemeId: Int = 0
) : NoteComponent()
```

### 3. Theme Selection UI

#### A. Theme Component Layout
```xml
<!-- item_theme_component.xml -->
<LinearLayout>
    <!-- Header with palette icon -->
    <LinearLayout>
        <ImageView android:src="@drawable/ic_palette" />
        <TextView android:text="Note Theme" />
        <ImageButton android:id="@+id/btn_delete" />
    </LinearLayout>
    
    <!-- Current Theme Display -->
    <LinearLayout>
        <TextView android:text="Current: " />
        <TextView android:id="@+id/tv_current_theme" />
        <ImageView android:id="@+id/iv_current_preview" />
    </LinearLayout>
    
    <!-- Theme Selection Grid -->
    <RecyclerView android:id="@+id/rv_themes" />
    
    <!-- Apply Button -->
    <Button android:id="@+id/btn_apply_theme" />
</LinearLayout>
```

#### B. Theme Selection Item
```xml
<!-- item_theme_selection.xml -->
<FrameLayout>
    <ImageView android:id="@+id/iv_theme_preview" />
    <TextView android:id="@+id/tv_theme_name" />
    <ImageView android:id="@+id/iv_selected_indicator" />
</FrameLayout>
```

### 4. Theme Selection Adapter

#### A. ThemeSelectionAdapter
```kotlin
class ThemeSelectionAdapter(
    private val themes: List<NoteTheme>,
    private var selectedThemeId: Int = 0,
    private val onThemeSelected: (NoteTheme) -> Unit
) : RecyclerView.Adapter<ThemeSelectionAdapter.ThemeViewHolder>() {

    override fun onBindViewHolder(holder: ThemeViewHolder, position: Int) {
        val theme = themes[position]
        
        // Set theme name
        holder.tvThemeName.text = theme.name
        
        // Set theme preview
        if (theme.id == 0) {
            // Default theme - show color
            holder.ivThemePreview.setBackgroundColor(
                holder.itemView.context.getColor(R.color.white)
            )
        } else {
            // Theme with background image
            holder.ivThemePreview.setImageResource(theme.cardBackgroundRes)
        }
        
        // Show/hide selection indicator
        holder.ivSelectedIndicator.visibility = 
            if (theme.id == selectedThemeId) View.VISIBLE else View.GONE
        
        // Handle click
        holder.itemView.setOnClickListener {
            selectedThemeId = theme.id
            onThemeSelected(theme)
        }
    }
}
```

### 5. Theme Component ViewHolder

#### A. ThemeComponentViewHolder
```kotlin
class ThemeComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    
    fun bind(
        component: NoteComponent.ThemeComponent,
        onComponentDeleted: (NoteComponent) -> Unit,
        onThemeChanged: (NoteComponent.ThemeComponent, Int) -> Unit
    ) {
        // Setup current theme display
        updateCurrentThemeDisplay(component.selectedThemeId)
        
        // Setup theme selection grid
        setupThemeSelection(component)
        
        // Apply theme button
        btnApplyTheme.setOnClickListener {
            selectedTheme?.let { theme ->
                component.selectedThemeId = theme.id
                updateCurrentThemeDisplay(theme.id)
                onThemeChanged(component, theme.id)
            }
        }
        
        // Delete button
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }
    }
    
    private fun setupThemeSelection(component: NoteComponent.ThemeComponent) {
        // Setup RecyclerView with GridLayoutManager
        rvThemes.layoutManager = GridLayoutManager(itemView.context, 4)
        
        // Setup adapter
        themeSelectionAdapter = ThemeSelectionAdapter(
            themes = ThemeManager.availableThemes,
            selectedThemeId = component.selectedThemeId
        ) { theme ->
            selectedTheme = theme
            updateApplyButtonState()
        }
        
        rvThemes.adapter = themeSelectionAdapter
    }
}
```

### 6. Component Adapter Integration

#### A. Updated NoteComponentAdapter
```kotlin
class NoteComponentAdapter(
    // ... existing parameters
    private val onThemeChanged: (NoteComponent.ThemeComponent, Int) -> Unit
) : ListAdapter<NoteComponent, RecyclerView.ViewHolder>(NoteComponentDiffCallback()) {

    companion object {
        private const val TYPE_TEXT = 0
        private const val TYPE_CHECKLIST = 1
        private const val TYPE_RECORD = 2
        private const val TYPE_DRAWING = 3
        private const val TYPE_PICTURE = 4
        private const val TYPE_ICON = 5
        private const val TYPE_THEME = 6  // NEW
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is NoteComponent.TextComponent -> TYPE_TEXT
            is NoteComponent.ChecklistComponent -> TYPE_CHECKLIST
            is NoteComponent.RecordComponent -> TYPE_RECORD
            is NoteComponent.DrawingComponent -> TYPE_DRAWING
            is NoteComponent.PictureComponent -> TYPE_PICTURE
            is NoteComponent.IconComponent -> TYPE_ICON
            is NoteComponent.ThemeComponent -> TYPE_THEME  // NEW
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            // ... existing cases
            TYPE_THEME -> ThemeComponentViewHolder(
                inflater.inflate(R.layout.item_theme_component, parent, false)
            )
            else -> throw IllegalArgumentException("Unknown view type: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            // ... existing cases
            is ThemeComponentViewHolder -> holder.bind(
                component as NoteComponent.ThemeComponent,
                onComponentDeleted,
                onThemeChanged
            )
        }
    }
}
```

### 7. AddNoteActivity Integration

#### A. Theme Handling Methods
```kotlin
class AddNoteActivity : AppCompatActivity() {
    
    private var currentThemeId: Int = 0
    
    private fun setupRecyclerView() {
        componentAdapter = NoteComponentAdapter(
            // ... existing parameters
            onThemeChanged = { themeComponent, themeId ->
                handleThemeChanged(themeComponent, themeId)
            }
        )
    }
    
    private fun handleThemeChanged(themeComponent: NoteComponent.ThemeComponent, themeId: Int) {
        // Update the note's theme
        currentThemeId = themeId
        
        // Apply theme to the activity background
        applyThemeToActivity(themeId)
        
        // Update component adapter to refresh all views
        componentAdapter.submitList(noteComponents.toList())
    }
    
    private fun applyThemeToActivity(themeId: Int) {
        val rootLayout = findViewById<androidx.coordinatorlayout.widget.CoordinatorLayout>(android.R.id.content)
        
        if (themeId == 0) {
            // Default theme
            rootLayout.setBackgroundColor(getColor(R.color.white))
        } else {
            // Theme with background image
            val backgroundRes = ThemeManager.getBackgroundResource(themeId)
            rootLayout.setBackgroundResource(backgroundRes)
        }
    }
    
    private fun addThemeComponent() {
        val themeComponent = NoteComponent.ThemeComponent(selectedThemeId = currentThemeId)
        noteComponents.add(themeComponent)
        componentAdapter.submitList(noteComponents.toList())
    }
}
```

#### B. FAB Menu Integration
```kotlin
// Updated FAB option click handler
dialogView.findViewById<LinearLayout>(R.id.option_theme).setOnClickListener {
    dialog.dismiss()
    addThemeComponent()  // Changed from "coming soon" message
}
```

### 8. Database Integration

#### A. Database Version Update
```kotlin
@Database(
    entities = [Note::class],
    version = 4,  // Incremented from 3 to 4
    exportSchema = false
)
```

#### B. ViewModel Enhancement
```kotlin
fun insertNote(
    title: String,
    content: String,
    category: String = "General",
    isFavorite: Boolean = false,
    priority: Priority = Priority.MEDIUM,
    audioPath: String? = null,
    reminderDateTime: Date? = null,
    componentsData: String? = null,
    themeId: Int = 0  // NEW parameter
) {
    viewModelScope.launch {
        val note = Note(
            // ... existing fields
            themeId = themeId  // NEW field
        )
        repository.insertNote(note)
    }
}
```

#### C. Save Note Integration
```kotlin
private fun saveNote() {
    // ... existing code
    
    if (isEditMode && editingNote != null) {
        val updatedNote = editingNote!!.copy(
            // ... existing fields
            themeId = currentThemeId  // NEW field
        )
        noteViewModel.updateNote(updatedNote)
    } else {
        noteViewModel.insertNote(
            // ... existing parameters
            themeId = currentThemeId  // NEW parameter
        )
    }
}
```

### 9. Serialization Support

#### A. ComponentsSerializer Enhancement
```kotlin
object ComponentsSerializer {
    
    fun componentsToJson(components: List<NoteComponent>): String {
        components.forEach { component ->
            when (component) {
                // ... existing cases
                is NoteComponent.ThemeComponent -> {
                    jsonObject.put("type", "theme")
                    jsonObject.put("selectedThemeId", component.selectedThemeId)
                }
            }
        }
    }
    
    fun jsonToComponents(jsonString: String?): List<NoteComponent> {
        val component = when (type) {
            // ... existing cases
            "theme" -> {
                val selectedThemeId = jsonObject.getInt("selectedThemeId")
                NoteComponent.ThemeComponent(id, timestamp, selectedThemeId)
            }
            else -> null
        }
    }
}
```

### 10. Theme Usage Flow

#### A. Adding Theme Component
1. **User Action**: Tap FAB → Select "Theme" option
2. **Component Creation**: `addThemeComponent()` creates new ThemeComponent
3. **UI Display**: ThemeComponentViewHolder shows theme selection grid
4. **Theme Selection**: User taps on desired theme preview
5. **Apply Theme**: User taps "Apply Selected Theme" button
6. **Background Update**: Activity background changes immediately
7. **Save**: Theme ID saved when note is saved

#### B. Theme Selection Process
1. **Grid Display**: 4-column grid showing all 11 themes (default + 10 custom)
2. **Preview**: Each theme shows card background as preview
3. **Selection Indicator**: Green checkmark on selected theme
4. **Current Display**: Shows currently applied theme name and preview
5. **Apply Button**: Updates to show selected theme name
6. **Real-time Update**: Background changes immediately on apply

### 11. Build Results

#### A. Successful Implementation
```
BUILD SUCCESSFUL in 8s
35 actionable tasks: 6 executed, 29 up-to-date

Installing APK 'app-debug.apk' on 'M2101K7BG - 13' for :app:debug
Installed on 1 device.
BUILD SUCCESSFUL in 5s
```

#### B. Complete Feature Set
- **Theme Component**: Full theme selection UI component
- **10 Custom Themes**: Using provided background images
- **Real-time Preview**: Immediate background changes
- **Database Integration**: Theme ID persistence
- **Serialization Support**: JSON save/load for themes

### 12. Usage Instructions

#### A. Adding Theme to Note
1. **Open AddNoteActivity**: Create new note or edit existing
2. **Tap FAB**: Tap the floating action button
3. **Select Theme**: Choose "Theme" option from menu
4. **Choose Background**: Select from 11 available themes in grid
5. **Apply Theme**: Tap "Apply Selected Theme" button
6. **See Changes**: Background changes immediately
7. **Save Note**: Save note to persist theme selection

#### B. Theme Options
- **Default**: White background (Theme 0)
- **Theme 1-10**: Custom background images from mipmap-xxhdpi
- **Preview**: Each theme shows card background as preview
- **Selection**: Green checkmark indicates current selection

### 13. Technical Features

#### A. Theme Management
- **ThemeManager**: Centralized theme resource management
- **Resource Types**: Main, card, and list background variants
- **Dynamic Loading**: Themes loaded from mipmap resources
- **Fallback**: Default theme for invalid IDs

#### B. UI Components
- **Grid Layout**: 4-column theme selection grid
- **Preview Images**: Card background previews for each theme
- **Selection Indicators**: Visual feedback for selected theme
- **Apply Button**: Immediate theme application

#### C. Data Persistence
- **Database Field**: `themeId` field in Note entity
- **JSON Serialization**: Theme component serialization support
- **Version Migration**: Database version 4 with theme support
- **Backward Compatibility**: Default theme for existing notes

### 14. Summary

#### ✅ **Complete Theme System**:
- **10 Custom Themes**: Using provided background images from mipmap-xxhdpi
- **Theme Component**: Full-featured theme selection component
- **Real-time Application**: Immediate background changes on selection
- **Database Integration**: Theme ID persistence in Note entity
- **UI/UX**: Intuitive grid-based theme selection with previews

#### 🎨 **Theme Features**:
- **Background Types**: Main, card, and list background variants
- **Preview System**: Visual theme previews in selection grid
- **Selection Feedback**: Clear indication of selected theme
- **Apply Mechanism**: One-tap theme application
- **Persistence**: Theme saved with note data

#### 📱 **User Experience**:
- **Easy Access**: Theme option in FAB menu
- **Visual Selection**: Grid of theme previews
- **Immediate Feedback**: Real-time background changes
- **Persistent Themes**: Themes saved with notes
- **Fallback Support**: Default theme for compatibility

**The theme system provides complete background customization with 10 beautiful themes, real-time preview, and seamless integration with the note creation workflow!**
