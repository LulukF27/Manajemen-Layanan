package com.example.manajemen_layanan

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONException
import org.json.JSONObject

class LoginActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var tvRegister: TextView
    private lateinit var tvError: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnHome: ImageButton
    private lateinit var ivTogglePassword: ImageView   // 👈 tambahan
    private var isPasswordVisible = false              // 👈 tambahan

    companion object {
        private const val URL_LOGIN = "${Constant.BASE_URL}api/login"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.halamanlogin)

        // Inisialisasi View
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvRegister = findViewById(R.id.tvRegister)
        tvError = findViewById(R.id.tvError)
        progressBar = findViewById(R.id.progressBar)
        btnHome = findViewById(R.id.btnHome)
        ivTogglePassword = findViewById(R.id.ivTogglePassword)   // 👈 tambahan

        // Tambahkan inisialisasi tvForgotPassword
        val tvForgotPassword: TextView = findViewById(R.id.tvForgotPassword)
        tvForgotPassword.setOnClickListener {
            val url = "${Constant.BASE_URL}forgot-password"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        }

        // Set listener
        btnLogin.setOnClickListener(this)
        tvRegister.setOnClickListener(this)

        // klik Home
        btnHome.setOnClickListener {
            val intent = Intent(this, DashboardPublikActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        // debug log untuk memastikan view ditemukan
        android.util.Log.d("DEBUG_TOGGLE", "ivTogglePassword=$ivTogglePassword, etPassword=$etPassword")

        ivTogglePassword.setOnClickListener {
            android.util.Log.d("DEBUG_TOGGLE", "ivTogglePassword clicked")
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                ivTogglePassword.setImageResource(R.drawable.eye_open)
            } else {
                etPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                ivTogglePassword.setImageResource(R.drawable.eye_closed)
            }
            etPassword.setSelection(etPassword.text?.length ?: 0)
        }
    }


    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.btnLogin -> {
                val email = etEmail.text.toString().trim()
                val password = etPassword.text.toString().trim()

                if (email.isEmpty()) {
                    etEmail.error = "Masukkan email"
                    return
                }
                if (password.isEmpty()) {
                    etPassword.error = "Masukkan password"
                    return
                }

                login(email, password)
            }

            R.id.tvRegister -> {
                startActivity(Intent(this, RegisterActivity::class.java))
            }
        }
    }

    private fun login(email: String, password: String) {
        progressBar.visibility = View.VISIBLE
        btnLogin.isEnabled = false
        tvError.text = ""

        val stringRequest = object : StringRequest(
            Method.POST, URL_LOGIN,
            { response ->
                try {
                    val json = JSONObject(response)

                    Toast.makeText(
                        this,
                        json.optString("message", "Login sukses"),
                        Toast.LENGTH_SHORT
                    ).show()

                    val userObj = json.getJSONObject("user")
                    val token = json.optString("token", "")
                    val nama = userObj.optString("nama", "Tidak ditemukan")
                    val instansi = userObj.optString("instansi", "Tidak ditemukan")
                    val emailUser = userObj.optString("email", "")
                    val phone = userObj.optString("phone", "")

                    // Simpan ke SharedPreferences
                    val sharedPref = getSharedPreferences("UserSession", MODE_PRIVATE)
                    sharedPref.edit().apply {
                        putString("token", token)
                        putString("email", emailUser)
                        putString("nama", nama)
                        putString("instansi", instansi)
                        putString("phone", phone)
                        apply()
                    }

                    // Debug log
                    android.util.Log.d("DEBUG_LOGIN", "Token: $token")
                    android.util.Log.d("DEBUG_LOGIN", "Nama: $nama")
                    android.util.Log.d("DEBUG_LOGIN", "Instansi: $instansi")

                    // Pindah ke halaman utama
                    startActivity(Intent(this, HalamanUtamaActivity::class.java))
                    finish()

                } catch (e: JSONException) {
                    tvError.text = "Kesalahan parsing: ${e.message}"
                }

                progressBar.visibility = View.GONE
                btnLogin.isEnabled = true
            },
            { error ->
                val networkResponse = error.networkResponse
                if (networkResponse != null) {
                    when (networkResponse.statusCode) {
                        401 -> tvError.text = "Email atau password salah"
                        403 -> tvError.text = "Akun belum diverifikasi"
                        else -> tvError.text = "Error ${networkResponse.statusCode}"
                    }
                } else {
                    tvError.text = "Login gagal: ${error.message}"
                }
                progressBar.visibility = View.GONE
                btnLogin.isEnabled = true
            }
        ) {
            override fun getParams(): MutableMap<String, String> {
                return hashMapOf(
                    "email" to email,
                    "password" to password
                )
            }
        }

        Volley.newRequestQueue(this).add(stringRequest)
    }
}
