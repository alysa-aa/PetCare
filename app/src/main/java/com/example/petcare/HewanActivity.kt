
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
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class HewanActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var etCariHewan: EditText
    private lateinit var spFilterHewan: Spinner
    private lateinit var tvJumlahHewan: TextView
    private lateinit var tvPesanKosong: TextView
    private lateinit var rvDaftarHewan: RecyclerView
    private lateinit var bottomNavigation: BottomNavigationView

    private val semuaHewan = mutableListOf<Hewan>()
    private val daftarHewan = mutableListOf<Hewan>()

    private lateinit var adapter: HewanAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hewan)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        if (auth.currentUser == null) {
            finish()
            return
        }

        // Bottom Navigation
        bottomNavigation =
            findViewById(R.id.bottomNavigation)

        bottomNavigation.selectedItemId = R.id.navHewan

        bottomNavigation.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.navBeranda -> {
                    val intent = Intent(
                        this,
                        DashboardActivity::class.java
                    )

                    startActivity(intent)
                    finish()
                    true
                }

                R.id.navHewan -> true

                R.id.navProfil -> {
                    val intent = Intent(
                        this,
                        ProfileActivity::class.java
                    )

                    startActivity(intent)
                    finish()
                    true
                }

                else -> false
            }
        }

        // Inisialisasi komponen
        etCariHewan = findViewById(R.id.etCariHewan)
        spFilterHewan = findViewById(R.id.spFilterHewan)
        tvJumlahHewan = findViewById(R.id.tvJumlahHewan)
        tvPesanKosong = findViewById(R.id.tvPesanKosong)
        rvDaftarHewan = findViewById(R.id.rvDaftarHewan)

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

        ambilDaftarHewan()
    }

    // Mengambil daftar hewan dari Firestore
    private fun ambilDaftarHewan() {

        val uid = auth.currentUser?.uid ?: return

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
                    "Gagal memuat data hewan"

                Toast.makeText(
                    this,
                    "Gagal mengambil daftar hewan: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    // Pencarian dan filter jenis hewan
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

    // Memuat ulang data ketika kembali ke halaman
    override fun onResume() {
        super.onResume()

        if (::adapter.isInitialized) {

            val uid = auth.currentUser?.uid

            if (uid != null) {
                ambilDaftarHewan()
            } else {
                finish()
            }
        }
    }
}
