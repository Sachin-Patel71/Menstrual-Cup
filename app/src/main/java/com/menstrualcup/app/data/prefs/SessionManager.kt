package com.menstrualcup.app.data.prefs

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("menstrual_cup_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_AGE = "user_age"
        private const val KEY_LAST_PERIOD = "last_period_date"
        private const val KEY_CYCLE_DURATION = "cycle_duration"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_ACCOUNT_CREATION = "account_creation_date"
        private const val KEY_LAST_MONTHLY_TIP = "last_monthly_tip_date"
        private const val KEY_PERIOD_LENGTH = "avg_period_length"
        private const val KEY_APP_THEME = "app_theme_color"
    }

    fun saveAuthData(token: String, id: String, name: String, email: String, age: Int, lastPeriodDate: String, cycleDuration: Int) {
        prefs.edit().apply {
            putString(KEY_TOKEN, token)
            putString(KEY_USER_ID, id)
            putString(KEY_USER_NAME, name)
            putString(KEY_USER_EMAIL, email)
            putInt(KEY_USER_AGE, age)
            putString(KEY_LAST_PERIOD, lastPeriodDate)
            putInt(KEY_CYCLE_DURATION, cycleDuration)
            putBoolean(KEY_IS_LOGGED_IN, true)
            
            if (!prefs.contains(KEY_ACCOUNT_CREATION)) {
                putString(KEY_ACCOUNT_CREATION, java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()))
            }
            apply()
        }
    }

    fun getAccountCreationDate(): String = prefs.getString(KEY_ACCOUNT_CREATION, "") ?: ""
    
    fun setLastMonthlyTipDate(date: String) {
        prefs.edit().putString(KEY_LAST_MONTHLY_TIP, date).apply()
    }
    
    fun getLastMonthlyTipDate(): String = prefs.getString(KEY_LAST_MONTHLY_TIP, "") ?: ""

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)
    fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)
    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "User") ?: "User"
    fun getUserEmail(): String = prefs.getString(KEY_USER_EMAIL, "") ?: ""
    fun getUserAge(): Int = prefs.getInt(KEY_USER_AGE, 0)
    fun getLastPeriodDate(): String = prefs.getString(KEY_LAST_PERIOD, "") ?: ""
    fun getCycleDuration(): Int = prefs.getInt(KEY_CYCLE_DURATION, 28)
    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun saveLastPeriodDate(date: String) {
        prefs.edit().putString(KEY_LAST_PERIOD, date).apply()
    }

    fun setIsPeriodActive(active: Boolean) {
        prefs.edit().putBoolean("is_period_active", active).apply()
    }

    fun isPeriodActive(): Boolean = prefs.getBoolean("is_period_active", false)

    fun saveAppPin(pin: String) {
        prefs.edit().putString("app_pin", pin).apply()
    }

    fun getAppPin(): String? = prefs.getString("app_pin", null)

    fun isAppPinSet(): Boolean = !getAppPin().isNullOrEmpty()

    fun savePeriodLength(length: Int) {
        prefs.edit().putInt(KEY_PERIOD_LENGTH, length).apply()
    }

    fun getPeriodLength(): Int = prefs.getInt(KEY_PERIOD_LENGTH, 5)

    fun saveAppTheme(themeId: Int) {
        prefs.edit().putInt(KEY_APP_THEME, themeId).apply()
    }

    fun getAppTheme(): Int = prefs.getInt(KEY_APP_THEME, 0) 

    fun getThemeColor(): String {
        return when (getAppTheme()) {
            1 -> "#8b5cf6" 
            2 -> "#10b981" 
            else -> "#fb7185" 
        }
    }

    fun getThemeGradient(): IntArray {
        return when (getAppTheme()) {
            1 -> intArrayOf(android.graphics.Color.parseColor("#2e1065"), android.graphics.Color.parseColor("#000000"))
            2 -> intArrayOf(android.graphics.Color.parseColor("#064e3b"), android.graphics.Color.parseColor("#000000"))
            else -> intArrayOf(android.graphics.Color.parseColor("#1a0a2e"), android.graphics.Color.parseColor("#000000"))
        }
    }

    fun setHasNotifiedToday(notificationId: Int, isSent: Boolean = true) {
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        prefs.edit().putBoolean("notified_${notificationId}_${todayStr}", isSent).apply()
    }
    
    fun hasNotifiedToday(notificationId: Int): Boolean {
        val todayStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        return prefs.getBoolean("notified_${notificationId}_${todayStr}", false)
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
