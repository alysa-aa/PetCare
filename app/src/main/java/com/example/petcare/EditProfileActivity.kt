package com.example.petcare

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EditProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var etEditNamaProfil: EditText
    private lateinit var btnSimpanProfil: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        etEditNamaProfil =
            findViewById(R.id.etEditNamaProfil)

        btnSimpanProfil =
            findViewById(R.id.btnSimpanProfil)

        if (auth.currentUser == null) {
            Toast.makeText(
                this,
                "Silakan login kembali",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        ambilNamaLama()

        btnSimpanProfil.setOnClickListener {
            simpanPerubahanProfil()
        }
    }

    // Mengambil nama pengguna sebelumnya
    private fun ambilNamaLama() {

        val pengguna = auth.currentUser ?: return

        btnSimpanProfil.isEnabled = false

        db.collection("users")
            .document(pengguna.uid)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {
                    val nama = document.getString("nama") ?: ""
                    etEditNamaProfil.setText(nama)
                } else {
                    Toast.makeText(
                        this,
                        "Data profil belum ditemukan",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                btnSimpanProfil.isEnabled = true
            }
            .addOnFailureListener { error ->

                btnSimpanProfil.isEnabled = true

                Toast.makeText(
                    this,
                    "Gagal mengambil data profil: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    // Menyimpan nama baru
    private fun simpanPerubahanProfil() {

        val pengguna = auth.currentUser

        if (pengguna == null) {
            Toast.makeText(
                this,
                "Silakan login kembali",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        val namaBaru =
            etEditNamaProfil.text.toString().trim()

        if (namaBaru.isBlank()) {
            etEditNamaProfil.error = "Nama tidak boleh kosong"
            etEditNamaProfil.requestFocus()
            return
        }

        if (namaBaru.length < 2) {
            etEditNamaProfil.error =
                "Nama minimal 2 karakter"
            etEditNamaProfil.requestFocus()
            return
        }

        btnSimpanProfil.isEnabled = false

        db.collection("users")
            .document(pengguna.uid)
            .update("nama", namaBaru)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Profil berhasil diperbarui!",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
            .addOnFailureListener { error ->

                btnSimpanProfil.isEnabled = true

                Toast.makeText(
                    this,
                    "Gagal memperbarui profil: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
