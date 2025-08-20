package com.example.notediary.animation

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.RecyclerView

/**
 * Custom ItemAnimator for RecyclerView with slide-in effects
 * Provides smooth animations when items are added, removed, or changed
 */
class SlideInItemAnimator : DefaultItemAnimator() {

    override fun animateAdd(holder: RecyclerView.ViewHolder): Boolean {
        // Start from below the screen
        holder.itemView.translationY = holder.itemView.height.toFloat()
        holder.itemView.alpha = 0f
        holder.itemView.scaleX = 0.8f
        holder.itemView.scaleY = 0.8f

        // Animate to normal position
        val translateY = PropertyValuesHolder.ofFloat("translationY", holder.itemView.height.toFloat(), 0f)
        val alpha = PropertyValuesHolder.ofFloat("alpha", 0f, 1f)
        val scaleX = PropertyValuesHolder.ofFloat("scaleX", 0.8f, 1f)
        val scaleY = PropertyValuesHolder.ofFloat("scaleY", 0.8f, 1f)

        val animator = ObjectAnimator.ofPropertyValuesHolder(holder.itemView, translateY, alpha, scaleX, scaleY)
        animator.duration = addDuration
        animator.interpolator = android.view.animation.DecelerateInterpolator()
        
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                dispatchAddFinished(holder)
            }
        })
        
        animator.start()
        return true
    }

    override fun animateRemove(holder: RecyclerView.ViewHolder): Boolean {
        // Animate out to the right
        val translateX = PropertyValuesHolder.ofFloat("translationX", 0f, holder.itemView.width.toFloat())
        val alpha = PropertyValuesHolder.ofFloat("alpha", 1f, 0f)
        val scaleX = PropertyValuesHolder.ofFloat("scaleX", 1f, 0.8f)
        val scaleY = PropertyValuesHolder.ofFloat("scaleY", 1f, 0.8f)

        val animator = ObjectAnimator.ofPropertyValuesHolder(holder.itemView, translateX, alpha, scaleX, scaleY)
        animator.duration = removeDuration
        animator.interpolator = android.view.animation.AccelerateInterpolator()
        
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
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
            // Same holder, just animate position change
            return animateMove(oldHolder, fromLeft, fromTop, toLeft, toTop)
        }

        // Different holders, animate old out and new in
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

        holder.itemView.translationX = -deltaX.toFloat()
        holder.itemView.translationY = -deltaY.toFloat()

        val translateX = PropertyValuesHolder.ofFloat("translationX", -deltaX.toFloat(), 0f)
        val translateY = PropertyValuesHolder.ofFloat("translationY", -deltaY.toFloat(), 0f)

        val animator = ObjectAnimator.ofPropertyValuesHolder(holder.itemView, translateX, translateY)
        animator.duration = moveDuration
        animator.interpolator = android.view.animation.DecelerateInterpolator()
        
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                dispatchMoveFinished(holder)
            }
        })
        
        animator.start()
        return true
    }
}
