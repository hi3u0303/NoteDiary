package com.example.notediary.animation

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.RecyclerView

/**
 * Staggered animation for RecyclerView items
 * Each item animates in with a slight delay creating a wave effect
 */
class StaggeredItemAnimator : DefaultItemAnimator() {

    private var animationDelay = 50L // Delay between each item animation
    private val animatingItems = mutableSetOf<RecyclerView.ViewHolder>()

    override fun animateAdd(holder: RecyclerView.ViewHolder): Boolean {
        // Calculate delay based on position
        val position = holder.adapterPosition
        val delay = if (position >= 0) position * animationDelay else 0L

        // Start from below and scaled down
        holder.itemView.translationY = holder.itemView.height.toFloat()
        holder.itemView.alpha = 0f
        holder.itemView.scaleX = 0.7f
        holder.itemView.scaleY = 0.7f
        holder.itemView.rotation = 5f // Slight rotation for effect

        animatingItems.add(holder)

        // Create staggered animation
        val translateY = PropertyValuesHolder.ofFloat("translationY", holder.itemView.height.toFloat(), 0f)
        val alpha = PropertyValuesHolder.ofFloat("alpha", 0f, 1f)
        val scaleX = PropertyValuesHolder.ofFloat("scaleX", 0.7f, 1f)
        val scaleY = PropertyValuesHolder.ofFloat("scaleY", 0.7f, 1f)
        val rotation = PropertyValuesHolder.ofFloat("rotation", 5f, 0f)

        val animator = ObjectAnimator.ofPropertyValuesHolder(
            holder.itemView, translateY, alpha, scaleX, scaleY, rotation
        )
        
        animator.duration = addDuration
        animator.startDelay = delay
        animator.interpolator = android.view.animation.OvershootInterpolator(0.8f)
        
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                animatingItems.remove(holder)
                dispatchAddFinished(holder)
            }
        })
        
        animator.start()
        return true
    }

    override fun animateRemove(holder: RecyclerView.ViewHolder): Boolean {
        animatingItems.add(holder)

        // Animate out with rotation and scale
        val translateY = PropertyValuesHolder.ofFloat("translationY", 0f, -holder.itemView.height.toFloat())
        val alpha = PropertyValuesHolder.ofFloat("alpha", 1f, 0f)
        val scaleX = PropertyValuesHolder.ofFloat("scaleX", 1f, 0.3f)
        val scaleY = PropertyValuesHolder.ofFloat("scaleY", 1f, 0.3f)
        val rotation = PropertyValuesHolder.ofFloat("rotation", 0f, 15f)

        val animator = ObjectAnimator.ofPropertyValuesHolder(
            holder.itemView, translateY, alpha, scaleX, scaleY, rotation
        )
        
        animator.duration = removeDuration
        animator.interpolator = android.view.animation.AccelerateInterpolator()
        
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                animatingItems.remove(holder)
                dispatchRemoveFinished(holder)
            }
        })
        
        animator.start()
        return true
    }

    override fun animateChange(
        oldHolder: RecyclerView.ViewHolder,
        newHolder: RecyclerView.ViewHolder,
        fromLeft: Int,
        fromTop: Int,
        toLeft: Int,
        toTop: Int
    ): Boolean {
        if (oldHolder == newHolder) {
            return animateMove(oldHolder, fromLeft, fromTop, toLeft, toTop)
        }

        if (oldHolder != null) {
            animateRemove(oldHolder)
        }
        if (newHolder != null) {
            animateAdd(newHolder)
        }
        
        return true
    }

    override fun animateMove(
        holder: RecyclerView.ViewHolder,
        fromX: Int,
        fromY: Int,
        toX: Int,
        toY: Int
    ): Boolean {
        val deltaX = toX - fromX
        val deltaY = toY - fromY
        
        if (deltaX == 0 && deltaY == 0) {
            dispatchMoveFinished(holder)
            return false
        }

        animatingItems.add(holder)

        holder.itemView.translationX = -deltaX.toFloat()
        holder.itemView.translationY = -deltaY.toFloat()

        val translateX = PropertyValuesHolder.ofFloat("translationX", -deltaX.toFloat(), 0f)
        val translateY = PropertyValuesHolder.ofFloat("translationY", -deltaY.toFloat(), 0f)

        val animator = ObjectAnimator.ofPropertyValuesHolder(holder.itemView, translateX, translateY)
        animator.duration = moveDuration
        animator.interpolator = android.view.animation.DecelerateInterpolator()
        
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                animatingItems.remove(holder)
                dispatchMoveFinished(holder)
            }
        })
        
        animator.start()
        return true
    }

    /**
     * Set the delay between each item animation
     */
    fun setStaggerDelay(delay: Long) {
        this.animationDelay = delay
    }

    override fun isRunning(): Boolean {
        return super.isRunning() || animatingItems.isNotEmpty()
    }
}
