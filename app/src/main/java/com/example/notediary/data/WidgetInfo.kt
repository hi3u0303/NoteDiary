package com.example.notediary.data

data class WidgetInfo(
    val id: Int,
    val name: String,
    val description: String,
    val iconRes: Int,
    var isAdded: Boolean = false
)
