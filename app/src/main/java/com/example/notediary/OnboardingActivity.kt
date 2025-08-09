package com.example.notediary

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import android.widget.Button
import android.widget.ImageView
import com.example.notediary.ui.PageIndicatorView
import com.example.notediary.data.OnboardingData

class OnboardingActivity : AppCompatActivity() {

    private lateinit var backgroundImage: ImageView
    private lateinit var viewPager: ViewPager2
    private lateinit var actionButton: Button
    private lateinit var pageIndicator: PageIndicatorView
    private lateinit var sharedPreferences: SharedPreferences

    companion object {
        const val PREF_NAME = "app_preferences"
        const val KEY_FIRST_TIME = "is_first_time"
    }
    
    private val onboardingData = listOf(
        OnboardingData(
            R.drawable.img_onboard1,
            "Organize notes easily",
            "Keep your thoughts organized with our intuitive note-taking system"
        ),
        OnboardingData(
            R.drawable.img_onboard2,
            "Organize notes easily",
            "Categorize and search through your notes effortlessly"
        ),
        OnboardingData(
            R.drawable.img_onboard3,
            "Never lose a note",
            "Your notes are safely stored and always accessible"
        )
    )
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding_improved)

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

        initViews()
        setupViewPager()
        setupPageIndicator()
        setupActionButton()
    }
    
    private fun initViews() {
        backgroundImage = findViewById(R.id.backgroundImage)
        viewPager = findViewById(R.id.viewPager)
        actionButton = findViewById(R.id.actionButton)
        pageIndicator = findViewById(R.id.pageIndicator)
    }
    
    private fun setupViewPager() {
        val adapter = OnboardingPagerAdapter(this)
        viewPager.adapter = adapter

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateBackgroundImage(position)
                pageIndicator.setCurrentPage(position)
                updateActionButton(position)
            }
        })
    }

    private fun updateBackgroundImage(position: Int) {
        // Update background image (bg_onboard1, bg_onboard2, bg_onboard3)
        val backgroundImageRes = when (position) {
            0 -> R.drawable.bg_onboard1
            1 -> R.drawable.bg_onboard2
            2 -> R.drawable.bg_onboard3
            else -> R.drawable.bg_onboard1
        }
        backgroundImage.setImageResource(backgroundImageRes)
    }
    
    private fun setupPageIndicator() {
        pageIndicator.setPageCount(onboardingData.size)
        pageIndicator.setCurrentPage(0)
    }
    
    private fun setupActionButton() {
        actionButton.setOnClickListener {
            val currentPosition = viewPager.currentItem
            if (currentPosition < onboardingData.size - 1) {
                // Go to next page
                viewPager.currentItem = currentPosition + 1
            } else {
                // Mark onboarding as completed
                sharedPreferences.edit()
                    .putBoolean(KEY_FIRST_TIME, false)
                    .apply()

                // Navigate to main activity
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        }
    }
    
    private fun updateActionButton(position: Int) {
        if (position == onboardingData.size - 1) {
            actionButton.text = "Start"
        } else {
            actionButton.text = "Next"
        }
    }

    inner class OnboardingPagerAdapter(fragmentActivity: FragmentActivity) :
        FragmentStateAdapter(fragmentActivity) {

        override fun getItemCount(): Int = onboardingData.size

        override fun createFragment(position: Int): Fragment {
            return OnboardingLayeredFragment.newInstance(onboardingData[position])
        }
    }
}
