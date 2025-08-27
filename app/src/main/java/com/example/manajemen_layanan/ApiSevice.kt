package com.example.manajemen_layanan

import com.example.manajemen_layanan.LaporanResponse
import com.example.manajemen_layanan.GeneralResponse
import com.example.manajemen_layanan.UserResponse
import com.example.manajemen_layanan.model.ApiResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.*

interface ApiService {
    @FormUrlEncoded
    @POST("/api/login")
    fun login(
        @Field("email") email: String,
        @Field("password") password: String
    ): Call<LoginResponse>

    @GET("api/user-laporans")
    fun getAllLaporan(
        @Header("Authorization") token: String
    ): Call<LaporanResponse>

    @GET("/api/all-users")
    fun getAllUser(
        @Header("Authorization") token: String
    ): Call<UserResponse>

    @FormUrlEncoded
    @PUT("api/update-profile")
    fun updateProfile(
        @Header("Authorization") token: String,
        @Field("nama") nama: String,
        @Field("email") email: String,
        @Field("phone") phone: String,
        @Field("instansi") instansi: String,
        @Field("jenis_instansi") jenisInstansi: String? = null
    ): Call<GeneralResponse>

    @Multipart
    @POST("api/update-photo")
    fun updatePhotoProfile(
        @Header("Authorization") token: String,
        @Part photo: MultipartBody.Part
    ): Call<GeneralResponse>

    @GET("api/kecamatan")
    fun getKecamatan(): Call<ApiResponse<List<KecamatanModel>>>

    @GET("api/desa")
    fun getDesa(
        @Query("kecamatan_id") kecamatanId: Int
    ): Call<ApiResponse<List<DesaModel>>>

    @GET("api/pemda")
    fun getPemda(): Call<ApiResponse<List<PemdaModel>>>

    @POST("/api/ajukanLaporan")
    fun createLaporanTanpaLampiran(
        @Header("Authorization") token: String,
        @Body body: LaporanRequest
    ): Call<GeneralResponse>

    @Multipart
    @POST("/api/ajukanLaporan")
    fun createLaporanDenganLampiran(
        @Header("Authorization") token: String,
        @Part("tanggal") tanggal: RequestBody,
        @Part("masalah") masalah: RequestBody,
        @Part("deskripsi") deskripsi: RequestBody,
        @Part lampiran: MultipartBody.Part
    ): Call<GeneralResponse>

    @GET("/public/data")
    fun getPublicData(): Call<DashboardResponse>

}
