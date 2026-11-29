package ir.dastyarmaliman.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object InstallmentStorage {
    private const val PREFS_NAME = "dastyar_mali_prefs"
    private const val KEY_INSTALLMENTS = "installments_list"
    private val gson = Gson()

    fun getInstallments(context: Context): List<InstallmentItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_INSTALLMENTS, null) ?: return emptyList()
        val type = object : TypeToken<List<InstallmentItem>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveInstallments(context: Context, list: List<InstallmentItem>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_INSTALLMENTS, gson.toJson(list)).apply()
    }

    fun addOrUpdateInstallment(context: Context, item: InstallmentItem) {
        val current = getInstallments(context).toMutableList()
        val idx = current.indexOfFirst { it.id == item.id }
        if (idx >= 0) {
            current[idx] = item
        } else {
            current.add(item)
        }
        saveInstallments(context, current)
        ReminderScheduler.scheduleOrCancel(context, item)
    }

    fun deleteInstallment(context: Context, item: InstallmentItem) {
        val current = getInstallments(context).toMutableList()
        current.removeAll { it.id == item.id }
        saveInstallments(context, current)
        ReminderScheduler.cancelReminder(context, item.id)
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "installment_reminder_channel"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "یادآور اقساط بانکی"
            val descriptionText = "اعلان یادآوری یک روز قبل از سررسید پرداخت قسط"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun scheduleOrCancel(context: Context, item: InstallmentItem) {
        if (!item.reminderEnabled) {
            cancelReminder(context, item.id)
            return
        }

        createNotificationChannel(context)

        // One day before the due date at 09:00 AM
        val dueDate = item.getJalaliDate()
        val reminderDate = JalaliCalendarUtil.addDays(dueDate, -1)
        val triggerTimeMillis = JalaliCalendarUtil.jalaliToTimestampMillis(reminderDate, hour = 9, minute = 0)

        // Only schedule if trigger time is in the future
        if (triggerTimeMillis <= System.currentTimeMillis()) {
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("id", item.id)
            putExtra("personName", item.personName)
            putExtra("amount", item.amount)
            putExtra("cardNumber", item.cardNumber)
            putExtra("dueDate", dueDate.format())
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            item.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTimeMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTimeMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTimeMillis, pendingIntent)
        }
    }

    fun cancelReminder(context: Context, itemId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            itemId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun rescheduleAll(context: Context) {
        val items = InstallmentStorage.getInstallments(context)
        items.forEach { scheduleOrCancel(context, it) }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.createNotificationChannel(context)

        val id = intent.getStringExtra("id") ?: "0"
        val personName = intent.getStringExtra("personName") ?: "نامشخص"
        val amount = intent.getLongExtra("amount", 0L)
        val cardNumber = intent.getStringExtra("cardNumber") ?: ""
        val dueDate = intent.getStringExtra("dueDate") ?: ""

        val formattedAmount = FormatUtils.formatNumberWithCommas(amount)
        val message = "فردا ($dueDate) سررسید قسط برای «$personName» به مبلغ $formattedAmount تومان است." +
                if (cardNumber.isNotBlank()) "
شماره کارت: $cardNumber" else ""

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            id.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("یادآور پرداخت قسط فردا")
            .setContentText("قسط $personName: $formattedAmount تومان")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(id.hashCode(), notification)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.rescheduleAll(context)
        }
    }
}
