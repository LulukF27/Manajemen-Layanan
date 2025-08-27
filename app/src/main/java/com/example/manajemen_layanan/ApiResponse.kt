package com.example.manajemen_layanan.model

data class ApiResponse<T>(
    val message: String,
    val data: T
)

