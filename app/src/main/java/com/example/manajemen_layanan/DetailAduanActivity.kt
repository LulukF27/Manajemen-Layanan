package com.example.manajemen_layanan

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.*

class DetailAduanActivity : AppCompatActivity() {

    private lateinit var tvResi: TextView
    private lateinit var tvStatus: TextView
    private lateinit var imgLampiran: ImageView
    private lateinit var tvTanggal: TextView
    private lateinit var tvDeskripsi: TextView
    private lateinit var btnBagikan: Button
    private lateinit var tvPengajuanDate: TextView
    private lateinit var tvProgressDate: TextView

    private val apiService = RetrofitClient.instance

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.detail_aduan)

        // init view
        tvResi = findViewById(R.id.tvResi)
        tvStatus = findViewById(R.id.tvStatus)
        imgLampiran = findViewById(R.id.imgLampiran)
        tvTanggal = findViewById(R.id.tvTanggal)
        tvDeskripsi = findViewById(R.id.tvDeskripsi)
        btnBagikan = findViewById(R.id.btnBagikan)
        tvPengajuanDate = findViewById(R.id.tvPengajuanDate)
        tvProgressDate = findViewById(R.id.tvProgressDate)

        // ambil resi dari Intent
        val resi = intent.getStringExtra("resi")
        if (resi != null) {
            loadDetail(resi)
        }

        // back ke dashboard ketika breadcrumb di klik
        findViewById<TextView>(R.id.tvDashboard).setOnClickListener {
            finish() // kembali ke activity sebelumnya
        }
    }

    private fun loadDetail(resi: String) {
        apiService.getPublicData().enqueue(object : Callback<DashboardResponse> {
            override fun onResponse(call: Call<DashboardResponse>, response: Response<DashboardResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    val laporanList = response.body()!!.latest_laporan

                    // cari berdasarkan resi
                    val laporan = laporanList.find { it.resi == resi }
                    laporan?.let { fillDetail(it) }
                }
            }

            override fun onFailure(call: Call<DashboardResponse>, t: Throwable) {
                Toast.makeText(this@DetailAduanActivity, "Gagal memuat data", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun formatTanggal(input: String?): String {
        if (input.isNullOrEmpty()) return "-"
        return try {
            val apiFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val uiFormat = SimpleDateFormat("dd MMMM yyyy", Locale("id", "ID"))
            val date = apiFormat.parse(input)
            uiFormat.format(date!!)
        } catch (e: Exception) {
            input // fallback kalau gagal parsing
        }
    }

    private fun fillDetail(laporan: LaporanDashboard) {
        tvResi.text = laporan.resi
        tvStatus.text = laporan.status

        // format tanggal
        tvTanggal.text = formatTanggal(laporan.tanggal_pengajuan)
        tvDeskripsi.text = laporan.masalah

        // status warna
        when (laporan.status.lowercase()) {
            "progress" -> tvStatus.setBackgroundResource(R.drawable.bg_status_progress)
            "selesai" -> tvStatus.setBackgroundResource(R.drawable.bg_status_selesai)
        }

        // lampiran (jika ada)
        if (!laporan.lampiran_url.isNullOrEmpty()) {
            Glide.with(this)
                .load(laporan.lampiran_url)
                .into(imgLampiran)
        } else {
            imgLampiran.setImageResource(R.drawable.ic_launcher_background)
        }

        // progres aduan
        tvPengajuanDate.text = formatTanggal(laporan.tanggal_pengajuan)
        if (laporan.status.equals("Progress", true)) {
            tvProgressDate.text = formatTanggal(laporan.tanggal_pengajuan)
        }

        // tombol bagikan
        btnBagikan.setOnClickListener {
            val shareUrl = "${Constant.BASE_URL}detail/${laporan.resi}"
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareUrl)
            }
            startActivity(Intent.createChooser(shareIntent, "Bagikan aduan via"))
        }
    }
}
