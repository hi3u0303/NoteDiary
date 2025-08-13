package com.example.notediary.data

import java.util.*

data class FilterCriteria(
    val category: String = "All", // "All", "Work", "Personal", "Other", or specific category name
    val priority: Priority? = null, // null means all priorities
    val favoritesOnly: Boolean = false,
    val pinnedOnly: Boolean = false,
    val withReminders: Boolean = false,
    val withAudio: Boolean = false,
    val dateRange: DateRange = DateRange.ALL
) {
    
    enum class DateRange {
        ALL,
        TODAY,
        THIS_WEEK,
        THIS_MONTH
    }
    
    companion object {
        fun getDefault(): FilterCriteria {
            return FilterCriteria()
        }
        
        fun getDateRangeStart(dateRange: DateRange): Long? {
            val calendar = Calendar.getInstance()
            return when (dateRange) {
                DateRange.ALL -> null
                DateRange.TODAY -> {
                    calendar.set(Calendar.HOUR_OF_DAY, 0)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    calendar.timeInMillis
                }
                DateRange.THIS_WEEK -> {
                    calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
                    calendar.set(Calendar.HOUR_OF_DAY, 0)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    calendar.timeInMillis
                }
                DateRange.THIS_MONTH -> {
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    calendar.set(Calendar.HOUR_OF_DAY, 0)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    calendar.timeInMillis
                }
            }
        }
        
        fun getDateRangeEnd(dateRange: DateRange): Long? {
            val calendar = Calendar.getInstance()
            return when (dateRange) {
                DateRange.ALL -> null
                DateRange.TODAY -> {
                    calendar.set(Calendar.HOUR_OF_DAY, 23)
                    calendar.set(Calendar.MINUTE, 59)
                    calendar.set(Calendar.SECOND, 59)
                    calendar.set(Calendar.MILLISECOND, 999)
                    calendar.timeInMillis
                }
                DateRange.THIS_WEEK -> {
                    calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek + 6)
                    calendar.set(Calendar.HOUR_OF_DAY, 23)
                    calendar.set(Calendar.MINUTE, 59)
                    calendar.set(Calendar.SECOND, 59)
                    calendar.set(Calendar.MILLISECOND, 999)
                    calendar.timeInMillis
                }
                DateRange.THIS_MONTH -> {
                    calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
                    calendar.set(Calendar.HOUR_OF_DAY, 23)
                    calendar.set(Calendar.MINUTE, 59)
                    calendar.set(Calendar.SECOND, 59)
                    calendar.set(Calendar.MILLISECOND, 999)
                    calendar.timeInMillis
                }
            }
        }
    }
}
