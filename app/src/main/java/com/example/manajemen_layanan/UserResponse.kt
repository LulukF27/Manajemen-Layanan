package com.example.manajemen_layanan

data class UserResponse(
    val message: String,
    val user_data: List<User>
)

data class user(
    val id: Int,
    val nama: String,
    val email: String,
    val instansi: String?,
    val phone: String?,
    val profile_url: String?
)