package com.example.notediary

import com.example.notediary.data.Note
import com.example.notediary.data.Priority
import java.util.*

object TestDataGenerator {

    fun generateTestNotes(): List<Note> {
        val notes = mutableListOf<Note>()
        val currentTime = System.currentTimeMillis()

        // 1. Picture Note
        notes.add(Note(
            title = "Coffee & Flowers",
            content = "📷 Picture",
            category = "Personal",
            isFavorite = false,
            priority = Priority.LOW,
            createdAt = Date(currentTime - 86400000),
            updatedAt = Date(currentTime - 86400000),
            themeId = 0,
            audioPath = "/storage/emulated/0/Pictures/coffee_flowers.jpg" // Placeholder path
        ))

        // 2. Work Note with Text
        notes.add(Note(
            title = "Meeting Notes",
            content = "Team meeting discussion points:\n• Project timeline review\n• Budget allocation\n• Resource planning",
            category = "Work",
            isFavorite = true,
            priority = Priority.HIGH,
            createdAt = Date(currentTime - 86400000),
            updatedAt = Date(currentTime - 86400000),
            themeId = 1
        ))

        // 3. Picture Note - Pool
        notes.add(Note(
            title = "Swimming Pool",
            content = "📷 Picture",
            category = "Personal",
            isFavorite = true,
            priority = Priority.MEDIUM,
            createdAt = Date(currentTime - 172800000),
            updatedAt = Date(currentTime - 172800000),
            themeId = 0,
            audioPath = "/storage/emulated/0/Pictures/pool.jpg" // Placeholder path
        ))

        // 4. Shopping List
        notes.add(Note(
            title = "Shopping List",
            content = "• Milk\n• Bread\n• Eggs\n• Apples\n• Chicken",
            category = "Personal",
            isFavorite = false,
            priority = Priority.MEDIUM,
            createdAt = Date(currentTime - 172800000),
            updatedAt = Date(currentTime - 172800000),
            themeId = 2
        ))

        // 5. Audio Recording Note
        notes.add(Note(
            title = "Voice Memo",
            content = "🎤 Audio Recording",
            category = "Work",
            isFavorite = false,
            priority = Priority.MEDIUM,
            createdAt = Date(currentTime - 259200000),
            updatedAt = Date(currentTime - 259200000),
            themeId = 0,
            audioPath = "/storage/emulated/0/Recordings/voice_memo.mp3" // Placeholder path
        ))

        // 6. Project Completed Note
        notes.add(Note(
            title = "Project Completed! 🎉",
            content = "Successfully finished the mobile app project",
            category = "Work",
            isFavorite = true,
            priority = Priority.HIGH,
            createdAt = Date(currentTime - 259200000),
            updatedAt = Date(currentTime - 259200000),
            themeId = 3
        ))

        // 4. Travel Note with Theme 4
        notes.add(Note(
            title = "Japan Travel Plan ✈️",
            content = "Trip to Japan - March 2024\n\nTodo:\n• Book flights ✓\n• Hotel reservation\n• Visa application\n• Travel insurance",
            category = "Travel",
            isFavorite = true,
            priority = Priority.HIGH,
            createdAt = Date(currentTime - 345600000),
            updatedAt = Date(currentTime - 345600000),
            themeId = 4
        ))

        // 5. Recipe Note with Theme 5
        notes.add(Note(
            title = "Chocolate Cake Recipe 🍰",
            content = "Mom's famous chocolate cake\n\nIngredients:\n• 2 cups flour\n• 1 cup sugar\n• 3 eggs\n• 1/2 cup butter\n\nInstructions:\n1. Preheat oven to 350°F\n2. Mix dry ingredients\n3. Add wet ingredients\n4. Bake for 25 minutes",
            category = "Recipes",
            isFavorite = false,
            priority = Priority.LOW,
            createdAt = Date(currentTime - 432000000),
            updatedAt = Date(currentTime - 432000000),
            themeId = 5
        ))

        // 6. Workout Plan with Theme 6
        notes.add(Note(
            title = "Workout Plan 💪",
            content = "Monday - Upper Body\n\n• Push-ups x20 ✓\n• Pull-ups x10 ✓\n• Bench press x15\n• Shoulder press x12",
            category = "Health",
            isFavorite = false,
            priority = Priority.MEDIUM,
            createdAt = Date(currentTime - 518400000),
            updatedAt = Date(currentTime - 518400000),
            themeId = 6
        ))

        // 7. Finance Note
        notes.add(Note(
            title = "Monthly Budget",
            content = "Budget planning for this month\n\nIncome: $5000\nExpenses:\n• Rent: $1200\n• Food: $400\n• Transport: $200\n• Savings: $1000",
            category = "Finance",
            isFavorite = false,
            priority = Priority.HIGH,
            createdAt = Date(currentTime - 604800000),
            updatedAt = Date(currentTime - 604800000),
            themeId = 4
        ))

        // 8. Health Note
        notes.add(Note(
            title = "Doctor Appointment",
            content = "Annual checkup scheduled for next week\n\nRemember to bring:\n• Insurance card\n• Previous test results\n• List of medications",
            category = "Health",
            isFavorite = true,
            priority = Priority.HIGH,
            createdAt = Date(currentTime - 604800000),
            updatedAt = Date(currentTime - 604800000),
            themeId = 5
        ))

        // 9. Learning Note
        notes.add(Note(
            title = "Book Notes - Atomic Habits 📚",
            content = "Important insights and quotes\n\nKey takeaways:\n• 1% better every day\n• Focus on systems, not goals\n• Environment shapes behavior",
            category = "Learn",
            isFavorite = true,
            priority = Priority.MEDIUM,
            createdAt = Date(currentTime - 604800000),
            updatedAt = Date(currentTime - 604800000),
            themeId = 7
        ))

        // 8. Birthday Planning with Theme 8
        notes.add(Note(
            title = "Birthday Party Planning 🎂",
            content = "Sarah's 25th Birthday Party\n\nTodo:\n• Send invitations ✓\n• Book venue ✓\n• Order cake\n• Buy decorations\n• Prepare playlist",
            category = "Events",
            isFavorite = false,
            priority = Priority.HIGH,
            createdAt = Date(currentTime - 691200000),
            updatedAt = Date(currentTime - 691200000),
            themeId = 8
        ))

        // 9. Investment Ideas with Theme 9
        notes.add(Note(
            title = "Investment Planning 💰",
            content = "Financial planning and research\n\nInvestment research notes:\n• Research tech stocks\n• Check bond rates\n• Review portfolio ✓\n• Set monthly budget",
            category = "Finance",
            isFavorite = false,
            priority = Priority.MEDIUM,
            createdAt = Date(currentTime - 777600000),
            updatedAt = Date(currentTime - 777600000),
            themeId = 9
        ))

        // 10. Garden Project with Theme 10
        notes.add(Note(
            title = "Garden Project 🌱",
            content = "Creating a vegetable garden\n\nSpring garden planning:\n• Buy seeds\n• Prepare soil\n• Install irrigation\n• Plant vegetables\n\nPlants to grow:\n• Tomatoes\n• Lettuce\n• Carrots\n• Herbs",
            category = "Hobbies",
            isFavorite = true,
            priority = Priority.LOW,
            createdAt = Date(currentTime - 864000000),
            updatedAt = Date(currentTime - 864000000),
            themeId = 10
        ))

        return notes
    }
}
