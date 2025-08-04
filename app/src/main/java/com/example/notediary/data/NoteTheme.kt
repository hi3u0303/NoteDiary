package com.example.notediary.data

import com.example.notediary.R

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
            backgroundRes = R.drawable.bg_theme1,
            cardBackgroundRes = R.drawable.bg_theme_card_1,
            listBackgroundRes = R.drawable.bg_theme_list_1
        ),
        NoteTheme(
            id = 2,
            name = "Theme 2",
            backgroundRes = R.drawable.bg_theme2,
            cardBackgroundRes = R.drawable.bg_theme_card_2,
            listBackgroundRes = R.drawable.bg_theme_list_2
        ),
        NoteTheme(
            id = 3,
            name = "Theme 3",
            backgroundRes = R.drawable.bg_theme3,
            cardBackgroundRes = R.drawable.bg_theme_card_3,
            listBackgroundRes = R.drawable.bg_theme_list_3
        ),
        NoteTheme(
            id = 4,
            name = "Theme 4",
            backgroundRes = R.drawable.bg_theme4,
            cardBackgroundRes = R.drawable.bg_theme_card_4,
            listBackgroundRes = R.drawable.bg_theme_list_4
        ),
        NoteTheme(
            id = 5,
            name = "Theme 5",
            backgroundRes = R.drawable.bg_theme5,
            cardBackgroundRes = R.drawable.bg_theme_card_5,
            listBackgroundRes = R.drawable.bg_theme_list_5
        ),
        NoteTheme(
            id = 6,
            name = "Theme 6",
            backgroundRes = R.drawable.bg_theme6,
            cardBackgroundRes = R.drawable.bg_theme_card_6,
            listBackgroundRes = R.drawable.bg_theme_list_6
        ),
        NoteTheme(
            id = 7,
            name = "Theme 7",
            backgroundRes = R.drawable.bg_theme7,
            cardBackgroundRes = R.drawable.bg_theme_card_7,
            listBackgroundRes = R.drawable.bg_theme_list_7
        ),
        NoteTheme(
            id = 8,
            name = "Theme 8",
            backgroundRes = R.drawable.bg_theme8,
            cardBackgroundRes = R.drawable.bg_theme_card_8,
            listBackgroundRes = R.drawable.bg_theme_list_8
        ),
        NoteTheme(
            id = 9,
            name = "Theme 9",
            backgroundRes = R.drawable.bg_theme9,
            cardBackgroundRes = R.drawable.bg_theme_card_9,
            listBackgroundRes = R.drawable.bg_theme_list_9
        ),
        NoteTheme(
            id = 10,
            name = "Theme 10",
            backgroundRes = R.drawable.bg_theme10,
            cardBackgroundRes = R.drawable.bg_theme_card_10,
            listBackgroundRes = R.drawable.bg_theme_list_10
        )
    )
    
    fun getThemeById(id: Int): NoteTheme {
        return availableThemes.find { it.id == id } ?: availableThemes[0]
    }
    
    fun getCardBackgroundResource(themeId: Int): Int {
        return getThemeById(themeId).cardBackgroundRes
    }
    
    fun getListBackgroundResource(themeId: Int): Int {
        return getThemeById(themeId).listBackgroundRes
    }
    
    fun getBackgroundResource(themeId: Int): Int {
        return getThemeById(themeId).backgroundRes
    }
}
