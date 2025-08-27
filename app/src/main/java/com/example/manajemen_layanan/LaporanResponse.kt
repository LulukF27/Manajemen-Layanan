package com.example.manajemen_layanan

data class LaporanResponse(
    val message: String,
    val laporan: List<LaporanModel>
)
