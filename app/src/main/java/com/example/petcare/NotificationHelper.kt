package com.example.petcare

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Locale

object NotificationHelper {

    private const val CHANNEL_ID = "petcare_reminder"
    private const val CHANNEL_NAME = "Pengingat PetCare"

    // Membuat saluran notifikasi
    fun buatNotificationChannel(context: Context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            )

            channel.description =
                "Notifikasi jadwal perawatan hewan PetCare"

            val manager =
                context.getSystemService(
                    NotificationManager::class.java
                )

            manager.createNotificationChannel(channel)
        }
    }

    // Membuat PendingIntent unik untuk setiap pengingat
    private fun buatPendingIntent(
        context: Context,
        reminderId: String,
        jenis: String? = null
    ): PendingIntent {

        val intent = Intent(
            context,
            PengingatReceiver::class.java
        ).apply {

            action = "${context.packageName}.REMINDER.$reminderId"

            if (jenis != null) {
                putExtra("jenis", jenis)
            }

            putExtra("reminderId", reminderId)
        }

        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )
    }

    // Menjadwalkan alarm pengingat
    fun jadwalkanPengingat(
        context: Context,
        reminderId: String,
        jenis: String,
        tanggal: String,
        waktu: String
    ): Boolean {

        val formatTanggal = SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale.getDefault()
        ).apply {
            isLenient = false
        }

        val tanggalPengingat = try {
            formatTanggal.parse("$tanggal $waktu")
        } catch (e: Exception) {
            null
        } ?: return false

        if (
            formatTanggal.format(tanggalPengingat) !=
            "$tanggal $waktu"
        ) {
            return false
        }

        val waktuAlarm = tanggalPengingat.time

        // Menolak jadwal yang sudah lewat
        if (waktuAlarm <= System.currentTimeMillis()) {
            return false
        }

        return try {

            val pendingIntent = buatPendingIntent(
                context,
                reminderId,
                jenis
            )

            val alarmManager =
                context.getSystemService(
                    Context.ALARM_SERVICE
                ) as AlarmManager

            // Menggunakan alarm tepat waktu jika izin tersedia
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                alarmManager.canScheduleExactAlarms()
            ) {

                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    waktuAlarm,
                    pendingIntent
                )

            } else {

                // Alternatif jika izin exact alarm belum tersedia
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    waktuAlarm,
                    pendingIntent
                )
            }

            true

        } catch (e: SecurityException) {
            false
        } catch (e: Exception) {
            false
        }
    }

    // Membatalkan alarm pengingat
    fun batalkanPengingat(
        context: Context,
        reminderId: String
    ) {

        val pendingIntent = buatPendingIntent(
            context,
            reminderId
        )

        val alarmManager =
            context.getSystemService(
                Context.ALARM_SERVICE
            ) as AlarmManager

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}
