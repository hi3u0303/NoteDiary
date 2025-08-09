package com.example.notediary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.notediary.data.OnboardingData

class OnboardingFragment : Fragment() {
    
    private lateinit var onboardingImage: ImageView
    private lateinit var titleText: TextView
    private lateinit var descriptionText: TextView
    
    companion object {
        private const val ARG_DATA = "onboarding_data"

        fun newInstance(data: OnboardingData): OnboardingFragment {
            val fragment = OnboardingFragment()
            val args = Bundle()
            args.putInt("imageRes", data.imageRes)
            args.putString("title", data.title)
            args.putString("description", data.description)
            fragment.arguments = args
            return fragment
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_onboarding, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initViews(view)
        setupContent()
    }
    
    private fun initViews(view: View) {
        onboardingImage = view.findViewById(R.id.onboardingImage)
        titleText = view.findViewById(R.id.titleText)
        descriptionText = view.findViewById(R.id.descriptionText)
    }
    
    private fun setupContent() {
        arguments?.let { args ->
            val imageRes = args.getInt("imageRes")

            // Set image only
            onboardingImage.setImageResource(imageRes)

            // Hide text views
            titleText.visibility = View.GONE
            descriptionText.visibility = View.GONE
        }
    }
}
