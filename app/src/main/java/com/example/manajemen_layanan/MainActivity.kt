package com.example.manajemen_layanan

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Layout activity_main.xml bisa berisi logo atau splash
        setContentView(R.layout.activity_main)

        // Simulasi Splash 1 detik, lalu pindah ke LoginActivity
        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this@MainActivity, DashboardPublikActivity::class.java))
            finish()
        }, 1000)
    }
}
