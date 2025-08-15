package com.example.notediary

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.notediary.utils.PinManager

class PinLockActivity : AppCompatActivity() {
    
    private lateinit var tvPinTitle: TextView
    private lateinit var tvPinSubtitle: TextView
    private lateinit var tvErrorMessage: TextView
    private lateinit var pinDots: List<View>
    private lateinit var pinManager: PinManager
    private lateinit var btnEnter: Button
    
    private var currentPin = ""
    private var pinMode = PinMode.VERIFY
    private var firstPin = ""
    
    private val handler = Handler(Looper.getMainLooper())
    private var lockoutRunnable: Runnable? = null
    
    enum class PinMode {
        VERIFY,     // Verify existing PIN
        SETUP,      // Set up new PIN
        CONFIRM,    // Confirm new PIN
        CHANGE_CURRENT, // Enter current PIN to change
        CHANGE_NEW  // Enter new PIN
    }
    
    companion object {
        const val EXTRA_PIN_MODE = "pin_mode"
        const val MODE_VERIFY = "verify"
        const val MODE_SETUP = "setup"
        const val MODE_CHANGE = "change"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pin_lock)
        
        // Hide action bar
        supportActionBar?.hide()
        
        pinManager = PinManager.getInstance(this)
        
        initViews()
        setupMode()
        setupKeypad()
        
        checkLockoutStatus()
    }
    
    private fun initViews() {
        tvPinTitle = findViewById(R.id.tvPinTitle)
        tvPinSubtitle = findViewById(R.id.tvPinSubtitle)
        tvErrorMessage = findViewById(R.id.tvErrorMessage)
        btnEnter = findViewById(R.id.btnEnter)

        pinDots = listOf(
            findViewById(R.id.pinDot1),
            findViewById(R.id.pinDot2),
            findViewById(R.id.pinDot3),
            findViewById(R.id.pinDot4)
        )
    }
    
    private fun setupMode() {
        val mode = intent.getStringExtra(EXTRA_PIN_MODE) ?: MODE_VERIFY
        
        when (mode) {
            MODE_VERIFY -> {
                pinMode = PinMode.VERIFY
                tvPinTitle.text = getString(R.string.pin_lock_title)
                tvPinSubtitle.text = getString(R.string.pin_enter_4_digits)
            }
            MODE_SETUP -> {
                pinMode = PinMode.SETUP
                tvPinTitle.text = getString(R.string.pin_setup_title)
                tvPinSubtitle.text = getString(R.string.pin_enter_4_digits)
            }
            MODE_CHANGE -> {
                pinMode = PinMode.CHANGE_CURRENT
                tvPinTitle.text = getString(R.string.pin_change)
                tvPinSubtitle.text = getString(R.string.pin_enter_current)
            }
        }
    }
    
    private fun setupKeypad() {
        val numberButtons = listOf(
            findViewById<Button>(R.id.btn0),
            findViewById<Button>(R.id.btn1),
            findViewById<Button>(R.id.btn2),
            findViewById<Button>(R.id.btn3),
            findViewById<Button>(R.id.btn4),
            findViewById<Button>(R.id.btn5),
            findViewById<Button>(R.id.btn6),
            findViewById<Button>(R.id.btn7),
            findViewById<Button>(R.id.btn8),
            findViewById<Button>(R.id.btn9)
        )
        
        numberButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                addDigit(index.toString())
            }
        }
        
        findViewById<Button>(R.id.btnDelete).setOnClickListener {
            removeDigit()
        }

        btnEnter.setOnClickListener {
            if (currentPin.length == 4) {
                processPinInput()
            }
        }

        // Long press on Enter button to show forgot PIN option (only in VERIFY mode)
        btnEnter.setOnLongClickListener {
            if (pinMode == PinMode.VERIFY) {
                showForgotPinDialog()
                true
            } else {
                false
            }
        }
    }
    
    private fun addDigit(digit: String) {
        if (currentPin.length < 4) {
            currentPin += digit
            updatePinDots()
            updateEnterButton()
        }
    }
    
    private fun removeDigit() {
        if (currentPin.isNotEmpty()) {
            currentPin = currentPin.dropLast(1)
            updatePinDots()
            updateEnterButton()
            hideError()
        }
    }
    
    private fun updatePinDots() {
        pinDots.forEachIndexed { index, dot ->
            if (index < currentPin.length) {
                dot.setBackgroundResource(R.drawable.pin_dot_filled)
            } else {
                dot.setBackgroundResource(R.drawable.pin_dot_empty)
            }
        }
    }

    private fun updateEnterButton() {
        btnEnter.isEnabled = currentPin.length == 4
    }
    
    private fun processPinInput() {
        when (pinMode) {
            PinMode.VERIFY -> verifyPin()
            PinMode.SETUP -> setupNewPin()
            PinMode.CONFIRM -> confirmNewPin()
            PinMode.CHANGE_CURRENT -> verifyCurrentPin()
            PinMode.CHANGE_NEW -> setupNewPin()
        }
    }
    
    private fun verifyPin() {
        if (pinManager.verifyPin(currentPin)) {
            // PIN verified successfully
            setResult(RESULT_OK)
            finish()
        } else {
            showError(getString(R.string.pin_incorrect))
            clearPin()
            
            if (pinManager.isLockedOut()) {
                showLockoutMessage()
            }
        }
    }
    
    private fun setupNewPin() {
        if (pinMode == PinMode.SETUP || pinMode == PinMode.CHANGE_NEW) {
            firstPin = currentPin
            pinMode = PinMode.CONFIRM
            tvPinTitle.text = getString(R.string.pin_confirm_title)
            tvPinSubtitle.text = getString(R.string.pin_confirm_4_digits)
            clearPin()
        }
    }
    
    private fun confirmNewPin() {
        if (currentPin == firstPin) {
            if (pinManager.setupPin(currentPin)) {
                Toast.makeText(this, getString(R.string.pin_setup_success), Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
            } else {
                showError("Failed to set up PIN")
                clearPin()
            }
        } else {
            showError(getString(R.string.pin_mismatch))
            // Reset to setup mode
            pinMode = PinMode.SETUP
            tvPinTitle.text = getString(R.string.pin_setup_title)
            tvPinSubtitle.text = getString(R.string.pin_enter_4_digits)
            clearPin()
        }
    }
    
    private fun verifyCurrentPin() {
        if (pinManager.verifyPin(currentPin)) {
            // Current PIN verified, now ask for new PIN
            pinMode = PinMode.CHANGE_NEW
            tvPinTitle.text = getString(R.string.pin_change)
            tvPinSubtitle.text = getString(R.string.pin_enter_new)
            clearPin()
        } else {
            showError(getString(R.string.pin_incorrect))
            clearPin()
        }
    }
    
    private fun clearPin() {
        currentPin = ""
        updatePinDots()
        updateEnterButton()
    }
    
    private fun showError(message: String) {
        tvErrorMessage.text = message
        tvErrorMessage.visibility = View.VISIBLE
        
        // Hide error after 3 seconds
        handler.postDelayed({ hideError() }, 3000)
    }
    
    private fun hideError() {
        tvErrorMessage.visibility = View.GONE
    }
    
    private fun checkLockoutStatus() {
        if (pinManager.isLockedOut()) {
            showLockoutMessage()
        }
    }
    
    private fun showLockoutMessage() {
        val remainingTime = pinManager.getRemainingLockoutTime()
        val message = "Too many failed attempts. Try again in ${remainingTime}s"
        
        tvErrorMessage.text = message
        tvErrorMessage.visibility = View.VISIBLE
        
        // Update countdown
        lockoutRunnable = object : Runnable {
            override fun run() {
                val remaining = pinManager.getRemainingLockoutTime()
                if (remaining > 0) {
                    tvErrorMessage.text = "Too many failed attempts. Try again in ${remaining}s"
                    handler.postDelayed(this, 1000)
                } else {
                    hideError()
                }
            }
        }
        handler.post(lockoutRunnable!!)
    }

    private fun showForgotPinDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.pin_forgot))
            .setMessage(getString(R.string.pin_reset_warning))
            .setPositiveButton(getString(R.string.pin_ok)) { _, _ ->
                pinManager.resetPin()
                Toast.makeText(this, getString(R.string.pin_removed_success), Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
            }
            .setNegativeButton(getString(R.string.pin_cancel), null)
            .show()
    }

    override fun onDestroy() {
        super.onDestroy()
        lockoutRunnable?.let { handler.removeCallbacks(it) }
    }
    
    override fun onBackPressed() {
        if (pinMode == PinMode.VERIFY) {
            // Don't allow back press when verifying PIN for app access
            return
        }
        super.onBackPressed()
    }
}
