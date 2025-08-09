package com.example.notediary.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.notediary.R
import com.example.notediary.data.CalendarDay
import java.text.SimpleDateFormat
import java.util.*

class CalendarAdapter(
    private val onDayClick: (CalendarDay) -> Unit,
    private val onDayLongClick: (CalendarDay) -> Unit
) : RecyclerView.Adapter<CalendarAdapter.CalendarDayViewHolder>() {

    private var _calendarDays = listOf<CalendarDay>()
    val calendarDays: List<CalendarDay> get() = _calendarDays
    private var selectedPosition = -1

    fun updateCalendarDays(days: List<CalendarDay>) {
        _calendarDays = days
        notifyDataSetChanged()
    }

    fun selectDay(position: Int) {
        val oldPosition = selectedPosition
        selectedPosition = position
        if (oldPosition != -1) {
            notifyItemChanged(oldPosition)
        }
        if (selectedPosition != -1) {
            notifyItemChanged(selectedPosition)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CalendarDayViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_calendar_day, parent, false)
        return CalendarDayViewHolder(view)
    }

    override fun onBindViewHolder(holder: CalendarDayViewHolder, position: Int) {
        holder.bind(_calendarDays[position], position == selectedPosition)
    }

    override fun getItemCount(): Int = _calendarDays.size

    inner class CalendarDayViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val dayNumber: TextView = itemView.findViewById(R.id.tv_day_number)
        private val dayContainer: View = itemView.findViewById(R.id.day_container)
        private val noteIndicators: LinearLayout = itemView.findViewById(R.id.ll_note_indicators)
        private val dot1: View = itemView.findViewById(R.id.dot_1)
        private val dot2: View = itemView.findViewById(R.id.dot_2)
        private val dot3: View = itemView.findViewById(R.id.dot_3)
        private val iconReminder: ImageView = itemView.findViewById(R.id.icon_reminder)
        private val moreIndicator: TextView = itemView.findViewById(R.id.tv_more_indicator)

        fun bind(calendarDay: CalendarDay, isSelected: Boolean) {
            dayNumber.text = calendarDay.dayNumber.toString()
            
            // Set text color and background based on month and selection
            when {
                isSelected -> {
                    dayNumber.setTextColor(ContextCompat.getColor(itemView.context, R.color.white))
                    dayContainer.isSelected = true
                    dayContainer.isActivated = false
                }
                calendarDay.isToday -> {
                    dayNumber.setTextColor(ContextCompat.getColor(itemView.context, android.R.color.holo_blue_bright))
                    dayContainer.isActivated = true
                    dayContainer.isSelected = false
                }
                !calendarDay.isCurrentMonth -> {
                    dayNumber.setTextColor(ContextCompat.getColor(itemView.context, R.color.text_disabled))
                    dayContainer.isActivated = false
                    dayContainer.isSelected = false
                }
                else -> {
                    dayNumber.setTextColor(ContextCompat.getColor(itemView.context, R.color.text_primary))
                    dayContainer.isActivated = false
                    dayContainer.isSelected = false
                }
            }

            // Show note indicators
            setupNoteIndicators(calendarDay)

            // Set click listeners
            itemView.setOnClickListener {
                onDayClick(calendarDay)
                selectDay(adapterPosition)
            }

            itemView.setOnLongClickListener {
                onDayLongClick(calendarDay)
                true
            }
        }

        private fun setupNoteIndicators(calendarDay: CalendarDay) {
            // Hide all indicators first
            dot1.visibility = View.GONE
            dot2.visibility = View.GONE
            dot3.visibility = View.GONE
            iconReminder.visibility = View.GONE
            moreIndicator.visibility = View.GONE

            val noteCount = calendarDay.noteCount
            val hasReminders = calendarDay.hasReminders()

            // Show reminder icon if there are reminders
            if (hasReminders) {
                iconReminder.visibility = View.VISIBLE
            }

            // Show note indicators
            when {
                noteCount == 0 -> {
                    // No notes, all indicators hidden (except reminder if exists)
                }
                noteCount == 1 -> {
                    dot1.visibility = View.VISIBLE
                }
                noteCount == 2 -> {
                    dot1.visibility = View.VISIBLE
                    dot2.visibility = View.VISIBLE
                }
                noteCount == 3 -> {
                    dot1.visibility = View.VISIBLE
                    dot2.visibility = View.VISIBLE
                    dot3.visibility = View.VISIBLE
                }
                noteCount > 3 -> {
                    dot1.visibility = View.VISIBLE
                    dot2.visibility = View.VISIBLE
                    dot3.visibility = View.VISIBLE
                    moreIndicator.visibility = View.VISIBLE
                    moreIndicator.text = "+${noteCount - 3}"
                }
            }
        }
    }
}
