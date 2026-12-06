package com.example.petcare

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Locale

class TambahHewanActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var imgFotoHewan: ImageView
    private lateinit var btnSimpan: Button

    private var fotoHewanUri: Uri? = null

    private val pilihFotoLauncher =
        registerForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->

            if (uri != null) {
                fotoHewanUri = uri
                imgFotoHewan.setImageURI(uri)

                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: SecurityException) {
                    // Izin permanen mungkin tidak tersedia.
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tambah_hewan)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        imgFotoHewan = findViewById(R.id.imgFotoHewan)
        btnSimpan = findViewById(R.id.btnSimpanHewan)

        val btnPilihFoto =
            findViewById<Button>(R.id.btnPilihFoto)

        btnPilihFoto.setOnClickListener {
            pilihFotoLauncher.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }

        val etNama =
            findViewById<EditText>(R.id.etNamaHewan)

        val etJenis =
            findViewById<EditText>(R.id.etJenisHewan)

        val etRas =
            findViewById<EditText>(R.id.etRas)

        val etTanggal =
            findViewById<EditText>(R.id.etTanggalLahir)

        val etBerat =
            findViewById<EditText>(R.id.etBerat)

        val rgJenisKelamin =
            findViewById<RadioGroup>(R.id.rgJenisKelamin)

        btnSimpan.setOnClickListener {

            val nama = etNama.text.toString().trim()
            val jenis = etJenis.text.toString().trim()
            val ras = etRas.text.toString().trim()
            val tanggal = etTanggal.text.toString().trim()
            val beratInput = etBerat.text.toString().trim()

            val jenisKelamin = when (
                rgJenisKelamin.checkedRadioButtonId
            ) {
                R.id.rbJantan -> "Jantan"
                R.id.rbBetina -> "Betina"
                else -> ""
            }

            val berat = beratInput.toDoubleOrNull()

            when {

                nama.isEmpty() ||
                        jenis.isEmpty() ||
                        ras.isEmpty() ||
                        tanggal.isEmpty() ||
                        beratInput.isEmpty() -> {

                    Toast.makeText(
                        this,
                        "Semua data harus diisi",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                jenisKelamin.isEmpty() -> {

                    Toast.makeText(
                        this,
                        "Pilih jenis kelamin hewan",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                berat == null ||
                        !berat.isFinite() ||
                        berat <= 0 -> {

                    Toast.makeText(
                        this,
                        "Masukkan berat badan yang valid",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                !tanggalValid(tanggal) -> {

                    Toast.makeText(
                        this,
                        "Format tanggal harus dd/MM/yyyy",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                else -> {
                    simpanDataHewan(
                        nama,
                        jenis,
                        ras,
                        tanggal,
                        jenisKelamin,
                        berat
                    )
                }
            }
        }
    }

    // Memeriksa format tanggal lahir
    private fun tanggalValid(tanggal: String): Boolean {

        val formatTanggal = SimpleDateFormat(
            "dd/MM/yyyy",
            Locale.getDefault()
        ).apply {
            isLenient = false
        }

        val hasil = try {
            formatTanggal.parse(tanggal)
        } catch (e: Exception) {
            null
        }

        return hasil != null &&
                formatTanggal.format(hasil) == tanggal
    }

    // Menyimpan data hewan ke Firestore
    private fun simpanDataHewan(
        nama: String,
        jenis: String,
        ras: String,
        tanggal: String,
        jenisKelamin: String,
        berat: Double
    ) {

        val uid = auth.currentUser?.uid

        if (uid == null) {
            Toast.makeText(
                this,
                "Silakan login kembali",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        btnSimpan.isEnabled = false

        val dataHewan = hashMapOf(
            "nama" to nama,
            "jenis" to jenis,
            "ras" to ras,
            "tanggalLahir" to tanggal,
            "jenisKelamin" to jenisKelamin,
            "berat" to berat,
            "photo" to (fotoHewanUri?.toString() ?: ""),
            "createdAt" to System.currentTimeMillis()
        )

        db.collection("users")
            .document(uid)
            .collection("pets")
            .add(dataHewan)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Data hewan berhasil disimpan!",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
            .addOnFailureListener { error ->

                btnSimpan.isEnabled = true

                Toast.makeText(
                    this,
                    "Gagal menyimpan: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
