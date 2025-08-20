package com.example.notediary.ui

import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.widget.Toolbar
import com.example.notediary.R
import com.example.notediary.base.BaseActivity
import com.example.notediary.utils.LanguageManager

class SettingsActivity : BaseActivity() {

    companion object {
        private const val REQUEST_PIN_SETUP = 1001
        private const val REQUEST_PIN_CHANGE = 1002
        private const val REQUEST_PIN_DISABLE = 1003
    }

    private lateinit var toolbar: Toolbar
    private lateinit var notificationItem: LinearLayout
    private lateinit var languageItem: LinearLayout
    private lateinit var lockItem: LinearLayout
    private lateinit var rateUsItem: LinearLayout
    private lateinit var reviewCommentsItem: LinearLayout
    private lateinit var requestFeatureItem: LinearLayout
    private lateinit var privacyPolicyItem: LinearLayout
    private lateinit var shareAppItem: LinearLayout
    private lateinit var versionItem: LinearLayout

    private lateinit var notificationSwitch: Switch
    private lateinit var languageText: TextView
    private lateinit var versionText: TextView
    
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        // Enable edge-to-edge with dark icons disabled (light icons like MainActivity)
        com.example.notediary.utils.SystemBars.enableEdgeToEdge(this, lightStatusBar = false)

        initViews()
        setupToolbar()
        setupPreferences()
        setupClickListeners()
        loadSettings()
    }

    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)

        // Apply status bar margin to toolbar so it sits below status bar
        com.example.notediary.utils.SystemBars.applyStatusBarMargin(toolbar)

        notificationItem = findViewById(R.id.notification_item)
        languageItem = findViewById(R.id.language_item)
        lockItem = findViewById(R.id.lock_item)
        rateUsItem = findViewById(R.id.rate_us_item)
        reviewCommentsItem = findViewById(R.id.review_comments_item)
        requestFeatureItem = findViewById(R.id.request_feature_item)
        privacyPolicyItem = findViewById(R.id.privacy_policy_item)
        shareAppItem = findViewById(R.id.share_app_item)
        versionItem = findViewById(R.id.version_item)

        notificationSwitch = findViewById(R.id.notification_switch)
        languageText = findViewById(R.id.language_text)
        versionText = findViewById(R.id.version_text)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = getString(R.string.settings_title)
        }
    }

    private fun setupPreferences() {
        sharedPreferences = getSharedPreferences("app_settings", MODE_PRIVATE)
    }

    private fun setupClickListeners() {
        notificationSwitch.setOnCheckedChangeListener { _, isChecked ->
            saveNotificationSetting(isChecked)
        }

        languageItem.setOnClickListener {
            showLanguageSelectionDialog()
        }

        lockItem.setOnClickListener {
            openLockSettings()
        }
        
        rateUsItem.setOnClickListener {
            openPlayStore()
        }
        
        reviewCommentsItem.setOnClickListener {
            openPlayStoreReviews()
        }
        
        requestFeatureItem.setOnClickListener {
            sendFeatureRequest()
        }
        
        privacyPolicyItem.setOnClickListener {
            openPrivacyPolicy()
        }
        
        shareAppItem.setOnClickListener {
            shareApp()
        }
    }

    private fun loadSettings() {
        // Load notification setting
        val notificationsEnabled = sharedPreferences.getBoolean("notifications", true)
        notificationSwitch.isChecked = notificationsEnabled

        // Update language text
        updateLanguageText()

        // Set app version
        try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            versionText.text = packageInfo.versionName
        } catch (e: Exception) {
            versionText.text = "1.0.0"
        }
    }



    private fun saveNotificationSetting(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean("notifications", enabled)
            .apply()
    }

    private fun openLockSettings() {
        val pinManager = com.example.notediary.utils.PinManager.getInstance(this)

        if (pinManager.isPinEnabled()) {
            // PIN is already enabled, show options to change or disable
            showPinOptionsDialog(pinManager)
        } else {
            // PIN is not enabled, show option to enable
            showEnablePinDialog(pinManager)
        }
    }

    private fun showEnablePinDialog(pinManager: com.example.notediary.utils.PinManager) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.pin_settings))
            .setMessage("Enable PIN lock to secure your notes?")
            .setPositiveButton(getString(R.string.pin_enable)) { _, _ ->
                startPinSetup()
            }
            .setNegativeButton(getString(R.string.pin_cancel), null)
            .show()
    }

    private fun showPinOptionsDialog(pinManager: com.example.notediary.utils.PinManager) {
        val options = arrayOf(
            getString(R.string.pin_change),
            getString(R.string.pin_disable)
        )

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.pin_settings))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> startPinChange()
                    1 -> showDisablePinDialog(pinManager)
                }
            }
            .setNegativeButton(getString(R.string.pin_cancel), null)
            .show()
    }

    private fun showDisablePinDialog(pinManager: com.example.notediary.utils.PinManager) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.pin_disable))
            .setMessage("Are you sure you want to disable PIN lock?")
            .setPositiveButton(getString(R.string.pin_ok)) { _, _ ->
                startPinDisable()
            }
            .setNegativeButton(getString(R.string.pin_cancel), null)
            .show()
    }

    private fun startPinSetup() {
        val intent = android.content.Intent(this, com.example.notediary.PinLockActivity::class.java)
        intent.putExtra(com.example.notediary.PinLockActivity.EXTRA_PIN_MODE,
                       com.example.notediary.PinLockActivity.MODE_SETUP)
        startActivityForResult(intent, REQUEST_PIN_SETUP)
    }

    private fun startPinChange() {
        val intent = android.content.Intent(this, com.example.notediary.PinLockActivity::class.java)
        intent.putExtra(com.example.notediary.PinLockActivity.EXTRA_PIN_MODE,
                       com.example.notediary.PinLockActivity.MODE_CHANGE)
        startActivityForResult(intent, REQUEST_PIN_CHANGE)
    }

    private fun startPinDisable() {
        val intent = android.content.Intent(this, com.example.notediary.PinLockActivity::class.java)
        intent.putExtra(com.example.notediary.PinLockActivity.EXTRA_PIN_MODE,
                       com.example.notediary.PinLockActivity.MODE_VERIFY)
        startActivityForResult(intent, REQUEST_PIN_DISABLE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (resultCode == RESULT_OK) {
            val pinManager = com.example.notediary.utils.PinManager.getInstance(this)

            when (requestCode) {
                REQUEST_PIN_SETUP -> {
                    android.widget.Toast.makeText(this, getString(R.string.pin_setup_success),
                                                 android.widget.Toast.LENGTH_SHORT).show()
                }
                REQUEST_PIN_CHANGE -> {
                    android.widget.Toast.makeText(this, getString(R.string.pin_changed_success),
                                                 android.widget.Toast.LENGTH_SHORT).show()
                }
                REQUEST_PIN_DISABLE -> {
                    // Disable PIN after successful verification
                    pinManager.setPinEnabled(false)
                    android.widget.Toast.makeText(this, getString(R.string.pin_lock_disabled),
                                                 android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun openPlayStore() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
            startActivity(intent)
        } catch (e: Exception) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName"))
            startActivity(intent)
        }
    }

    private fun openPlayStoreReviews() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName&showAllReviews=true"))
            startActivity(intent)
        } catch (e: Exception) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName&showAllReviews=true"))
            startActivity(intent)
        }
    }

    private fun sendFeatureRequest() {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, arrayOf("support@notediary.com"))
            putExtra(Intent.EXTRA_SUBJECT, "Feature Request - NoteDiary")
            putExtra(Intent.EXTRA_TEXT, "Hi,\n\nI would like to request a new feature:\n\n")
        }
        
        try {
            startActivity(Intent.createChooser(intent, "Send feature request"))
        } catch (e: Exception) {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Email not available")
                .setMessage("Please install an email app to send feature requests.")
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun openPrivacyPolicy() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://notediary.com/privacy-policy"))
        try {
            startActivity(intent)
        } catch (e: Exception) {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Privacy Policy")
                .setMessage("Privacy policy will be available online soon.")
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun shareApp() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Check out NoteDiary!")
            putExtra(Intent.EXTRA_TEXT,
                "I'm using NoteDiary for my notes and drawings. It's amazing! " +
                "Download it from: https://play.google.com/store/apps/details?id=$packageName")
        }
        startActivity(Intent.createChooser(shareIntent, "Share NoteDiary"))
    }

    private fun showLanguageSelectionDialog() {
        val languageManager = LanguageManager.getInstance()
        val supportedLanguages = languageManager.getSupportedLanguages()
        val languageNames = supportedLanguages.map { it.second }.toTypedArray()
        val languageCodes = supportedLanguages.map { it.first }

        val currentLanguage = getCurrentLanguage()
        val selectedIndex = languageCodes.indexOf(currentLanguage)

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.language_selection_title))
            .setSingleChoiceItems(languageNames, selectedIndex) { dialog, which ->
                val selectedLanguageCode = languageCodes[which]
                if (selectedLanguageCode != currentLanguage) {
                    // Change language and recreate activity
                    changeLanguage(selectedLanguageCode)
                }
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun updateLanguageText() {
        val languageManager = LanguageManager.getInstance()
        val currentLanguage = getCurrentLanguage()
        val displayName = languageManager.getLanguageDisplayName(currentLanguage)
        languageText.text = displayName
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
