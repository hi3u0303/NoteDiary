package com.example.notediary

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.fragment.app.Fragment
import com.example.notediary.data.OnboardingData

class OnboardingLayeredFragment : Fragment() {

    private lateinit var onboardingImage: ImageView
    
    companion object {
        fun newInstance(data: OnboardingData): OnboardingLayeredFragment {
            val fragment = OnboardingLayeredFragment()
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
        return inflater.inflate(R.layout.fragment_onboarding_layered, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initViews(view)
        setupContent()
    }
    
    private fun initViews(view: View) {
        onboardingImage = view.findViewById(R.id.onboardingImage)
    }
    
    private fun setupContent() {
        arguments?.let { args ->
            val imageRes = args.getInt("imageRes")

            // Set single onboarding image directly
            onboardingImage.setImageResource(imageRes)
        }
    }
}
