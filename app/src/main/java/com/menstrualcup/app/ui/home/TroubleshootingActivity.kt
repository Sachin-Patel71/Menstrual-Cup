package com.menstrualcup.app.ui.home

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.menstrualcup.app.databinding.ActivityTroubleshootingBinding

class TroubleshootingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTroubleshootingBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTroubleshootingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.cardLeaking.setOnClickListener {
            toggleVisibility(binding.tvSolutionLeaking)
        }

        binding.cardInsertion.setOnClickListener {
            toggleVisibility(binding.tvSolutionInsertion)
        }

        binding.cardRemoval.setOnClickListener {
            toggleVisibility(binding.tvSolutionRemoval)
        }
    }

    private fun toggleVisibility(view: View) {
        if (view.visibility == View.VISIBLE) {
            view.visibility = View.GONE
        } else {
            view.visibility = View.VISIBLE
        }
    }
}
