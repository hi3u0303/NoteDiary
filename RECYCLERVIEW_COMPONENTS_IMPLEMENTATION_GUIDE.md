# RecyclerView Components Implementation Guide - NoteDiary App

## Triển khai RecyclerView để hiển thị nhiều dạng content cùng lúc

### 1. Overview

#### A. Concept
- **Multiple Components**: Cho phép add nhiều dạng content trong 1 note
- **RecyclerView**: Hiển thị các components dưới dạng list
- **Dynamic Addition**: Add/remove components dynamically
- **Component Types**: Text, Checklist, Record, Drawing, Picture, Icon

#### B. Architecture
```
AddNoteActivity
├── RecyclerView (rv_components)
├── NoteComponentAdapter
├── Multiple ViewHolders
│   ├── TextComponentViewHolder
│   ├── ChecklistComponentViewHolder
│   ├── RecordComponentViewHolder
│   ├── DrawingComponentViewHolder
│   ├── PictureComponentViewHolder
│   └── IconComponentViewHolder
└── NoteComponent Data Classes
```

### 2. Data Structure

#### A. NoteComponent Sealed Class
```kotlin
sealed class NoteComponent {
    abstract val id: String
    abstract val timestamp: Long
    
    data class TextComponent(
        override val id: String = UUID.randomUUID().toString(),
        override val timestamp: Long = System.currentTimeMillis(),
        var content: String = ""
    ) : NoteComponent()
    
    data class ChecklistComponent(
        override val id: String = UUID.randomUUID().toString(),
        override val timestamp: Long = System.currentTimeMillis(),
        val items: MutableList<ChecklistItem> = mutableListOf()
    ) : NoteComponent()
    
    data class RecordComponent(
        override val id: String = UUID.randomUUID().toString(),
        override val timestamp: Long = System.currentTimeMillis(),
        var audioPath: String? = null,
        var duration: Long = 0,
        var isRecording: Boolean = false
    ) : NoteComponent()
    
    data class DrawingComponent(
        override val id: String = UUID.randomUUID().toString(),
        override val timestamp: Long = System.currentTimeMillis(),
        var drawingPath: String? = null
    ) : NoteComponent()
    
    data class PictureComponent(
        override val id: String = UUID.randomUUID().toString(),
        override val timestamp: Long = System.currentTimeMillis(),
        var imagePath: String? = null
    ) : NoteComponent()
    
    data class IconComponent(
        override val id: String = UUID.randomUUID().toString(),
        override val timestamp: Long = System.currentTimeMillis(),
        var emoji: String = ""
    ) : NoteComponent()
}
```

### 3. NoteComponentAdapter

#### A. Adapter Structure
```kotlin
class NoteComponentAdapter(
    private val onComponentChanged: (NoteComponent) -> Unit,
    private val onComponentDeleted: (NoteComponent) -> Unit,
    private val onAddChecklistItem: (NoteComponent.ChecklistComponent) -> Unit,
    private val onRecordAction: (NoteComponent.RecordComponent, String) -> Unit,
    private val onDrawingAction: (NoteComponent.DrawingComponent) -> Unit,
    private val onPictureAction: (NoteComponent.PictureComponent) -> Unit,
    private val onIconAction: (NoteComponent.IconComponent) -> Unit
) : ListAdapter<NoteComponent, RecyclerView.ViewHolder>(NoteComponentDiffCallback())
```

#### B. ViewType Management
```kotlin
companion object {
    private const val TYPE_TEXT = 0
    private const val TYPE_CHECKLIST = 1
    private const val TYPE_RECORD = 2
    private const val TYPE_DRAWING = 3
    private const val TYPE_PICTURE = 4
    private const val TYPE_ICON = 5
}

override fun getItemViewType(position: Int): Int {
    return when (getItem(position)) {
        is NoteComponent.TextComponent -> TYPE_TEXT
        is NoteComponent.ChecklistComponent -> TYPE_CHECKLIST
        is NoteComponent.RecordComponent -> TYPE_RECORD
        is NoteComponent.DrawingComponent -> TYPE_DRAWING
        is NoteComponent.PictureComponent -> TYPE_PICTURE
        is NoteComponent.IconComponent -> TYPE_ICON
    }
}
```

### 4. ViewHolder Implementations

#### A. TextComponentViewHolder
```kotlin
class TextComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    private val etContent: EditText = itemView.findViewById(R.id.et_content)
    private val btnDelete: ImageButton = itemView.findViewById(R.id.btn_delete)
    
    fun bind(
        component: NoteComponent.TextComponent,
        onComponentChanged: (NoteComponent) -> Unit,
        onComponentDeleted: (NoteComponent) -> Unit
    ) {
        etContent.setText(component.content)
        
        etContent.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                component.content = s.toString()
                onComponentChanged(component)
            }
        })
        
        btnDelete.setOnClickListener {
            onComponentDeleted(component)
        }
    }
}
```

#### B. ChecklistComponentViewHolder
```kotlin
class ChecklistComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    private val checklistContainer: LinearLayout = itemView.findViewById(R.id.checklist_container)
    private val btnAddItem: Button = itemView.findViewById(R.id.btn_add_item)
    
    fun bind(
        component: NoteComponent.ChecklistComponent,
        onComponentChanged: (NoteComponent) -> Unit,
        onComponentDeleted: (NoteComponent) -> Unit,
        onAddChecklistItem: (NoteComponent.ChecklistComponent) -> Unit
    ) {
        // Clear existing items
        checklistContainer.removeAllViews()
        
        // Add existing checklist items
        component.items.forEachIndexed { index, item ->
            addChecklistItemView(item, index, component, onComponentChanged)
        }
        
        // Add item button
        btnAddItem.setOnClickListener {
            val newItem = ChecklistItem("", false)
            component.items.add(newItem)
            addChecklistItemView(newItem, component.items.size - 1, component, onComponentChanged)
            onComponentChanged(component)
        }
    }
}
```

#### C. RecordComponentViewHolder
```kotlin
class RecordComponentViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    private val btnRecord: Button = itemView.findViewById(R.id.btn_record)
    private val btnPlay: Button = itemView.findViewById(R.id.btn_play)
    private val tvStatus: TextView = itemView.findViewById(R.id.tv_status)
    
    fun bind(
        component: NoteComponent.RecordComponent,
        onComponentDeleted: (NoteComponent) -> Unit,
        onRecordAction: (NoteComponent.RecordComponent, String) -> Unit
    ) {
        updateUI(component)
        
        btnRecord.setOnClickListener {
            if (component.isRecording) {
                onRecordAction(component, "stop")
            } else {
                onRecordAction(component, "start")
            }
        }
        
        btnPlay.setOnClickListener {
            onRecordAction(component, "play")
        }
    }
}
```

### 5. Component Layouts

#### A. Text Component Layout
```xml
<!-- item_text_component.xml -->
<LinearLayout
    android:background="@drawable/component_background"
    android:layout_marginVertical="4dp"
    android:padding="12dp">
    
    <!-- Header with icon and delete button -->
    <LinearLayout android:orientation="horizontal">
        <ImageView android:src="@drawable/ic_text" />
        <TextView android:text="Text" />
        <ImageButton android:id="@+id/btn_delete" />
    </LinearLayout>
    
    <!-- Content -->
    <EditText
        android:id="@+id/et_content"
        android:hint="Enter text..."
        android:inputType="textMultiLine" />
</LinearLayout>
```

#### B. Checklist Component Layout
```xml
<!-- item_checklist_component.xml -->
<LinearLayout
    android:background="@drawable/component_background"
    android:orientation="vertical">
    
    <!-- Header -->
    <LinearLayout android:orientation="horizontal">
        <ImageView android:src="@drawable/ic_checklist" />
        <TextView android:text="Checklist" />
        <ImageButton android:id="@+id/btn_delete" />
    </LinearLayout>
    
    <!-- Checklist Items Container -->
    <LinearLayout
        android:id="@+id/checklist_container"
        android:orientation="vertical" />
    
    <!-- Add Item Button -->
    <Button
        android:id="@+id/btn_add_item"
        android:text="+ Add Item" />
</LinearLayout>
```

#### C. Record Component Layout
```xml
<!-- item_record_component.xml -->
<LinearLayout
    android:background="@drawable/component_background"
    android:orientation="vertical">
    
    <!-- Header -->
    <LinearLayout android:orientation="horizontal">
        <ImageView android:src="@drawable/ic_mic" />
        <TextView android:text="Audio Recording" />
        <ImageButton android:id="@+id/btn_delete" />
    </LinearLayout>
    
    <!-- Status -->
    <TextView
        android:id="@+id/tv_status"
        android:text="Tap to start recording" />
    
    <!-- Controls -->
    <LinearLayout android:orientation="horizontal">
        <Button android:id="@+id/btn_record" android:text="🎤 Record" />
        <Button android:id="@+id/btn_play" android:text="▶️ Play" />
    </LinearLayout>
</LinearLayout>
```

### 6. AddNoteActivity Integration

#### A. RecyclerView Setup
```kotlin
private lateinit var rvComponents: RecyclerView
private lateinit var componentAdapter: NoteComponentAdapter
private val noteComponents: MutableList<NoteComponent> = mutableListOf()

private fun setupRecyclerView() {
    componentAdapter = NoteComponentAdapter(
        onComponentChanged = { component -> /* Handle changes */ },
        onComponentDeleted = { component ->
            noteComponents.remove(component)
            componentAdapter.submitList(noteComponents.toList())
        },
        onRecordAction = { recordComponent, action ->
            handleRecordAction(recordComponent, action)
        },
        onDrawingAction = { drawingComponent ->
            handleDrawingAction(drawingComponent)
        },
        onPictureAction = { pictureComponent ->
            handlePictureAction(pictureComponent)
        },
        onIconAction = { iconComponent ->
            handleIconAction(iconComponent)
        }
    )
    
    rvComponents.layoutManager = LinearLayoutManager(this)
    rvComponents.adapter = componentAdapter
    
    // Add initial text component
    if (noteComponents.isEmpty()) {
        noteComponents.add(NoteComponent.TextComponent())
        componentAdapter.submitList(noteComponents.toList())
    }
}
```

#### B. Adding Components
```kotlin
private fun addTextComponent() {
    val textComponent = NoteComponent.TextComponent()
    noteComponents.add(textComponent)
    componentAdapter.submitList(noteComponents.toList())
}

private fun addChecklistComponent() {
    val checklistComponent = NoteComponent.ChecklistComponent()
    checklistComponent.items.add(ChecklistItem("", false))
    noteComponents.add(checklistComponent)
    componentAdapter.submitList(noteComponents.toList())
}

private fun addRecordComponent() {
    val recordComponent = NoteComponent.RecordComponent()
    noteComponents.add(recordComponent)
    componentAdapter.submitList(noteComponents.toList())
}
```

### 7. User Experience

#### A. Dynamic Content
- **Multiple Types**: Mix text, checklists, recordings, etc. in one note
- **Easy Addition**: FAB menu to add any component type
- **Individual Controls**: Each component has its own controls
- **Delete Option**: Remove any component individually

#### B. Visual Design
- **Component Cards**: Each component in a card with border
- **Type Icons**: Clear icons for each component type
- **Consistent Layout**: Uniform header design across components
- **Professional Look**: Clean, organized appearance

#### C. Interaction Flow
```
[FAB Menu] → [Select Component Type]
     ↓
[Add Component to List]
     ↓
[Component Appears in RecyclerView]
     ↓
[User Interacts with Component]
     ↓
[Content Updates Automatically]
```

### 8. Benefits

#### A. Flexibility
- **Mixed Content**: Combine different content types
- **Dynamic Structure**: Add/remove components as needed
- **Reorderable**: Components can be reordered (future feature)
- **Scalable**: Easy to add new component types

#### B. User Experience
- **Rich Notes**: Create complex, multimedia notes
- **Intuitive Interface**: Familiar RecyclerView interaction
- **Individual Controls**: Each component independently manageable
- **Visual Organization**: Clear separation between components

#### C. Technical Advantages
- **Modular Design**: Each component type is independent
- **Reusable Components**: ViewHolders can be reused
- **Memory Efficient**: RecyclerView recycling
- **Maintainable**: Clear separation of concerns

### 9. Implementation Status

#### ✅ Designed Components
- **Data Structure**: NoteComponent sealed class hierarchy
- **Adapter**: NoteComponentAdapter with multiple ViewHolders
- **ViewHolders**: All 6 component types designed
- **Layouts**: Component layouts created
- **Integration**: AddNoteActivity integration planned

#### 🔄 Implementation Progress
- **Core Structure**: Data classes and adapter created
- **ViewHolders**: All ViewHolder classes implemented
- **Layouts**: All component layouts designed
- **Activity Integration**: Partially implemented

#### 📋 Next Steps
- **Fix Build Issues**: Resolve compilation errors
- **Complete Integration**: Finish AddNoteActivity updates
- **Testing**: Test all component types
- **Polish**: Improve UI and interactions
- **Save Logic**: Update save functionality for components

### 10. Conclusion

RecyclerView Components Implementation provides:
- ✅ **Flexible Content**: Multiple content types in one note
- ✅ **Professional Design**: Clean, card-based component layout
- ✅ **Modular Architecture**: Independent, reusable components
- ✅ **Rich User Experience**: Intuitive, dynamic content creation
- ✅ **Scalable System**: Easy to extend with new component types

This implementation transforms the note-taking experience from single-type content to rich, multimedia notes that can contain text, checklists, recordings, drawings, pictures, and icons all in one organized, scrollable interface.
