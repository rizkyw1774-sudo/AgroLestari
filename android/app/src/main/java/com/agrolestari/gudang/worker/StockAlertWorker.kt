package com.agrolestari.gudang.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.agrolestari.gudang.data.local.AgroDatabase
import com.agrolestari.gudang.util.AgroFormatters
import com.agrolestari.gudang.util.StockNotificationHelper
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class StockAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("agro_lestari_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("notif_dev", true)) return Result.success()
        if (!StockNotificationHelper.hasNotificationPermission(applicationContext)) return Result.success()

        val intervalMin = prefs.getInt("notif_interval_min", 60)
        if (intervalMin <= 0) return Result.success()

        val now = System.currentTimeMillis()
        val lastBg = prefs.getLong("last_bg_notif_ts", 0L)
        if (lastBg > 0L && now - lastBg < intervalMin * 60_000L - 60_000L) {
            return Result.success()
        }

        val snoozeMap = parseSnoozeMap(prefs.getString("notif_snz", null))
        val db = AgroDatabase.getInstance(applicationContext)
        val products = db.productDao().getAllOnce()
        val reminders = db.reminderDao().getAllOnce()

        val activeAlerts = products
            .filter { it.stock <= it.minStock && (snoozeMap[it.id] ?: 0L) <= now }
            .sortedBy { it.stock }

        var notified = false

        if (activeAlerts.isNotEmpty()) {
            val outCount = activeAlerts.count { it.stock <= 0.0 }
            val lowCount = activeAlerts.size - outCount
            val first = activeAlerts.first()

            val title = when {
                activeAlerts.size == 1 && first.stock <= 0.0 -> "Stok habis: ${first.name}"
                activeAlerts.size == 1 -> "Stok menipis: ${first.name}"
                outCount > 0 && lowCount > 0 -> "$outCount barang habis · $lowCount menipis"
                outCount > 0 -> "$outCount barang habis di gudang"
                else -> "$lowCount barang stok menipis"
            }

            val body = if (activeAlerts.size == 1) {
                "Sisa ${AgroFormatters.formatNumber(first.stock)} ${first.unit} (batas min ${AgroFormatters.formatNumber(first.minStock)} ${first.unit}). Segera cek & restok."
            } else {
                val preview = activeAlerts.take(3).joinToString(", ") { it.name }
                val extra = if (activeAlerts.size > 3) " +${activeAlerts.size - 3} lainnya" else ""
                "Perlu restok: $preview$extra"
            }

            StockNotificationHelper.showLowStockNotification(applicationContext, title, body)
            notified = true
        }

        val pendingReminders = reminders.filter { !it.done }
        if (pendingReminders.isNotEmpty()) {
            val remTitle = if (pendingReminders.size == 1) {
                "Pengingat Tugas Gudang"
            } else {
                "${pendingReminders.size} Catatan Pengingat Belum Selesai"
            }
            val remBody = if (pendingReminders.size == 1) {
                pendingReminders.first().text
            } else {
                pendingReminders.take(2).joinToString(" • ") { it.text }
            }
            StockNotificationHelper.showReminderNotification(
                context = applicationContext,
                title = remTitle,
                body = remBody,
                notificationId = 2025
            )
            notified = true
        }

        if (notified) {
            prefs.edit().putLong("last_bg_notif_ts", now).apply()
        }
        return Result.success()
    }

    private fun parseSnoozeMap(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, Long>()
            for (k in obj.keys()) {
                map[k] = obj.optLong(k, 0L)
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }
}

class ScheduledReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val remId = inputData.getString("rem_id") ?: return Result.success()
        val remText = inputData.getString("rem_text") ?: return Result.success()
        val prefs = applicationContext.getSharedPreferences("agro_lestari_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("notif_dev", true)) return Result.success()

        val db = AgroDatabase.getInstance(applicationContext)
        val stillPending = db.reminderDao().getAllOnce().any { it.id == remId && !it.done }
        if (!stillPending) return Result.success()

        val notifId = 3000 + (abs(remId.hashCode()) % 5000)
        StockNotificationHelper.showReminderNotification(
            context = applicationContext,
            title = "Pengingat Gudang Agro Lestari",
            body = remText,
            notificationId = notifId
        )
        return Result.success()
    }
}

object StockAlertScheduler {
    private const val PERIODIC_WORK_NAME = "agro_periodic_stock_alert"

    fun syncPeriodicSchedule(context: Context) {
        val prefs = context.getSharedPreferences("agro_lestari_prefs", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("notif_dev", true)
        val intervalMin = prefs.getInt("notif_interval_min", 60)
        val wm = WorkManager.getInstance(context.applicationContext)

        if (!enabled || intervalMin <= 0) {
            wm.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }

        val safeMinutes = intervalMin.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<StockAlertWorker>(safeMinutes, TimeUnit.MINUTES)
            .setInitialDelay(safeMinutes, TimeUnit.MINUTES)
            .build()

        wm.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun scheduleCustomReminder(
        context: Context,
        reminderId: String,
        reminderText: String,
        delayMinutes: Int
    ) {
        if (delayMinutes <= 0) return
        val data = Data.Builder()
            .putString("rem_id", reminderId)
            .putString("rem_text", reminderText)
            .build()

        val request = OneTimeWorkRequestBuilder<ScheduledReminderWorker>()
            .setInitialDelay(delayMinutes.toLong(), TimeUnit.MINUTES)
            .setInputData(data)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "agro_rem_$reminderId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelCustomReminder(context: Context, reminderId: String) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork("agro_rem_$reminderId")
    }
}

class AgroBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            StockNotificationHelper.ensureChannel(context)
            StockAlertScheduler.syncPeriodicSchedule(context)
        }
    }
}
