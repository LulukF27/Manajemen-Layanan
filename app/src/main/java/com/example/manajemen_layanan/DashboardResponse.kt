package com.example.manajemen_layanan

data class DashboardResponse(
    val chart: List<ChartItem>,
    val latest_laporan: List<LaporanDashboard>
)

data class ChartItem(
    val tanggal_pengajuan: String,
    val status: String
)

data class LaporanDashboard(
    val resi: String,
    val masalah: String,
    val tanggal_pengajuan: String,
    val status: String,
    val lampiran: String?,
    val lampiran_url: String?
)
