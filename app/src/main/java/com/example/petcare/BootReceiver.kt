package com.example.petcare

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.concurrent.atomic.AtomicInteger

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        if (intent.action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }

        val pendingResult = goAsync()

        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid == null) {
            pendingResult.finish()
            return
        }

        val db = FirebaseFirestore.getInstance()
        val appContext = context.applicationContext

        db.collection("users")
            .document(uid)
            .collection("pets")
            .get()
            .addOnSuccessListener { pets ->

                if (pets.isEmpty) {
                    pendingResult.finish()
                    return@addOnSuccessListener
                }

                val jumlahSelesai = AtomicInteger(0)
                val totalHewan = pets.size()

                for (pet in pets) {

                    db.collection("users")
                        .document(uid)
                        .collection("pets")
                        .document(pet.id)
                        .collection("reminders")
                        .whereEqualTo("status", "Aktif")
                        .get()
                        .addOnCompleteListener { remindersTask ->

                            if (remindersTask.isSuccessful) {

                                val reminders = remindersTask.result

                                for (document in reminders) {

                                    val pengingat = document.toObject(
                                        Pengingat::class.java
                                    )

                                    NotificationHelper.jadwalkanPengingat(
                                        context = appContext,
                                        reminderId = document.id,
                                        jenis = pengingat.jenisAktivitas,
                                        tanggal = pengingat.tanggal,
                                        waktu = pengingat.waktu
                                    )
                                }
                            }

                            if (jumlahSelesai.incrementAndGet() == totalHewan) {
                                pendingResult.finish()
                            }
                        }
                }
            }
            .addOnFailureListener {
                pendingResult.finish()
            }
    }
}
