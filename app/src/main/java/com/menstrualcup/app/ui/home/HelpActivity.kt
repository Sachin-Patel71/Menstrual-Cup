package com.menstrualcup.app.ui.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.menstrualcup.app.databinding.ActivityHelpBinding

class HelpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHelpBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHelpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        setupContactListeners()
        setupFaqListeners()
    }

    private fun setupContactListeners() {
        binding.cardCallDoctor.setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL)
            intent.data = Uri.parse("tel:+1800362867")
            startActivity(intent)
        }

        binding.cardEmailDoctor.setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:support@menstrualcup.app")
                putExtra(Intent.EXTRA_SUBJECT, "Medical Inquiry - Menstrual Cup App")
            }
            startActivity(Intent.createChooser(intent, "Send Email"))
        }
    }

    private fun setupFaqListeners() {
        binding.faq1.setOnClickListener {
            toggleVisibility(binding.ans1)
        }
        binding.faq2.setOnClickListener {
            toggleVisibility(binding.ans2)
        }
    }

    private fun toggleVisibility(view: View) {
        view.visibility = if (view.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }
}
