package com.example.petcare

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class PengingatReceiver : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent
    ) {

        val jenis = intent.getStringExtra("jenis")
            ?: "Perawatan Hewan"

        val reminderId = intent.getStringExtra("reminderId")
            ?: "petcare"

        // Membuat saluran notifikasi
        NotificationHelper.buatNotificationChannel(context)

        // Memeriksa izin notifikasi
        val notificationManager =
            NotificationManagerCompat.from(context)

        if (!notificationManager.areNotificationsEnabled()) {
            return
        }

        // Intent untuk membuka aplikasi
        val bukaAplikasi = Intent(
            context,
            DashboardActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            reminderId.hashCode(),
            bukaAplikasi,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        // Membuat notifikasi
        val notifikasi = NotificationCompat.Builder(
            context,
            "petcare_reminder"
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Pengingat Perawatan PetCare")
            .setContentText(
                "Jangan lupa: $jenis untuk hewan kesayanganmu!"
            )
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        "Saatnya $jenis untuk hewan kesayanganmu. " +
                                "Jangan lupa menjaga kesehatan dan " +
                                "perawatan hewan peliharaanmu!"
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        // Menampilkan notifikasi
        try {
            notificationManager.notify(
                reminderId.hashCode(),
                notifikasi
            )
        } catch (e: SecurityException) {
            // Izin notifikasi belum diberikan.
        }
    }
}
