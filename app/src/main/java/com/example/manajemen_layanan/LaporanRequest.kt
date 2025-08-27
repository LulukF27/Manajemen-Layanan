package com.example.manajemen_layanan

data class LaporanRequest(
    val tanggal: String,
    val masalah: String,
    val deskripsi: String
)
