package com.example.notediary.utils

import android.app.Activity
import android.view.View

/**
 * Safe findViewById that throws a descriptive error if view is not found
 */
fun <T : View> Activity.safefindViewById(id: Int, viewName: String? = null): T {
    val view = findViewById<T>(id)
    if (view == null) {
        val name = viewName ?: "View with id $id"
        throw IllegalStateException("$name not found in layout ${this::class.simpleName}")
    }
    return view
}

/**
 * Safe findViewById that returns null instead of throwing
 */
fun <T : View> Activity.findViewByIdOrNull(id: Int): T? {
    return try {
        findViewById<T>(id)
    } catch (e: Exception) {
        null
    }
}

/**
 * Safe findViewById for ViewGroup
 */
fun <T : View> View.safeChildViewById(id: Int, viewName: String? = null): T {
    val view = findViewById<T>(id)
    if (view == null) {
        val name = viewName ?: "View with id $id"
        throw IllegalStateException("$name not found in ViewGroup")
    }
    return view
}

/**
 * Safe findViewById for ViewGroup that returns null instead of throwing
 */
fun <T : View> View.findChildViewByIdOrNull(id: Int): T? {
    return try {
        findViewById<T>(id)
    } catch (e: Exception) {
        null
    }
}
