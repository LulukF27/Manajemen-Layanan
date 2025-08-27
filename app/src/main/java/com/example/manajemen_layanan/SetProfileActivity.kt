package com.example.manajemen_layanan

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.manajemen_layanan.model.ApiResponse
import com.google.android.material.navigation.NavigationView
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.io.FileOutputStream


class SetProfileActivity : AppCompatActivity() {

    private lateinit var etNama: EditText
    private lateinit var etEmail: EditText
    private lateinit var etTelepon: EditText
    private lateinit var etInstansi: EditText
    private lateinit var btnSimpan: Button
    private lateinit var btnBatal: Button
    private lateinit var imgProfile: ImageView
    private lateinit var btnUbahFoto: Button
    private var selectedImageUri: Uri? = null

    private lateinit var btnMenu: ImageView
    private lateinit var btnProfile: ImageView
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView

    private var selectedInstansiName: String? = null
    private var selectedInstansiId: String? = null
    private var selectedKecamatanId: Int? = null
    private var selectedDesaId: String?= null
    private var jenisInstansi: String? = null

    private var listKecamatan: List<KecamatanModel> = listOf()
    private var listDesa: List<DesaModel> = listOf()
    private var listPemda: List<PemdaModel> = listOf()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.set_profile_with_drawer)

        // Inisialisasi view
        etNama = findViewById(R.id.etNama)
        etEmail = findViewById(R.id.etEmail)
        etTelepon = findViewById(R.id.etTelepon)
        etInstansi = findViewById(R.id.etInstansi)
        btnSimpan = findViewById(R.id.btnSimpan)
        btnBatal = findViewById(R.id.btnBatal)
        imgProfile = findViewById(R.id.imgProfile)
        btnUbahFoto = findViewById(R.id.btnUbahFoto)

        // Ambil dari SharedPreferences
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val nama = sharedPref.getString("nama", "")
        val email = sharedPref.getString("email", "")
        val instansi = sharedPref.getString("instansi", "")
        val jenisInstansiSaved = sharedPref.getString("jenis_instansi", null)
        val phone = sharedPref.getString("phone", "")
        val profileUrl = sharedPref.getString("profile_url", "")

        btnMenu = findViewById(R.id.btnMenu)
        btnProfile = findViewById(R.id.btnProfile)
        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)

        etNama.setText(nama)
        etEmail.setText(email)
        etInstansi.setText(instansi)
        etTelepon.setText(phone)

        etInstansi.apply {
            isFocusable = false
            isClickable = true
            isCursorVisible = false
            keyListener = null
            setOnClickListener {
                showInstansiDialog()
            }
        }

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

        if (!instansi.isNullOrBlank()) {
            selectedInstansiName = instansi
            jenisInstansi = jenisInstansiSaved
        }

        // Load foto profil pakai Glide
        if (!profileUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load(profileUrl)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .placeholder(R.drawable.ic_person)
                .into(imgProfile)
        }

        etInstansi.setOnClickListener {
            showInstansiDialog()
        }

        // Tombol Simpan
        btnSimpan.setOnClickListener {
            val namaBaru = etNama.text.toString().trim()
            val emailBaru = etEmail.text.toString().trim()
            val phoneBaru = etTelepon.text.toString().trim()

            val instansiBaru = selectedInstansiName?.trim() ?: etInstansi.text.toString().trim()
            val idInstansiBaru = selectedInstansiId
            val jenisBaru = jenisInstansi ?: run {
                if (listDesa.any { it.nama_desa == instansiBaru }) "desa" else "pemda"
            }

            if (namaBaru.isEmpty() || emailBaru.isEmpty() || phoneBaru.isEmpty() || instansiBaru.isEmpty()) {
                Toast.makeText(this, "Semua field wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (jenisBaru.isBlank()) {
                Toast.makeText(this, "Jenis instansi tidak diketahui, silakan pilih instansi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            updateProfile(namaBaru, emailBaru, phoneBaru, instansiBaru, jenisBaru)
        }

        // Tombol Batal
        btnBatal.setOnClickListener {
            finish()
        }

        // Tombol Ubah Foto
        btnUbahFoto.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            startActivityForResult(intent, 2001)
        }
    }

    private fun showInstansiDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_pilih_instansi, null)
        val dialog = AlertDialog.Builder(this).setView(dialogView).create()

        val btnDesa = dialogView.findViewById<Button>(R.id.btnDesa)
        val btnPerda = dialogView.findViewById<Button>(R.id.btnPerda)
        val layoutDesa = dialogView.findViewById<LinearLayout>(R.id.layoutDesa)
        val layoutPerda = dialogView.findViewById<LinearLayout>(R.id.layoutPerda)

        val spinnerKecamatan = dialogView.findViewById<Spinner>(R.id.spinnerKecamatan)
        val spinnerDesa = dialogView.findViewById<Spinner>(R.id.spinnerDesa)
        val spinnerInstansi = dialogView.findViewById<Spinner>(R.id.spinnerInstansi)

        val btnReset = dialogView.findViewById<Button>(R.id.btnReset)
        val btnSimpan = dialogView.findViewById<Button>(R.id.btnSimpan)

        // Tambahkan intercept supaya Spinner tampilkan dialog search custom
        fun makeSearchable(spinner: Spinner, dataList: () -> List<String>) {
            spinner.setOnTouchListener { _, event ->
                if (event.action == android.view.MotionEvent.ACTION_UP) {
                    val allItems = dataList()
                    if (allItems.isEmpty()) return@setOnTouchListener true

                    val searchDialog = AlertDialog.Builder(this).create()
                    val searchView = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(20, 20, 20, 20)

                        val etSearch = EditText(context).apply {
                            hint = "Cari..."
                        }
                        val listView = ListView(context).apply {
                            divider = null
                            dividerHeight = 0
                        }

                        addView(etSearch)
                        addView(listView)

                        val adapter = ArrayAdapter(context, android.R.layout.simple_list_item_1, allItems.toMutableList())
                        listView.adapter = adapter

                        etSearch.addTextChangedListener(object : android.text.TextWatcher {
                            override fun afterTextChanged(s: android.text.Editable?) {}
                            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                                adapter.filter.filter(s)
                            }
                        })

                        listView.setOnItemClickListener { _, _, position, _ ->
                            val selected = adapter.getItem(position)
                            val index = allItems.indexOf(selected)
                            spinner.setSelection(index)
                            searchDialog.dismiss()
                        }
                    }

                    searchDialog.setView(searchView)
                    searchDialog.show()
                }
                true
            }
        }

        // Pasang search untuk tiap spinner
        makeSearchable(spinnerKecamatan) { listOf("Pilih Kecamatan") + listKecamatan.map { it.kecamatan_nama } }
        makeSearchable(spinnerDesa) { listOf("Pilih Desa") + listDesa.map { it.nama_desa } }
        makeSearchable(spinnerInstansi) { listOf("Pilih Instansi") + listPemda.map { it.pemda_nama } }

        btnDesa.setOnClickListener {
            layoutDesa.visibility = View.VISIBLE
            layoutPerda.visibility = View.GONE
            getKecamatan(spinnerKecamatan)
            jenisInstansi = "desa"
            spinnerInstansi.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, listOf("Pilih Instansi")).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
        }

        btnPerda.setOnClickListener {
            layoutPerda.visibility = View.VISIBLE
            layoutDesa.visibility = View.GONE
            getPemda(spinnerInstansi)
            jenisInstansi = "pemda"
            // reset kecamatan/desa spinners
            spinnerKecamatan.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, listOf("Pilih Kecamatan")).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            spinnerDesa.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, listOf("Pilih Desa")).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
        }

        // Listener Spinner Kecamatan
        spinnerKecamatan.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                if (position > 0) {
                    val selected = listKecamatan.getOrNull(position - 1)
                    selectedKecamatanId = selected?.kecamatan_id
                    // load desa untuk kecamatan yang dipilih
                    selectedKecamatanId?.let { getDesa(spinnerDesa, it) }
                } else {
                    selectedKecamatanId = null
                    selectedDesaId = null
                    // reset spinnerDesa
                    val empty = mutableListOf("Pilih Desa")
                    spinnerDesa.adapter = ArrayAdapter(this@SetProfileActivity, android.R.layout.simple_spinner_item, empty).also {
                        it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {
                selectedKecamatanId = null
                selectedDesaId = null
            }
        }

// Listener Spinner Desa
        spinnerDesa.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                if (position > 0) {
                    val selected = listDesa.getOrNull(position - 1)
                    selectedDesaId = selected?.kode_desa
                    // set selected instansi (nama+id) untuk jenis desa
                    selectedInstansiId = selectedDesaId
                    selectedInstansiName = if (selected != null && selectedKecamatanId != null) {
                        // cari nama kecamatan dari listKecamatan
                        val kec = listKecamatan.find { it.kecamatan_id == selectedKecamatanId }
                        "Kecamatan ${kec?.kecamatan_nama ?: ""}, Desa ${selected.nama_desa}"
                    } else {
                        selected?.nama_desa
                    }
                    jenisInstansi = "desa"
                } else {
                    selectedDesaId = null
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                selectedDesaId = null
            }
        }

// Listener Spinner Instansi (Perda)
        spinnerInstansi.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                if (position > 0) {
                    val selected = listPemda.getOrNull(position - 1)
                    selectedInstansiId = selected?.pemda_id?.toString()
                    selectedInstansiName = selected?.pemda_nama
                    jenisInstansi = "pemda"
                } else {
                    selectedInstansiId = null
                    selectedInstansiName = null
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) {
                selectedInstansiId = null
                selectedInstansiName = null
            }
        }

        btnReset.setOnClickListener {
            layoutDesa.visibility = View.GONE
            layoutPerda.visibility = View.GONE
            spinnerInstansi.setSelection(0)
            spinnerKecamatan.setSelection(0)
            selectedInstansiId = null
            selectedInstansiName = null
            jenisInstansi = null
            Toast.makeText(this, "Pilihan telah direset", Toast.LENGTH_SHORT).show()
        }

        btnSimpan.setOnClickListener {
            // Jika mode desa aktif, pastikan kecamatan+desa terpilih
            if (layoutDesa.visibility == View.VISIBLE) {
                val kecIndex = spinnerKecamatan.selectedItemPosition
                val desaIndex = spinnerDesa.selectedItemPosition
                if (kecIndex <= 0 || desaIndex <= 0) {
                    Toast.makeText(this, "Silakan pilih Kecamatan dan Desa", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val selectedKec = listKecamatan.getOrNull(kecIndex - 1)
                val selectedDes = listDesa.getOrNull(desaIndex - 1)
                if (selectedKec == null || selectedDes == null) {
                    Toast.makeText(this, "Data kecamatan/desa tidak valid", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                // set final values
                selectedInstansiName = "Kecamatan ${selectedKec.kecamatan_nama}, Desa ${selectedDes.nama_desa}"
                selectedInstansiId = selectedDes.kode_desa
                jenisInstansi = "desa"
            } else if (layoutPerda.visibility == View.VISIBLE) {
                val idx = spinnerInstansi.selectedItemPosition
                if (idx <= 0) {
                    Toast.makeText(this, "Silakan pilih instansi", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val selected = listPemda.getOrNull(idx - 1)
                if (selected == null) {
                    Toast.makeText(this, "Data instansi tidak valid", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                selectedInstansiName = selected.pemda_nama
                selectedInstansiId = selected.pemda_id?.toString()
                jenisInstansi = "pemda"
            } else {
                Toast.makeText(this, "Pilih mode Instansi (Desa / Perangkat Daerah) terlebih dahulu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // final safety check
            if (selectedInstansiName.isNullOrBlank() || selectedInstansiId.isNullOrBlank() || jenisInstansi.isNullOrBlank()) {
                Toast.makeText(this, "Data instansi tidak lengkap, silakan pilih lagi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // set ke EditText di activity utama
            etInstansi.setText(selectedInstansiName)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun getKecamatan(spinner: Spinner) {
        RetrofitClient.instance.getKecamatan().enqueue(object : Callback<ApiResponse<List<KecamatanModel>>> {
            override fun onResponse(call: Call<ApiResponse<List<KecamatanModel>>>, response: Response<ApiResponse<List<KecamatanModel>>>) {
                if (response.isSuccessful) {
                    listKecamatan = response.body()?.data ?: listOf()
                    val namaList = mutableListOf("Pilih Kecamatan")
                    namaList.addAll(listKecamatan.map { it.kecamatan_nama })
                    val adapter = ArrayAdapter(this@SetProfileActivity, android.R.layout.simple_spinner_item, namaList)
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spinner.adapter = adapter

                } else {
                    Toast.makeText(this@SetProfileActivity, "Gagal memuat kecamatan", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<List<KecamatanModel>>>, t: Throwable) {
                Toast.makeText(this@SetProfileActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun getDesa(spinner: Spinner, idKecamatan: Int) {
        RetrofitClient.instance.getDesa(idKecamatan).enqueue(object : Callback<ApiResponse<List<DesaModel>>> {
            override fun onResponse(call: Call<ApiResponse<List<DesaModel>>>, response: Response<ApiResponse<List<DesaModel>>>) {
                if (response.isSuccessful) {
                    listDesa = response.body()?.data ?: listOf()
                    val namaList = mutableListOf("Pilih Desa")
                    namaList.addAll(listDesa.map { it.nama_desa })
                    val adapter = ArrayAdapter(this@SetProfileActivity, android.R.layout.simple_spinner_item, namaList)
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spinner.adapter = adapter
                } else {
                    Toast.makeText(this@SetProfileActivity, "Gagal memuat desa", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<List<DesaModel>>>, t: Throwable) {
                Toast.makeText(this@SetProfileActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun getPemda(spinner: Spinner) {
        RetrofitClient.instance.getPemda().enqueue(object : Callback<ApiResponse<List<PemdaModel>>> {
            override fun onResponse(call: Call<ApiResponse<List<PemdaModel>>>, response: Response<ApiResponse<List<PemdaModel>>>) {
                if (response.isSuccessful) {
                    listPemda = response.body()?.data ?: listOf()
                    val namaList = mutableListOf("Pilih Instansi")
                    namaList.addAll(listPemda.map { it.pemda_nama })
                    val adapter = ArrayAdapter(this@SetProfileActivity, android.R.layout.simple_spinner_item, namaList)
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spinner.adapter = adapter
                } else {
                    Toast.makeText(this@SetProfileActivity, "Gagal memuat instansi", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse<List<PemdaModel>>>, t: Throwable) {
                Toast.makeText(this@SetProfileActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // Handle hasil pilih gambar
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 2001 && resultCode == RESULT_OK) {
            selectedImageUri = data?.data
            selectedImageUri?.let {
                imgProfile.setImageURI(it)
                uploadPhoto(it)
            }
        }
    }

    private fun getResizedBitmap(bitmap: Bitmap, widthDp: Int, heightDp: Int): Bitmap {
        val widthPx = (widthDp * resources.displayMetrics.density).toInt()
        val heightPx = (heightDp * resources.displayMetrics.density).toInt()
        return Bitmap.createScaledBitmap(bitmap, widthPx, heightPx, true)
    }

    // Upload Foto ke Server
    private fun uploadPhoto(uri: Uri) {
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val token = sharedPref.getString("token", null)

        if (token == null) {
            Toast.makeText(this, "Token tidak ditemukan", Toast.LENGTH_SHORT).show()
            return
        }

        // Konversi 100dp ke pixel
        val sizePx = (100 * resources.displayMetrics.density).toInt()

        try {
            // Decode gambar dari Uri
            val inputStream = contentResolver.openInputStream(uri)
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (originalBitmap == null) {
                Toast.makeText(this, "Gagal membaca file gambar", Toast.LENGTH_SHORT).show()
                return
            }

            // Crop menjadi square (ambil bagian tengah)
            val minSide = minOf(originalBitmap.width, originalBitmap.height)
            val xOffset = (originalBitmap.width - minSide) / 2
            val yOffset = (originalBitmap.height - minSide) / 2
            val croppedBitmap = Bitmap.createBitmap(originalBitmap, xOffset, yOffset, minSide, minSide)

            // Resize ke 100x100 px (sesuai dp)
            val resizedBitmap = Bitmap.createScaledBitmap(croppedBitmap, sizePx, sizePx, true)

            // Simpan bitmap ke file sementara untuk upload
            val file = File(cacheDir, "resized_profile.jpg")
            val outputStream = FileOutputStream(file)
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
            outputStream.flush()
            outputStream.close()

            // Upload file ke server
            val requestFile = file.asRequestBody("image/jpeg".toMediaTypeOrNull())
            val photoPart = MultipartBody.Part.createFormData("photo", file.name, requestFile)

            RetrofitClient.instance.updatePhotoProfile("Bearer $token", photoPart)
                .enqueue(object : Callback<GeneralResponse> {
                    override fun onResponse(call: Call<GeneralResponse>, response: Response<GeneralResponse>) {
                        if (response.isSuccessful) {
                            val imageUrl = response.body()?.profile_url
                            if (!imageUrl.isNullOrEmpty()) {
                                Glide.with(this@SetProfileActivity)
                                    .load(imageUrl)
                                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                                    .skipMemoryCache(true)
                                    .placeholder(R.drawable.ic_person)
                                    .circleCrop()
                                    .into(imgProfile)

                                sharedPref.edit().putString("profile_url", imageUrl).apply()
                            }
                            Toast.makeText(this@SetProfileActivity, "Foto berhasil diperbarui", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this@SetProfileActivity, "Gagal upload foto", Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: Call<GeneralResponse>, t: Throwable) {
                        Toast.makeText(this@SetProfileActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error memproses gambar", Toast.LENGTH_SHORT).show()
        }
    }

    // Convert URI ke File
    private fun getFileFromUri(uri: Uri): File? {
        val fileName = getFileName(uri) ?: return null
        val tempFile = File(cacheDir, fileName)
        try {
            val inputStream = contentResolver.openInputStream(uri)
            val outputStream = FileOutputStream(tempFile)
            inputStream?.copyTo(outputStream)
            inputStream?.close()
            outputStream.close()
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
        return tempFile
    }

    // Ambil nama file dari URI
    private fun getFileName(uri: Uri): String? {
        var name: String? = null
        if (uri.scheme == "content") {
            val cursor = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                val columnIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (columnIndex >= 0 && it.moveToFirst()) {
                    name = it.getString(columnIndex)
                }
            }
        }
        if (name == null) {
            name = uri.path?.substringAfterLast('/')
        }
        return name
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

    // Update profil (text)
    private fun updateProfile(nama: String, email: String, phone: String, instansi: String, jenisInstansi: String) {
        val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
        val token = sharedPref.getString("token", null)

        if (token == null) {
            Toast.makeText(this, "Token tidak ditemukan", Toast.LENGTH_SHORT).show()
            return
        }

        RetrofitClient.instance.updateProfile(
            "Bearer $token",
            nama,
            email,
            phone,
            instansi,
            jenisInstansi
        ).enqueue(object : Callback<GeneralResponse> {
            override fun onResponse(call: Call<GeneralResponse>, response: Response<GeneralResponse>) {
                if (response.isSuccessful) {
                    // Simpan perubahan ke SharedPreferences
                    sharedPref.edit().apply {
                        putString("nama", nama)
                        putString("email", email)
                        putString("phone", phone)
                        putString("instansi", instansi)
                        putString("jenis_instansi", jenisInstansi)
                        apply()
                    }
                    Toast.makeText(this@SetProfileActivity, "Profil berhasil diperbarui", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    val err = response.errorBody()?.string()
                    android.util.Log.e("UPDATE_PROFILE", "Gagal: $err")
                    Toast.makeText(this@SetProfileActivity, "Gagal memperbarui profil", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<GeneralResponse>, t: Throwable) {
                Toast.makeText(this@SetProfileActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
