package com.example.petcare

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore

class DetailHewanActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var imgDetailHewan: ImageView
    private lateinit var tvNama: TextView
    private lateinit var tvJenis: TextView
    private lateinit var tvTanggal: TextView
    private lateinit var tvKelamin: TextView
    private lateinit var tvBerat: TextView

    private var petIdAktif: String = ""
    private var uidAktif: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_hewan)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        imgDetailHewan = findViewById(R.id.imgDetailHewan)
        tvNama = findViewById(R.id.tvDetailNama)
        tvJenis = findViewById(R.id.tvDetailJenis)
        tvTanggal = findViewById(R.id.tvDetailTanggal)
        tvKelamin = findViewById(R.id.tvDetailKelamin)
        tvBerat = findViewById(R.id.tvDetailBerat)

        val btnRiwayat = findViewById<Button>(R.id.btnRiwayat)
        val btnPengingat = findViewById<Button>(R.id.btnPengingat)
        val btnEdit = findViewById<Button>(R.id.btnEditHewan)
        val btnHapus = findViewById<Button>(R.id.btnHapusHewan)

        petIdAktif = intent.getStringExtra("petId") ?: ""
        uidAktif = auth.currentUser?.uid ?: ""

        if (petIdAktif.isEmpty() || uidAktif.isEmpty()) {
            finish()
            return
        }

        btnRiwayat.setOnClickListener {
            val intent = Intent(this, RiwayatPerawatanActivity::class.java)
            intent.putExtra("petId", petIdAktif)
            startActivity(intent)
        }

        btnPengingat.setOnClickListener {
            val intent = Intent(this, PengingatActivity::class.java)
            intent.putExtra("petId", petIdAktif)
            startActivity(intent)
        }

        btnEdit.setOnClickListener {
            val intent = Intent(this, EditHewanActivity::class.java)
            intent.putExtra("petId", petIdAktif)
            startActivity(intent)
        }

        btnHapus.setOnClickListener {
            konfirmasiHapusHewan()
        }
    }

    override fun onResume() {
        super.onResume()

        if (::db.isInitialized && petIdAktif.isNotEmpty()) {
            ambilDetailHewan()
        }
    }

    private fun ambilDetailHewan() {
        db.collection("users")
            .document(uidAktif)
            .collection("pets")
            .document(petIdAktif)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {

                    val foto = document.getString("photo")

                    if (!foto.isNullOrEmpty()) {
                        try {
                            imgDetailHewan.setImageURI(Uri.parse(foto))
                        } catch (e: Exception) {
                            imgDetailHewan.setImageResource(
                                android.R.drawable.ic_menu_gallery
                            )
                        }
                    } else {
                        imgDetailHewan.setImageResource(
                            android.R.drawable.ic_menu_gallery
                        )
                    }

                    tvNama.text = document.getString("nama") ?: "-"

                    tvJenis.text =
                        "${document.getString("jenis") ?: "-"} • ${document.getString("ras") ?: "-"}"

                    tvTanggal.text =
                        "Tanggal lahir: ${document.getString("tanggalLahir") ?: "-"}"

                    tvKelamin.text =
                        "Jenis kelamin: ${document.getString("jenisKelamin") ?: "-"}"

                    val berat = document.getDouble("berat") ?: 0.0
                    tvBerat.text = "Berat badan: $berat kg"

                } else {
                    Toast.makeText(
                        this,
                        "Data hewan tidak ditemukan",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Gagal mengambil detail hewan",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun konfirmasiHapusHewan() {
        AlertDialog.Builder(this)
            .setTitle("Hapus Data Hewan")
            .setMessage(
                "Apakah kamu yakin ingin menghapus data hewan beserta riwayat perawatan dan pengingatnya?"
            )
            .setPositiveButton("Ya, Hapus") { _, _ ->

                val referensiHewan = db.collection("users")
                    .document(uidAktif)
                    .collection("pets")
                    .document(petIdAktif)

                val referensiRiwayat =
                    referensiHewan.collection("careRecords")

                val referensiPengingat =
                    referensiHewan.collection("reminders")

                hapusIsiKoleksi(
                    referensi = referensiRiwayat,
                    setelahSelesai = {

                        hapusIsiKoleksi(
                            referensi = referensiPengingat,
                            sebelumHapus = { dokumen ->
                                NotificationHelper.batalkanPengingat(
                                    this,
                                    dokumen.id
                                )
                            },
                            setelahSelesai = {

                                referensiHewan.delete()
                                    .addOnSuccessListener {
                                        Toast.makeText(
                                            this,
                                            "Data hewan berhasil dihapus",
                                            Toast.LENGTH_SHORT
                                        ).show()

                                        finish()
                                    }
                                    .addOnFailureListener {
                                        tampilkanPesanGagal()
                                    }
                            },
                            saatGagal = {
                                tampilkanPesanGagal()
                            }
                        )
                    },
                    saatGagal = {
                        tampilkanPesanGagal()
                    }
                )
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun hapusIsiKoleksi(
        referensi: CollectionReference,
        sebelumHapus: (DocumentSnapshot) -> Unit = {},
        setelahSelesai: () -> Unit,
        saatGagal: () -> Unit
    ) {
        referensi
            .limit(450)
            .get()
            .addOnSuccessListener { hasil ->

                if (hasil.isEmpty) {
                    setelahSelesai()
                    return@addOnSuccessListener
                }

                val batch = db.batch()

                for (dokumen in hasil.documents) {
                    sebelumHapus(dokumen)
                    batch.delete(dokumen.reference)
                }

                batch.commit()
                    .addOnSuccessListener {
                        hapusIsiKoleksi(
                            referensi = referensi,
                            sebelumHapus = sebelumHapus,
                            setelahSelesai = setelahSelesai,
                            saatGagal = saatGagal
                        )
                    }
                    .addOnFailureListener {
                        saatGagal()
                    }
            }
            .addOnFailureListener {
                saatGagal()
            }
    }

    private fun tampilkanPesanGagal() {
        Toast.makeText(
            this,
            "Gagal menghapus data. Silakan coba lagi.",
            Toast.LENGTH_SHORT
        ).show()
    }
}
