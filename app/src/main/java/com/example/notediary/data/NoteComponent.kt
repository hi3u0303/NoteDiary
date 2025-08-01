package com.example.notediary.data

import java.util.*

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

    data class ThemeComponent(
        override val id: String = UUID.randomUUID().toString(),
        override val timestamp: Long = System.currentTimeMillis(),
        var selectedThemeId: Int = 0
    ) : NoteComponent()
}
