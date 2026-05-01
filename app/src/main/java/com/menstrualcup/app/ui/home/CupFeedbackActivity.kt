package com.menstrualcup.app.ui.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.menstrualcup.app.data.api.RetrofitClient
import com.menstrualcup.app.data.model.CupFeedbackRequest
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.databinding.ActivityCupFeedbackBinding
import kotlinx.coroutines.launch

class CupFeedbackActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCupFeedbackBinding
    private lateinit var sessionManager: SessionManager

    
    private var usedCup = false
    private var insertionEase = 0
    private var removalEase = 0
    private var comfortLevel = 0
    private var issues = ""

    private var currentStep = 1
    private var currentRating = -1

    private fun setupRatingListeners() {
        val ratings = listOf(binding.tvRating1, binding.tvRating2, binding.tvRating3, binding.tvRating4, binding.tvRating5)
        ratings.forEachIndexed { index, textView ->
            textView.setOnClickListener {
                currentRating = index + 1
                ratings.forEach { it.alpha = 0.4f }
                textView.alpha = 1.0f
                when (currentRating) {
                    1 -> binding.tvRatingLabel.text = "1 - Very Difficult" 
                    2 -> binding.tvRatingLabel.text = "2 - Difficult"
                    3 -> binding.tvRatingLabel.text = "3 - Neutral"
                    4 -> binding.tvRatingLabel.text = "4 - Easy"
                    5 -> binding.tvRatingLabel.text = "5 - Very Easy"
                }
                
                
                val contextLabels = getContextLabels()
                binding.tvRatingLabel.text = "${currentRating} - ${contextLabels[currentRating-1]}"
            }
        }
    }

    private fun getContextLabels(): List<String> {
        return if (currentStep == 5) {
            listOf("Very Uncomfortable", "Uncomfortable", "Neutral", "Comfortable", "Very Comfortable")
        } else {
            listOf("Very Difficult", "Difficult", "Neutral", "Easy", "Very Easy")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCupFeedbackBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        setupRatingListeners()

        val skipStep1 = intent.getBooleanExtra("SKIP_STEP_1", false)
        if (skipStep1) {
            usedCup = true
            currentStep = 2
        } else {
            currentStep = 1
        }

        updateUI()

        binding.btnYes.setOnClickListener {
            usedCup = true
            currentStep = 2
            updateUI()
        }

        binding.btnNo.setOnClickListener {
            usedCup = false
            currentStep = -1 
            updateUI()
        }

        binding.btnNextRating.setOnClickListener {
            if (currentRating == -1) {
                Toast.makeText(this, "Please select a rating", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val rating = currentRating

            when (currentStep) {
                2 -> {
                    insertionEase = rating
                    currentStep = 3
                }
                3 -> {
                    removalEase = rating
                    currentStep = 4
                }
                5 -> {
                    comfortLevel = rating
                    submitFeedback()
                    return@setOnClickListener
                }
            }
            currentRating = -1
            listOf(binding.tvRating1, binding.tvRating2, binding.tvRating3, binding.tvRating4, binding.tvRating5).forEach { it.alpha = 1.0f }
            binding.tvRatingLabel.text = "Select an option above"
            updateUI()
        }

        binding.btnNextIssues.setOnClickListener {
            issues = binding.etIssues.text.toString()
            currentStep = 5
            updateUI()
        }

        binding.btnShop.setOnClickListener {
            val url = "https://example.com/cup-merch"
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse(url)
            startActivity(intent)
            finish()
        }

        binding.btnFinishMerch.setOnClickListener {
            finish()
        }
    }

    private fun updateUI() {
        binding.llUsedCup.visibility = View.GONE
        binding.llRating.visibility = View.GONE
        binding.llIssues.visibility = View.GONE
        binding.llMerch.visibility = View.GONE

        when (currentStep) {
            -1 -> {
                binding.tvTitle.text = "Try a Menstrual Cup"
                binding.tvQuestion.visibility = View.GONE
                binding.llMerch.visibility = View.VISIBLE
            }
            1 -> {
                binding.tvTitle.text = "Cup Check-in"
                binding.tvQuestion.text = "Did you use your menstrual cup today?"
                binding.llUsedCup.visibility = View.VISIBLE
            }
            2 -> {
                binding.tvQuestion.text = "How was the Ease of Insertion?"
                binding.llRating.visibility = View.VISIBLE
            }
            3 -> {
                binding.tvQuestion.text = "How was the Ease of Removal?"
                binding.llRating.visibility = View.VISIBLE
            }
            4 -> {
                binding.tvQuestion.text = "Did you face any other issues?"
                binding.llIssues.visibility = View.VISIBLE
            }
            5 -> {
                binding.tvQuestion.text = "How would you rate the Comfort Level?"
                binding.llRating.visibility = View.VISIBLE
                binding.btnNextRating.text = "Submit Feedback"
            }
        }
    }

    private fun submitFeedback() {
        binding.llRating.visibility = View.GONE
        binding.tvQuestion.text = "Submitting your feedback..."

        val request = CupFeedbackRequest(
            usedCup = usedCup,
            insertionEase = insertionEase,
            removalEase = removalEase,
            comfortLevel = comfortLevel,
            otherIssues = issues
        )

        val token = "Bearer ${sessionManager.getToken()}"

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.submitFeedback(token, request)
                if (response.isSuccessful) {
                    Toast.makeText(this@CupFeedbackActivity, "Feedback submitted! Thank you.", Toast.LENGTH_LONG).show()
                    finish()
                } else {
                    Toast.makeText(this@CupFeedbackActivity, "Failed to submit feedback", Toast.LENGTH_SHORT).show()
                    finish()
                }
            } catch (e: Exception) {
                Toast.makeText(this@CupFeedbackActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
