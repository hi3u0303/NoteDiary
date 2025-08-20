package com.example.notediary.animation

import android.animation.ValueAnimator
import android.view.View
import androidx.recyclerview.widget.RecyclerView

/**
 * Scroll-based animator for RecyclerView items
 * Animates items based on their scroll position
 */
class RecyclerViewScrollAnimator(private val recyclerView: RecyclerView) {

    private var isAnimationEnabled = true
    private val animationDuration = 300L

    init {
        setupScrollListener()
    }

    private fun setupScrollListener() {
        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                
                if (!isAnimationEnabled) return
                
                // Animate visible items based on scroll direction
                animateVisibleItems(dy)
            }
        })
    }

    private fun animateVisibleItems(scrollDirection: Int) {
        val layoutManager = recyclerView.layoutManager ?: return
        
        for (i in 0 until recyclerView.childCount) {
            val child = recyclerView.getChildAt(i)
            val position = recyclerView.getChildAdapterPosition(child)
            
            if (position == RecyclerView.NO_POSITION) continue
            
            // Calculate animation based on scroll direction
            when {
                scrollDirection > 0 -> animateItemOnScrollDown(child, i)
                scrollDirection < 0 -> animateItemOnScrollUp(child, i)
            }
        }
    }

    private fun animateItemOnScrollDown(view: View, index: Int) {
        // Parallax effect - items move at different speeds
        val parallaxFactor = 0.3f + (index * 0.1f)
        
        view.animate()
            .translationY(view.translationY + (10f * parallaxFactor))
            .alpha(0.9f)
            .scaleX(0.98f)
            .scaleY(0.98f)
            .setDuration(100)
            .withEndAction {
                // Reset to normal state
                view.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(200)
                    .start()
            }
            .start()
    }

    private fun animateItemOnScrollUp(view: View, index: Int) {
        // Bounce effect when scrolling up
        val bounceScale = 1.05f - (index * 0.01f)
        
        view.animate()
            .scaleX(bounceScale)
            .scaleY(bounceScale)
            .alpha(1f)
            .setDuration(150)
            .withEndAction {
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(100)
                    .start()
            }
            .start()
    }

    /**
     * Animate smooth scroll to position
     */
    fun smoothScrollToPosition(position: Int, withAnimation: Boolean = true) {
        if (!withAnimation) {
            recyclerView.scrollToPosition(position)
            return
        }

        // Custom smooth scroll with animation
        val layoutManager = recyclerView.layoutManager ?: return
        val targetView = layoutManager.findViewByPosition(position)
        
        if (targetView != null) {
            // Target is visible, animate to it
            val targetY = targetView.y
            animateScrollToY(targetY)
        } else {
            // Target not visible, scroll normally then animate
            recyclerView.smoothScrollToPosition(position)
        }
    }

    private fun animateScrollToY(targetY: Float) {
        val currentScrollY = recyclerView.scrollY.toFloat()
        
        ValueAnimator.ofFloat(currentScrollY, targetY).apply {
            duration = animationDuration
            interpolator = android.view.animation.DecelerateInterpolator()
            
            addUpdateListener { animator ->
                val animatedValue = animator.animatedValue as Float
                recyclerView.scrollY = animatedValue.toInt()
            }
            
            start()
        }
    }

    /**
     * Animate all visible items with wave effect
     */
    fun animateWaveEffect() {
        for (i in 0 until recyclerView.childCount) {
            val child = recyclerView.getChildAt(i)
            val delay = i * 50L
            
            child.alpha = 0.5f
            child.scaleX = 0.9f
            child.scaleY = 0.9f
            
            child.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(delay)
                .setDuration(300)
                .setInterpolator(android.view.animation.OvershootInterpolator())
                .start()
        }
    }

    /**
     * Animate items appearing from bottom
     */
    fun animateItemsFromBottom() {
        for (i in 0 until recyclerView.childCount) {
            val child = recyclerView.getChildAt(i)
            val delay = i * 100L
            
            child.translationY = child.height.toFloat()
            child.alpha = 0f
            
            child.animate()
                .translationY(0f)
                .alpha(1f)
                .setStartDelay(delay)
                .setDuration(400)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
        }
    }

    /**
     * Enable or disable scroll animations
     */
    fun setAnimationEnabled(enabled: Boolean) {
        isAnimationEnabled = enabled
    }

    /**
     * Reset all item animations to default state
     */
    fun resetAllAnimations() {
        for (i in 0 until recyclerView.childCount) {
            val child = recyclerView.getChildAt(i)
            child.animate().cancel()
            child.translationY = 0f
            child.translationX = 0f
            child.alpha = 1f
            child.scaleX = 1f
            child.scaleY = 1f
            child.rotation = 0f
        }
    }
}
