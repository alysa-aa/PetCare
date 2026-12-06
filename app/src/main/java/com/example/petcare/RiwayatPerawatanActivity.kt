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

class RiwayatPerawatanActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvNamaHewanRiwayat: TextView
    private lateinit var tvRiwayatKosong: TextView
    private lateinit var btnTambahRiwayat: Button
    private lateinit var rvRiwayatPerawatan: RecyclerView

    private val daftarRiwayat = mutableListOf<RiwayatPerawatan>()
    private lateinit var adapter: RiwayatPerawatanAdapter

    private var petId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_riwayat_perawatan)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        petId = intent.getStringExtra("petId") ?: ""

        tvNamaHewanRiwayat = findViewById(R.id.tvNamaHewanRiwayat)
        tvRiwayatKosong = findViewById(R.id.tvRiwayatKosong)
        btnTambahRiwayat = findViewById(R.id.btnTambahRiwayat)
        rvRiwayatPerawatan = findViewById(R.id.rvRiwayatPerawatan)

        if (petId.isBlank() || auth.currentUser == null) {
            Toast.makeText(
                this,
                "Data hewan tidak valid",
                Toast.LENGTH_SHORT
            ).show()
            finish()
            return
        }

        adapter = RiwayatPerawatanAdapter(
            daftarRiwayat,
            onEdit = { riwayat ->
                val intent = Intent(this, EditRiwayatActivity::class.java)
                intent.putExtra("petId", petId)
                intent.putExtra("recordId", riwayat.id)
                startActivity(intent)
            },
            onHapus = { riwayat ->
                hapusRiwayat(riwayat)
            }
        )

        rvRiwayatPerawatan.layoutManager = LinearLayoutManager(this)
        rvRiwayatPerawatan.adapter = adapter

        btnTambahRiwayat.setOnClickListener {
            val intent = Intent(this, TambahRiwayatActivity::class.java)
            intent.putExtra("petId", petId)
            startActivity(intent)
        }

        ambilNamaHewan()
        ambilRiwayat()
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
                    tvNamaHewanRiwayat.text =
                        "Riwayat perawatan $nama"
                }
            }
    }

    private fun ambilRiwayat() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .collection("pets")
            .document(petId)
            .collection("careRecords")
            .get()
            .addOnSuccessListener { result ->

                daftarRiwayat.clear()

                for (document in result) {
                    val riwayat = document
                        .toObject(RiwayatPerawatan::class.java)
                        .copy(id = document.id)

                    daftarRiwayat.add(riwayat)
                }

                adapter.notifyDataSetChanged()
                perbaruiTampilanKosong()
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Gagal mengambil riwayat: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun perbaruiTampilanKosong() {
        if (daftarRiwayat.isEmpty()) {
            tvRiwayatKosong.visibility = View.VISIBLE
            rvRiwayatPerawatan.visibility = View.GONE
        } else {
            tvRiwayatKosong.visibility = View.GONE
            rvRiwayatPerawatan.visibility = View.VISIBLE
        }
    }

    private fun hapusRiwayat(riwayat: RiwayatPerawatan) {
        val uid = auth.currentUser?.uid ?: return

        AlertDialog.Builder(this)
            .setTitle("Hapus Riwayat")
            .setMessage(
                "Apakah kamu yakin ingin menghapus riwayat ${riwayat.jenisPerawatan}?"
            )
            .setPositiveButton("Hapus") { _, _ ->

                db.collection("users")
                    .document(uid)
                    .collection("pets")
                    .document(petId)
                    .collection("careRecords")
                    .document(riwayat.id)
                    .delete()
                    .addOnSuccessListener {
                        Toast.makeText(
                            this,
                            "Riwayat berhasil dihapus",
                            Toast.LENGTH_SHORT
                        ).show()

                        ambilRiwayat()
                    }
                    .addOnFailureListener { error ->
                        Toast.makeText(
                            this,
                            "Gagal menghapus: ${error.localizedMessage}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onResume() {
        super.onResume()

        if (::adapter.isInitialized && petId.isNotBlank()) {
            ambilRiwayat()
        }
    }
}
