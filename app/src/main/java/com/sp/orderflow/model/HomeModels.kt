package com.sp.orderflow.model

import com.google.gson.annotations.SerializedName

data class HomeResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: HomeData
)

data class HomeData(
    @SerializedName("banners") val banners: List<Banner>,
    @SerializedName("categories") val categories: List<Category>,
    @SerializedName("products") val products: List<Product>
)

data class Banner(
    @SerializedName("id") val id: Int,
    @SerializedName("image") val image: String
)

data class Category(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("image") val image: String
)
