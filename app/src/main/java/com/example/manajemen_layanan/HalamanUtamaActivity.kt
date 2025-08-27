package com.example.manajemen_layanan

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread
import kotlin.math.ceil
import kotlin.math.min
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import androidx.core.content.ContextCompat
import android.graphics.Paint
import android.util.TypedValue
import android.view.Gravity


class HalamanUtamaActivity : AppCompatActivity() {

    private lateinit var recyclerLaporan: RecyclerView
    private lateinit var laporanAdapter: LaporanAdapter

    private lateinit var txtSelesai: TextView
    private lateinit var txtProgress: TextView
    private lateinit var txtPengajuan: TextView
    private lateinit var etSearch: EditText
    private lateinit var pageInfoText: TextView
    private lateinit var prevButton: Button
    private lateinit var nextButton: Button
    private lateinit var pagesContainer: LinearLayout
    private lateinit var spinnerStatus: Spinner
    private lateinit var spinnerEntries: Spinner
    private lateinit var btnProfile: ImageView
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var btnMenu: ImageView


    private lateinit var periodeDropdown: LinearLayout
    private lateinit var tvPeriodeText: TextView
    private lateinit var paginationContainer: LinearLayout

    private var originalList: List<LaporanModel> = emptyList()
    private var currentFiltered: List<LaporanModel> = emptyList()

    private var statusFilter: String = "Semua"
    private var entriesPerPage = 5
    private var currentPage = 0

    private var savedToken: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.halamanutama_with_drawer)

        paginationContainer = findViewById(R.id.paginationContainer)

        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)
        btnMenu = findViewById(R.id.btnMenu)


        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        savedToken = sharedPref.getString("token", "")

        txtSelesai = findViewById(R.id.txtSelesai)
        txtProgress = findViewById(R.id.txtProgress)
        txtPengajuan = findViewById(R.id.txtPengajuan)
        etSearch = findViewById(R.id.etSearch)
        pageInfoText = findViewById(R.id.pageInfoText)
        prevButton = findViewById(R.id.prevButton)
        nextButton = findViewById(R.id.nextButton)
        pagesContainer = findViewById(R.id.pagesContainer)
        spinnerStatus = findViewById(R.id.spinnerStatus)
        spinnerEntries = findViewById(R.id.spinnerEntries)
        btnProfile = findViewById(R.id.btnProfile)

        periodeDropdown = findViewById(R.id.periodeDropdown)
        tvPeriodeText = findViewById(R.id.tvPeriodeText)

        recyclerLaporan = findViewById(R.id.recyclerLaporan)
        recyclerLaporan.layoutManager = LinearLayoutManager(this)
        laporanAdapter = LaporanAdapter(emptyList()) { item ->
            showDialogDetail(item) // Memanggil fungsi dialog detail
        }
        recyclerLaporan.adapter = laporanAdapter

        periodeDropdown.setOnClickListener { showDialogPeriode() }

        spinnerStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                statusFilter = when (position) {
                    0 -> "Semua"
                    1 -> "Pengajuan"
                    2 -> "Progress"
                    3 -> "Selesai"
                    else -> "Semua"
                }
                currentPage = 0
                updateRecycler()
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        spinnerEntries.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                entriesPerPage = when (position) {
                    0 -> 5
                    1 -> 10
                    2 -> 25
                    3 -> 50
                    else -> 5
                }
                currentPage = 0
                updateRecycler()
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                currentPage = 0
                updateRecycler()
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        prevButton.setOnClickListener {
            if (currentPage > 0) {
                currentPage--
                updateRecycler()
            }
        }
        nextButton.setOnClickListener {
            if ((currentPage + 1) * entriesPerPage < currentFiltered.size) {
                currentPage++
                updateRecycler()
            }
        }

        btnProfile.setOnClickListener { showPopupMenu(it) }

        btnMenu.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        navigationView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_dashboard -> {
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }

                R.id.nav_laporan -> {
                    startActivity(Intent(this, AjukanLaporanActivity::class.java))
                    true
                }

                R.id.nav_manual -> {
                    val pdfUrl = "https://drive.google.com/uc?export=download&id=1qmLvs6CmJW3Q9YVg0XeJ8gQv6iLrP0BN"
                    val intent = Intent(Intent.ACTION_VIEW)
                    intent.data = Uri.parse(pdfUrl)
                    startActivity(intent)
                    true
                }


                R.id.nav_cs -> {
                    Toast.makeText(this, "Fitur Customer Service belum tersedia", Toast.LENGTH_SHORT).show()
                    true
                }

                else -> false
            }
        }

        loadDataOkHttp()
    }

    override fun onResume() {
        super.onResume()
        loadDataOkHttp()
    }


    private fun showDialogDetail(item: LaporanModel) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_detail_laporan, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<TextView>(R.id.tvJudulMasalah).text = item.judul_masalah
        dialogView.findViewById<TextView>(R.id.tvTanggalPengajuan).text = item.tanggal_pengajuan
        dialogView.findViewById<TextView>(R.id.tvEstimasi).text =
            if (item.estimasi != null) "${item.estimasi} Hari" else "-"
        dialogView.findViewById<TextView>(R.id.tvStatus).text = item.status
        dialogView.findViewById<TextView>(R.id.tvDeskripsi).text = item.deskripsi ?: "-"

        val tvLampiran = dialogView.findViewById<TextView>(R.id.tvLampiran)
        if (!item.lampiran_url.isNullOrEmpty()) {
            tvLampiran.visibility = View.VISIBLE
            tvLampiran.text = "Lihat Lampiran"
            tvLampiran.setTextColor(ContextCompat.getColor(this, android.R.color.holo_blue_dark))
            tvLampiran.paintFlags = tvLampiran.paintFlags or Paint.UNDERLINE_TEXT_FLAG
            tvLampiran.setOnClickListener {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.lampiran_url))
                startActivity(intent)
            }
        } else {
            tvLampiran.visibility = View.VISIBLE
            tvLampiran.text = "-"
            tvLampiran.setTextColor(ContextCompat.getColor(this, android.R.color.black)) // biar netral
            tvLampiran.paintFlags = 0
            tvLampiran.setOnClickListener(null)
        }

        dialogView.findViewById<ImageView>(R.id.btnClose).setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }


    private fun showPopupMenu(view: View) {
        val popup = PopupMenu(this, view)
        popup.menuInflater.inflate(R.menu.menu_profile, popup.menu)
        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.menu_set_profile -> {
                    startActivity(Intent(this, SetProfileActivity::class.java))
                    true
                }

                R.id.menu_logout -> {
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    true
                }

                else -> false
            }
        }
        popup.show()
    }

    private fun loadDataOkHttp() {
        thread {
            try {
                if (savedToken.isNullOrEmpty()) {
                    runOnUiThread {
                        Toast.makeText(this, "Token kosong, silakan login ulang", Toast.LENGTH_LONG).show()
                    }
                    return@thread
                }

                val client = OkHttpClient()
                val request = Request.Builder()
                    .url("${Constant.BASE_URL}api/user-laporans")
                    .addHeader("Authorization", "Bearer $savedToken")
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string()

                if (!response.isSuccessful || body == null) {
                    runOnUiThread {
                        Toast.makeText(this, "Gagal load data", Toast.LENGTH_SHORT).show()
                    }
                    return@thread
                }

                val jsonObj = JSONObject(body)
                val arr = jsonObj.getJSONArray("laporan")
                val tempList = mutableListOf<LaporanModel>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    tempList.add(
                        LaporanModel(
                            id = obj.getInt("id"),
                            resi = obj.getString("resi"),
                            judul_masalah = obj.getString("judul_masalah"),
                            status = obj.getString("status"),
                            tanggal_pengajuan = obj.getString("tanggal_pengajuan"),
                            tanggal_selesai = if (obj.isNull("tanggal_selesai")) null else obj.getString("tanggal_selesai"),
                            estimasi = if (obj.isNull("estimasi")) null else obj.getInt("estimasi"),
                            deskripsi = if (obj.isNull("deskripsi")) null else obj.getString("deskripsi"),
                            lampiran = if (obj.isNull("lampiran")) null else obj.getString("lampiran"),
                            lampiran_url = if (obj.isNull("lampiran_url")) null else obj.getString("lampiran_url"),
                            lampiran_name = if (obj.isNull("lampiran_name")) null else obj.getString("lampiran_name")
                        )
                    )
                }

                runOnUiThread {
                    originalList = tempList
                    updateStatusCards(originalList)
                    updateRecycler()
                }

            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun updateStatusCards(dataList: List<LaporanModel>) {
        val totalSelesai = dataList.count { it.status.equals("Selesai", true) }
        val totalProgress = dataList.count { it.status.equals("Progress", true) }
        val totalPengajuan = dataList.count { it.status.equals("Pengajuan", true) }

        android.util.Log.d("DEBUG", "Selesai=$totalSelesai, Progress=$totalProgress, Pengajuan=$totalPengajuan")

        txtSelesai.text = "$totalSelesai\nSelesai"
        txtProgress.text = "$totalProgress\nProgress"
        txtPengajuan.text = "$totalPengajuan\nPengajuan"
    }

    private fun updateRecycler() {
        val searchText = etSearch.text.toString()
        var filtered = originalList.filter { item ->
            (statusFilter == "Semua" || item.status.equals(statusFilter, true)) &&
                    (item.resi.contains(searchText, true) || item.judul_masalah.contains(searchText, true))
        }

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        filtered = filtered.sortedWith(
            compareBy<LaporanModel> {
                // Prioritas status: Pengajuan=1, Progress=2, Selesai=3
                when (it.status?.lowercase()) {
                    "pengajuan" -> 1
                    "progress" -> 2
                    "selesai" -> 3
                    else -> 4
                }
            }.thenByDescending {
                // Dalam setiap status, urut tanggal terbaru
                try {
                    sdf.parse(it.tanggal_pengajuan)
                } catch (e: Exception) {
                    Date(0) // fallback jika format salah
                }
            }
        )


        currentFiltered = filtered
        val fromIndex = currentPage * entriesPerPage
        val toIndex = min(fromIndex + entriesPerPage, filtered.size)
        val pageList = if (fromIndex < filtered.size) filtered.subList(fromIndex, toIndex) else emptyList()

        laporanAdapter.updateData(pageList)
        val from = if (filtered.isNotEmpty()) fromIndex + 1 else 0
        val to = toIndex
        pageInfoText.text = "Menampilkan $from sampai $to dari ${filtered.size} data"

        val totalPages = if (filtered.isNotEmpty()) ceil(filtered.size.toDouble() / entriesPerPage.toDouble()).toInt() else 0

        prevButton.isEnabled = currentPage > 0
        nextButton.isEnabled = (currentPage + 1) * entriesPerPage < filtered.size

        updatePaginationButtons(totalPages)

        // ✅ Logika visibilitas container pagination
        if (totalPages <= 1) {
            paginationContainer.visibility = View.GONE
        } else {
            paginationContainer.visibility = View.VISIBLE
        }
    }

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

    private fun updatePaginationButtons(totalPages: Int) {
        pagesContainer.removeAllViews()

        for (i in 0 until totalPages) {
            val btn = TextView(this).apply {
                text = (i + 1).toString()
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(dp(8f), dp(4f), dp(8f), dp(4f))
                setBackgroundResource(R.drawable.button_pagination_selector)
                setTextColor(ContextCompat.getColor(context, android.R.color.black))
                gravity = Gravity.CENTER

                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(32f) // tinggi tombol
                ).apply { setMargins(dp(4f), 0, dp(4f), 0) }

                isSelected = (i == currentPage)
                setOnClickListener {
                    currentPage = i
                    updateRecycler()
                }
            }
            pagesContainer.addView(btn)
        }
    }

    private fun filterByDate(dari: String, sampai: String) {
        if (dari.isEmpty() || sampai.isEmpty()) return
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val dateFrom: Date
        val dateTo: Date
        try {
            dateFrom = sdf.parse(dari)!!
            dateTo = sdf.parse(sampai)!!
        } catch (e: Exception) {
            return
        }
        val apiFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        val filtered = originalList.filter { item ->
            try {
                val tanggalItem = apiFormat.parse(item.tanggal_pengajuan)
                tanggalItem != null && !tanggalItem.before(dateFrom) && !tanggalItem.after(dateTo)
            } catch (e: Exception) {
                false
            }
        }

        currentFiltered = filtered
        currentPage = 0
        val fromIndex = currentPage * entriesPerPage
        val toIndex = min(fromIndex + entriesPerPage, filtered.size)
        val pageList = if (fromIndex < filtered.size) filtered.subList(fromIndex, toIndex) else emptyList()

        laporanAdapter.updateData(pageList)
        val from = if (filtered.isNotEmpty()) fromIndex + 1 else 0
        val to = toIndex
        pageInfoText.text = "Menampilkan $from sampai $to dari ${filtered.size} data"

        val totalPages = if (filtered.isNotEmpty()) ceil(filtered.size.toDouble() / entriesPerPage.toDouble()).toInt() else 0
        updatePaginationButtons(totalPages)

        if (totalPages <= 1) {
            paginationContainer.visibility = View.GONE
        } else {
            paginationContainer.visibility = View.VISIBLE
        }

        tvPeriodeText.text = "$dari s/d $sampai"
    }

    private fun showDialogPeriode() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_periode, null)

        val etDari = dialogView.findViewById<EditText>(R.id.etDari)
        val etSampai = dialogView.findViewById<EditText>(R.id.etSampai)
        addDateFormatter(etDari)
        addDateFormatter(etSampai)
        val tvToday = dialogView.findViewById<TextView>(R.id.tvToday)
        val tv7Hari = dialogView.findViewById<TextView>(R.id.tv7Hari)
        val tv30Hari = dialogView.findViewById<TextView>(R.id.tv30Hari)
        val btnReset = dialogView.findViewById<Button>(R.id.btnReset)

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

        val datePickerListener = { editText: EditText ->
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, y, m, d ->
                val tanggal = String.format("%02d/%02d/%04d", d, m + 1, y)
                editText.setText(tanggal)
                filterByDate(etDari.text.toString(), etSampai.text.toString())
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        etDari.setOnClickListener { datePickerListener(etDari) }
        etSampai.setOnClickListener { datePickerListener(etSampai) }

        etDari.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                filterByDate(etDari.text.toString(), etSampai.text.toString())
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        etSampai.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                filterByDate(etDari.text.toString(), etSampai.text.toString())
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        tvToday.setOnClickListener {
            val today = sdf.format(Date())
            etDari.setText(today)
            etSampai.setText(today)
            filterByDate(today, today)
            tvPeriodeText.text = "Hari Ini"
        }

        tv7Hari.setOnClickListener {
            val cal = Calendar.getInstance()
            val sampai = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_MONTH, -6)
            val dari = sdf.format(cal.time)
            etDari.setText(dari)
            etSampai.setText(sampai)
            filterByDate(dari, sampai)
            tvPeriodeText.text = "7 Hari Terakhir"
        }

        tv30Hari.setOnClickListener {
            val cal = Calendar.getInstance()
            val sampai = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_MONTH, -29)
            val dari = sdf.format(cal.time)
            etDari.setText(dari)
            etSampai.setText(sampai)
            filterByDate(dari, sampai)
            tvPeriodeText.text = "30 Hari Terakhir"
        }

        btnReset.setOnClickListener {
            etDari.text.clear()
            etSampai.text.clear()
            tvPeriodeText.text = "Pilih periode..."
            updateRecycler()
        }

        AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("TERAPKAN", null)
            .show()
    }

    private fun addDateFormatter(editText: EditText) {
        editText.addTextChangedListener(object : TextWatcher {
            var isEditing = false
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (isEditing) return
                isEditing = true
                val digits = s.toString().replace("/", "")
                val builder = StringBuilder()
                for (i in digits.indices) {
                    builder.append(digits[i])
                    if ((i == 1 || i == 3) && i != digits.lastIndex) {
                        builder.append("/")
                    }
                }
                editText.setText(builder.toString())
                editText.setSelection(builder.length)
                isEditing = false
            }
        })
    }
}
