package com.menstrualcup.app.ui.home

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.menstrualcup.app.data.api.RetrofitClient
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.databinding.ActivityCycleAnalysisBinding
import kotlinx.coroutines.launch

class CycleAnalysisActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCycleAnalysisBinding
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCycleAnalysisBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        
        binding.btnBack.setOnClickListener { finish() }
        
        fetchAnalysis()
    }

    private fun fetchAnalysis() {
        val token = "Bearer ${sessionManager.getToken()}"
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.getCycleAnalysis(token)
                if (response.isSuccessful && response.body() != null) {
                    val data = response.body()!!
                    
                    binding.tvStatus.text = data.status.uppercase()
                    binding.tvAnalysisMessage.text = data.message
                    binding.tvAvgLength.text = data.avgLength?.toString() ?: "--"
                    binding.tvVariation.text = data.variation ?: "--"
                    
                } else {
                    Toast.makeText(this@CycleAnalysisActivity, "Failed to analyze data", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@CycleAnalysisActivity, "Network error", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
