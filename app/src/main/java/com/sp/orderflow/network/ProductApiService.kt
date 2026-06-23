package com.sp.orderflow.network

import com.sp.orderflow.model.AddToCartRequest
import com.sp.orderflow.model.CartResponse
import com.sp.orderflow.model.GeneralResponse
import com.sp.orderflow.model.HomeResponse
import com.sp.orderflow.model.RemoveCartRequest
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.POST
import retrofit2.http.Query

interface ProductApiService {
    @GET("home")
    suspend fun getHomeData(): HomeResponse

    @GET("get-cart")
    suspend fun getCart(@Query("userId") userId: String): CartResponse

    @POST("add-to-cart")
    suspend fun addToCart(@Body request: AddToCartRequest): GeneralResponse

    @HTTP(method = "DELETE", path = "removeCart", hasBody = true)
    suspend fun removeCart(@Body request: RemoveCartRequest): GeneralResponse

    companion object {
        private const val BASE_URL = "https://unarmored-dropper-blatantly.ngrok-free.dev/"
        fun create(): ProductApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ProductApiService::class.java)
        }
    }
}
