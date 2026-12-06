package com.example.petcare

data class RiwayatPerawatan(
    val id: String = "",
    val jenisPerawatan: String = "",
    val tanggal: String = "",
    val catatan: String = "",
    val createdAt: Long = 0L
)