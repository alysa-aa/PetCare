package com.example.petcare

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EditHewanActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var etNama: EditText
    private lateinit var etJenis: EditText
    private lateinit var etRas: EditText
    private lateinit var etTanggal: EditText
    private lateinit var etBerat: EditText

    private lateinit var rgJenisKelamin: RadioGroup
    private lateinit var rbJantan: RadioButton
    private lateinit var rbBetina: RadioButton

    private lateinit var imgEditFotoHewan: ImageView
    private lateinit var btnSimpan: Button

    private var fotoBaruUri: Uri? = null
    private var fotoLama: String = ""
    private var petId: String = ""

    private val pilihFotoLauncher =
        registerForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->

            if (uri != null) {
                fotoBaruUri = uri
                imgEditFotoHewan.setImageURI(uri)

                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Izin permanen mungkin tidak tersedia.
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_hewan)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        imgEditFotoHewan =
            findViewById(R.id.imgEditFotoHewan)

        etNama = findViewById(R.id.etEditNamaHewan)
        etJenis = findViewById(R.id.etEditJenisHewan)
        etRas = findViewById(R.id.etEditRas)
        etTanggal = findViewById(R.id.etEditTanggalLahir)
        etBerat = findViewById(R.id.etEditBerat)

        rgJenisKelamin =
            findViewById(R.id.rgEditJenisKelamin)

        rbJantan = findViewById(R.id.rbEditJantan)
        rbBetina = findViewById(R.id.rbEditBetina)

        btnSimpan =
            findViewById(R.id.btnSimpanEditHewan)

        val btnPilihEditFoto =
            findViewById<Button>(R.id.btnPilihEditFoto)

        btnPilihEditFoto.setOnClickListener {
            pilihFotoLauncher.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }

        petId = intent.getStringExtra("petId") ?: ""

        if (petId.isBlank() || auth.currentUser == null) {
            Toast.makeText(
                this,
                "Data hewan tidak valid",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        ambilDataHewan()

        btnSimpan.setOnClickListener {
            simpanPerubahan()
        }
    }

    // Mengambil data hewan dari Firestore
    private fun ambilDataHewan() {

        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {

                    etNama.setText(
                        document.getString("nama") ?: ""
                    )

                    etJenis.setText(
                        document.getString("jenis") ?: ""
                    )

                    etRas.setText(
                        document.getString("ras") ?: ""
                    )

                    etTanggal.setText(
                        document.getString("tanggalLahir") ?: ""
                    )

                    val berat =
                        document.getDouble("berat") ?: 0.0

                    etBerat.setText(berat.toString())

                    when (document.getString("jenisKelamin")) {
                        "Jantan" -> rbJantan.isChecked = true
                        "Betina" -> rbBetina.isChecked = true
                    }

                    fotoLama =
                        document.getString("photo") ?: ""

                    if (fotoLama.isNotBlank()) {
                        try {
                            imgEditFotoHewan.setImageURI(
                                Uri.parse(fotoLama)
                            )
                        } catch (_: Exception) {
                            tampilkanFotoDefault()
                        }
                    } else {
                        tampilkanFotoDefault()
                    }

                } else {
                    Toast.makeText(
                        this,
                        "Data hewan tidak ditemukan",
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

    private fun tampilkanFotoDefault() {
        imgEditFotoHewan.setImageResource(
            android.R.drawable.ic_menu_gallery
        )
    }

    // Validasi format tanggal dan tanggal lahir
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

    // Menyimpan perubahan data hewan
    private fun simpanPerubahan() {

        val uid = auth.currentUser?.uid ?: return

        val nama = etNama.text.toString().trim()
        val jenis = etJenis.text.toString().trim()
        val ras = etRas.text.toString().trim()
        val tanggal = etTanggal.text.toString().trim()

        val berat = etBerat.text.toString()
            .trim()
            .toDoubleOrNull()

        val jenisKelamin = when (
            rgJenisKelamin.checkedRadioButtonId
        ) {
            R.id.rbEditJantan -> "Jantan"
            R.id.rbEditBetina -> "Betina"
            else -> ""
        }

        when {

            nama.isEmpty() ||
                    jenis.isEmpty() ||
                    ras.isEmpty() ||
                    tanggal.isEmpty() -> {

                Toast.makeText(
                    this,
                    "Semua data harus diisi",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            jenisKelamin.isEmpty() -> {

                Toast.makeText(
                    this,
                    "Pilih jenis kelamin hewan",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            berat == null ||
                    !berat.isFinite() ||
                    berat <= 0 -> {

                Toast.makeText(
                    this,
                    "Masukkan berat badan yang valid",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            !tanggalValid(tanggal) -> {

                Toast.makeText(
                    this,
                    "Masukkan tanggal lahir yang valid (dd/MM/yyyy)",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
        }

        btnSimpan.isEnabled = false

        val dataPerubahan = hashMapOf<String, Any>(
            "nama" to nama,
            "jenis" to jenis,
            "ras" to ras,
            "tanggalLahir" to tanggal,
            "jenisKelamin" to jenisKelamin,
            "berat" to berat,
            "photo" to (fotoBaruUri?.toString() ?: fotoLama)
        )

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .update(dataPerubahan)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Data hewan berhasil diperbarui!",
                    Toast.LENGTH_SHORT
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
