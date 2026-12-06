package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object ReminderScheduler {
    private const val DAILY_REQUEST_CODE = 2001
    private const val SNOOZE_REQUEST_CODE = 2002

    fun scheduleDailyReminder(
        context: Context,
        hour: Int,
        minute: Int,
        goalTitle: String? = null
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_TITLE, "Today's Activa Action")
            putExtra(
                ReminderReceiver.EXTRA_BODY,
                if (!goalTitle.isNullOrBlank()) {
                    "One step today keeps \"$goalTitle\" moving forward."
                } else {
                    "Open Activa to complete today's action."
                }
            )
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, 1001)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun scheduleSnoozeReminder(
        context: Context,
        hours: Int,
        actionTitle: String
    ): Long {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAtMillis = System.currentTimeMillis() + (hours.coerceIn(1, 24) * 3_600_000L)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_TITLE, "Snoozed Action Ready")
            putExtra(ReminderReceiver.EXTRA_BODY, actionTitle)
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, 1002)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            SNOOZE_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
        return triggerAtMillis
    }
}
