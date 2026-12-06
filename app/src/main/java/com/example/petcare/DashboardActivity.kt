package com.example.petcare

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class DashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvNamaPengguna: TextView
    private lateinit var tvJumlahHewan: TextView
    private lateinit var tvPesanKosong: TextView
    private lateinit var rvDaftarHewan: RecyclerView
    private lateinit var etCariHewan: EditText
    private lateinit var spFilterHewan: Spinner
    private lateinit var bottomNavigation: BottomNavigationView

    private val semuaHewan = mutableListOf<Hewan>()
    private val daftarHewan = mutableListOf<Hewan>()

    private lateinit var adapter: HewanAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val uid = auth.currentUser?.uid

        if (uid == null) {
            finish()
            return
        }

        // Bottom Navigation
        bottomNavigation =
            findViewById(R.id.bottomNavigation)

        bottomNavigation.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.navBeranda -> true

                R.id.navHewan -> {
                    startActivity(
                        Intent(this, HewanActivity::class.java)
                    )
                    true
                }

                R.id.navProfil -> {
                    startActivity(
                        Intent(this, ProfileActivity::class.java)
                    )
                    true
                }

                else -> false
            }
        }

        // Inisialisasi komponen
        tvNamaPengguna = findViewById(R.id.tvNamaPengguna)
        tvJumlahHewan = findViewById(R.id.tvJumlahHewan)
        tvPesanKosong = findViewById(R.id.tvPesanKosong)
        rvDaftarHewan = findViewById(R.id.rvDaftarHewan)
        etCariHewan = findViewById(R.id.etCariHewan)
        spFilterHewan = findViewById(R.id.spFilterHewan)

        val btnTambahHewan =
            findViewById<Button>(R.id.btnTambahHewan)

        // Adapter daftar hewan
        adapter = HewanAdapter(daftarHewan) { hewan ->

            val intent = Intent(
                this,
                DetailHewanActivity::class.java
            )

            intent.putExtra("petId", hewan.id)
            startActivity(intent)
        }

        rvDaftarHewan.layoutManager =
            LinearLayoutManager(this)

        rvDaftarHewan.adapter = adapter

        // Pilihan filter jenis hewan
        val pilihanFilter = listOf(
            "Semua Jenis",
            "Kucing",
            "Anjing",
            "Kelinci",
            "Burung"
        )

        val spinnerAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            pilihanFilter
        )

        spinnerAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spFilterHewan.adapter = spinnerAdapter

        // Pencarian nama hewan
        etCariHewan.addTextChangedListener(
            object : android.text.TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    tampilkanHewan()
                }

                override fun afterTextChanged(
                    s: android.text.Editable?
                ) {}
            }
        )

        // Filter jenis hewan
        spFilterHewan.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    tampilkanHewan()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {}
            }

        // Tombol tambah hewan
        btnTambahHewan.setOnClickListener {
            startActivity(
                Intent(this, TambahHewanActivity::class.java)
            )
        }

        ambilNamaPengguna(uid)
        ambilDaftarHewan(uid)
    }

    // Mengatur halaman aktif setiap kali Dashboard tampil
    override fun onResume() {
        super.onResume()

        if (::bottomNavigation.isInitialized) {
            bottomNavigation.selectedItemId = R.id.navBeranda
        }

        if (::adapter.isInitialized) {
            val uid = auth.currentUser?.uid

            if (uid != null) {
                ambilNamaPengguna(uid)
                ambilDaftarHewan(uid)
            } else {
                finish()
            }
        }
    }

    // Mengambil nama pengguna dari Firestore
    private fun ambilNamaPengguna(uid: String) {

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->

                val nama = document.getString("nama")
                    ?.takeIf { it.isNotBlank() }
                    ?: "Sahabat PetCare"

                tvNamaPengguna.text = "Halo, $nama!"
            }
            .addOnFailureListener {
                tvNamaPengguna.text =
                    "Halo, Sahabat PetCare!"
            }
    }

    // Mengambil daftar hewan dari Firestore
    private fun ambilDaftarHewan(uid: String) {

        db.collection("users")
            .document(uid)
            .collection("pets")
            .get()
            .addOnSuccessListener { result ->

                semuaHewan.clear()

                for (document in result) {

                    val hewan = document
                        .toObject(Hewan::class.java)
                        .copy(id = document.id)

                    semuaHewan.add(hewan)
                }

                tampilkanHewan()
            }
            .addOnFailureListener { error ->

                tvPesanKosong.visibility = View.VISIBLE
                rvDaftarHewan.visibility = View.GONE

                tvPesanKosong.text =
                    "Gagal memuat daftar hewan."

                android.widget.Toast.makeText(
                    this,
                    "Gagal mengambil daftar hewan: ${error.localizedMessage}",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
    }

    // Pencarian dan filter hewan
    private fun tampilkanHewan() {

        val kataKunci =
            etCariHewan.text.toString().trim()

        val jenisDipilih =
            spFilterHewan.selectedItem?.toString()
                ?: "Semua Jenis"

        val hasilFilter = semuaHewan.filter { hewan ->

            val cocokNama = hewan.nama.contains(
                kataKunci,
                ignoreCase = true
            )

            val cocokJenis =
                jenisDipilih == "Semua Jenis" ||
                        hewan.jenis.contains(
                            jenisDipilih,
                            ignoreCase = true
                        )

            cocokNama && cocokJenis
        }

        daftarHewan.clear()
        daftarHewan.addAll(hasilFilter)

        adapter.notifyDataSetChanged()

        tvJumlahHewan.text =
            "${daftarHewan.size} Hewan"

        if (daftarHewan.isEmpty()) {

            tvPesanKosong.visibility = View.VISIBLE
            rvDaftarHewan.visibility = View.GONE

            tvPesanKosong.text =
                if (semuaHewan.isEmpty()) {
                    "Belum ada hewan peliharaan. Yuk, tambahkan hewan kesayanganmu!"
                } else {
                    "Hewan tidak ditemukan. Coba kata kunci atau filter lainnya."
                }

        } else {

            tvPesanKosong.visibility = View.GONE
            rvDaftarHewan.visibility = View.VISIBLE
        }
    }
}
