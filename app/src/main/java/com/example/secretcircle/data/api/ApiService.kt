package com.example.secretcircle.data.api

import com.example.secretcircle.data.model.MediaUploadResponse
import com.example.secretcircle.data.model.RegisterRequest
import com.example.secretcircle.data.model.Room
import com.example.secretcircle.data.model.User
import com.example.secretcircle.data.model.UserResponse
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @POST("api/users/register")
    suspend fun registerUser(@Body request: RegisterRequest): Response<UserResponse>

    @GET("api/users/{id}")
    suspend fun getUser(@Path("id") userId: String): Response<UserResponse>

    @GET("api/rooms/{code}")
    suspend fun getRoomByCode(@Path("code") roomCode: String): Response<RoomResponse>

    @Multipart
    @POST("api/media/voice")
    suspend fun uploadVoice(@Part audio: MultipartBody.Part): Response<MediaUploadResponse>

    @Multipart
    @POST("api/media/video")
    suspend fun uploadVideo(@Part video: MultipartBody.Part): Response<MediaUploadResponse>

    @GET("health")
    suspend fun healthCheck(): Response<Map<String, String>>
}

data class RoomResponse(val success: Boolean, val room: Room? = null)
