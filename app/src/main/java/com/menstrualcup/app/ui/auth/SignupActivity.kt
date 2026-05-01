package com.menstrualcup.app.ui.auth

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import com.menstrualcup.app.R
import com.menstrualcup.app.data.api.RetrofitClient
import com.menstrualcup.app.data.model.ErrorResponse
import com.menstrualcup.app.data.model.SignupRequest
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.databinding.ActivitySignupBinding
import com.menstrualcup.app.ui.home.HomeActivity
import com.google.android.material.datepicker.MaterialDatePicker
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private lateinit var sessionManager: SessionManager
    private var selectedDate: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.etLastPeriod.setOnClickListener {
            showDatePicker()
        }

        binding.btnSignup.setOnClickListener {
            performSignup()
        }

        binding.tvLogin.setOnClickListener {
            finish() 
        }
    }

    private fun showDatePicker() {
        val datePicker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select Last Period Date")
            .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
            .setCalendarConstraints(
                com.google.android.material.datepicker.CalendarConstraints.Builder()
                    .setEnd(System.currentTimeMillis()) 
                    .build()
            )
            .build()

        datePicker.addOnPositiveButtonClickListener { selection ->
            val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            calendar.timeInMillis = selection
            
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            selectedDate = sdf.format(calendar.time)

            val displayFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            binding.etLastPeriod.setText(displayFormat.format(calendar.time))
        }

        datePicker.show(supportFragmentManager, "DATE_PICKER")
    }

    private fun performSignup() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val ageStr = binding.etAge.text.toString().trim()
        val periodLenStr = binding.etPeriodLength.text.toString().trim()
        val cycleStr = binding.etCycleDuration.text.toString().trim()

        
        if (name.isEmpty()) { binding.tilName.error = "Name is required"; return }
        binding.tilName.error = null

        if (email.isEmpty()) { binding.tilEmail.error = "Email is required"; return }
        binding.tilEmail.error = null

        if (password.isEmpty() || password.length < 6) {
            binding.tilPassword.error = "Password must be at least 6 characters"; return
        }
        binding.tilPassword.error = null

        if (ageStr.isEmpty()) { binding.tilAge.error = "Age is required"; return }
        val age = ageStr.toIntOrNull()
        if (age == null || age < 10 || age > 60) {
            binding.tilAge.error = "Age must be between 10 and 60"; return
        }
        binding.tilAge.error = null

        if (selectedDate.isEmpty()) {
            Toast.makeText(this, "Please select your last period date", Toast.LENGTH_SHORT).show()
            return
        }

        val cycleDuration = cycleStr.toIntOrNull() ?: 28
        if (cycleDuration < 15 || cycleDuration > 45) {
            binding.tilCycleDuration.error = "Cycle must be 15–45 days"; return
        }
        binding.tilCycleDuration.error = null

        val periodLength = periodLenStr.toIntOrNull() ?: 5
        if (periodLength < 3 || periodLength > 10) {
            binding.tilPeriodLength.error = "Period length must be 3–10 days"; return
        }
        binding.tilPeriodLength.error = null

        showLoading(true)

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.signup(
                    SignupRequest(name, email, password, age, selectedDate, cycleDuration, periodLength)
                )

                if (response.isSuccessful && response.body() != null) {
                    val authResponse = response.body()!!
                    val user = authResponse.user!!
                    val token = authResponse.token!!

                    sessionManager.saveAuthData(
                        token = token,
                        id = user.id ?: "",
                        name = user.name,
                        email = user.email,
                        age = user.age,
                        lastPeriodDate = user.lastPeriodDate,
                        cycleDuration = user.cycleDuration
                    )
                    sessionManager.savePeriodLength(user.periodLength)

                    Toast.makeText(this@SignupActivity, "Account created! 🎉", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this@SignupActivity, HomeActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    })
                    finish()
                } else {
                    val errorBody = response.errorBody()?.string()
                    val errorMsg = try {
                        Gson().fromJson(errorBody, ErrorResponse::class.java).message
                    } catch (e: Exception) {
                        "Signup failed. Please try again."
                    }
                    showError(errorMsg)
                }
            } catch (e: Exception) {
                showError("Network error: ${e.message}")
            } finally {
                showLoading(false)
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnSignup.isEnabled = !isLoading
        binding.btnSignup.text = if (isLoading) "Creating account..." else "Sign Up"
    }

    private fun showError(message: String) {
        binding.tvError.text = message
        binding.tvError.visibility = View.VISIBLE
    }
}
