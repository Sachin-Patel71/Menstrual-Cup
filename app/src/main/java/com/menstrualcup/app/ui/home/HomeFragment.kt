package com.menstrualcup.app.ui.home

import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.menstrualcup.app.R
import com.menstrualcup.app.data.api.RetrofitClient
import com.menstrualcup.app.data.model.LogPeriodRequest
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.databinding.FragmentHomeBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ceil

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        sessionManager = SessionManager(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupUI()
        setupClickListeners()
    }

    private fun setupUI() {
        binding.tvGreeting.text = "Hello,"
        binding.tvUserName.text = "${sessionManager.getUserName()} 🌸"

        if (sessionManager.isPeriodActive()) {
            binding.btnLogPeriod.visibility = View.GONE
            binding.btnEndPeriod.visibility = View.VISIBLE
        } else {
            binding.btnLogPeriod.visibility = View.VISIBLE
            binding.btnEndPeriod.visibility = View.GONE
        }

        binding.tvCycleDuration.text = "${sessionManager.getCycleDuration()}"
        val lastPeriod = sessionManager.getLastPeriodDate()
        if (lastPeriod.isNotEmpty()) {
            binding.tvLastPeriod.text = formatDisplayDate(lastPeriod)
        }

        val daysUntil = getDaysUntilNextPeriod()
        if (daysUntil != null) {
            if (sessionManager.isPeriodActive()) {
                binding.tvCountdownNumber.text = "Active"
                binding.tvCountdownNumber.textSize = 36f 
                binding.tvCountdownLabel.text = "Period Ongoing"
            } else {
                binding.tvCountdownNumber.text = "$daysUntil"
                binding.tvCountdownNumber.textSize = 56f
                binding.tvCountdownLabel.text = if (daysUntil == 1) "day to go" else "days to go"
            }
            updateCycleProgress(daysUntil)
            setupNotifications(daysUntil)
        } else {
            binding.tvCountdownNumber.text = "--"
            binding.tvCountdownLabel.text = "days to go"
            binding.tvPhaseName.text = "SET YOUR DATA"
            binding.cycleProgress.progress = 0
        }

        loadDashboardStats()
    }

    private fun loadDashboardStats() {
        val token = "Bearer ${sessionManager.getToken()}"
        
        
        lifecycleScope.launch {
            try {
                val impactRes = RetrofitClient.apiService.getImpact(token)
                if (impactRes.isSuccessful) {
                    val data = impactRes.body()
                    if (data != null) {
                        binding.tvImpactValue.text = "🌍"
                        binding.tvImpactSub.text = "You have saved ${data.padsSaved} pads from going to a landfill!"
                    }
                }
            } catch(e: Exception) {}
        }
        
        
        lifecycleScope.launch {
            try {
                val badgeRes = RetrofitClient.apiService.getBadge(token)
                if (badgeRes.isSuccessful) {
                    val data = badgeRes.body()
                    if (data != null) {
                        when (data.currentBadge) {
                            "eco-warrior" -> { 
                                binding.tvBadgeIcon.text = "🌿" 
                                binding.tvBadgeName.text = "Eco-Warrior"
                                
                                
                                val anim = ObjectAnimator.ofFloat(binding.tvBadgeIcon, "translationY", 0f, -20f, 0f)
                                anim.duration = 1000
                                anim.repeatMode = ObjectAnimator.REVERSE
                                anim.repeatCount = ObjectAnimator.INFINITE
                                anim.start()
                            }
                            "master" -> { binding.tvBadgeIcon.text = "🏅"; binding.tvBadgeName.text = "Cup Master" }
                            "beginner" -> { binding.tvBadgeIcon.text = "🌱"; binding.tvBadgeName.text = "Cup Beginner" }
                            else -> { binding.tvBadgeIcon.text = "🥚"; binding.tvBadgeName.text = "Cup Novice" }
                        }
                    }
                }
            } catch(e: Exception) {}
        }
    }

    private fun updateCycleProgress(daysUntil: Int) {
        val cycleDuration = sessionManager.getCycleDuration()
        val currentDay = cycleDuration - daysUntil
        val progress = (currentDay.toFloat() / cycleDuration * 100).toInt()
        
        
        ObjectAnimator.ofInt(binding.cycleProgress, "progress", 0, progress).apply {
            duration = 1000 
            interpolator = DecelerateInterpolator()
            start()
        }

        val phase: String
        val insightTitle: String
        val insightDesc: String

        when {
            sessionManager.isPeriodActive() -> {
                phase = "MENSTRUAL PHASE"
                insightTitle = "Self-Care is Key 🍵"
                insightDesc = "Your body is working hard. Prioritize rest, stay hydrated, and use your cup for worry-free protection."
            }
            currentDay <= 10 -> {
                phase = "FOLLICULAR PHASE"
                insightTitle = "Rising Energy ⚡"
                insightDesc = "Estrogen levels are climbing! You might feel more creative and energetic today. Great time for new projects."
            }
            currentDay in 13..16 -> {
                phase = "OVULATION PHASE"
                insightTitle = "Peak Vitality ✨"
                insightDesc = "You are at your most fertile. Skin often looks clearer and confidence is naturally higher during this window."
            }
            else -> {
                phase = "LUTEAL PHASE"
                insightTitle = "Slow Down & Nest 🌙"
                insightDesc = "Progesterone is high. You might feel more introverted. Listen to your body and opt for gentle movement."
            }
        }
        
        binding.tvPhaseName.text = phase
        binding.tvInsightTitle.text = insightTitle
        binding.tvInsightDescription.text = insightDesc
    }

    private fun setupNotifications(daysUntil: Int) {
        binding.notificationContainer.removeAllViews()
        val notifications = mutableListOf<Triple<String, String, String>>()

        if (sessionManager.isPeriodActive()) {
            notifications.add(Triple("🩸 Period Active", "Stay hydrated and change your menstrual cup every 8-12 hours.", "💧"))
        } else {
            if (daysUntil == 0) notifications.add(Triple("🔴 Period Expected Today!", "Your period is expected to start today.", "🩸"))
            if (daysUntil == 1) notifications.add(Triple("🟠 Starting Tomorrow!", "Your period is expected tomorrow.", "⏰"))
        }

        
        val bellContainer = binding.btnBell.parent as View

        if (notifications.isEmpty()) {
            binding.notificationContainer.visibility = View.GONE
            binding.tvNotifBadge.visibility = View.GONE
            bellContainer.visibility = View.GONE
        } else {
            bellContainer.visibility = View.VISIBLE
            binding.tvNotifBadge.visibility = View.VISIBLE
            binding.tvNotifBadge.text = "${notifications.size}"
            
            binding.btnBell.setOnClickListener {
                binding.notificationContainer.visibility = if (binding.notificationContainer.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }

            for ((title, message, _) in notifications) {
                val notifView = layoutInflater.inflate(R.layout.item_notification, binding.notificationContainer, false)
                notifView.findViewById<android.widget.TextView>(R.id.tvNotifTitle).text = title
                notifView.findViewById<android.widget.TextView>(R.id.tvNotifMessage).text = message
                notifView.findViewById<View>(R.id.btnDismiss).setOnClickListener {
                    binding.notificationContainer.removeView(notifView)
                    if (binding.notificationContainer.childCount == 0) {
                        binding.notificationContainer.visibility = View.GONE
                        binding.tvNotifBadge.visibility = View.GONE
                        bellContainer.visibility = View.GONE
                    } else {
                        binding.tvNotifBadge.text = "${binding.notificationContainer.childCount}"
                    }
                }
                binding.notificationContainer.addView(notifView)
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnLogPeriod.setOnClickListener { showLogPeriodConfirmation() }
        binding.btnEndPeriod.setOnClickListener { showEndPeriodConfirmation() }

        
        binding.btnDismissHabitCard.setOnClickListener {
            binding.cardGreatHabit.visibility = View.GONE
        }




        binding.btnPeerSupport.setOnClickListener {
            startActivity(android.content.Intent(requireContext(), PeerSupportActivity::class.java))
        }

        binding.cardHelpSupport.setOnClickListener {
            startActivity(android.content.Intent(requireContext(), HelpActivity::class.java))
        }
    }

    private fun showLogPeriodConfirmation() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        
        val bottomSheetDialog = com.google.android.material.bottomsheet.BottomSheetDialog(requireContext(), R.style.Theme_MenstrualCupApp)
        val dialogView = layoutInflater.inflate(R.layout.dialog_log_symptoms, null)
        bottomSheetDialog.setContentView(dialogView)

        val btnConfirm = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnConfirmLog)
        val toggleGroupFlow = dialogView.findViewById<com.google.android.material.button.MaterialButtonToggleGroup>(R.id.toggleGroupFlow)
        
        btnConfirm.setOnClickListener {
            val flow = when (toggleGroupFlow.checkedButtonId) {
                R.id.btnFlowLight -> "Light"
                R.id.btnFlowHeavy -> "Heavy"
                else -> "Medium"
            }
            
            val symptoms = mutableListOf<String>()
            if (dialogView.findViewById<com.google.android.material.chip.Chip>(R.id.chipCramps).isChecked) symptoms.add("Cramps")
            if (dialogView.findViewById<com.google.android.material.chip.Chip>(R.id.chipHeadache).isChecked) symptoms.add("Headache")
            if (dialogView.findViewById<com.google.android.material.chip.Chip>(R.id.chipMood).isChecked) symptoms.add("Mood Swings")
            if (dialogView.findViewById<com.google.android.material.chip.Chip>(R.id.chipFatigue).isChecked) symptoms.add("Fatigue")
            if (dialogView.findViewById<com.google.android.material.chip.Chip>(R.id.chipBloating).isChecked) symptoms.add("Bloating")
            
            logPeriodToBackend(today, getNextPeriodDateString() ?: today, flow, symptoms)
            bottomSheetDialog.dismiss()
        }
        
        bottomSheetDialog.show()
    }

    private fun logPeriodToBackend(startDate: String, expectedDate: String, flow: String, symptoms: List<String>) {
        val token = "Bearer ${sessionManager.getToken()}"
        val request = LogPeriodRequest(startDate, expectedDate, flow, symptoms)
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.logPeriod(token, request)
                if (response.isSuccessful) {
                    sessionManager.saveLastPeriodDate(startDate)
                    sessionManager.setIsPeriodActive(true)
                    setupUI()
                    
                    
                    val notificationHelper = com.menstrualcup.app.utils.NotificationHelper(requireContext())
                    notificationHelper.createNotificationChannel()
                    notificationHelper.showPeriodNotification(
                        "🩸 Period Logged Successfully",
                        "Your period is now active. Stay hydrated and change your menstrual cup every 8-12 hours.",
                        null, 
                        1004 
                    )
                    
                    Toast.makeText(requireContext(), "Period logged successfully! 🌸", Toast.LENGTH_SHORT).show()

                } else {
                    Toast.makeText(requireContext(), "Failed to log period: ${response.message()}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) { 
                Toast.makeText(requireContext(), "Network error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showEndPeriodConfirmation() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        
        val bottomSheetDialog = com.google.android.material.bottomsheet.BottomSheetDialog(requireContext(), R.style.Theme_MenstrualCupApp) 
        val dialogView = layoutInflater.inflate(R.layout.dialog_end_period, null)
        bottomSheetDialog.setContentView(dialogView)

        val btnConfirm = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnConfirmEnd)
        val toggleGroup = dialogView.findViewById<com.google.android.material.button.MaterialButtonToggleGroup>(R.id.toggleGroupCup)

        btnConfirm.setOnClickListener {
            val usedCup = toggleGroup.checkedButtonId == R.id.btnUsedCup
            endPeriodInBackend(today, usedCup)
            bottomSheetDialog.dismiss()
        }

        bottomSheetDialog.show()
    }

    private fun endPeriodInBackend(endDate: String, usedCup: Boolean) {
        val token = "Bearer ${sessionManager.getToken()}"
        val request = com.menstrualcup.app.data.model.EndPeriodRequest(endDate, usedCup)
        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.endPeriod(token, request)
                if (response.isSuccessful) {
                    sessionManager.setIsPeriodActive(false)
                    setupUI()
                    
                    
                    if (usedCup) {
                        showMaintenanceSuccessDialog()
                        val intent = android.content.Intent(requireContext(), CupFeedbackActivity::class.java).apply {
                            putExtra("SKIP_STEP_1", true)
                        }
                        startActivity(intent)
                    }
                }
            } catch (e: Exception) { }
        }
    }

    private fun showMaintenanceSuccessDialog() {
        binding.cardGreatHabit.visibility = View.VISIBLE
    }

    private fun getDaysUntilNextPeriod(): Int? {
        val lastPeriod = sessionManager.getLastPeriodDate()
        val cycleDuration = sessionManager.getCycleDuration()
        if (lastPeriod.isEmpty()) return null
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val lastDate = try { sdf.parse(lastPeriod) } catch (e: Exception) { null } ?: return null
        val today = Calendar.getInstance().time
        val nextDate = Calendar.getInstance().apply { time = lastDate }
        while (nextDate.time.before(today) || nextDate.time == today) {
            nextDate.add(Calendar.DAY_OF_MONTH, cycleDuration)
        }
        val diffMs = nextDate.timeInMillis - Calendar.getInstance().timeInMillis
        return ceil(diffMs.toDouble() / (1000 * 60 * 60 * 24)).toInt()
    }

    private fun getNextPeriodDateString(): String? {
        val lastPeriod = sessionManager.getLastPeriodDate()
        val cycleDuration = sessionManager.getCycleDuration()
        if (lastPeriod.isEmpty()) return null
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val lastDate = try { sdf.parse(lastPeriod) } catch (e: Exception) { null } ?: return null
        val today = Calendar.getInstance().time
        val nextDate = Calendar.getInstance().apply { time = lastDate }
        while (nextDate.time.before(today) || nextDate.time == today) {
            nextDate.add(Calendar.DAY_OF_MONTH, cycleDuration)
        }
        return sdf.format(nextDate.time)
    }

    private fun formatDisplayDate(dateStr: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(dateStr)
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date!!)
        } catch (e: Exception) { dateStr }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
