package com.example.notediary.utils

import com.example.notediary.data.ChecklistItem
import com.example.notediary.data.NoteComponent
import org.json.JSONArray
import org.json.JSONObject

object ComponentsSerializer {
    
    fun componentsToJson(components: List<NoteComponent>): String {
        val jsonArray = JSONArray()
        
        components.forEach { component ->
            val jsonObject = JSONObject()
            jsonObject.put("id", component.id)
            jsonObject.put("timestamp", component.timestamp)
            
            when (component) {
                is NoteComponent.TextComponent -> {
                    jsonObject.put("type", "text")
                    jsonObject.put("content", component.content)
                }
                is NoteComponent.ChecklistComponent -> {
                    jsonObject.put("type", "checklist")
                    val itemsArray = JSONArray()
                    component.items.forEach { item ->
                        val itemObject = JSONObject()
                        itemObject.put("text", item.text)
                        itemObject.put("isChecked", item.isChecked)
                        itemsArray.put(itemObject)
                    }
                    jsonObject.put("items", itemsArray)
                }
                is NoteComponent.RecordComponent -> {
                    jsonObject.put("type", "record")
                    jsonObject.put("audioPath", component.audioPath ?: "")
                    jsonObject.put("duration", component.duration)
                    jsonObject.put("isRecording", component.isRecording)
                }
                is NoteComponent.DrawingComponent -> {
                    jsonObject.put("type", "drawing")
                    jsonObject.put("drawingPath", component.drawingPath ?: "")
                }
                is NoteComponent.PictureComponent -> {
                    jsonObject.put("type", "picture")
                    jsonObject.put("imagePath", component.imagePath ?: "")
                }
                is NoteComponent.IconComponent -> {
                    jsonObject.put("type", "icon")
                    jsonObject.put("emoji", component.emoji)
                }
                is NoteComponent.ThemeComponent -> {
                    jsonObject.put("type", "theme")
                    jsonObject.put("selectedThemeId", component.selectedThemeId)
                }
            }
            
            jsonArray.put(jsonObject)
        }
        
        return jsonArray.toString()
    }
    
    fun jsonToComponents(jsonString: String?): List<NoteComponent> {
        if (jsonString.isNullOrEmpty()) return emptyList()
        
        val components = mutableListOf<NoteComponent>()
        
        try {
            val jsonArray = JSONArray(jsonString)
            
            for (i in 0 until jsonArray.length()) {
                val jsonObject = jsonArray.getJSONObject(i)
                val id = jsonObject.getString("id")
                val timestamp = jsonObject.getLong("timestamp")
                val type = jsonObject.getString("type")
                
                val component = when (type) {
                    "text" -> {
                        val content = jsonObject.getString("content")
                        NoteComponent.TextComponent(id, timestamp, content)
                    }
                    "checklist" -> {
                        val itemsArray = jsonObject.getJSONArray("items")
                        val items = mutableListOf<ChecklistItem>()
                        for (j in 0 until itemsArray.length()) {
                            val itemObject = itemsArray.getJSONObject(j)
                            val text = itemObject.getString("text")
                            val isChecked = itemObject.getBoolean("isChecked")
                            items.add(ChecklistItem(text, isChecked))
                        }
                        NoteComponent.ChecklistComponent(id, timestamp, items)
                    }
                    "record" -> {
                        val audioPath = jsonObject.getString("audioPath").takeIf { it.isNotEmpty() }
                        val duration = jsonObject.getLong("duration")
                        val isRecording = jsonObject.getBoolean("isRecording")
                        NoteComponent.RecordComponent(id, timestamp, audioPath, duration, isRecording)
                    }
                    "drawing" -> {
                        val drawingPath = jsonObject.getString("drawingPath").takeIf { it.isNotEmpty() }
                        NoteComponent.DrawingComponent(id, timestamp, drawingPath)
                    }
                    "picture" -> {
                        val imagePath = jsonObject.getString("imagePath").takeIf { it.isNotEmpty() }
                        NoteComponent.PictureComponent(id, timestamp, imagePath)
                    }
                    "icon" -> {
                        val emoji = jsonObject.getString("emoji")
                        NoteComponent.IconComponent(id, timestamp, emoji)
                    }
                    "theme" -> {
                        val selectedThemeId = jsonObject.getInt("selectedThemeId")
                        NoteComponent.ThemeComponent(id, timestamp, selectedThemeId)
                    }
                    else -> null
                }
                
                component?.let { components.add(it) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // If parsing fails, return empty list
            return emptyList()
        }
        
        return components
    }
}
