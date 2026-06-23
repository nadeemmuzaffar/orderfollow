package com.sp.orderflow.model

import com.google.gson.annotations.SerializedName

data class CartResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: List<CartItem>
)

data class CartItem(
    @SerializedName("id") val id: Int,
    @SerializedName("productId") val productId: String,
    @SerializedName("userId") val userId: String,
    @SerializedName("quantity") val quantity: Int,
    @SerializedName("product") val product: Product?
)

data class AddToCartRequest(
    @SerializedName("userId") val userId: String,
    @SerializedName("productId") val productId: String,
    @SerializedName("name") val name: String,
    @SerializedName("price") val price: Double,
    @SerializedName("quantity") val quantity: Int
)

data class RemoveCartRequest(
    @SerializedName("userId") val userId: String,
    @SerializedName("productId") val productId: String
)

data class GeneralResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String,
    @SerializedName("data") val data: Any? = null
)
