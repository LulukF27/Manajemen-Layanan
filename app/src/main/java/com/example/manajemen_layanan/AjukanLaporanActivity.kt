package com.example.manajemen_layanan

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.google.android.material.navigation.NavigationView
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class AjukanLaporanActivity : AppCompatActivity() {

    private lateinit var etTanggal: EditText
    private lateinit var btnTanggal: ImageButton
    private lateinit var etMasalah: EditText
    private lateinit var etDeskripsi: EditText
    private lateinit var txtLampiran: TextView
    private lateinit var btnAjukan: Button
    private lateinit var btnReset: Button
    private lateinit var tvNama: TextView
    private lateinit var tvInstansi: TextView
    private var selectedFileUri: Uri? = null
    private val FILE_PICK_CODE = 1001

    private lateinit var btnMenu: ImageView
    private lateinit var btnProfile: ImageView
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.ajukanlaporan_with_drawer)

        // Inisialisasi UI
        etTanggal = findViewById(R.id.edtTanggal)
        btnTanggal = findViewById(R.id.btnTanggal)
        etMasalah = findViewById(R.id.edtMasalah)
        etDeskripsi = findViewById(R.id.edtDeskripsi)
        txtLampiran = findViewById(R.id.txtLampiran)
        btnAjukan = findViewById(R.id.btnAjukan)
        btnReset = findViewById(R.id.btnReset)
        tvNama = findViewById(R.id.edtNama)
        tvInstansi = findViewById(R.id.edtInstansi)
        btnMenu = findViewById(R.id.btnMenu)
        btnProfile = findViewById(R.id.btnProfile)
        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)

        ambilUserDariSharedPref()

        btnMenu.setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        btnProfile.setOnClickListener {
            showPopupMenu(it)
        }

        navigationView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_dashboard -> {
                    val intent = Intent(this, HalamanUtamaActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    startActivity(intent)
                    drawerLayout.closeDrawer(GravityCompat.START)
                    true
                }
                R.id.nav_laporan -> {
                    startActivity(Intent(this, AjukanLaporanActivity::class.java))
                    true
                }
                R.id.nav_manual -> {
                    val pdfUrl = "https://drive.google.com/uc?export=download&id=1qmLvs6CmJW3Q9YVg0XeJ8gQv6iLrP0BN"
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(pdfUrl))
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

        etTanggal.addTextChangedListener(object : TextWatcher {
            var isFormatting = false
            override fun afterTextChanged(s: Editable?) {
                if (isFormatting) return
                isFormatting = true
                s?.let {
                    val clean = it.toString().replace("/", "")
                    val formatted = StringBuilder()
                    for (i in clean.indices) {
                        formatted.append(clean[i])
                        if ((i == 1 || i == 3) && i != clean.length - 1) {
                            formatted.append("/")
                        }
                    }
                    etTanggal.setText(formatted.toString())
                    etTanggal.setSelection(formatted.length)
                }
                isFormatting = false
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        btnTanggal.setOnClickListener { showDatePicker() }

        findViewById<LinearLayout>(R.id.lampiranLayout).setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "image/jpeg", "image/png"))
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(Intent.createChooser(intent, "Pilih Lampiran"), FILE_PICK_CODE)
        }

        btnAjukan.setOnClickListener { kirimLaporan() }
        btnReset.setOnClickListener { resetForm() }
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

    private fun getFileFromUri(uri: Uri): File {
        val fileName = contentResolver.query(uri, null, null, null, null)?.use {
            val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            it.moveToFirst()
            it.getString(nameIndex)
        } ?: "file"

        val inputStream = contentResolver.openInputStream(uri)
        val file = File(cacheDir, fileName)
        val outputStream = FileOutputStream(file)
        inputStream?.copyTo(outputStream)
        inputStream?.close()
        outputStream.close()
        return file
    }

    private fun getToken(): String {
        val prefs = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        return prefs.getString("token", "") ?: ""
    }

    private fun ambilUserDariSharedPref() {
        val prefs = getSharedPreferences("UserSession", Context.MODE_PRIVATE)
        tvNama.text = prefs.getString("nama", "Nama tidak ditemukan")
        tvInstansi.text = prefs.getString("instansi", "Instansi tidak ditemukan")
    }

    private fun showDatePicker() {
        val c = Calendar.getInstance()
        val dpd = DatePickerDialog(this, { _, y, m, d ->
            etTanggal.setText(String.format("%02d/%02d/%d", d, m + 1, y))
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
        dpd.show()
    }

    private fun formatTanggalToApi(input: String): String {
        return try {
            val inFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val outFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = inFormat.parse(input)
            outFormat.format(date!!)
        } catch (e: Exception) {
            Log.e("FormatTanggal", "Error parsing tanggal: ${e.message}")
            ""
        }
    }

    private fun kirimLaporan() {
        val tanggalInput = etTanggal.text.toString()
        val masalah = etMasalah.text.toString().trim()
        val deskripsi = etDeskripsi.text.toString().trim()

        if (tanggalInput.isEmpty() || masalah.isEmpty() || deskripsi.isEmpty()) {
            Toast.makeText(this, "Harap isi semua field", Toast.LENGTH_SHORT).show()
            return
        }

        val token = getToken()
        val tanggalApi = formatTanggalToApi(tanggalInput)

        if (selectedFileUri != null) {
            val file = getFileFromUri(selectedFileUri!!)
            val requestFile = file.asRequestBody(getMimeType(file).toMediaTypeOrNull())
            val lampiranPart = MultipartBody.Part.createFormData("lampiran", file.name, requestFile)
            val tanggalPart = tanggalApi.toRequestBody("text/plain".toMediaTypeOrNull())
            val masalahPart = masalah.toRequestBody("text/plain".toMediaTypeOrNull())
            val deskripsiPart = deskripsi.toRequestBody("text/plain".toMediaTypeOrNull())

            RetrofitClient.instance.createLaporanDenganLampiran(
                "Bearer $token", tanggalPart, masalahPart, deskripsiPart, lampiranPart
            ).enqueue(object : Callback<GeneralResponse> {
                override fun onResponse(call: Call<GeneralResponse>, response: Response<GeneralResponse>) {
                    if (response.isSuccessful && response.body()?.message != null) {
                        showSuccessToast()
                        resetForm()
                    } else {
                        Toast.makeText(this@AjukanLaporanActivity, "Gagal mengirim laporan", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<GeneralResponse>, t: Throwable) {
                    Toast.makeText(this@AjukanLaporanActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        } else {
            val laporan = LaporanRequest(tanggalApi, masalah, deskripsi)
            RetrofitClient.instance.createLaporanTanpaLampiran(
                "Bearer $token", laporan
            ).enqueue(object : Callback<GeneralResponse> {
                override fun onResponse(call: Call<GeneralResponse>, response: Response<GeneralResponse>) {
                    if (response.isSuccessful && response.body()?.message != null) {
                        showSuccessToast()
                        resetForm()
                    } else {
                        Toast.makeText(this@AjukanLaporanActivity, "Gagal mengirim laporan", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<GeneralResponse>, t: Throwable) {
                    Toast.makeText(this@AjukanLaporanActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }
    }

    private fun resetForm() {
        etTanggal.text.clear()
        etMasalah.text.clear()
        etDeskripsi.text.clear()
        txtLampiran.text = "Klik untuk upload file"
        selectedFileUri = null
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == FILE_PICK_CODE && resultCode == RESULT_OK) {
            data?.data?.let { uri ->
                val file = getFileFromUri(uri)
                if (file.length() <= 5 * 1024 * 1024) {
                    selectedFileUri = uri
                    txtLampiran.text = file.name
                } else {
                    Toast.makeText(this, "File terlalu besar (>5MB)", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showSuccessToast() {
        val inflater = layoutInflater
        val layout = inflater.inflate(R.layout.success_toast, null)
        val animation = AnimationUtils.loadAnimation(this, R.anim.slide_down)
        layout.startAnimation(animation)
        val toast = Toast(applicationContext)
        toast.duration = Toast.LENGTH_LONG
        toast.view = layout
        toast.setGravity(Gravity.TOP or Gravity.CENTER_HORIZONTAL, 0, 150)
        toast.show()
        val btnClose = layout.findViewById<ImageView>(R.id.btn_close_toast)
        btnClose.setOnClickListener { toast.cancel() }
    }

    private fun getMimeType(file: File): String {
        val uri = Uri.fromFile(file)
        return contentResolver.getType(uri) ?: "application/octet-stream"
    }
}
