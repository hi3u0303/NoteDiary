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
        val content = when (category) {
            "Work" -> generateWorkContent(title)
            "Personal" -> generatePersonalContent(title)
            "Travel" -> generateTravelContent(title)
            "Recipes" -> generateRecipeContent(title)
            "Study" -> generateStudyContent(title)
            "Health" -> generateHealthContent(title)
            else -> generateGeneralContent(title)
        }

        // Ensure content is never empty - add fallback content if needed
        return if (content.isBlank()) {
            generateFallbackContent(category, title)
        } else {
            content
        }
    }

    private fun generateFallbackContent(category: String, title: String): String {
        return """
        📝 $title

        Category: $category
        Created: ${java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date())}

        Content:
        • This is a sample note for the $category category
        • Generated automatically with random test data
        • Contains meaningful content for testing purposes

        Key Points:
        ✓ Always has content
        ✓ Never empty or blank
        ✓ Provides useful test data

        Notes:
        This note was created to ensure all generated notes have meaningful content.
        Perfect for testing the app's functionality with realistic data.
        """.trimIndent()
    }

    private fun generateWorkContent(title: String): String {
        val workContents = listOf(
            """
            📋 Meeting Agenda - ${title.replace("📋 ", "")}
            Date: ${java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date())}

            Discussion Points:
            • Project status updates and milestones
            • Budget review for Q${Random.nextInt(1, 5)} - $${Random.nextInt(50, 500)}K allocated
            • New client requirements and specifications
            • Team performance metrics and KPIs
            • Resource allocation and staffing needs

            Action Items:
            ✅ Complete design mockups (Due: ${Random.nextInt(1, 7)} days)
            ✅ Review code documentation and standards
            ⏳ Schedule client presentation for next week
            ⏳ Update project timeline and dependencies
            ⏳ Prepare quarterly performance report

            Attendees: ${Random.nextInt(5, 15)} team members
            Next Meeting: ${listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday").random()} ${Random.nextInt(9, 18)}:00
            Location: ${listOf("Conference Room A", "Virtual Meeting", "Main Office", "Client Site").random()}
            """.trimIndent(),

            """
            🚀 Project Status - ${listOf("Mobile App Development", "Web Platform Redesign", "API Integration", "Database Migration", "Cloud Infrastructure").random()}

            Current Progress:
            • Phase 1: ✅ Requirements Analysis (100% Complete)
            • Phase 2: ⏳ Development & Testing (${Random.nextInt(20, 90)}% Complete)
            • Phase 3: ⏳ Deployment & Launch (Planning Stage)
            • Phase 4: ⏳ Post-Launch Support (Scheduled)

            Team Performance:
            • Developers: ${Random.nextInt(3, 8)} active members
            • QA Engineers: ${Random.nextInt(2, 4)} testing specialists
            • Project Manager: 1 lead coordinator
            • Client Liaison: 1 communication specialist

            Current Challenges:
            • Technical complexity higher than initially estimated
            • Resource allocation needs adjustment for peak periods
            • Timeline may require revision due to scope changes
            • Integration testing revealing unexpected dependencies

            Upcoming Milestones:
            1. Complete core functionality development
            2. Conduct comprehensive system testing
            3. Prepare demo for stakeholder review
            4. Finalize deployment strategy

            Budget Status: $${Random.nextInt(50, 200)}K of $${Random.nextInt(200, 500)}K utilized
            """.trimIndent(),

            """
            💼 Client Project - ${listOf("TechCorp Solutions", "InnovateLab Systems", "DataSystems Inc", "CloudTech Enterprises", "DigitalFlow Corp").random()}

            Project Overview:
            • Client: Premium enterprise customer
            • Contract Value: $${Random.nextInt(100, 1000)}K
            • Duration: ${Random.nextInt(3, 18)} months
            • Deadline: ${Random.nextInt(1, 30)} days remaining

            Key Deliverables:
            ✅ Technical specification document (Completed)
            ✅ System architecture design (Approved)
            ⏳ Prototype demonstration (In Progress)
            ⏳ Cost estimation and timeline (Under Review)
            ⏳ Implementation roadmap (Pending)

            Technical Requirements:
            • Scalable cloud-based architecture
            • Enterprise-grade security compliance
            • Mobile-first responsive design
            • Real-time data processing capabilities
            • Integration with existing systems

            Success Metrics:
            • Performance: <2s response time
            • Availability: 99.9% uptime SLA
            • Security: SOC 2 Type II compliance
            • Scalability: Support 10K+ concurrent users

            Risk Assessment: ${listOf("Low", "Medium", "Medium-High").random()} risk level
            Client Satisfaction: ${Random.nextInt(8, 10)}/10 rating
            """.trimIndent(),

            """
            📊 Performance Review - ${listOf("Q1", "Q2", "Q3", "Q4").random()} ${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)}

            Team Achievements:
            ✅ Delivered ${Random.nextInt(3, 8)} major projects on time
            ✅ Maintained ${Random.nextInt(95, 99)}% client satisfaction rate
            ✅ Reduced development time by ${Random.nextInt(15, 35)}%
            ✅ Implemented ${Random.nextInt(5, 12)} process improvements

            Key Performance Indicators:
            • Project Delivery: ${Random.nextInt(85, 98)}% on-time completion
            • Code Quality: ${Random.nextInt(90, 99)}% test coverage
            • Client Retention: ${Random.nextInt(88, 96)}% renewal rate
            • Team Productivity: ${Random.nextInt(110, 140)}% of target

            Areas for Improvement:
            • Communication protocols during remote work
            • Documentation standards and maintenance
            • Cross-team collaboration efficiency
            • Technical debt management

            Goals for Next Quarter:
            1. Increase automation coverage to ${Random.nextInt(80, 95)}%
            2. Reduce bug resolution time by ${Random.nextInt(20, 40)}%
            3. Implement new development frameworks
            4. Expand team capabilities through training

            Budget Performance: ${Random.nextInt(92, 108)}% of allocated budget utilized
            """.trimIndent()
        )
        return workContents.random()
    }

    private fun generatePersonalContent(title: String): String {
        val personalContents = listOf(
            """
            🛒 Shopping List - ${title.replace("🛒 ", "")}
            Date: ${java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date())}

            Grocery Items:
            • ${listOf("Fresh fruits and vegetables", "Organic produce", "Seasonal vegetables").random()}
            • ${listOf("Dairy products (milk, cheese, yogurt)", "Plant-based alternatives", "Fresh dairy items").random()}
            • ${listOf("Whole grain bread and cereals", "Healthy snacks", "Protein sources").random()}
            • ${listOf("Cleaning supplies and detergents", "Personal care items", "Household essentials").random()}

            Household Needs:
            ✅ Kitchen supplies and utensils
            ⏳ Bathroom essentials and toiletries
            ⏳ Laundry detergent and fabric softener
            ⏳ Light bulbs and batteries

            Budget Breakdown:
            • Groceries: $${Random.nextInt(80, 150)}
            • Household items: $${Random.nextInt(30, 80)}
            • Personal care: $${Random.nextInt(20, 60)}
            • Total estimated: $${Random.nextInt(130, 290)}

            Preferred Stores:
            1. ${listOf("Whole Foods Market", "Trader Joe's", "Safeway", "Kroger").random()} - Main shopping
            2. ${listOf("Target", "Walmart", "Costco", "Local Market").random()} - Bulk items

            Shopping Tips:
            • Use reusable bags and containers
            • Check for weekly deals and coupons
            • Buy seasonal produce for better prices
            """.trimIndent(),

            """
            🏠 Home Improvement - ${listOf("Kitchen Renovation", "Garden Makeover", "Living Room Update", "Bathroom Remodel", "Home Office Setup").random()}

            Project Overview:
            • Start Date: ${Random.nextInt(1, 14)} days from now
            • Estimated Duration: ${Random.nextInt(2, 12)} weeks
            • Complexity Level: ${listOf("Beginner", "Intermediate", "Advanced").random()}

            Planning Phase:
            ✅ Research design ideas and inspiration
            ✅ Measure spaces and create floor plans
            ⏳ Get quotes from ${Random.nextInt(3, 6)} contractors
            ⏳ Choose color scheme and materials
            ⏳ Obtain necessary permits if required
            ⏳ Schedule installation and work phases

            Budget Allocation:
            • Materials: $${Random.nextInt(1000, 3000)}
            • Labor: $${Random.nextInt(500, 2000)}
            • Permits & Fees: $${Random.nextInt(100, 500)}
            • Contingency (15%): $${Random.nextInt(200, 800)}
            • Total Budget: $${Random.nextInt(1800, 6300)}

            Key Considerations:
            • Minimize disruption to daily routine
            • Ensure quality materials within budget
            • Coordinate with family schedule
            • Plan for temporary living arrangements if needed

            Expected Outcomes:
            • Increased home value by ${Random.nextInt(5, 20)}%
            • Improved functionality and aesthetics
            • Enhanced comfort and livability
            """.trimIndent(),

            """
            🎉 Event Planning - ${listOf("Birthday Celebration", "Anniversary Dinner", "Family Reunion", "Holiday Gathering", "Graduation Party").random()}

            Event Details:
            • Date: ${Random.nextInt(1, 45)} days from now
            • Time: ${Random.nextInt(1, 8)}:00 PM
            • Duration: ${Random.nextInt(3, 6)} hours
            • Expected Guests: ${Random.nextInt(15, 60)} people

            Venue Planning:
            ✅ Research and compare venue options
            ⏳ Book preferred location (${listOf("Home backyard", "Community center", "Restaurant", "Park pavilion").random()})
            ⏳ Arrange seating and table setup
            ⏳ Plan decorations and ambiance

            Catering & Menu:
            • Appetizers: ${listOf("Finger foods and dips", "Cheese and charcuterie", "Fresh fruit platter").random()}
            • Main Course: ${listOf("BBQ and grilled items", "Buffet-style dinner", "Catered meal").random()}
            • Desserts: ${listOf("Birthday cake and sweets", "Dessert bar", "Ice cream station").random()}
            • Beverages: ${listOf("Soft drinks and juices", "Coffee and tea", "Adult beverages").random()}

            Entertainment & Activities:
            • Music playlist and sound system
            • Games and activities for all ages
            • Photo booth or memory station
            • Special presentations or speeches

            Budget Planning:
            • Venue: $${Random.nextInt(100, 500)}
            • Food & Catering: $${Random.nextInt(300, 800)}
            • Decorations: $${Random.nextInt(50, 200)}
            • Entertainment: $${Random.nextInt(100, 300)}
            • Total: $${Random.nextInt(550, 1800)}

            To-Do Checklist:
            ⏳ Send invitations (${Random.nextInt(14, 21)} days before)
            ⏳ Confirm RSVPs and dietary restrictions
            ⏳ Purchase decorations and supplies
            ⏳ Prepare timeline for event day
            """.trimIndent()
        )
        return personalContents.random()
    }

    private fun generateTravelContent(title: String): String {
        val destinations = listOf(
            "Tokyo, Japan", "Paris, France", "New York, USA", "Bali, Indonesia", "London, UK",
            "Rome, Italy", "Barcelona, Spain", "Sydney, Australia", "Bangkok, Thailand", "Dubai, UAE",
            "Amsterdam, Netherlands", "Prague, Czech Republic", "Santorini, Greece", "Reykjavik, Iceland"
        )
        val destination = destinations.random()
        val duration = Random.nextInt(3, 21)

        return """
        ✈️ Travel Plan - $destination

        Trip Overview:
        • Destination: $destination
        • Duration: $duration days (${duration - 1} nights)
        • Travel Dates: ${Random.nextInt(1, 90)} days from now
        • Trip Type: ${listOf("Solo Adventure", "Romantic Getaway", "Family Vacation", "Business Trip", "Group Tour").random()}

        Detailed Itinerary:
        • Day 1-2: Arrival, check-in, and city orientation
          - Airport transfer and hotel check-in
          - Welcome dinner at local restaurant
          - Evening stroll through main attractions

        • Day 3-4: ${listOf("Cultural immersion and museums", "Nature exploration and hiking", "Food tours and culinary experiences", "Historical sites and landmarks").random()}
          - Guided tours of major attractions
          - Local cultural experiences
          - Photography opportunities

        • Day 5+: ${listOf("Shopping and leisure activities", "Adventure sports and outdoor activities", "Local neighborhood exploration", "Relaxation and spa treatments").random()}
          - Free time for personal interests
          - Optional day trips to nearby areas
          - Souvenir shopping and local markets

        Accommodation Details:
        • Type: ${listOf("5-Star Luxury Resort", "Boutique Design Hotel", "Cozy Bed & Breakfast", "Modern Airbnb", "Budget-Friendly Hostel").random()}
        • Location: ${listOf("City center with skyline views", "Beachfront with ocean access", "Mountain retreat with nature views", "Historic district with cultural charm", "Business district with modern amenities").random()}
        • Amenities: WiFi, breakfast, ${listOf("pool & spa", "gym & fitness", "restaurant & bar", "concierge service").random()}

        Transportation:
        • Flight: ${listOf("Economy class", "Premium economy", "Business class").random()} - $${Random.nextInt(400, 2000)}
        • Local Transport: ${listOf("Rental car", "Public transit passes", "Taxi/Uber budget", "Tour bus included").random()}
        • Airport Transfers: ${listOf("Included in package", "Private car service", "Shuttle bus", "Public transport").random()}

        Budget Breakdown:
        • Flights: $${Random.nextInt(500, 2500)} per person
        • Accommodation: $${Random.nextInt(100, 400)} per night
        • Meals: $${Random.nextInt(50, 150)} per day
        • Activities: $${Random.nextInt(200, 800)} total
        • Transportation: $${Random.nextInt(100, 500)} total
        • Shopping/Misc: $${Random.nextInt(200, 600)} total
        • Total Estimated: $${Random.nextInt(1500, 6000)} per person

        Essential Packing List:
        ✅ Travel documents (passport, visa, tickets)
        ✅ Travel insurance and emergency contacts
        ⏳ ${listOf("Lightweight summer clothing", "Warm winter layers", "Business casual attire", "Comfortable casual wear").random()}
        ⏳ Comfortable walking shoes and sandals
        ⏳ Camera equipment and extra batteries
        ⏳ Personal medications and first aid kit
        ⏳ Universal power adapter and chargers
        ⏳ Sunscreen, sunglasses, and hat

        Pre-Trip Checklist:
        ⏳ Book flights and accommodation
        ⏳ Research local customs and etiquette
        ⏳ Check weather forecast and pack accordingly
        ⏳ Notify bank of travel plans
        ⏳ Download offline maps and translation apps
        ⏳ Arrange pet/house sitting if needed

        Local Tips & Recommendations:
        • Best time to visit: ${listOf("Spring for mild weather", "Summer for festivals", "Fall for fewer crowds", "Winter for unique experiences").random()}
        • Must-try local cuisine: ${listOf("Street food tours", "Fine dining experiences", "Traditional markets", "Cooking classes").random()}
        • Cultural considerations: Respect local customs and dress codes
        • Safety tips: Keep copies of important documents
        """.trimIndent()
    }

    private fun generateRecipeContent(title: String): String {
        val cuisines = listOf("Italian", "Asian", "Mexican", "Mediterranean", "American", "French", "Indian", "Thai", "Greek", "Japanese")
        val cuisine = cuisines.random()
        val dishTypes = listOf("Pasta", "Stir-fry", "Soup", "Salad", "Curry", "Grilled", "Baked", "Roasted")
        val dishType = dishTypes.random()
        val prepTime = Random.nextInt(10, 60)
        val cookTime = Random.nextInt(15, 120)
        val servings = Random.nextInt(2, 8)

        return """
        🍽️ $cuisine $dishType Recipe - ${title.replace("🍽️ ", "")}

        Recipe Overview:
        • Cuisine Type: $cuisine
        • Difficulty Level: ${listOf("Beginner", "Intermediate", "Advanced").random()}
        • Prep Time: $prepTime minutes
        • Cook Time: $cookTime minutes
        • Total Time: ${prepTime + cookTime} minutes
        • Serves: $servings people
        • Dietary: ${listOf("Vegetarian friendly", "Gluten-free option", "Dairy-free", "High protein", "Low carb", "Heart healthy").random()}

        Ingredients List:
        Main Components:
        • ${listOf("1 lb chicken breast, diced", "2 cups fresh vegetables", "1 lb ground beef", "2 cups pasta", "1 whole fish fillet").random()}
        • ${listOf("2 tbsp olive oil", "3 cloves garlic, minced", "1 large onion, chopped", "2 tbsp butter").random()}
        • ${listOf("1 cup coconut milk", "2 cups chicken broth", "1 can diced tomatoes", "1 cup heavy cream").random()}

        Seasonings & Spices:
        • ${listOf("2 tsp cumin powder", "1 tbsp curry powder", "2 tsp paprika", "1 tsp oregano").random()}
        • ${listOf("Fresh basil leaves", "Cilantro for garnish", "Fresh thyme sprigs", "Parsley, chopped").random()}
        • Salt and black pepper to taste
        • ${listOf("1 tsp red pepper flakes", "2 bay leaves", "1 tbsp soy sauce", "1 tsp ginger paste").random()}

        Fresh Additions:
        • ${listOf("1 lemon, juiced", "2 limes, zested", "1 cup cherry tomatoes", "1 bell pepper, sliced").random()}
        • ${listOf("1/2 cup fresh herbs", "1 cup shredded cheese", "1/4 cup nuts or seeds", "1 avocado, sliced").random()}

        Step-by-Step Instructions:

        Preparation (${prepTime} minutes):
        1. Wash and prep all vegetables - dice, chop, and slice as needed
        2. Measure out all spices and seasonings into small bowls
        3. ${listOf("Marinate protein for enhanced flavor", "Soak grains or pasta if required", "Preheat oven to 375°F", "Heat large skillet over medium heat").random()}
        4. Gather all cooking utensils and serving dishes

        Cooking Process (${cookTime} minutes):
        5. ${listOf("Heat 2 tbsp oil in large pan over medium-high heat", "Preheat oven to 400°F and prepare baking dish", "Bring large pot of salted water to boil").random()}
        6. ${listOf("Cook protein until golden brown (8-10 minutes)", "Sauté vegetables until tender (5-7 minutes)", "Toast spices for 30 seconds until fragrant").random()}
        7. ${listOf("Add liquid ingredients and bring to simmer", "Combine all ingredients in baking dish", "Stir in sauce and seasonings").random()}
        8. ${listOf("Simmer covered for 20-25 minutes", "Bake uncovered for 30-35 minutes", "Stir-fry on high heat for 8-10 minutes").random()}
        9. ${listOf("Adjust seasoning and add fresh herbs", "Let rest for 5 minutes before serving", "Garnish with fresh ingredients").random()}

        Serving Suggestions:
        • Serve hot with ${listOf("steamed rice or quinoa", "crusty bread or naan", "fresh salad greens", "roasted vegetables").random()}
        • Garnish with ${listOf("fresh herbs and lemon wedges", "grated cheese and cracked pepper", "toasted nuts and seeds", "sliced avocado and lime").random()}
        • Pair with ${listOf("crisp white wine", "light red wine", "sparkling water with lime", "herbal tea").random()}

        Chef's Professional Tips:
        • ${listOf("Always taste and adjust seasoning before serving", "Use fresh, high-quality ingredients for best results", "Don't overcrowd the pan when cooking proteins").random()}
        • ${listOf("Let meat rest after cooking for juicier results", "Save pasta water for thinning sauces", "Toast spices before adding for deeper flavor").random()}
        • ${listOf("Prep all ingredients before starting to cook", "Use a meat thermometer for perfect doneness", "Fresh herbs added at the end brighten the dish").random()}

        Storage & Reheating:
        • Refrigerate leftovers for up to ${Random.nextInt(3, 5)} days in airtight container
        • ${listOf("Freezer friendly for up to 3 months", "Best enjoyed fresh, doesn't freeze well", "Can be made ahead and reheated").random()}
        • Reheat gently to preserve texture and flavor

        Nutritional Highlights:
        • Estimated calories: ${Random.nextInt(300, 600)} per serving
        • Rich in ${listOf("protein and fiber", "vitamins and minerals", "healthy fats", "antioxidants").random()}
        • ${listOf("Heart-healthy ingredients", "Good source of iron", "High in vitamin C", "Contains probiotics").random()}

        Recipe Rating: ${"⭐".repeat(Random.nextInt(4, 6))} (${Random.nextInt(85, 98)}/100)
        Difficulty: ${"👨‍🍳".repeat(Random.nextInt(1, 4))}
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
