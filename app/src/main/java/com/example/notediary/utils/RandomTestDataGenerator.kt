package com.example.notediary.utils

import com.example.notediary.data.Priority
import java.util.*
import kotlin.random.Random

object RandomTestDataGenerator {
    
    data class TestNoteData(
        val title: String,
        val content: String,
        val category: String,
        val isFavorite: Boolean,
        val isPinned: Boolean,
        val priority: Priority,
        val reminderDateTime: Date?,
        val componentsData: String?,
        val themeId: Int,
        val createdAt: Date,
        val tagIds: List<Long>
    )

    private val workTitles = listOf(
        "📋 Weekly Team Meeting",
        "💼 Project Status Update", 
        "🎯 Client Presentation",
        "📊 Quarterly Review",
        "🚀 Product Launch Plan",
        "💡 Brainstorming Session",
        "📈 Sales Report Analysis",
        "🔧 System Maintenance",
        "📝 Documentation Update",
        "🎪 Team Building Event"
    )

    private val personalTitles = listOf(
        "🛒 Shopping List",
        "🏠 Home Improvement",
        "🎂 Birthday Party Planning",
        "🌱 Garden Project",
        "📚 Reading List",
        "🎵 Music Playlist",
        "🧘 Self-Care Routine",
        "💪 Fitness Goals",
        "🍳 Meal Planning",
        "🎨 Creative Projects"
    )

    private val travelTitles = listOf(
        "✈️ Summer Vacation",
        "🏖️ Beach Trip Planning",
        "🏔️ Mountain Adventure",
        "🏛️ City Break Itinerary",
        "🚗 Road Trip Route",
        "🎒 Backpacking Journey",
        "🏨 Hotel Reservations",
        "📷 Photography Tour",
        "🍜 Food Tourism",
        "🎭 Cultural Experience"
    )

    private val recipeTitles = listOf(
        "🍝 Grandma's Pasta Recipe",
        "🍰 Chocolate Cake",
        "🥗 Healthy Salad Bowl",
        "🍲 Comfort Soup",
        "🥘 Spicy Curry",
        "🍕 Homemade Pizza",
        "🥞 Weekend Pancakes",
        "🍪 Cookie Recipe",
        "🥙 Mediterranean Wrap",
        "🍜 Ramen Bowl"
    )

    private val studyTitles = listOf(
        "📖 Book Notes",
        "🎓 Course Summary",
        "🧠 Learning Goals",
        "📝 Study Schedule",
        "💻 Programming Notes",
        "🔬 Research Findings",
        "📊 Data Analysis",
        "🎯 Exam Preparation",
        "💡 Key Insights",
        "📚 Literature Review"
    )

    private val categories = listOf("Work", "Personal", "Travel", "Recipes", "Study", "Health", "Others")
    private val priorities = listOf(Priority.LOW, Priority.MEDIUM, Priority.HIGH, Priority.URGENT)

    fun generateRandomTestNotes(): List<TestNoteData> {
        val currentTime = System.currentTimeMillis()
        val notes = mutableListOf<TestNoteData>()
        
        // Generate 5 random notes
        repeat(5) { index ->
            val category = categories.random()
            val title = getTitleForCategory(category)
            val content = getContentForCategory(category, title)
            val priority = priorities.random()
            val isFavorite = Random.nextBoolean()
            val isPinned = Random.nextFloat() < 0.3f // 30% chance to be pinned
            val themeId = Random.nextInt(1, 11) // Theme 1-10
            val daysAgo = Random.nextInt(0, 10) // 0-9 days ago
            val createdAt = Date(currentTime - daysAgo * 24 * 60 * 60 * 1000)
            
            // Random reminder (20% chance)
            val reminderDateTime = if (Random.nextFloat() < 0.2f) {
                val hoursFromNow = Random.nextInt(1, 72) // 1-72 hours from now
                Date(currentTime + hoursFromNow * 60 * 60 * 1000)
            } else null
            
            // Random tags based on category
            val tagIds = getTagsForCategory(category)
            
            notes.add(
                TestNoteData(
                    title = title,
                    content = content,
                    category = category,
                    isFavorite = isFavorite,
                    isPinned = isPinned,
                    priority = priority,
                    reminderDateTime = reminderDateTime,
                    componentsData = createSampleComponentsData(category.lowercase()),
                    themeId = themeId,
                    createdAt = createdAt,
                    tagIds = tagIds
                )
            )
        }
        
        return notes
    }

    private fun getTitleForCategory(category: String): String {
        return when (category) {
            "Work" -> workTitles.random()
            "Personal" -> personalTitles.random()
            "Travel" -> travelTitles.random()
            "Recipes" -> recipeTitles.random()
            "Study" -> studyTitles.random()
            "Health" -> listOf("💪 Workout Plan", "🥗 Diet Goals", "🧘 Meditation", "🏃 Running Schedule", "💊 Health Checkup").random()
            else -> listOf("📝 General Note", "💭 Random Thoughts", "🎯 Goals", "📋 Todo List", "💡 Ideas").random()
        }
    }

    private fun getContentForCategory(category: String, title: String): String {
        return when (category) {
            "Work" -> generateWorkContent(title)
            "Personal" -> generatePersonalContent(title)
            "Travel" -> generateTravelContent(title)
            "Recipes" -> generateRecipeContent(title)
            "Study" -> generateStudyContent(title)
            "Health" -> generateHealthContent(title)
            else -> generateGeneralContent(title)
        }
    }

    private fun generateWorkContent(title: String): String {
        val workContents = listOf(
            """
            Meeting Agenda:
            • Project status updates
            • Budget review for Q${Random.nextInt(1, 5)}
            • New client requirements
            • Team performance metrics

            Action Items:
            ✓ Complete design mockups
            ✓ Review code documentation
            ⏳ Schedule client presentation
            ⏳ Update project timeline

            Next Meeting: ${listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday").random()} ${Random.nextInt(9, 18)}:00
            """.trimIndent(),
            
            """
            Project: ${listOf("Mobile App", "Web Platform", "API Integration", "Database Migration").random()}
            
            Progress Update:
            • Phase 1: ✓ Completed
            • Phase 2: ⏳ In Progress (${Random.nextInt(20, 90)}%)
            • Phase 3: ⏳ Planning
            
            Challenges:
            • Technical complexity higher than expected
            • Resource allocation needs adjustment
            • Timeline may need revision
            
            Next Steps:
            1. Review current architecture
            2. Optimize performance
            3. Prepare demo for stakeholders
            """.trimIndent(),
            
            """
            Client: ${listOf("TechCorp", "InnovateLab", "DataSystems", "CloudTech").random()}
            Deadline: ${Random.nextInt(1, 30)} days
            
            Deliverables:
            • Technical specification document
            • Prototype demonstration
            • Cost estimation
            • Implementation timeline
            
            Key Requirements:
            • Scalable architecture
            • Security compliance
            • Mobile-first design
            • Real-time data processing
            
            Budget: $${Random.nextInt(10, 100)}K
            """.trimIndent()
        )
        return workContents.random()
    }

    private fun generatePersonalContent(title: String): String {
        val personalContents = listOf(
            """
            Shopping List:
            • ${listOf("Groceries", "Household items", "Personal care").random()}
            • ${listOf("Fresh vegetables", "Dairy products", "Cleaning supplies").random()}
            • ${listOf("Snacks", "Beverages", "Toiletries").random()}
            
            Budget: $${Random.nextInt(50, 200)}
            Store: ${listOf("Walmart", "Target", "Costco", "Local Market").random()}
            """.trimIndent(),
            
            """
            Home Project: ${listOf("Kitchen renovation", "Garden makeover", "Living room update").random()}
            
            Tasks:
            ✓ Research materials
            ⏳ Get quotes from contractors
            ⏳ Choose color scheme
            ⏳ Schedule installation
            
            Budget: $${Random.nextInt(500, 5000)}
            Timeline: ${Random.nextInt(2, 8)} weeks
            """.trimIndent(),
            
            """
            Event: ${listOf("Birthday party", "Anniversary dinner", "Family gathering").random()}
            Date: ${Random.nextInt(1, 30)} days from now
            
            Planning:
            • Guest list (${Random.nextInt(10, 50)} people)
            • Venue booking
            • Catering arrangements
            • Entertainment
            • Decorations
            
            Budget: $${Random.nextInt(200, 1000)}
            """.trimIndent()
        )
        return personalContents.random()
    }

    private fun generateTravelContent(title: String): String {
        val destinations = listOf("Tokyo, Japan", "Paris, France", "New York, USA", "Bali, Indonesia", "London, UK")
        val destination = destinations.random()
        
        return """
        Destination: $destination
        Duration: ${Random.nextInt(3, 14)} days
        
        Itinerary:
        • Day 1-2: Arrival and city exploration
        • Day 3-4: ${listOf("Museums and culture", "Nature and hiking", "Food tours").random()}
        • Day 5+: ${listOf("Shopping and relaxation", "Adventure activities", "Local experiences").random()}
        
        Accommodation:
        • Hotel: ${listOf("Luxury Resort", "Boutique Hotel", "Budget Hostel", "Airbnb").random()}
        • Location: ${listOf("City center", "Beach front", "Mountain view", "Historic district").random()}
        
        Budget: $${Random.nextInt(1000, 5000)} per person
        
        Packing List:
        ⏳ ${listOf("Summer clothes", "Winter gear", "Formal wear").random()}
        ⏳ Travel documents
        ⏳ Camera equipment
        ⏳ Medications
        """.trimIndent()
    }

    private fun generateRecipeContent(title: String): String {
        val cuisines = listOf("Italian", "Asian", "Mexican", "Mediterranean", "American")
        val cuisine = cuisines.random()
        
        return """
        $cuisine Recipe
        Prep Time: ${Random.nextInt(10, 60)} minutes | Cook Time: ${Random.nextInt(15, 120)} minutes
        Serves: ${Random.nextInt(2, 8)} people
        
        Ingredients:
        • ${listOf("Main protein", "Vegetables", "Spices", "Sauce base").random()}
        • ${listOf("Herbs", "Seasonings", "Oil", "Stock").random()}
        • ${listOf("Garnish", "Side ingredients", "Condiments").random()}
        
        Instructions:
        1. Prepare all ingredients
        2. ${listOf("Heat oil in pan", "Preheat oven", "Boil water").random()}
        3. ${listOf("Cook protein", "Sauté vegetables", "Mix ingredients").random()}
        4. ${listOf("Simmer", "Bake", "Stir-fry").random()} for ${Random.nextInt(10, 45)} minutes
        5. Serve hot with garnish
        
        Chef's Notes:
        • ${listOf("Best served fresh", "Can be made ahead", "Freezer friendly").random()}
        • ${listOf("Adjust spices to taste", "Use fresh ingredients", "Don't overcook").random()}
        
        Rating: ${"⭐".repeat(Random.nextInt(3, 6))}
        """.trimIndent()
    }

    private fun generateStudyContent(title: String): String {
        val subjects = listOf("Programming", "Mathematics", "Science", "Literature", "History")
        val subject = subjects.random()
        
        return """
        Subject: $subject
        Chapter: ${Random.nextInt(1, 20)}
        
        Key Concepts:
        • ${listOf("Fundamental principles", "Core theories", "Practical applications").random()}
        • ${listOf("Problem-solving methods", "Critical analysis", "Research techniques").random()}
        • ${listOf("Case studies", "Examples", "Best practices").random()}
        
        Study Goals:
        ✓ Read assigned materials
        ⏳ Complete practice exercises
        ⏳ Review notes
        ⏳ Prepare for exam
        
        Important Dates:
        • Assignment due: ${Random.nextInt(1, 14)} days
        • Exam date: ${Random.nextInt(15, 30)} days
        
        Resources:
        • Textbook chapters ${Random.nextInt(1, 5)}-${Random.nextInt(6, 10)}
        • Online lectures
        • Practice problems
        • Study group sessions
        """.trimIndent()
    }

    private fun generateHealthContent(title: String): String {
        return """
        Health Goal: ${listOf("Weight loss", "Muscle gain", "Endurance", "Flexibility").random()}
        Target: ${Random.nextInt(1, 6)} months
        
        Weekly Plan:
        • Cardio: ${Random.nextInt(2, 5)}x per week
        • Strength: ${Random.nextInt(2, 4)}x per week
        • Rest days: ${Random.nextInt(1, 3)} per week
        
        Nutrition:
        • Calories: ${Random.nextInt(1500, 2500)} per day
        • Protein: ${Random.nextInt(80, 150)}g
        • Water: ${Random.nextInt(8, 12)} glasses
        
        Progress Tracking:
        Week 1: ✓ Baseline measurements
        Week 2: ⏳ In progress
        Week 3: ⏳ Planned
        
        Notes:
        • ${listOf("Stay consistent", "Listen to body", "Adjust as needed").random()}
        • ${listOf("Track progress", "Celebrate milestones", "Stay motivated").random()}
        """.trimIndent()
    }

    private fun generateGeneralContent(title: String): String {
        return """
        Random thoughts and ideas:
        
        • ${listOf("Life is a journey", "Success requires persistence", "Learning never stops").random()}
        • ${listOf("Focus on what matters", "Embrace challenges", "Stay positive").random()}
        • ${listOf("Time is precious", "Health is wealth", "Relationships matter").random()}
        
        Action Items:
        ⏳ ${listOf("Reflect on goals", "Plan next steps", "Review priorities").random()}
        ⏳ ${listOf("Connect with friends", "Learn something new", "Take a break").random()}
        
        Inspiration:
        "${listOf("The best time to plant a tree was 20 years ago. The second best time is now.", "Success is not final, failure is not fatal.", "The only way to do great work is to love what you do.").random()}"
        """.trimIndent()
    }

    private fun getTagsForCategory(category: String): List<Long> {
        return when (category) {
            "Work" -> listOf(1L, 8L) // Important, Work
            "Personal" -> listOf(7L) // Personal
            "Travel" -> listOf(1L, 7L) // Important, Personal
            "Recipes" -> listOf(6L) // Recipes
            "Study" -> listOf(3L, 4L) // Ideas, Todo
            "Health" -> listOf(7L, 4L) // Personal, Todo
            else -> listOf(3L) // Ideas
        }
    }

    private fun createSampleComponentsData(type: String): String {
        // Simple JSON structure for components
        return when (type) {
            "work" -> """{"components":[{"type":"text","content":"Meeting notes"},{"type":"checklist","items":["Review agenda","Prepare presentation"]}]}"""
            "personal" -> """{"components":[{"type":"text","content":"Personal notes"},{"type":"checklist","items":["Buy groceries","Clean house"]}]}"""
            "travel" -> """{"components":[{"type":"text","content":"Travel plans"},{"type":"checklist","items":["Book flights","Pack bags"]}]}"""
            "recipes" -> """{"components":[{"type":"text","content":"Recipe instructions"},{"type":"checklist","items":["Prep ingredients","Cook meal"]}]}"""
            "study" -> """{"components":[{"type":"text","content":"Study notes"},{"type":"checklist","items":["Read chapter","Take notes"]}]}"""
            "health" -> """{"components":[{"type":"text","content":"Health tracking"},{"type":"checklist","items":["Exercise","Eat healthy"]}]}"""
            else -> """{"components":[{"type":"text","content":"General notes"}]}"""
        }
    }
}
