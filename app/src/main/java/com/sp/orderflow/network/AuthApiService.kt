package com.sp.orderflow.network

import com.sp.orderflow.model.LoginRequest
import com.sp.orderflow.model.LoginResponse
import com.sp.orderflow.model.SignupRequest
import com.sp.orderflow.model.SignupResponse
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApiService {
    @POST("login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("signup")
    suspend fun signup(@Body request: SignupRequest): SignupResponse

    companion object {
        private const val BASE_URL = "https://unarmored-dropper-blatantly.ngrok-free.dev/"
        fun create(): AuthApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(AuthApiService::class.java)
        }
    }
}
