package com.menstrualcup.app.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.menstrualcup.app.R
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.databinding.ActivityHomeBinding
import com.menstrualcup.app.worker.PeriodReminderWorker
import java.util.concurrent.TimeUnit

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var sessionManager: SessionManager

    
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            scheduleBackgroundReminders()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        applyTheme()

        
        loadFragment(HomeFragment())

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_home -> HomeFragment()
                R.id.nav_tools -> ToolsFragment()
                R.id.nav_profile -> ProfileFragment()
                else -> HomeFragment()
            }
            loadFragment(fragment)
            true
        }

        
        checkNotificationPermissions()
    }

    private fun checkNotificationPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                scheduleBackgroundReminders()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            
            scheduleBackgroundReminders()
        }
    }

    private fun scheduleBackgroundReminders() {
        
        
        val reminderRequest = PeriodicWorkRequestBuilder<PeriodReminderWorker>(
            15, TimeUnit.MINUTES
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "PeriodReminderWork",
            ExistingPeriodicWorkPolicy.REPLACE, 
            reminderRequest
        )
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    private fun applyTheme() {
        val colors = sessionManager.getThemeGradient()
        val gd = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, colors)
        binding.root.background = gd
        
        val accentColor = android.graphics.Color.parseColor(sessionManager.getThemeColor())
        binding.bottomNavigation.itemIconTintList = android.content.res.ColorStateList.valueOf(accentColor)
        binding.bottomNavigation.itemTextColor = android.content.res.ColorStateList.valueOf(accentColor)
    }

    fun refreshTheme() {
        applyTheme()
        
        val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)
        if (currentFragment != null) {
            loadFragment(currentFragment::class.java.newInstance())
        }
    }
}
