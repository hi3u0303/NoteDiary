package com.example.notediary.ui

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.example.notediary.R

class SettingsActivity : AppCompatActivity() {

    private lateinit var toolbar: Toolbar
    private lateinit var languageItem: LinearLayout
    private lateinit var notificationItem: LinearLayout
    private lateinit var lockItem: LinearLayout
    private lateinit var rateUsItem: LinearLayout
    private lateinit var reviewCommentsItem: LinearLayout
    private lateinit var requestFeatureItem: LinearLayout
    private lateinit var privacyPolicyItem: LinearLayout
    private lateinit var shareAppItem: LinearLayout
    private lateinit var versionItem: LinearLayout
    
    private lateinit var languageText: TextView
    private lateinit var notificationSwitch: Switch
    private lateinit var versionText: TextView
    
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        
        initViews()
        setupToolbar()
        setupPreferences()
        setupClickListeners()
        loadSettings()
    }

    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        languageItem = findViewById(R.id.language_item)
        notificationItem = findViewById(R.id.notification_item)
        lockItem = findViewById(R.id.lock_item)
        rateUsItem = findViewById(R.id.rate_us_item)
        reviewCommentsItem = findViewById(R.id.review_comments_item)
        requestFeatureItem = findViewById(R.id.request_feature_item)
        privacyPolicyItem = findViewById(R.id.privacy_policy_item)
        shareAppItem = findViewById(R.id.share_app_item)
        versionItem = findViewById(R.id.version_item)
        
        languageText = findViewById(R.id.language_text)
        notificationSwitch = findViewById(R.id.notification_switch)
        versionText = findViewById(R.id.version_text)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            title = "Setting"
        }
    }

    private fun setupPreferences() {
        sharedPreferences = getSharedPreferences("app_settings", MODE_PRIVATE)
    }

    private fun setupClickListeners() {
        languageItem.setOnClickListener {
            showLanguageDialog()
        }
        
        notificationSwitch.setOnCheckedChangeListener { _, isChecked ->
            saveNotificationSetting(isChecked)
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
        // Load language setting
        val currentLanguage = sharedPreferences.getString("language", "English") ?: "English"
        languageText.text = currentLanguage
        
        // Load notification setting
        val notificationsEnabled = sharedPreferences.getBoolean("notifications", true)
        notificationSwitch.isChecked = notificationsEnabled
        
        // Set app version
        try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            versionText.text = packageInfo.versionName
        } catch (e: Exception) {
            versionText.text = "1.0.0"
        }
    }

    private fun showLanguageDialog() {
        val languages = arrayOf("English", "Tiếng Việt", "中文", "Español", "Français")
        val currentLanguage = sharedPreferences.getString("language", "English") ?: "English"
        val currentIndex = languages.indexOf(currentLanguage)
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Select Language")
            .setSingleChoiceItems(languages, currentIndex) { dialog, which ->
                val selectedLanguage = languages[which]
                saveLanguageSetting(selectedLanguage)
                languageText.text = selectedLanguage
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveLanguageSetting(language: String) {
        sharedPreferences.edit()
            .putString("language", language)
            .apply()
    }

    private fun saveNotificationSetting(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean("notifications", enabled)
            .apply()
    }

    private fun openLockSettings() {
        // TODO: Implement lock settings (PIN, Pattern, Fingerprint)
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Lock Settings")
            .setMessage("Lock settings feature will be available in the next update.")
            .setPositiveButton("OK", null)
            .show()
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

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
