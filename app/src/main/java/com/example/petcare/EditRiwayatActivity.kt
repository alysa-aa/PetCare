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

class EditRiwayatActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var spJenis: Spinner
    private lateinit var etTanggal: EditText
    private lateinit var etCatatan: EditText
    private lateinit var btnUpdate: Button

    private var petId = ""
    private var recordId = ""

    private val daftarJenis = listOf(
        "Vaksinasi",
        "Pemberian Obat",
        "Mandi",
        "Pemeriksaan"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_riwayat)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        petId = intent.getStringExtra("petId") ?: ""
        recordId = intent.getStringExtra("recordId") ?: ""

        spJenis = findViewById(R.id.spEditJenisPerawatan)
        etTanggal = findViewById(R.id.etEditTanggal)
        etCatatan = findViewById(R.id.etEditCatatan)
        btnUpdate = findViewById(R.id.btnUpdateRiwayat)

        if (auth.currentUser == null ||
            petId.isBlank() ||
            recordId.isBlank()
        ) {
            Toast.makeText(
                this,
                "Data riwayat tidak valid",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            daftarJenis
        )

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spJenis.adapter = adapter

        ambilDataRiwayat()

        btnUpdate.setOnClickListener {
            updateRiwayat()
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

    private fun ambilDataRiwayat() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .collection("careRecords")
            .document(recordId)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {

                    val jenis =
                        document.getString("jenisPerawatan") ?: ""

                    val tanggal =
                        document.getString("tanggal") ?: ""

                    val catatan =
                        document.getString("catatan") ?: ""

                    val posisi = daftarJenis.indexOf(jenis)

                    if (posisi >= 0) {
                        spJenis.setSelection(posisi)
                    }

                    etTanggal.setText(tanggal)
                    etCatatan.setText(catatan)

                } else {
                    Toast.makeText(
                        this,
                        "Riwayat tidak ditemukan",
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
            }
    }

    private fun updateRiwayat() {
        val uid = auth.currentUser?.uid ?: return

        val jenis = spJenis.selectedItem?.toString() ?: ""
        val tanggal = etTanggal.text.toString().trim()
        val catatan = etCatatan.text.toString().trim()

        if (jenis.isBlank() ||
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
                "Masukkan tanggal valid (dd/MM/yyyy) dan tidak melebihi hari ini",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        btnUpdate.isEnabled = false

        val data = hashMapOf<String, Any>(
            "jenisPerawatan" to jenis,
            "tanggal" to tanggal,
            "catatan" to catatan
        )

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .collection("careRecords")
            .document(recordId)
            .update(data)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Riwayat berhasil diperbarui!",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
            .addOnFailureListener { error ->

                btnUpdate.isEnabled = true

                Toast.makeText(
                    this,
                    "Gagal memperbarui: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
