package com.example.manajemen_layanan

data class LaporanModel(
    val id: Int,
    val resi: String,
    val judul_masalah: String,
    val status: String,
    val tanggal_pengajuan: String,
    val tanggal_selesai: String?,
    val estimasi: Int?,
    val deskripsi: String?,
    val lampiran: String?,
    val lampiran_url: String?,
    val lampiran_name: String?
)

