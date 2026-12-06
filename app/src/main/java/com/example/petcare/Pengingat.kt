package com.example.petcare

data class Pengingat(
    val id: String = "",
    val jenisAktivitas: String = "",
    val tanggal: String = "",
    val waktu: String = "",
    val status: String = "Aktif",
    val createdAt: Long = 0L
)