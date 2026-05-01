package com.menstrualcup.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.databinding.ActivityPinLockBinding
import com.menstrualcup.app.ui.home.HomeActivity

class PinLockActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPinLockBinding
    private lateinit var sessionManager: SessionManager
    private var isSettingNewPin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPinLockBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        isSettingNewPin = intent.getBooleanExtra("set_new_pin", false)

        if (isSettingNewPin) {
            binding.tvPinTitle.text = "Set a 4-Digit PIN"
            binding.btnUnlock.text = "Save PIN"
        }

        binding.btnUnlock.setOnClickListener {
            val pin = binding.etPin.text.toString()
            if (pin.length < 4) {
                binding.tilPin.error = "PIN must be 4 digits"
                return@setOnClickListener
            }

            if (isSettingNewPin) {
                sessionManager.saveAppPin(pin)
                Toast.makeText(this, "App lock enabled! 🔒", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                val savedPin = sessionManager.getAppPin()
                if (pin == savedPin) {
                    startActivity(Intent(this, HomeActivity::class.java))
                    finish()
                } else {
                    binding.tilPin.error = "Incorrect PIN"
                }
            }
        }
    }
}
