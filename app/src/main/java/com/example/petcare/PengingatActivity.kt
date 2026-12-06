package com.example.petcare

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class PengingatActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvNamaHewanPengingat: TextView
    private lateinit var tvPengingatKosong: TextView
    private lateinit var rvDaftarPengingat: RecyclerView
    private lateinit var adapter: PengingatAdapter

    private val daftarPengingat = mutableListOf<Pengingat>()

    private var petId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_daftar_pengingat)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        petId = intent.getStringExtra("petId") ?: ""

        tvNamaHewanPengingat =
            findViewById(R.id.tvNamaHewanPengingat)

        tvPengingatKosong =
            findViewById(R.id.tvPengingatKosong)

        rvDaftarPengingat =
            findViewById(R.id.rvDaftarPengingat)

        val btnTambahPengingat =
            findViewById<Button>(R.id.btnTambahPengingat)

        if (auth.currentUser == null) {
            Toast.makeText(
                this,
                "Silakan login terlebih dahulu",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        if (petId.isBlank()) {
            Toast.makeText(
                this,
                "Data hewan tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        adapter = PengingatAdapter(
            daftarPengingat,
            onEdit = { pengingat ->

                val intent = Intent(
                    this,
                    EditPengingatActivity::class.java
                )

                intent.putExtra("petId", petId)
                intent.putExtra("reminderId", pengingat.id)

                startActivity(intent)
            },
            onHapus = { pengingat ->
                hapusPengingat(pengingat)
            }
        )

        rvDaftarPengingat.layoutManager =
            LinearLayoutManager(this)

        rvDaftarPengingat.adapter = adapter

        btnTambahPengingat.setOnClickListener {

            val intent = Intent(
                this,
                TambahPengingatActivity::class.java
            )

            intent.putExtra("petId", petId)
            startActivity(intent)
        }

        ambilNamaHewan()
    }

    private fun ambilNamaHewan() {

        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {
                    val nama = document.getString("nama") ?: "Hewan"

                    tvNamaHewanPengingat.text =
                        "Jadwal perawatan $nama"
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Gagal mengambil nama hewan",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun ambilDaftarPengingat() {

        val uid = auth.currentUser?.uid

        if (uid == null) {
            tvPengingatKosong.visibility = View.VISIBLE
            rvDaftarPengingat.visibility = View.GONE
            return
        }

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .collection("reminders")
            .get()
            .addOnSuccessListener { result ->

                daftarPengingat.clear()

                for (document in result) {

                    val pengingat = document
                        .toObject(Pengingat::class.java)
                        .copy(id = document.id)

                    daftarPengingat.add(pengingat)
                }

                adapter.notifyDataSetChanged()

                if (daftarPengingat.isEmpty()) {
                    tvPengingatKosong.visibility = View.VISIBLE
                    rvDaftarPengingat.visibility = View.GONE
                } else {
                    tvPengingatKosong.visibility = View.GONE
                    rvDaftarPengingat.visibility = View.VISIBLE
                }
            }
            .addOnFailureListener { error ->

                Toast.makeText(
                    this,
                    "Gagal mengambil pengingat: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun hapusPengingat(pengingat: Pengingat) {

        val uid = auth.currentUser?.uid ?: return

        AlertDialog.Builder(this)
            .setTitle("Hapus Pengingat")
            .setMessage(
                "Yakin ingin menghapus pengingat ${pengingat.jenisAktivitas}?"
            )
            .setPositiveButton("Hapus") { _, _ ->

                db.collection("users")
                    .document(uid)
                    .collection("pets")
                    .document(petId)
                    .collection("reminders")
                    .document(pengingat.id)
                    .delete()
                    .addOnSuccessListener {

                        NotificationHelper.batalkanPengingat(
                            this,
                            pengingat.id
                        )

                        Toast.makeText(
                            this,
                            "Pengingat berhasil dihapus",
                            Toast.LENGTH_SHORT
                        ).show()

                        ambilDaftarPengingat()
                    }
                    .addOnFailureListener {

                        Toast.makeText(
                            this,
                            "Gagal menghapus pengingat",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onResume() {
        super.onResume()

        if (::adapter.isInitialized) {
            ambilDaftarPengingat()
        }
    }
}
