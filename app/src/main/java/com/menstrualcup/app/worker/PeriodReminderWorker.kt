package com.menstrualcup.app.worker

import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.menstrualcup.app.data.prefs.SessionManager
import com.menstrualcup.app.utils.NotificationHelper
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ceil

class PeriodReminderWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private fun sendSafeNotification(
        notificationHelper: NotificationHelper,
        sessionManager: SessionManager,
        id: Int,
        title: String,
        message: String,
        intent: Intent? = null
    ) {
        if (!sessionManager.hasNotifiedToday(id)) {
            notificationHelper.showPeriodNotification(title, message, intent, id)
            sessionManager.setHasNotifiedToday(id)
        }
    }

    override suspend fun doWork(): Result {
        val sessionManager = SessionManager(applicationContext)
        val lastPeriod = sessionManager.getLastPeriodDate()
        val cycleDuration = sessionManager.getCycleDuration()

        if (lastPeriod.isEmpty()) return Result.success()

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = Calendar.getInstance().time
        val lastDate = try { sdf.parse(lastPeriod) } catch (e: Exception) { null } ?: return Result.success()
        val daysSinceLastPeriod = ((today.time - lastDate.time) / (1000 * 60 * 60 * 24)).toInt()

        val daysUntil = calculateDaysUntil(lastPeriod, cycleDuration) ?: return Result.success()

        val notificationHelper = NotificationHelper(applicationContext)
        notificationHelper.createNotificationChannel()

        if (sessionManager.isPeriodActive()) {
            val feedbackIntent = Intent(applicationContext, com.menstrualcup.app.ui.home.CupFeedbackActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            
            sendSafeNotification(notificationHelper, sessionManager, 1001,
                "💧 Time to empty your cup!",
                "It's been a while. Remember to empty and rinse your menstrual cup to stay fresh. ✨",
                feedbackIntent
            )
            
            
            sendSafeNotification(notificationHelper, sessionManager, 1002,
                "📝 Daily Cup Log",
                "Did you use your menstrual cup today?",
                feedbackIntent
            )
            
            
            if (daysSinceLastPeriod > 7) {
                sendSafeNotification(notificationHelper, sessionManager, 1003,
                    "🤔 Has your period ended?",
                    "It's been ${daysSinceLastPeriod} days. Update your status to stop the 'Empty Cup' reminders."
                )
            }
        } else {
            val feedbackIntent = Intent(applicationContext, com.menstrualcup.app.ui.home.CupFeedbackActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            
            when (daysUntil) {
                0 -> sendSafeNotification(notificationHelper, sessionManager, 1004,
                    "🔴 Periods are here!",
                    "Your period is expected today. Do you have your cup with you? 🩸",
                    feedbackIntent
                )
                1 -> sendSafeNotification(notificationHelper, sessionManager, 1005,
                    "🟠 Sterilize your cup! 🧼",
                    "Your period starts tomorrow. Boil your menstrual cup today so it's ready! ⏰"
                )
                2 -> sendSafeNotification(notificationHelper, sessionManager, 1006,
                    "🟡 2 Days Until Your Period",
                    "Your period is approaching! Do you have your cup with you?",
                    feedbackIntent
                )
            }

            
            val expectedDate = Calendar.getInstance().apply { time = lastDate }
            expectedDate.add(Calendar.DAY_OF_MONTH, cycleDuration)
            val daysLate = ((today.time - expectedDate.timeInMillis) / (1000 * 60 * 60 * 24)).toInt()
            
            if (daysLate > 5 && daysLate < cycleDuration - 5 && daysLate % 3 == 0) {
                sendSafeNotification(notificationHelper, sessionManager, 1007,
                    "⚠️ Irregular Cycle Alert",
                    "Your cycle seems a bit irregular lately. Remember to log your symptoms, and consider exporting your history for your doctor."
                )
            }

            
            if (daysSinceLastPeriod == 8) {
                 sendSafeNotification(notificationHelper, sessionManager, 1008,
                    "📊 Monthly Report Ready",
                    "Your cycle report is ready! See your flow trends and symptom history for this month."
                )
            }

            
            if (daysUntil == 7) {
                val currentMonth = SimpleDateFormat("MM", Locale.getDefault()).format(today)
                if (sessionManager.getLastMonthlyTipDate() != currentMonth) {
                    sendSafeNotification(notificationHelper, sessionManager, 1009,
                        "💡 Cup Tip of the Month",
                        "Struggling with leaks? Try the 'Punch-Down' fold next time! Tap to see our AI video guide."
                    )
                    sessionManager.setLastMonthlyTipDate(currentMonth)
                }
            }
        }
        
        
        val creationDateStr = sessionManager.getAccountCreationDate()
        if (creationDateStr.isNotEmpty()) {
            try {
                val creationDate = sdf.parse(creationDateStr)
                if (creationDate != null) {
                    val daysSinceCreation = ((today.time - creationDate.time) / (1000 * 60 * 60 * 24)).toInt()
                    if (daysSinceCreation > 0 && daysSinceCreation % 365 == 0) {
                        sendSafeNotification(notificationHelper, sessionManager, 1010,
                            "🎉 Happy Cup Anniversary!",
                            "Take a moment to inspect your menstrual cup for any tears or discoloration."
                        )
                    }
                }
            } catch (e: Exception) {}
        }

        return Result.success()
    }

    private fun calculateDaysUntil(lastPeriod: String, cycleDuration: Int): Int? {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val lastDate = try { sdf.parse(lastPeriod) } catch (e: Exception) { return null } ?: return null

        val today = Calendar.getInstance().time
        val nextDate = Calendar.getInstance().apply { time = lastDate }

        while (nextDate.time.before(today) || nextDate.time == today) {
            nextDate.add(Calendar.DAY_OF_MONTH, cycleDuration)
        }

        val diffMs = nextDate.timeInMillis - Calendar.getInstance().timeInMillis
        return ceil(diffMs.toDouble() / (1000 * 60 * 60 * 24)).toInt()
    }
}

