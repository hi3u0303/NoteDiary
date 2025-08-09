package com.example.notediary.ui

import androidx.recyclerview.widget.RecyclerView
import android.view.View

class FlowLayoutManager : RecyclerView.LayoutManager() {
    
    override fun generateDefaultLayoutParams(): RecyclerView.LayoutParams {
        return RecyclerView.LayoutParams(
            RecyclerView.LayoutParams.WRAP_CONTENT,
            RecyclerView.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onLayoutChildren(recycler: RecyclerView.Recycler, state: RecyclerView.State) {
        if (itemCount == 0) {
            detachAndScrapAttachedViews(recycler)
            return
        }

        detachAndScrapAttachedViews(recycler)

        var currentX = paddingLeft
        var currentY = paddingTop
        var maxHeightInRow = 0

        for (i in 0 until itemCount) {
            val view = recycler.getViewForPosition(i)
            addView(view)
            measureChildWithMargins(view, 0, 0)

            val viewWidth = getDecoratedMeasuredWidth(view)
            val viewHeight = getDecoratedMeasuredHeight(view)

            // Check if we need to move to next row
            if (currentX + viewWidth > width - paddingRight && currentX > paddingLeft) {
                currentX = paddingLeft
                currentY += maxHeightInRow + 8 // 8dp spacing between rows
                maxHeightInRow = 0
            }

            // Layout the view
            layoutDecorated(view, currentX, currentY, currentX + viewWidth, currentY + viewHeight)

            currentX += viewWidth + 8 // 8dp spacing between items
            maxHeightInRow = maxOf(maxHeightInRow, viewHeight)
        }
    }

    override fun canScrollVertically(): Boolean = false
    override fun canScrollHorizontally(): Boolean = false

    override fun isAutoMeasureEnabled(): Boolean = true
}
