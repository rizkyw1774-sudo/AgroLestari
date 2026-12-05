package com.agrolestari.gudang.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.agrolestari.gudang.MainActivity
import com.agrolestari.gudang.R

object StockNotificationHelper {
    private const val CHANNEL_STOCK_ID = "agro_stock_alerts"
    private const val CHANNEL_REMINDER_ID = "agro_task_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val stockChannel = NotificationChannel(
                CHANNEL_STOCK_ID,
                "Pengingat Stok Gudang",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi otomatis saat stok barang di gudang menipis atau habis"
                enableVibration(true)
            }
            nm.createNotificationChannel(stockChannel)

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDER_ID,
                "Pengingat Catatan & Jadwal",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pengingat catatan tugas gudang dan jadwal yang Anda atur"
                enableVibration(true)
            }
            nm.createNotificationChannel(reminderChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun buildContentIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showLowStockNotification(context: Context, title: String, body: String) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val notif = NotificationCompat.Builder(context, CHANNEL_STOCK_ID)
            .setSmallIcon(R.drawable.ic_notif_agro)
            .setColor(0xFF14532D.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(buildContentIntent(context, 1001))
            .build()

        NotificationManagerCompat.from(context).notify(2024, notif)
    }

    fun showReminderNotification(
        context: Context,
        title: String,
        body: String,
        notificationId: Int = 2025
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val notif = NotificationCompat.Builder(context, CHANNEL_REMINDER_ID)
            .setSmallIcon(R.drawable.ic_notif_agro)
            .setColor(0xFF14532D.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(buildContentIntent(context, notificationId))
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notif)
    }

    fun showTestNotification(context: Context, lowCount: Int, pendingReminderCount: Int) {
        val summary = buildString {
            append("Pengingat latar belakang aktif meski aplikasi ditutup.")
            if (lowCount > 0 || pendingReminderCount > 0) {
                append(" Saat ini ada ")
                val parts = mutableListOf<String>()
                if (lowCount > 0) parts.add("$lowCount barang perlu restok")
                if (pendingReminderCount > 0) parts.add("$pendingReminderCount catatan aktif")
                append(parts.joinToString(" dan "))
                append(".")
            }
        }
        showReminderNotification(
            context = context,
            title = "Gudang Agro Lestari Siap Mengingatkan",
            body = summary,
            notificationId = 2026
        )
    }
}
