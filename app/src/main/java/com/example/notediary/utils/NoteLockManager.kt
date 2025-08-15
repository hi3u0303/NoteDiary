package com.example.notediary.utils

import com.example.notediary.data.Note
import java.security.MessageDigest

object NoteLockManager {
    
    /**
     * Check if a note is locked
     */
    fun isNoteLocked(note: Note): Boolean {
        return note.isLocked && !note.lockPin.isNullOrEmpty()
    }
    
    /**
     * Set PIN for a note
     */
    fun setNotePin(note: Note, pin: String): Note {
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            throw IllegalArgumentException("PIN must be exactly 4 digits")
        }
        
        val hashedPin = hashPin(pin)
        return note.copy(
            isLocked = true,
            lockPin = hashedPin
        )
    }
    
    /**
     * Remove PIN from a note
     */
    fun removeNotePin(note: Note): Note {
        return note.copy(
            isLocked = false,
            lockPin = null
        )
    }
    
    /**
     * Verify PIN for a note
     */
    fun verifyNotePin(note: Note, pin: String): Boolean {
        if (!isNoteLocked(note)) {
            return true // Note is not locked, so verification passes
        }
        
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            return false
        }
        
        val hashedPin = hashPin(pin)
        return hashedPin == note.lockPin
    }
    
    /**
     * Change PIN for a note
     */
    fun changeNotePin(note: Note, currentPin: String, newPin: String): Note? {
        if (!verifyNotePin(note, currentPin)) {
            return null // Current PIN is incorrect
        }
        
        return setNotePin(note, newPin)
    }
    
    /**
     * Hash PIN using SHA-256
     */
    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(pin.toByteArray())
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
    
    /**
     * Validate PIN format
     */
    fun isValidPin(pin: String): Boolean {
        return pin.length == 4 && pin.all { it.isDigit() }
    }
}

/**
 * Dialog for entering PIN for note lock/unlock
 */
class NotePinDialog(
    private val context: android.content.Context,
    private val mode: PinDialogMode,
    private val onPinEntered: (String) -> Unit,
    private val onCancel: () -> Unit = {}
) {

    enum class PinDialogMode {
        SET_PIN,        // Setting new PIN
        CONFIRM_PIN,    // Confirming new PIN
        VERIFY_PIN,     // Verifying existing PIN
        CHANGE_PIN      // Changing existing PIN
    }

    private var dialog: androidx.appcompat.app.AlertDialog? = null
    private var currentPin = ""
    private lateinit var pinDots: List<android.view.View>
    private lateinit var tvDialogTitle: android.widget.TextView
    private lateinit var tvDialogSubtitle: android.widget.TextView
    private lateinit var tvErrorMessage: android.widget.TextView

    fun show() {
        val dialogView = android.view.LayoutInflater.from(context)
            .inflate(com.example.notediary.R.layout.dialog_note_pin, null)

        initViews(dialogView)
        setupKeypad(dialogView)
        updateUI()

        dialog = androidx.appcompat.app.AlertDialog.Builder(context)
            .setView(dialogView)
            .setCancelable(true)
            .setOnCancelListener { onCancel() }
            .create()

        dialog?.show()
    }

    private fun initViews(dialogView: android.view.View) {
        tvDialogTitle = dialogView.findViewById(com.example.notediary.R.id.tvDialogTitle)
        tvDialogSubtitle = dialogView.findViewById(com.example.notediary.R.id.tvDialogSubtitle)
        tvErrorMessage = dialogView.findViewById(com.example.notediary.R.id.tvErrorMessage)

        pinDots = listOf(
            dialogView.findViewById(com.example.notediary.R.id.pinDot1),
            dialogView.findViewById(com.example.notediary.R.id.pinDot2),
            dialogView.findViewById(com.example.notediary.R.id.pinDot3),
            dialogView.findViewById(com.example.notediary.R.id.pinDot4)
        )
    }

    private fun setupKeypad(dialogView: android.view.View) {
        val numberButtons = listOf(
            dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btn0),
            dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btn1),
            dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btn2),
            dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btn3),
            dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btn4),
            dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btn5),
            dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btn6),
            dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btn7),
            dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btn8),
            dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btn9)
        )

        numberButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                addDigit(index.toString())
            }
        }

        dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btnDelete).setOnClickListener {
            removeDigit()
        }

        dialogView.findViewById<android.widget.Button>(com.example.notediary.R.id.btnCancel).setOnClickListener {
            dialog?.dismiss()
            onCancel()
        }
    }

    private fun updateUI() {
        when (mode) {
            PinDialogMode.SET_PIN -> {
                tvDialogTitle.text = "Set PIN"
                tvDialogSubtitle.text = "Enter 4-digit PIN"
            }
            PinDialogMode.CONFIRM_PIN -> {
                tvDialogTitle.text = "Confirm PIN"
                tvDialogSubtitle.text = "Enter PIN again"
            }
            PinDialogMode.VERIFY_PIN -> {
                tvDialogTitle.text = "Enter PIN"
                tvDialogSubtitle.text = "Enter PIN to unlock"
            }
            PinDialogMode.CHANGE_PIN -> {
                tvDialogTitle.text = "Change PIN"
                tvDialogSubtitle.text = "Enter new PIN"
            }
        }
    }

    private fun addDigit(digit: String) {
        if (currentPin.length < 4) {
            currentPin += digit
            updatePinDots()

            if (currentPin.length == 4) {
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    onPinEntered(currentPin)
                    dialog?.dismiss()
                }, 200)
            }
        }
    }

    private fun removeDigit() {
        if (currentPin.isNotEmpty()) {
            currentPin = currentPin.dropLast(1)
            updatePinDots()
            hideError()
        }
    }

    private fun updatePinDots() {
        pinDots.forEachIndexed { index, dot ->
            if (index < currentPin.length) {
                dot.setBackgroundResource(com.example.notediary.R.drawable.pin_dot_filled)
            } else {
                dot.setBackgroundResource(com.example.notediary.R.drawable.pin_dot_empty)
            }
        }
    }

    fun showError(message: String) {
        tvErrorMessage.text = message
        tvErrorMessage.visibility = android.view.View.VISIBLE
        currentPin = ""
        updatePinDots()

        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            hideError()
        }, 3000)
    }

    private fun hideError() {
        tvErrorMessage.visibility = android.view.View.GONE
    }

    fun dismiss() {
        dialog?.dismiss()
    }
}
