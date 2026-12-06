package com.example.petcare

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Locale

class EditPengingatActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var spJenis: Spinner
    private lateinit var etTanggal: EditText
    private lateinit var etWaktu: EditText
    private lateinit var btnSimpan: Button

    private var petId: String = ""
    private var reminderId: String = ""

    private val pilihanJenis = listOf(
        "Vaksinasi",
        "Pemberian Obat",
        "Mandi",
        "Pemeriksaan",
        "Perawatan Lainnya"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_pengingat)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        petId = intent.getStringExtra("petId") ?: ""
        reminderId = intent.getStringExtra("reminderId") ?: ""

        spJenis = findViewById(R.id.spJenisEditPengingat)
        etTanggal = findViewById(R.id.etTanggalEditPengingat)
        etWaktu = findViewById(R.id.etWaktuEditPengingat)
        btnSimpan = findViewById(R.id.btnSimpanEditPengingat)

        if (auth.currentUser == null) {
            Toast.makeText(
                this,
                "Silakan login terlebih dahulu",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        if (petId.isBlank() || reminderId.isBlank()) {
            Toast.makeText(
                this,
                "Data pengingat tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        val spinnerAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            pilihanJenis
        )

        spinnerAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spJenis.adapter = spinnerAdapter

        ambilDataPengingat()

        btnSimpan.setOnClickListener {
            simpanPerubahan()
        }
    }

    // Mengambil data pengingat lama
    private fun ambilDataPengingat() {

        val uid = auth.currentUser?.uid ?: return

        btnSimpan.isEnabled = false

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .collection("reminders")
            .document(reminderId)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {

                    val jenis =
                        document.getString("jenisAktivitas") ?: ""

                    val tanggal =
                        document.getString("tanggal") ?: ""

                    val waktu =
                        document.getString("waktu") ?: ""

                    val posisi = pilihanJenis.indexOf(jenis)

                    if (posisi >= 0) {
                        spJenis.setSelection(posisi)
                    }

                    etTanggal.setText(tanggal)
                    etWaktu.setText(waktu)

                    btnSimpan.isEnabled = true

                } else {

                    Toast.makeText(
                        this,
                        "Pengingat tidak ditemukan",
                        Toast.LENGTH_SHORT
                    ).show()

                    finish()
                }
            }
            .addOnFailureListener { error ->

                Toast.makeText(
                    this,
                    "Gagal mengambil data: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }
    }

    // Menyimpan perubahan pengingat
    private fun simpanPerubahan() {

        val uid = auth.currentUser?.uid ?: return

        val jenis = spJenis.selectedItem?.toString() ?: ""
        val tanggal = etTanggal.text.toString().trim()
        val waktu = etWaktu.text.toString().trim()

        if (jenis.isBlank()) {
            Toast.makeText(
                this,
                "Silakan pilih jenis perawatan",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (tanggal.isEmpty() || waktu.isEmpty()) {
            Toast.makeText(
                this,
                "Tanggal dan waktu harus diisi",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        // Validasi tanggal dan waktu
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
                "Format tanggal atau waktu tidak valid",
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

        val dataPerubahan = hashMapOf<String, Any>(
            "jenisAktivitas" to jenis,
            "tanggal" to tanggal,
            "waktu" to waktu,
            "status" to "Aktif"
        )

        btnSimpan.isEnabled = false

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .collection("reminders")
            .document(reminderId)
            .update(dataPerubahan)
            .addOnSuccessListener {

                // Membatalkan jadwal lama
                NotificationHelper.batalkanPengingat(
                    this,
                    reminderId
                )

                // Menjadwalkan jadwal baru
                val alarmBerhasil =
                    NotificationHelper.jadwalkanPengingat(
                        context = this,
                        reminderId = reminderId,
                        jenis = jenis,
                        tanggal = tanggal,
                        waktu = waktu
                    )

                val pesan = if (alarmBerhasil) {
                    "Pengingat berhasil diperbarui!"
                } else {
                    "Data diperbarui, tetapi alarm gagal dijadwalkan."
                }

                Toast.makeText(
                    this,
                    pesan,
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }
            .addOnFailureListener { error ->

                btnSimpan.isEnabled = true

                Toast.makeText(
                    this,
                    "Gagal memperbarui: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
