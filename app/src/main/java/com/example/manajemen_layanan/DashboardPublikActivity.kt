package com.example.manajemen_layanan

import AduanAdapter
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.util.DisplayMetrics
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.LinearSmoothScroller.SNAP_TO_START
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.MarkerView
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.utils.MPPointF
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.*


// ==================== Activity ====================
class DashboardPublikActivity : AppCompatActivity() {

    // Ringkasan laporan
    private lateinit var tvPengajuanCount: TextView
    private lateinit var tvProgressCount: TextView
    private lateinit var tvSelesaiCount: TextView
    private lateinit var tvTanggal: TextView
    private lateinit var btnBuatAduan: LinearLayout
    private lateinit var btnPanduan: LinearLayout

    // Tab + ViewPager untuk grafik
    private lateinit var tabLayoutGrafik: TabLayout
    private lateinit var viewPagerGrafik: androidx.viewpager2.widget.ViewPager2

    // Tab + ViewPager untuk informasi layanan
    private lateinit var viewPagerInfo: androidx.viewpager2.widget.ViewPager2
    private lateinit var tabLayoutInfo: TabLayout

    // Aduan terbaru
    private lateinit var rvAduan: RecyclerView
    private lateinit var progressBar: ProgressBar
    private var aduanHandler: Handler? = null
    private var aduanRunnable: Runnable? = null
    private var aduanCurrentPosition = 0
    private lateinit var btnLeft: Button
    private lateinit var btnRight: Button


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dashboardpublik)

        bindViews()
        setupButtons()
        setTanggalHari()

        rvAduan.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        loadLaporanPublik()
        loadLatestAduan()
        setupGrafikTabs()


        // ====== Info ViewPager ======
        viewPagerInfo = findViewById(R.id.viewPagerInfo)
        tabLayoutInfo = findViewById(R.id.tabLayoutInfo)

        val layouts = listOf(
            R.layout.item_info_jam,
            R.layout.item_info_customer,
            R.layout.item_info_email
        )
        val adapter = InfoPagerAdapter(layouts)
        viewPagerInfo.adapter = adapter
        TabLayoutMediator(tabLayoutInfo, viewPagerInfo) { _, _ -> }.attach()
    }

    private fun bindViews() {
        try {
            tvPengajuanCount = findViewById(R.id.tvPengajuanCount)
            tvProgressCount = findViewById(R.id.tvProgressCount)
            tvSelesaiCount = findViewById(R.id.tvSelesaiCount)
            tvTanggal = findViewById(R.id.tvTanggal)
            btnBuatAduan = findViewById(R.id.btnBuatAduan)
            btnPanduan = findViewById(R.id.btnPanduan)
            tabLayoutGrafik = findViewById(R.id.tabLayoutGrafik)
            viewPagerGrafik = findViewById(R.id.viewPagerGrafik)
            rvAduan = findViewById(R.id.rvAduan)
            progressBar = findViewById(R.id.progressBar)
            btnLeft = findViewById(R.id.btnLeft)
            btnRight = findViewById(R.id.btnRight)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error binding views: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupButtons() {
        btnBuatAduan.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }
        btnPanduan.setOnClickListener {
            val pdfUrl = "https://drive.google.com/uc?export=download&id=1boKsC23dXdFGM1WzjJWnYCUvt-bIQNqN"
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(pdfUrl)))
        }
    }

    private fun setTanggalHari() {
        val current = Calendar.getInstance().time
        val formatter = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID"))
        tvTanggal.text = formatter.format(current)
    }

    private fun loadLaporanPublik() {
        try {
            RetrofitClient.instance.getPublicData()
                .enqueue(object : Callback<DashboardResponse> {
                    override fun onResponse(
                        call: Call<DashboardResponse>,
                        response: Response<DashboardResponse>
                    ) {
                        if (response.isSuccessful) {
                            val data = response.body()
                            if (data != null) {
                                updateLatestLaporan(data.chart)
                            }
                        } else {
                            Toast.makeText(
                                this@DashboardPublikActivity,
                                "Gagal memuat data publik",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    override fun onFailure(call: Call<DashboardResponse>, t: Throwable) {
                        Log.e("DashboardPublik", "Error loading data", t)
                        Toast.makeText(
                            this@DashboardPublikActivity,
                            "Error: ${t.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                })
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error loading data: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupAduanButtons() {
        val layoutManager = rvAduan.layoutManager as LinearLayoutManager
        val itemCount = rvAduan.adapter?.itemCount ?: return

        btnLeft.setOnClickListener {
            aduanCurrentPosition = if (aduanCurrentPosition - 1 < 0) itemCount - 1 else aduanCurrentPosition - 1
            layoutManager.smoothScrollToPosition(rvAduan, RecyclerView.State(), aduanCurrentPosition)
        }

        btnRight.setOnClickListener {
            aduanCurrentPosition = (aduanCurrentPosition + 1) % itemCount
            layoutManager.smoothScrollToPosition(rvAduan, RecyclerView.State(), aduanCurrentPosition)
        }
    }


    private fun loadLatestAduan() {
        progressBar.visibility = View.VISIBLE
        RetrofitClient.instance.getPublicData().enqueue(object : Callback<DashboardResponse> {
            override fun onResponse(call: Call<DashboardResponse>, response: Response<DashboardResponse>) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful) {
                    val latest = response.body()?.latest_laporan ?: emptyList()
                    val top6 = latest.take(6)

                    val adapter = AduanAdapter(top6) { aduan ->
                        // Pindah ke DetailAduanActivity dengan aman
                        try {
                            val intent = Intent(this@DashboardPublikActivity, DetailAduanActivity::class.java)
                            intent.putExtra("resi", aduan.resi)
                            startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(this@DashboardPublikActivity, "Detail tidak bisa dibuka", Toast.LENGTH_SHORT).show()
                        }
                    }

                    rvAduan.adapter = adapter

                    // Pasang SnapHelper supaya scroll lebih halus
                    val snapHelper = LinearSnapHelper()
                    snapHelper.attachToRecyclerView(rvAduan)

                    // Pastikan RecyclerView sudah layout sebelum auto-scroll
                    rvAduan.post {
                        startAutoScrollAduanSmooth()
                        setupAduanButtons()
                    }

                } else {
                    Toast.makeText(this@DashboardPublikActivity, "Gagal ambil aduan", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<DashboardResponse>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@DashboardPublikActivity, "Gagal ambil data", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // ==================== AUTO-SCROLL HALUS ====================
    private fun startAutoScrollAduanSmooth() {
        val adapter = rvAduan.adapter ?: return
        val itemCount = adapter.itemCount
        if (itemCount == 0) return

        val layoutManager = rvAduan.layoutManager as LinearLayoutManager
        aduanHandler = Handler(mainLooper)
        aduanCurrentPosition = 0

        aduanRunnable = object : Runnable {
            override fun run() {
                val count = rvAduan.adapter?.itemCount ?: 0
                if (count == 0) return

                // geser posisi
                aduanCurrentPosition = (aduanCurrentPosition + 1) % count

                val smoothScroller = object : LinearSmoothScroller(this@DashboardPublikActivity) {
                    override fun getHorizontalSnapPreference(): Int = SNAP_TO_START
                    override fun calculateSpeedPerPixel(displayMetrics: DisplayMetrics): Float {
                        return 150f / displayMetrics.densityDpi // kecepatan scroll, bisa diubah
                    }
                }
                smoothScroller.targetPosition = aduanCurrentPosition
                layoutManager.startSmoothScroll(smoothScroller)

                // ulangi setiap 3 detik
                aduanHandler?.postDelayed(this, 3000)
            }
        }

        // mulai auto-scroll setelah RecyclerView siap
        rvAduan.post { aduanHandler?.postDelayed(aduanRunnable!!, 3000) }
    }

    private fun stopAutoScrollAduan() {
        aduanHandler?.removeCallbacks(aduanRunnable!!)
    }

    override fun onPause() {
        super.onPause()
        stopAutoScrollAduan()
    }



    private fun updateLatestLaporan(chartList: List<ChartItem>) {
        val pengajuanCount = chartList.count { it.status.contains("Pengajuan", true) }
        val progressCount = chartList.count { it.status.contains("Progress", true) }
        val selesaiCount = chartList.count { it.status.contains("Selesai", true) }

        tvPengajuanCount.text = pengajuanCount.toString()
        tvProgressCount.text = progressCount.toString()
        tvSelesaiCount.text = selesaiCount.toString()
    }

    private fun setupGrafikTabs() {
        viewPagerGrafik.adapter = GrafikPagerAdapter(this)
        TabLayoutMediator(tabLayoutGrafik, viewPagerGrafik) { tab, position ->
            tab.text = if (position == 0)
                "Statistik Aduan Harian"
            else
                "Statistik Aduan Bulanan"
        }.attach()
    }

    private inner class GrafikPagerAdapter(activity: AppCompatActivity) :
        FragmentStateAdapter(activity) {
        override fun getItemCount(): Int = 2
        override fun createFragment(position: Int): Fragment {
            // pastikan referensinya ke class top-level di bawah
            return if (position == 0) GrafikHarianFragment() else GrafikBulananFragment()
        }
    }
}

// ==================== InfoPagerAdapter (untuk ViewPager Info) ====================
class InfoPagerAdapter(
    private val layouts: List<Int>
) : RecyclerView.Adapter<InfoPagerAdapter.InfoViewHolder>() {

    inner class InfoViewHolder(view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InfoViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(viewType, parent, false)
        return InfoViewHolder(view)
    }

    override fun getItemCount(): Int = layouts.size

    override fun getItemViewType(position: Int): Int = layouts[position]

    override fun onBindViewHolder(holder: InfoViewHolder, position: Int) {
        val view = holder.itemView
        when (layouts[position]) {
            R.layout.item_info_email -> {
                val btn = view.findViewById<Button>(R.id.btnEmail)
                btn?.setOnClickListener {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:kominfo@kebumenkab.go.id")
                    }
                    view.context.startActivity(intent)
                }
            }
            R.layout.item_info_customer -> {
                val btn = view.findViewById<Button>(R.id.btnCust)
                btn?.setOnClickListener {
                    val url = "https://wa.me/6281325568441"
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    view.context.startActivity(intent)
                }
            }
            R.layout.item_info_jam -> {
                // Tidak ada tombol
            }
        }
    }
}

// ==================== Fragment Grafik Harian ====================
class GrafikHarianFragment : Fragment(R.layout.fragment_grafik_harian) {

    private lateinit var spinnerTahun: Spinner
    private lateinit var spinnerBulan: Spinner
    private lateinit var lineChart: LineChart

    // simpan map di level class
    private val pengajuanMap = mutableMapOf<Int, Int>()
    private val selesaiMap = mutableMapOf<Int, Int>()

    private val bulanList = listOf(
        "Januari","Februari","Maret","April","Mei","Juni",
        "Juli","Agustus","September","Oktober","November","Desember"
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        spinnerTahun = view.findViewById(R.id.spinnerTahunHarian)
        spinnerBulan = view.findViewById(R.id.spinnerBulanHarian)
        lineChart = view.findViewById(R.id.chartHarian)

        setupSpinnerTahun()
        setupSpinnerBulan()
        setupChart()

        spinnerTahun.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, v: View?, pos: Int, id: Long) {
                loadGrafikHarian()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
        spinnerBulan.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, v: View?, pos: Int, id: Long) {
                loadGrafikHarian()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        loadGrafikHarian()
    }

    private fun setupSpinnerTahun() {
        val tahunSekarang = Calendar.getInstance().get(Calendar.YEAR)
        val tahunList = (2025..tahunSekarang).toList().reversed()
        spinnerTahun.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            tahunList
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerTahun.setSelection(0)
    }

    private fun setupSpinnerBulan() {
        spinnerBulan.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            bulanList
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerBulan.setSelection(Calendar.getInstance().get(Calendar.MONTH))
    }

    private fun setupChart() {
        lineChart.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            setPinchZoom(true)

            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            axisRight.isEnabled = false

            axisLeft.setDrawGridLines(true)
            axisLeft.granularity = 1f
            axisLeft.axisMinimum = 0f

            xAxis.labelRotationAngle = -90f
            xAxis.granularity = 1f
            xAxis.setLabelCount(7, true)

            legend.isEnabled = false

            marker = CustomMarkerView(
                requireContext(),
                R.layout.marker_view,
                pengajuanMap,
                selesaiMap
            )
        }
    }

    private fun loadGrafikHarian() {
        val tahun = spinnerTahun.selectedItem.toString().toInt()
        val bulan = spinnerBulan.selectedItemPosition + 1 // Januari = 1

        RetrofitClient.instance.getPublicData().enqueue(object : Callback<DashboardResponse> {
            override fun onResponse(call: Call<DashboardResponse>, response: Response<DashboardResponse>) {
                if (response.isSuccessful) {
                    val data = response.body()?.chart ?: emptyList() // <-- sesuaikan dengan API

                    pengajuanMap.clear()
                    selesaiMap.clear()

                    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
                    val filtered = data.filter {
                        try {
                            val dateStr = if (it.tanggal_pengajuan.length >= 10) it.tanggal_pengajuan.substring(0, 10) else it.tanggal_pengajuan
                            val date = LocalDate.parse(dateStr, formatter)
                            date.year == tahun && date.monthValue == bulan
                        } catch (e: Exception) { false }
                    }

                    val maxDay = YearMonth.of(tahun, bulan).lengthOfMonth()
                    for (laporan in filtered) {
                        try {
                            val dateStr = if (laporan.tanggal_pengajuan.length >= 10) laporan.tanggal_pengajuan.substring(0, 10) else laporan.tanggal_pengajuan
                            val date = LocalDate.parse(dateStr, formatter)
                            val day = date.dayOfMonth

                            when {
                                laporan.status.contains("Pengajuan", true) -> pengajuanMap[day] = pengajuanMap.getOrDefault(day, 0) + 1
                                laporan.status.contains("Selesai", true) -> selesaiMap[day] = selesaiMap.getOrDefault(day, 0) + 1
                            }
                        } catch (_: Exception) { }
                    }

                    val entriesPengajuan = ArrayList<Entry>()
                    val entriesSelesai = ArrayList<Entry>()
                    for (i in 1..maxDay) {
                        entriesPengajuan.add(Entry(i.toFloat(), pengajuanMap[i]?.toFloat() ?: 0f))
                        entriesSelesai.add(Entry(i.toFloat(), selesaiMap[i]?.toFloat() ?: 0f))
                    }

                    val dataSetPengajuan = LineDataSet(entriesPengajuan, "Pengajuan").apply {
                        color = Color.RED
                        circleColors = listOf(Color.RED)
                        setDrawValues(false)
                    }
                    val dataSetSelesai = LineDataSet(entriesSelesai, "Selesai").apply {
                        color = Color.GREEN
                        circleColors = listOf(Color.GREEN)
                        setDrawValues(false)
                    }

                    lineChart.xAxis.labelCount = maxDay
                    lineChart.xAxis.granularity = 1f
                    lineChart.data = LineData(dataSetPengajuan, dataSetSelesai)
                    lineChart.invalidate()
                }
            }

            override fun onFailure(call: Call<DashboardResponse>, t: Throwable) {
                Toast.makeText(requireContext(), "Gagal ambil data", Toast.LENGTH_SHORT).show()
            }
        })
    }


    // ----- MarkerView Harian -----
    class CustomMarkerView(
        context: Context,
        layoutResource: Int,
        private val pengajuanMap: Map<Int, Int>,
        private val selesaiMap: Map<Int, Int>
    ) : MarkerView(context, layoutResource) {

        private val tvTanggal: TextView = findViewById(R.id.tvTanggal)
        private val tvPengajuan: TextView = findViewById(R.id.tvPengajuan)
        private val tvSelesai: TextView = findViewById(R.id.tvSelesai)

        override fun refreshContent(e: Entry?, highlight: Highlight?) {
            if (e != null) {
                val day = e.x.toInt()
                tvTanggal.text = "$day"
                tvPengajuan.text = "Pengajuan: ${pengajuanMap[day] ?: 0}"
                tvSelesai.text = "Selesai: ${selesaiMap[day] ?: 0}"
            }
            super.refreshContent(e, highlight)
        }

        override fun getOffset(): MPPointF {
            return MPPointF(-(width / 2).toFloat(), -height.toFloat())
        }
    }
}

// ==================== Fragment Grafik Bulanan ====================
class GrafikBulananFragment : Fragment(R.layout.fragment_grafik_bulanan) {

    private lateinit var spinnerTahun: Spinner
    private lateinit var barChart: BarChart

    private val bulanList = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )

    private val pengajuanMap = mutableMapOf<Int, Int>()
    private val selesaiMap = mutableMapOf<Int, Int>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        spinnerTahun = view.findViewById(R.id.spinnerTahunBulanan)
        barChart = view.findViewById(R.id.chartBulanan)

        setupSpinnerTahun()
        setupChart()

        spinnerTahun.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, v: View?, pos: Int, id: Long) {
                loadGrafikBulanan()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        loadGrafikBulanan()
    }

    private fun setupSpinnerTahun() {
        val tahunSekarang = Calendar.getInstance().get(Calendar.YEAR)
        val tahunList = (2025..tahunSekarang).toList().reversed()
        spinnerTahun.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            tahunList
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerTahun.setSelection(0)
    }

    private fun setupChart() {
        barChart.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            setPinchZoom(true)

            axisRight.isEnabled = false
            axisLeft.setDrawGridLines(false)
            axisLeft.granularity = 10f
            axisLeft.isGranularityEnabled = true
            axisLeft.axisMinimum = 0f

            xAxis.axisMinimum = 0f
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            xAxis.granularity = 1f
            xAxis.isGranularityEnabled = true
            xAxis.valueFormatter = IndexAxisValueFormatter(bulanList)
            xAxis.labelCount = 12
            xAxis.labelRotationAngle = -45f

            legend.isEnabled = false

            marker = CustomMarkerView(
                requireContext(),
                R.layout.marker_view_bulanan,
                pengajuanMap,
                selesaiMap,
                bulanList
            )
        }
    }

    private fun loadGrafikBulanan() {
        val tahun = spinnerTahun.selectedItem.toString().toInt()

        RetrofitClient.instance.getPublicData().enqueue(object : Callback<DashboardResponse> {
            override fun onResponse(call: Call<DashboardResponse>, response: Response<DashboardResponse>) {
                if (response.isSuccessful) {
                    val data = response.body()?.chart ?: emptyList() // <-- sesuaikan API

                    pengajuanMap.clear()
                    selesaiMap.clear()

                    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
                    for (laporan in data) {
                        try {
                            val dateStr = if (laporan.tanggal_pengajuan.length >= 10) laporan.tanggal_pengajuan.substring(0, 10) else laporan.tanggal_pengajuan
                            val date = LocalDate.parse(dateStr, formatter)
                            if (date.year == tahun) {
                                val bulan = date.monthValue
                                when {
                                    laporan.status.contains("Pengajuan", true) -> pengajuanMap[bulan] = pengajuanMap.getOrDefault(bulan, 0) + 1
                                    laporan.status.contains("Selesai", true) -> selesaiMap[bulan] = selesaiMap.getOrDefault(bulan, 0) + 1
                                }
                            }
                        } catch (_: Exception) { }
                    }

                    val entriesPengajuan = ArrayList<BarEntry>()
                    val entriesSelesai = ArrayList<BarEntry>()
                    for (i in 0..11) {
                        entriesPengajuan.add(BarEntry(i.toFloat(), pengajuanMap[i + 1]?.toFloat() ?: 0f))
                        entriesSelesai.add(BarEntry(i.toFloat(), selesaiMap[i + 1]?.toFloat() ?: 0f))
                    }

                    val dataSetPengajuan = BarDataSet(entriesPengajuan, "Pengajuan").apply { color = Color.RED; setDrawValues(false) }
                    val dataSetSelesai = BarDataSet(entriesSelesai, "Selesai").apply { color = Color.GREEN; setDrawValues(false) }

                    val barData = BarData(dataSetPengajuan, dataSetSelesai)
                    val groupSpace = 0.2f; val barSpace = 0.05f; val barWidth = 0.35f
                    barData.barWidth = barWidth

                    barChart.data = barData
                    barChart.groupBars(0f, groupSpace, barSpace)
                    barChart.xAxis.axisMinimum = 0f
                    barChart.xAxis.axisMaximum = barChart.data.xMax
                    // === Tambahan untuk kelipatan 10 di sumbu Y ===
                    val maxValue = maxOf(
                        (pengajuanMap.values.maxOrNull() ?: 0),
                        (selesaiMap.values.maxOrNull() ?: 0)
                    )
                    val yMax = ((maxValue + 9) / 10) * 10
                    barChart.axisLeft.axisMaximum = if (yMax < 10) 10f else yMax.toFloat()
                    barChart.axisLeft.granularity = 10f
                    barChart.axisLeft.isGranularityEnabled = true

                    barChart.invalidate()
                }
            }

            override fun onFailure(call: Call<DashboardResponse>, t: Throwable) {
                Toast.makeText(requireContext(), "Gagal ambil data", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // ----- MarkerView Bulanan -----
    class CustomMarkerView(
        context: Context,
        layoutResource: Int,
        private val pengajuanMap: Map<Int, Int>,
        private val selesaiMap: Map<Int, Int>,
        private val bulanList: List<String>
    ) : MarkerView(context, layoutResource) {

        private val tvBulan: TextView = findViewById(R.id.tvBulan)
        private val tvPengajuan: TextView = findViewById(R.id.tvPengajuan)
        private val tvSelesai: TextView = findViewById(R.id.tvSelesai)

        override fun refreshContent(e: Entry?, highlight: Highlight?) {
            if (e != null) {
                val idx = e.x.toInt()
                val namaBulan = if (idx in 0..11) bulanList[idx] else "-"
                val bulanKe = idx + 1
                tvBulan.text = namaBulan
                tvPengajuan.text = "Pengajuan: ${pengajuanMap[bulanKe] ?: 0}"
                tvSelesai.text = "Selesai: ${selesaiMap[bulanKe] ?: 0}"
            }
            super.refreshContent(e, highlight)
        }

        override fun getOffset(): MPPointF {
            return MPPointF(-(width / 2).toFloat(), -height.toFloat())
        }
    }
}