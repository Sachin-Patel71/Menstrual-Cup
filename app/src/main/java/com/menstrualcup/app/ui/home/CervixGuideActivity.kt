package com.menstrualcup.app.ui.home

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.menstrualcup.app.R
import com.menstrualcup.app.databinding.ActivityCervixGuideBinding

class CervixGuideActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCervixGuideBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCervixGuideBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnGetRecommendation.setOnClickListener {
            val selectedId = binding.rgCervix.checkedRadioButtonId
            if (selectedId == -1) return@setOnClickListener

            binding.cardResult.visibility = View.VISIBLE
            
            when (selectedId) {
                R.id.rbLow -> {
                    binding.tvResultTitle.text = "Low Cervix Detected 📏"
                    binding.tvResultDesc.text = "You should look for 'Short' or 'Petite' cups. Avoid long cups as the stem might poke out and cause discomfort. Some brands offer specific 'Low Cervix' versions."
                }
                R.id.rbMedium -> {
                    binding.tvResultTitle.text = "Average Cervix Detected 📏"
                    binding.tvResultDesc.text = "Most standard-sized cups will work perfectly for you! You have the widest range of options. If the stem feels too long, you can usually trim it slightly."
                }
                R.id.rbHigh -> {
                    binding.tvResultTitle.text = "High Cervix Detected 📏"
                    binding.tvResultDesc.text = "Look for 'Long' or 'Classic' cups. Shorter cups may travel up too high and become difficult to reach for removal. A cup with a longer stem or body is ideal for you."
                }
            }
            
            
            binding.root.post {
                binding.root.fullScroll(View.FOCUS_DOWN)
            }
        }
    }
}
