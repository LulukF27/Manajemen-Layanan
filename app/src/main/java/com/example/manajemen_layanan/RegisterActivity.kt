package com.example.manajemen_layanan

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.android.volley.Request
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONException
import org.json.JSONObject

class RegisterActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var etNama: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPhone: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var btnRegister: Button
    private lateinit var tvLogin: TextView
    private lateinit var tvError: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var ivTogglePassword: ImageView
    private lateinit var ivToggleConfirmPassword: ImageView

    private var isPasswordVisible = false
    private var isConfirmPasswordVisible = false


    companion object {
        private const val URL_REGISTER = "${Constant.BASE_URL}api/register"
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.halamanregister)

        etNama = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        etPhone = findViewById(R.id.etPhone)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnRegister = findViewById(R.id.btnRegister)
        tvLogin = findViewById(R.id.tvLogin)
        tvError = findViewById(R.id.tvError)  // pastikan ada di layout
        progressBar = findViewById(R.id.progressBar)

        ivTogglePassword = findViewById(R.id.ivTogglePassword)
        ivToggleConfirmPassword = findViewById(R.id.ivToggleConfirmPassword)

        // toggle password
        ivTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etPassword.inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                ivTogglePassword.setImageResource(R.drawable.eye_open)
            } else {
                etPassword.inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                ivTogglePassword.setImageResource(R.drawable.eye_closed)
            }
            etPassword.setSelection(etPassword.text?.length ?: 0)
        }

        // toggle confirm password
        ivToggleConfirmPassword.setOnClickListener {
            isConfirmPasswordVisible = !isConfirmPasswordVisible
            if (isConfirmPasswordVisible) {
                etConfirmPassword.inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                ivToggleConfirmPassword.setImageResource(R.drawable.eye_open)
            } else {
                etConfirmPassword.inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                ivToggleConfirmPassword.setImageResource(R.drawable.eye_closed)
            }
            etConfirmPassword.setSelection(etConfirmPassword.text?.length ?: 0)
        }

        btnRegister.setOnClickListener(this)
        tvLogin.setOnClickListener(this)
    }


    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.btnRegister -> {
                val nama = etNama.text.toString().trim()
                val email = etEmail.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                val password = etPassword.text.toString().trim()
                val confirm = etConfirmPassword.text.toString().trim()

                // validasi sederhana sebelum request
                if (nama.isEmpty()) { etNama.error = "Masukkan nama"; return }
                if (email.isEmpty()) { etEmail.error = "Masukkan email"; return }
                if (phone.isEmpty()) { etPhone.error = "Masukkan phone"; return }
                if (password.isEmpty()) { etPassword.error = "Masukkan password"; return }
                if (confirm.isEmpty()) { etConfirmPassword.error = "Konfirmasi password"; return }

                register(nama, email, phone, password, confirm)
            }

            R.id.tvLogin -> {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }
    }

    private fun register(
        nama: String,
        email: String,
        phone: String,
        password: String,
        confirm: String
    ) {
        progressBar.visibility = View.VISIBLE
        btnRegister.isEnabled = false
        tvError.text = "" // kosongkan dulu

        val stringRequest = object : StringRequest(
            Method.POST, URL_REGISTER,
            { response ->
                try {
                    val json = JSONObject(response)
                    // tampilkan pesan sukses di tvError
                    tvError.setTextColor(resources.getColor(android.R.color.holo_green_dark))
                    tvError.text = json.getString("message")

                    // pindah ke login
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                } catch (e: JSONException) {
                    tvError.setTextColor(resources.getColor(android.R.color.holo_red_dark))
                    tvError.text = "Kesalahan parsing: ${e.message}"
                }

                progressBar.visibility = View.GONE
                btnRegister.isEnabled = true
            },
            { error ->
                tvError.setTextColor(resources.getColor(android.R.color.holo_red_dark))
                val networkResponse = error.networkResponse
                if (networkResponse != null && networkResponse.statusCode == 422) {
                    val body = String(networkResponse.data)
                    try {
                        val json = JSONObject(body)
                        val errors = json.optJSONObject("errors")
                        val sb = StringBuilder()
                        errors?.keys()?.forEach { key ->
                            val arr = errors.optJSONArray(key)
                            if (arr != null && arr.length() > 0) {
                                sb.append(arr.getString(0)).append("\n")
                            }
                        }
                        tvError.text = sb.toString().trim()
                    } catch (e: Exception) {
                        tvError.text = "Validasi gagal"
                    }
                } else {
                    tvError.text = "Registrasi gagal: ${error.message}"
                }
                progressBar.visibility = View.GONE
                btnRegister.isEnabled = true
            }
        ) {
            override fun getParams(): MutableMap<String, String> {
                return hashMapOf(
                    "nama" to nama,
                    "email" to email,
                    "phone" to phone,
                    "password" to password,
                    "password_confirmation" to confirm
                )
            }
        }

        Volley.newRequestQueue(this).add(stringRequest)
    }
}
