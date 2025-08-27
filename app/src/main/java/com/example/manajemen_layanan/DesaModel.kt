package com.example.manajemen_layanan

data class DesaModel(
    val kode_desa: String,
    val nama_desa: String
)


data class UpdateProfileRequest(
    val nama: String,
    val email: String,
    val phone: String,
    val instansi: String,
    val jenis_instansi: String? = null
)






