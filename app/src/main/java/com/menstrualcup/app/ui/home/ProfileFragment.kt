package com.menstrualcup.app.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.menstrualcup.app.data.api.RetrofitClient
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.databinding.FragmentProfileBinding
import com.menstrualcup.app.ui.auth.LoginActivity
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupUI()
        setupClickListeners()
    }

    private fun setupUI() {
        binding.tvName.text = sessionManager.getUserName()
        binding.tvEmail.text = sessionManager.getUserEmail()
        binding.tvAge.text = "${sessionManager.getUserAge()} years"

        if (sessionManager.isAppPinSet()) {
            binding.switchPin.isChecked = true
            binding.tvSecurityStatus.text = "PIN Lock is ENABLED"
        } else {
            binding.switchPin.isChecked = false
            binding.tvSecurityStatus.text = "Protect your data with a PIN"
        }

        
        val periodLen = sessionManager.getPeriodLength()
        binding.tvPeriodLength.text = "$periodLen days"
        binding.seekBarPeriodLength.progress = periodLen

        
        binding.switchPeriodReminders.isChecked = true
        binding.switchMaintenance.isChecked = true
    }

    private fun setupClickListeners() {
        
        binding.btnEditProfile.setOnClickListener {
            if (binding.layoutProfileEdit.visibility == View.GONE) {
                binding.layoutProfileRead.visibility = View.GONE
                binding.layoutProfileEdit.visibility = View.VISIBLE
                binding.btnEditProfile.setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
                
                binding.etName.setText(sessionManager.getUserName())
                binding.etAge.setText(sessionManager.getUserAge().toString())
                binding.etCycleDuration.setText(sessionManager.getCycleDuration().toString())
            } else {
                binding.layoutProfileRead.visibility = View.VISIBLE
                binding.layoutProfileEdit.visibility = View.GONE
                binding.btnEditProfile.setImageResource(android.R.drawable.ic_menu_edit)
            }
        }

        
        binding.btnSaveProfile.setOnClickListener {
            val newName = binding.etName.text.toString().trim()
            val newAge = binding.etAge.text.toString().toIntOrNull() ?: sessionManager.getUserAge()
            val newCycle = binding.etCycleDuration.text.toString().toIntOrNull() ?: sessionManager.getCycleDuration()
            
            if (newName.isEmpty()) return@setOnClickListener

            saveProfileToBackend(newName, newAge, newCycle)
        }

        
        binding.seekBarPeriodLength.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                val actualProgress = if (progress < 2) 2 else progress 
                binding.tvPeriodLength.text = "$actualProgress days"
                if (fromUser) sessionManager.savePeriodLength(actualProgress)
            }
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
        })

        
        binding.themePink.setOnClickListener { 
            sessionManager.saveAppTheme(0)
            (activity as? HomeActivity)?.refreshTheme()
        }
        binding.themePurple.setOnClickListener { 
            sessionManager.saveAppTheme(1)
            (activity as? HomeActivity)?.refreshTheme()
        }
        binding.themeGreen.setOnClickListener { 
            sessionManager.saveAppTheme(2)
            (activity as? HomeActivity)?.refreshTheme()
        }

        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Are you sure?")
                .setPositiveButton("Logout") { _, _ ->
                    sessionManager.clearSession()
                    startActivity(Intent(requireContext(), LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                    activity?.finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.cardSecurity.setOnClickListener {
            if (sessionManager.isAppPinSet()) {
                sessionManager.saveAppPin("")
                setupUI()
            } else {
                startActivity(Intent(requireContext(), com.menstrualcup.app.ui.auth.PinLockActivity::class.java).apply {
                    putExtra("set_new_pin", true)
                })
            }
        }
    }

    private fun saveProfileToBackend(name: String, age: Int, cycleDuration: Int) {
        val token = "Bearer ${sessionManager.getToken()}"
        val request = com.menstrualcup.app.data.model.UpdateProfileRequest(name, age, cycleDuration)

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.updateProfile(token, request)
                if (response.isSuccessful && response.body() != null) {
                    val updatedUser = response.body()!!.user ?: return@launch
                    
                    
                    sessionManager.saveAuthData(
                        token = sessionManager.getToken()!!,
                        id = updatedUser.id ?: "",
                        name = updatedUser.name,
                        email = updatedUser.email,
                        age = updatedUser.age,
                        lastPeriodDate = updatedUser.lastPeriodDate,
                        cycleDuration = updatedUser.cycleDuration
                    )

                    
                    binding.layoutProfileRead.visibility = View.VISIBLE
                    binding.layoutProfileEdit.visibility = View.GONE
                    binding.btnEditProfile.setImageResource(android.R.drawable.ic_menu_edit)
                    
                    setupUI()
                    android.widget.Toast.makeText(requireContext(), "Profile Updated!", android.widget.Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                android.widget.Toast.makeText(requireContext(), "Update failed: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setupUI()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
