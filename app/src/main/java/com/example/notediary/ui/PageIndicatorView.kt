package com.example.notediary.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.notediary.R

class PageIndicatorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.indicator_active)
        style = Paint.Style.FILL
    }

    private val inactivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.indicator_inactive)
        style = Paint.Style.FILL
    }

    private var dotRadius = 3f  // Smaller inactive dots
    private var activeWidth = 20f
    private var activeHeight = 6f  // Smaller height for active rectangle
    private var dotSpacing = 3f  // Much closer spacing between indicators
    private var pageCount = 3
    private var currentPage = 0

    init {
        val density = context.resources.displayMetrics.density
        dotRadius = 3f * density  // Smaller dots for inactive (6dp diameter)
        activeWidth = 20f * density  // Rectangle width for active (20dp)
        activeHeight = 6f * density  // Smaller rectangle height for active (6dp)
        dotSpacing = 3f * density  // Much closer spacing between indicators (3dp)
    }

    fun setPageCount(count: Int) {
        pageCount = count
        requestLayout()
        invalidate()
    }

    fun setCurrentPage(page: Int) {
        if (page != currentPage && page in 0 until pageCount) {
            currentPage = page
            invalidate()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // Calculate width considering the active rectangle width and inactive dot diameter
        val maxWidth = maxOf(dotRadius * 2, activeWidth)
        val totalWidth = (pageCount - 1) * (dotRadius * 2) + activeWidth + (pageCount - 1) * dotSpacing
        val height = maxOf(dotRadius * 2, activeHeight)
        setMeasuredDimension(totalWidth.toInt(), height.toInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerY = height / 2f
        var currentX = 0f

        for (i in 0 until pageCount) {
            val paint = if (i == currentPage) activePaint else inactivePaint

            if (i == currentPage) {
                // Draw rectangle for active indicator
                val left = currentX
                val top = centerY - activeHeight / 2
                val right = currentX + activeWidth
                val bottom = centerY + activeHeight / 2
                val cornerRadius = activeHeight / 2  // Make it rounded rectangle
                canvas.drawRoundRect(left, top, right, bottom, cornerRadius, cornerRadius, paint)
                currentX += activeWidth
            } else {
                // Draw circle for inactive indicator
                val centerX = currentX + dotRadius
                canvas.drawCircle(centerX, centerY, dotRadius, paint)
                currentX += dotRadius * 2
            }

            if (i < pageCount - 1) {
                currentX += dotSpacing
            }
        }
    }
}
