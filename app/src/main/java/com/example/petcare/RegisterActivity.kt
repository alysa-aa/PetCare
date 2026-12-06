package com.example.petcare

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etNama = findViewById<EditText>(R.id.etNama)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etKonfirmasiPassword =
            findViewById<EditText>(R.id.etKonfirmasiPassword)

        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvLogin = findViewById<TextView>(R.id.tvLogin)

        btnRegister.setOnClickListener {

            val nama = etNama.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val konfirmasiPassword =
                etKonfirmasiPassword.text.toString()

            when {
                nama.isEmpty() -> {
                    etNama.error = "Nama harus diisi"
                    etNama.requestFocus()
                }

                email.isEmpty() -> {
                    etEmail.error = "Email harus diisi"
                    etEmail.requestFocus()
                }

                !android.util.Patterns.EMAIL_ADDRESS
                    .matcher(email).matches() -> {
                    etEmail.error = "Format email tidak valid"
                    etEmail.requestFocus()
                }

                password.isEmpty() -> {
                    etPassword.error = "Password harus diisi"
                    etPassword.requestFocus()
                }

                password.length < 6 -> {
                    etPassword.error =
                        "Password minimal 6 karakter"
                    etPassword.requestFocus()
                }

                konfirmasiPassword.isEmpty() -> {
                    etKonfirmasiPassword.error =
                        "Konfirmasi password harus diisi"
                    etKonfirmasiPassword.requestFocus()
                }

                password != konfirmasiPassword -> {
                    etKonfirmasiPassword.error =
                        "Password tidak cocok"
                    etKonfirmasiPassword.requestFocus()
                }

                else -> {
                    btnRegister.isEnabled = false

                    auth.createUserWithEmailAndPassword(
                        email,
                        password
                    ).addOnCompleteListener(this) { task ->

                        if (task.isSuccessful) {

                            val uid = auth.currentUser?.uid

                            if (uid == null) {
                                btnRegister.isEnabled = true

                                Toast.makeText(
                                    this,
                                    "Akun dibuat, tetapi identitas pengguna tidak ditemukan",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@addOnCompleteListener
                            }

                            val dataPengguna = hashMapOf(
                                "nama" to nama,
                                "email" to email
                            )

                            db.collection("users")
                                .document(uid)
                                .set(dataPengguna)
                                .addOnSuccessListener {

                                    Toast.makeText(
                                        this,
                                        "Registrasi berhasil! Silakan login.",
                                        Toast.LENGTH_LONG
                                    ).show()

                                    finish()
                                }
                                .addOnFailureListener { error ->

                                    btnRegister.isEnabled = true

                                    Toast.makeText(
                                        this,
                                        "Akun berhasil dibuat, tetapi data profil gagal disimpan: ${error.localizedMessage}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }

                        } else {

                            btnRegister.isEnabled = true

                            Toast.makeText(
                                this,
                                task.exception?.localizedMessage
                                    ?: "Registrasi gagal",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        }

        tvLogin.setOnClickListener {
            finish()
        }
    }
}
