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
import java.util.Date
import java.util.Locale

class TambahRiwayatActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var spJenisPerawatan: Spinner
    private lateinit var etTanggalPerawatan: EditText
    private lateinit var etCatatanPerawatan: EditText
    private lateinit var btnSimpanRiwayat: Button

    private var petId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tambah_riwayat)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        petId = intent.getStringExtra("petId") ?: ""

        spJenisPerawatan = findViewById(R.id.spJenisPerawatan)
        etTanggalPerawatan = findViewById(R.id.etTanggalPerawatan)
        etCatatanPerawatan = findViewById(R.id.etCatatanPerawatan)
        btnSimpanRiwayat = findViewById(R.id.btnSimpanRiwayat)

        if (petId.isBlank() || auth.currentUser == null) {
            Toast.makeText(
                this,
                "Data pengguna atau hewan tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        val jenisPerawatan = listOf(
            "Pilih jenis perawatan",
            "Vaksinasi",
            "Pemberian Obat",
            "Mandi",
            "Pemeriksaan"
        )

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            jenisPerawatan
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spJenisPerawatan.adapter = adapter

        btnSimpanRiwayat.setOnClickListener {
            simpanRiwayat()
        }
    }

    private fun tanggalValid(tanggal: String): Boolean {
        val formatTanggal = SimpleDateFormat(
            "dd/MM/yyyy",
            Locale.getDefault()
        ).apply {
            isLenient = false
        }

        val hasil = try {
            formatTanggal.parse(tanggal)
        } catch (_: Exception) {
            null
        } ?: return false

        return formatTanggal.format(hasil) == tanggal &&
                !hasil.after(Date())
    }

    private fun simpanRiwayat() {

        val uid = auth.currentUser?.uid

        val jenis = spJenisPerawatan.selectedItem?.toString() ?: ""
        val tanggal = etTanggalPerawatan.text.toString().trim()
        val catatan = etCatatanPerawatan.text.toString().trim()

        if (uid == null || petId.isBlank()) {
            Toast.makeText(
                this,
                "Data pengguna atau hewan tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (spJenisPerawatan.selectedItemPosition == 0 ||
            tanggal.isBlank() ||
            catatan.isBlank()
        ) {
            Toast.makeText(
                this,
                "Lengkapi semua data terlebih dahulu",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (!tanggalValid(tanggal)) {
            Toast.makeText(
                this,
                "Masukkan tanggal yang valid (dd/MM/yyyy) dan tidak melebihi hari ini",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        btnSimpanRiwayat.isEnabled = false

        val dataRiwayat = RiwayatPerawatan(
            jenisPerawatan = jenis,
            tanggal = tanggal,
            catatan = catatan,
            createdAt = System.currentTimeMillis()
        )

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .collection("careRecords")
            .add(dataRiwayat)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Riwayat perawatan berhasil disimpan!",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
            .addOnFailureListener { error ->

                btnSimpanRiwayat.isEnabled = true

                Toast.makeText(
                    this,
                    "Gagal menyimpan: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
