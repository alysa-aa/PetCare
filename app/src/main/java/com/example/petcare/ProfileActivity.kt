package com.example.petcare

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import java.io.FileOutputStream

class ProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var imgFotoProfil: ImageView
    private lateinit var tvProfilNama: TextView
    private lateinit var tvProfilEmail: TextView

    private lateinit var btnPilihFoto: Button
    private lateinit var btnLogout: Button
    private lateinit var btnEditProfil: Button

    private lateinit var pilihFotoLauncher:
            ActivityResultLauncher<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        if (auth.currentUser == null) {
            kembaliKeLogin()
            return
        }

        // Membuka galeri HP
        pilihFotoLauncher = registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            if (uri != null) {
                simpanFotoLokal(uri)
            }
        }

        // Bottom Navigation
        val bottomNavigation =
            findViewById<BottomNavigationView>(R.id.bottomNavigation)

        bottomNavigation.selectedItemId = R.id.navProfil

        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {

                R.id.navBeranda -> {
                    val intent = Intent(this, DashboardActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    startActivity(intent)
                    finish()
                    true
                }

                R.id.navHewan -> {
                    startActivity(Intent(this, HewanActivity::class.java))
                    finish()
                    true
                }

                R.id.navProfil -> true

                else -> false
            }
        }

        // Inisialisasi komponen
        imgFotoProfil = findViewById(R.id.imgFotoProfil)
        tvProfilNama = findViewById(R.id.tvProfilNama)
        tvProfilEmail = findViewById(R.id.tvProfilEmail)

        btnPilihFoto = findViewById(R.id.btnPilihFoto)
        btnLogout = findViewById(R.id.btnLogout)
        btnEditProfil = findViewById(R.id.btnEditProfil)

        // Tombol pilih foto
        btnPilihFoto.setOnClickListener {
            pilihFotoLauncher.launch("image/*")
        }

        // Tombol Edit Profil
        btnEditProfil.setOnClickListener {
            startActivity(
                Intent(this, EditProfileActivity::class.java)
            )
        }

        // Tombol Logout
        btnLogout.setOnClickListener {
            konfirmasiLogout()
        }

        tampilkanFotoTersimpan()
        tampilkanProfil()
    }

    // Menyimpan foto ke penyimpanan internal aplikasi
    private fun simpanFotoLokal(uri: Uri) {
        try {
            val fileFoto = File(filesDir, "foto_profil.jpg")

            contentResolver.openInputStream(uri).use { input ->
                if (input == null) {
                    Toast.makeText(
                        this,
                        "Foto tidak dapat dibaca",
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }

                FileOutputStream(fileFoto).use { output ->
                    input.copyTo(output)
                }
            }

            tampilkanFotoTersimpan()

            Toast.makeText(
                this,
                "Foto profil berhasil disimpan!",
                Toast.LENGTH_SHORT
            ).show()

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Gagal menyimpan foto: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Menampilkan foto yang tersimpan
    private fun tampilkanFotoTersimpan() {
        val fileFoto = File(filesDir, "foto_profil.jpg")

        if (fileFoto.exists()) {
            Glide.with(this)
                .load(fileFoto)
                .placeholder(R.drawable.bg_foto_profil)
                .error(android.R.drawable.ic_menu_myplaces)
                .circleCrop()
                .into(imgFotoProfil)
        } else {
            imgFotoProfil.setImageResource(
                android.R.drawable.ic_menu_myplaces
            )
        }
    }

    // Mengambil informasi pengguna dari Firestore
    private fun tampilkanProfil() {
        val pengguna = auth.currentUser

        if (pengguna == null) {
            kembaliKeLogin()
            return
        }

        tvProfilEmail.text = pengguna.email ?: "-"

        db.collection("users")
            .document(pengguna.uid)
            .get()
            .addOnSuccessListener { document ->

                val nama = document.getString("nama")
                    ?.takeIf { it.isNotBlank() }
                    ?: "Pengguna PetCare"

                tvProfilNama.text = nama
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Gagal mengambil profil: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    override fun onResume() {
        super.onResume()

        if (::auth.isInitialized && auth.currentUser != null) {
            tampilkanProfil()
            tampilkanFotoTersimpan()
        }
    }

    // Konfirmasi Logout
    private fun konfirmasiLogout() {
        AlertDialog.Builder(this)
            .setTitle("Keluar dari Akun")
            .setMessage("Apakah kamu yakin ingin keluar dari PetCare?")
            .setPositiveButton("Ya, Keluar") { _, _ ->
                auth.signOut()
                kembaliKeLogin()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // Kembali ke halaman Login
    private fun kembaliKeLogin() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
