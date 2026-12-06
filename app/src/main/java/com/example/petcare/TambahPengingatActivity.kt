package com.example.petcare

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TambahPengingatActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var spJenisPengingat: Spinner
    private lateinit var etTanggalPengingat: EditText
    private lateinit var etWaktuPengingat: EditText
    private lateinit var btnSimpanPengingat: Button

    private var petId: String = ""

    private val izinNotifikasiLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { diizinkan ->

            if (!diizinkan) {
                Toast.makeText(
                    this,
                    "Izin notifikasi belum diberikan",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    private fun mintaIzinNotifikasi() {

        if (Build.VERSION.SDK_INT >= 33) {

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                izinNotifikasiLauncher.launch(
                    Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tambah_pengingat)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        NotificationHelper.buatNotificationChannel(this)
        mintaIzinNotifikasi()

        petId = intent.getStringExtra("petId") ?: ""

        spJenisPengingat =
            findViewById(R.id.spJenisPengingat)

        etTanggalPengingat =
            findViewById(R.id.etTanggalPengingat)

        etWaktuPengingat =
            findViewById(R.id.etWaktuPengingat)

        btnSimpanPengingat =
            findViewById(R.id.btnSimpanPengingat)

        val pilihanPengingat = listOf(
            "Pilih Jenis Perawatan",
            "Vaksinasi",
            "Pemberian Obat",
            "Mandi",
            "Pemeriksaan",
            "Perawatan Lainnya"
        )

        val spinnerAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            pilihanPengingat
        )

        spinnerAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spJenisPengingat.adapter = spinnerAdapter

        btnSimpanPengingat.setOnClickListener {
            simpanPengingat()
        }
    }

    private fun simpanPengingat() {

        val uid = auth.currentUser?.uid

        if (uid == null) {
            Toast.makeText(
                this,
                "Silakan login terlebih dahulu",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (petId.isBlank()) {
            Toast.makeText(
                this,
                "Data hewan tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (spJenisPengingat.selectedItemPosition == 0) {
            Toast.makeText(
                this,
                "Pilih jenis perawatan",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val jenis = spJenisPengingat.selectedItem.toString()
        val tanggal = etTanggalPengingat.text.toString().trim()
        val waktu = etWaktuPengingat.text.toString().trim()

        if (tanggal.isEmpty() || waktu.isEmpty()) {
            Toast.makeText(
                this,
                "Tanggal dan waktu harus diisi",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Memeriksa format dan validitas tanggal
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
        }

        if (
            tanggalPengingat == null ||
            formatTanggal.format(tanggalPengingat) != "$tanggal $waktu"
        ) {
            Toast.makeText(
                this,
                "Format tanggal atau waktu tidak valid. Gunakan dd/MM/yyyy dan HH:mm.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (tanggalPengingat.time <= System.currentTimeMillis()) {
            Toast.makeText(
                this,
                "Jadwal harus menggunakan waktu yang akan datang",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val dataPengingat = Pengingat(
            jenisAktivitas = jenis,
            tanggal = tanggal,
            waktu = waktu,
            status = "Aktif",
            createdAt = System.currentTimeMillis()
        )

        btnSimpanPengingat.isEnabled = false

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .collection("reminders")
            .add(dataPengingat)
            .addOnSuccessListener { documentReference ->

                val alarmBerhasil =
                    NotificationHelper.jadwalkanPengingat(
                        context = this,
                        reminderId = documentReference.id,
                        jenis = jenis,
                        tanggal = tanggal,
                        waktu = waktu
                    )

                if (alarmBerhasil) {
                    Toast.makeText(
                        this,
                        "Pengingat berhasil disimpan dan dijadwalkan!",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        "Data tersimpan, tetapi alarm gagal dijadwalkan.",
                        Toast.LENGTH_LONG
                    ).show()
                }

                finish()
            }
            .addOnFailureListener { error ->

                btnSimpanPengingat.isEnabled = true

                Toast.makeText(
                    this,
                    "Gagal menyimpan: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
