package com.example.manajemen_layanan

data class User(
    val id: Int,
    val nama: String,
    val email: String,
    val phone: String?,
    val instansi: String?,
    val jenis_instansi: String?,
    val created_at: String?,
    val updated_at: String?
)
