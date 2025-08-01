package com.example.notediary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.NoteComponent

class NoteComponentAdapter(
    private val onComponentChanged: (NoteComponent) -> Unit,
    private val onComponentDeleted: (NoteComponent) -> Unit,
    private val onAddChecklistItem: (NoteComponent.ChecklistComponent) -> Unit,
    private val onRecordAction: (NoteComponent.RecordComponent, String) -> Unit,
    private val onDrawingAction: (NoteComponent.DrawingComponent) -> Unit,
    private val onPictureAction: (NoteComponent.PictureComponent) -> Unit,
    private val onIconAction: (NoteComponent.IconComponent) -> Unit,
    private val onThemeChanged: (NoteComponent.ThemeComponent, Int) -> Unit
) : ListAdapter<NoteComponent, RecyclerView.ViewHolder>(NoteComponentDiffCallback()) {

    companion object {
        private const val TYPE_TEXT = 0
        private const val TYPE_CHECKLIST = 1
        private const val TYPE_RECORD = 2
        private const val TYPE_DRAWING = 3
        private const val TYPE_PICTURE = 4
        private const val TYPE_ICON = 5
        private const val TYPE_THEME = 6
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is NoteComponent.TextComponent -> TYPE_TEXT
            is NoteComponent.ChecklistComponent -> TYPE_CHECKLIST
            is NoteComponent.RecordComponent -> TYPE_RECORD
            is NoteComponent.DrawingComponent -> TYPE_DRAWING
            is NoteComponent.PictureComponent -> TYPE_PICTURE
            is NoteComponent.IconComponent -> TYPE_ICON
            is NoteComponent.ThemeComponent -> TYPE_THEME
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_TEXT -> TextComponentViewHolder(
                inflater.inflate(R.layout.item_text_component, parent, false)
            )
            TYPE_CHECKLIST -> ChecklistComponentViewHolder(
                inflater.inflate(R.layout.item_checklist_component, parent, false)
            )
            TYPE_RECORD -> RecordComponentViewHolder(
                inflater.inflate(R.layout.item_record_component, parent, false)
            )
            TYPE_DRAWING -> DrawingComponentViewHolder(
                inflater.inflate(R.layout.item_drawing_component, parent, false)
            )
            TYPE_PICTURE -> PictureComponentViewHolder(
                inflater.inflate(R.layout.item_picture_component, parent, false)
            )
            TYPE_ICON -> IconComponentViewHolder(
                inflater.inflate(R.layout.item_icon_component, parent, false)
            )
            TYPE_THEME -> ThemeComponentViewHolder(
                inflater.inflate(R.layout.item_theme_component, parent, false)
            )
            else -> throw IllegalArgumentException("Unknown view type: $viewType")
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val component = getItem(position)
        when (holder) {
            is TextComponentViewHolder -> holder.bind(
                component as NoteComponent.TextComponent,
                onComponentChanged,
                onComponentDeleted
            )
            is ChecklistComponentViewHolder -> holder.bind(
                component as NoteComponent.ChecklistComponent,
                onComponentChanged,
                onComponentDeleted,
                onAddChecklistItem
            )
            is RecordComponentViewHolder -> holder.bind(
                component as NoteComponent.RecordComponent,
                onComponentDeleted,
                onRecordAction
            )
            is DrawingComponentViewHolder -> holder.bind(
                component as NoteComponent.DrawingComponent,
                onComponentDeleted,
                onDrawingAction
            )
            is PictureComponentViewHolder -> holder.bind(
                component as NoteComponent.PictureComponent,
                onComponentDeleted,
                onPictureAction
            )
            is IconComponentViewHolder -> holder.bind(
                component as NoteComponent.IconComponent,
                onComponentDeleted,
                onIconAction
            )
            is ThemeComponentViewHolder -> holder.bind(
                component as NoteComponent.ThemeComponent,
                onComponentDeleted,
                onThemeChanged
            )
        }
    }
}

class NoteComponentDiffCallback : DiffUtil.ItemCallback<NoteComponent>() {
    override fun areItemsTheSame(oldItem: NoteComponent, newItem: NoteComponent): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: NoteComponent, newItem: NoteComponent): Boolean {
        return oldItem == newItem
    }
}

// ViewHolder classes will be in separate files for better organization
